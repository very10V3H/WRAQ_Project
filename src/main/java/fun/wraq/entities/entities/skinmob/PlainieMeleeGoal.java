/** AI-Generated, 2026-12-12 */
package fun.wraq.entities.entities.skinmob;

import fun.wraq.process.func.damage.Damage;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;
import java.util.function.DoubleSupplier;

/**
 * 「普莱尼」的近战普通攻击 goal（玩家 ≤ 4 格时使用）。
 * <p>
 * <b>时间轴</b>（一个循环 {@link #ATTACK_INTERVAL_TICKS} = 12.5 tick ≈ 0.625 秒，
 * 即 {@link #ATTACKS_PER_SECOND} = 1.6 次/秒）：
 * <ol>
 *     <li>第 0 tick 起手：{@code startDelayedAction("sword_attack_1", 5, ...)}，客户端开始播挥击；</li>
 *     <li>第 5 tick 释放：资产 {@code sword_attack_1.json} 的挥击关键帧就在 tick 5，
 *         同一 tick 才做命中判定并造成伤害；</li>
 *     <li>第 12.5 tick 下一次起手：{@code playAction} 会递增 seq，直接打断上一次还没播完的挥击
 *         （资产 {@code stopTick = 21}，在 1.6 次/秒下永远播不完 —— 这是刻意的：
 *         宁可动作被截断，也不为了「让动画播完」把周期拉长）；</li>
 *     <li>如果没能接上下一次起手（玩家跑出范围 / 目标丢失），第 {@link #ANIM_LENGTH} tick
 *         主动 {@code clearAction()}，把姿态还给移动循环层，避免手臂僵在挥击最后一帧。</li>
 * </ol>
 * <b>为什么用 double 累加器而不是整数冷却</b>：12.5 不是整数 tick —— 取 12 会变成 1.67 次/秒、
 * 取 13 会变成 1.54 次/秒。改成「每 tick 减 1，到点起手后 {@code += 12.5}」，
 * 小数部分会被保留下来，长期平均正好 1.6 次/秒（12 tick 与 13 tick 交替出现）。
 * <p>
 * <b>伤害为什么是硬编码常量 {@link #ATTACK_DAMAGE}</b>：150 是策划指定的 Boss 数值。
 * 之前这里读的是 {@code MobAttributes.attackDamage(mob)}（{@code MobSpawn.MobBaseAttributes} 那张表），
 * 现在改为直接写死，同时 {@link PlainieMob} 的属性表攻击也改成 150，
 * 保证「属性面板显示值 = 实际近战伤害」一致（两边改一个漏一个，就会出现面板 150、实际 12 的错位）。
 * <p>
 * <b>为什么仍然走 {@link Damage#causeAttackDamageToPlayer}</b>：
 * 直伤（{@code causeDirectDamageToPlayer}）是把伤害从玩家血量里直接扣掉，<b>完全绕过玩家防御</b>；
 * {@code causeAttackDamageToPlayer} 才是工程里「攻击伤害」（damageType = 0）的标准入口：
 * 先按玩家 defence 与 Boss 的穿透算减伤（100 / (100 + 防御)），
 * 再进 {@code MonsterAttackEvent#mobAttack} 结算减伤 / 闪避 / 护盾 / 抗性 / 吸血等，
 * 与其它实例 Boss 的脚本攻击链完全一致。注意这条链不含暴击骰点；
 * 需要「原版怪物普攻」那套含暴击的完整链，对应的是 {@code MonsterAttackEvent#causeCommonAttackToPlayer}。
 * <p>
 * <b>旗标只有 {@link Goal.Flag#LOOK}</b>：走位交给 {@link PlainieKiteGoal}（它独占
 * {@link Goal.Flag#MOVE}），攻击只占用朝向，两者因此可以同时进行；
 * 若这里再占 {@link Goal.Flag#MOVE}，走位与攻击就会互相顶掉、只能二选一
 * （旧版就是因为两个攻击 goal 都占 MOVE + LOOK，才必须靠「距离区间不重叠」来互斥）。
 * 代价是本 goal <b>不碰 {@code getNavigation()}</b>：一碰就会把走位 goal 刚算好的路径清掉。
 */
public class PlainieMeleeGoal extends Goal {

    /** 挥击动作：{@code assets/vmd/player_animation/sword_attack_1.json}。 */
    private static final String ACTION_ID = "sword_attack_1";

    /** 释放 tick：资产里挥击的最大关键帧在 tick 5，同一 tick 才该真正造成伤害。 */
    private static final int RELEASE_TICK = 5;

    /** 动作总长：资产 {@code stopTick = 21}。超过这个长度没收招就主动清掉动作（见类注释）。 */
    private static final int ANIM_LENGTH = 21;

    /**
     * 目标攻速（次/秒）。与 {@link PlainieManaGoal} 共用同一频率：
     * 需求要求近战与法球长期平均都是 1.6 次/秒。
     */
    private static final double ATTACKS_PER_SECOND = 1.6;

    /**
     * 攻击周期（tick）= 20 / 1.6 = <b>12.5</b>。
     * <p>
     * 12.5 不是整数，所以冷却必须用 double 累加器（{@link #cooldown}）：
     * 每 tick 减 1，到点起手后 {@code += ATTACK_INTERVAL_TICKS}，小数部分自然滚到下一轮。
     */
    private static final double ATTACK_INTERVAL_TICKS = 20.0 / ATTACKS_PER_SECOND;

    /** 近战伤害（点）。见类注释「伤害为什么是硬编码常量」。 */
    private static final double ATTACK_DAMAGE = 150.0D;

