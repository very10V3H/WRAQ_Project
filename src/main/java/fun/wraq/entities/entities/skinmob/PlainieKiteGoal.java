/** AI-Generated, 2026-12-12 */
package fun.wraq.entities.entities.skinmob;

import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

/**
 * 「普莱尼」的走位 goal：<b>始终保持与玩家 6 格以上，并且一直在动</b>。
 * <p>
 * 三段行为（距离 = 与最近玩家的水平/直线距离取 {@code distanceToSqr} 判定，落点用水平面计算）：
 * <ul>
 *     <li><b>距离 &lt; {@link #TOO_CLOSE}</b>：沿「玩家 → 自己」的方向往外撤，
 *         落点取离玩家 {@link #DESIRED_MIN}~{@link #DESIRED_MAX} 格；</li>
 *     <li><b>距离 &gt; {@link #TOO_FAR}</b>：沿同一根射线往里靠，落点同样取 8~10 格；</li>
 *     <li><b>{@link #TOO_CLOSE} ~ {@link #TOO_FAR} 之间</b>：把「自己相对玩家的偏移」旋转
 *         {@link #STRAFE_ANGLE_DEGREES} 度（保持半径不变）= 沿切线绕圈，让自己一直在动而不是站桩。</li>
 * </ul>
 * <b>为什么「往外撤 / 往里靠」共用一个公式</b>：{@code outward} 是「玩家 → 自己」的单位向量，
 * 在它上面取 8~10 格，对「太近」就是后退、对「太远」就是前进 —— 同一个落点表达式，
 * 只是因为 {@code outward} 的符号方向不同而语义相反。
 * <p>
 * <b>旗标只占 {@link Goal.Flag#MOVE}</b>，这是本次改造的关键：
 * {@link PlainieMeleeGoal} / {@link PlainieManaGoal} 已经改成只占 {@link Goal.Flag#LOOK}，
 * 于是「走位」和「攻击」可以同时进行；如果本 goal 也占 LOOK，或者攻击 goal 也占 MOVE，
 * 二者就会互相顶掉、只能二选一（走位时不打、打时不走）。
 * <p>
 * <b>为什么不用 {@code setTarget}</b>：走位只是移动行为，索敌仍然由
 * {@code NearestAttackableTargetGoal} / {@code HurtByTargetGoal} 决定；
 * 在这里改目标会与攻击 goal 的距离判定打架（例如把本来在 30 格外的目标锁进来）。
 * <p>
 * <b>为什么要节流（{@link #REPATH_INTERVAL_TICKS}）</b>：{@code PathNavigation.moveTo} 每次调用都会
 * 重新算一遍路径并重置当前的路径跟随进度。每 tick 调一次，实体还没走到第一个节点就被新路径覆盖，
 * 表现就是原地抽搐；10 tick（0.5 秒）一次既跟得上玩家横向移动，又走得完一段路。
 */
public class PlainieKiteGoal extends Goal {

    /** 索敌半径（格）：与 {@code PlainieMob.createAttributes()} 的 FOLLOW_RANGE = 30 对齐。 */
    private static final double SEARCH_RANGE = 30.0D;
    private static final double SEARCH_RANGE_SQR = SEARCH_RANGE * SEARCH_RANGE;

    /** 「太近」阈值（格）：小于它就往外撤（需求：始终保持 6 格以上）。 */
    private static final double TOO_CLOSE = 6.0D;

    /** 「太远」阈值（格）：大于它就往里靠，否则永远打不到（法球射程 30 格，但站太远不好看）。 */
    private static final double TOO_FAR = 14.0D;

    /**
     * 撤离 / 靠近的落点距离区间（格）。
     * 特意不取 6（阈值本身）：正好停在阈值上会让「太近 → 撤 → 又不远了 → 再撤」在边界反复触发，
     * 8~10 格留出 2 格缓冲，并且每次随机一点，避免走成一条固定直线。
     */
    private static final double DESIRED_MIN = 8.0D;
    private static final double DESIRED_MAX = 10.0D;

