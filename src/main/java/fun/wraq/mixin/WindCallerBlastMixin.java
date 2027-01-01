package fun.wraq.mixin;

import com.Polarice3.Goety.common.entities.ally.illager.WindCallerServant;
import com.Polarice3.Goety.common.magic.spells.wind.WindBlastSpell;
import com.Polarice3.Goety.utils.MobUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = WindBlastSpell.class, remap = false)
public abstract class WindCallerBlastMixin {
    @Redirect(method = "SpellResult", at = @At(value = "INVOKE",
            target = "Lcom/Polarice3/Goety/utils/MobUtil;knockBack(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;DDD)V"))
    private void vmd$windCallerBlast(Entity target, Entity caster, double x, double y, double z) {
        if (caster instanceof WindCallerServant && target instanceof Player) {
            // 保留 Goety 的击退方向和最低上抬速度，仅将击退抗性系数设为零。
            Vec3 away = target.position().subtract(caster.position()).normalize();
            MobUtil.push(target, away.x * x, Math.max(away.y, y), away.z * z, 0.0);
        } else {
            MobUtil.knockBack(target, caster, x, y, z);
        }
    }
}
