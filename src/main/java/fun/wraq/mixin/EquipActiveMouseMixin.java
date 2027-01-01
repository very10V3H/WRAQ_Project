package fun.wraq.mixin;

import fun.wraq.render.hud.main.EquipActiveWheel;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class EquipActiveMouseMixin {
    @Shadow private double accumulatedDX;
    @Shadow private double accumulatedDY;

    // 保留原版的时间戳更新，仅在轮盘选取期间截获视角增量。
    @Inject(method = "turnPlayer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/MouseHandler;isMouseGrabbed()Z"), cancellable = true)
    private void vmd$selectActive(CallbackInfo ci) {
        if (EquipActiveWheel.move(accumulatedDX, accumulatedDY)) {
            accumulatedDX = accumulatedDY = 0;
            ci.cancel();
        }
    }
}