    /**
     * 绕圈每一步转过的角度（度）。
     * 90° 是纯切线（半径完全不变），但在方块世界里很容易撞墙、且看起来像在画正方形；
     * 60° 带一点径向分量，绕圈更圆滑，也更容易从两棵树之间钻过去。
     */
    private static final double STRAFE_ANGLE_DEGREES = 60.0D;

    /** 重算路径的节流（tick）：见类注释「为什么要节流」。 */
    private static final int REPATH_INTERVAL_TICKS = 10;

    /** 走位速度倍率：0.28 移速下与玩家步行速度接近，不给一点余量就永远拉不开 6 格。 */
    private static final double SPEED = 1.2D;

    /** 与玩家完全重合时 {@code outward} 是零向量，这里退化成一个固定方向，避免除零 / 原地打转。 */
    private static final double MIN_DISTANCE = 1.0E-3D;

    private final VmdSkinMonster mob;

    /** 当前走位针对的玩家；每 {@link #REPATH_INTERVAL_TICKS} tick 重新取最近的一个。 */
    private Player kiteTarget;

    /** 距离下一次重算路径还剩多少 tick（节流计数器）。 */
    private int repathCooldown;

    /** 绕圈方向：+1 / -1。走不通时翻转，避免一直朝墙里绕。 */
    private int strafeDirection = 1;

    public PlainieKiteGoal(VmdSkinMonster mob) {
        this.mob = mob;
        // 只用 MOVE：攻击 goal 只用 LOOK，两者可以并行（见类注释）
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        Player nearest = this.findNearestPlayer();
        if (nearest == null) {
            return false;
        }
        this.kiteTarget = nearest;
        return true;
    }

    /** 目标丢失 / 死亡 / 跑出 30 格就退出（下一 tick 会重新挑最近的人）。 */
    @Override
    public boolean canContinueToUse() {
        return this.isValidTarget(this.kiteTarget);
    }

    /**
     * 走位完全依赖每 tick 的节流计数器，必须按精确 tick 跑；
     * 否则 10 tick 会被拉长成 20 tick，绕圈就会一顿一顿的。
     */
    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    /** 退出时停掉导航：本 goal 是 MOVE 的唯一持有者，停了不会影响攻击 goal。 */
    @Override
    public void stop() {
        this.mob.getNavigation().stop();
        this.kiteTarget = null;
        this.repathCooldown = 0;
    }

    @Override
    public void tick() {
        // 运行期间目标可能死亡 / 掉线 / 走远：再判一次，别继续给一个已经不存在的对象寻路
        if (!this.isValidTarget(this.kiteTarget)) {
            this.mob.getNavigation().stop();
            return;
        }
        // 朝向也盯一下玩家：没有攻击 goal 在跑（冷却 / 挡视线）时，走位方向才看起来不僵
        this.mob.getLookControl().setLookAt(this.kiteTarget, 30.0F, 30.0F);

        // 节流：路径没走完之前不要重算，否则实体在第一个节点附近原地抽搐
        if (this.repathCooldown > 0) {
            this.repathCooldown--;
            return;
        }
        this.repathCooldown = REPATH_INTERVAL_TICKS;

        // 每轮重新挑最近的玩家：多人场景下不该一直绕着已经跑远的那个人转
        Player nearest = this.findNearestPlayer();
        if (nearest != null) {
            this.kiteTarget = nearest;
        }

        if (!this.updateDestination(this.kiteTarget)) {
            // 落点走不通（水 / 悬崖 / 墙）：换一个绕圈方向再试一次
            this.strafeDirection = -this.strafeDirection;
            this.updateDestination(this.kiteTarget);
        }
    }

    /** 目标是否仍然有效：活着、没被移除、不是旁观者、同维度、还在 30 格内。 */
    private boolean isValidTarget(Player player) {
        return player != null
                && player.isAlive()
                && !player.isRemoved()
                && !player.isSpectator()
                && player.level() == this.mob.level()
                && this.mob.distanceToSqr(player) <= SEARCH_RANGE_SQR;
    }

