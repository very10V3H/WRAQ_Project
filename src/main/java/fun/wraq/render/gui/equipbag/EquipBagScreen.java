package fun.wraq.render.gui.equipbag;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import top.theillusivec4.curios.client.gui.CuriosScreenV2;

/**
 * AI-Generated, 2026-11-29
 * 按 E 打开的自定义背包界面：复用 Curios V2 界面的原版背包/合成/饰品面板，隐藏“切回 Curios”
 * 按钮，并为新增三槽补画原版风格的槽位边框（空槽不绘制任何剪影）。
 */
public class EquipBagScreen extends CuriosScreenV2 {

    private static final String CURIOS_BUTTON_CLASS = "top.theillusivec4.curios.client.gui.CuriosButton";
    private static final int SLOT_FRAME_SIZE = 18;
    private static final int SLOT_FRAME_U = 7;
    private static final int SLOT_FRAME_V = 83;

    public EquipBagScreen(EquipBagMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    public void init() {
        super.init();
        // CuriosButton 被点击后会切回原版物品栏并发送打开 Curios 的包，这里直接隐藏并禁用
        for (GuiEventListener listener : this.children()) {
            if (isCuriosButton(listener)) {
                ImageButton button = (ImageButton) listener;
                button.visible = false;
                button.active = false;
            }
        }
        this.renderables.removeIf(EquipBagScreen::isCuriosButton);
    }

    private static boolean isCuriosButton(Object listener) {
        return listener instanceof ImageButton && CURIOS_BUTTON_CLASS.equals(listener.getClass().getName());
    }

    /**
     * 原版物品栏底图没有新增三槽的位置，这里补画 18x18 的槽位边框。
     */
    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        super.renderBg(guiGraphics, partialTick, mouseX, mouseY);
        if (!(this.menu instanceof EquipBagMenu)) {
            return;
        }
        EquipBagMenu equipBagMenu = (EquipBagMenu) this.menu;
        int start = equipBagMenu.getEquipBagSlotStart();
        for (int i = start; i < equipBagMenu.slots.size(); i++) {
            Slot slot = equipBagMenu.slots.get(i);
            guiGraphics.blit(INVENTORY_LOCATION, this.leftPos + slot.x - 1, this.topPos + slot.y - 1,
                    SLOT_FRAME_U, SLOT_FRAME_V, SLOT_FRAME_SIZE, SLOT_FRAME_SIZE);
        }
    }
}
