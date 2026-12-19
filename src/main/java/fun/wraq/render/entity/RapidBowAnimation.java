package fun.wraq.render.entity;

import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import fun.wraq.common.equip.WraqBow;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

/** AI-Generated, 2026-12-19 */
final class RapidBowAnimation extends LocomotionActionAnimation {
    private static final int AIM_TICK = 3;
    private static final int SHOT_GAP_TICKS = 2;

    private final AbstractClientPlayer player;
    private int ticksSinceShot;
    private int aimingTicks;

    RapidBowAnimation(KeyframeAnimation animation, AbstractClientPlayer player, boolean useMoBends) {
        super(animation, player, useMoBends, true);
        this.player = player;
    }

    boolean refreshShot() {
        if (!isActive() || getTick() > AIM_TICK) {
            return false;
        }
        ticksSinceShot = 0;
        return true;
    }

    @Override
    public boolean isActive() {
        return super.isActive() && player.getMainHandItem().getItem() instanceof WraqBow;
    }

    @Override
    public void tick() {
        // 弓保持在相同的瞄准关键帧，逐箭通知只延长连续射击窗口。
        if (++ticksSinceShot <= SHOT_GAP_TICKS && getTick() == AIM_TICK) {
            ++aimingTicks;
        } else {
            super.tick();
        }
    }

    @Override
    public @NotNull Vec3f get3DTransform(@NotNull String part, @NotNull TransformType type,
                                        float tickDelta, @NotNull Vec3f base) {
        Vec3f pose = super.get3DTransform(part, type, tickDelta, base);
        if (!part.equals("leftArm") || getTick() != AIM_TICK) {
            return pose;
        }
        // 两箭间的小幅拨弦，保持持弓臂和视角稳定。
        float draw = 0.5F - 0.5F * Mth.cos(Mth.PI * (aimingTicks + tickDelta));
        if (type == TransformType.BEND) {
            return new Vec3f(pose.getX(), pose.getY() - 0.14F * draw, pose.getZ());
        }
        if (type == TransformType.ROTATION) {
            return new Vec3f(pose.getX(), pose.getY() + 0.065F * draw, pose.getZ());
        }
        return pose;
    }
}
