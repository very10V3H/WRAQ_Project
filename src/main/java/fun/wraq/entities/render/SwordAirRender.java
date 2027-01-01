package fun.wraq.entities.render;

import com.mojang.blaze3d.vertex.PoseStack;
import fun.wraq.projectiles.mana.swordair.SwordAir;
import fun.wraq.render.entity.IaijutsuRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class SwordAirRender extends EntityRenderer<SwordAir> {
    public SwordAirRender(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(SwordAir entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        if (entity.getDeltaMovement().lengthSqr() < 0.001) return;
        poseStack.pushPose();
        poseStack.translate(0, entity.getBbHeight() / 2, 0);
        IaijutsuRenderer.drawInfusedBlade(bufferSource.getBuffer(RenderType.lightning()),
                poseStack.last().pose(), entity.slashDirection(), entity.slash(), entity.tickCount + partialTick);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(SwordAir entity) {
        return null;
    }
}
