/** AI-Generated, 2026-12-12 */
package fun.wraq.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import fun.wraq.common.impl.entity.ActionSource;
import fun.wraq.common.impl.entity.SkinSource;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.Mob;

/**
 * 玩家皮肤怪物的盔甲渲染层：按 slim / wide 委派到对应模型的 {@link HumanoidArmorLayer}。
 * <p>
 * 为什么要同时持有两套：{@code HumanoidArmorLayer} 的内外盔甲模型在构造时就固定了，
 * 而 {@code LivingEntityRenderer#addLayer} 是 {@code final}，渲染期无法动态增删层，
 * 只能两套都建好、按 {@link SkinSource#isSlim()} 委派——否则细臂模型穿盔甲会肩膀错位。
 * <p>
 * 与 NPC 版（{@code VmdStandingNpcArmorLayer}）的唯一区别是泛型化：入参是
 * {@code T extends Mob & SkinSource & ActionSource}，不与具体实体类型耦合。
 */
public class SkinMobArmorLayer<T extends Mob & SkinSource & ActionSource>
        extends RenderLayer<T, SkinMobPlayerModel<T>> {

    private final HumanoidArmorLayer<T, SkinMobPlayerModel<T>, HumanoidArmorModel<T>> wideArmor;
    private final HumanoidArmorLayer<T, SkinMobPlayerModel<T>, HumanoidArmorModel<T>> slimArmor;

    public SkinMobArmorLayer(RenderLayerParent<T, SkinMobPlayerModel<T>> parent,
                             EntityRendererProvider.Context context) {
        super(parent);
        this.wideArmor = new HumanoidArmorLayer<>(parent,
                new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                context.getModelManager());
        this.slimArmor = new HumanoidArmorLayer<>(parent,
                new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM_INNER_ARMOR)),
                new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM_OUTER_ARMOR)),
                context.getModelManager());
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, T entity,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        (entity.isSlim() ? this.slimArmor : this.wideArmor).render(poseStack, bufferSource, packedLight,
                entity, limbSwing, limbSwingAmount, partialTick, ageInTicks, netHeadYaw, headPitch);
    }
}
