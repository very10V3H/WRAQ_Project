/** AI-Generated, 2026-12-12 */
package fun.wraq.render.entity;

import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Pair;
import dev.kosmx.playerAnim.impl.animation.AnimationApplier;
import dev.kosmx.playerAnim.impl.animation.IBendHelper;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import fun.wraq.common.util.Utils;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;

/**
 * 人形动作求值器：把 emotecraft / playerAnimator 的关键帧写到原版 {@link PlayerModel} 的部件上。
 * <p>
 * <b>CLIENT ONLY</b>：本类引用 {@link PlayerAnimationRegistry}，那是「客户端资源重载时填充的静态表」，
 * 专用服务器上没有这些类，引用即 {@code NoClassDefFoundError}。因此：
 * 服务端只允许把动作 id 字符串写进实体同步字段（见 {@code ActionSource}），
 * 绝不允许在服务端 new 本类或读取 {@link KeyframeAnimation}。
 * <p>
 * 为什么不用 PAL 的托管链路：PAL 的 {@code PlayerModelMixin} 里有
 * {@code instanceof AbstractClientPlayer} 短路，Mob 根本走不进去。但求值器本身是 public 的
 * （{@code KeyframeAnimationPlayer} / {@code AnimationApplier}），所以这里自己做「查表 → 推进 → 写部件」。
 *
 * <h2>两层结构（本版新增）</h2>
 * 同一个 {@link PlayerModel} 上叠两层求值，各自持有一份 {@code KeyframeAnimationPlayer + AnimationApplier}：
 * <ul>
 *     <li><b>基础层 / locomotion</b>（{@link #basePlayer}）：{@code idle_standing / walking / running}，
 *         资产是 bedrock 格式且 {@code loop:true}，由客户端按移动速度自动切换。
 *         它提供「一直存在」的底姿态；</li>
 *     <li><b>动作层 / action</b>（{@link #actPlayer}）：{@code bow_attack} 这类一次性动作，
 *         叠在基础层之上播放，播完把姿态还给基础层。</li>
 * </ul>
 * 两层各有独立的 player / applier，是因为它们的时间轴完全无关：基础层永远在跑，
 * 动作层随时被换招打断。共用一个 player 就必须在换招时重建整个时间轴，基础层会被迫重播。
 *
 * <h2>执行顺序（不能改）</h2>
 * <ol>
 *     <li>基础层 id 变化 → 重建基础层（不做任何复位，见下）；</li>
 *     <li>动作层 id / seq 变化 → 重建动作层；id 变空 → 释放动作层并复位；</li>
 *     <li>一个 game tick 只对<b>每个</b> applier 各调一次 {@code tick()}
 *         （共用 {@link #lastEntityTick} 闸门，否则 60fps 下动画快 3 倍）；</li>
 *     <li>{@code setTickDelta} 每帧（帧间插值交给它）；</li>
 *     <li><b>先</b>写基础层，<b>再</b>写动作层（动作层直接覆盖在基础层之上）；</li>
 *     <li>最后做一次覆盖层 {@code copyFrom}（见下）。</li>
 * </ol>
 *
 * <h2>为什么基础层永不走复位逻辑</h2>
 * 循环资产的 {@code isActive()} <b>永远为 true</b>，这一点可以在 PAL 源码里推出来：
 * GeckoLib 循环资产的 {@code stopTick} 被 {@code KeyframeAnimation} 构造函数改成
 * {@code endTick + 3}（{@code KeyframeAnimation.java:71}），而 {@code KeyframeAnimationPlayer#tick()}
 * 在 {@code currentTick > endTick} 时会先把 {@code currentTick} 折回 {@code returnToTick}
 * （{@code KeyframeAnimationPlayer.java:110-113}），因此永远到不了 {@code stopTick}，
 * 不会触发 {@code stop()}。所以基础层「播完」这个状态不存在，
 * 一旦给它加复位分支，等价于每帧把姿态写回静止姿势再叠一层，表现为整体抖动。
 * 切换 locomotion 时也<b>不</b>复位：直接换 player 重建即可，新的循环资产第一帧就覆盖全部被驱动的通道。
 *
 * <h2>为什么动作层快照必须在基础层应用之后拍</h2>
 * 动作结束时要把部件还给「动作开始前的姿态」。如果快照在 {@code applyParts(baseApplier)} 之前拍，
 * 拿到的只是 {@code super.setupAnim} 的原版姿态（走路/挥臂摆动 + 潜行），
 * 而动作层播放期间基础层一直在更新，复位后姿态会突然跳回原版姿态一帧，
 * 下一帧再被基础层拉回来 —— 视觉上就是每次动作结束闪一帧。
 * 所以快照的时机是：基础层写完 → 动作层第一次写部件<b>之前</b>。
 * <p>
 * 快照内容除了 {@code x/y/z} 还包含 {@code xRot/yRot/zRot}：原版 {@code setupAnim} 每帧都会重写旋转，
 * 但基础层资产只驱动部分通道（例如 {@code idle_standing} 没有躯干旋转），
 * 只有位置被复位、旋转不复位的话，动作层的最后一帧会残留在那些通道上。
 * <p>
 * 复位时只写回「动作层真的驱动过」的通道（{@link #actRestMask}）：动作层没碰过的通道，
 * 当前值已经是本帧的基础层 / 原版姿态，按快照整片覆盖会把它退回到动作开始那一帧，
 * 典型表现是动作结束时头突然转回起手时看的方向、闪一帧。
 *
 * <h2>PAL 核实点 1：角度单位（bedrock 资产的关键帧是「度」）</h2>
 * 结论：<b>度会被 PAL 自己转成弧度，不需要我们乘 {@code Math.toRadians}</b>。
 * <ul>
 *     <li>{@code GeckoLibSerializer.java:160} 调 {@code a[i].addKeyFrame(tick, value, ease, 0, true)}，
 *         第 5 个参数 {@code degrees = true}；</li>
 *     <li>{@code KeyframeAnimation.java:469-470}：
 *         {@code if (degrees && this.isAngle) value *= 0.01745329251f;} —— 度 → 弧度就发生在这里；</li>
 *     <li>{@code isAngle} 只对 pitch / yaw / roll 为 true（{@code KeyframeAnimation.java:226-228}，
 *         {@code StateCollection} 构造函数），x / y / z 是位移，不参与换算。</li>
 * </ul>
 * 反面印证：{@code KeyframeAnimationPlayer} 里 {@code RotationAxis} 全程用
 * {@code MathHelper.clampToRadian} 把值夹到 ±π（{@code KeyframeAnimationPlayer.java:367}），
 * 说明进到求值器的旋转值必须是弧度；如果 GeckoLibSerializer 漏了那一步换算，
 * 像 {@code walking.json} 里 {@code [0, 5, 0]} 就会被当成 5 弧度（clamp 后约 -73.5°），一个 5° 的躯干扭摆会变成大幅乱摆。
 * <b>所以不要在本类里再做一次 toRadians，那会重复换算成几乎不动的姿态。</b>
 *
 * <h2>PAL 核实点 2：躯干命名（torso vs body）</h2>
 * 现有 emotecraft 资产（{@code version < 3}）加载时 {@code torso} 会被改名成 {@code body}
 * （{@code AnimationJson.java:136}），bedrock 资产则保留 {@code torso}。两者落到不同的
 * {@code StateCollection} 上，而 {@code GeckoLibSerializer} 的符号 / 单位处理<b>只认字面名 {@code body}</b>：
 * <ul>
 *     <li>位移：{@code GeckoLibSerializer.java:147-150} —— 只有 {@code body} 的 x 取反并 {@code /16f}；
 *         其余部件（head / arm / leg / <b>torso</b>）只做 y 取反（{@code :151-153}）。
 *         也就是说 <b>torso 不会被 /16 缩小</b>，它和 head / arm 一样把 JSON 数值当像素增量直加
 *         （PAL 的默认值就是原版 pivot：head 0,0,0；leg 1.9,12,0.1；arm -5,2,0，
 *         见 {@code KeyframeAnimation.java:637-645}），所以「躯干位移大 16 倍」不会发生；
 *         真正被特殊对待的是 {@code body} 那条分支。</li>
 *     <li>旋转：{@code GeckoLibSerializer.java:155-158} —— 只有 {@code body} 的 pitch / yaw 取反（roll 不取反），
 *         <b>torso 不取反</b>。torso 和 body 在模型上是同一根骨头（PAL 的 {@code AnimationApplier.updatePart}
 *         把 {@code torso} 与 {@code body} 的 bend 相加后写同一部件，{@code AnimationApplier.java:30-34}），
 *         所以若 {@code body} 的取反是格式换算（而不是 PAL 内部约定），torso 资产的躯干俯仰 / 偏航就会整体反号。
 *         这一点静态无法判定，只能在实机看{@code running.json} 的躯干前倾方向，
 *         故留 {@link #TORSO_PITCH_SIGN} 这个可调常量，默认 1.0（保持 PAL 现状）。</li>
 *     <li>还有一个必须知道的前提：{@code AnimationBuilder} 在构造时就预置了全部 9 个部件
 *         （{@code KeyframeAnimation.java:647-655}），所以 {@code getBodyParts().keySet()}
 *         <b>永远同时包含 {@code body} 和 {@code torso}</b>。用 {@code containsKey("body")} 判断「该用哪个名字」
 *         会把 bedrock 资产静默判成 body（躯干通道什么都不写，动画看起来「丢了躯干」）。
 *         这里改用 {@link #isDriven}（该部件是否真的有关键帧）。</li>
 * </ul>
 *
 * <h2>base 层不驱动腿（{@link #BASE_LAYER_DRIVES_LEGS} = false）</h2>
 * 三个 locomotion 资产的腿是固定节拍的（{@code walking.json} 12 tick 一个循环，与移动速度无关），
 * 由 base 层写腿会把原版 {@code setupAnim} 按 {@code limbSwing} 算出的摆动整片覆盖掉，
 * 表现就是「移动时腿的节奏和实际速度对不上」（滑步）。所以 base 层只驱动上半身
 * （{@code head / body|torso / rightArm / leftArm}），腿交给原版；
 * 而 {@code action} 层（{@code stab / sword_attack_1 / mana_attack …}）<b>仍然</b>驱动腿，
 * 因为这些资产的腿部姿势（弓步、蹬地）是动作本身的一部分。
 * <p>
 * 这条规则要改两个地方，缺一不可：{@link #applyParts} 的 {@code driveLegs} 参数，
 * 以及 {@link #snapshotActionParts} 里给腿削掉旋转三位的掩码处理
 * （否则动作结束时会把腿写回动作起手那一帧，等于每播完一次动作就把腿冻住一次）。
 *
 * <h2>其他三个与 PAL 托管链路的关键差异</h2>
 * <ol>
 *     <li><b>覆盖层</b>：{@code hat / jacket / leftSleeve / rightSleeve / leftPants / rightPants}
 *         与基部件是 root 的<b>兄弟节点</b>，没有父子继承。原版是在 {@code setupAnim} 末尾用
 *         {@code copyFrom} 同步一次；我们的写入发生在 {@code super.setupAnim} 之后，
 *         所以必须再同步一次，漏了的表现是「皮肤第二层原地不动」；</li>
 *     <li><b>动作结束要还原</b>：写入的不只是旋转，还有 {@code ModelPart.x/y/z} 与 bendylib 的弯曲；
 *         玩家侧这两个由 PAL 的 mixin 每帧重置，Mob 侧走不到那个 mixin，所以这里自己快照 + 还原
 *         （见 {@link #restoreActionSnapshot()}）；</li>
 *     <li><b>bend（脊柱弯曲）</b>：PAL 在渲染期用矩阵栈做的 bend（{@code setupRotations} 那一层）
 *         只服务玩家，本版不实现；但 {@code updatePart} 内部会通过 bendylib 把 {@code bend}
 *         直接施加到部件的网格上，所以资产的 {@code bend} 通道实际上会生效——
 *         代价是动作结束后必须显式 {@code bend(part, null)}。</li>
 * </ol>
 */
