/** AI-Generated, 2026-12-12 */
package fun.wraq.entities.entities.skinmob;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * 玩家皮肤怪物的远程攻击 goal：三段式状态机（{@code IDLE → ANIMATING → COOLDOWN}），
 * 用 VMD 的 {@code bow_attack} 动作代替原版拉弓姿态。
 * <p>
 * <b>为什么不用原版 {@code startUsingItem} / {@code ArmPose.BOW_AND_ARROW}</b>：那套姿态是为玩家弓箭
 * 蓄力服务的，服务端要维护 {@code useItem} 状态（{@code LivingEntity#tick} 里每 tick 递减
 * {@code useItemRemainingTicks}），客户端才在 {@code PlayerRenderer#getArmPose} 里读到
 * {@code BOW_AND_ARROW}；而本实体不是玩家，其手臂姿态是我们自己在 {@code SkinMobRenderer} 里手写的。
 * 既然 VMD 自己的弓已经把「拉弓、撒放、收弓」烘焙成了 {@code bow_attack} 关键帧动画
 * （{@code assets/vmd/player_animation/bow_attack.json}），就没必要再维护一份原版蓄力状态：
 * 那份状态既不控制放箭时机（放箭时机由本类决定），又会在 {@code useItem} 被打断时让动画与逻辑错位。
 * <p>
 * <b>为什么不是「同 tick 播动画 + 放箭」</b>：动作资产的第 8 tick 才是撒放帧
 * （关键帧 tick 为 5 / 8 / 10 / 15，{@code endTick=15}、{@code stopTick=16}），
 * 玩家侧 {@code WraqBow.playShootAnimationAndHandleTrig} 也用
 * {@code new DelayOperationWithAnimation(Animation.bowAttack, 8, 10, ...)}，在 {@code trigTick = 8}
 * 才真正 {@code shoot}（{@code WraqBow.java:129-143}）。同 tick 放箭会让箭在「弓还没拉开」时就出膛，
 * 客户端看到的是一支凭空出现的箭。所以这里同样把放箭点定在动画第 8 tick。
 * <p>
 * <b>伤害不由本类计算</b>：箭的 {@code baseDamage} 会被 {@code MonsterAttackEvent} 整条链路丢弃并重算
 * （见 {@code VmdSkinMonster#ensureMobAttributes()} 的注释），本类只负责「把箭射出去」。
 * <p>
 * <b>为什么不用 {@code MyArrow}</b>：{@code MyArrow} 的构造器与字段硬绑 {@code Player}
 * （{@code MyArrow.java:56,64-93}），伤害只走 {@code Damage.causeDirectDamageToMob}（对玩家无效），
 * 且 {@code onHitEntity} 不触发 {@code LivingAttackEvent}——这套语义是给玩家弓用的，怪物套不上，
 * 所以继续用原版 {@link Arrow} + mob owner。
 */
public class SkinBowAttackGoal extends Goal {

    /** 播的玩家弓箭动作：{@code assets/vmd/player_animation/bow_attack.json}。 */
    private static final String BOW_ATTACK_ACTION = "bow_attack";

    /**
     * 放箭 tick：与资产撒放帧（keyframe tick = 8）以及玩家侧 {@code DelayOperationWithAnimation} 的
     * {@code trigTick = 8} 对齐。
     */
    private static final int RELEASE_TICK = 8;

    /**
     * 动作总长：资产 {@code stopTick = 16}，之后不会再有关键帧，姿态交还 {@code super.setupAnim}。
     * 到这一 tick 主动 {@code clearAction()}，避免同步字段里长期挂着一个已经播完的动作。
     */
    private static final int ANIM_LENGTH = 16;

    /**
     * 动作结束后的额外冷却（tick）。一个完整循环 = {@link #ANIM_LENGTH} 16 + 4 = 20 tick = 1 秒一发。
     * 取 4 而不是更大的值：16 tick 的动画本身已经是「拉弓 → 撒放 → 收弓」的完整节拍，
     * 再叠加一整个动作长度的冷却会让射击频率低到 2 秒一发，对 30 格射程的怪来说太弱。
     */
    private static final int COOLDOWN_TICKS = 4;

    /** 超出这个距离就重新寻路靠近（格）。比攻击半径 30 小，留出「边走边射」的余地。 */
    private static final double CHASE_DISTANCE_SQR = 20.0D * 20.0D;

    /** 初速：与 {@code WraqBow#getArrowSpeed()} 的 3 一致（{@code WraqBow.java:91-93}）。 */
    private static final float ARROW_SPEED = 3.0F;

    /** 散布：与玩家侧 {@code arrow.shoot(..., 3, 1)} 的 1 一致（{@code WraqBow.java:121-123}）。 */
    private static final float ARROW_SPREAD = 1.0F;

    /** 发射点相对眼睛的前移量：玩家侧 {@code Compute.getPlayerHandItemPos} 取 {@code pick(0.5, ...)}。 */
    private static final double HAND_FORWARD = 0.5D;

    /** 发射点相对眼睛的下移量：手比眼睛低，玩家侧由 {@code getHandHoldingItemAngle} 体现。 */
    private static final double HAND_DOWN = 0.2D;

    /** 三段式状态机。 */
    private enum Phase {
        /** 待机：等待「有目标 + 在射程内 + 有视线」。 */
        IDLE,
        /** 正在播 {@code bow_attack}，第 {@link #RELEASE_TICK} tick 放箭。 */
        ANIMATING,
        /** 动作已结束，等冷却归零。 */
        COOLDOWN
    }

    private final VmdSkinMonster mob;
    private final double speedModifier;
    private final double attackRadiusSqr;

    private Phase phase = Phase.IDLE;

    /** 进入 ANIMATING 之后经过的 tick 数（进入动画的那一 tick 为 0，之后每 tick +1）。 */
    private int animTick;

    /** COOLDOWN 阶段剩余 tick。 */
    private int cooldown;

    /** 寻路节流，避免每 tick 都重置路径。 */
    private int pathCooldown;

    public SkinBowAttackGoal(VmdSkinMonster mob, double speedModifier, float attackRadius) {
        this.mob = mob;
        this.speedModifier = speedModifier;
        this.attackRadiusSqr = (double) attackRadius * attackRadius;
        // 占用 MOVE + LOOK：与 WaterAvoidingRandomStrollGoal 的 MOVE 互斥，追击时不会被巡逻打断
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.mob.getTarget();
        if (!(target instanceof Player player)) {
            return false;
        }
        // 只打活着的、在射程内、且看得见的玩家（隔墙不起手）。
        // 冷却由 phase 表达：COOLDOWN 期间 goal 仍在运行，走的是 canContinueToUse，不会重新进来。
        return this.phase == Phase.IDLE
                && player.isAlive()
                && this.mob.distanceToSqr(player) <= this.attackRadiusSqr
                && this.mob.hasLineOfSight(player);
    }

    /**
     * 继续条件比 {@link #canUse()} 宽一点：只要目标还在（射程 + 4 格余量）就继续。
     * <p>
     * 这样玩家短暂躲到方块后时目标不会整个 goal 反复 start/stop（那会导致动画复位抖动），
     * 看不见时只走位靠近、不进入 {@link Phase#ANIMATING}；而<b>目标真的死了或消失了就立刻返回 false</b>，
     * 交给 {@link #stop()} 清动作——否则会出现「人已经死了，动画还在一本正经地放箭」的幽灵箭。
     */
    @Override
    public boolean canContinueToUse() {
        LivingEntity target = this.mob.getTarget();
        if (target == null || !target.isAlive()) {
            return false;
        }
        return this.mob.distanceToSqr(target) <= this.attackRadiusSqr + 16.0D;
    }

    @Override
    public void start() {
        this.phase = Phase.IDLE;
        this.animTick = 0;
        // 起手延迟由动画的前 8 tick 承担，这里不再额外等待
        this.cooldown = 0;
        this.pathCooldown = 0;
    }

    /**
     * 退出：清动作 + 停车。
     * <p>
     * 原版拉弓姿态已经不用了，所以这里<b>没有</b> {@code stopUsingItem()}；
     * 但动作必须显式 {@code clearAction()}，否则客户端会一直停在最后一帧（服务端 status 与客户端动画失联），
     * 而且下次 {@code playAction} 若刚好是同一个 id，靠 seq 变化重播是对的，但中间挂着旧动作会让
     * 「收招即 idle」的语义丢失。
     */
    @Override
    public void stop() {
        this.mob.getNavigation().stop();
        this.mob.clearAction();
        this.phase = Phase.IDLE;
        this.animTick = 0;
        this.cooldown = 0;
        this.pathCooldown = 0;
    }

    /** Goal 默认隔 tick 更新；这里需要每 tick 跑，否则放箭点与动画时序会被拉长一倍。 */
    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = this.mob.getTarget();
        if (target == null || !target.isAlive()) {
            // canContinueToUse 已经会拦，这里只是让状态机不依赖调用顺序
            return;
        }
        // 始终看着目标（瞄准；动作里的手臂方向由 bow_attack 覆盖，头部朝向仍由这里驱动）
        this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);

        boolean hasLineOfSight = this.mob.hasLineOfSight(target);
        this.updateMovement(target, !hasLineOfSight);

        switch (this.phase) {
            case ANIMATING -> this.tickAnimating(target, hasLineOfSight);
            case COOLDOWN -> this.tickCooldown();
            // IDLE 不做任何事，统一在下面判断是否起手
            case IDLE -> {
            }
        }
        // 冷却在同一 tick 归零后立刻接下一发：这样「前一发撒放 → 后一发撒放」正好 20 tick（1.0 秒）。
        // 若把起手留到下一 tick，实际间隔会变成 21 tick，和常量注释里的 16 + 4 = 20 对不上。
        if (this.phase == Phase.IDLE && hasLineOfSight) {
            this.beginAttack();
        }
    }

    /** COOLDOWN：递减到 0 回 IDLE。 */
    private void tickCooldown() {
        if (--this.cooldown <= 0) {
            this.cooldown = 0;
            this.phase = Phase.IDLE;
        }
    }

    /** IDLE → ANIMATING：播动作，计时归零。 */
    private void beginAttack() {
        this.mob.playAction(BOW_ATTACK_ACTION);
        this.phase = Phase.ANIMATING;
        this.animTick = 0;
    }

    /** ANIMATING：推进计时，第 {@link #RELEASE_TICK} tick 放箭，满 {@link #ANIM_LENGTH} 收招进冷却。 */
    private void tickAnimating(LivingEntity target, boolean hasLineOfSight) {
        this.animTick++;
        if (this.animTick == RELEASE_TICK) {
            // 撒放帧。再判一次目标：从起手到撒放之间有 8 tick，玩家可能刚好死掉 / 跑出射程。
            // 视线同理——动画已经开始就不中断（半截动画比「没射出去」更难看），但绝不对墙放箭。
            if (isTargetShootable(target) && hasLineOfSight) {
                this.shootArrow(target);
            }
        }
        if (this.animTick >= ANIM_LENGTH) {
            this.mob.clearAction();
            this.phase = Phase.COOLDOWN;
            this.cooldown = COOLDOWN_TICKS;
        }
    }

    /** 目标是否还值得吃这一箭（活着 + 仍在射程内）。 */
    private boolean isTargetShootable(LivingEntity target) {
        return target.isAlive() && this.mob.distanceToSqr(target) <= this.attackRadiusSqr;
    }

    /**
     * 走位：离得太远、或者看不见目标时才追击；进入 20 格且有视线就站定射击
     * （弓手不需要贴脸）。
     *
     * @param chaseAlways 是否无条件追击（视线被挡时为 true，避免站在墙后僵住）
     */
    private void updateMovement(LivingEntity target, boolean chaseAlways) {
        if (chaseAlways || this.mob.distanceToSqr(target) > CHASE_DISTANCE_SQR) {
            if (--this.pathCooldown <= 0) {
                this.pathCooldown = 20;
                this.mob.getNavigation().moveTo(target, this.speedModifier);
            }
        } else {
            this.mob.getNavigation().stop();
        }
    }

    /**
     * 射出一支原版箭，弹道口径照 {@code WraqBow#shoot} 而不是原版 {@code RangedBowAttackGoal}。
     * <p>
     * <b>发射点</b>：玩家侧用 {@code Compute.getPlayerHandItemPos(player, true)}，其实现是
     * {@code livingEntity.pick(0.5, 0, false).getLocation()} 再加上手部偏移
     * （{@code Compute.java:748-751}），即「眼睛沿视线前移 0.5 格 + 手相对眼睛的位移」。
     * 怪物没有 {@code getHandHoldingItemAngle} 那套（那是 {@code LivingEntity} 的玩家向偏移，这里不引），
     * 所以<b>怪物侧用眼位偏移代替</b>：眼睛前移 {@link #HAND_FORWARD}、下移 {@link #HAND_DOWN}。
     * <p>
     * <b>弹道</b>：{@code arrow.shoot(dx, dy, dz, 3, 1)}，初速与散布照 {@code WraqBow.java:121-123}，
     * <b>不做重力补偿</b>——玩家侧的 {@code shoot} 同样只把「目标点 - 起点」当方向，没有
     * {@code dy + 水平距离 * 0.2} 这种补正。
     * <p>
     * <b>noGravity</b>：玩家侧默认<b>不开</b>（箭有重力）。{@code WraqBow.shoot} 的默认重载在
     * {@code WraqBow.java:82-84} 传 {@code noGravity = false}；{@code summonArrow} 里
     * {@code arrow.setNoGravity(hasGravity())}（{@code WraqBow.java:123}，{@code hasGravity()} 恒返回 true，
     * 见 {@code :95-97}，那一行本身是个写反的 bug）会先把它设成 true，但随后在
     * {@code WraqBow.java:61} 又被 {@code myArrow.setNoGravity(noGravity)} 覆盖回 false；
     * 只有 {@code BowCurios5} 生效时才会把 {@code noGravity} 提为 true（{@code :58-60}）。
     * 所以怪物这边保持不调用 {@code setNoGravity}（默认 false，有重力），与玩家默认一致。
     * <p>
     * <b>音效</b>：玩家侧 {@code MySound.soundToNearPlayer} 只服务玩家，这里改成向附近玩家播放的
     * {@code level.playSound}。<b>伤害不在这里设置</b>——由 {@code MonsterAttackEvent} 按
     * {@code MobAttributes.attackDamage} 重算。
     */
    private void shootArrow(LivingEntity target) {
        Level level = this.mob.level();
        Vec3 from = this.arrowSpawnPos();
        Vec3 to = target.getEyePosition();
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double dz = to.z - from.z;

        Arrow arrow = new Arrow(level, this.mob);
        arrow.setPos(from.x, from.y, from.z);
        arrow.shoot(dx, dy, dz, ARROW_SPEED, ARROW_SPREAD);
        arrow.setOwner(this.mob);
        level.addFreshEntity(arrow);
        // 只播放给附近玩家（hostile 音源，客户端按 HOSTILE 音量设置处理）
        level.playSound(null, this.mob.getX(), this.mob.getY(), this.mob.getZ(),
                SoundEvents.ARROW_SHOOT, SoundSource.HOSTILE, 1.0F, 1.0F);
    }

    /**
     * 发射点：眼位前移 {@link #HAND_FORWARD}、下移 {@link #HAND_DOWN}。
     * <p>
     * 前移只取水平分量：视线带俯仰角时若直接沿视线前移，朝下射会让箭的出生点掉到脚边，
     * 朝上射会让箭从头顶冒出来——玩家侧手部偏移也基本是水平方向的。
     */
    private Vec3 arrowSpawnPos() {
        Vec3 eye = this.mob.getEyePosition();
        Vec3 look = this.mob.getLookAngle();
        double hx = look.x;
        double hz = look.z;
        double len = Math.sqrt(hx * hx + hz * hz);
        if (len < 1.0E-4D) {
            return eye.add(0.0D, -HAND_DOWN, 0.0D);
        }
        return eye.add(hx / len * HAND_FORWARD, -HAND_DOWN, hz / len * HAND_FORWARD);
    }
}
