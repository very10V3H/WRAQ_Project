/** AI-Generated, 2026-12-12 */
package fun.wraq.entities.entities.skinmob;

import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.process.func.damage.Damage;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

/**
 * AI-Generated, 2026-12-12
 * {@link PlainieFollower}（普莱尼信徒）的唯一攻击 goal：<b>主动追击 + 贴脸捅匕首</b>。
 * <p>
 * <b>为什么不复用 {@link PlainieMeleeGoal}</b>：那个 goal 是 Boss 专用的，旗标只有 {@link Goal.Flag#LOOK}，
 * 并且<b>完全不碰 {@code getNavigation()}</b>——因为 Boss 的走位由 {@link PlainieKiteGoal} 独占 MOVE。
 * 信徒没有走位 goal，必须自己负责移动；若直接复用，信徒只会站在原地等玩家走进 4 格。
 *
 * <h2>三段逻辑</h2>
 * <ol>
 *     <li><b>接近</b>（距离 &gt; 4）：{@code getNavigation().moveTo(target, 1.1)}，
 *         每 {@link #REPATH_INTERVAL_TICKS} = 10 tick 重算一次路径；
 *         同时 {@code clearAction()} + {@code cancelDelayedAction()}——跑动中手臂不该还停在挥刀帧，
 *         也不能让几 tick 前起手的那一刀在跑动途中突然结算伤害；</li>
 *     <li><b>贴身</b>（距离 ≤ 4）：{@code getNavigation().stop()} 站定，
 *         按 {@link #ATTACK_INTERVAL_TICKS} = 20 tick（1.0 秒）一刀的节奏
 *         {@code startDelayedAction("stab", 10, hit)}；</li>
 *     <li><b>出手</b>（起手后第 10 tick）：再次确认目标活着且仍在 4.5 格内，
 *         才走 {@link Damage#causeAttackDamageToPlayer} 结算伤害。</li>
 * </ol>
 *
 * <h2>为什么出手帧是 10（{@code assets/vmd/player_animation/stab.json} 实测）</h2>
 * 该资产 {@code isLoop=false, beginTick=0, endTick=15, stopTick=21}，关键帧只分布在 tick 5 / 10 / 15，
 * 匕首由<b>右臂</b>驱动，右臂三个旋转通道的实际值：
 * <pre>
 *   tick  5 : bend -1.2837   pitch +0.9788   roll +0.3391
 *   tick 10 : bend +0.1915   pitch -1.2303   roll +0.4114   ← 手臂最直 + 前伸最大
 *   tick 15 : bend +0.0958   pitch -0.7958   roll +0.2057
 * </pre>
 * {@code pitch} 是挥动的主轴（原版挥击就是 {@code rightArm.xRot = -2.0} 这种负值前伸）：
 * tick 5 的 {@code bend = -1.28} 是<b>屈肘后收</b>（起手蓄力），
 * tick 10 的 {@code |pitch| = 1.23} 为全程最大、且 {@code bend ≈ 0.19} 说明肘部几乎伸直——
 * 也就是匕首完全刺出的那一帧；tick 15 三个通道的绝对值都在回落（收招）。
 * 所以「最大幅度」取主轴 pitch 的最大幅值帧 = <b>tick 10</b>，与调研给出的 10 一致。
 * <p>
 * 与 {@link PlainieMeleeGoal} 用 5 tick 不矛盾：那个动作是 {@code sword_attack_1}，
 * 它的右臂 pitch 最大幅值恰好在 tick 5（-2.3492）。<b>不同资产的关键帧分布不同，必须逐个核对。</b>
 *
 * <h2>为什么 canUse 不要求视线</h2>
 * {@code NearestAttackableTargetGoal} 索敌时已经要求视线；一旦目标锁定，
 * 若这里再要求 {@code hasLineOfSight}，玩家往墙后一躲、或者站在半砖 / 草后，
 * 信徒就会立刻停手发呆（goal 直接被顶掉），表现上像卡住。
 * 距离判定才是信徒该在意的条件——追到能打的位置，隔着墙角挥空也由出手帧的 4.5 格判定兜底。
 *
 * <h2>为什么伤害走 {@code causeAttackDamageToPlayer}</h2>
 * 直伤（{@code causeDirectDamageToPlayer}）是从玩家血量里直接扣，<b>完全绕过防御</b>；
 * {@code causeAttackDamageToPlayer} 才是工程里「攻击伤害」（damageType = 0）的标准入口：
 * 先按玩家 defence 算减伤，再进 {@code MonsterAttackEvent#mobAttack} 结算减伤 / 闪避 / 护盾 / 抗性 / 吸血，
 * 与其它怪物的攻击链一致。伤害值取 {@link MobAttributes#attackDamage}（属性登记表），
 * 与副本里登记的攻击 100 保持同一份数据，不另写硬编码常量。
 */
