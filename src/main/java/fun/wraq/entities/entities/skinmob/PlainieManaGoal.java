/** AI-Generated, 2026-12-12 */
package fun.wraq.entities.entities.skinmob;

import fun.wraq.events.mob.MobSkillUtil;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;
import java.util.function.DoubleSupplier;

/**
 * 「普莱尼」的法球攻击 goal（玩家 &gt; 4 格、≤ 30 格时使用）。
 * <p>
 * <b>时间轴</b>（一个循环 {@link #ATTACK_INTERVAL_TICKS} = 12.5 tick ≈ 0.625 秒，
 * 即 {@link #ATTACKS_PER_SECOND} = 1.6 次/秒，与 {@link PlainieMeleeGoal} 同频率）：
 * <ol>
 *     <li>第 0 tick 起手：{@code startDelayedAction("mana_attack", 10, ...)}，客户端开始播施法动画；</li>
 *     <li>第 10 tick 释放：{@code mana_attack} 的第二个关键帧就在 tick 10，是「法球离手」的时刻；</li>
 *     <li>第 12.5 tick 下一次起手：{@code playAction} 递增 seq，直接打断上一次没播完的施法；</li>
 *     <li>没能接上下一次起手时，第 {@link #ANIM_LENGTH} tick 主动 {@code clearAction()} 交还姿态。</li>
 * </ol>
 * <b>于是「手上动作几乎不停」是预期结果</b>：周期 12.5 tick 比动画 21 tick 短，
 * 出手帧 10 tick 之后只剩 2.5 tick 就又要抬手了。需求明确接受这一点，
 * 不要为了「让动作播完」把周期拉长到 21 tick 以上。
 * <p>
 * <b>为什么用 double 累加器</b>：12.5 不是整数 tick，取整会破坏 1.6 次/秒；
 * 详见 {@link #ATTACK_INTERVAL_TICKS}。
 * <p>
 * <b>法球改成「以玩家为目标」的重载</b>（{@code MobSkillUtil} 第 55~57 行的签名）：
 * <pre>
 * public static ManaArrow shootManaProjectile(Mob caster, Player target, boolean hasWindup,
 *                                             float speed, double baseDamage, Style style,
 *                                             double manaPenetration, double manaPenetration0)
 * </pre>
 * 旧版传的是 {@code mob.getYRot() / mob.getXRot()}（{@code (Mob, float yaw, float pitch, ...)} 重载，
 * 第 73~75 行）。身体朝向是 {@code LookControl} 平滑插值出来的，出手那一 tick 还没转到玩家身上，
 * 弹道于是整体歪掉（玩家绕背时几乎必空）。新重载在 {@code hasWindup == false} 时走
 * {@code rotationTo(caster, target)}（第 65 行调用，实现在第 128~136 行）：
 * 水平角 = {@code atan2(target.z - caster.z, target.x - caster.x)} 换算成 MC 的 yaw，
 * 俯仰角 = 以「玩家眼睛与脚底的中点」减去「施法者眼睛高度」求 atan2，即内部自己算好了瞄准方向，
 * 不再依赖实体当前朝向。
 * <p>
 * <b>{@code hasWindup} 必须传 false</b>：true 会进 {@code startWindup(...)}（第 61~64 行调用，
 * 实现在第 91~102 行），里面 {@code caster.setNoAi(true)}（第 99 行）把实体彻底冻结 10 tick，
 * 和本实体的 goal 系统打架（NoAI 期间 goal 不跑，收招计时被冻住，并可能留下半截动画）。
 * 那一套是给「没有动作层、只能靠 NoAI 停身位」的实例 Boss 用的；本实体有动作层 + goal，必须走立即发射。
 * <p>
 * <b>旗标只有 {@link Goal.Flag#LOOK}</b>：走位交给 {@link PlainieKiteGoal}（它独占
 * {@link Goal.Flag#MOVE}），攻击只占用朝向，二者可以同时进行。
 * 因此本 goal <b>完全不碰 {@code getNavigation()}</b>——旧版那个「离得太远就自己追击」的
 * {@code updateMovement} 已经删掉，否则每 20 tick 就会把走位 goal 刚算好的路径清掉。
 */
