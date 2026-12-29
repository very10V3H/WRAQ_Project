package fun.wraq.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.client.model.pipeline.VertexConsumerWrapper;

// 独立模型避免修改真实玩家及 Mo' Bends 正在绘制的骨骼。
final class BladeShadow implements RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final PlayerModel<AbstractClientPlayer> model;
    private final HumanoidArmorLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>,
            HumanoidModel<AbstractClientPlayer>> armor;
    private final ItemInHandLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> hands;

    BladeShadow(AbstractClientPlayer p) {
        var mc = Minecraft.getInstance();
        var models = mc.getEntityModels();
        boolean slim = "slim".equals(p.getModelName());
        model = new PlayerModel<>(models.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim);
        armor = new HumanoidArmorLayer<>(this,
                new HumanoidModel<>(models.bakeLayer(slim ? ModelLayers.PLAYER_SLIM_INNER_ARMOR : ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(models.bakeLayer(slim ? ModelLayers.PLAYER_SLIM_OUTER_ARMOR : ModelLayers.PLAYER_OUTER_ARMOR)),
                mc.getModelManager());
        hands = new ItemInHandLayer<>(this, mc.getEntityRenderDispatcher().getItemInHandRenderer());
    }

    @Override public PlayerModel<AbstractClientPlayer> getModel() { return model; }
    @Override public ResourceLocation getTextureLocation(AbstractClientPlayer p) { return p.getSkinTextureLocation(); }

    void draw(PoseStack stack, AbstractClientPlayer p, float t, int index, float alpha) {
        stack.scale(-1,-1,1);
        stack.translate(0,-1.5,0);
        float dir = index%2 == 0 ? 1 : -1;
        boolean left = p.getMainArm() == HumanoidArm.LEFT;
        var sword = left ? model.leftArm : model.rightArm;
        var other = left ? model.rightArm : model.leftArm;
        float sweep = dir*(t*2-1);
        model.body.yRot = .65f*sweep;
        model.body.xRot = .25f;
        model.head.xRot = -.16f;
        sword.xRot = -1.5f + (index%4 - 1.5f)*.65f*sweep;
        sword.yRot = sweep*1.84f;
        sword.zRot = dir*.38f;
        other.xRot = .88f;
        other.zRot = left ? .45f : -.45f;
        model.rightLeg.xRot = -.95f*dir;
        model.leftLeg.xRot = .95f*dir;
        if (index < 0) {
            // 起势随原步态减速，回程末端对齐本体从左侧起剑的姿态。
            float wind = index == -1 ? t : 1;
            model.body.yRot = .35f * wind;
            model.body.xRot = .16f * wind;
            model.head.xRot = -.12f * wind;
            sword.xRot = -.72f * wind;
            sword.yRot = -.29f * wind;
            sword.zRot = (left ? 1 : -1) * wind;
            other.xRot = -.6f * wind;
            other.zRot = .2f * wind;
            float partial = Minecraft.getInstance().getFrameTime();
            float stride = (float)Math.cos(p.walkAnimation.position(partial)*.6662f)
                    * p.walkAnimation.speed(partial)*(1-wind);
            model.rightLeg.xRot = 1.4f * stride - .46f * wind;
            model.leftLeg.xRot = -1.4f * stride + .3f * wind;
            model.rightArm.xRot -= stride;
            model.leftArm.xRot += stride;
            if (index == -2) {
                // 回位最后一帧对齐 blade_dance 第 43 tick 的居合起手。
                float side = left ? -1 : 1;
                sword.xRot = -1.48f - .456f*t;
                sword.yRot = side * (-.7f + .451f*t);
                sword.zRot = side * (-.24f + 2.561f*t);
                other.xRot = -.6f + 1.384f*t;
                other.zRot = side * .2f*(1-t);
                model.body.yRot = .55f - .367f*t;
                model.body.xRot = .16f - .09f*t;
                model.head.xRot = -.12f - .08f*t;
            }
        }
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftPants.copyFrom(model.leftLeg);
        model.rightPants.copyFrom(model.rightLeg);

        var source = Minecraft.getInstance().renderBuffers().bufferSource();
        int light = LightTexture.FULL_BRIGHT;
        float tint = index < 0 ? alpha : 0;
        model.renderToBuffer(stack, source.getBuffer(RenderType.entityTranslucent(getTextureLocation(p))),
                light, OverlayTexture.NO_OVERLAY, 1, .63f+.37f*tint, .34f+.66f*tint, alpha);
        MultiBufferSource tinted = type -> new VertexConsumerWrapper(source.getBuffer(type)) {
            @Override public VertexConsumer color(int r, int g, int b, int a) {
                parent.color(r, (int)(g*(.68+.32*tint)), (int)(b*(.38+.62*tint)), (int)(a*alpha));
                return this;
            }
        };
        armor.render(stack, tinted, light, p, 0,0,0,0,0,0);
        hands.render(stack, tinted, light, p, 0,0,0,0,0,0);
        source.endBatch();
    }
}
