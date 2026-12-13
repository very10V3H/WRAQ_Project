/** AI-Generated, 2026-12-12 */
package fun.wraq.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import fun.wraq.common.impl.entity.ActionSource;
import fun.wraq.common.impl.entity.SkinSource;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/**
 * 玩家皮肤怪物的渲染器：原版 {@link net.minecraft.client.model.PlayerModel} + 玩家皮肤 PNG。
 * <p>
 * 与 NPC 渲染器（{@code VmdStandingNpcRenderer}）的区别：这里<b>不</b>做主线可见性门控，
 * <b>不</b>做坐姿——那些是 NPC 语义，怪物一直站立、该看见就看见。
 * <p>
 * wide / slim 两套模型各烘一份，在 {@link #render} 里按 {@link SkinSource#isSlim()} 切换
 * （{@code LivingEntityRenderer.model} 是 protected 非 final 字段，可以安全替换）。
 * 装备层用 {@link SkinMobArmorLayer}（按 slim 委派），手持物品层用原版 {@link ItemInHandLayer}
 * （{@code PlayerItemInHandLayer} 是 {@code AbstractClientPlayer} 专用，不能用于自研实体）。
 */
public class SkinMobRenderer<T extends Mob & SkinSource & ActionSource>
        extends LivingEntityRenderer<T, SkinMobPlayerModel<T>> {

    private final SkinMobPlayerModel<T> wideModel;
    private final SkinMobPlayerModel<T> slimModel;

    public SkinMobRenderer(EntityRendererProvider.Context context) {
        super(context, new SkinMobPlayerModel<T>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        this.wideModel = this.model;
        this.slimModel = new SkinMobPlayerModel<T>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        this.addLayer(new SkinMobArmorLayer<>(this, context));
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight) {
        SkinMobPlayerModel<T> activeModel = entity.isSlim() ? this.slimModel : this.wideModel;
        this.model = activeModel;
        activeModel.setAllVisible(true);
        activeModel.crouching = false;
        activeModel.rightArmPose = rightArmPose(entity);
        activeModel.leftArmPose = entity.getOffhandItem().isEmpty()
                ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    /**
     * 主手手臂姿态：只区分「有物品 / 空手」。
     * <p>
     * <b>拉弓表现由 {@code bow_attack} 动作层提供</b>：本实体不再走原版
     * {@code startUsingItem} / {@code ArmPose.BOW_AND_ARROW} 那一套，手臂的拉弓、撒放、收弓全部由
     * {@link HumanoidActionAnimator} 在 {@code super.setupAnim} 之后写到 {@code rightArm / leftArm}
     * 上（关键帧在 {@code assets/vmd/player_animation/bow_attack.json}）。所以这里只保留
     * {@code ITEM} / {@code EMPTY} 两种静态姿态，不要再去判断 {@code isUsingItem()}——
     * 那会引入一条永远为 false 的死分支，并且和动作层抢手臂角度。
     */
    private static <T extends Mob & SkinSource & ActionSource> HumanoidModel.ArmPose rightArmPose(T entity) {
        return entity.getMainHandItem().isEmpty()
                ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
    }

    /**
     * 视觉缩放。
     * <p>
     * 必须与 {@code VmdSkinMonster#getDimensions} 读<b>同一个</b>缩放值：
     * 这里直接读同步字段 {@link SkinSource#getSkinScale()}（渲染一定发生在同步之后），
     * 那边读与它保持同步的普通字段 {@code dimensionScale}（构造期就要能读，不能碰同步字段）。
     * 两边不一致就会出现「模型大、判定小」。
     */
    @Override
    protected void scale(T entity, PoseStack poseStack, float partialTick) {
        float scale = entity.getSkinScale();
        if (scale != 1.0F) {
            poseStack.scale(scale, scale, scale);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return NpcSkinCache.resolve(entity);
    }

    /**
     * 取某个实体当前生效模型（wide 或 slim）上的求值器。
     * <p>
     * <b>必须带实体参数</b>：求值器是<b>按 entityId 隔离</b>的（同一类型的所有实体共享这个渲染器，
     * 也就共享两个模型实例，见 {@code SkinMobPlayerModel} 的类注释）。
     * 不能再用「模型上一个 animator」那种写法，那等于把多个实体的时间轴合成一条。
     * <p>
     * wide / slim 两套模型各有自己的动画状态表，本身就是隔离的；这里按 {@code isSlim()}
     * 选当前生效的那套，和 {@link #render} 里的选择规则一致。
     */
    public HumanoidActionAnimator getAnimator(T entity) {
        SkinMobPlayerModel<T> activeModel = entity.isSlim() ? this.slimModel : this.wideModel;
        return activeModel.getAnimator(entity.getId());
    }
}