public final class HumanoidActionAnimator {

    /** 与 {@link PlayerModel} 同名的 5 个固定部件；躯干单独处理（torso / body 二选一）。 */
    private static final String PART_HEAD = "head";
    private static final String PART_RIGHT_ARM = "rightArm";
    private static final String PART_LEFT_ARM = "leftArm";
    private static final String PART_RIGHT_LEG = "rightLeg";
    private static final String PART_LEFT_LEG = "leftLeg";
    /** emotecraft（{@code version < 3}，PAL 在加载时把 torso 改名成 body）的躯干通道名。 */
    private static final String PART_BODY = "body";
    /** bedrock / v3 资产的躯干通道名（本次新增的 idle_standing / walking / running 都用它）。 */
    private static final String PART_TORSO = "torso";

    /**
     * <b>base 层（{@code idle_standing / walking / running}）是否驱动腿部。</b>
     * <p>
     * 默认 <b>false</b>：腿交给原版 {@code HumanoidModel#setupAnim} 按 {@code limbSwing} 驱动。
     * <p>
     * 为什么：{@code idle_standing / walking / running} 三个资产里 {@code rightLeg / leftLeg} 都有关键帧
     * （{@code walking.json} 的腿是固定 12 tick 循环：-25° / +20°，与实体实际移动速度无关）。
     * base 层一旦 {@code updatePart} 腿，就会把原版按 {@code limbSwing} 算出来的摆动<b>整片覆盖</b>掉，
     * 于是「移动速度」和「腿部节拍」脱钩 —— 表现就是滑步 / 步频不对。
     * VMD 里的玩家侧腿部就是原版 {@code limbSwing} 驱动的，这里关掉 base 层对腿的写入即可对齐。
     * <p>
     * <b>只影响 base 层</b>：{@code action} 层（{@code stab / sword_attack_1 / mana_attack …}）的腿部姿势
     * 是动作本身的一部分（例如刺击的弓步），仍然照旧驱动腿（见 {@link #apply} 第 5 步）。
     * <p>
     * 改成 {@code true} 可一键回到旧行为（base 重新驱动腿），复位掩码会跟着自动调整。
     */
    private static final boolean BASE_LAYER_DRIVES_LEGS = false;

