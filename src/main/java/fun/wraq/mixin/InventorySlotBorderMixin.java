package fun.wraq.mixin;

import fun.wraq.render.gui.InventorySlotBorder;
import fun.wraq.render.gui.blocks.ForgingBlockScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class InventorySlotBorderMixin {
    @Inject(method = "renderSlot", at = @At("TAIL"))
    private void wraq$drawInventoryBorder(GuiGraphics graphics, Slot slot, CallbackInfo ci) {
        if (!((Object) this instanceof ForgingBlockScreen) && InventorySlotBorder.isPlayerStorage(slot)) {
            InventorySlotBorder.draw(graphics, slot);
        }
    }
}
