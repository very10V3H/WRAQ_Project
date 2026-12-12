package fun.wraq.process.func.hunger;

import fun.wraq.process.func.plan.PlanPlayer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * AI-Generated, 2026-12-07
 * 减缓玩家饱食度消耗。
 * <p>
 * 原版 {@link net.minecraft.world.food.FoodData} 每 tick 累加 exhaustion（饥饿消耗值），
 * 当 exhaustion 超过 4.0F 时消耗 4.0F，并按顺序扣除饱和度、饥饿值。
 * 本处理器在服务端每 tick 读取 {@code FoodData#getExhaustionLevel()}，
 * 把本 tick 新增的 exhaustion 增量按 {@link #EXHAUSTION_RATE}（50%）计入，
 * <p>
 * 说明：1.20.1 Mojmap 中 {@code FoodData#setExhaustion(float)} 为 public，可直接调用。
 * 计划/VIP 玩家（{@link PlanPlayer#getPlayerTier} != 0）每 tick 被强制设为满饥饿值，
 * 因此跳过，不做额外处理。
 */
public final class HungerSlowHandler {

    /**
     * 饥饿消耗计入倍率：本 tick 新增的 exhaustion 只按 10% 计入。
     */
    public static final float EXHAUSTION_RATE = 0.1F;

    /**
     * 记录玩家上一次读取到的 exhaustion。
     * 使用以 {@link Player} 为弱引用的 WeakHashMap：
     * 玩家重登会创建新的 ServerPlayer 实例，旧实例失去强引用后条目自动回收，
     * 新实例首次 tick 会重新记录基准值，不会跨会话串用旧数据，也不会造成内存泄漏。
     * 所有访问都发生在服务端主线程，无需额外同步。
     */
    private static final Map<Player, Float> LAST_EXHAUSTION = new WeakHashMap<>();

    private HungerSlowHandler() {
    }

    /**
     * 服务端玩家每 tick 调用一次（须在 {@link PlanPlayer#setFoodData} 之后调用）。
     * 读取当前 exhaustion，与上一次记录比较：首次记录直接返回；
     * 若当前值小于上次记录（被消耗/重置等），更新记录后返回；
     * 若增量为正，则把增量按 50% 计入后写回，并更新记录。
     */
    public static void tick(ServerPlayer player) {
        if (player.level().isClientSide()) {
            return;
        }

        // 计划/VIP 玩家每 tick 被强制设为满饥饿值，跳过以免干扰原有逻辑
        if (PlanPlayer.getPlayerTier(player) != 0) {
            LAST_EXHAUSTION.remove(player);
            return;
        }

        float current = player.getFoodData().getExhaustionLevel();
        Float last = LAST_EXHAUSTION.get(player);

        // 首次记录：以当前值为基准，本 tick 不做缩放
        if (last == null) {
            LAST_EXHAUSTION.put(player, current);
            return;
        }

        // 当前值下降（exhaustion 被消耗/重置，或吃食物等）：只更新记录，不重复计入
        if (current < last) {
            LAST_EXHAUSTION.put(player, current);
            return;
        }

        // 当前值上升：增量只按 50% 计入
        float delta = current - last;
        if (delta > 0.0F) {
            player.getFoodData().setExhaustion(last + delta * EXHAUSTION_RATE);
        }

        // 记录缩放后的实际值，作为下一个 tick 的比较基准
        LAST_EXHAUSTION.put(player, player.getFoodData().getExhaustionLevel());
    }
}
