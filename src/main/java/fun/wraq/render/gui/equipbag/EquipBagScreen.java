package fun.wraq.render.gui.equipbag;

import fun.wraq.common.util.ClientUtils;
import fun.wraq.render.hud.main.HudUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.client.gui.CuriosScreenV2;

/**
 * AI-Generated, 2026-11-29
 * 按 E 打开的自定义背包界面：复用 Curios V2 界面的原版背包/四甲/饰品面板，隐藏“切回 Curios”
 * 按钮，并为新增三槽补画原版风格的槽位边框（空槽不绘制任何剪影）。
 * <p>
 * 生存模式不再显示原版合成栏，原合成区域改为两列玩家属性（图标 + 数值）。
 */
public class EquipBagScreen extends CuriosScreenV2 {

    private static final String CURIOS_BUTTON_CLASS = "top.theillusivec4.curios.client.gui.CuriosButton";
    private static final int SLOT_FRAME_SIZE = 18;
    private static final int SLOT_FRAME_U = 7;
    private static final int SLOT_FRAME_V = 83;
    private static ItemStack headDisplayStack = ItemStack.EMPTY;

    private static final int CRAFT_AREA_X = 96;
    private static final int CRAFT_AREA_Y = 8;
    private static final int CRAFT_AREA_RIGHT = 175;
    private static final int CRAFT_AREA_BOTTOM = 68;
    private static final int ATTRIBUTE_ICON_SIZE = 12;
    private static final int ATTRIBUTE_ROW_GAP = 11;
    private static final int ATTRIBUTE_LEFT_X = 99;
    private static final int ATTRIBUTE_RIGHT_X = 136;
    private static final int ATTRIBUTE_VALUE_OFFSET = 15;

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

    public static void setHeadDisplayStack(ItemStack stack) {
        headDisplayStack = stack.copy();
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        // 合成槽位由父类绘制，原版 renderSlot 为私有方法，只能在整屏渲染完成后覆盖
        renderCraftAreaCover(guiGraphics);
        renderAttributes(guiGraphics);
    }

    private void renderCraftAreaCover(GuiGraphics guiGraphics) {
        guiGraphics.fill(this.leftPos + CRAFT_AREA_X, this.topPos + CRAFT_AREA_Y,
                this.leftPos + CRAFT_AREA_RIGHT, this.topPos + CRAFT_AREA_BOTTOM, 0xFFC0B8F3);
        guiGraphics.renderOutline(this.leftPos + CRAFT_AREA_X, this.topPos + CRAFT_AREA_Y,
                CRAFT_AREA_RIGHT - CRAFT_AREA_X, CRAFT_AREA_BOTTOM - CRAFT_AREA_Y, 0xFFA7E6FF);
    }

