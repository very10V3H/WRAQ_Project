package fun.wraq.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.AbstractSkullBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CustomHeadLayer.class)
public abstract class PlayerHeadLayerMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At("HEAD"), cancellable = true)
    private void vmd$hideFlatItems(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity entity,
                                   float swing, float amount, float partial, float age, float yaw, float pitch,
                                   CallbackInfo ci) {
        if (!(entity instanceof Player)) return;
        var item = entity.getItemBySlot(EquipmentSlot.HEAD).getItem();
        if (item instanceof ArmorItem armor && armor.getEquipmentSlot() == EquipmentSlot.HEAD) return;
        if (item instanceof BlockItem block && block.getBlock() instanceof AbstractSkullBlock) return;
        ci.cancel();
    }
}
