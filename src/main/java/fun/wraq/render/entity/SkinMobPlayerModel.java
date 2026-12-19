/** AI-Generated, 2026-12-12 */
package fun.wraq.render.entity;

import fun.wraq.common.impl.entity.ActionSource;
import fun.wraq.common.impl.entity.SkinSource;
import fun.wraq.entities.entities.skinmob.IceKnight;
import it.unimi.dsi.fastutil.ints.Int2ObjectLinkedOpenHashMap;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.fml.ModList;

/**
 * 玩家皮肤怪物的模型：原版 {@link PlayerModel}（64x64 皮肤 UV，wide / slim 两套）
 * + 两层自驱动的人形动作求值（见 {@link HumanoidActionAnimator}）。
 * <p>
 * <b>顺序不能颠倒</b>：先 {@code super.setupAnim}（走路摆动、挥臂、潜行等原版姿态），
 * 再让动作层覆盖。PAL 的 {@code updatePart} 是「把部件当前值作为基准再做变换」，
 * 所以它能叠在走路 / 挥臂之上；反过来先做动作再 {@code super}，动作会被原版直接覆盖掉。
 * <p>
 * 两套模型（wide / slim）各自持有一张「按实体 id 隔离」的 {@link HumanoidActionAnimator} 表：
 * 渲染器每帧只把当前生效的那套交给 {@code LivingEntityRenderer}，两套模型的求值状态互不干扰。
 *
 * <h2>为什么求值器必须按实体隔离（2026-12-12 修复）</h2>
 * 一个 {@code SkinMobRenderer} 实例是<b>按实体类型</b>注册的，同一类型的<b>所有</b>实体轮流用它，
 * 于是这个模型（以及它上面的 animator）是<b>渲染器实例级共享</b>的。animator 内部的状态
 * （{@code baseId} / {@code actId} / {@code actSeq} / {@code lastEntityTick} / 动作快照）
 * 全部是「一个实体一条时间轴」的语义，共享时会出现两种确定的错乱：
 * <ol>
 *     <li><b>互相顶掉 → 动画永远停在第 0~1 帧</b>：同一帧里 A 是 {@code ("idle","stab",1)}、
 *         B 是 {@code ("running","",1)}（追击分支每 tick 都调 {@code clearAction()}）。
 *         A 先渲染 → 建好动作层；B 紧接着渲染 → {@code actionId} 为空 → 把动作层清掉；
 *         下一帧 A 又因为 {@code actId} 已经是空串而<b>重建</b>动作层（currentTick 归 0）。
 *         每帧重建一次，动作就永远只在第 0~1 帧，而 {@code stab.json} 的第一个关键帧在
 *         tick 5 —— 看上去就是「完全不动」。（伤害由服务端回调结算，不受影响，所以是「有伤害没动画」。）</li>
 *     <li><b>闸门失效 → 基础层快进</b>：{@code lastEntityTick} 若被多个 {@code tickCount}
 *         不同的实体共用，一帧里会被多个不同值反复「判定为变化」，{@code tick()} 被多调几次，
 *         走动循环就会成倍加速（4 个实体 ≈ 12 倍速）。</li>
 * </ol>
 * 所以这里改成 {@code entityId -> animator}。Boss 只有一个实体，共享也看不出问题，
 * 这正是「Boss 动作正常、4 个信徒不动」的原因。
 *
 * <h2>为什么用 {@link Int2ObjectLinkedOpenHashMap} 而不是 {@code HashMap<Integer, …>}</h2>
 * 渲染是客户端高频路径：{@code HashMap<Integer, …>.get(int)} 每次都要装箱
 * （实体 id 很快超过 {@code Integer} 缓存上限 127），等于每帧每实体 new 一个对象。
 * fastutil 的 {@code int} 键表零装箱。它还是「访问顺序」链表：
 * {@code getAndMoveToFirst} 把刚用过的实体挪到表头，{@code lastIntKey()} 就是最久没渲染的那个，
 * 直接用它做 LRU 淘汰，不需要额外的链表或时间戳。
 * <p>
 * <b>容量与清理策略</b>：上限 {@link #MAX_ANIMATORS} = 16。客户端没有「实体卸载」回调，
 * 靠遍历清理会引入每帧开销；LRU 淘汰既保证表不会无界增长（实体会离开视野 / 被移除），
 * 又保证当前在视野里的实体（它们每帧都会被 {@code getAndMoveToFirst} 挪到表头）永远不会被淘汰。
 * 被淘汰的那个会先 {@code resetAll()}，把它曾写到共享 {@link ModelPart} 上的位移 / 弯曲还原掉。
 *
 * <p>
 * <b>移动循环层是纯客户端推导的</b>：服务端不发送 locomotion 状态，客户端每帧按
 * {@code getDeltaMovement()} 现算（见 {@link #locomotionId}）。这样服务端零成本，
 * 也不会因为网络延迟让「停下」晚半秒；代价是不同客户端看到的切换时刻可能差一两 tick，
 * 对一个纯表现层来说可以接受。
 */
public class SkinMobPlayerModel<T extends Mob & SkinSource & ActionSource> extends PlayerModel<T> {
    private static final boolean MO_BENDS_LOADED = ModList.get().isLoaded("mobends");

    /** 循环动作 id（短 id，{@link HumanoidActionAnimator} 会补 {@code vmd:} 前缀，资源在 assets/vmd/player_animation/）。 */
    private static final String LOCOMOTION_IDLE = "idle_standing";
    private static final String LOCOMOTION_WALKING = "walking";
    private static final String LOCOMOTION_RUNNING = "running";

