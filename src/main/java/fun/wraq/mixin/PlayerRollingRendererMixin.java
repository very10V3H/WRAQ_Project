package fun.wraq.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import fun.wraq.render.entity.PlayerActionAnimation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** AI-Generated, 2026-12-18 */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRollingRendererMixin {
    @Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFF)V",
            at = @At("RETURN"))
    private void vmd$applyRollingRoot(AbstractClientPlayer player, PoseStack pose, float ageInTicks,
                                      float bodyYaw, float partialTick, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (player == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson()) {
            return;
        }
        PlayerActionAnimation.applyRollingRoot(player, pose, bodyYaw, partialTick);
    }
}