    /** {@link #snapshotActionParts} 里部件数组的下标（顺序：head, body, rightArm, leftArm, rightLeg, leftLeg）。 */
    private static final int SNAPSHOT_RIGHT_LEG = 4;
    private static final int SNAPSHOT_LEFT_LEG = 5;

    /** 只保留位移通道的掩码（bit0..2 = x/y/z，bit3..5 = pitch/yaw/roll）。 */
    private static final int MASK_POSITION_ONLY = 0b000111;

    /**
     * 躯干 pitch / yaw 的符号系数：1.0 = 完全按 PAL 求值结果写（当前默认），-1.0 = 取反。
     * <p>
     * 存在的原因：{@code GeckoLibSerializer} 只对 {@code body} 这个字面名做 pitch / yaw 取反
     * （{@code GeckoLibSerializer.java:155-158}），{@code torso} 不做，而两者在模型上是同一根骨头。
     * 若实机看到 {@code running.json} 的躯干前倾方向反了，把它改成 -1.0F 即可
     * （只会影响 torso 资产，且只在该部件真的驱动了 pitch / yaw 时生效，不会污染 {@code super.setupAnim} 的原版姿态）。
     * <p>
     * TODO 实机确认：跑起来看 running（前倾 10°）/ walking（左右扭 5°）的躯干方向是否与 body 资产（bow_attack）一致。
     */
    private static final float TORSO_PITCH_SIGN = 1.0F;