public class PlainieFollowerMeleeGoal extends Goal {

    /** 匕首刺击动作：{@code assets/vmd/player_animation/stab.json}。 */
    private static final String ACTION_ID = "stab";

    /** 出手帧：资产 tick 10（右臂前伸最大 + 肘部伸直），依据见类注释。 */
    private static final int RELEASE_TICK = 10;

    /** 追击半径（格）：与 {@code PlainieFollower.createAttributes()} 的 FOLLOW_RANGE = 30 对齐。 */
    private static final double CHASE_RANGE = 30.0D;
    private static final double CHASE_RANGE_SQR = CHASE_RANGE * CHASE_RANGE;

    /** 贴身距离（格）：≤ 4 才站定挥刀。 */
    private static final double ATTACK_RANGE = 4.0D;
    private static final double ATTACK_RANGE_SQR = ATTACK_RANGE * ATTACK_RANGE;

    /**
     * 命中距离（格）：起手到出手之间有 10 tick，玩家可能刚好退开，留 0.5 格余量。
     * 出手帧的判定必须用它，否则会出现「动画刺中了但没伤害」。
     */
    private static final double HIT_RANGE = 4.5D;
    private static final double HIT_RANGE_SQR = HIT_RANGE * HIT_RANGE;

    /** 追击移动速度倍率（叠加在实体 MOVEMENT_SPEED 上）。 */
    private static final double SPEED = 1.1D;

    /**
     * 重算路径的节流（tick）。
     * <p>
     * {@code PathNavigation.moveTo} 每次调用都会重新算一遍路径并重置当前路径跟随进度；
     * 每 tick 调一次，信徒还没走到第一个节点就被新路径覆盖，表现就是原地抽搐。
     * 10 tick（0.5 秒）一次既跟得上玩家横向移动，又走得完一段路。
     */
    private static final int REPATH_INTERVAL_TICKS = 10;

    /**
     * 攻击间隔（tick）：1.0 秒一刀 = 20 tick。
     * <p>
     * 用 double 累加器而不是 int 冷却，是为了和工程里其它攻击 goal 保持同一写法：
     * 以后若要改成 1.6 次/秒这种非整数周期（12.5 tick），只改这个常量即可。
     */
    private static final double ATTACK_INTERVAL_TICKS = 20.0D;

    private final PlainieFollower mob;

    /** 攻击冷却累加器（tick）。初始为 0：贴身后第一 tick 就能出手。 */
    private double cooldown;

    /** 距离下一次重算路径还剩多少 tick（节流计数器）。 */
    private int repathCooldown;