public class PlainieManaGoal extends Goal {

    /** 施法动作：{@code assets/vmd/player_animation/mana_attack.json}。 */
    private static final String ACTION_ID = "mana_attack";

    /** 释放 tick：资产里第二个关键帧在 tick 10，是「法球离手」的时刻。 */
    private static final int RELEASE_TICK = 10;

    /** 动作总长：资产 {@code stopTick = 21}。超过这个长度没收招就主动清掉动作（见类注释）。 */
    private static final int ANIM_LENGTH = 21;

    /** 目标攻速（次/秒）。与 {@link PlainieMeleeGoal} 一致，近战与法球同频率。 */
    private static final double ATTACKS_PER_SECOND = 1.6;

    /**
     * 攻击周期（tick）= 20 / 1.6 = <b>12.5</b>。
     * <p>
     * 12.5 不是整数，所以冷却必须用 double 累加器（{@link #cooldown}）：
     * 每 tick 减 1，到点起手后 {@code += ATTACK_INTERVAL_TICKS}，小数部分滚到下一轮。
     */
    private static final double ATTACK_INTERVAL_TICKS = 20.0 / ATTACKS_PER_SECOND;

    /** 近战接手距离（格）：玩家 ≤ 4 格时交给 {@link PlainieMeleeGoal}，本 goal 不起手。 */
    private static final double MIN_RANGE = 4.0D;
    private static final double MIN_RANGE_SQR = MIN_RANGE * MIN_RANGE;

    /** 施法距离上限（格）。与实体的 FOLLOW_RANGE = 30 对齐，避免「看得见却打不到」。 */
    private static final double MAX_RANGE = 30.0D;
    private static final double MAX_RANGE_SQR = MAX_RANGE * MAX_RANGE;

    /** 法球初速：与 {@code PlainInstance} 的慢速生机法球（0.5）接近，Boss 的法球应当看得见、躲得掉。 */
    private static final float PROJECTILE_SPEED = 0.6F;

    /** 法球基础伤害（点）：需求指定 150，与近战的 150 对齐。 */
    private static final double BASE_DAMAGE = 150.0D;

    /** 法术穿透（不填）：与旧版一致，Boss 法球不吃穿透。 */
    private static final double MANA_PENETRATION = 0.0D;
    private static final double MANA_PENETRATION_0 = 0.0D;

    /** 当前是否正在播施法动作的计时；-1 表示「已经收招 / 没在播」。 */
    private static final int NO_ACTION = -1;

    private final VmdSkinMonster mob;
    private final DoubleSupplier baseDamage;
    private final Style style;

    /**
     * 冷却累加器（tick）。刻意<b>不是</b> int：见 {@link #ATTACK_INTERVAL_TICKS}。
     * 初始化为 0，首 tick 就会起手。
     */
    private double cooldown;

    /** 起手之后经过的 tick 数；{@link #NO_ACTION} 表示当前没有正在播的施法动作。 */
    private int actionTicks = NO_ACTION;

    public PlainieManaGoal(VmdSkinMonster mob) {
        this(mob, () -> BASE_DAMAGE, CustomStyle.styleOfPlain);
    }

