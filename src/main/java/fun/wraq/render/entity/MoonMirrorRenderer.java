package fun.wraq.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import fun.wraq.common.registry.ModItems;
import fun.wraq.entities.entities.MoonMirror;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class MoonMirrorRenderer extends MobRenderer<MoonMirror, MoonMirrorRenderer.MirrorModel> {
    private static final ResourceLocation LIGHT_GLOW = new ResourceLocation("vmd", "textures/entity/npc/artemis_light_glow.png");
    private static final ResourceLocation SKY_GLOW = new ResourceLocation("vmd", "textures/entity/npc/artemis_sky_glow.png");

    public MoonMirrorRenderer(EntityRendererProvider.Context context) {
        super(context, new MirrorModel(context.bakeLayer(ModelLayers.PLAYER_SLIM)), .45f);
        addLayer(new ArtemisDiademLayer(this));
        addLayer(new RenderLayer<MoonMirror, MirrorModel>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, MoonMirror mob,
                               float swing, float amount, float partial, float age, float yaw, float pitch) {
                if (mob.isInvisible()) return;
                RenderType glow = RenderType.eyes(mob.isSky() ? SKY_GLOW : LIGHT_GLOW);
                getParentModel().renderToBuffer(pose, buffers.getBuffer(glow), LightTexture.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            }
        });
        addLayer(new ItemInHandLayer<MoonMirror, MirrorModel>(this, context.getItemInHandRenderer()) {
            private final ItemStack staff = ModItems.MOON_SCEPTRE.get().getDefaultInstance();
            private final ItemStack blade = ModItems.MOON_KNIFE.get().getDefaultInstance();
            private final ItemStack shield = ModItems.MOON_SHIELD.get().getDefaultInstance();

            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, MoonMirror mob,
                               float swing, float amount, float partial, float age, float yaw, float pitch) {
                renderArmWithItem(mob, mob.isSky() ? staff : blade, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
                        HumanoidArm.RIGHT, pose, buffers, light);
                if (!mob.isSky()) {
                    renderArmWithItem(mob, shield, ItemDisplayContext.THIRD_PERSON_LEFT_HAND,
                            HumanoidArm.LEFT, pose, buffers, light);
                }
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(MoonMirror mob) {
        return NpcSkinCache.resolve(mob);
    }

    static final class MirrorModel extends SkinMobPlayerModel<MoonMirror> {
        MirrorModel(ModelPart root) {
            super(root, true);
        }

        @Override
        public void setupAnim(MoonMirror mob, float swing, float amount, float age, float yaw, float pitch) {
            rightArmPose = ArmPose.ITEM;
            leftArmPose = mob.isSky() ? ArmPose.EMPTY : ArmPose.BLOCK;
            super.setupAnim(mob, swing, amount, age, yaw, pitch);
            if (!mob.isPreview()) {
                float drift = (float) Math.sin(age * .12f) * .08f;
                float speed = (float) Math.min(1, Math.hypot(mob.getX() - mob.xo, mob.getZ() - mob.zo) * 2);
                float lean = .10f + speed * .48f;
                body.xRot += lean;
                jacket.copyFrom(body);
                rightLeg.xRot = .42f + drift + lean;
                leftLeg.xRot = -.24f - drift + lean;
                rightLeg.zRot = .13f;
                leftLeg.zRot = -.11f;
                rightLeg.z = leftLeg.z = -4 * lean;
                rightPants.copyFrom(rightLeg);
                leftPants.copyFrom(leftLeg);
            }
            if (!mob.getActionId().isEmpty()) return;
            if (mob.isSky()) {
                rightArm.xRot = mob.isAggressive() ? -2.5f : -1.1f;
                leftArm.zRot = -.4f;
            } else {
                leftArm.xRot = -.8f + leftArm.xRot * .25f;
                leftArm.yRot = .26f;
            }
            rightSleeve.copyFrom(rightArm);
            leftSleeve.copyFrom(leftArm);
        }
    }
}
