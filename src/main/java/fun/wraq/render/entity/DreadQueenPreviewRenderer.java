package fun.wraq.render.entity;

import com.github.alexthe666.iceandfire.client.model.ModelDreadQueen;
import com.github.alexthe666.iceandfire.client.model.util.HideableModelRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fun.wraq.common.registry.ModItems;
import fun.wraq.entities.entities.MoonMirror;
import net.minecraft.client.model.SkeletonModel;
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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class DreadQueenPreviewRenderer extends MobRenderer<MoonMirror, DreadQueenPreviewRenderer.MirrorModel> {
    private static final ResourceLocation BODY = new ResourceLocation("iceandfire", "textures/models/dread/dread_queen.png");
    private static final ResourceLocation EYES = new ResourceLocation("iceandfire", "textures/models/dread/dread_queen_eyes.png");

    public DreadQueenPreviewRenderer(EntityRendererProvider.Context context) {
        super(context, new MirrorModel(context.bakeLayer(ModelLayers.SKELETON)), .45f);
        addLayer(new RenderLayer<MoonMirror, MirrorModel>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, MoonMirror mob,
                               float swing, float amount, float partial, float age, float yaw, float pitch) {
                if (mob.isInvisible()) return;
                boolean sky = mob.isSky();
                getParentModel().queen.body.render(pose, buffers.getBuffer(RenderType.eyes(EYES)),
                        LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                        sky ? .35f : 1f, sky ? .72f : .88f, sky ? 1f : .28f, 1);
            }
        });
        addLayer(new ItemInHandLayer<MoonMirror, MirrorModel>(this, context.getItemInHandRenderer()) {
            private final ItemStack bow = ModItems.MOON_BOW.get().getDefaultInstance();
            private final ItemStack blade = ModItems.MOON_KNIFE.get().getDefaultInstance();
            private final ItemStack shield = ModItems.MOON_SHIELD.get().getDefaultInstance();

            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, MoonMirror mob,
                               float swing, float amount, float partial, float age, float yaw, float pitch) {
                // 天镜的 AI 仍持原版弓，只有客户端显示尘风。
                renderArmWithItem(mob, mob.isSky() ? bow : blade, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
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
        return BODY;
    }

    // 女皇原动画器只接受 EntityDreadQueen。使用流浪者的姿势驱动女皇骨骼，保留拉弓和挥刀动作。
    static final class MirrorModel extends SkeletonModel<MoonMirror> {
        private final ModelDreadQueen queen = new ModelDreadQueen(0);
        private boolean sky;

        MirrorModel(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(MoonMirror mob, float swing, float amount, float age, float yaw, float pitch) {
            super.setupAnim(mob, swing, amount, age, yaw, pitch);
            sky = mob.isSky();
            rotate(queen.body, body);
            rotate(queen.head, head);
            rotate(queen.armRight, rightArm);
            rotate(queen.armLeft, leftArm);
            rotate(queen.legRight, rightLeg);
            rotate(queen.legLeft, leftLeg);
            queen.cloak.rotateAngleX = .08f + .36f * amount + .035f * Mth.sin(age * .11f);
            if (!sky) {
                queen.armLeft.rotateAngleX = -.8f + leftArm.xRot * .25f;
                queen.armLeft.rotateAngleY = .26f;
            } else if (mob.isAggressive() || mob.isUsingItem()) {
                queen.armRight.rotateAngleX = queen.armLeft.rotateAngleX = -Mth.HALF_PI + head.xRot;
                queen.armRight.rotateAngleY = head.yRot - .1f;
                queen.armLeft.rotateAngleY = head.yRot + .48f;
            }
        }

        private static void rotate(HideableModelRenderer target, ModelPart source) {
            target.rotateAngleX = source.xRot;
            target.rotateAngleY = source.yRot;
            target.rotateAngleZ = source.zRot;
        }

        @Override
        public void translateToHand(HumanoidArm arm, PoseStack pose) {
            queen.body.translateAndRotate(pose);
            queen.translateToHand(arm, pose);
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer vertices, int light, int overlay,
                                   float r, float g, float b, float alpha) {
            queen.body.render(pose, vertices, light, overlay, r * (sky ? .68f : 1f),
                    g * (sky ? .76f : .94f), b * (sky ? 1f : .70f), alpha);
        }
    }
}