    /** 起手距离（格）：玩家 ≤ 4 格才走接近战。 */
    private static final double ATTACK_RANGE = 4.0D;
    private static final double ATTACK_RANGE_SQR = ATTACK_RANGE * ATTACK_RANGE;

    /** 命中距离（格）：起手到释放之间有 5 tick，玩家可能刚好退开，留 0.5 格余量。 */
    private static final double HIT_RANGE = 4.5D;
    private static final double HIT_RANGE_SQR = HIT_RANGE * HIT_RANGE;

    /** 当前是否正在播挥击动作的计时；-1 表示「已经收招 / 没在播」。 */
    private static final int NO_ACTION = -1;

    private final VmdSkinMonster mob;
    private final DoubleSupplier attackDamage;

    /**
     * 冷却累加器（tick）。
     * <p>
     * 刻意<b>不是</b> int：见 {@link #ATTACK_INTERVAL_TICKS}。初始化为 0，首 tick 就会起手。
     */
    private double cooldown;

    /** 起手之后经过的 tick 数；{@link #NO_ACTION} 表示当前没有正在播的攻击动作。 */
    private int actionTicks = NO_ACTION;

    public PlainieMeleeGoal(VmdSkinMonster mob) {
        this(mob, () -> ATTACK_DAMAGE);
    }

    public PlainieMeleeGoal(VmdSkinMonster mob, DoubleSupplier attackDamage) {
        this.mob = mob;
        this.attackDamage = attackDamage;
        // 只占 LOOK：MOVE 留给 PlainieKiteGoal，走位与挥击才能同时进行（见类注释）
        this.setFlags(EnumSet.of(Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.mob.getTarget();
        return target instanceof Player player && this.canAttack(player);
    }

    /**
     * 继续条件比 {@link #canUse()} 只多 0.5 格（即实际的 {@link #HIT_RANGE}）：
     * 玩家站在 4.0 格边界上来回半步时，goal 不会每 tick 启停、把挥击反复取消。
     * <p>
     * <b>旧版那种「动画期间允许再拉开 4 格」的宽容已经删掉</b>：新周期 12.5 tick 本来就会
     * 打断 21 tick 的动画，不存在「必须让这一刀播完」的需求了。
     */
    @Override
    public boolean canContinueToUse() {
        LivingEntity target = this.mob.getTarget();
        if (target == null || !target.isAlive()) {
            return false;
        }
        return this.mob.distanceToSqr(target) <= HIT_RANGE_SQR;
    }

    /** Goal 默认隔 tick 更新；释放 / 收招都按精确 tick 计时，必须每 tick 跑。 */
    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    /**
     * 退出：清动作 + 取消待执行回调。
     * <p>
     * 这里必须把延迟动作一起取消：goal 被中断说明目标已经死了 / 跑远了，
     * 留着回调只会在几 tick 后打一个「已经不成立」的目标，而且同步字段里的动作 id 会一直挂着。
     * <p>
     * <b>不重置 {@link #cooldown}</b>：攻击节奏由累加器决定，goal 因为玩家进出 4 格而启停时
     * 不该白送一次完整冷却（重新靠近就该立刻能出手）。
     * <p>
     * <b>不碰 {@code getNavigation()}</b>：MOVE 由 {@link PlainieKiteGoal} 独占，这里一停就会打断走位。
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
        // 始终盯着目标：挥击方向由资产决定，但头部朝向仍由这里驱动
        this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);

        // 收招计时：到资产 stopTick 就交还姿态；下一次起手会把计时清零，
        // 所以 12.5 tick 的下一刀不会在 21 tick 时被上一次的计时提前清掉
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
        if (target instanceof Player player && this.canAttack(player)) {
            this.beginAttack();
        } else {
            // 条件不满足就把累加器压回 0：一恢复立刻起手，同时避免负数无限累积
            this.cooldown = 0.0D;
        }
    }

    /**
     * 起手：播动画 + 排一次延迟到挥击帧的命中判定。
     * <p>
     * {@code += ATTACK_INTERVAL_TICKS} 而不是 {@code = ATTACK_INTERVAL_TICKS}：
     * 只有累加才能把 12.5 的 0.5 小数带到下一轮，长期平均才是精确的 1.6 次/秒。
     */
    private void beginAttack() {
        this.mob.startDelayedAction(ACTION_ID, RELEASE_TICK, this::hitTarget);
        this.cooldown += ATTACK_INTERVAL_TICKS;
        this.actionTicks = 0;
    }

    /** 能不能起手：玩家活着、在 4 格内、有视线、当前没有别的延迟攻击在排队。 */
    private boolean canAttack(Player player) {
        return player.isAlive()
                && !player.isRemoved()
                && this.mob.distanceToSqr(player) <= ATTACK_RANGE_SQR
                && this.mob.hasLineOfSight(player)
                && !this.mob.isDelayedActionPending();
    }

    /**
     * 挥击帧的命中判定：<b>机制层不做目标判定，这里是唯一判定点</b>。
     * 起手到释放之间有 5 tick，玩家可能已经死了 / 退到 4.5 格之外，这一刀就该落空。
     */
    private void hitTarget() {
        LivingEntity target = this.mob.getTarget();
        if (!(target instanceof Player player)) {
            return;
        }
        if (!player.isAlive() || player.isRemoved()) {
            return;
        }
        if (this.mob.distanceToSqr(player) > HIT_RANGE_SQR) {
            return;
        }
        // 走「攻击伤害」标准链：玩家 defence（含 Boss 穿透）→ mobAttack（减伤 / 闪避 / 护盾 / 抗性）。
        // 不能用直伤（causeDirectDamageToPlayer）：那会绕过玩家防御，150 攻击就是每刀 150 真实伤害。
        Damage.causeAttackDamageToPlayer(this.mob, player, attackDamage.getAsDouble());
    }
}
