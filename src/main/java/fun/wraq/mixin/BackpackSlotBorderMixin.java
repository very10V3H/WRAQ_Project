package fun.wraq.mixin;

import fun.wraq.render.gui.InventorySlotBorder;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.inventory.Slot;
import net.p3pp3rf1y.sophisticatedbackpacks.client.gui.BackpackScreen;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.common.gui.StorageInventorySlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = StorageScreenBase.class, remap = false)
public abstract class BackpackSlotBorderMixin {
    // Sophisticated Core 自行绘制槽位，分别匹配开发环境和发布版的方法名。
    @Inject(method = {"renderSlot", "m_280092_"}, at = @At("TAIL"), remap = false)
    private void wraq$drawBackpackBorder(GuiGraphics graphics, Slot slot, CallbackInfo ci) {
        if ((Object) this instanceof BackpackScreen
                && (slot instanceof StorageInventorySlot || InventorySlotBorder.isPlayerStorage(slot))) {
            InventorySlotBorder.draw(graphics, slot);
        }
    }
}
