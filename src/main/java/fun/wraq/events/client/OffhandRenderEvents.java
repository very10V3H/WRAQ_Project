package fun.wraq.events.client;

import fun.wraq.common.equip.WraqOffHandItem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * AI-Generated, 2026-12-06
 * <p>
 * 副手渲染限制：只有 {@link WraqOffHandItem} 才允许在玩家模型（第三人称）与第一人称手中渲染，
 * 其他物品放在副手槽时仍然保留在槽位里（属性、逻辑均不受影响），只是不参与渲染。
 * <p>
 * 实现方式：
 * <ul>
 *     <li>第三人称 / 玩家模型：{@link RenderPlayerEvent.Pre} 时把副手槽临时替换为 {@link ItemStack#EMPTY}，
 *     {@link RenderPlayerEvent.Post} 时恢复原物品。</li>
 *     <li>第一人称：{@link RenderHandEvent} 中若渲染的是副手且物品不是 {@link WraqOffHandItem}，直接取消本次手的渲染。</li>
 * </ul>
 * 临时隐藏的物品记录在 {@link WeakHashMap} 中，避免嵌套渲染（例如其他模组在自己的渲染流程里再次调用
 * {@code PlayerRenderer#render}）时串数据；{@code RenderPlayerEvent.Post} 未触发时会自愈恢复，避免副手物品被永久隐藏。
 * <p>
 * 注意：{@code setItemSlot} 只在客户端实体上操作，不会发出网络包；同帧内已恢复，
 * 因此客户端的 {@code LivingEquipmentChangeEvent}（由每 tick 的装备差异检测触发）不会观察到中间的 EMPTY 状态。
 */
@Mod.EventBusSubscriber(Dist.CLIENT)
public final class OffhandRenderEvents {

    /**
     * 渲染嵌套层数的合理上限。正常情况下 {@code Pre}/{@code Post} 成对出现（深度为 1），
     * 若超过该值说明存在未触发 {@code Post} 的渲染（异常被吞 / 其他模组取消），此时强制恢复，防止副手永久消失。
     */
    private static final int MAX_RENDER_DEPTH = 8;

    /**
     * 正在渲染中的玩家 -> 被临时隐藏的副手物品。
     * 使用 {@link WeakHashMap}，避免（尤其是其他玩家）实体销毁后仍被强引用。
     */
    private static final Map<Player, HiddenOffhand> HIDDEN_OFFHAND = new WeakHashMap<>();

    private OffhandRenderEvents() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        if (!isClientMainThread()) {
            return;
        }
        Player player = event.getEntity();
        if (player == null) {
            return;
        }
        // 其他模组若取消了本次玩家渲染，PlayerRenderer 不会继续走到 Post，此时隐藏会漏恢复
        if (event.isCanceled()) {
            return;
        }

        HiddenOffhand hidden = HIDDEN_OFFHAND.get(player);
        if (hidden != null) {
            // 嵌套渲染：外层已经隐藏，本次只需记录一层
            if (hidden.renderDepth < MAX_RENDER_DEPTH) {
                hidden.renderDepth++;
                return;
            }
            // 深度异常：说明有 Post 丢失，先恢复再加一层，避免副手被永久隐藏
            HIDDEN_OFFHAND.remove(player);
            restoreOffhand(player, hidden.hiddenStack);
        }

        ItemStack offhand = player.getItemBySlot(EquipmentSlot.OFFHAND);
        if (offhand.isEmpty() || offhand.getItem() instanceof WraqOffHandItem) {
            return;
        }

        HIDDEN_OFFHAND.put(player, new HiddenOffhand(offhand));
        try {
            player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        } catch (RuntimeException exception) {
            // 隐藏失败则撤销记录，避免 Post 里错误地恢复/写入
            HIDDEN_OFFHAND.remove(player);
        }
    }

    // Post 使用最高优先级：尽早恢复副手，让同一事件上其他模组的监听器看到真实物品
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        if (!isClientMainThread()) {
            return;
        }
        Player player = event.getEntity();
        if (player == null) {
            return;
        }
        HiddenOffhand hidden = HIDDEN_OFFHAND.get(player);
        if (hidden == null) {
            return;
        }
        if (--hidden.renderDepth > 0) {
            return;
        }
        HIDDEN_OFFHAND.remove(player);
        restoreOffhand(player, hidden.hiddenStack);
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (!isClientMainThread()) {
            return;
        }
        if (event.getHand() != InteractionHand.OFF_HAND) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty() || stack.getItem() instanceof WraqOffHandItem) {
            return;
        }
        event.setCanceled(true);
    }

    /**
     * 恢复被临时隐藏的副手物品。恢复失败也不能让渲染流程崩溃，否则会连带影响整帧渲染。
     */
    private static void restoreOffhand(Player player, ItemStack originalStack) {
        try {
            player.setItemSlot(EquipmentSlot.OFFHAND, originalStack);
        } catch (RuntimeException ignored) {
            // 忽略：下一帧 Pre 会重新隐藏，物品仍保存在实体同步数据中
        }
    }

    /**
     * 客户端主线程判断，避免非主线程（例如某些异步渲染/其他模组的线程）触发的渲染事件读写客户端实体数据。
     */
    private static boolean isClientMainThread() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft != null && minecraft.isSameThread();
    }

    /**
     * 一次玩家渲染中被临时隐藏的副手物品及嵌套层数。
     */
    private static final class HiddenOffhand {

        private final ItemStack hiddenStack;
        private int renderDepth;

        private HiddenOffhand(ItemStack hiddenStack) {
            this.hiddenStack = hiddenStack;
            this.renderDepth = 1;
        }
    }
}
