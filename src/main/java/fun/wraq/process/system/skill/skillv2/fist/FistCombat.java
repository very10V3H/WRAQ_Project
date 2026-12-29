package fun.wraq.process.system.skill.skillv2.fist;

import fun.wraq.common.Compute;
import fun.wraq.common.equip.impl.FistWeapon;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.registry.MySound;
import fun.wraq.core.AttackEvent;
import fun.wraq.networking.ModNetworking;
import fun.wraq.networking.misc.ColoredGlowS2CPacket;
import fun.wraq.process.func.DelayOperationWithAnimation;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.func.particle.ParticleProvider;
import fun.wraq.process.system.buff.BuffSystem;
import fun.wraq.process.system.skill.skillv2.SkillV2;
import fun.wraq.process.system.skill.skillv2.network.FistOrbStateS2CPacket;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * AI-Generated, 2026-12-12
 * 第 4 套技能组「拳术」的服务端战斗状态集合，包含四部分互相独立的状态：
 * <ul>
 *     <li>被动「缠斗」：玩家 → 当前目标 → 层数，及最近命中 tick（只对拳类武器生效）；</li>
 *     <li>「灵弹标记」：目标被灵弹命中后的标记截止 tick（5s），供「重击」消耗增伤/必暴，
 *     以及「腾空」落地结算时消耗以缩减冷却；</li>
 *     <li>「腾空」窗口：玩家腾空后允许下一次左键位移/落地的截止 tick；</li>
 *     <li>「灵环」状态：玩家大招持续截止 tick，以及 4 颗环绕灵弹的轮转下标。</li>
 * </ul>
 * 所有状态都以原版 tick（{@link Tick#get()}）计时，读取时惰性判断是否过期，
 * 因此不需要额外的全局 tick 入口也不会泄漏语义上的过期状态。
 */
public class FistCombat {

    /** 被动层数上限基础值（技能 0 级）：上限 = 15 + 1 * 技能等级 */
    public static final int BASE_MAX_STACK = 15;
    /** 每级技能等级增加的层数上限 */
    public static final int PER_LEVEL_MAX_STACK = 1;
    /** 每层提供的攻速加成（+1%） */
    public static final double PER_STACK = 0.01;
    /** 被动层数保持窗口（3s = 60 tick），超时清空 */
    public static final int WINDOW_TICK = 60;
    /** 「灵弹标记」持续时间（5s = 100 tick） */
    public static final int MARK_DURATION_TICK = 100;
    /** 「灵环」环绕灵弹数量 */
    public static final int FINAL_ORB_COUNT = 4;
    /** 「灵环」状态同步半径（格）：同维度内该距离的玩家都能看到环绕灵弹 */
    public static final double ORB_SYNC_RANGE = 48;
    /** 被动「缠斗」层数 HUD 使用的图标（拳术被动技能图标） */
    public static final String PASSIVE_HUD_ICON = "skills/v2/fist/fist0_0";

    private static final Map<UUID, Map<UUID, Integer>> stacks = new HashMap<>();
    private static final Map<UUID, UUID> lastTarget = new HashMap<>();
    private static final Map<UUID, Integer> lastHitTick = new HashMap<>();

    private static final Map<UUID, Integer> markEndTick = new HashMap<>();
    /** 灵弹标记的施加者（mob uuid -> player uuid）：用于把「彩色发光」定向发给施加者并在他消耗/清除时收回 */
    private static final Map<UUID, UUID> markApplier = new HashMap<>();
    private static final Map<UUID, Integer> leapEndTick = new HashMap<>();
    /** 腾空落地后的坠落伤害豁免截止 tick */
    private static final Map<UUID, Integer> noFallEndTick = new HashMap<>();
    /** 腾空「下落砸击」待结算状态：玩家落地（或入水）时才结算范围伤害 */
    private static final Map<UUID, PendingSlam> pendingSlam = new HashMap<>();
    /** 普攻第二段（延迟 0.5× 伤害）待结算状态 */
    private static final Map<UUID, PendingSecondHit> pendingSecondHit = new HashMap<>();
    /** 空手拳术的循环待机动画是否已发送（只在「从有动作变为无动作」时补发一次） */
    private static final Set<UUID> idleSent = new HashSet<>();
    /** 队列外动画（腾空后的重击动画）播放期间抑制待机补发，到点后再恢复 */
    private static final Map<UUID, Integer> idleSuppressEndTick = new HashMap<>();
    /** 发送待机动画时对应的实体 id 与维度：用于在客户端实体重建后补发 */
    private static final Map<UUID, Integer> idleEntityId = new HashMap<>();
    private static final Map<UUID, ResourceKey<Level>> idleLevel = new HashMap<>();
    private static final Map<UUID, Integer> finalEndTick = new HashMap<>();
    private static final Map<UUID, Integer> finalNextOrb = new HashMap<>();
    /** 灵环开始时所在维度：换维度立即清除状态 */
    private static final Map<UUID, ResourceKey<Level>> finalLevel = new HashMap<>();

    // ---------------- 被动「缠斗」 ----------------

    /**
     * 是否拳术职业（professionType = 3）。拳术是空手职业，不再依赖特定武器。
     */
    public static boolean isFistPlayer(Player player) {
        return player != null && SkillV2.getProfessionType(player) == 3;
    }

    /**
     * 普攻（或「重击」）命中时叠加被动层数。仅拳术职业生效；换目标立即清零。
     */
    public static void onNormalAttackHit(Player player, Mob mob) {
        if (player == null || mob == null) {
            return;
        }
        if (!isFistPlayer(player)) {
            return;
        }
        UUID playerId = player.getUUID();
        UUID targetId = mob.getUUID();
        int tick = Tick.get();
        UUID last = lastTarget.get(playerId);
        Map<UUID, Integer> targetStacks = stacks.computeIfAbsent(playerId, key -> new HashMap<>());
        boolean switchTarget = !targetId.equals(last);
        boolean expired = tick - lastHitTick.getOrDefault(playerId, 0) > WINDOW_TICK;
        if (switchTarget || expired) {
            // 单体特化：换目标 / 超时，层数整体清零后重新开始
            targetStacks.clear();
        }
        // 层数上限随「缠斗」被动技能等级成长：15 + 1 * 技能等级
        int maxStack = getMaxStack(player);
        targetStacks.put(targetId, Math.min(maxStack, targetStacks.getOrDefault(targetId, 0) + 1));
        lastTarget.put(playerId, targetId);
        lastHitTick.put(playerId, tick);
        sendPassiveHud(player, targetStacks.getOrDefault(targetId, 0));
    }

    /**
     * 当前目标层数换算的攻速加成比例（每层 {@link #PER_STACK}，上限随被动等级成长）。
     * 非拳类武器、超时或未命中时恒为 0。
     */
    public static double getAttackSpeedBonus(Player player) {
        if (player == null) {
            return 0;
        }
        UUID playerId = player.getUUID();
        Integer tick = lastHitTick.get(playerId);
        if (tick == null) {
            return 0;
        }
        if (Tick.get() - tick > WINDOW_TICK) {
            clear(player);
            return 0;
        }
        UUID target = lastTarget.get(playerId);
        if (target == null) {
            return 0;
        }
        Map<UUID, Integer> targetStacks = stacks.get(playerId);
        if (targetStacks == null) {
            return 0;
        }
        return Math.min(getMaxStack(player), targetStacks.getOrDefault(target, 0)) * PER_STACK;
    }

    /**
     * 当前目标层数（用于描述/HUD 读取）。
     */
    public static int getStack(Player player) {
        if (player == null) {
            return 0;
        }
        UUID target = lastTarget.get(player.getUUID());
        Map<UUID, Integer> targetStacks = stacks.get(player.getUUID());
        if (target == null || targetStacks == null
                || Tick.get() - lastHitTick.getOrDefault(player.getUUID(), 0) > WINDOW_TICK) {
            return 0;
        }
        return Math.min(getMaxStack(player), targetStacks.getOrDefault(target, 0));
    }

    /**
     * 指定「缠斗」被动等级下的层数上限：{@code 15 + 1 * 技能等级}。
     */
    public static int getMaxStack(int skillLevel) {
        return BASE_MAX_STACK + PER_LEVEL_MAX_STACK * Math.max(0, skillLevel);
    }

    /**
     * 当前玩家的层数上限：读取当前装备的被动（技能槽 0）等级。
     * <p>
     * 不能再用固定常量：上限是 {@code 15 + 1 * 技能等级}，必须拿到玩家当前被动等级。
     * 这里通过 {@link SkillV2#getPlayerCurrentSkillByType(Player, int)} 取技能槽 0 的当前技能，
     * 再用 {@link SkillV2#getPlayerSkillLevel(Player)} 读等级；调用方都是已经确认过拳术职业的路径
     * （{@link #onNormalAttackHit} 先判 {@link #isFistPlayer}），因此技能槽 0 就是「缠斗」。
     * 未装备被动（如管理员清空技能）时回落到 0 级，即 15 层，避免出现 0 层上限把叠层完全锁死。
     */
    public static int getMaxStack(Player player) {
        if (player == null) {
            return BASE_MAX_STACK;
        }
        SkillV2 passive = SkillV2.getPlayerCurrentSkillByType(player, 0);
        return getMaxStack(passive == null ? 0 : passive.getPlayerSkillLevel(player));
    }

    public static void clear(Player player) {
        if (player == null) {
            return;
        }
        UUID playerId = player.getUUID();
        stacks.remove(playerId);
        lastTarget.remove(playerId);
        lastHitTick.remove(playerId);
        if (!player.level().isClientSide) {
            BuffSystem.removeEffectLastTime(player, PASSIVE_HUD_ICON);
        }
    }

    /**
     * 被动「缠斗」层数 HUD：图标为拳术被动技能图标，层数显示在图标角标上，
     * 每次叠加都刷新 3 秒的持续时间（与服务端保持窗口一致）。
     */
    public static void sendPassiveHud(Player player, int stack) {
        if (player == null || stack <= 0 || player.level().isClientSide) {
            return;
        }
        BuffSystem.sendEffectLastTime(player, PASSIVE_HUD_ICON, WINDOW_TICK, stack, false);
    }

    // ---------------- 「灵弹标记」 ----------------

    /**
     * 给目标挂「灵弹标记」，并把「彩色发光」定向同步给施加者（只有施加者能看到）。
     */
    public static void markTarget(Player applier, Mob mob, int durationTick) {
        if (mob == null) {
            return;
        }
        markEndTick.put(mob.getUUID(), Tick.get() + durationTick);
        if (applier instanceof ServerPlayer serverPlayer) {
            markApplier.put(mob.getUUID(), serverPlayer.getUUID());
            ModNetworking.sendToClient(
                    new ColoredGlowS2CPacket(mob.getId(), getFistGlowColor(), durationTick), serverPlayer);
        }
    }

    /**
     * 拳术主题色（琥珀金）。{@code Style#getColor()} 可能为 null，回落到硬编码的 0xFFB04A。
     */
    private static int getFistGlowColor() {
        TextColor color = CustomStyle.styleOfFist.getColor();
        return color == null ? 0xFFB04A : color.getValue();
    }

    /**
     * 收回某个目标身上的「彩色发光」（只发给当初的施加者）。
     */
    private static void clearTargetGlow(Mob mob) {
        UUID applierId = markApplier.remove(mob.getUUID());
        if (applierId == null || mob.level().getServer() == null) {
            return;
        }
        ServerPlayer applier = mob.level().getServer().getPlayerList().getPlayer(applierId);
        if (applier != null) {
            ModNetworking.sendToClient(new ColoredGlowS2CPacket(mob.getId(), 0, 0), applier);
        }
    }

    public static boolean hasMark(Mob mob) {
        if (mob == null) {
            return false;
        }
        Integer endTick = markEndTick.get(mob.getUUID());
        if (endTick == null) {
            return false;
        }
        if (Tick.get() > endTick) {
            markEndTick.remove(mob.getUUID());
            // 客户端发光会按 durationTick 自行到期，这里只清服务端记录
            markApplier.remove(mob.getUUID());
            return false;
        }
        return true;
    }

    /**
     * 消耗标记（「重击」增伤 / 「腾空」落地缩减冷却后调用）。返回是否确实消耗了一层有效标记。
     * 消耗时同步收回施加者客户端上的彩色发光。
     */
    public static boolean consumeMark(Mob mob) {
        if (!hasMark(mob)) {
            return false;
        }
        markEndTick.remove(mob.getUUID());
        clearTargetGlow(mob);
        return true;
    }

    // ---------------- 「腾空」窗口 ----------------

    public static void startLeap(Player player, int durationTick) {
        if (player == null) {
            return;
        }
        leapEndTick.put(player.getUUID(), Tick.get() + durationTick);
    }

    public static boolean isInLeapWindow(Player player) {
        if (player == null) {
            return false;
        }
        Integer endTick = leapEndTick.get(player.getUUID());
        if (endTick == null) {
            return false;
        }
        if (Tick.get() > endTick) {
            endLeap(player);
            return false;
        }
        return true;
    }

    /**
     * 结束腾空：清空坠落下坠距离、给 20 tick 的坠落伤害豁免，并同步一次速度。
     * 同时覆盖「左键位移后」与「3 秒超时 / 死亡」两条路径。
     */
    public static void endLeap(Player player) {
        if (player == null) {
            return;
        }
        UUID playerId = player.getUUID();
        leapEndTick.remove(playerId);
        player.setNoGravity(false);
        player.fallDistance = 0;
        // 腾空结束时玩家从空中落地，豁免 20 tick 的坠落伤害
        noFallEndTick.put(playerId, Tick.get() + 20);
        if (player instanceof ServerPlayer serverPlayer) {
            Compute.sendMotionPacketToPlayer(serverPlayer, serverPlayer.getDeltaMovement());
        }
    }

    // ---------------- 腾空「下落砸击」待结算 ----------------

    /**
     * 下落砸击的参数与过期时间；玩家真正落地（或入水）时按该参数结算一次范围伤害。
     */
    private static final class PendingSlam {
        private final double range;
        private final double rate;
        private final double knockback;
        private final int expireTick;
        private final ResourceKey<Level> level;

        private PendingSlam(double range, double rate, double knockback, int expireTick,
                            ResourceKey<Level> level) {
            this.range = range;
            this.rate = rate;
            this.knockback = knockback;
            this.expireTick = expireTick;
            this.level = level;
        }
    }

    /**
     * 登记一次「下落砸击」待结算：点击时只施加向下速度，真正的高倍率范围伤害 + 击飞
     * 在玩家落地（或入水）时由 {@link #handleServerTick} 以玩家当前位置结算。
     */
    public static void startPendingSlam(Player player, double range, double rate, double knockback,
                                        int durationTick) {
        if (player == null) {
            return;
        }
        pendingSlam.put(player.getUUID(), new PendingSlam(range, rate, knockback,
                Tick.get() + durationTick, player.level().dimension()));
    }

    private static void resolvePendingSlam(ServerPlayer player, PendingSlam slam) {
        SkillV2 skillV2 = SkillV2.getPlayerCurrentSkillByType(player, 3);
        double enhanceRate = skillV2 == null ? 0 : skillV2.getEnhanceRate(player);
        int consumedMarks = 0;
        for (Mob mob : Compute.getNearMob(player.level(), player.position(), slam.range)) {
            Damage.causeRateAdDamageToMonsterWithCritJudge(player, mob, slam.rate * (1 + enhanceRate));
            knockBack(player, mob, slam.knockback);
            // 落地结算时消耗范围内的「灵弹标记」：每消耗一层，减少「腾空」1 秒剩余冷却。
            // 冷却读写统一走 SkillV2.decreaseSkillCooldownTick：它会同时裁到 0 并给客户端发剩余冷却包。
            if (consumeMark(mob)) {
                consumedMarks++;
            }
        }
        if (consumedMarks > 0 && skillV2 != null) {
            SkillV2.decreaseSkillCooldownTick(player, skillV2, Tick.s(consumedMarks));
        }
        ParticleProvider.createSingleParticleToNearPlayer(player, player.level(), player.position(),
                ParticleTypes.EXPLOSION);
        MySound.soundToNearPlayer(player, SoundEvents.GENERIC_EXPLODE);
    }

    // ---------------- 普攻第二段（延迟结算） ----------------

    /**
     * 普攻第二段：第一段结算后再延迟（按攻速缩放的）若干个 tick 结算的 0.5× 伤害。
     * <p>
     * 延迟量由调用方（{@code AttackRequestC2SPacket}）用与第一段 trigTick 完全相同的缩放系数折算后传入，
     * 因此两段间隔不再固定为 4 tick：攻速 1.0 时为 4，攻速 2.0 时约为 2，下限 1 tick。
     */
    private static final class PendingSecondHit {
        private final UUID targetId;
        private final double rate;
        /** 第二段挥击音效：与第一段普攻使用同一音源/音量/音调（由点击时是否首段决定弱音/强音） */
        private final SoundEvent attackSound;
        private final int fireTick;
        private final int expireTick;

        private PendingSecondHit(UUID targetId, double rate, SoundEvent attackSound, int fireTick,
                                 int expireTick) {
            this.targetId = targetId;
            this.rate = rate;
            this.attackSound = attackSound;
            this.fireTick = fireTick;
            this.expireTick = expireTick;
        }
    }

    /** 拳术普攻第一段的触发 tick（相对点击，缩放前基准值）：0.2s 提前，第一段在缩放后的 tick 结算 */
    public static final int FIRST_HIT_TRIG_TICK = 4;
    /** 拳术普攻第二段相对点击的 tick（缩放前基准值）：攻速 1.0 时对应点击后第 8 tick */
    public static final int SECOND_HIT_TICK = 8;
    /**
     * 第二段相对第一段 trig 的延迟基准值：点击后 8 tick - 第一段 4 tick = 4 tick。
     * <p>
     * 该常量只是「缩放前」的基准，实际延迟由 {@code AttackRequestC2SPacket} 用与第一段 trigTick
     * 相同的系数（{@link fun.wraq.process.func.DelayOperationWithAnimation#getScaledDeltaTick}）
     * 折算后传入 {@link #startPendingSecondHit}，传入值不小于 1。
     */
    public static final int SECOND_HIT_DELAY_TICK = SECOND_HIT_TICK - FIRST_HIT_TRIG_TICK;
    /** 第二段的最迟丢弃 tick（安全网，避免残留状态） */
    public static final int SECOND_HIT_EXPIRE_TICK = 30;

    /**
     * 登记普攻第二段：{@code delayTick} 个 tick 后按目标 uuid 重新取实体结算一次伤害。
     * 同一个 tick 内还会播放第二段挥击音效，保证两段音效与两段伤害判定一一对应。
     *
     * @param delayTick   相对第一段结算 tick 的延迟（由调用方按攻速缩放，且保证不低于 1）
     * @param attackSound 第二段音效，由调用方传入与第一段完全相同的音源
     */
    public static void startPendingSecondHit(Player player, Mob target, double rate, int delayTick,
                                             SoundEvent attackSound) {
        if (player == null || target == null) {
            return;
        }
        int tick = Tick.get();
        pendingSecondHit.put(player.getUUID(), new PendingSecondHit(target.getUUID(), rate, attackSound,
                tick + delayTick, tick + SECOND_HIT_EXPIRE_TICK));
    }

    private static void resolvePendingSecondHit(ServerPlayer player, PendingSecondHit secondHit) {
        // AI-Generated, 2026-12-13 第二段挥击音效：与第二段伤害判定同一 tick 播放
        // （延迟已按攻速缩放，攻速 1.0 时为发招后第 8 tick），
        // 即使目标已死亡/失效也照常播放，保证普攻的音效节奏始终是前后两段。
        MySound.soundToNearPlayer(player, secondHit.attackSound);
        if (!(player.serverLevel().getEntity(secondHit.targetId) instanceof Mob mob)
                || !mob.isAlive() || !Compute.isWraqMob(mob)) {
            return;
        }
        AttackEvent.attackToMonsterWithCritRateJudge(mob, player, secondHit.rate, true);
    }

    // ---------------- 「灵环」状态 ----------------
    public static void startFinal(Player player, int durationTick) {
        if (player == null) {
            return;
        }
        int endTick = Tick.get() + durationTick;
        finalEndTick.put(player.getUUID(), endTick);
        finalNextOrb.put(player.getUUID(), 0);
        finalLevel.put(player.getUUID(), player.level().dimension());
        broadcastOrbState(player, endTick);
    }

    public static void endFinal(Player player) {
        if (player == null) {
            return;
        }
        UUID playerId = player.getUUID();
        boolean wasActive = finalEndTick.remove(playerId) != null;
        finalNextOrb.remove(playerId);
        finalLevel.remove(playerId);
        if (wasActive) {
            broadcastOrbState(player, 0);
        }
    }

    public static boolean isFinalActive(Player player) {
        if (player == null) {
            return false;
        }
        UUID playerId = player.getUUID();
        Integer endTick = finalEndTick.get(playerId);
        if (endTick == null) {
            return false;
        }
        ResourceKey<Level> startLevel = finalLevel.get(playerId);
        if (startLevel != null && !startLevel.equals(player.level().dimension())) {
            // 换维度：立即结束（客户端也会因为维度不符而停止渲染）
            endFinal(player);
            return false;
        }
        if (Tick.get() > endTick) {
            endFinal(player);
            return false;
        }
        return true;
    }

    /**
     * 把「灵环」状态广播给同维度 48 格内的玩家（含自己），供客户端渲染 4 颗环绕灵弹。
     * endTick 为 0 表示立即结束。
     */
    private static void broadcastOrbState(Player player, int endTick) {
        if (player.level().isClientSide) {
            return;
        }
        FistOrbStateS2CPacket packet = new FistOrbStateS2CPacket(player.getId(), endTick);
        double rangeSqr = ORB_SYNC_RANGE * ORB_SYNC_RANGE;
        for (Player target : player.level().players()) {
            if (target.distanceToSqr(player) <= rangeSqr) {
                ModNetworking.sendToClient(packet, (ServerPlayer) target);
            }
        }
    }

    /**
     * 取当前轮转到的环绕灵弹下标（0..3）并推进到下一颗。
     */
    public static int getNextOrbIndex(Player player) {
        if (player == null) {
            return 0;
        }
        int index = finalNextOrb.getOrDefault(player.getUUID(), 0) % FINAL_ORB_COUNT;
        finalNextOrb.put(player.getUUID(), (index + 1) % FINAL_ORB_COUNT);
        return index;
    }

    // ---------------- 共用战斗辅助 ----------------

    /**
     * 前方扇形（水平面上 ±halfAngleDegree）内、距离不超过 range 的存活 VMD 怪物，按距离升序。
     */
    public static List<Mob> getMobsInFront(Player player, double range, double halfAngleDegree) {
        List<Mob> result = new ArrayList<>();
        if (player == null) {
            return result;
        }
        Vec3 look = player.getLookAngle();
        Vec3 lookHorizontal = new Vec3(look.x, 0, look.z);
        if (lookHorizontal.lengthSqr() < 1.0E-4) {
            lookHorizontal = new Vec3(0, 0, 1);
        }
        lookHorizontal = lookHorizontal.normalize();
        double cosLimit = Math.cos(Math.toRadians(halfAngleDegree));
        List<Mob> candidates = player.level().getEntitiesOfClass(Mob.class,
                player.getBoundingBox().inflate(range, 3.0, range));
        for (Mob mob : candidates) {
            if (!mob.isAlive() || !Compute.isWraqMob(mob)) {
                continue;
            }
            Vec3 offset = mob.position().subtract(player.position());
            if (Math.abs(offset.y) > 3.0) {
                continue;
            }
            Vec3 offsetHorizontal = new Vec3(offset.x, 0, offset.z);
            double distance = offsetHorizontal.length();
            if (distance > range) {
                continue;
            }
            if (distance > 1.0E-4
                    && offsetHorizontal.normalize().dot(lookHorizontal) < cosLimit) {
                continue;
            }
            result.add(mob);
        }
        result.sort(Comparator.comparingDouble(mob -> mob.distanceToSqr(player)));
        return result;
    }

    /**
     * 前方扇形内距离最近的一个目标，没有则返回 null。
     */
    public static Mob getNearestMobInFront(Player player, double range, double halfAngleDegree) {
        List<Mob> mobs = getMobsInFront(player, range, halfAngleDegree);
        return mobs.isEmpty() ? null : mobs.get(0);
    }

    /**
     * 轻击退：沿「玩家 → 目标」水平方向推开，并同步速度到客户端。
     */
    public static void knockBack(Player player, Mob mob, double strength) {
        if (player == null || mob == null) {
            return;
        }
        Vec3 offset = mob.position().subtract(player.position());
        Vec3 horizontal = new Vec3(offset.x, 0, offset.z);
        if (horizontal.lengthSqr() < 1.0E-4) {
            Vec3 look = player.getLookAngle();
            horizontal = new Vec3(look.x, 0, look.z);
        }
        if (horizontal.lengthSqr() < 1.0E-4) {
            return;
        }
        mob.setDeltaMovement(horizontal.normalize().scale(strength).add(0, 0.12, 0));
        mob.hurtMarked = true;
    }

    // ---------------- 过期清理（ServerTick 入口） ----------------

    /**
     * 服务端每 tick 清理过期的灵弹标记 / 腾空窗口 / 灵环状态 / 被动层数。
     * 其中「腾空窗口超时未点击」会按设计返还 50% 冷却。
     */
    public static void handleServerTick(MinecraftServer server) {
        if (server == null) {
            return;
        }
        int tick = Tick.get();
        markEndTick.entrySet().removeIf(entry -> tick > entry.getValue());
        // 标记已过期的目标不再需要记录施加者（客户端发光自行到期）
        markApplier.keySet().removeIf(mobId -> !markEndTick.containsKey(mobId));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID playerId = player.getUUID();
            Integer leapEnd = leapEndTick.get(playerId);
            if (leapEnd != null) {
                if (!player.isAlive() || player.isDeadOrDying()) {
                    // 腾空期间死亡：立即恢复重力，避免复活后仍在飘
                    endLeap(player);
                } else if (tick > leapEnd) {
                    // 超时未点击：正常下落，无第二次伤害，返还 50% 冷却
                    endLeap(player);
                    SkillV2 skillV2 = SkillV2.getPlayerCurrentSkillByType(player, 3);
                    if (skillV2 instanceof FistNewSkillBase3_0) {
                        SkillV2.decreaseSkillCooldownTick(player, skillV2, skillV2.cooldownTick / 2);
                    }
                } else {
                    // 自然上抛期间持续清空坠落距离，避免落地摔伤（不再强制滞空/回拉）
                    player.fallDistance = 0;
                }
            }
            // 腾空下落砸击：落地/入水时按当前位置结算；超时、死亡、换维度则作废
            PendingSlam slam = pendingSlam.get(playerId);
            if (slam != null) {
                boolean slamChangedLevel = !slam.level.equals(player.level().dimension());
                if (!player.isAlive() || player.isDeadOrDying() || slamChangedLevel
                        || tick > slam.expireTick) {
                    pendingSlam.remove(playerId);
                } else if (player.onGround() || player.isInWater()) {
                    resolvePendingSlam(player, slam);
                    pendingSlam.remove(playerId);
                } else {
                    // 下落途中持续清空坠落距离，保证落地不被摔伤
                    player.fallDistance = 0;
                }
            }
            // 普攻第二段：到达 fireTick 时按目标 uuid 取实体结算；死亡/超时则丢弃。
            // AI-Generated, 2026-12-13 用 >= 而不是 ==：本方法在 ServerTickEvent.START 里执行，
            // 而登记（startPendingSecondHit）发生在同一 tick 稍后的玩家 tick 中，因此 fireTick 最早也在
            // 下一个 tick 才会被检查到；用 >= 可以在服务器卡顿/玩家重登导致检查漏拍时立即补结算，
            // 同时 secondDelay 有 Math.max(1, ...) 下限，绝不会出现与第一段同 tick 结算（fireTick == 登记 tick）的情况。
            PendingSecondHit secondHit = pendingSecondHit.get(playerId);
            if (secondHit != null) {
                if (!player.isAlive() || player.isDeadOrDying() || tick > secondHit.expireTick) {
                    pendingSecondHit.remove(playerId);
                } else if (tick >= secondHit.fireTick) {
                    resolvePendingSecondHit(player, secondHit);
                    pendingSecondHit.remove(playerId);
                }
            }
            // 腾空结束后的坠落伤害豁免维护
            Integer noFallEnd = noFallEndTick.get(playerId);
            if (noFallEnd != null) {
                if (tick > noFallEnd) {
                    noFallEndTick.remove(playerId);
                } else {
                    player.fallDistance = 0;
                }
            }
            Integer finalEnd = finalEndTick.get(playerId);
            ResourceKey<Level> startLevel = finalLevel.get(playerId);
            boolean changedLevel = startLevel != null && !startLevel.equals(player.level().dimension());
            if (finalEnd != null
                    && (tick > finalEnd || changedLevel || player.isDeadOrDying() || !player.isAlive())) {
                endFinal(player);
            }
            if ((player.isDeadOrDying() || !player.isAlive()) && lastHitTick.containsKey(playerId)) {
                clear(player);
            }
            Integer lastHit = lastHitTick.get(playerId);
            if (lastHit != null && tick - lastHit > WINDOW_TICK) {
                clear(player);
            }
            updateFistIdleAnimation(player, playerId);
        }
        // 离线/换号残留的腾空状态（每 20 tick 清一次，避免 map 泄漏）
        if (tick % 20 == 0) {
            leapEndTick.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
            noFallEndTick.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
            pendingSlam.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
            idleSent.removeIf(id -> server.getPlayerList().getPlayer(id) == null);
            idleEntityId.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
            idleLevel.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
            idleSuppressEndTick.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
            pendingSecondHit.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        }
    }

    /**
     * 队列外动画（腾空后的重击动画）播放期间抑制待机：时长结束后自动补发循环待机。
     */
    public static void suppressIdleAnimation(Player player, int durationTick) {
        if (player == null) {
            return;
        }
        UUID playerId = player.getUUID();
        idleSuppressEndTick.put(playerId, Tick.get() + durationTick);
        // 播放期间动画由该包替换，结束后需要重新补发待机
        idleSent.remove(playerId);
        idleEntityId.remove(playerId);
        idleLevel.remove(playerId);
    }

    /**
     * 空手拳术的待机动画：满足条件且当前没有延迟动画操作时补发一次循环待机；
     * 有动作（普攻/技能动画）时只把「已发送」标记清零，等动作结束再补发；
     * 条件不再满足（换职业 / 手持物品 / 死亡）时发送 "none" 清除动画。
     * <p>
     * 客户端实体被重建（重新登录 / 死亡重生 / 换维度）时 PAL 动画层会丢失，
     * 因此额外记录实体 id 与维度，发现不一致时补发一次。
     */
    private static void updateFistIdleAnimation(ServerPlayer player, UUID playerId) {
        // 队列外的动画（腾空后的重击动画）正在播放：先不要用待机把它覆盖掉
        Integer idleSuppressEnd = idleSuppressEndTick.get(playerId);
        if (idleSuppressEnd != null) {
            if (Tick.get() <= idleSuppressEnd) {
                return;
            }
            idleSuppressEndTick.remove(playerId);
        }
        boolean idleCondition = isFistPlayer(player)
                && player.getMainHandItem().getItem() instanceof FistWeapon
                && !player.isDeadOrDying();
        if (!idleCondition) {
            if (idleSent.remove(playerId)) {
                DelayOperationWithAnimation.sendAnimation(player,
                        DelayOperationWithAnimation.ANIMATION_NONE, 0, 1f);
            }
            idleEntityId.remove(playerId);
            idleLevel.remove(playerId);
            return;
        }
        if (DelayOperationWithAnimation.hasActiveOperation(player)
                || fun.wraq.process.system.skill.skillv2.SkillCharge.active(player)) {
            // 有动作播放中：动画已由动作包替换，等它结束后再补待机
            idleSent.remove(playerId);
            idleEntityId.remove(playerId);
            idleLevel.remove(playerId);
            return;
        }
        boolean clientEntityLost = idleEntityId.getOrDefault(playerId, -1) != player.getId()
                || !player.level().dimension().equals(idleLevel.get(playerId));
        if (idleSent.contains(playerId) && !clientEntityLost) {
            return;
        }
        idleSent.add(playerId);
        idleEntityId.put(playerId, player.getId());
        idleLevel.put(playerId, player.level().dimension());
        DelayOperationWithAnimation.sendAnimation(player,
                DelayOperationWithAnimation.Animation.fistIdle, 100, 1f);
    }
}
