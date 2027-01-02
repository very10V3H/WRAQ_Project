/** AI-Generated, 2026-12-12 */
package fun.wraq.entities.entities.skinmob;

import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.fast.Te;
import fun.wraq.common.impl.entity.ActionSource;
import fun.wraq.common.impl.entity.SkinSource;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * 玩家皮肤人形怪物（示例）：原版 {@code PlayerModel} + 玩家皮肤 PNG + 原版弓。
 * <p>
 * <b>为什么不继承 {@link fun.wraq.entities.entities.npc.VmdStandingNpc}</b>：那个类是「无敌、无 AI、
 * 固定站立」的展示 NPC，战斗语义被显式关掉了（{@code hurt} 恒 false、{@code travel} 被吞）。
 * 敌对怪物需要的是完全相反的东西，二者只在表现层共享皮肤解析（{@link SkinSource}）与
 * 动作同步（{@link ActionSource}），所以这里是并列的新实体，而不是继承。
 * <p>
 * <b>战斗链路（远程）</b>：
 * <ol>
 *     <li>{@link SkinBowAttackGoal} 走三段式状态机：起手播 {@code vmd:bow_attack} 动作，
 *         动画第 8 tick（资产的撒放帧，也是玩家侧 {@code WraqBow} 的 {@code trigTick}）射出
 *         一支原版 {@link net.minecraft.world.entity.projectile.Arrow}，第 16 tick 收招回 idle；</li>
 *     <li>箭命中玩家时，伤害来源的「造成者」仍是本 Mob，因此被
 *         {@code MonsterAttackEvent#monsterAttackEvent} 拦截（对「玩家受伤 + 攻击者是 Mob」一律 cancel），
 *         改走 {@code causeCommonAttackToPlayer}；</li>
 *     <li>最终伤害由 {@link MobAttributes#attackDamage(net.minecraft.world.entity.Mob)} 重算，
 *         与箭自身的 {@code baseDamage} 无关 —— 所以本类<b>不</b>自己算伤害。</li>
 * </ol>
 * <b>拉弓表现完全由动作层提供</b>：本实体不用原版 {@code startUsingItem} 蓄力，也不再需要
 * {@code ArmPose.BOW_AND_ARROW}；主手保留 {@link Items#BOW} 只是为了 {@code ItemInHandLayer}
 * 有把弓可渲染，以及给动作动画一个「手里确实拿着弓」的语义。
 * 这也是为什么必须在生成时登记 {@code MobSpawn.MobBaseAttributes}（见 {@link #ensureMobAttributes()}）。
 *
 * <h2>可覆盖的「身份」与基于动画的延迟攻击</h2>
 * 显示名 / 等级 / 战斗数值都收在 {@link #defaultDisplayName()}、{@link #defaultLevel()}、
 * {@link #defaultMobAttributes()} 三个可覆盖方法里，{@link #ensureMobAttributes()} 只负责「先设名字、再登记」的流程，
 * 这样子类（例如 {@code PlainieMob}）只要覆盖这三个方法就能换掉整套身份，而不会破坏属性表的 key 规则。
 * <p>
 * {@link #startDelayedAction(String, int, Runnable)} 是给子类的攻击 goal 用的：先把动作 id 写进同步字段
 * （客户端立刻开始播），再由 {@link #tick()} 数到释放 tick 时执行回调。这样「动画播到挥击帧才真正生效」
 * 的重活由本类统一负责，goal 里只写「起手 / 到点做什么」。
 * <p>
 * 渲染见 {@code fun.wraq.render.entity.SkinMobRenderer}，动画求值见
 * {@code fun.wraq.render.entity.HumanoidActionAnimator}。
 */
public class VmdSkinMonster extends Monster implements SkinSource, ActionSource {

    /** 默认内置皮肤：{@code assets/vmd/textures/entity/npc/skin_monster_default.png}。 */
    public static final String DEFAULT_SKIN_FILE = "skin_monster_default";

    /** 默认显示名 / 等级（与 {@code MobSpawn.setMobCustomName} 的 "Lv.xx 名字" 格式保持一致）。 */
    public static final String DEFAULT_NAME = "皮肤弓手";
    public static final int DEFAULT_LEVEL = 50;

    /** 示例怪的战斗数值：攻击 6 / 防御 0 / 生命 30 / 移速 0.25。 */
    private static final MobAttributes BASE_ATTRIBUTES =
            new MobAttributes(6, 0, 0, 0, 0, 0, 0, 0, 30, 0.25);

    // ---- 同步字段：皮肤（服务端写，客户端渲染时读） ----
    private static final EntityDataAccessor<String> DATA_SKIN_NAME =
            SynchedEntityData.defineId(VmdSkinMonster.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_SKIN_PROPERTY =
            SynchedEntityData.defineId(VmdSkinMonster.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_SKIN_SIGNATURE =
            SynchedEntityData.defineId(VmdSkinMonster.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_SKIN_FILE =
            SynchedEntityData.defineId(VmdSkinMonster.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> DATA_SLIM =
            SynchedEntityData.defineId(VmdSkinMonster.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_SCALE =
            SynchedEntityData.defineId(VmdSkinMonster.class, EntityDataSerializers.FLOAT);

    // ---- 同步字段：动作（运行时状态，不进 NBT） ----
    private static final EntityDataAccessor<String> DATA_ACTION =
            SynchedEntityData.defineId(VmdSkinMonster.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ACTION_SEQ =
            SynchedEntityData.defineId(VmdSkinMonster.class, EntityDataSerializers.INT);

    /**
     * 本实体实例是否已经登记过 {@code MobSpawn.MobBaseAttributes}。
     * 不持久化：存档重载后内存里的属性表同样会丢，重新登记才是正确行为。
     */
    private boolean attributesApplied;

    /**
     * 碰撞箱用的缩放值（普通字段，<b>不是</b>同步字段）。
     * <p>
     * <b>为什么不直接在 {@link #getDimensions(Pose)} 里读 {@link #getSkinScale()}</b>：
     * {@code Entity} 的构造链会先 {@code setPos(0, 0, 0)}，它经 {@code makeBoundingBox()} 调到本类覆写的
     * {@link #getDimensions(Pose)}；那时 {@code entityData} 可能还没 new 出来，
     * 或者已经 new 出来但 {@code defineSynchedData()}（本类才 define DATA_SCALE）还没执行——
     * 两种情况都会让 {@code entityData.get(DATA_SCALE)} 抛 NPE / 未注册异常。
     * 判定改用这份普通字段后，构造期不再碰同步字段；渲染仍读 {@link #getSkinScale()}，
     * 三个写入点（{@link #setSkinScale}、{@link #readAdditionalSaveData}、
     * {@link #onSyncedDataUpdated}）负责让两份值保持一致。
     * <p>
     * <b>默认 1.0</b>：字段初始化器在超类构造器之后才执行，构造期读到的值是 {@code 0.0F}，
     * {@link #getDimensions(Pose)} 把它当作「尚未初始化」回退到 1.0——
     * 否则 Boss 这类从不调 {@code setSkinScale} 的实体，构造期算出的 AABB 会被缩成 0.1 倍且之后再也不刷新。
     */
    private float dimensionScale = 1.0F;

    // ---- 延迟攻击（服务端状态，不进同步字段；时间轴本身不需要客户端知道） ----
    /** {@link #delayedActionTicks} 的「没有待执行动作」哨兵值。 */
    private static final int NO_DELAYED_ACTION = -1;
    /**
     * 当前待执行动作的动画 id（空串 = 没有待执行动作）。
     * 只是给 {@link #startDelayedAction} 的调用方 / 日志用的语义标记，同步字段里的 id 才是客户端读的那份。
     */
    private String delayedActionId = "";
    /** 距离释放还剩多少 tick；{@link #NO_DELAYED_ACTION} 表示没有待执行动作。 */
    private int delayedActionTicks = NO_DELAYED_ACTION;
    /** 到点后要执行的回调；null 表示没有待执行动作（与 {@link #delayedActionTicks} 同步维护）。 */
    private Runnable delayedActionCallback;

    public VmdSkinMonster(EntityType<? extends VmdSkinMonster> entityType, Level level) {
        super(entityType, level);
        this.setCanPickUpLoot(false);
        this.xpReward = 5;
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            // 装备槽不掉落：本怪不接掉落表，装备只作为外观存在
            this.setDropChance(slot, 0.0F);
        }
        this.setSkinFile(DEFAULT_SKIN_FILE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.ATTACK_DAMAGE, 6.0D)
                .add(Attributes.FOLLOW_RANGE, 40.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        // 动作
        this.entityData.define(DATA_ACTION, "");
        this.entityData.define(DATA_ACTION_SEQ, 0);
        // 皮肤
        this.entityData.define(DATA_SKIN_NAME, "");
        this.entityData.define(DATA_SKIN_PROPERTY, "");
        this.entityData.define(DATA_SKIN_SIGNATURE, "");
        this.entityData.define(DATA_SKIN_FILE, "");
        this.entityData.define(DATA_SLIM, false);
        this.entityData.define(DATA_SCALE, 1.0F);
    }

    @Override
    protected void registerGoals() {
        // 0: 浮水，否则掉进水里会淹死
        this.goalSelector.addGoal(0, new FloatGoal(this));
        // 1: 远程攻击（30 格、瞄准、拉弓、放箭、播动画）
        this.goalSelector.addGoal(1, new SkinBowAttackGoal(this, 1.0D, 30.0F));
        // 6: 巡逻，否则不追击时完全静止，像一尊雕塑
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        // 8: 注视 / 随机张望，让实体看起来是「活的」
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        // 被打反击
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // 主动索敌（否则只能被外部 setTarget 驱动）
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /**
     * Forge 1.20.1 把 {@code Mob#finalizeSpawn} 标记为 @Deprecated（spawn reason 体系改版），
     * 但本工程的刷怪路径（{@code SummonModMobsCommand}、后续的 MobSpawnController）仍在用，
     * 这里保持同一条生命周期的写法；{@link #tick()} 里还有一次兜底，二者不冲突。
     */
    @Override
    @SuppressWarnings("deprecation")
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, SpawnGroupData spawnData, CompoundTag dataTag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, spawnData, dataTag);
        // 自然生成 / 刷怪笼路径会走 finalizeSpawn；/summon 不会，所以 tick 里还有一次兜底
        this.ensureMobAttributes();
        return result;
    }

    @Override
    public void tick() {
        // 延迟攻击的计时放在 super.tick() 之前：goal 是在 super.tick() 里跑的，
        // 若放在之后，「本 tick 起手」的动作会在同一 tick 被扣掉 1 tick，释放帧就整体提前一 tick。
        this.tickDelayedAction();
        super.tick();
        // /summon 不调用 finalizeSpawn，且存档重载后静态属性表为空，这里补一次（每个实例只做一次）
        if (!this.level().isClientSide && !this.attributesApplied) {
            this.ensureMobAttributes();
        }
    }

    @Override
    public void die(DamageSource damageSource) {
        // 兜底：死亡后绝不能再有「延迟到释放帧才生效」的回调（否则尸体会打人 / 放法球），
        // 同时把动作清掉，避免死亡动画期间手臂还停在挥击的最后一帧。
        this.cancelDelayedAction();
        this.clearAction();
        super.die(damageSource);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        // 与 die() 同一目的：实体被移除（切维度、/kill、chunk 卸载）后回调里仍持有本实体引用，
        // 执行时可能去碰一个已移除的实体（发法球 / 造成伤害），所以这里也必须清一次。
        this.cancelDelayedAction();
        super.remove(reason);
    }

    /**
     * 登记 {@code MobSpawn.MobBaseAttributes} —— 不登记就等于「打人不掉血」。
     * <p>
     * <b>为什么必须做</b>：{@code MonsterAttackEvent.monsterAttackEvent} 对
     * 「玩家受伤 + 伤害来源是 Mob」的事件一律 {@code cancel}，改走 {@code causeCommonAttackToPlayer}，
     * 而后者取的伤害是 {@link MobAttributes#attackDamage(net.minecraft.world.entity.Mob)}。
     * 该方法只读 {@code MobSpawn.MobBaseAttributes.attackDamage} 这张表，
     * <b>没有原版 {@code Attributes.ATTACK_DAMAGE} 回退</b>，取不到就是 0。
     * 原版弓射出的箭同样走这条链路（箭的 owner 是本 Mob），所以远程攻击也依赖登记。
     * <p>
     * <b>key 规则（已核对 {@code MobSpawn.MobBaseAttributes#setMobBaseAttributes(Mob, MobAttributes)}
     * 与 {@code MobAttributes#attackDamage(Mob)} 的实现）</b>：
     * 写入用 {@code mob.getName().getString()}；读取先用同一个值，读不到再退到
     * {@code MobSpawn#getMobOriginName(mob)}（显示名第一个空格之后的部分，即去掉 "Lv.xx " 前缀）。
     * 也就是说「写入的 key」等于写入那一刻的显示名，所以<b>必须先设置显示名、再登记属性</b>：
     * 顺序反了就会先按实体类型名（随语言变化）写表，之后显示名变成 "Lv.xx &lt;名字&gt;"，
     * 两次查找（全名、去前缀名）都可能落空 → 该怪伤害恒为 0，而且不报错、不崩，极难排查。
     */
    protected void ensureMobAttributes() {
        this.attributesApplied = true;
        if (!this.hasCustomName()) {
            // 显示名决定属性表的 key，且 "Lv.xx " 前缀是通用的等级显示格式。
            // 先写名字、再查表/写表，保证两次 getString() 得到的 key 完全一致。
            this.setCustomName(Te.s("Lv." + this.defaultLevel() + " " + this.defaultDisplayName(),
                    CustomStyle.styleOfSky));
            this.setCustomNameVisible(true);
        }
        // 已经有别处（例如未来的 MobSpawnController）登记过，就不要覆盖它的数值
        if (MobSpawn.MobBaseAttributes.isRegisteredMob(this)) {
            return;
        }
        MobSpawn.MobBaseAttributes.setMobBaseAttributes(this, this.defaultMobAttributes());
    }

    /**
     * 显示名（不含 "Lv.xx " 前缀）。子类覆盖即可换名字。
     * <p>
     * 必须是「实例方法」而不是构造器参数：{@code Mob} 的构造期就调了 {@link #registerGoals()}，
     * 那时子类字段还没初始化；而本方法只在 {@link #ensureMobAttributes()} 里被调用（生成 / 首 tick），
     * 那时子类已经构造完成，可以安全地读子类字段或返回字面量。
     */
    protected String defaultDisplayName() {
        return DEFAULT_NAME;
    }

    /** 显示等级（只影响 "Lv.xx" 的展示，不影响数值）。子类覆盖即可换等级。 */
    protected int defaultLevel() {
        return DEFAULT_LEVEL;
    }

    /** 战斗数值表（攻击 / 防御 / 生命 / 移速…），见 {@link MobAttributes} 的构造器参数顺序。 */
    protected MobAttributes defaultMobAttributes() {
        return BASE_ATTRIBUTES;
    }

    // ------------------------------------------------------------------
    // 延迟攻击：动画播到 releaseTick 时执行回调
    // ------------------------------------------------------------------

    /**
     * 起手一次「基于动画的延迟攻击」：立刻播放 {@code actionId}，第 {@code releaseTick} tick 执行 {@code onRelease}。
     * <p>
     * <b>为什么需要这个机制</b>：VMD 的攻击动作（{@code sword_attack_1 / mana_attack}）的命中 / 释放帧
     * 在资产里是第 5 / 10 tick，同 tick 生效会出现「剑还没挥出去人已经掉血」的错位，
     * 和玩家侧 {@code DelayOperationWithAnimation} 的语义也不一致。
     * <p>
     * <b>为什么目标判定不在这里做</b>：距离 / 死亡这些条件属于「每种攻击各自的语义」
     * （近战看 4.5 格，法球看 30 格），机制层统一判定只会把两套规则混在一起。
     * 所以回调里由调用方自己再判一次。
     * <p>
     * <b>同一时刻只允许一个</b>：重复调用会直接覆盖前一个（旧的回调被丢弃、动作 id 也换掉），
     * 这正是我们要的「换招优先于旧招」，也避免了两个回调同时挂着互相抢同步字段。
     *
     * @param actionId    动作 id（{@code assets/vmd/player_animation/} 下的名字）
     * @param releaseTick 从调用这一 tick 起算，第几 tick 执行回调（0 = 下一 tick 立即执行）
     * @param onRelease    到点执行的回调
     */
    protected void startDelayedAction(String actionId, int releaseTick, Runnable onRelease) {
        if (this.level().isClientSide || onRelease == null) {
            return;
        }
        this.delayedActionId = actionId == null ? "" : actionId;
        this.delayedActionTicks = Math.max(0, releaseTick);
        this.delayedActionCallback = onRelease;
        // 动画立刻起播：客户端只认同步字段里的 id + seq，与这里的计时无关
        this.playAction(this.delayedActionId);
    }

    /**
     * 取消待执行的延迟动作（不碰同步字段里的动作 id —— 动作什么时候收招由起手方决定，
     * 例如 goal 收招时要先 {@code clearAction()} 再取消）。
     */
    protected void cancelDelayedAction() {
        this.delayedActionId = "";
        this.delayedActionTicks = NO_DELAYED_ACTION;
        this.delayedActionCallback = null;
    }

    /** 是否有待执行的延迟动作（攻击 goal 用它避免叠招）。 */
    protected boolean isDelayedActionPending() {
        return this.delayedActionCallback != null;
    }

    /**
     * 每 tick 递减，到 0 时执行并清空。
     * <p>
     * 先取出回调、清空状态、再执行：回调里可能会起手下一次动作（或让实体死亡触发 {@link #die}），
     * 如果执行完才清，回调里新起的动作会被紧接着清掉。
     */
    private void tickDelayedAction() {
        if (this.level().isClientSide || this.delayedActionCallback == null) {
            return;
        }
        // 先递减再判断：释放 tick 是「从起手那一 tick 起算的第几 tick」，
        // 起手发生在 super.tick() 里，所以这一 tick 不会被扣（见 tick() 的调用位置）。
        if (--this.delayedActionTicks > 0) {
            return;
        }
        Runnable callback = this.delayedActionCallback;
        this.cancelDelayedAction();
        callback.run();
    }

    // ------------------------------------------------------------------
    // 动作：服务端写、客户端读；seq 递增即「重播」
    // ------------------------------------------------------------------

    public boolean isCastleLordDancing() {
        return "blade_dance".equals(getActionId()) && "castle_lord".equals(getSkinFile());
    }

    @Override
    public boolean isPickable() {
        return !isCastleLordDancing() && super.isPickable();
    }

    @Override
    public boolean isAttackable() {
        return !isCastleLordDancing() && super.isAttackable();
    }

    @Override
    public String getActionId() {
        return this.entityData.get(DATA_ACTION);
    }

    @Override
    public int getActionSeq() {
        return this.entityData.get(DATA_ACTION_SEQ);
    }

    /** 服务端切换动作，同一动作通过序号变化重播。 */
    public void playAction(String id) {
        if (this.level().isClientSide) {
            return;
        }
        this.entityData.set(DATA_ACTION, id == null ? "" : id);
        this.entityData.set(DATA_ACTION_SEQ, this.entityData.get(DATA_ACTION_SEQ) + 1);
    }

    /** 服务端调用：回 idle，交还原版姿态。 */
    public void clearAction() {
        if (this.level().isClientSide) {
            return;
        }
        this.entityData.set(DATA_ACTION, "");
    }

    // ------------------------------------------------------------------
    // 存档：只存皮肤 6 项（键名与 VmdStandingNpc 完全一致）
    // ------------------------------------------------------------------

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("SkinName", this.getSkinName());
        tag.putString("SkinProperty", this.getSkinProperty());
        tag.putString("SkinSignature", this.getSkinSignature());
        tag.putString("SkinFile", this.getSkinFile());
        tag.putBoolean("Slim", this.isSlim());
        tag.putFloat("Scale", this.getSkinScale());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setSkinName(tag.getString("SkinName"));
        this.setSkinProperty(tag.getString("SkinProperty"), tag.getString("SkinSignature"));
        this.setSkinFile(tag.getString("SkinFile"));
        this.setSlim(tag.getBoolean("Slim"));
        // 读档时把缩放同时写回同步字段与普通字段：setSkinScale 内部会先写 dimensionScale、
        // 再写 DATA_SCALE 并 refreshDimensions（见该方法）。若绕开它只写 entityData，
        // 本 tick 内 getDimensions 仍会读到默认的 1.0，实体会先以错误 AABB 存在若干 tick。
        this.setSkinScale(tag.contains("Scale") ? tag.getFloat("Scale") : 1.0F);
        // 旧存档 / 手工生成的实体可能没有 SkinFile，兜底回默认皮肤，避免渲染成纯白
        if (this.getSkinFile().isEmpty()) {
            this.setSkinFile(DEFAULT_SKIN_FILE);
        }
    }

    // ------------------------------------------------------------------
    // 皮肤字段访问器（与 VmdStandingNpc 同名同义）
    // ------------------------------------------------------------------

    @Override
    public String getSkinName() {
        return this.entityData.get(DATA_SKIN_NAME);
    }

    public void setSkinName(String skinName) {
        this.entityData.set(DATA_SKIN_NAME, skinName == null ? "" : skinName);
    }

    @Override
    public String getSkinProperty() {
        return this.entityData.get(DATA_SKIN_PROPERTY);
    }

    @Override
    public String getSkinSignature() {
        return this.entityData.get(DATA_SKIN_SIGNATURE);
    }

    public void setSkinProperty(String value, String signature) {
        this.entityData.set(DATA_SKIN_PROPERTY, value == null ? "" : value);
        this.entityData.set(DATA_SKIN_SIGNATURE, signature == null ? "" : signature);
    }

    @Override
    public String getSkinFile() {
        return this.entityData.get(DATA_SKIN_FILE);
    }

    public void setSkinFile(String skinFile) {
        this.entityData.set(DATA_SKIN_FILE, skinFile == null ? "" : skinFile);
    }

    @Override
    public boolean isSlim() {
        return this.entityData.get(DATA_SLIM);
    }

    public void setSlim(boolean slim) {
        this.entityData.set(DATA_SLIM, slim);
    }

    @Override
    public float getSkinScale() {
        return this.entityData.get(DATA_SCALE);
    }

    /**
     * 设置实体大小（等比缩放）。
     * <p>
     * <b>为什么值没变就直接返回</b>：{@link #refreshDimensions()} 不只是改一个字段 ——
     * 它会把 AABB 重算、重设坐标，服务端还会在尺寸变大时把站在头顶的实体顶上去。
     * 存档读两次 / 命令反复写同一个值 / 同步字段回环时，这些动作都是纯浪费，
     * 而且可能让实体每 tick 抖动一下。
     * <p>
     * <b>为什么服务端和客户端都要刷新</b>：客户端也会在<b>实体构造器</b>里调到这里
     * （子类构造器里的 {@code setSkinScale(0.3F)}）。若只在服务端刷，
     * 客户端的初始 AABB 会停在构造期的临时值（{@link #dimensionScale} 尚未初始化 → 按 1.0 算），
     * 而服务端随后发来的同步值与客户端构造器写入的值相同，{@link #onSyncedDataUpdated} 会被原版
     * 「值没变就不回调」的判重挡掉，客户端 AABB 就再也不会被修正（表现为模型小、准星却选不中）。
     * 刷新本身是幂等的，两侧各刷一次没有副作用，也不会和同步字段形成回环。
     */
    public void setSkinScale(float scale) {
        float value = scale <= 0.0F ? 1.0F : scale;
        // 先同步普通字段：{@link #getDimensions} 只读它，且它必须与同步字段一致，
        // 否则会出现「模型 0.3 倍、碰撞箱仍按 1.0 倍」这种判定与视觉脱钩。
        this.dimensionScale = value;
        if (this.getSkinScale() == value) {
            return;
        }
        this.entityData.set(DATA_SCALE, value);
        this.refreshDimensions();
    }

    // ------------------------------------------------------------------
    // 实体大小：视觉缩放走同步字段 getSkinScale()，碰撞箱走普通字段 dimensionScale
    // （构造期 getDimensions 必须能读，不能碰同步字段；两者由 setSkinScale 等三处保持同步）
    // ------------------------------------------------------------------

    /**
     * 按实体大小等比例缩放碰撞箱，让「指定实体大小」真正生效。
     * <p>
     * <b>为什么必须覆写这个方法</b>：{@code EntityType} 里注册的 0.6 × 1.8 是写死的「注册尺寸」；
     * 渲染器 {@code SkinMobRenderer#scale} 只对 {@code PoseStack} 做缩放，改的是<b>模型</b>，
     * 完全不碰 AABB。不覆写这里，就是「模型放大、判定还是原大小」——
     * 视觉与碰撞箱必须共用同一个缩放值才有意义。
     * <p>
     * <b>为什么读 {@link #dimensionScale} 而不是 {@link #getSkinScale()}</b>：
     * 构造期（{@code Entity} 构造器里的 {@code setPos(0,0,0)} → {@code makeBoundingBox()}）
     * 就会走到本方法，此时同步字段可能还不可读（见 {@link #dimensionScale} 的注释）。
     * {@code 0.0F} 只可能出现在构造期（字段初始化器尚未执行），按 1.0 处理，
     * 避免给 Boss 这类不设缩放的实体留下一个 0.1 倍且永不刷新的 AABB。
     * <p>
     * <b>为什么是 {@code public} 而不是 {@code protected}</b>：1.20.1 的
     * {@code Entity#getDimensions(Pose)} 本身声明为 {@code public}
     * （{@code LivingEntity} 也以 {@code public} 覆写），
     * 覆写时收窄可见性会直接编译报错（cannot assign weaker access privileges）。
     * <p>
     * <b>为什么先调 super</b>：{@code LivingEntity#getDimensions} 已经乘过实体自己的
     * {@code getScale()} 属性，并且对 {@code Pose.SLEEPING} 有特殊处理；跳过 super 会丢掉那部分。
     * <p>
     * <b>{@code EntityDimensions#scale} 会不会缩放 eyeHeight</b>：<b>不会</b>，也不需要它来缩 ——
     * 1.20.1 的 {@code EntityDimensions} 只有 {@code width / height / fixed} 三个字段，
     * <b>没有</b> eyeHeight（eyeHeight 是 {@code Entity} 自己的字段）。{@code scale(s)} 内部只做
     * {@code new EntityDimensions(width * s, height * s, false)}。
     * 眼睛高度是在 {@link #refreshDimensions()} 里用
     * {@code getEyeHeight(pose, 新尺寸)} 重新算出来的（{@code LivingEntity} 最终落到
     * {@code Entity#getEyeHeight}：{@code height * 0.85F}），所以<b>只要刷新动作发生了，
     * eyeHeight 就会跟着新高度等比变化</b>；不刷新则一直停在旧值。
     * 这也是为什么 {@link #setSkinScale} 里必须显式调 {@link #refreshDimensions()}。
     */
    @Override
    public EntityDimensions getDimensions(Pose pose) {
        // 0.0F = 构造期（字段初始化器未执行），回退 1.0；下限 0.1：0 / 负数会让 AABB 退化甚至反向，
        // 碰撞与寻路都会直接崩坏（setSkinScale 已把 ≤0 归一成 1.0，这里的 0.1 只是最后一道保险）
        float scale = this.dimensionScale <= 0.0F ? 1.0F : this.dimensionScale;
        return super.getDimensions(pose).scale(Math.max(0.1F, scale));
    }

    /**
     * 同步字段变化回调：把 {@code DATA_SCALE} 抄进普通字段，并让客户端补一次碰撞箱刷新。
     * <p>
     * <b>为什么要抄进普通字段</b>：{@link #getDimensions(Pose)} 不能直接读同步字段（构造期会 NPE），
     * 这两份值必须始终一致，否则「模型 0.3 倍、碰撞箱 1.0 倍」。
     * <p>
     * <b>为什么客户端要在这里刷新</b>：客户端的缩放值来自 {@code DATA_SCALE} 同步，
     * 不经过 {@link #setSkinScale}；若不刷新，客户端 AABB 会一直是 0.6 × 1.8，
     * 放大 / 缩小后的模型就点不中（客户端准星选取用的是本地 AABB），也影响视锥剔除。
     * 原版自己也在这个回调里刷新尺寸（{@code Entity#onSyncedDataUpdated} 对
     * {@code DATA_SHARED_FLAGS_ID}（姿态）就是这么做的），所以在这里调 {@code refreshDimensions} 是安全路径。
     * <p>
     * 注意方法名是 {@code onSyncedDataUpdated}（没有 h）：1.20.1 官方映射里就叫这个，
     * 且 {@code Entity} 中声明为 {@code public}，覆写不能收窄可见性。
     */
    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_SCALE.equals(key)) {
            // 先抄进普通字段：{@link #getDimensions} 只认它（构造期不能读同步字段）
            float synced = this.entityData.get(DATA_SCALE);
            this.dimensionScale = synced <= 0.0F ? 1.0F : synced;
            if (this.level().isClientSide) {
                this.refreshDimensions();
            }
        }
    }
}