    // ------------------------------------------------------------------
    // 基础层：locomotion 循环（idle_standing / walking / running）
    // ------------------------------------------------------------------

    private KeyframeAnimationPlayer basePlayer;
    private AnimationApplier baseApplier;
    /** 当前基础层动作 id（空串 = 没有基础层）。循环资产只按 id 变化重建，不做复位。 */
    private String baseId = "";

    // ------------------------------------------------------------------
    // 动作层：一次性动作（bow_attack 等）
    // ------------------------------------------------------------------

    private KeyframeAnimationPlayer actPlayer;
    private AnimationApplier actApplier;
    /** 当前动作 id。动作自然播完后<b>保留</b>，否则实体还没清空 id 时会被每帧重建 -> 无限重播。 */
    private String actId = "";
    private int actSeq = -1;

    /** 两层共用的「一个 game tick 只 tick 一次」闸门。 */
    private int lastEntityTick = -1;

    /** 动作层写过的 6 个部件（用于结束时还原），顺序与 {@link #snapshotActionParts} 一致。 */
    private final ModelPart[] actTouchedParts = new ModelPart[6];
    /** 6 个部件 × (x, y, z, xRot, yRot, zRot)，即「基础层已应用」那一刻的姿态。 */
    private final float[] actRestPose = new float[36];
    /**
     * 6 个部件 × 动作层真正驱动过的通道位掩码（bit0..2 = x/y/z，bit3..5 = pitch/yaw/roll）。
     * 复位只写这些通道，理由见 {@link #restoreActionSnapshot()}。
     * <p>
     * <b>腿在 base 不驱动时会再削掉旋转三位</b>（见 {@link #snapshotActionParts} 里的注释）：
     * 那时腿的旋转归原版 {@code setupAnim} 所有，写回快照只会把它冻在旧帧。
     */
    private final int[] actRestMask = new int[6];
    /** 是否存在有效快照（无效时 {@link #restoreActionSnapshot()} 直接返回）。 */
    private boolean actSnapshotValid = false;

