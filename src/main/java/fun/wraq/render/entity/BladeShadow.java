package fun.wraq.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import fun.wraq.common.impl.entity.SkinSource;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.client.model.pipeline.VertexConsumerWrapper;

import static fun.wraq.process.system.skill.skillv2.sword.SwordNewSkillFinal1.COUNT;

// 独立模型避免修改真实玩家及 Mo' Bends 正在绘制的骨骼。
final class BladeShadow implements RenderLayerParent<LivingEntity, PlayerModel<LivingEntity>> {
    private final PlayerModel<LivingEntity> model;
    private final int castleColor;
    private final HumanoidArmorLayer<LivingEntity, PlayerModel<LivingEntity>,
            HumanoidModel<LivingEntity>> armor;
    private final ItemInHandLayer<LivingEntity, PlayerModel<LivingEntity>> hands;

    BladeShadow(LivingEntity p) {
        castleColor = p instanceof SkinSource source && "castle_lord".equals(source.getSkinFile())
                ? CustomStyle.styleOfCastle.getColor().getValue() : -1;
        var mc = Minecraft.getInstance();
        var models = mc.getEntityModels();
        boolean slim = p instanceof SkinSource skin ? skin.isSlim()
                : "slim".equals(((AbstractClientPlayer) p).getModelName());
        model = new PlayerModel<>(models.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim);
        armor = new HumanoidArmorLayer<>(this,
                new HumanoidModel<>(models.bakeLayer(slim ? ModelLayers.PLAYER_SLIM_INNER_ARMOR : ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(models.bakeLayer(slim ? ModelLayers.PLAYER_SLIM_OUTER_ARMOR : ModelLayers.PLAYER_OUTER_ARMOR)),
                mc.getModelManager());
        hands = new ItemInHandLayer<>(this, mc.getEntityRenderDispatcher().getItemInHandRenderer());
    }

    @Override public PlayerModel<LivingEntity> getModel() { return model; }
    @Override public ResourceLocation getTextureLocation(LivingEntity p) {
        return p instanceof SkinSource skin ? NpcSkinCache.resolve(skin)
                : ((AbstractClientPlayer) p).getSkinTextureLocation();
    }

    void draw(PoseStack stack, LivingEntity p, float t, int index, float alpha) {
        if (alpha <= 0) return;
        stack.scale(-1,-1,1);
        stack.translate(0,-1.5,0);
        // 折返从最后一刀的终态起步，避免切到独立的静止姿势。
        int slash = index == -2 ? COUNT - 1 : index;
        float dir = slash%2 == 0 ? 1 : -1;
        boolean left = p.getMainArm() == HumanoidArm.LEFT;
        var sword = left ? model.leftArm : model.rightArm;
        var other = left ? model.rightArm : model.leftArm;
        float sweep = dir * (index == -2 ? 1 : t*2-1);
        model.body.yRot = .65f*sweep;
        model.body.xRot = .25f;
        model.head.xRot = -.16f;
        model.head.yRot = 0;
        sword.xRot = -1.5f + (slash%4 - 1.5f)*.65f*sweep;
        sword.yRot = sweep*1.84f;
        sword.zRot = dir*.38f;
        other.xRot = .88f;
        other.zRot = left ? .45f : -.45f;
        model.rightLeg.xRot = -.95f*dir;
        model.leftLeg.xRot = .95f*dir;
        model.rightLeg.zRot = model.leftLeg.zRot = model.leftLeg.yRot = model.rightLeg.yRot = 0;
        if (index < 0) {
            float partial = Minecraft.getInstance().getFrameTime();
            // 起势和回位均沿用玩家的视线，交回本体时头部不会跳回固定角度。
            float bodyYaw = Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot);
            float headYaw = Mth.rotLerp(partial, p.yHeadRotO, p.yHeadRot);
            float gaze = index == -1 ? 1 : t;
            model.head.yRot = gaze * (float) Math.toRadians(Mth.wrapDegrees(headYaw - bodyYaw));
            model.head.xRot = Mth.lerp(gaze, model.head.xRot, (float) Math.toRadians(p.getViewXRot(partial)));
            if (index == -1) {
                model.body.yRot = .35f * t;
                model.body.xRot = .16f * t;
                sword.xRot = -.72f * t;
                sword.yRot = -.29f * t;
                sword.zRot = (left ? 1 : -1) * t;
                other.xRot = -.6f * t;
                other.zRot = .2f * t;
                float stride = (float)Math.cos(p.walkAnimation.position(partial)*.6662f)
                        * p.walkAnimation.speed(partial)*(1-t);
                model.rightLeg.xRot = 1.4f * stride - .46f * t;
                model.leftLeg.xRot = -1.4f * stride + .3f * t;
                model.rightArm.xRot -= stride;
                model.leftArm.xRot += stride;
            } else {
                // 回位最后一帧对齐 blade_dance 第 43 tick 的居合起手。
                float side = left ? -1 : 1;
                float dash = 4*t*(1-t);
                sword.xRot = Mth.lerp(t, sword.xRot, -1.936f) + .7f*dash;
                sword.yRot = Mth.lerp(t, sword.yRot, -.249f*side);
                sword.zRot = Mth.lerp(t, sword.zRot, 2.321f*side);
                other.xRot = Mth.lerp(t, other.xRot, .784f) + .34f*dash;
                other.zRot *= 1-t;
                model.body.yRot = Mth.lerp(t, model.body.yRot, .183f*side);
                model.body.xRot = Mth.lerp(t, model.body.xRot, .07f) + .44f*dash;
                model.rightLeg.xRot = Mth.lerp(t, model.rightLeg.xRot, -.51f) - .52f*dash;
                model.leftLeg.xRot = Mth.lerp(t, model.leftLeg.xRot, .365f) + .72f*dash;
                model.rightLeg.zRot = .18f*t;
                model.leftLeg.zRot = -.356f*t;
                model.leftLeg.yRot = .143f*t;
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
        var skin = source.getBuffer(RenderType.entityTranslucent(getTextureLocation(p)));
        float red = castleColor < 0 ? 1 : (castleColor >> 16 & 255) / 255f;
        float green = castleColor < 0 ? 1 : (castleColor >> 8 & 255) / 255f;
        float blue = castleColor < 0 ? 1 : (castleColor & 255) / 255f;
        if (index == -1) {
            // 起势只画暗色人影，避免盔甲和手持物的裁切材质在淡出时分层消失。
            model.renderToBuffer(stack, skin, light, OverlayTexture.NO_OVERLAY,
                    castleColor < 0 ? .16f : red, castleColor < 0 ? .12f : green, castleColor < 0 ? .25f : blue, alpha);
            source.endBatch();
            return;
        }
        float tint = index < 0 ? alpha : 0;
        model.renderToBuffer(stack, skin,
                light, OverlayTexture.NO_OVERLAY, red, castleColor < 0 ? .63f+.37f*tint : green,
                castleColor < 0 ? .34f+.66f*tint : blue, alpha);
        MultiBufferSource tinted = type -> new VertexConsumerWrapper(source.getBuffer(type)) {
            @Override public VertexConsumer color(int r, int g, int b, int a) {
                if (castleColor >= 0) parent.color((int)(r*red), (int)(g*green), (int)(b*blue), (int)(a*alpha));
                else parent.color(r, (int)(g*(.68+.32*tint)), (int)(b*(.38+.62*tint)), (int)(a*alpha));
                return this;
            }
        };
        armor.render(stack, tinted, light, p, 0,0,0,0,0,0);
        hands.render(stack, tinted, light, p, 0,0,0,0,0,0);
        source.endBatch();
    }
}
