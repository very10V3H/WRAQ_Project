package fun.wraq.process.func;

import fun.wraq.common.fast.Name;
import fun.wraq.common.fast.Tick;
import fun.wraq.networking.ModNetworking;
import fun.wraq.networking.misc.AnimationPackets.AnimationS2CPacket;
import fun.wraq.process.system.skill.skillv2.SkillV2;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;

import java.util.*;

public abstract class DelayOperationWithAnimation {

    public static class Animation {
        public static String samurai = "samurai";
        public static String stab = "stab";
        public static String bursts = "bursts";
        public static String swordNewSkillBase3_0 = "sword_new_skill_base3_0";
        public static String bowNewSkillBase1_0 = "bow_new_skill_base1_0";
        public static String manaNewSkillBase1_0 = "mana_new_skill_base1_0";
        public static String manaNewSkillBase2_0 = "mana_new_skill_base2_0";
        public static String swordAttack1 = "sword_attack_1";
        public static String swordAttack2 = "sword_attack_2";
        public static String axeAttack1 = "axe_attack_1";
        public static String axeAttack2 = "axe_attack_2";
        public static String bowAttack = "bow_attack";
        public static String manaAttack = "mana_staff_attack";
        public static String skill = "skill";
        public static String rolling = "rolling";
        public static String equipRotate = "equip_rotate_0";

        // AI-Generated, 2026-12-12 第 4 套技能组「拳术」动画
        public static String fistAttack1 = "knuckle_attack_1";
        public static String fistAttack2 = "knuckle_attack_2";
        public static String fistNewSkillBase1_0 = "knuckle_new_skill_base1_0";
        public static String fistNewSkillBase2_0 = "knuckle_new_skill_base2_0";
        public static String fistNewSkillBase3_0 = "knuckle_new_skill_base3_0";
        public static String fistNewSkillBase3_1 = "knuckle_new_skill_base3_1";
        public static String fistIdle = "knuckle_idle_0";
    }

    private final String animationId;
    private final int trigTick;
    private final int endTick;
    private final float speed;
    private final Player trigPlayer;
    private boolean trigFlag = true;
    public DelayOperationWithAnimation(String animationId, int trigTick, int endTick, float speed, Player trigPlayer) {
        this.animationId = animationId;
        this.trigTick = trigTick;
        this.endTick = endTick;
        this.speed = speed;
        this.trigPlayer = trigPlayer;
    }

    public DelayOperationWithAnimation(String animationId, int trigTick, int endTick, Player trigPlayer) {
        this.animationId = animationId;
        this.trigTick = trigTick;
        this.endTick = endTick;
        this.speed = 1;
        this.trigPlayer = trigPlayer;
    }

    public DelayOperationWithAnimation(String animationId, int trigTick, Player trigPlayer) {
        this(animationId, trigTick, trigTick, 1, trigPlayer);
    }

    public DelayOperationWithAnimation(String animationId, int trigTickDelta, int endTickDelta,
                                       Player trigPlayer, double attackSpeedInfluenceRate, double cooldownInfluenceRate) {
        this(animationId,
                Tick.get() + getScaledDeltaTick(trigPlayer, trigTickDelta, attackSpeedInfluenceRate, cooldownInfluenceRate),
                Tick.get() + getScaledDeltaTick(trigPlayer, endTickDelta, attackSpeedInfluenceRate, cooldownInfluenceRate),
                (float) (1 / SkillV2.getReleaseDecreaseRate(trigPlayer, attackSpeedInfluenceRate, cooldownInfluenceRate)),
                trigPlayer);
    }

    /**
     * AI-Generated, 2026-12-13
     * 把「相对当前 tick 的延迟量」按动画构造器完全相同的系数
     * （{@link SkillV2#getReleaseDecreaseRate(Player, double, double)}）与取整方式（double → int 截断）
     * 折算成实际的 tick 偏移。
     * <p>
     * 构造器里 {@code (int) (Tick.get() + delta * rate)} 与 {@code Tick.get() + (int) (delta * rate)}
     * 在 {@code delta * rate >= 0} 时完全等价，因此所有需要跟随攻速缩放的延迟都应走这里，
     * 不要另写一份公式：第一段的 trigTick 偏移与拳术第二段的延迟必须是同一计算口径，
     * 否则高攻速下两段间隔会与起手漂移。
     *
     * @param deltaTick 相对当前 tick 的非负偏移量
     */
    public static int getScaledDeltaTick(Player player, int deltaTick,
                                         double attackSpeedInfluenceRate, double cooldownInfluenceRate) {
        return (int) (deltaTick
                * SkillV2.getReleaseDecreaseRate(player, attackSpeedInfluenceRate, cooldownInfluenceRate));
    }

    public abstract void trig();

    protected float animationYaw() {
        return Float.NaN;
    }

    public void sendAnimation(MinecraftServer server) {
        server.getPlayerList().getPlayers().stream()
                .filter(p -> p.level().equals(trigPlayer.level()) && p.distanceTo(trigPlayer) <= 48)
                .forEach(serverPlayer -> {
                    ModNetworking.sendToClient(
                            new AnimationS2CPacket(trigPlayer.getId(), animationId, trigTick - Tick.get(), speed, animationYaw())
                            , serverPlayer);
        });
    }

