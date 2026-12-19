package fun.wraq.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;

/** AI-Generated, 2026-12-18 */
final class RollingAnimation extends KeyframeAnimationPlayer {
    private final float startYaw;

    RollingAnimation(KeyframeAnimation animation, AbstractClientPlayer player) {
        super(animation);
        startYaw = player.getYRot();
    }

    void applyRootTransform(PoseStack pose, float bodyYaw) {
        float time = getTick() + tickDelta;
        float duration = getData().endTick;
        float phase = smooth((time / duration - 0.10F) / 0.84F);
        float tuck = smooth(time / (duration * 0.28F))
                * (1.0F - smooth((time / duration - 0.72F) / 0.28F));
        if (tuck <= 0) {
            return;
        }
        // 抱膝时压低重心，倒转时抬高旋转中心，给头和肩留出离地空间。
        float inverted = Mth.sin(Mth.PI * phase);
        float pivot = 0.84F;
        float pivotHeight = pivot + tuck * (-0.24F + 0.28F * inverted * inverted);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(Mth.wrapDegrees(bodyYaw - startYaw) * tuck));
        pose.translate(0, pivotHeight, 0);
        pose.mulPose(com.mojang.math.Axis.XP.rotation(-Mth.TWO_PI * phase));
        pose.translate(0, -pivot, 0);
    }

    private static float smooth(float progress) {
        float t = Mth.clamp(progress, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
