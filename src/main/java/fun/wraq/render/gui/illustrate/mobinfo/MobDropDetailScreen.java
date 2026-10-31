package fun.wraq.render.gui.illustrate.mobinfo;

import fun.wraq.common.attribute.BasicAttributeDescription;
import fun.wraq.common.fast.Te;
import fun.wraq.common.util.items.ItemAndRate;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Comparator;
import java.util.List;

/**
 * AI-Generated, 2026-10-31
 * 怪物掉落物详情子界面。独立于怪物列表渲染，避免主界面文字与子界面重叠。
 */
public class MobDropDetailScreen extends Screen {

    private static final int PANEL_WIDTH = 440;
    private static final int PANEL_HEIGHT = 240;

    private final MobInfoGui.MobInfo mobInfo;
    private final int returnPage;
    private final Font font = Minecraft.getInstance().font;

    public MobDropDetailScreen(MobInfoGui.MobInfo mobInfo, int returnPage) {
        super(Component.literal("掉落物详情"));
        this.mobInfo = mobInfo;
        this.returnPage = returnPage;
    }

    @Override
    protected void init() {
        int left = this.width / 2 - PANEL_WIDTH / 2;
        int top = this.height / 2 - PANEL_HEIGHT / 2;
        this.addRenderableWidget(Button.builder(Component.literal("← 返回列表"), b -> this.onClose())
                .pos(left + 8, top + 8).size(76, 18).build());
        this.addRenderableWidget(Button.builder(Component.literal("x"), b -> this.onClose())
                .pos(left + PANEL_WIDTH - 20, top + 8).size(12, 12).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        int left = this.width / 2 - PANEL_WIDTH / 2;
        int top = this.height / 2 - PANEL_HEIGHT / 2;
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xF0182430);
        graphics.fill(left, top, left + PANEL_WIDTH, top + 2, 0xFF4FC3D9);
        graphics.fill(left, top + PANEL_HEIGHT - 2, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xFF4FC3D9);
        graphics.fill(left, top, left + 2, top + PANEL_HEIGHT, 0xFF4FC3D9);
        graphics.fill(left + PANEL_WIDTH - 2, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xFF4FC3D9);

        graphics.drawCenteredString(font, Te.s(mobInfo.name(), " · 掉落物详情"),
                this.width / 2, top + 12, 0xFFFFFFFF);

        List<ItemAndRate> drops = mobInfo.dropList().stream()
                .filter(drop -> !drop.getItemStack().isEmpty())
                .sorted(Comparator.comparingDouble(ItemAndRate::getRate))
                .toList();
        if (drops.isEmpty()) {
            graphics.drawCenteredString(font, "暂无掉落物", this.width / 2,
                    this.height / 2, 0xFF9FB3C8);
        } else {
            int count = drops.size();
            int spacing = Math.max(20, Math.min(38, 420 / count));
            int startX = this.width / 2 - (count - 1) * spacing / 2;
            int itemY = this.height / 2 - 28;
            for (int i = 0; i < count; i++) {
                ItemAndRate drop = drops.get(i);
                int itemX = startX + i * spacing;
                graphics.renderItem(drop.getItemStack(), itemX - 8, itemY);
                graphics.renderItemDecorations(font, drop.getItemStack(), itemX - 8, itemY);
                ChatFormatting color = rateColor(drop.getRate());
                graphics.drawCenteredString(font, formatRate(drop.getRate()),
                        itemX, itemY + 21, color.getColor() == null ? 0xFFFFFFFF : color.getColor());
                if (mouseX >= itemX - 8 && mouseX < itemX + 8
                        && mouseY >= itemY && mouseY < itemY + 16) {
                    graphics.renderTooltip(font, drop.getItemStack(), mouseX, mouseY);
                }
            }
            graphics.drawCenteredString(font, "共 " + count + " 种掉落物",
                    this.width / 2, top + PANEL_HEIGHT - 28, 0xFF9FB3C8);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(new MobInfoGui(returnPage));
    }

    private static String formatRate(double rate) {
        return BasicAttributeDescription.getDecimal(rate * 100, 3) + "%";
    }

    private static ChatFormatting rateColor(double rate) {
        double percent = rate * 100;
        if (percent < 1) {
            return ChatFormatting.RED;
        }
        if (percent < 5) {
            return ChatFormatting.GOLD;
        }
        if (percent < 10) {
            return ChatFormatting.AQUA;
        }
        return ChatFormatting.WHITE;
    }
}
