package fun.wraq.render.gui.trade;

import fun.wraq.common.util.ClientUtils;
import fun.wraq.process.func.item.InventoryOperation;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class TradeUi {
    public static final int INK = 0xFF173C57, LINE = 0xFF4789AC, DARK = 0xFF295773;
    private static final Font FONT = Minecraft.getInstance().font;

    private TradeUi() {}

    public static void centered(GuiGraphics g, String text, int cx, int y, int maxWidth, int color) {
        int width = FONT.width(text);
        float scale = Math.min(1f, (float) maxWidth / Math.max(1, width));
        g.pose().pushPose();
        g.pose().translate(cx, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(FONT, text, -width / 2, 0, color, false);
        g.pose().popPose();
    }

    /** 仅用于材料需求，钱包及商品持有数仍使用实际库存。VB 按整项抵扣。 */
    public static int materialAmount(ItemStack stack, int owned) {
        int unit = InventoryOperation.coinVbValue(stack.getItem());
        int need = stack.getCount();
        return unit > 0 && ClientUtils.VBNUM >= (long) unit * need ? need : owned;
    }

    /** 以 16×16 图标左上角为原点，数量贴右下角，长数字向左缩放。 */
    public static void drawMaterial(GuiGraphics g, ItemStack stack, int x, int y, int have) {
        g.renderItem(stack, x, y);
        int need = stack.getCount();
        have = materialAmount(stack, have);
        Component ratio = Component.literal(String.valueOf(have))
                .withStyle(have >= need ? ChatFormatting.AQUA : ChatFormatting.RED)
                .append(Component.literal("/" + need).withStyle(ChatFormatting.WHITE));
        int width = FONT.width(ratio);
        float scale = Math.min(0.8f, 28f / width);
        g.pose().pushPose();
        g.pose().translate(x + 20, y + 19, 250);
        g.pose().scale(scale, scale, 1);
        g.drawString(FONT, ratio, -width, -FONT.lineHeight, 0xFFFFFFFF, true);
        g.pose().popPose();
    }

    public static final class PanelButton extends Button {
        public PanelButton(int x, int y, int w, int h, String title, Runnable click) {
            super(x, y, w, h, Component.literal(title), b -> click.run(), DEFAULT_NARRATION);
        }

        @Override
        public void renderWidget(GuiGraphics g, int mx, int my, float partialTick) {
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            int color = !active ? 0xFF698598 : isHoveredOrFocused() ? 0xFF217FA4 : 0xFF24658A;
            g.fill(x, y, x + w, y + h, INK);
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF91D2ED);
            g.fill(x + 2, y + 2, x + w - 1, y + h - 1, color);
            centered(g, getMessage().getString(), x + w / 2, y + (h - 8) / 2, w - 4,
                    active ? 0xFFFFFFFF : 0xFFE0EBF0);
        }
    }
}