    public PlainieFollowerMeleeGoal(PlainieFollower mob) {
        this.mob = mob;
        // MOVE + LOOK 都占：信徒没有另一个走位 goal，移动与朝向都由本 goal 负责。
        // （Boss 的三个 goal 是靠「走位独占 MOVE、攻击只占 LOOK」并行的，这里没有那一层。）
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    /**
     * 目标活着且落在 30 格内就接管。
     * <p>
     * <b>刻意不要求视线</b>：见类注释。索敌阶段（{@code NearestAttackableTargetGoal}）已经筛过视线，
     * 这里再筛只会让「已经锁定的目标躲到墙后」时信徒直接发呆。
     */
    @Override
    public boolean canUse() {
        Player target = this.targetPlayer();
        return target != null && this.mob.distanceToSqr(target) <= CHASE_RANGE_SQR;
    }

    /**
     * 继续条件与 {@link #canUse()} 相同。
     * <p>
     * 必须显式覆写：{@link Goal#canContinueToUse()} 默认返回 {@code true}，
     * 那样目标死亡 / 跑出 30 格后 goal 仍会一直「在用」，把 MOVE + LOOK 旗标攥在手里，
     * 巡逻 / 注视 goal 永远抢不到，实体就僵在原地。
     */
    @Override
    public boolean canContinueToUse() {
        Player target = this.targetPlayer();
        return target != null && this.mob.distanceToSqr(target) <= CHASE_RANGE_SQR;
    }

    /** 节流与出手都按精确 tick 计时，必须每 tick 跑（Goal 默认隔 tick 才更新一次）。 */
    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    /** 接管时清空路径节流：立刻按目标位置算一次路径，不要先空转 10 tick。 */
    @Override
    public void start() {
        this.repathCooldown = 0;
    }

    /**
     * 退出：停导航 + 清动作 + 取消延迟回调。
     * <p>
     * 三者缺一不可：
     * <ul>
     *     <li>不停导航，实体会沿着旧路径继续滑出去；</li>
     *     <li>不清动作，手臂会僵在刺击的最后一帧（动作层要等 id 变空才复位）；</li>
     *     <li>不取消回调，几 tick 后那刀会打在一个「目标已经跑远 / 已死」的判定上，
     *         而且同步字段里的动作 id 会一直挂着。</li>
     * </ul>
     * <b>不重置 {@link #cooldown}</b>：攻击节奏由累加器决定，目标进出 4 格导致的 goal 启停
     * 不该白送一次完整冷却（重新贴近就该按剩余冷却出手）。
     */
    @Override
    public void stop() {
        this.mob.getNavigation().stop();
        this.mob.clearAction();
        this.mob.cancelDelayedAction();
    }

    @Override
    public void tick() {
        Player target = this.targetPlayer();
        if (target == null) {
            return;
        }
        // 始终盯着目标：刺击方向由资产决定，但头部朝向仍由这里驱动
        this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);

        if (this.mob.distanceToSqr(target) > ATTACK_RANGE_SQR) {
            this.chase(target);
        } else {
            this.attack();
        }
    }

    /**
     * 第一段：接近。
     * <p>
     * 每一次进入这个分支都要先把「正在播/正在排队的刀」清掉：
     * 否则会出现两种情况——① 玩家退到 4 格外的瞬间，几 tick 前起手的那一刀按 4.5 格判定照样命中，
     * 看起来像「隔空捅人」；② 手臂保持刺击姿势跑动，动作层与移动循环打架。
     */
    private void chase(Player target) {
        this.mob.clearAction();
        this.mob.cancelDelayedAction();
        this.repathCooldown--;
        if (this.repathCooldown <= 0) {
            this.mob.getNavigation().moveTo(target, SPEED);
            this.repathCooldown = REPATH_INTERVAL_TICKS;
        }
    }

    /**
     * 第二段：贴身。
     * <p>
     * 站定再挥刀（{@code getNavigation().stop()}）：避免「一边走一边捅」把路径与动作层的位移叠在一起，
     * 也避免挥刀瞬间被自己的导航推着穿过目标。
     */
    private void attack() {
        this.mob.getNavigation().stop();
        // 贴身后把路径节流清零：下一次目标拉开距离时立刻重算，不要先空转
        this.repathCooldown = 0;

        this.cooldown -= 1.0D;
        if (this.cooldown > 0.0D) {
            return;
        }
        // 同一时刻只允许一个延迟动作：上一刀还没到出手帧就再起手，会把旧回调直接覆盖掉
        if (this.mob.isDelayedActionPending()) {
            return;
        }
        this.mob.startDelayedAction(ACTION_ID, RELEASE_TICK, this::hitTarget);
        this.cooldown += ATTACK_INTERVAL_TICKS;
    }

    /**
     * 第三段：出手帧的命中判定（机制层不做目标判定，这里是唯一判定点）。
     * <p>
     * 起手到出手之间有 10 tick，玩家可能已经死亡 / 退出 4.5 格，这一刀就该落空。
     */
    private void hitTarget() {
        Player target = this.targetPlayer();
        if (target == null) {
            return;
        }
        if (this.mob.distanceToSqr(target) > HIT_RANGE_SQR) {
            return;
        }
        // 走「攻击伤害」标准链（与 PlainieMeleeGoal 相同）：不能用直伤，那会绕过玩家防御。
        // 伤害取属性登记表里的攻击力（副本登记的是 100），与面板显示保持同一份数据。
        Damage.causeAttackDamageToPlayer(this.mob, target, MobAttributes.attackDamage(this.mob));
    }

    /** 取当前合法目标（活着、未被移除的玩家）；不合法一律返回 null，所有分支都按「没有目标」处理。 */
    private Player targetPlayer() {
        LivingEntity target = this.mob.getTarget();
        if (target instanceof Player player && player.isAlive() && !player.isRemoved()) {
            return player;
        }
        return null;
    }
}
