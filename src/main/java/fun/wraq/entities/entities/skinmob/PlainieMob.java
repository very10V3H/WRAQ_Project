/** AI-Generated, 2026-12-12 */
package fun.wraq.entities.entities.skinmob;

import fun.wraq.common.Compute;
import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.registry.ModItems;
import fun.wraq.process.func.particle.ParticleProvider;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Boss「普莱尼」：基于 {@link VmdSkinMonster}（玩家模型 + 玩家皮肤 + VMD 动作层）的敌对 Boss。
 * <p>
 * <b>表现层完全复用</b>：移动循环（{@code idle_standing / walking / running}）由 {@code HumanoidActionAnimator}
 * 的循环层提供，本类一行都不碰；手持「生机权杖-X」只是为了 {@code ItemInHandLayer} 有把权杖可渲染，
 * 以及给动作动画一个「手里确实握着法杖」的语义。
 * <p>
 * <b>按距离切换攻击</b>（这也是它和原皮肤弓手最大的区别）：
 * <ul>
 *     <li>玩家 ≤ 4 格：{@link PlainieMeleeGoal}，播 {@code sword_attack_1}，第 5 tick（挥击帧）才造成伤害；</li>
 *     <li>玩家 &gt; 4 格且 ≤ 30 格：{@link PlainieManaGoal}，播 {@code mana_attack}，第 10 tick（出手帧）才发射法球。</li>
 * </ul>
 * 两个攻击 goal 的周期都是 12.5 tick（{@code 20 / 1.6}，即 <b>1.6 次/秒</b>，近战与法球同频率），
 * 冷却用 double 累加器实现（12.5 不是整数 tick，取整会破坏攻速）。
 * <p>
 * <b>走位与攻击并行</b>：{@link PlainieKiteGoal}（优先级 1）独占 {@link net.minecraft.world.entity.ai.goal.Goal.Flag#MOVE}
 * 负责「始终保持 6 格以上 + 一直绕圈」，两个攻击 goal 只占 {@link net.minecraft.world.entity.ai.goal.Goal.Flag#LOOK}。
 * 旗标不重叠 ⇒ 边跑边打；若攻击 goal 也占 MOVE，两者就会互相顶掉、只能二选一。
 * 距离区间不重叠 ⇒ 同一时刻只会有一个攻击 goal 在跑。
 * <p>
 * 注意：Boss 主动保持 6 格以上，意味着近战（≤ 4 格）基本只在被玩家逼到死角 / 退无可退时才触发，
 * 法球才是它的主要输出手段——这是需求预期的结果，不是 bug。
 * <p>
 * <b>身体与头部始终朝向最近的玩家</b>：{@link #faceNearestPlayer()} 在 {@code super.tick()} 之后
 * 每 tick 限速 25° 写 {@code yRot / yBodyRot / yHeadRot}，走位仍由 {@link PlainieKiteGoal} 控制，
 * 所以它可以一边侧移 / 后退一边盯着人。为什么写在 {@code super.tick()} 之后才有效、
 * 为什么 25° 的限速不会被 {@code MoveControl} 的 90°/tick 拽回去，见该方法注释。
 * <p>
 * <b>治疗光环</b>：每 100 tick（5 秒）给自身半径 8 格内存活的生物回复 100 点生命（含自己），
 * 并播一圈「风向上吹草」的堆肥桶粒子。
 * <b>为什么放在 {@link #tick()} 而不是做成 goal</b>：
 * <ol>
 *     <li>它不是一个「会抢占 MOVE / LOOK 的行为」，做成 goal 只会多一条与战斗 goal 抢旗标的路径；</li>
 *     <li>goal 的 {@code canUse} 每 tick 都可能被别的 goal 顶掉，而光环是「无条件、固定节拍」的被动效果；</li>
 *     <li>固定节拍靠 {@code tickCount % 100} 就已经是一条极简且不会漏拍的时间轴。</li>
 * </ol>
 */
public class PlainieMob extends VmdSkinMonster {

    /** 显示名（不含 "Lv.xx " 前缀）。 */
    private static final String NAME = "普莱尼";
    /** 等级：Boss 级（只影响 "Lv.100" 的展示）。 */
    private static final int LEVEL = 100;
    /** 普莱尼专用皮肤（贴图 {@code textures/entity/npc/skin_monster_forest_guard.png}），不影响弓手怪的默认皮肤。 */
    private static final String SKIN_FILE = "skin_monster_forest_guard";

    /**
     * 战斗数值表：攻击 150 / 防御 20 / 法防 10 / 暴击 0 / 暴伤 0 /
     * 穿透 0 / 固定穿透 0 / 吸血 0 / 生命 300 / 移速 0.28。
     * <p>
     * 攻击取 150 与 {@code PlainieMeleeGoal#ATTACK_DAMAGE} 完全一致：
     * 那边是硬编码常量（实际伤害），这里是属性表（面板显示值），
     * 两处必须同步，否则会出现「面板 150、实际 12」这种查不出来的错位。
     * <p>
     * 参数顺序对应 {@link MobAttributes#MobAttributes(double, double, double, double, double, double, double,
     * double, double, double)}——<b>不是</b>原版 {@code Attributes} 的顺序。
     */
    private static final MobAttributes ATTRIBUTES = new MobAttributes(150, 20, 10, 0, 0, 0, 0, 0, 300, 0.28);

    /** 治疗光环：间隔 100 tick = 5 秒。 */
    private static final int HEAL_INTERVAL_TICKS = 100;
    /** 治疗光环半径（格）。 */
    private static final double HEAL_RADIUS = 8.0D;
    /** 治疗光环单次回复量。 */
    private static final double HEAL_AMOUNT = 100.0D;

    /** 粒子：向上吹草的锥形层数（3~5 层足够看出「风向上」）。 */
    private static final int HEAL_PARTICLE_LAYERS = 4;

    /** 强制转向：只盯着这个半径内最近的玩家（格）。与 FOLLOW_RANGE、{@link PlainieKiteGoal} 的 30 格对齐。 */
    private static final double FACE_RANGE = 30.0D;

    /**
     * 每 tick 最大转身角度（度）。取需求区间 20~30 的中间值：180° 掉头约 7 tick（0.35 秒），
     * 既不会「瞬移式扭头」，也不会追不上绕背的玩家。见 {@link #faceNearestPlayer()} 的说明。
     */
    private static final float MAX_TURN_DEGREES_PER_TICK = 25.0F;

    /**
     * 上一 tick 实际写进 {@code yRot} 的「面向玩家」角度；{@link Float#NaN} 表示还没写过。
     * <p>
     * 必须单独存一份，不能直接拿 {@code getYRot()} 当插值起点：{@code MoveControl} 每 tick 都会把
     * {@code yRot} 拽向路径方向（最多 90°/tick），从它开始只追 25° 的话，最终会稳定在
     * 「路径方向 ±25°」而不是玩家方向，背对玩家的问题依然存在。
     */
    private float facingYaw = Float.NaN;

    /**
     * 本 tick {@code super.tick()} 里 AI（{@code MoveControl}）最终定下的移动朝向；
     * {@link Float#NaN} 表示下一 tick 不需要还原。见 {@link #faceNearestPlayer()} 的说明。
     */
    private float movementYaw = Float.NaN;

    public PlainieMob(EntityType<? extends PlainieMob> entityType, Level level) {
        super(entityType, level);
        // 主手「生机权杖-X」：复用 ModItems 里已有的物品（plainsceptre4）与它的模型 / 材质，不新建物品
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.LIFE_SCEPTRE_X.get()));
        // 普莱尼专用皮肤：父类构造器已经把皮肤设成弓手怪默认值，这里显式再写一份，既覆盖回专属皮肤，
        // 也避免以后父类默认值变化时悄悄换掉 Boss 的外观
        this.setSkinFile(SKIN_FILE);
        // Boss 不该被「距离过远」自动清掉（/kill 与区块卸载仍然会移除它，这不是无敌）
        this.setPersistenceRequired();
    }

    /**
     * 原版属性（生命 / 移速 / 跟随距离 / 击退抗性）。
     * <p>
     * 与 {@link #ATTRIBUTES} 是<b>两份</b>数据，这不是冗余：
     * <ul>
     *     <li>{@code MobSpawn.MobBaseAttributes.setMobBaseAttributes} 在登记时会把
     *         {@code MAX_HEALTH / MOVEMENT_SPEED / KNOCKBACK_RESISTANCE} 按表里的值改写，
     *         所以生命 / 移速以 {@link #ATTRIBUTES} 为准；</li>
     *     <li>但 {@code FOLLOW_RANGE} 只存在于原版属性里（索敌距离由它决定），必须在这里给；
     *         取 30 是为了与法球射程对齐：否则会出现「玩家站在 35 格处，Boss 看得见却打不到、也不追」。</li>
     * </ul>
     */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 300.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                // 与 ATTRIBUTES / PlainieMeleeGoal#ATTACK_DAMAGE 保持同一个 150：
                // 原版属性在本工程只是「给属性面板 / 原版 AI 看」的展示值，但不能和实际伤害对不上
                .add(Attributes.ATTACK_DAMAGE, 150.0D)
                .add(Attributes.FOLLOW_RANGE, 30.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4D);
    }

    @Override
    protected String defaultDisplayName() {
        return NAME;
    }

    @Override
    protected int defaultLevel() {
        return LEVEL;
    }

    @Override
    protected MobAttributes defaultMobAttributes() {
        return ATTRIBUTES;
    }

    /**
     * <b>不调用 {@code super.registerGoals()}</b>：父类挂的是 {@code SkinBowAttackGoal}（拉弓射箭），
     * 与「近战 / 权杖法球」两套攻击完全冲突。
     * <p>
     * <b>只能用常量 / 字面量</b>：{@code Mob} 的构造器里就会调用本方法，此时子类字段（包括上面的
     * {@code ATTRIBUTES} 等 static 之外的实例字段）还没初始化；这里用到的都是 static 常量与 goal 内部状态，安全。
     */
    @Override
    protected void registerGoals() {
        // 0：浮水，否则掉进水里会淹死
        this.goalSelector.addGoal(0, new FloatGoal(this));
        // 1：走位（只占 MOVE）。放在两个攻击 goal 之前，保证「距离」永远优先于「出手」被结算：
        // 攻击 goal 只占 LOOK，所以这里抢不到它们的旗标，二者并行不冲突
        this.goalSelector.addGoal(1, new PlainieKiteGoal(this));
        // 2 / 3：近战（≤4 格）与法球（>4 格）。距离区间不重叠 + 只占 LOOK => 天然二选一
        this.goalSelector.addGoal(2, new PlainieMeleeGoal(this));
        this.goalSelector.addGoal(3, new PlainieManaGoal(this));
        // 6：巡逻。走位 goal 一旦在跑（30 格内有玩家）就会占住 MOVE，这里只在脱战后生效
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        // 8：注视 / 随机张望，让实体看起来是「活的」
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        // 被打反击
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // 主动索敌（否则只能被外部 setTarget 驱动）
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    // ------------------------------------------------------------------
    // 每 tick：强制朝向（被动） + 治疗光环（被动，固定 5 秒节拍）
    // ------------------------------------------------------------------

    @Override
    public void tick() {
        // 上一 tick 末尾把 yRot 写成了「面向玩家」，而 yRot 同时是寻路/走位的朝向输入：
        // MoveControl 每 tick 只从当前 yRot 往路径方向转最多 90°（MoveControl.MAX_TURN），
        // 若从「面向玩家」起步，撤退（路径方向与面向相差 180°）时就转不到路径方向，会横着走而不是后退。
        // 所以进 super.tick() 前先把上一 tick AI 的移动朝向还原回去；客户端只在 tick 末尾收到同步包，
        // 看不到这个中间值，渲染用的仍然是 faceNearestPlayer() 写入的朝向。
        if (!this.level().isClientSide && !Float.isNaN(this.movementYaw)) {
            this.setYRot(this.movementYaw);
        }
        super.tick();
        // 必须放在 super.tick() 之后：goalSelector / PathNavigation / MoveControl / LookControl /
        // BodyRotationControl 都在 super.tick() 内按序跑完，只有在那之后写才不会被寻路方向覆盖。
        this.faceNearestPlayer();
        // 光环只在服务端结算：客户端没有权威生命值，也不该自己发粒子包
        if (this.level().isClientSide) {
            return;
        }
        // 死亡动画期间 tick() 仍会被调用（约 20 tick），此时绝不能治疗自己：
        // 对 health = 0 的实体调 heal 会把它「救活」成 100 血，但 dead 标记还在，表现上是打不死的尸体。
        if (!this.isAlive() || this.isRemoved()) {
            return;
        }
        if (this.tickCount % HEAL_INTERVAL_TICKS != 0) {
            return;
        }
        this.healNearbyLivingEntities();
        this.spawnHealParticles();
    }

    // ------------------------------------------------------------------
    // 强制朝向（被动，每 tick 一次）
    // ------------------------------------------------------------------

    /**
     * 让身体与头部始终朝向 30 格内最近的玩家（旁观者不算，创造模式玩家也算）。
     * <p>
     * <b>为什么必须在 {@code super.tick()} 之后调用</b>：{@code GoalSelector}、
     * {@code PathNavigation.tick()}、{@code MoveControl.tick()}、{@code LookControl.tick()} 和
     * {@code BodyRotationControl} 全都在 {@code super.tick()} 内部按这个顺序跑完，其中：
     * <ul>
     *     <li>{@code MoveControl.tick()} 是 {@code yRot} 唯一的常规写入者：每 tick 都把它往
     *         「当前路径节点」的方向拉，单次最多 90°（{@code MoveControl.MAX_TURN}）；</li>
     *     <li>{@code LookControl.tick()} 只写 {@code yHeadRot / xRot}（攻击 goal 的 {@code setLookAt}
     *         走的就是这条路），<b>不写 {@code yRot}</b>；</li>
     *     <li>{@code BodyRotationControl} 在移动时直接把 {@code yBodyRot} 对齐到 {@code yRot}。</li>
     * </ul>
     * 所以只有在 {@code super.tick()} 之后写，本 tick 的朝向才不会被寻路方向盖掉；
     * 写在前面、或者改成抢 {@code MOVE / LOOK} 旗标的 goal，都会重新和走位 goal 打架。
     * <p>
     * <b>为什么连 {@code yRot} 一起写</b>：生物的身体朝向由客户端自己推。{@code yHeadRot} 会经
     * {@code ServerEntity} 的 {@code ClientboundRotateHeadPacket} 同步，但 {@code yBodyRot} 不同步：
     * 客户端是在同步到的 {@code yRot} 上再跑一遍 {@code BodyRotationControl}（移动时
     * {@code yBodyRot = yRot}）得到身体朝向的。因此「只写 {@code yBodyRot}」客户端根本看不见，
     * 想让身体转过去就必须写 {@code yRot}。
     * <p>
     * <b>为什么每 tick 最多转 {@link #MAX_TURN_DEGREES_PER_TICK} 度</b>：玩家绕背时目标角度会一次跳接近
     * 180°，直接赋值就是「瞬移式扭头」；限速后是一段连续的转身动作。插值用
     * {@link Mth#approachDegrees(float, float, float)}，它内部就是 {@code wrapDegrees(差值)} + 截断，
     * ±180° 跨环由它处理（注意参数顺序是 {@code (start, end, maxStep)}，不是
     * {@code (delta, start, end)}）。插值起点用 {@link #facingYaw} 而不是 {@code getYRot()}，
     * 原因见该字段的注释。
     * <p>
     * <b>为什么不写 {@code *O} 字段</b>：{@code yRotO / yBodyRotO / yHeadRotO} 是渲染插值用的
     * 「上一帧角度」，由原版在 tick 开始时同步；手写会让插值失效（转头变硬跳），所以只写当前值。
     * <p>
     * <b>为什么不设置 {@code xRot}</b>：俯仰继续交给 {@code LookControl}（两个攻击 goal 每 tick 都
     * {@code setLookAt}），它本来就会瞄准玩家眼睛并按 30°/tick 限速；这里再写一次只会和它的限速打架。
     * <p>
     * <b>为什么要把 {@code yRot} 在下一 tick 开头还原成 AI 的移动朝向</b>（见 {@link #tick()} 开头）：
     * {@code MoveControl} 每 tick 只从「当前 yRot」往路径方向转最多 90°。如果让它从「面向玩家」这个角度
     * 起步，玩家在正后方（撤退场景，路径方向与面向差 180°）时它就转不到路径方向，会横着走而不是后退。
     * 所以这里在写死朝向前，先把 {@code super.tick()} 里 AI 最终定下的 {@code yRot} 记进
     * {@link #movementYaw}，供下一 tick 在 {@code super.tick()} 之前还原；客户端只在 tick 末尾收到同步包，
     * 看不到这个中间值，渲染仍然是 {@link #facingYaw}。
     */
    private void faceNearestPlayer() {
        // 只在服务端执行：这里写的是权威朝向，客户端靠实体旋转包 / 头部旋转包接收
        if (this.level().isClientSide) {
            return;
        }
        // 骑乘 / 死亡 / 已移除时不强制转向（死亡动画期间 tick 仍会继续跑）
        if (this.isPassenger() || !this.isAlive() || this.isRemoved()) {
            this.movementYaw = Float.NaN;
            return;
        }
        // 与 FOLLOW_RANGE、PlainieKiteGoal 的 30 格对齐。getNearestPlayer(Entity, double) 内部的谓词是
        // EntitySelector.NO_SPECTATORS：只排除旁观者，<b>不排除创造模式</b>（创造玩家不能打，但也要被盯着看）。
        Player player = this.level().getNearestPlayer(this, FACE_RANGE);
        if (player == null || player.isSpectator()) {
            // 没有玩家时直接返回，不要重置朝向：否则脱战瞬间会突然弹回旧角度
            this.movementYaw = Float.NaN;
            return;
        }
        double dx = player.getX() - this.getX();
        double dz = player.getZ() - this.getZ();
        if (dx * dx + dz * dz < 1.0E-6D) {
            // 和玩家几乎重合时没有可用的水平方向（atan2(0, 0) 没有意义），保持当前朝向
            this.movementYaw = Float.NaN;
            return;
        }
        // 从自身指向玩家的水平偏航。MC 的 yaw 0 = +Z，所以标准角 atan2(dz, dx) 还要再减 90°
        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0D);
        // 先记下本 tick AI（MoveControl）定下的移动朝向，下一 tick 在 super.tick() 前还原（见方法注释）
        float aiYaw = this.getYRot();
        if (Float.isNaN(this.facingYaw)) {
            // 第一次转向：从当前朝向起步，避免出生/重载后第一帧猛地扭头
            this.facingYaw = aiYaw;
        }
        this.facingYaw = Mth.approachDegrees(this.facingYaw, targetYaw, MAX_TURN_DEGREES_PER_TICK);
        this.setYRot(this.facingYaw);
        this.setYBodyRot(this.facingYaw);
        this.setYHeadRot(this.facingYaw);
        this.movementYaw = aiYaw;
        // 刻意不碰 xRot：上下瞄人仍由 LookControl 负责（见方法注释）
        // 刻意不碰 *O 字段：让原版按上一帧当前值自动同步（见方法注释）
    }

    /**
     * 给自身半径 8 格内存活的生物（<b>含自己</b>）回复 {@link #HEAL_AMOUNT} 点生命。
     * <p>
     * 玩家走 {@link Compute#playerHeal}、怪物走 {@link Compute#mobHeal}：这两条是工程里统一的生命回复入口
     * （带治疗加成 / 减疗修正），直接 {@code setHealth} 会绕过这些修正，让 Boss 的治疗无视减疗效果。
     * 其它 {@link LivingEntity}（例如召唤物、动物）没有对应的修正表，退回原版 {@code heal}。
     */
    private void healNearbyLivingEntities() {
        List<LivingEntity> entities = this.level().getEntitiesOfClass(LivingEntity.class,
                this.getBoundingBox().inflate(HEAL_RADIUS));
        // 自身 AABB 与「膨胀后的 AABB」必然相交，正常情况下自己就在列表里；显式补一次是为了不依赖这一实现细节
        if (!entities.contains(this)) {
            entities.add(this);
        }
        for (LivingEntity entity : entities) {
            if (!entity.isAlive() || entity.isRemoved() || entity.isSpectator()) {
                continue;
            }
            if (entity instanceof Player player) {
                Compute.playerHeal(player, HEAL_AMOUNT);
            } else if (entity instanceof Mob mob) {
                Compute.mobHeal(mob, HEAL_AMOUNT);
            } else {
                entity.heal((float) HEAL_AMOUNT);
            }
        }
    }

    /**
     * 「风向上吹草」的粒子：<b>为什么用竖直圆环叠层</b>——
     * {@link ParticleProvider#VerticleCircleParticle(Vec3, ServerLevel, double, double, int,
     * net.minecraft.core.particles.ParticleOptions)} 的 {@code pickDistance} 是「相对底面圆心的 y 偏移」、
     * {@code r} 是圆环半径，所以「y 逐层升高 + r 逐层收小」就是一圈圈往上收的上升锥，
     * 视觉上正是草被风卷起来的样子（工程里 {@code ForestSword4} 的绿色上升特效就是同一个叠法）。
     * 最后再补一圈随机向上飘散的粒子，让锥体边界不那么规整。
     */
    private void spawnHealParticles() {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Vec3 feet = this.position();
        for (int i = 0; i < HEAL_PARTICLE_LAYERS; i++) {
            double pickDistance = 0.2D + i * 0.6D;
            double r = 1.6D - i * 0.35D;
            int num = 24 - i * 4;
            ParticleProvider.VerticleCircleParticle(feet, serverLevel, pickDistance, r, num, ParticleTypes.COMPOSTER);
        }
        // 再补一圈带初速的随机粒子：末参 0.05 是速度标量（方向随机），让草总体向上、边界略微飘散
        serverLevel.sendParticles(ParticleTypes.COMPOSTER,
                this.getX(), this.getY() + 0.2D, this.getZ(),
                40, 0.6D, 0.6D, 0.6D, 0.05D);
    }
}