    /**
     * 在 {@code setupAnim} 里调用（必须是 {@code super.setupAnim} 之后）。
     *
     * @param model        当前生效的玩家模型（wide 或 slim，两套模型的求值器状态各自独立）
     * @param locomotionId 移动循环动作 id（{@code idle_standing / walking / running}，可带命名空间）；
     *                     空 / null 表示不铺基础层
     * @param actionId     一次性动作 id；空串表示当前没有动作层
     * @param seq          动作序号，变化即重播
     * @param entityTick   实体的 {@code tickCount}，只用于「一 tick 推进每层一次」的闸门
     * @param ageInTicks   原版 {@code setupAnim} 的第四个参数（= tickCount + partialTick）
     */
    public void apply(PlayerModel<?> model, String locomotionId, String actionId, int seq,
                      int entityTick, float ageInTicks) {
        // 1) 两层状态对齐（基础层换 locomotion 只重建、绝不复位；动作层换招 / 清空）
        ensureBaseLayer(locomotionId);
        ensureActionLayer(actionId, seq);

        // 2) 一个 game tick 只推进一次；两层共用一个闸门，避免其中一层被推快
        if (entityTick != this.lastEntityTick) {
            if (this.baseApplier != null) {
                this.baseApplier.tick();
            }
            if (this.actApplier != null && this.actPlayer.isActive()) {
                this.actApplier.tick();
            }
            this.lastEntityTick = entityTick;
        }

        // 3) 帧间插值：ageInTicks 的小数部分就是 partialTick
        float tickDelta = ageInTicks - (float) Math.floor(ageInTicks);
        boolean wrote = false;

        // 4) 先基础层（循环层永远在跑）
        if (this.baseApplier != null) {
            this.baseApplier.setTickDelta(tickDelta);
            // 腿是否由 base 层驱动由 BASE_LAYER_DRIVES_LEGS 决定：默认 false，把腿留给
            // super.setupAnim 的 limbSwing 摆动（理由见该常量注释）
            applyParts(this.baseApplier, model, this.basePlayer.getData(), BASE_LAYER_DRIVES_LEGS);
            wrote = true;
        }

        // 5) 再动作层：叠在基础层之上；快照必须在这里（基础层写完、动作层第一次写之前）拍
        if (this.actApplier != null) {
            if (this.actPlayer.isActive()) {
                this.actApplier.setTickDelta(tickDelta);
                if (!this.actSnapshotValid) {
                    snapshotActionParts(model);
                }
                // 动作层<b>始终</b>驱动腿：这些一次性资产的腿部姿势（弓步 / 蹬地）是动作的一部分
                applyParts(this.actApplier, model, this.actPlayer.getData(), true);
                wrote = true;
            } else {
                // 动作层播完：把「基础层姿态」写回去，并清掉 bend；之后姿态完全交给基础层 / 原版
                wrote = restoreActionSnapshot();
            }
        }

        // 6) 覆盖层必须在所有写入之后同步一次（见类注释第 1 条）
        if (wrote) {
            copyOverlay(model);
        }
    }

    /**
     * 把某一层的求值结果写到部件上。
     * <p>
     * 只写「该层资产里真实存在关键帧」的通道：PAL 对未启用的通道返回原值（等于不写），
     * 但少一次无意义写入更安全（也少一次 bendylib 调用）。
     *
     * @param driveLegs 是否驱动 {@code rightLeg / leftLeg}。base 层按 {@link #BASE_LAYER_DRIVES_LEGS}
     *                  传值（默认不碰腿，把腿留给原版 {@code limbSwing}），动作层恒为 {@code true}
     */
    private void applyParts(AnimationApplier applier, PlayerModel<?> model, KeyframeAnimation data,
                            boolean driveLegs) {
        Map<String, KeyframeAnimation.StateCollection> parts = data.getBodyParts();
        applyPart(applier, parts, PART_HEAD, model.head);
        applyPart(applier, parts, PART_RIGHT_ARM, model.rightArm);
        applyPart(applier, parts, PART_LEFT_ARM, model.leftArm);
        if (driveLegs) {
            applyPart(applier, parts, PART_RIGHT_LEG, model.rightLeg);
            applyPart(applier, parts, PART_LEFT_LEG, model.leftLeg);
        }
        applyTorso(applier, parts, model);
    }

