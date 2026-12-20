package fun.wraq.mixin;

import com.github.L_Ender.cataclysm.entity.projectile.Blazing_Bone_Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Cataclysm hardcodes false. Read the synchronized vanilla flag on both sides. */
@Mixin(Blazing_Bone_Entity.class)
public abstract class BlazingBoneGravityMixin extends ThrowableItemProjectile {
    protected BlazingBoneGravityMixin(EntityType<? extends ThrowableItemProjectile> type, Level level) {
        super(type, level);
    }

    @Inject(method = "isNoGravity()Z", at = @At("HEAD"), cancellable = true)
    private void vmd$useGravityFlag(CallbackInfoReturnable<Boolean> result) {
        if (super.isNoGravity()) result.setReturnValue(true);
    }
}