    /**
     * 进入 running 的水平速度阈值（blocks/tick）。
     * <p>
     * 参考值：玩家冲刺约 0.28 blocks/tick，步行约 0.10~0.13，普通怪物追击通常 0.2~0.3。
     * 取 0.22 是为了让「玩家步行速度的怪物」落在 walking、追击 / 冲刺落在 running。
     */
    private static final double SPEED_RUNNING = 0.22D;
    /** 进入 walking 的水平速度阈值（blocks/tick）；低于它就是 idle。 */
    private static final double SPEED_WALKING = 0.02D;

    /**
     * 同时保留的「每实体求值器」上限。
     * <p>
     * 一个渲染器实例只服务一个实体类型，同屏同类实体通常远少于 16 个；
     * 超过就按 LRU 淘汰（策略见类注释）。取 16 而不是更大，是为了让最坏情况下的内存
     * （每份状态只有几十个 float + 两个 player）保持在可以忽略的量级。
     */
    private static final int MAX_ANIMATORS = 16;

    /**
     * 按 {@code entity.getId()} 隔离的求值器表，访问顺序 = 渲染顺序（表头最近用过）。
     * <p>
     * 值是每个实体独立的「两层时间轴 + 动作快照」；键是实体 id 而不是实体对象，
     * 避免持有实体引用（实体被移除后引用会拦住 GC，且 id 在客户端生命周期内唯一）。
     */
    private final Int2ObjectLinkedOpenHashMap<HumanoidActionAnimator> animators =
            new Int2ObjectLinkedOpenHashMap<>();

    public SkinMobPlayerModel(ModelPart root, boolean slim) {
        super(root, slim);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        if (MO_BENDS_LOADED && SkinMobMoBends.isRendering(entity)) {
            return;
        }
        // 每个实体一份求值状态：同一个模型被同类型的所有实体轮流 setupAnim，
        // 共享一份状态一定会互相顶掉（见类注释），旧代码「腿不像玩家」也有一部分是这么来的。
        this.animatorFor(entity.getId()).apply(this, locomotionId(entity), entity.getActionId(),
                entity.getActionSeq(), entity.tickCount, ageInTicks);
        if (entity instanceof IceKnight knight && IceKnight.FROST_CAST.equals(knight.getActionId())) {
            this.rightArm.xRot += knight.frostAimOffset(ageInTicks - entity.tickCount, this.rightArm.xRot);
            this.rightSleeve.copyFrom(this.rightArm);
        }
    }

    /**
     * 取（必要时创建）该实体的求值器，并把它标记为「最近使用」。
     * <p>
     * 命中时用 {@code getAndMoveToFirst}：既完成查找，又把该实体挪到访问顺序的表头，
     * 让 LRU 淘汰只会挑到那些已经不在视野里的实体。整条路径零装箱、零临时对象。
     */
    private HumanoidActionAnimator animatorFor(int entityId) {
        HumanoidActionAnimator animator = this.animators.getAndMoveToFirst(entityId);
        if (animator != null) {
            return animator;
        }
        animator = new HumanoidActionAnimator();
        // 新实体插到表头；随后从表尾（最久没渲染的）开始淘汰，新插入的这个不会立刻被淘汰
        this.animators.putAndMoveToFirst(entityId, animator);
        while (this.animators.size() > MAX_ANIMATORS) {
            HumanoidActionAnimator evicted = this.animators.remove(this.animators.lastIntKey());
            if (evicted != null) {
                // 被淘汰的实体可能正把 x/y/z 位移或 bend 留在共享 ModelPart 上，
                // 它不会再被 setupAnim 复位，所以这里必须主动还原一次（否则换实体渲染时残留）
                evicted.resetAll();
            }
        }
        return animator;
    }

    /**
     * 按移动速度挑基础循环动作。
     * <p>
     * 水平速度用 {@code entity.getDeltaMovement().horizontalDistance()}：单位是 blocks/tick，
     * 且只取 XZ 分量，这样跳跃 / 掉落 / 被击飞时的垂直分量不会误判成「在跑」。
     * 客户端可以直接调用——{@link Mob} 的 {@code deltaMovement} 由 {@code lerpTo} /
     * {@code lerpMotion} 在客户端维护，渲染时已是插值后的值。
     * <p>
     * 死亡（{@code !isAlive()}）固定回 idle：死亡动画期间实体的位置还会被推来推去，
     * 不拦一下会出现「尸体在跑步」。
     * <p>
     * <b>没有做滞回</b>：阈值附近来回抖动（例如怪物贴着玩家小碎步）确实可能反复切换。
     * 滞回需要「上一次的判定结果」这种每实体状态；本版已经把求值器按 entityId 隔离
     * （见 {@link #animatorFor(int)}），存这份状态的位置是有的，但「idle↔walking 抖动」
     * 属于表现调优，本轮只修「腿被 base 层覆盖」与「多实体共用状态」两个缺陷，不顺手改判定曲线，
     * 以免和实机手感一起变。真要加，加在 per-entity 的 animator 里即可，不要再回到模型字段上。
     */
    private static String locomotionId(Mob entity) {
        if (!entity.isAlive()) {
            return LOCOMOTION_IDLE;
        }
        double horizontalSpeed = entity.getDeltaMovement().horizontalDistance();
        if (horizontalSpeed > SPEED_RUNNING) {
            return LOCOMOTION_RUNNING;
        }
        if (horizontalSpeed > SPEED_WALKING) {
            return LOCOMOTION_WALKING;
        }
        return LOCOMOTION_IDLE;
    }

    /**
     * 取某个实体的求值器（不存在就创建）。仅供渲染器 / 调试使用，<b>不要</b>在渲染循环里
     * 通过它写状态——{@link #setupAnim} 每帧已经按 entityId 取过同一个实例。
     */
    public HumanoidActionAnimator getAnimator(int entityId) {
        return this.animatorFor(entityId);
    }
}