    private void applyPart(AnimationApplier applier,
                           Map<String, KeyframeAnimation.StateCollection> parts,
                           String name, ModelPart part) {
        if (parts.containsKey(name)) {
            applier.updatePart(name, part);
        }
    }

    /**
     * 躯干：{@code body}（emotecraft）优先，其次 {@code torso}（bedrock）。
     * <p>
     * 判断依据是 {@link #isDriven} 而不是 {@code containsKey}：PAL 的 {@code AnimationBuilder}
     * 在构造时就预置了全部 9 个部件（{@code KeyframeAnimation.java:647-655}），
     * keySet 永远同时含有 body 和 torso，用 containsKey 会让 bedrock 资产的躯干通道静默失效。
     */
    private void applyTorso(AnimationApplier applier,
                            Map<String, KeyframeAnimation.StateCollection> parts,
                            PlayerModel<?> model) {
        String channel = torsoChannel(parts);
        if (channel == null) {
            return;
        }
        applier.updatePart(channel, model.body);
        if (PART_TORSO.equals(channel) && TORSO_PITCH_SIGN != 1.0F) {
            KeyframeAnimation.StateCollection torso = parts.get(PART_TORSO);
            // torso 没走 GeckoLibSerializer 的 body 符号处理，实机确认后再决定是否取反（见常量注释）
            if (torso.pitch.isEnabled() || torso.yaw.isEnabled()) {
                model.body.xRot *= TORSO_PITCH_SIGN;
                model.body.yRot *= TORSO_PITCH_SIGN;
            }
        }
    }

    /**
     * 躯干该用哪个 PAL 通道名：{@code body}（emotecraft）优先，其次 {@code torso}（bedrock）。
     * 判断依据是 {@link #isDriven} 而不是 {@code containsKey}，原因见 {@link #applyTorso} 的注释。
     */
    private static String torsoChannel(Map<String, KeyframeAnimation.StateCollection> parts) {
        if (isDriven(parts.get(PART_BODY))) {
            return PART_BODY;
        }
        if (isDriven(parts.get(PART_TORSO))) {
            return PART_TORSO;
        }
        return null;
    }

    /** 该部件是否真的有关键帧（PAL 在第一次 addKeyFrame 时把通道标记为 enabled）。 */
    private static boolean isDriven(KeyframeAnimation.StateCollection part) {
        return part != null && part.isEnabled();
    }

    // ------------------------------------------------------------------
    // 基础层：只按 id 变化重建
    // ------------------------------------------------------------------

    private void ensureBaseLayer(String locomotionId) {
        String id = locomotionId == null ? "" : locomotionId;
        if (id.equals(this.baseId)) {
            return;
        }
        // 循环资产不需要复位：直接丢掉旧 player，换成新 player（见类注释「为什么基础层永不走复位逻辑」）
        this.baseId = id;
        this.basePlayer = null;
        this.baseApplier = null;
        if (id.isEmpty()) {
            return;
        }
        KeyframeAnimation loaded = PlayerAnimationRegistry.getAnimation(resolveLocation(id));
        if (loaded == null) {
            // 资源不存在 / 客户端还没加载完：本帧不铺基础层，清空 baseId 以便下一帧重试
            this.baseId = "";
            return;
        }
        this.basePlayer = new KeyframeAnimationPlayer(loaded);
        this.baseApplier = new AnimationApplier(this.basePlayer);
    }

    // ------------------------------------------------------------------
    // 动作层：换招 / 重播 / 清空
    // ------------------------------------------------------------------

    private void ensureActionLayer(String actionId, int seq) {
        boolean requested = actionId != null && !actionId.isEmpty();

        if (!requested) {
            // 服务端把 id 清掉了（clearAction）：把部件还给基础层，并丢掉这层状态
            if (this.actPlayer != null) {
                restoreActionSnapshot();
                clearActionLayer();
            }
            return;
        }

        if (actionId.equals(this.actId) && seq == this.actSeq) {
            // 同一动作同一序号：继续用现有 player。已经播完的也保持原样（见 actId 字段注释）
            return;
        }

        KeyframeAnimation loaded = PlayerAnimationRegistry.getAnimation(resolveLocation(actionId));
        if (loaded == null) {
            // 资产不存在 / 客户端还没加载完：丢掉动作层，保留基础层，下一帧重试
            if (this.actPlayer != null) {
                restoreActionSnapshot();
                clearActionLayer();
            }
            return;
        }

        // 换招 / 重播：先把旧动作的残留写回，再重建
        if (this.actPlayer != null) {
            restoreActionSnapshot();
        }
        clearActionLayer();
        this.actPlayer = new KeyframeAnimationPlayer(loaded);
        this.actApplier = new AnimationApplier(this.actPlayer);
        this.actId = actionId;
        this.actSeq = seq;
        // 新动作必须重新拍快照（快照时机在基础层应用之后，见类注释）
        this.actSnapshotValid = false;
    }

