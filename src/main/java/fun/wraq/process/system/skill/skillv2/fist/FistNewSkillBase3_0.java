package fun.wraq.process.system.skill.skillv2.fist;

import fun.wraq.common.Compute;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.MySound;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.process.func.DelayOperationWithAnimation;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.system.skill.skillv2.SkillV2;
import fun.wraq.process.system.skill.skillv2.SkillV2AllowReleaseAnyTime;
import fun.wraq.process.system.skill.skillv2.SkillV2BaseSkill;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * AI-Generated, 2026-12-12
 * 拳术 3 技能「腾空」：A 段（释放时）玩家沿位移向量上抛（初速 0.95，自然抛物线约 5 格），
 * 把前方 4 格、±60° 内的怪物抬到预测顶点下方 0.5 格并造成
 * {@code 1.0 + 0.10 * 技能等级} 倍伤害，同时开启 3 秒腾空窗口；
 * B 段（窗口内下一次左键）由 {@code AttackRequestC2SPacket} 拦截，交给 {@link #handleLeapAttack(Player)}：
 * 视线向下超过 45° 时视为下落砸击，**落地时**对 6 格内敌人造成
 * {@code 2.0 + 0.15 * 技能等级} 倍伤害并击飞 0.6 格，同时消耗敌人的「灵弹标记」，
 * 每消耗一层减少本技能 1 秒剩余冷却；其余方向为与 A 段同公式的路径位移伤害。
 */
public class FistNewSkillBase3_0 extends SkillV2BaseSkill implements SkillV2AllowReleaseAnyTime {

    /** A 段：判定距离（格） */
    public static final double UP_RANGE = 4.0;
    /** A 段：判定半角（度） */
    public static final double UP_HALF_ANGLE = 60;
    /** A 段/路径：基础倍率（最终为 1.0 + 0.10 * 技能等级） */
    public static final double UP_BASE_RATE = 1.0;
    /** A 段/路径：每级技能等级增加的倍率 */
    public static final double UP_EACH_LEVEL_RATE = 0.10;
    /** B 段：腾空窗口（3s） */
    public static final int LEAP_WINDOW_TICK = 60;
    /** B 段：下落砸击范围（格） */
    public static final double LAND_RANGE = 6.0;
    /** B 段：下落砸击基础倍率（最终为 2.0 + 0.15 * 技能等级） */
    public static final double LAND_BASE_RATE = 2.0;
    /** B 段：下落砸击每级技能等级增加的倍率 */
    public static final double LAND_EACH_LEVEL_RATE = 0.15;
    /** B 段：下落砸击击飞强度 */
    public static final double LAND_KNOCKBACK = 0.6;
    /** B 段：下落砸击的落地等待上限（3s = 60 tick），超时作废 */
    public static final int LAND_SETTLE_TIMEOUT_TICK = 60;
    /** 腾空初速（格/tick）：自然抛物线顶点约 5 格 */
    public static final double LEAP_MOTION = 0.95;
    /** 腾空预测顶点（格，用于把怪物抬到玩家顶点下方 0.5 格） */
    public static final double LEAP_APEX_OFFSET = 4.5;
    /** 腾空后左键播放的重击动画时长（knuckle_heavy_0 的 endTick） */
    public static final int FIST_LEAP_ANIMATION_TICK = 24;

    public FistNewSkillBase3_0(Component name, int cooldownTick, int manaCost, int professionType, int skillType, int serial) {
        super(name, cooldownTick, manaCost, professionType, skillType, serial);
    }

    /** A 段上勾（以及 B 段其他方向的路径伤害）倍率：{@code 1.0 + 0.10 * 技能等级}。 */
    public static double getUpRate(int skillLevel) {
        return UP_BASE_RATE + UP_EACH_LEVEL_RATE * skillLevel;
    }

    /** B 段下落砸击倍率：{@code 2.0 + 0.15 * 技能等级}。 */
    public static double getLandRate(int skillLevel) {
        return LAND_BASE_RATE + LAND_EACH_LEVEL_RATE * skillLevel;
    }

    @Override
    protected void releaseOperation(Player player) {
        DelayOperationWithAnimation.addToQueue(new DelayOperationWithAnimation(
                DelayOperationWithAnimation.Animation.fistNewSkillBase3_0, 6, 20, player, 1, 0) {
            @Override
            public void trig() {
                // 先在当前（地面）高度选取目标
                List<Mob> mobs = FistCombat.getMobsInFront(player, UP_RANGE, UP_HALF_ANGLE);
                double rate = getUpRate(getPlayerSkillLevel(player)) * (1 + getEnhanceRate(player));

                // 1) 位移向量上抛：只给一个向上的初速，不再传送/取消重力
                Vec3 motion = player.getDeltaMovement();
                Vec3 leap = new Vec3(motion.x, LEAP_MOTION, motion.z);
                player.setDeltaMovement(leap);
                Compute.sendMotionPacketToPlayer(player, leap);
                player.fallDistance = 0;

                // 2) 带起前方怪物 + 上勾伤害：玩家此刻还在地面，按预测顶点高度抬升
                double liftY = player.getY() + LEAP_APEX_OFFSET - 0.5;
                mobs.forEach(mob -> {
                    // 抬到略低于玩家腾空顶点的高度，符合「带起前方区域内的怪物一并腾空」
                    mob.setPos(mob.getX(), liftY, mob.getZ());
                    mob.setDeltaMovement(0, 0, 0);
                    mob.fallDistance = 0;
                    mob.hurtMarked = true;
                    Damage.causeRateAdDamageToMonsterWithCritJudge(player, mob, rate);
                });
                FistCombat.startLeap(player, LEAP_WINDOW_TICK);
                MySound.soundToNearPlayer(player, SoundEvents.PLAYER_ATTACK_SWEEP);
            }
        });
    }

    /**
     * 腾空窗口内的左键结算：位移 + 落地/路径伤害。调用方负责在之后 {@link FistCombat#endLeap(Player)}。
     * <p>
     * 向下分支不再即时结算，而是交给 {@link FistCombat#startPendingSlam} 在真正落地时结算，
     * 避免「人在 5 格高空、伤害却已经打到地面怪」的提前结算。
     */
    public static void handleLeapAttack(Player player) {
        SkillV2 skillV2 = getPlayerCurrentSkillByType(player, 3);
        double enhanceRate = skillV2 == null ? 0 : skillV2.getEnhanceRate(player);
        int skillLevel = skillV2 == null ? 0 : skillV2.getPlayerSkillLevel(player);
        Vec3 look = player.getLookAngle();
        // 视线向下超过 45° → 下落砸击
        boolean downward = look.y <= -Math.sin(Math.toRadians(45));
        if (downward) {
            Vec3 motion = new Vec3(look.x * 0.3, -1.2, look.z * 0.3);
            player.setDeltaMovement(motion);
            Compute.sendMotionPacketToPlayer(player, motion);
            player.fallDistance = 0;
            // 只施加向下速度，伤害与击飞在真正落地时由 ServerTick 结算
            FistCombat.startPendingSlam(player, LAND_RANGE, getLandRate(skillLevel), LAND_KNOCKBACK,
                    LAND_SETTLE_TIMEOUT_TICK);
            MySound.soundToNearPlayer(player, SoundEvents.PLAYER_ATTACK_SWEEP);
        } else {
            Vec3 motion = new Vec3(look.x * 1.5, Math.max(look.y, 0) * 0.6, look.z * 1.5);
            player.setDeltaMovement(motion);
            Compute.sendMotionPacketToPlayer(player, motion);
            player.fallDistance = 0;
            Vec3 center = player.position().add(look.scale(2));
            Compute.getNearMob(player.level(), center, 2.0).forEach(mob ->
                    Damage.causeRateAdDamageToMonsterWithCritJudge(player, mob,
                            getUpRate(skillLevel) * (1 + enhanceRate)));
            MySound.soundToNearPlayer(player, SoundEvents.PLAYER_ATTACK_SWEEP);
        }
        // 腾空后的这次左键统一播一次「重击」动画（重击的挥拳动作）：
        // 用 sendAnimation 直接广播、不进延迟队列，因此不占用动画槽、也不触发任何伤害逻辑
        DelayOperationWithAnimation.sendAnimation(player,
                DelayOperationWithAnimation.Animation.fistNewSkillBase1_0, 20, 1f);
        // 该动画不在队列里，需显式抑制待机补发，播完后再恢复待机（24 tick = knuckle_heavy_0 的 endTick）
        FistCombat.suppressIdleAnimation(player, FIST_LEAP_ANIMATION_TICK);
    }

    @Override
    protected List<Component> getSkillDescription(int level) {
        List<Component> components = new ArrayList<>();
        components.add(Te.s("腾空并带起前方", "4格", CustomStyle.styleOfFist, "、", "±60°",
                CustomStyle.styleOfFist, "内的敌人，造成",
                getRateDescription(UP_BASE_RATE, UP_EACH_LEVEL_RATE, level, CustomStyle.styleOfPower), "伤害。"));
        components.add(Te.s("随后", "3秒", CustomStyle.styleOfFist, "内的下一次", "左键",
                CustomStyle.styleOfFist, "会朝视线方向位移4格。"));
        components.add(Te.s("视线向下超过", "45°", CustomStyle.styleOfFist, "时视为下落砸击：",
                "落地时", CustomStyle.styleOfFist, "对",
                "6格", CustomStyle.styleOfFist, "内的敌人造成",
                getRateDescription(LAND_BASE_RATE, LAND_EACH_LEVEL_RATE, level, CustomStyle.styleOfPower),
                "伤害并击飞。"));
        components.add(Te.s("落地结算时，若范围内的敌人带有", "灵弹标记", CustomStyle.styleOfFist,
                "，则消耗其标记；每消耗一层，减少本技能", "1秒", CustomStyle.styleOfFist, "剩余冷却。"));
        components.add(ComponentUtils.getCritDamageInfluenceDescription());
        return components;
    }

    @Override
    protected int getEachLevelExManaCost() {
        return 5;
    }
}
