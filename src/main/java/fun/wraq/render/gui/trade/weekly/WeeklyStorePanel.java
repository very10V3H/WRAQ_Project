package fun.wraq.render.gui.trade.weekly;

import fun.wraq.networking.ModNetworking;
import fun.wraq.networking.unSorted.TradeBuyRequestC2SPacket;
import fun.wraq.process.func.item.InventoryOperation;
import fun.wraq.render.gui.villagerTrade.TradeListNew;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static fun.wraq.render.gui.trade.TradeUi.*;

@OnlyIn(Dist.CLIENT)
public final class WeeklyStorePanel {
    private static final int HEIGHT = 228, CELL = 26;
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Font FONT = MC.font;

    private enum Tier {
        BASIC("基础", 4, 33), SENIOR("进阶", 2, 111), SPECIAL("特殊", 1, 164);

        final String title;
        final int limit, y;

        Tier(String title, int limit, int y) {
            this.title = title;
            this.limit = limit;
            this.y = y;
        }
    }

    // 显示位置按限购档位排列，购买使用同步列表中的原始下标。
    private record Offer(int index, WeeklyStoreRecipe recipe, String key, List<ItemStack> costs, int x, int y) {
        int bought() {
            return WeeklyStorePlayerData.clientPlayerChangedCount.getOrDefault(key, 0);
        }

        boolean soldOut() {
            return bought() >= recipe.count;
        }
    }

    private final List<Offer> offers = new ArrayList<>();
    private final int[] owned = new int[3];
    private int productOwned;
    private List<WeeklyStoreRecipe> snapshot = List.of();
    private Offer selected;
    private int left, right, top, split, center, issue;
    private Button buy;
    private ItemStack tooltip;

    public void init(int width, int height, Consumer<Button> add, Runnable close) {
        int w = Math.min(352, width - 8);
        left = (width - w) / 2;
        right = left + w;
        top = (height - HEIGHT) / 2;
        split = left + w / 2;
        center = (split + right) / 2;
        add.accept(new PanelButton(right - 21, top + 6, 14, 14, "×", close));
        buy = new PanelButton(center - 46, top + 187, 92, 21, "购买", this::purchase);
        add.accept(buy);
        rebuild();
        update();
    }

    private void rebuild() {
        String previous = selected == null ? null : selected.key;
        snapshot = List.copyOf(WeeklyStore.recipes);
        issue = WeeklyStorePlayerData.clientIssueCount;
        offers.clear();
        selected = null;
        int stride = (split - left - 10) / 5;
        int start = (left + split - 4 * stride - CELL) / 2;
        for (Tier tier : Tier.values()) {
            int position = 0;
            for (int i = 0; i < snapshot.size(); i++) {
                WeeklyStoreRecipe recipe = snapshot.get(i);
                if (recipe.count != tier.limit) continue;
                Offer offer = new Offer(i, recipe, recipe.toString(), recipe.getMaterialList(),
                        start + position % 5 * stride, top + tier.y + 14 + position / 5 * 30);
                offers.add(offer);
                if (offer.key.equals(previous)) selected = offer;
                position++;
            }
        }
        if (selected == null && !offers.isEmpty()) {
            selected = offers.stream().filter(o -> !o.soldOut()).findFirst().orElse(offers.get(0));
        }
    }

    private boolean current() {
        return issue == WeeklyStorePlayerData.clientIssueCount && snapshot.equals(WeeklyStore.recipes);
    }

    public void update() {
        if (!current()) rebuild();
        buy.visible = selected != null;
        buy.active = false;
        if (selected == null || MC.player == null) return;
        productOwned = InventoryOperation.itemStackCount(MC.player, selected.recipe.product.getItem());
        boolean enough = true;
        for (int i = 0; i < selected.costs.size(); i++) {
            ItemStack material = selected.costs.get(i);
            owned[i] = InventoryOperation.itemStackCount(MC.player, material.getItem());
            if (materialAmount(material, owned[i]) < material.getCount()) enough = false;
        }
        boolean synced = WeeklyStorePlayerData.clientPlayerChangedCount.containsKey(selected.key);
        boolean canAfford = enough || MC.player.isCreative();
        buy.active = synced && !selected.soldOut() && canAfford;
        String label = !synced ? "同步中" : selected.soldOut() ? "已售罄" : canAfford ? "购买" : "材料不足";
        buy.setMessage(Component.literal(label));
    }

    private void purchase() {
        if (!current()) {
            update();
            return;
        }
        update();
        if (buy.active) {
            ModNetworking.sendToServer(new TradeBuyRequestC2SPacket(
                    TradeListNew.WEEKLY_STORE_VILLAGER_NAME, selected.index));
        }
    }

    private Offer entryAt(double mx, double my) {
        for (Offer o : offers) {
            if (mx >= o.x && mx < o.x + CELL && my >= o.y && my < o.y + CELL) return o;
        }
        return null;
    }

    public boolean select(double mx, double my) {
        Offer offer = entryAt(mx, my);
        if (offer == null) return false;
        selected = offer;
        update();
        return true;
    }