    private void clearActionLayer() {
        this.actPlayer = null;
        this.actApplier = null;
        this.actId = "";
        this.actSeq = -1;
        this.actSnapshotValid = false;
    }

    // ------------------------------------------------------------------
    // 动作层快照 / 复位
    // ------------------------------------------------------------------

    /**
     * 记录「动作开始前那一刻」的 6 个部件姿态，以及动作层到底驱动了哪些通道。
     * <p>
     * 调用点固定在 {@link #apply} 的第 5 步（基础层已经写完），这样复位得到的是基础层姿态；
     * 只在 {@link #actSnapshotValid} 为 false 时记录一次，动作播放期间不会再被覆盖。
     */
    private void snapshotActionParts(PlayerModel<?> model) {
        if (this.actSnapshotValid) {
            return;
        }
        this.actSnapshotValid = true;
        KeyframeAnimation data = this.actPlayer.getData();
        Map<String, KeyframeAnimation.StateCollection> parts = data.getBodyParts();
        ModelPart[] modelParts = {model.head, model.body, model.rightArm, model.leftArm,
                model.rightLeg, model.leftLeg};
        // 与 modelParts 一一对应的 PAL 通道名；躯干按实际驱动情况取 body / torso
        String[] channelNames = {PART_HEAD, torsoChannel(parts), PART_RIGHT_ARM, PART_LEFT_ARM,
                PART_RIGHT_LEG, PART_LEFT_LEG};
        for (int i = 0; i < modelParts.length; i++) {
            ModelPart part = modelParts[i];
            this.actTouchedParts[i] = part;
            int base = i * 6;
            this.actRestPose[base] = part.x;
            this.actRestPose[base + 1] = part.y;
            this.actRestPose[base + 2] = part.z;
            this.actRestPose[base + 3] = part.xRot;
            this.actRestPose[base + 4] = part.yRot;
            this.actRestPose[base + 5] = part.zRot;
            String channelName = channelNames[i];
            int mask = channelName == null
                    ? 0 : channelMask(parts.get(channelName));
            // 复位掩码必须与「base 层是否驱动腿」保持一致（两处别只改一处）：
            // base 不驱动腿时，腿的 xRot/yRot/zRot 每帧都会被 super.setupAnim 按 limbSwing 重写。
            // 若把旋转也记进掩码，动作结束（restoreActionSnapshot）就会把腿写回「动作起手那一帧」，
            // 腿被冻结在旧帧上（又一次滑步 / 僵硬），而且是每播完一次动作卡一次。
            // 位移 x/y/z 原版<b>不会</b>重置，所以仍然必须还原，只削掉旋转三位。
            if (!BASE_LAYER_DRIVES_LEGS && (i == SNAPSHOT_RIGHT_LEG || i == SNAPSHOT_LEFT_LEG)) {
                mask &= MASK_POSITION_ONLY;
            }
            this.actRestMask[i] = mask;
        }
    }

    /** 该通道被驱动的轴：bit0..2 = x/y/z，bit3..5 = pitch/yaw/roll。 */
    private static int channelMask(KeyframeAnimation.StateCollection channel) {
        if (channel == null) {
            return 0;
        }
        int mask = 0;
        if (channel.x.isEnabled()) {
            mask |= 1;
        }
        if (channel.y.isEnabled()) {
            mask |= 1 << 1;
        }
        if (channel.z.isEnabled()) {
            mask |= 1 << 2;
        }
        if (channel.pitch.isEnabled()) {
            mask |= 1 << 3;
        }
        if (channel.yaw.isEnabled()) {
            mask |= 1 << 4;
        }
        if (channel.roll.isEnabled()) {
            mask |= 1 << 5;
        }
        return mask;
    }

