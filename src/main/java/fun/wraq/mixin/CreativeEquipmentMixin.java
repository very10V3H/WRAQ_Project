package fun.wraq.mixin;

import fun.wraq.process.system.equipbag.EquipmentLock;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class CreativeEquipmentMixin {
    @Shadow public ServerPlayer player;

    @Inject(method = "handleSetCreativeModeSlot", at = @At("HEAD"), cancellable = true)
    private void wraq$guardCreativeEquipment(ServerboundSetCreativeModeSlotPacket packet, CallbackInfo ci) {
        int slot = packet.getSlotNum();
        if (slot != 45 && (slot < 5 || slot > 8)) return;
        // Let vanilla schedule the packet on the server thread before accessing combat state.
        if (!player.serverLevel().getServer().isSameThread() || !player.isCreative()) return;
        if (EquipmentLock.blocked(player)) {
            player.inventoryMenu.sendAllDataToRemote();
            ci.cancel();
        }
    }
}
