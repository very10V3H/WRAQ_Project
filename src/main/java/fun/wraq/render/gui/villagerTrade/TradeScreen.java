package fun.wraq.render.gui.villagerTrade;

import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.equip.WraqMainHandEquip;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ClientUtils;
import fun.wraq.networking.ModNetworking;
import fun.wraq.networking.misc.SmartPhonePackets.Currency.*;
import fun.wraq.networking.unSorted.TradeBuyRequestC2SPacket;
import fun.wraq.process.func.item.InventoryOperation;
import fun.wraq.process.system.forge.ForgeEquipUtils;
import fun.wraq.process.system.randomStore.RandomStore;
import fun.wraq.render.gui.WraqScreen;
import fun.wraq.render.gui.trade.weekly.WeeklyStorePanel;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static fun.wraq.render.gui.trade.TradeUi.*;

@OnlyIn(Dist.CLIENT)
public class TradeScreen extends WraqScreen {
    private static final int ROWS = 6, STEP = 25, TRACK = ROWS * STEP, PER_PAGE = 3;
    private final boolean showPauseMenu;
    private final String villagerName;
    private final WeeklyStorePanel weeklyStore;
    private final List<Offer> offers = new ArrayList<>();
    private final Map<Item, Integer> counts = new HashMap<>();
    private final List<Button> exchangeButtons = new ArrayList<>();
    private List<ItemStack> catalog = List.of();
    private int left, top, right, split, center, listTop, listRight;
    private int first, selected, materialPage, grabOffset;
    private boolean dragging, exchanging;
    private Button close, exchange, buy, prev, next;
    private ItemStack tooltip;
    private String paymentHint = "";

    private record Offer(ItemStack product, List<ItemStack> materials, boolean available) {}

    public TradeScreen(boolean showPauseMenu, String villagerName) {
        super(Component.literal(TradeListNew.WEEKLY_STORE_VILLAGER_NAME.equals(villagerName) ? "研发采购" : "村民交易"));
        this.showPauseMenu = showPauseMenu;
        this.villagerName = villagerName;
        weeklyStore = TradeListNew.WEEKLY_STORE_VILLAGER_NAME.equals(villagerName) ? new WeeklyStorePanel() : null;
    }

    @Override
    protected void init() {
        if (!showPauseMenu) return;
        if (weeklyStore != null) {
            weeklyStore.init(width, height, this::addRenderableWidget, this::onClose);
            return;
        }
        int w = Math.min(384, width - 8);
        left = (width - w) / 2;
        right = left + w;
        top = (height - 228) / 2;
        split = left + w * 52 / 100;
        center = (split + right) / 2;
        listTop = top + 45;
        listRight = split - 10;
        dragging = false;
        close = button(right - 21, top + 6, 14, 14, "×", this::onClose);
        exchange = button(right - 61, top + 204, 54, 17, "钱币兑换", () -> toggleExchange(true));
        buy = button(center - 43, top + 170, 86, 20, "购买", this::purchase);
        prev = button(center - 42, top + 130, 18, 14, "←", () -> changePage(-1));
        next = button(center + 24, top + 130, 18, 14, "→", () -> changePage(1));
        createExchangeButtons();
        loadOffers();
        toggleExchange(exchanging);
    }

    private Button button(int x, int y, int w, int h, String text, Runnable action) {
        return addRenderableWidget(new PanelButton(x, y, w, h, text, action));
    }

    private List<ItemStack> products() {
        if (RandomStore.villagerName.equals(villagerName)) return List.of();
        return TradeList.tradeContent.getOrDefault(villagerName, List.of());
    }