    public PlainieManaGoal(VmdSkinMonster mob, DoubleSupplier baseDamage, Style style) {
        this.mob = mob;
        this.baseDamage = baseDamage;
        this.style = style;
        // 只占 LOOK：MOVE 留给 PlainieKiteGoal，走位与施法才能同时进行（见类注释）
        this.setFlags(EnumSet.of(Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.mob.getTarget();
        return target instanceof Player player && this.canCast(player);
    }

    /**
     * 继续条件：目标活着且仍在 (4, 30] 格内。
     * <p>
     * <b>不再留「+4 格」的宽容</b>：周期 12.5 tick 本来就会打断动画，
     * 半截施法被取消是可接受的；而且宽容区会和近战的距离区间重叠，
     * 两个 goal 抢同一个 LOOK 旗标只会互相顶掉。
     */
    @Override
    public boolean canContinueToUse() {
        LivingEntity target = this.mob.getTarget();
        if (target == null || !target.isAlive()) {
            return false;
        }
        double distanceSqr = this.mob.distanceToSqr(target);
        return distanceSqr > MIN_RANGE_SQR && distanceSqr <= MAX_RANGE_SQR;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    /**
     * 退出：清动作 + 取消待执行回调（否则会「人已经跑了还在原地放法球」，
     * 而且同步字段里的动作 id 会一直挂着，手臂僵在施法最后一帧）。
     * <p>
     * 不重置 {@link #cooldown}（重新进入射程就该立刻能出手），
     * <b>也不碰 {@code getNavigation()}</b>：MOVE 由 {@link PlainieKiteGoal} 独占。
     */
    @Override
    public void stop() {
        this.mob.clearAction();
        this.mob.cancelDelayedAction();
        this.actionTicks = NO_ACTION;
    }

    @Override
    public void tick() {
        LivingEntity target = this.mob.getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }
        this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);

        // 收招计时：到资产 stopTick 就交还姿态；下一次起手会清零，不会被上一轮的计时提前清掉
        if (this.actionTicks != NO_ACTION) {
            this.actionTicks++;
            if (this.actionTicks >= ANIM_LENGTH) {
                this.mob.clearAction();
                this.actionTicks = NO_ACTION;
            }
        }

        // 冷却累加器：每 tick 减 1
        this.cooldown -= 1.0D;
        if (this.cooldown > 0.0D) {
            return;
        }
        if (target instanceof Player player && this.canCast(player)) {
            this.beginCast();
        } else {
            // 条件不满足就把累加器压回 0：一恢复立刻起手，同时避免负数无限累积
            this.cooldown = 0.0D;
        }
    }

    /**
     * 起手：播施法动画 + 排一次延迟到出手帧的发射。
     * <p>
     * {@code += ATTACK_INTERVAL_TICKS} 而不是赋值：只有累加才能把 12.5 的 0.5 小数带到下一轮。
     */
    private void beginCast() {
        this.mob.startDelayedAction(ACTION_ID, RELEASE_TICK, this::releaseProjectile);
        this.cooldown += ATTACK_INTERVAL_TICKS;
        this.actionTicks = 0;
    }

    /** 能不能起手：玩家活着、在 (4, 30] 格、有视线、当前没有别的延迟攻击在排队。 */
    private boolean canCast(Player player) {
        if (!player.isAlive() || player.isRemoved()) {
            return false;
        }
        double distanceSqr = this.mob.distanceToSqr(player);
        return distanceSqr > MIN_RANGE_SQR
                && distanceSqr <= MAX_RANGE_SQR
                && this.mob.hasLineOfSight(player)
                && !this.mob.isDelayedActionPending();
    }

    /**
     * 出手帧：发射法球。<b>机制层不做目标判定，这里是唯一判定点</b>。
     * 起手到出手有 10 tick，玩家可能已经死了 / 跑出 30 格，这一发就该落空。
     */
    private void releaseProjectile() {
        LivingEntity target = this.mob.getTarget();
        if (!(target instanceof Player player)) {
            return;
        }
        if (!player.isAlive() || player.isRemoved()) {
            return;
        }
        if (this.mob.distanceToSqr(player) > MAX_RANGE_SQR) {
            return;
        }
        // 以玩家为目标的重载（MobSkillUtil 第 55~57 行）：内部 rotationTo（第 128~136 行）自己算朝向，
        // 不再依赖出手瞬间身体转到哪。hasWindup 必须传 false —— true 会 setNoAi(true)（第 99 行）冻住实体。
        MobSkillUtil.shootManaProjectile(this.mob, player, false,
                PROJECTILE_SPEED, baseDamage.getAsDouble(), style,
                MANA_PENETRATION, MANA_PENETRATION_0);
    }
}
