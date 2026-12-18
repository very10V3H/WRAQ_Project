package fun.wraq.mixin;

import fun.wraq.render.entity.PlayerActionAnimation;
import fun.wraq.render.entity.SkinMobMoBends;
import goblinbob.mobends.standard.data.BipedEntityData;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** AI-Generated, 2026-12-18 */
@Pseudo
@Mixin(targets = "goblinbob.mobends.compat.PlayerAnimationLibCompat", remap = false)
public abstract class MoBendsPlayerActionMixin {
    @Shadow(remap = false)
    private static Object getActiveStack(LivingEntity entity) {
        throw new AssertionError();
    }

    @Redirect(method = "applyToPose", at = @At(value = "INVOKE", target =
            "Lgoblinbob/mobends/compat/PlayerAnimationLibCompat;getActiveStack(Lnet/minecraft/world/entity/LivingEntity;)Ljava/lang/Object;"),
            remap = false)
    private static Object vmd$composePoseWithMoBends(LivingEntity entity, BipedEntityData<?> data, float partialTick) {
        Object stack = getActiveStack(entity);
        if (stack == null && data instanceof SkinMobMoBends.Data skinMobData) {
            return skinMobData.getAction();
        }
        return stack != null ? stack : PlayerActionAnimation.moBendsAction(entity);
    }

    @Redirect(method = "applyItemTransform", at = @At(value = "INVOKE", target =
            "Lgoblinbob/mobends/compat/PlayerAnimationLibCompat;getActiveStack(Lnet/minecraft/world/entity/LivingEntity;)Ljava/lang/Object;"),
            remap = false)
    private static Object vmd$composePlayerActionWithMoBends(LivingEntity entity) {
        Object stack = getActiveStack(entity);
        if (stack == null) {
            stack = PlayerActionAnimation.moBendsAction(entity);
        }
        return stack != null ? stack : SkinMobMoBends.heldItemAction(entity);
    }
}