    private void loadOffers() {
        catalog = List.copyOf(products());
        offers.clear();
        for (ItemStack product : catalog) {
            List<ItemStack> recipe = TradeList.tradeRecipeMap.get(product);
            // 和购买包保持一致，重复材料按物品合并，不改变原商品下标。
            Map<Item, ItemStack> merged = new LinkedHashMap<>();
            if (recipe != null) {
                for (ItemStack stack : recipe) {
                    if (stack.isEmpty()) continue;
                    ItemStack existing = merged.get(stack.getItem());
                    if (existing == null) merged.put(stack.getItem(), stack.copy());
                    else existing.grow(stack.getCount());
                }
            }
            ItemStack preview = product.copy();
            if (preview.getItem() instanceof WraqArmor || preview.getItem() instanceof WraqMainHandEquip) {
                ForgeEquipUtils.setForgeQualityOnEquip(preview, 4);
            }
            offers.add(new Offer(preview, List.copyOf(merged.values()), recipe != null));
        }
        first = Math.min(first, maxFirst());
        if (selected >= offers.size()) selected = 0;
        materialPage = Math.min(materialPage, pages() - 1);
    }

    private int pages() {
        if (offers.isEmpty()) return 1;
        return Math.max(1, (offers.get(selected).materials.size() + PER_PAGE - 1) / PER_PAGE);
    }

    private void changePage(int delta) {
        materialPage = Math.max(0, Math.min(pages() - 1, materialPage + delta));
        updateButtons();
    }

    private int owned(Item item) {
        if (mc.player == null) return 0;
        if (item == ModItems.GOLDEN_VB.get()) return (int) ClientUtils.VBNUM;
        return counts.computeIfAbsent(item, key -> InventoryOperation.itemStackCount(mc.player, key));
    }

    private int coinBalance() {
        return owned(ModItems.GOLD_COIN.get()) * 100 + owned(ModItems.SILVER_COIN.get()) * 10
                + owned(ModItems.COPPER_COIN.get());
    }

    private boolean canPay(Offer offer) {
        paymentHint = "";
        if (mc.player == null || !offer.available) return false;
        if (mc.player.isCreative()) return true;
        int cost = 0;
        boolean shortCoins = false;
        boolean anyCovered = false;
        boolean allCovered = true;
        for (ItemStack stack : offer.materials) {
            int rate = InventoryOperation.coinVbValue(stack.getItem());
            boolean missing = owned(stack.getItem()) < stack.getCount();
            if (rate == 0 && missing) return false;
            if (rate > 0) {
                cost += rate * stack.getCount();
                shortCoins |= missing;
                boolean covered = !missing || ClientUtils.VBNUM >= (long) rate * stack.getCount();
                anyCovered |= covered;
                allCovered &= covered;
            }
        }
        if (!shortCoins) return true;
        // 交易包只在所有币种均不能单独支付时合并钱币和银行余额。
        if (anyCovered && !allCovered) return false;
        if (coinBalance() + ClientUtils.VBNUM < cost) return false;
        paymentHint = ClientUtils.VBNUM >= cost ? "可用 " + cost + " VB 抵扣" : "可合并钱币与 VB 支付";
        return true;
    }

    private void updateButtons() {
        close.visible = exchange.visible = !exchanging;
        buy.visible = !exchanging && !offers.isEmpty();
        buy.active = buy.visible && canPay(offers.get(selected));
        buy.setMessage(Component.literal(buy.active ? "购买" : "材料不足"));
        prev.visible = next.visible = !exchanging && pages() > 1;
        prev.active = materialPage > 0;
        next.active = materialPage + 1 < pages();
    }

    private void purchase() {
        if (!catalog.equals(products()) || exchanging || offers.isEmpty()) return;
        counts.clear();
        updateButtons();
        if (buy.active) ModNetworking.sendToServer(new TradeBuyRequestC2SPacket(villagerName, selected));
    }

    @Override
    public void tick() {
        super.tick();
        if (!showPauseMenu) return;
        if (weeklyStore != null) {
            weeklyStore.update();
            return;
        }
        if (!catalog.equals(products())) {
            selected = first = materialPage = 0;
            loadOffers();
        }
        counts.clear();
        updateButtons();
    }

    private int maxFirst() {
        return Math.max(0, offers.size() - ROWS);
    }

    private int thumbHeight() {
        return Math.max(15, TRACK * ROWS / Math.max(ROWS, offers.size()));
    }

    private int thumbY() {
        return listTop + first * (TRACK - thumbHeight()) / Math.max(1, maxFirst());
    }

