package fun.wraq.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

public final class PlainRingRenderer implements ICurioRenderer {
    private static final RenderType SILVER = RenderType.entitySolid(
            new ResourceLocation("minecraft", "textures/block/iron_block.png"));
    private static final RenderType GREEN = RenderType.entitySolid(
            new ResourceLocation("minecraft", "textures/block/emerald_block.png"));

    // 模型单位为皮肤像素的 1/4。戒圈绕过手部外缘，留出皮肤外层的厚度。
    private final ModelPart band = bake(CubeListBuilder.create()
            .addBox(-3, -1, -10, 6, 2, 1)
            .addBox(-3, -1, 9, 6, 2, 1)
            .addBox(-3, -1, -9, 1, 2, 18)
            .addBox(2, -1, -9, 1, 2, 18)
            .addBox(-3, -2.5F, -11, 6, 5, 1));
    private final ModelPart gem = bake(CubeListBuilder.create()
            .addBox(-2, -2, -12, 4, 4, 1)
            .addBox(-1.5F, -1.5F, -13, 3, 3, 1));

    private static ModelPart bake(CubeListBuilder cubes) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("ring", cubes, PartPose.ZERO);
        return LayerDefinition.create(mesh, 48, 24).bakeRoot();
    }

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(
            ItemStack stack, SlotContext context, PoseStack pose, RenderLayerParent<T, M> parent,
            MultiBufferSource buffers, int light, float limbSwing, float limbSwingAmount,
            float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!(context.entity() instanceof AbstractClientPlayer player)
                || !(parent.getModel() instanceof PlayerModel<?> model) || player.isInvisible()) {
            return;
        }
        HumanoidArm arm = player.getMainArm();
        ModelPart hand = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        if (!hand.visible) return;

        pose.pushPose();
        hand.translateAndRotate(pose);
        float outerEdge = "slim".equals(player.getModelName()) ? 2 : 3;
        float x = (arm == HumanoidArm.RIGHT ? -1 : 1) * (outerEdge - 0.375F);
        pose.translate(x / 16, 8.75F / 16, 0);
        pose.scale(0.25F, 0.25F, 0.25F);
        band.render(pose, buffers.getBuffer(SILVER), light, OverlayTexture.NO_OVERLAY);
        gem.render(pose, buffers.getBuffer(GREEN), light, OverlayTexture.NO_OVERLAY, 0.65F, 1, 0.25F, 1);
        pose.popPose();
    }
}
