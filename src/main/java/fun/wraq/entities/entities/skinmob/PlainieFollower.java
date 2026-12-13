/** AI-Generated, 2026-12-12 */
package fun.wraq.entities.entities.skinmob;

import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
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

/**
 * AI-Generated, 2026-12-12
 * 副本「普莱尼」的 4 名普通信徒：把 Boss 的玩家皮肤模型按 <b>0.3 倍</b>缩小，
 * 主手持「平原短匕」（{@code plainsword0}），只做一件事——<b>主动贴近玩家、贴脸近战</b>。
 * <p>
 * <b>为什么另起一个类，而不是复用 {@link PlainieMob}</b>：
 * Boss 的语义是「始终保持在 6 格以上 + 法球输出 + 治疗光环」（{@code PlainieKiteGoal / PlainieManaGoal}
 * + {@code PlainieMob#tick()} 里的光环），信徒的语义与它<b>完全相反</b>：要贴身、只有近战、没有光环。
 * 若让信徒继承 Boss，就得在 Boss 的每条逻辑里塞 {@code if (isFollower)} 分支，
 * 既污染 Boss 又容易在后续改动里把两套行为串味；所以这里做成并列的子类，只共享表现层与底层机制。
 * <p>
 * <b>共享 / 覆盖的边界</b>：
 * <ul>
 *     <li>继承：皮肤解析（{@code SkinSource}）、动作层求值（{@code HumanoidActionAnimator}）、
 *         延迟攻击（{@link VmdSkinMonster#startDelayedAction}）、属性登记
 *         （{@link VmdSkinMonster#ensureMobAttributes}）、死亡 / 移除时清理延迟回调；</li>
 *     <li>覆盖：显示名 / 等级 / 战斗数值（{@link #defaultDisplayName()} 等三个方法）、
 *         原版属性（{@link #createAttributes()}）、AI（{@link #registerGoals()}）。</li>
 * </ul>
 * <p>
 * <b>0.3 倍是怎么生效的</b>：{@link #setSkinScale(float)} 写的是同步字段 {@code DATA_SCALE}，
 * 同一个值被两处消费——{@code SkinMobRenderer#scale} 缩模型（视觉），
 * {@link VmdSkinMonster#getDimensions} 缩 AABB（判定）。只改一处就会出现「小模型、大碰撞箱」。
 * 注册尺寸（{@code ModEntityType.PLAINIE_FOLLOWER}）保持 0.6 × 1.8 的「玩家基准」，
 * 由缩放去乘 0.3，<b>不要</b>在注册里直接写 0.18。
 * <p>
 * <b>为什么不 {@code setPersistenceRequired()}</b>：信徒是副本机制的一部分，不是独立 Boss。
 * {@code NoTeamInstance#reset} 会 {@code remove(KILLED)} 掉整个 {@code mobList}（含信徒），
 * 而 persist 只影响「玩家走远后能否被自然清除」，对副本重置没有任何帮助；
 * 反过来若副本逻辑将来改成「玩家离开就清场」，persist 反而会让信徒残留。
 */
public class PlainieFollower extends VmdSkinMonster {

    /** 显示名（不含 "Lv.xx " 前缀）。与副本里 {@code MobSpawn.setMobCustomName} 的写法保持一致。 */
    private static final String NAME = "普莱尼信徒";
    /** 等级：旧幼年僵尸村民信徒是 5 级，这里保持不变（只影响 "Lv.5" 的展示与经验换算）。 */
    private static final int LEVEL = 5;
    /** 与 Boss 同皮肤 → 缩小后就是「小号普莱尼」，不需要新贴图。 */
    private static final String SKIN_FILE = "skin_monster_forest_guard";
    /** 0.3 倍：需求指定的信徒体型。 */
    private static final float SKIN_SCALE = 0.3F;

    /**
     * 战斗数值表：攻击 100 / 防御 40 / 法防 40 / 暴击 0.2 / 暴伤 1 /
     * 穿透 0 / 固定穿透 0 / 吸血 0 / 生命 1000 / 移速 0.2。
     * <p>
     * <b>参数顺序以 {@link MobAttributes} 的定义为准</b>：
     * {@code (attackDamage, defence, manaDefence, critRate, critDamage, defencePenetration,
     * defencePenetration0, healthSteal, maxHealth, movementSpeed)}——
     * <b>不是</b>原版 {@code Attributes} 的顺序，写反了不会报错，只会变成「攻击 0 / 生命 0」这种查不出来的错。
     */
    private static final MobAttributes ATTRIBUTES =
            new MobAttributes(100, 40, 40, 0.2, 1, 0, 0, 0, 1000, 0.2);

    public PlainieFollower(EntityType<? extends PlainieFollower> entityType, Level level) {
        super(entityType, level);
        // 主手「平原短匕」：复用 ModItems 里已有的物品（注册名 plainsword0）与它的模型 / 材质，不新建物品。
        // 父类构造器先塞了一把弓（皮肤弓手的默认外观），这里显式覆盖掉，否则信徒会拿弓挥匕首的动作。
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.PLAIN_SWORD_0.get()));
        // 与 Boss 同皮肤：0.3 倍缩小后就是小号普莱尼
        this.setSkinFile(SKIN_FILE);
        // 模型 + 碰撞箱一起缩到 0.3 倍（见类注释）
        this.setSkinScale(SKIN_SCALE);
        // 刻意不 setPersistenceRequired()：信徒要随副本 reset 一起被清掉（见类注释）
    }

    /**
     * 原版属性（生命 / 移速 / 攻击 / 索敌距离 / 击退抗性）。
     * <p>
     * 与 {@link #ATTRIBUTES} 是<b>两份</b>数据，这不是冗余：
     * {@code MobSpawn.MobBaseAttributes.setMobBaseAttributes} 登记时会把
     * {@code MAX_HEALTH / MOVEMENT_SPEED / KNOCKBACK_RESISTANCE} 按表里的值改写；
     * 但 {@code FOLLOW_RANGE}（索敌半径）只存在于原版属性里，必须在这里给。
     * 取 30 与 {@code PlainieFollowerMeleeGoal} 的追击半径对齐：
     * 否则会出现「玩家站在 35 格处，信徒看得见却打不到、也不追」。
     */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.ATTACK_DAMAGE, 100.0D)
                .add(Attributes.FOLLOW_RANGE, 30.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.0D);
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
     * 与「匕首近战」完全冲突；留着它只会出现「信徒一边射箭一边挥刀」。
     * <p>
     * <b>只能用字面量 / static 常量</b>：{@code Mob} 的构造器里就会调用本方法，
     * 此时子类的实例字段还没初始化（父类构造器先跑），所以这里不读任何实例字段。
     */
    @Override
    protected void registerGoals() {
        // 0：浮水，否则掉进水里会淹死
        this.goalSelector.addGoal(0, new FloatGoal(this));
        // 1：主动近战（追击 + 贴身挥刀）。只此一个攻击 goal —— 信徒没有法球、没有走位 goal
        this.goalSelector.addGoal(1, new PlainieFollowerMeleeGoal(this));
        // 6：巡逻，否则脱战后完全静止，像一尊雕塑
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        // 8：注视 / 随机张望，让实体看起来是「活的」
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        // 被打反击
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // 主动索敌（否则只能被外部 setTarget 驱动）。
        // 第三个参数 true = 索敌时要求视线，与 Boss 保持一致；但攻击 goal 的 canUse 刻意不要求视线，
        // 否则玩家躲到墙后，已经锁定的信徒会立刻发呆（见 PlainieFollowerMeleeGoal 类注释）。
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }
}
