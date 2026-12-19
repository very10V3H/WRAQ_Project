package fun.wraq.render.entity;

import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import fun.wraq.entities.entities.skinmob.IceKnight;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

/** AI-Generated, 2026-12-18 */
class LocomotionActionAnimation extends KeyframeAnimationPlayer {
    // 原版 walkAnimation 的归一化速度区间，包含低速起步和停步。
    private static final float STANDING_SPEED = 0.05F;
    private static final float WALKING_SPEED = 0.35F;

    private final LivingEntity entity;
    private final boolean useMoBends;
    private final boolean blendLocomotion;

    LocomotionActionAnimation(KeyframeAnimation animation, LivingEntity entity,
                              boolean useMoBends, boolean blendLocomotion) {
        super(animation);
        this.entity = entity;
        this.useMoBends = useMoBends;
        this.blendLocomotion = blendLocomotion;
    }

    @Override
    public @NotNull Vec3f get3DTransform(@NotNull String part, @NotNull TransformType type,
                                        float tickDelta, @NotNull Vec3f base) {
        if (entity instanceof IceKnight knight && IceKnight.FROST_CAST.equals(knight.getActionId())
                && part.equals("rightArm") && type == TransformType.ROTATION) {
            Vec3f pose = super.get3DTransform(part, type, tickDelta, base);
            return new Vec3f(pose.getX() + knight.frostAimOffset(tickDelta, pose.getX()), pose.getY(), pose.getZ());
        }
        boolean leg = part.equals("leftLeg") || part.equals("rightLeg");
        boolean torso = useMoBends && part.equals("torso");
        if (!blendLocomotion || (!leg && !torso)) {
            return super.get3DTransform(part, type, tickDelta, base);
        }

        // 攻速修饰器会改变动作的 tickDelta，步态须按实际渲染帧时间采样。
        float walkSpeed = entity.walkAnimation.speed(Minecraft.getInstance().getFrameTime());
        float movement = Mth.clamp((walkSpeed - STANDING_SPEED) / (WALKING_SPEED - STANDING_SPEED), 0, 1);
        boolean keepTorsoYaw = torso && type == TransformType.ROTATION;
        if (movement >= 1 && !keepTorsoYaw) {
            return base;
        }

        Vec3f pose = super.get3DTransform(part, type, tickDelta, base);
        float blend = movement * movement * (3 - 2 * movement);
        // 保留输入姿态的权重，让 Mo' Bends 兼容层能推导各通道的混合比例。
        return new Vec3f(Mth.lerp(blend, pose.getX(), base.getX()),
                keepTorsoYaw ? pose.getY() : Mth.lerp(blend, pose.getY(), base.getY()),
                Mth.lerp(blend, pose.getZ(), base.getZ()));
    }
}
