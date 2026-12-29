package fun.wraq.render.gui;

import fun.wraq.common.util.Utils;
import fun.wraq.process.system.equipbag.EquipBagRules;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

public final class InventorySlotBorder {
    public static final int EQUIPMENT_COLOR = 0xFFFFB84D;

    private InventorySlotBorder() {}

    public static boolean isPlayerStorage(Slot slot) {
        return slot.container instanceof Inventory && slot.getContainerSlot() >= 0
                && slot.getContainerSlot() < Inventory.INVENTORY_SIZE;
    }

    public static void draw(GuiGraphics graphics, Slot slot) {
        ItemStack stack = slot.getItem();
        if (stack.isEmpty() || !slot.isActive()) return;

        int color;
        if (stack.getItem() instanceof ICurioItem || Utils.curiosList.contains(stack.getItem())) {
            color = CustomStyle.styleOfLife.getColor().getValue();
        } else if (EquipBagRules.isWraqEquipment(stack)) {
            color = EQUIPMENT_COLOR;
        } else {
            return;
        }
        graphics.renderOutline(slot.x - 1, slot.y - 1, 18, 18, 0xFF000000 | color);
    }
}