    /**
     * 把动作层驱动过的通道还回快照姿态（即基础层姿态），并取消 bend 弯曲。
     * <p>
     * 必须自己做的原因：{@code AnimationApplier#updatePart} 除了写旋转，还会
     * <ol>
     *     <li>写 {@code ModelPart.x/y/z} 位置偏移 —— {@code setupAnim} 不重置这三个字段；</li>
     *     <li>通过 bendylib 给模型网格施加 {@code bend} 弯曲 —— PAL 对玩家是在
     *         {@code setupAnim} 头部用 mixin 每帧重置的，而那个 mixin 对 Mob 短路，
     *         所以弯曲会永久留在网格上（表现为手臂一直歪着）。</li>
     * </ol>
     * PAL 自己的 resetBend 也是 {@code bend(part, null)}。
     * <p>
     * <b>只写回被驱动的通道</b>（{@link #actRestMask}）：动作层没碰过的通道，当前值是
     * 「本帧」的基础层 / 原版姿态；按快照（动作开始那一帧）整片覆盖会把它们退回到旧帧，
     * 典型表现是动作结束时头突然转回起手时看的方向、闪一帧。
     * <p>
     * <b>腿的旋转不还</b>（{@link #BASE_LAYER_DRIVES_LEGS} = false 时）：本方法在
     * {@code super.setupAnim} 之后执行，此刻腿的旋转已经是<b>本帧</b>按 {@code limbSwing} 算好的值；
     * 写回快照（动作起手那一帧）等于把腿冻回旧帧。位移仍要还，因为原版不重置 x/y/z。
     * 掩码在 {@link #snapshotActionParts} 里就削掉了腿的旋转三位，所以这里不需要额外分支。
     *
     * @return 是否真的做了复位（没有有效快照时返回 false）
     */
    private boolean restoreActionSnapshot() {
        if (!this.actSnapshotValid) {
            return false;
        }
        this.actSnapshotValid = false;
        for (int i = 0; i < this.actTouchedParts.length; i++) {
            ModelPart part = this.actTouchedParts[i];
            int mask = this.actRestMask[i];
            this.actTouchedParts[i] = null;
            this.actRestMask[i] = 0;
            if (part == null) {
                continue;
            }
            int base = i * 6;
            if ((mask & 1) != 0) {
                part.x = this.actRestPose[base];
            }
            if ((mask & (1 << 1)) != 0) {
                part.y = this.actRestPose[base + 1];
            }
            if ((mask & (1 << 2)) != 0) {
                part.z = this.actRestPose[base + 2];
            }
            if ((mask & (1 << 3)) != 0) {
                part.xRot = this.actRestPose[base + 3];
            }
            if ((mask & (1 << 4)) != 0) {
                part.yRot = this.actRestPose[base + 4];
            }
            if ((mask & (1 << 5)) != 0) {
                part.zRot = this.actRestPose[base + 5];
            }
            // 弯曲不走掩码：残留弯曲会永久留在网格上，宁可无条件清（现有资产都没有 bend 通道）
            IBendHelper.INSTANCE.bend(part, (Pair<Float, Float>) null);
        }
        return true;
    }

    /** 覆盖层与基部件是兄弟节点，没有父子继承，必须在所有写入之后同步一次。 */
    private static void copyOverlay(PlayerModel<?> model) {
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftPants.copyFrom(model.leftLeg);
        model.rightPants.copyFrom(model.rightLeg);
    }

    /**
     * 动作 id 的命名空间解析。
     * <p>
     * 实体侧写的是短 id（{@code playAction("bow_attack")} / locomotion 的 {@code "walking"}），
     * 资源在 {@code assets/vmd/player_animation/} 下，对应 {@code vmd:xxx}；
     * 若调用方显式写了命名空间（{@code "vmd:xxx"}），原样使用。
     */
    private static ResourceLocation resolveLocation(String actionId) {
        return actionId.indexOf(':') >= 0
                ? new ResourceLocation(actionId)
                : new ResourceLocation(Utils.MOD_ID, actionId);
    }

    /** 只清动作层（基础层继续跑）。调用前会把姿态还给基础层。 */
    public void reset() {
        restoreActionSnapshot();
        clearActionLayer();
    }

    /** 两层全清（例如模型被丢弃 / 换实体时）。 */
    public void resetAll() {
        reset();
        this.basePlayer = null;
        this.baseApplier = null;
        this.baseId = "";
    }
}