    /** 取 30 格内最近的玩家（不含旁观者）。 */
    private Player findNearestPlayer() {
        List<Player> players = this.mob.level().getEntitiesOfClass(Player.class,
                this.mob.getBoundingBox().inflate(SEARCH_RANGE),
                player -> player.isAlive() && !player.isRemoved() && !player.isSpectator()
                        && (!(mob instanceof IceKnight knight) || knight.canAffect(player)));
        Player nearest = null;
        double nearestDistanceSqr = Double.MAX_VALUE;
        for (Player player : players) {
            double distanceSqr = this.mob.distanceToSqr(player);
            if (distanceSqr <= SEARCH_RANGE_SQR && distanceSqr < nearestDistanceSqr) {
                nearestDistanceSqr = distanceSqr;
                nearest = player;
            }
        }
        return nearest;
    }

    /**
     * 按当前距离选一个落点并交给寻路。
     *
     * @return {@code PathNavigation.moveTo} 的返回值：落点不可达时为 false（调用方会翻转绕圈方向重试）
     */
    private boolean updateDestination(Player player) {
        Vec3 playerPos = player.position();
        // 只在水平面上算方向：竖直方向交给寻路，否则「玩家站在头顶」时水平分量会被压缩成很短的向量
        double offsetX = this.mob.getX() - playerPos.x;
        double offsetZ = this.mob.getZ() - playerPos.z;
        double distance = Math.sqrt(offsetX * offsetX + offsetZ * offsetZ);
        if (distance < MIN_DISTANCE) {
            // 与玩家完全重合：没有方向可言，固定往 +X 退，否则下面归一化会得到 NaN
            offsetX = 1.0D;
            offsetZ = 0.0D;
            distance = 1.0D;
        }
        double outwardX = offsetX / distance;
        double outwardZ = offsetZ / distance;

        double destinationX;
        double destinationZ;
        if (distance < TOO_CLOSE || distance > TOO_FAR) {
            // 太近往外撤 / 太远往里靠：都是「在 玩家→自己 这根射线上取 8~10 格」，
            // 区别只在 outward 指向哪边（见类注释）
            double desired = DESIRED_MIN + this.mob.getRandom().nextDouble() * (DESIRED_MAX - DESIRED_MIN);
            destinationX = playerPos.x + outwardX * desired;
            destinationZ = playerPos.z + outwardZ * desired;
        } else {
            // 6~14：保持当前半径，把偏移旋转一个角度 = 沿切线绕圈
            double angle = Math.toRadians(STRAFE_ANGLE_DEGREES) * this.strafeDirection;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            destinationX = playerPos.x + offsetX * cos - offsetZ * sin;
            destinationZ = playerPos.z + offsetX * sin + offsetZ * cos;
        }
        // y 用玩家的高度：让寻路自己决定爬台阶 / 跳下，而不是把落点按在实体当前 y 上
        var navigation = mob.getNavigation();
        if (!mob.hasRestriction()) {
            return navigation.moveTo(destinationX, player.getY(), destinationZ, SPEED);
        }

        // 与副本的越界判定一致，只限制相对出生点的水平距离。
        var center = mob.getRestrictCenter();
        double radius = mob.getRestrictRadius();
        double dx = destinationX - center.getX();
        double dz = destinationZ - center.getZ();
        double length = Math.hypot(dx, dz);
        if (length > radius) {
            destinationX = center.getX() + dx * radius / length;
            destinationZ = center.getZ() + dz * radius / length;
        }

        // 目标在圈内时路径仍可能绕到圈外。允许小幅绕障，已在外侧时允许向内返回。
        var path = navigation.createPath(destinationX, player.getY(), destinationZ, 1);
        if (path == null) return false;
        double limit = Math.max(radius + 2, Math.hypot(mob.getX() - center.getX(), mob.getZ() - center.getZ()));
        for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
            Vec3 node = path.getEntityPosAtNode(mob, i);
            double x = node.x - center.getX(), z = node.z - center.getZ();
            if (x * x + z * z > limit * limit) {
                navigation.stop();
                return false;
            }
        }
        return navigation.moveTo(path, SPEED);
    }
}