    public static Map<String, DelayOperationWithAnimation> playerCurrentOperationMap = new HashMap<>();

    /** 发送此 animationId 表示清除当前动画（回到原版姿态），用于停止循环待机 */
    public static final String ANIMATION_NONE = "none";

    /**
     * AI-Generated, 2026-12-12
     * 玩家当前是否还有未结束的延迟动画操作（用于判断「有动作」状态）。
     */
    public static boolean hasActiveOperation(Player player) {
        return playerCurrentOperationMap.containsKey(Name.get(player));
    }

    /**
     * AI-Generated, 2026-12-12
     * 立即向同维度 48 格内的玩家（含自己）广播一条动画包，不进入延迟队列。
     * animationId 传 {@link #ANIMATION_NONE} 表示清除动画。
     */
    public static void sendAnimation(Player trigPlayer, String animationId, int lastTick, float speed) {
        if (!(trigPlayer instanceof ServerPlayer serverPlayer)) {
            return;
        }
        MinecraftServer server = serverPlayer.server;
        server.getPlayerList().getPlayers().stream()
                .filter(p -> p.level().equals(trigPlayer.level()) && p.distanceTo(trigPlayer) <= 48)
                .forEach(target -> ModNetworking.sendToClient(
                        new AnimationS2CPacket(trigPlayer.getId(), animationId, lastTick, speed), target));
    }

    public static Set<String> normalAttackAnimationIds = Set.of(Animation.swordAttack1, Animation.swordAttack2,
            Animation.axeAttack1, Animation.axeAttack2,
            Animation.bowAttack, Animation.manaAttack,
            Animation.fistAttack1, Animation.fistAttack2);

    // 技能释放前打断普攻
    public static void beforeReleaseSkill(Player player) {
        DelayOperationWithAnimation delayOperationWithAnimation
                = playerCurrentOperationMap.getOrDefault(Name.get(player), null);
        if (delayOperationWithAnimation != null
                && normalAttackAnimationIds.contains(delayOperationWithAnimation.animationId)) {
            playerCurrentOperationMap.remove(Name.get(player));
        }
    }

    // 有动画的技能会打断当前普攻
    public static void remove(Player player) {
        playerCurrentOperationMap.remove(Name.get(player));
    }

    public static boolean addToQueue(DelayOperationWithAnimation delayOperationWithAnimation) {
        if (playerCurrentOperationMap.containsKey(Name.get(delayOperationWithAnimation.trigPlayer))) return false;
        playerCurrentOperationMap.put(Name.get(delayOperationWithAnimation.trigPlayer), delayOperationWithAnimation);
        animationList.add(delayOperationWithAnimation);
        return true;
    }

    public static List<DelayOperationWithAnimation> animationList = new ArrayList<>();

    /**
     * AI-Generated, 2026-10-18
     * 判定延迟操作已失效的容差（tick）：超过结束时间该时长仍未触发，视为跨登录/跨实体残留操作。
     */
    private static final int STALE_OPERATION_TOLERANCE_TICK = 100;


    public static void serverTick(TickEvent.ServerTickEvent event) {
        MinecraftServer server = event.getServer();
        // 发送动画
        animationList.forEach(animation -> animation.sendAnimation(server));
        animationList.clear();
    }

    public static void playerTick(Player player) {
        String name = Name.get(player);
        DelayOperationWithAnimation delayOperationWithAnimation = playerCurrentOperationMap.get(name);
        if (delayOperationWithAnimation == null) return;
        // AI-Generated, 2026-10-18:
        // 玩家实体重建（重新登录 / 死亡重生）后，队列中的旧操作不应该再被补触发。
        // 若已经远远超过动画结束时间仍未触发，说明玩家在动画期间根本没有参与tick（离线/换实体），
        // 直接丢弃，否则会在刚进入游戏时自动释放弓箭/法杖的普通攻击或主动效果。
        // 保留一定的容差，避免极限攻速下窗口被压缩到0而产生误判。
        if (delayOperationWithAnimation.trigFlag
                && Tick.get() > delayOperationWithAnimation.endTick + STALE_OPERATION_TOLERANCE_TICK) {
            playerCurrentOperationMap.remove(name);
            return;
        }
        if (delayOperationWithAnimation.trigTick <= Tick.get() && delayOperationWithAnimation.trigFlag) {
            delayOperationWithAnimation.trig();
            delayOperationWithAnimation.trigFlag = false;
        }
        if (delayOperationWithAnimation.endTick <= Tick.get() && !delayOperationWithAnimation.trigFlag) {
            playerCurrentOperationMap.remove(name);
        }
    }

    public static int clientPlayerAnimationPlayingLeftTick = 0;

    public static void clientTick(TickEvent.ClientTickEvent event) {
        clientPlayerAnimationPlayingLeftTick = Math.max(0, clientPlayerAnimationPlayingLeftTick - 1);
    }
}