    private void scrollTo(double y) {
        int target = (int) Math.round((y - listTop - grabOffset) * maxFirst() / (TRACK - thumbHeight()));
        first = Math.max(0, Math.min(maxFirst(), target));
    }

    private int rowAt(double x, double y) {
        if (x < left + 6 || x >= listRight || y < listTop || y >= listTop + TRACK) return -1;
        int index = first + (int) (y - listTop) / STEP;
        return index < offers.size() ? index : -1;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        if (!showPauseMenu || weeklyStore != null || exchanging || y < listTop || y >= listTop + TRACK) return false;
        int direction = delta > 0 ? -1 : 1;
        if (x >= left && x < split) first = Math.max(0, Math.min(maxFirst(), first + direction));
        else if (x >= split && x < right) changePage(direction);
        else return false;
        return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (showPauseMenu && button == 0 && !exchanging) {
            if (weeklyStore != null) {
                if (weeklyStore.select(x, y)) return true;
            } else {
                if (maxFirst() > 0 && x >= listRight && x < split && y >= listTop && y < listTop + TRACK) {
                    dragging = true;
                    grabOffset = y >= thumbY() && y < thumbY() + thumbHeight()
                            ? (int) y - thumbY() : thumbHeight() / 2;
                    scrollTo(y);
                    return true;
                }
                int row = rowAt(x, y);
                if (row >= 0) {
                    selected = row;
                    materialPage = 0;
                    updateButtons();
                    return true;
                }
            }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (!dragging || button != 0) return super.mouseDragged(x, y, button, dx, dy);
        if (maxFirst() > 0) scrollTo(y);
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        dragging = false;
        return super.mouseReleased(x, y, button);
    }

    private void createExchangeButtons() {
        exchangeButtons.clear();
        int x = width / 2 - 132, y = height / 2 - 70;
        exchangeButtons.add(button(x + 251, y - 23, 14, 14, "×", () -> toggleExchange(false)));
        addExchange(x, y, "1 金币 → 10 银币", () -> ModNetworking.sendToServer(new SilverCoinC2SPacket(4)));
        addExchange(x, y + 21, "1 金币 → 100 铜币", () -> ModNetworking.sendToServer(new CopperCoinC2SPacket(4)));
        addExchange(x, y + 42, "10 银币 → 1 金币", () -> ModNetworking.sendToServer(new GoldCoinC2SPacket(4)));
        addExchange(x, y + 63, "1 银币 → 10 铜币", () -> ModNetworking.sendToServer(new CopperCoinC2SPacket(3)));
        addExchange(x, y + 84, "100 铜币 → 1 金币", () -> ModNetworking.sendToServer(new GoldCoinC2SPacket(3)));
        addExchange(x, y + 105, "10 铜币 → 1 银币", () -> ModNetworking.sendToServer(new SilverCoinC2SPacket(3)));
        addExchange(x, y + 126, "64 水晶碎片 → 1 水晶", () -> ModNetworking.sendToServer(new GemPieceC2SPacket()));
        addExchange(x + 136, y, "100 VB → 1 金币", () -> ModNetworking.sendToServer(new GoldCoinC2SPacket(1)));
        addExchange(x + 136, y + 21, "1000 VB → 10 金币", () -> ModNetworking.sendToServer(new GoldCoinC2SPacket(2)));
        addExchange(x + 136, y + 42, "100 VB → 10 银币", () -> ModNetworking.sendToServer(new SilverCoinC2SPacket(1)));
        addExchange(x + 136, y + 63, "640 VB → 64 银币", () -> ModNetworking.sendToServer(new SilverCoinC2SPacket(2)));
        addExchange(x + 136, y + 84, "10 VB → 10 铜币", () -> ModNetworking.sendToServer(new CopperCoinC2SPacket(1)));
        addExchange(x + 136, y + 105, "64 VB → 64 铜币", () -> ModNetworking.sendToServer(new CopperCoinC2SPacket(2)));
        addExchange(x + 136, y + 126, "全部钱币存入银行", () -> ModNetworking.sendToServer(new AllCurrencyC2SPacket(true)));
    }

    private void addExchange(int x, int y, String label, Runnable action) {
        exchangeButtons.add(button(x, y, 128, 18, label, action));
    }

    private void toggleExchange(boolean open) {
        exchanging = open;
        dragging = false;
        setFocused(null);
        for (Button button : exchangeButtons) button.visible = open;
        updateButtons();
    }

    @Override
    public void onClose() {
        if (exchanging) toggleExchange(false);
        else super.onClose();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        renderBackground(g);
        if (!showPauseMenu) return;
        if (weeklyStore != null) {
            weeklyStore.render(g, mx, my);
            super.render(g, mx, my, partialTick);
            weeklyStore.renderTooltip(g, mx, my);
            return;
        }
        tooltip = null;
        drawFrame(g);
        drawList(g, mx, my);
        if (!offers.isEmpty()) drawDetails(g, mx, my);
        if (exchanging) {
            g.flush();
            g.pose().pushPose();
            g.pose().translate(0, 0, 350);
            g.fill(0, 0, width, height, 0x990F2231);
            int x = width / 2, y = height / 2;
            g.fill(x - 142, y - 100, x + 142, y + 101, DARK);
            g.fillGradient(x - 140, y - 98, x + 140, y + 99, 0xFFBAEFFF, 0xFF90C7FC);
            centered(g, "钱币兑换", x, y - 90, 116, INK);
            drawBalance(g, x - 132, y + 87, 264);
            super.render(g, mx, my, partialTick);
            g.pose().popPose();
        } else {
            super.render(g, mx, my, partialTick);
            if (tooltip != null) g.renderTooltip(font, tooltip, mx, my);
        }
    }

    private void drawFrame(GuiGraphics g) {
        int bottom = top + 228;
        g.fill(left, top, right, bottom, DARK);
        g.fill(left + 1, top + 1, right - 1, bottom - 1, 0xFFD2F6FF);
        g.fillGradient(left + 2, top + 2, right - 2, bottom - 2, 0xFFA8E7FF, 0xFF8DBEFF);
        g.fill(left + 2, top + 25, split, top + 199, 0x664BF6ED);
        g.fill(left + 2, top + 2, right - 2, top + 25, 0x55FFFFFF);
        g.fill(left + 2, top + 25, right - 2, top + 26, LINE);
        g.fill(split, top + 26, split + 1, top + 199, LINE);
        g.fill(left + 2, top + 199, right - 2, top + 200, LINE);
        g.fill(left + 2, top + 200, right - 2, bottom - 2, 0x66FFFFFF);
        g.drawString(font, "村民交易", left + 9, top + 9, INK, false);
        g.fill(left + 54, top + 7, left + 55, top + 19, LINE);
        g.drawString(font, font.plainSubstrByWidth(villagerName, right - left - 90), left + 63, top + 9, INK, false);
        g.drawString(font, "商品   共 " + offers.size() + " 件", left + 10, top + 32, INK, false);
        g.drawString(font, "所需材料", listRight - 40, top + 32, INK, false);
        drawBalance(g, left + 6, top + 213, right - left - 72);
    }

    private void drawBalance(GuiGraphics g, int x, int y, int w) {
        int bank = w * 2 / 5, stride = (w - bank) / 3;
        centered(g, "银行余额 " + String.format("%.2f VB", ClientUtils.VBNUM), x + bank / 2, y - 4, bank - 5, INK);
        g.fill(x + bank, y - 6, x + bank + 1, y + 6, LINE);
        Item[] coins = {ModItems.GOLD_COIN.get(), ModItems.SILVER_COIN.get(), ModItems.COPPER_COIN.get()};
        for (int i = 0; i < coins.length; i++) {
            int cx = x + bank + i * stride + 4;
            g.renderItem(coins[i].getDefaultInstance(), cx, y - 8);
            centered(g, String.valueOf(owned(coins[i])), cx + 15 + (stride - 19) / 2, y - 4, stride - 20, INK);
        }
    }

    private void drawList(GuiGraphics g, int mx, int my) {
        if (offers.isEmpty()) centered(g, "暂无商品", (left + split) / 2, top + 112, 120, INK);
        if (maxFirst() > 0) {
            g.fill(split - 7, listTop, split - 4, listTop + TRACK, 0x6685A6BA);
            g.fill(split - 8, thumbY(), split - 3, thumbY() + thumbHeight(), DARK);
        }
        int hover = rowAt(mx, my);
        for (int i = first; i < Math.min(offers.size(), first + ROWS); i++) {
            Offer offer = offers.get(i);
            int x = left + 6, y = listTop + (i - first) * STEP;
            g.fill(x, y, listRight, y + 23, selected == i ? 0xFFF2FFFF : hover == i ? 0xCCFFFFFF : 0x66DDFAFF);
            if (selected == i) {
                g.renderOutline(x, y, listRight - x, 23, DARK);
                g.fill(x, y, x + 3, y + 23, DARK);
            }
            g.renderItem(offer.product, x + 5, y + 3);
            g.renderItemDecorations(font, offer.product, x + 5, y + 3);
            if (i == hover) tooltip = offer.product;
            int n = offer.materials.size();
            int shown = n == 3 && listRight - x >= 174 ? 3 : Math.min(2, n);
            int end = listRight - 3;
            if (n > shown) {
                centered(g, "+" + (n - shown), end - 7, y + 7, 15, DARK);
                end -= 16;
            }
            int stride = 32;
            int textWidth = end - shown * stride - x - 26;
            String name = offer.product.getHoverName().getString();
            if (font.width(name) > textWidth) name = font.plainSubstrByWidth(name, textWidth - font.width("…")) + "…";
            g.drawString(font, name, x + 24, y + 7, INK, false);
            for (int j = 0; j < shown; j++) {
                ItemStack cost = offer.materials.get(j);
                int start = end - (shown - j) * stride;
                drawMaterial(g, cost, start + 10, y + 2, owned(cost.getItem()));
                if (i == hover && mx >= start && mx < start + stride) tooltip = cost;
            }
        }
    }

    private void drawDetails(GuiGraphics g, int mx, int my) {
        Offer offer = offers.get(selected);
        ItemStack product = offer.product;
        int w = right - split - 10;
        centered(g, product.getHoverName().getString(), center, top + 32, w, INK);
        g.fill(center - 15, top + 45, center + 15, top + 75, 0xBBDFF8FF);
        g.pose().pushPose();
        g.pose().translate(center - 12, top + 48, 0);
        g.pose().scale(1.5f, 1.5f, 1);
        g.renderItem(product, 0, 0);
        g.pose().popPose();
        g.renderItemDecorations(font, product, center - 2, top + 58, String.valueOf(owned(product.getItem())));
        if (Math.abs(mx - center) < 15 && my >= top + 45 && my < top + 75) tooltip = product;

        int start = materialPage * PER_PAGE;
        int count = Math.min(PER_PAGE, offer.materials.size() - start);
        if (count > 0) {
            int spacing = w / Math.max(count, 2);
            int span = (count - 1) * spacing / 2;
            g.fill(center, top + 74, center + 1, top + 81, DARK);
            g.fill(center - span, top + 80, center + span + 1, top + 81, DARK);
            for (int i = 0; i < count; i++) {
                ItemStack stack = offer.materials.get(start + i);
                int x = center + (2 * i - count + 1) * spacing / 2;
                g.fill(x, top + 81, x + 1, top + 85, DARK);
                drawMaterial(g, stack, x - 8, top + 86, owned(stack.getItem()));
                centered(g, stack.getHoverName().getString(), x, top + 110, spacing - 3, INK);
                if (Math.abs(mx - x) < spacing / 2 && my >= top + 86 && my < top + 128) tooltip = stack;
            }
        }
        if (pages() > 1) centered(g, (materialPage + 1) + " / " + pages(), center, top + 133, 44, DARK);
        if (!paymentHint.isEmpty()) centered(g, paymentHint, center, top + 152, w, DARK);
    }
}