    public void render(GuiGraphics g, int mx, int my) {
        tooltip = null;
        int bottom = top + HEIGHT;
        g.fill(left, top, right, bottom, DARK);
        g.fill(left + 1, top + 1, right - 1, bottom - 1, 0xFFD2F6FF);
        g.fillGradient(left + 2, top + 2, right - 2, bottom - 2, 0xFFA8E7FF, 0xFF8DBEFF);
        g.fill(left + 2, top + 26, split, bottom - 2, 0x664BF6ED);
        g.fill(left + 2, top + 2, right - 2, top + 25, 0x55FFFFFF);
        g.fill(left + 2, top + 25, right - 2, top + 26, LINE);
        g.fill(split, top + 26, split + 1, bottom - 2, LINE);
        g.drawString(FONT, "研发采购", left + 10, top + 9, INK, false);
        g.fill(left + 56, top + 6, left + 109, top + 20, 0x88FFFFFF);
        centered(g, "第 " + issue + " 期", left + 82, top + 9, 49, INK);
        g.drawString(FONT, "每周五更新", right - 75, top + 9, INK, false);
        if (offers.isEmpty()) {
            centered(g, "暂无采购商品", (left + split) / 2, top + 117, 130, INK);
            return;
        }
        for (Tier tier : Tier.values()) {
            int y = top + tier.y;
            g.fill(left + 10, y, left + 13, y + 9, DARK);
            g.drawString(FONT, tier.title, left + 17, y, INK, false);
            String limit = "每件限购 " + tier.limit + " 次";
            g.drawString(FONT, limit, split - 10 - FONT.width(limit), y, DARK, false);
        }
        Offer hovered = entryAt(mx, my);
        for (Offer o : offers) {
            int x = o.x, y = o.y;
            boolean active = o == selected;
            g.fill(x, y, x + CELL, y + CELL, active ? DARK : 0xFF659FBD);
            g.fill(x + 1, y + 1, x + CELL, y + CELL, 0xFFE0FFFF);
            g.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1,
                    active || o == hovered ? 0xFFF2FFFF : 0xFFBAE8FD);
            if (active) g.renderOutline(x - 1, y - 1, CELL + 2, CELL + 2, DARK);
            ItemStack stack = o.recipe.product;
            g.renderItem(stack, x + 5, y + 5);
            if (o.soldOut()) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 250);
                g.fill(x + 1, y + 1, x + CELL - 1, y + 14, 0x99B6CBD4);
                g.fill(x + 1, y + 14, x + CELL - 1, y + 25, 0xEE365369);
                centered(g, "售罄", x + 13, y + 15, 23, 0xFFFFFFFF);
                g.pose().popPose();
            } else {
                g.renderItemDecorations(FONT, stack, x + 6, y + 6);
            }
            if (o == hovered) tooltip = stack;
        }
        drawDetails(g, mx, my);
    }

    public void renderTooltip(GuiGraphics g, int mx, int my) {
        if (tooltip != null) g.renderTooltip(FONT, tooltip, mx, my);
    }

    private void drawDetails(GuiGraphics g, int mx, int my) {
        ItemStack product = selected.recipe.product;
        int width = right - split - 14;
        String name = product.getHoverName().getString();
        centered(g, name, center, top + 35, width, INK);
        g.fill(center - 16, top + 50, center + 16, top + 82, 0xBBDFF8FF);
        g.pose().pushPose();
        g.pose().translate(center - 12, top + 54, 0);
        g.pose().scale(1.5f, 1.5f, 1);
        g.renderItem(product, 0, 0);
        g.pose().popPose();
        g.renderItemDecorations(FONT, product, center - 2, top + 64, String.valueOf(productOwned));
        if (Math.abs(mx - center) < 16 && my >= top + 50 && my < top + 82) tooltip = product;

        int count = selected.costs.size();
        int spacing = width / 3;
        int span = (count - 1) * spacing / 2;
        g.fill(center, top + 81, center + 1, top + 90, DARK);
        g.fill(center - span, top + 89, center + span + 1, top + 90, DARK);
        for (int i = 0; i < count; i++) {
            ItemStack stack = selected.costs.get(i);
            int x = center + (2 * i - count + 1) * spacing / 2;
            g.fill(x, top + 90, x + 1, top + 97, DARK);
            drawMaterial(g, stack, x - 8, top + 99, owned[i]);
            centered(g, stack.getHoverName().getString(), x, top + 124, spacing - 3, INK);
            if (Math.abs(mx - x) < spacing / 2 && my >= top + 98 && my < top + 144) tooltip = stack;
        }

        g.fill(split + 10, top + 150, right - 10, top + 151, LINE);
        int bought = selected.bought();
        int limit = selected.recipe.count;
        centered(g, "本期已购 " + bought + " / " + limit, center - width / 4, top + 160, width / 2, INK);
        centered(g, "剩余 " + Math.max(0, limit - bought) + " 次", center + width / 4, top + 160, width / 2, INK);
    }
}
