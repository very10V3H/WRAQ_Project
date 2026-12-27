package fun.wraq.mixin;

import fun.wraq.process.system.equipbag.EquipmentLock;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerMenu.class)
public abstract class EquipmentMenuMixin {
    // F over a regular inventory slot writes directly to inventory index 40, bypassing the offhand Slot.
    @Inject(method = "doClick", at = @At("HEAD"), cancellable = true)
    private void wraq$guardEquipment(int index, int button, ClickType type, Player player, CallbackInfo ci) {
        if (type == ClickType.SWAP && button == 40 && EquipmentLock.blocked(player)) {
            ci.cancel();
            return;
        }
        // The vanilla menu remains accessible without opening EquipBagMenu.
        if (!((Object) this instanceof InventoryMenu menu) || index < 0 || index >= menu.slots.size()) return;
        if ((index >= 5 && index <= 8) || index == 45) {
            if (EquipmentLock.blocked(player)) ci.cancel();
        } else if (type == ClickType.QUICK_MOVE && index >= 9 && menu.getSlot(index).hasItem()) {
            EquipmentSlot dest = LivingEntity.getEquipmentSlotForItem(menu.getSlot(index).getItem());
            if (dest != EquipmentSlot.MAINHAND && player.getItemBySlot(dest).isEmpty()
                    && EquipmentLock.blocked(player)) ci.cancel();
        }
    }
}