    private void renderAttributes(GuiGraphics guiGraphics) {
        int x = this.leftPos + ATTRIBUTE_LEFT_X;
        int rightX = this.leftPos + ATTRIBUTE_RIGHT_X;
        int y = this.topPos + 10;

        drawAttribute(guiGraphics, x, y, HudUtils.ATTACK,
                String.format("%.0f", ClientUtils.AttackDamageC), 0x55FFFF);
        drawAttribute(guiGraphics, x, y + ATTRIBUTE_ROW_GAP, HudUtils.DEFENCE,
                String.format("%.0f", ClientUtils.DefenceC), 0xAAAAAA);
        drawAttribute(guiGraphics, x, y + ATTRIBUTE_ROW_GAP * 2, HudUtils.DEFENCE_PENETRATION0,
                String.format("%.0f", ClientUtils.BreakDefence0C), 0xAAAAAA);
        drawAttribute(guiGraphics, x, y + ATTRIBUTE_ROW_GAP * 3, HudUtils.CRIT_RATE,
                String.format("%.0f%%", ClientUtils.CritRateC * 100), 0xFF55FF);
        drawAttribute(guiGraphics, x, y + ATTRIBUTE_ROW_GAP * 4, HudUtils.SPEED,
                String.format("%.0f%%", ClientUtils.SpeedC * 100),
                ClientUtils.SpeedC >= 0 ? 0x55FF55 : 0xFF5555);

        drawAttribute(guiGraphics, rightX, y, HudUtils.MANA_DAMAGE,
                String.format("%.0f", ClientUtils.ManaDamageC), 0xFF55FF);
        drawAttribute(guiGraphics, rightX, y + ATTRIBUTE_ROW_GAP, HudUtils.MANA_DEFENCE,
                String.format("%.0f", ClientUtils.ManaDefenceC), 0x5555FF);
        drawAttribute(guiGraphics, rightX, y + ATTRIBUTE_ROW_GAP * 2, HudUtils.MANA_PENETRATION0,
                String.format("%.0f", ClientUtils.BreakManaDefence0C), 0x5555FF);
        drawAttribute(guiGraphics, rightX, y + ATTRIBUTE_ROW_GAP * 3, HudUtils.MANA_REPLY,
                String.format("%.0f", ClientUtils.ManaReplyC + 5), 0xFF55FF);
        drawAttribute(guiGraphics, rightX, y + ATTRIBUTE_ROW_GAP * 4, HudUtils.COOL_DOWN,
                String.format("%.0f", ClientUtils.CoolDownC * 100), 0x55FFFF);
    }

    private void drawAttribute(GuiGraphics guiGraphics, int x, int y,
                               ResourceLocation icon, String value, int color) {
        guiGraphics.blit(icon, x, y, 0, 0, ATTRIBUTE_ICON_SIZE, ATTRIBUTE_ICON_SIZE,
                ATTRIBUTE_ICON_SIZE, ATTRIBUTE_ICON_SIZE);
        guiGraphics.drawString(this.font, value, x + ATTRIBUTE_VALUE_OFFSET, y + 2, color, false);
    }

    @Override
    protected void slotClicked(Slot slot, int slotId, int mouseButton, ClickType type) {
        // 合成栏虽然保留在菜单结构中，但界面不可见，禁止任何点击交互
        if (slot != null && slot.index <= 4) {
            return;
        }
        super.slotClicked(slot, slotId, mouseButton, type);
    }

    private Slot getHeadSlot() {
        if (!(this.menu instanceof EquipBagMenu)) {
            return null;
        }
        EquipBagMenu equipBagMenu = (EquipBagMenu) this.menu;
        return equipBagMenu.slots.size() > 5 ? equipBagMenu.slots.get(5) : null;
    }

    private boolean isHeadFallbackVisible() {
        Slot headSlot = getHeadSlot();
        return headSlot != null && headSlot.getItem().isEmpty() && !headDisplayStack.isEmpty();
    }

    private void renderHeadFallbackItem(GuiGraphics guiGraphics) {
        Slot headSlot = getHeadSlot();
        if (headSlot == null || !isHeadFallbackVisible()) {
            return;
        }
        int x = this.leftPos + headSlot.x;
        int y = this.topPos + headSlot.y;
        guiGraphics.renderItem(headDisplayStack, x, y);
        guiGraphics.renderItemDecorations(this.font, headDisplayStack, x, y);
    }

    @Override
    protected void renderTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        Slot headSlot = getHeadSlot();
        if (headSlot != null && isHeadFallbackVisible()
                && mouseX >= this.leftPos + headSlot.x && mouseX < this.leftPos + headSlot.x + 16
                && mouseY >= this.topPos + headSlot.y && mouseY < this.topPos + headSlot.y + 16) {
            guiGraphics.renderTooltip(this.font, headDisplayStack, mouseX, mouseY);
            return;
        }
        if (this.hoveredSlot != null && this.hoveredSlot.index <= 4) {
            return;
        }
        super.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    /**
     * 原版物品栏底图没有新增三槽的位置，这里补画 18x18 的槽位边框。
     * 同时用底图同色遮住原版合成栏区域，改为两列属性显示。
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
        renderHeadFallbackItem(guiGraphics);
    }
}
