package fun.wraq.render.gui.equipbag;

import fun.wraq.common.util.ClientUtils;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.render.hud.main.HudUtils;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Style;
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

import java.util.List;
import java.util.Locale;
import java.util.function.IntFunction;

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
    private static final int CRAFT_AREA_Y = 7;
    private static final int CRAFT_AREA_RIGHT = 170;
    private static final int CRAFT_AREA_BOTTOM = 79;
    private static final int ATTRIBUTE_ICON_SIZE = 12;
    private static final int ATTRIBUTE_ROW_GAP = 13;
    private static final int ATTRIBUTE_LEFT_X = 99;
    private static final int ATTRIBUTE_RIGHT_X = 135;
    private static final int ATTRIBUTE_VALUE_OFFSET = 12;
    private static final AttributeTip SPEED_TIP = new AttributeTip("移动速度", 0x55FF55, Component.literal("移动速度增幅。"));
    private static final List<AttributeTip> LEFT_TIPS = List.of(
            new AttributeTip("物理攻击", 0x55FFFF, highlight("作为", "物理普攻", CustomStyle.styleOfPower, "与技能的基础伤害。")),
            new AttributeTip("护甲", 0xE2EDFF, color -> defenceTip(ClientUtils.DefenceC,
                    "物理攻击", CustomStyle.styleOfPower, color)),
            new AttributeTip("护甲穿透", 0xE2EDFF, highlight("造成", "物理伤害", CustomStyle.styleOfPower, "时，无视目标护甲的数额。")),
            new AttributeTip("暴击几率", 0xFF9BEA, highlight("", "物理普攻", CustomStyle.styleOfPower, "的暴击几率。")),
            SPEED_TIP);
    private static final List<AttributeTip> RIGHT_TIPS = List.of(
            new AttributeTip("魔法攻击", 0xFF9BEA, highlight("作为", "法术普攻", CustomStyle.styleOfMana, "与技能的基础伤害。")),
            new AttributeTip("魔抗", 0xAFCBFF, color -> defenceTip(ClientUtils.ManaDefenceC,
                    "魔法攻击", CustomStyle.styleOfMana, color)),
            new AttributeTip("法术穿透", 0xAFCBFF, highlight("造成", "魔法伤害", CustomStyle.styleOfMana, "时，无视目标魔抗的数额。")),
            new AttributeTip("法力回复", 0xFF9BEA, Component.literal("每秒回复的法力值。")),
            new AttributeTip("技能急速", 0x55FFFF, Component.literal("降低技能冷却时间。")));

    private static Component defenceTip(double defence, String attack, Style style, int color) {
        // 没有指定攻击者时按零穿透计算。战斗公式返回的是剩余伤害倍率。
        double reduction = 1 - Damage.defenceDamageDecreaseRate(defence, 0, 0);
        return Component.literal("使受到的").append(Component.literal(attack).setStyle(style))
                .append("减少").append(Component.literal(String.format(Locale.ROOT, "%.2f%%", reduction * 100))
                        .withStyle(s -> s.withColor(color))).append("。");
    }

    private record AttributeTip(String name, int baseColor, IntFunction<Component> description) {
        AttributeTip(String name, int baseColor, Component description) {
            this(name, baseColor, ignored -> description);
        }

        int color() {
            return this == SPEED_TIP && ClientUtils.SpeedC < 0 ? 0xFF9999 : baseColor;
        }

        List<Component> lines() {
            return List.of(Component.literal(name).withStyle(style -> style.withColor(color()).withBold(true)),
                    description.apply(color()).copy().withStyle(ChatFormatting.GRAY));
        }
    }

    private static Component highlight(String before, String keyword, Style style, String after) {
        return Component.literal(before).append(Component.literal(keyword).setStyle(style)).append(after);
    }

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
        renderAttributes(guiGraphics, mouseX, mouseY);
    }

    private void renderCraftAreaCover(GuiGraphics guiGraphics) {
        guiGraphics.fill(this.leftPos + CRAFT_AREA_X, this.topPos + CRAFT_AREA_Y,
                this.leftPos + CRAFT_AREA_RIGHT, this.topPos + CRAFT_AREA_BOTTOM, 0xFF193D60);
        guiGraphics.renderOutline(this.leftPos + CRAFT_AREA_X, this.topPos + CRAFT_AREA_Y,
                CRAFT_AREA_RIGHT - CRAFT_AREA_X, CRAFT_AREA_BOTTOM - CRAFT_AREA_Y, 0xFF609CDC);
    }

    private void renderAttributes(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        int x = this.leftPos + ATTRIBUTE_LEFT_X;
        int rightX = this.leftPos + ATTRIBUTE_RIGHT_X;
        int y = this.topPos + CRAFT_AREA_Y + (CRAFT_AREA_BOTTOM - CRAFT_AREA_Y
                - ATTRIBUTE_ICON_SIZE - 4 * ATTRIBUTE_ROW_GAP) / 2;

        drawAttribute(guiGraphics, x, y, HudUtils.ATTACK,
                String.format("%.0f", ClientUtils.AttackDamageC), LEFT_TIPS.get(0).color());
        drawAttribute(guiGraphics, x, y + ATTRIBUTE_ROW_GAP, HudUtils.DEFENCE,
                String.format("%.0f", ClientUtils.DefenceC), LEFT_TIPS.get(1).color());
        drawAttribute(guiGraphics, x, y + ATTRIBUTE_ROW_GAP * 2, HudUtils.DEFENCE_PENETRATION0,
                String.format("%.0f", ClientUtils.BreakDefence0C), LEFT_TIPS.get(2).color());
        drawAttribute(guiGraphics, x, y + ATTRIBUTE_ROW_GAP * 3, HudUtils.CRIT_RATE,
                HudUtils.formatHundredths(ClientUtils.CritRateC) + "%", LEFT_TIPS.get(3).color());
        drawAttribute(guiGraphics, x, y + ATTRIBUTE_ROW_GAP * 4, HudUtils.SPEED,
                String.format("%.0f%%", ClientUtils.SpeedC * 100),
                LEFT_TIPS.get(4).color());

        drawAttribute(guiGraphics, rightX, y, HudUtils.MANA_DAMAGE,
                String.format("%.0f", ClientUtils.ManaDamageC), RIGHT_TIPS.get(0).color());
        drawAttribute(guiGraphics, rightX, y + ATTRIBUTE_ROW_GAP, HudUtils.MANA_DEFENCE,
                String.format("%.0f", ClientUtils.ManaDefenceC), RIGHT_TIPS.get(1).color());
        drawAttribute(guiGraphics, rightX, y + ATTRIBUTE_ROW_GAP * 2, HudUtils.MANA_PENETRATION0,
                String.format("%.0f", ClientUtils.BreakManaDefence0C), RIGHT_TIPS.get(2).color());
        drawAttribute(guiGraphics, rightX, y + ATTRIBUTE_ROW_GAP * 3, HudUtils.MANA_REPLY,
                String.format("%.0f", ClientUtils.ManaReplyC + 5), RIGHT_TIPS.get(3).color());
        drawAttribute(guiGraphics, rightX, y + ATTRIBUTE_ROW_GAP * 4, HudUtils.COOL_DOWN,
                HudUtils.formatHundredths(ClientUtils.CoolDownC), RIGHT_TIPS.get(4).color());

        if (mouseX >= x && mouseX < this.leftPos + CRAFT_AREA_RIGHT && mouseY >= y) {
            List<AttributeTip> tips = mouseX < rightX ? LEFT_TIPS : RIGHT_TIPS;
            int row = (mouseY - y) / ATTRIBUTE_ROW_GAP;
            if (row < tips.size() && (mouseY - y) % ATTRIBUTE_ROW_GAP < ATTRIBUTE_ICON_SIZE) {
                List<Component> lines = tips.get(row).lines();
                if (tips == RIGHT_TIPS && row == 4) {
                    double haste = ClientUtils.equipmentSkillHaste;
                    double reduction = fun.wraq.common.attribute.PlayerAttributes.cooldownReductionFromHaste(haste);
                    lines = List.of(lines.get(0), lines.get(1),
                            Component.literal(String.format(Locale.ROOT, "装备技能急速 %.0f", haste * 100))
                                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
                            Component.literal(String.format(Locale.ROOT, "装备主动冷却减少 %.1f%%。", reduction * 100))
                                    .withStyle(ChatFormatting.GRAY));
                }
                guiGraphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            }
        }
    }

    private void drawAttribute(GuiGraphics guiGraphics, int x, int y,
                               ResourceLocation icon, String value, int color) {
        guiGraphics.blit(icon, x, y, 0, 0, ATTRIBUTE_ICON_SIZE, ATTRIBUTE_ICON_SIZE,
                ATTRIBUTE_ICON_SIZE, ATTRIBUTE_ICON_SIZE);
        HudUtils.drawAttributeValue(guiGraphics, this.font, value, x + ATTRIBUTE_VALUE_OFFSET, y + 2, color, 22, false);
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
        // 三个新增槽和下方的副手槽共用同一槽框。
        Slot first = equipBagMenu.slots.get(equipBagMenu.getEquipBagSlotStart());
        for (int row = 0; row < 4; row++) {
            guiGraphics.blit(INVENTORY_LOCATION, this.leftPos + first.x - 1,
                    this.topPos + first.y - 1 + row * SLOT_FRAME_SIZE,
                    SLOT_FRAME_U, SLOT_FRAME_V, SLOT_FRAME_SIZE, SLOT_FRAME_SIZE);
        }
        renderHeadFallbackItem(guiGraphics);
    }
}
