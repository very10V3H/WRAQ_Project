package fun.wraq.mixin;

import com.Polarice3.Goety.common.entities.ally.illager.WindCallerServant;
import com.Polarice3.Goety.common.entities.util.UpdraftBlast;
import com.Polarice3.Goety.utils.MobUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(UpdraftBlast.class)
public abstract class WindCallerUpdraftMixin {
    @Redirect(method = "tick()V", at = @At(value = "INVOKE", remap = false,
            target = "Lcom/Polarice3/Goety/utils/MobUtil;push(Lnet/minecraft/world/entity/Entity;DDD)V"))
    private void vmd$windCallerUpdraft(Entity target, double x, double y, double z) {
        if (target instanceof Player && ((UpdraftBlast) (Object) this).owner instanceof WindCallerServant) {
            MobUtil.push(target, x, y, z, 0.0);
        } else {
            MobUtil.push(target, x, y, z);
        }
    }
}
