package fun.wraq.process.system.stock;

import fun.wraq.common.util.ClientUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.networking.ModNetworking;
import fun.wraq.process.system.stock.networking.ClientStockData;
import fun.wraq.process.system.stock.networking.StockBuyC2SPacket;
import fun.wraq.process.system.stock.networking.StockKLineRequestC2SPacket;
import fun.wraq.process.system.stock.networking.StockSellC2SPacket;
import fun.wraq.process.system.vp.VpDataHandler;
import fun.wraq.render.gui.WraqScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;

@OnlyIn(Dist.CLIENT)
public class StockScreen extends WraqScreen {
    private static final ResourceLocation LIGHT = new ResourceLocation(Utils.MOD_ID, "textures/gui/illustrate_ambient.png");
    private static final int INK = 0xFF133857, DIM = 0xFF42647C, BLUE = 0xFF205D8A;
    private static final int UP = 0xFFBD343D, DOWN = 0xFF02765C, WHITE = 0xFFFFFFFF;
    private static final StockIndex[] INDICES = StockIndex.values();
    private static final String[] PERIODS = {"分时", "日K", "周K"};
    private static final int PAGE_SIZE = 6;
    private int left, top, right, split;
    private int selected, period = 1, leverage = 3, currency, quantity = 1;
    private boolean portfolio;
    private int page, ticks, requestAt, nextTrade;
    private List<StockPosition> shown = List.of();
    private Button buy;
    private boolean shortSide;

    public StockScreen() {
        super(Component.literal("股市"));
        ClientStockData.clearCharts();
    }

    @Override
    protected void init() {
        int w = Math.min(width - 8, 424);
        left = (width - w) / 2;
        top = height / 2 - 114;
        right = left + w;
        split = left + Math.min(169, w * 40 / 100);
        shown = List.copyOf(ClientStockData.positions);
        page = Math.min(page, pages() - 1);
        tab(left + 5, top + 5, 38, "股市行情", () -> !portfolio, () -> switchTab(false));
        tab(left + 45, top + 5, 55, "持仓 " + shown.size(), () -> portfolio, () -> switchTab(true));
        tab(right - 20, top + 5, 15, "×", () -> true, this::onClose);
        if (portfolio) {
            initPositions();
            return;
        }
        for (int i = 0; i < INDICES.length; i++) {
            int index = i;
            addRenderableWidget(new Button(left + 5, top + 43 + i * 18, split - left - 9, 17,
                    Component.literal(INDICES[i].getDisplayName()), b -> select(index, period), supplier -> supplier.get()) {
                @Override
                protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
                    quote(g, index, getY(), isHoveredOrFocused());
                }
            });
        }
        for (int i = 0; i < PERIODS.length; i++) {
            int scale = i;
            tab(right - 90 + 28 * i, top + 29, 26, PERIODS[i], () -> period == scale, () -> select(selected, scale));
        }
        int x = split + 7;
        int i = 0;
        for (int multiplier : StockTradingSystem.LEVERAGE_OPTIONS) {
            tab(x + 21 + 29 * i++, top + 157, 27, multiplier + "×",
                    () -> leverage == multiplier, () -> leverage = multiplier);
        }
        tab(right - 61, top + 157, 26, "VB", () -> currency == 0, () -> currency = 0);
        tab(right - 33, top + 157, 26, "VP", () -> currency == 1, () -> currency = 1);
        tab(x + 21, top + 176, 16, "−", () -> false, () -> adjust(-1));
        tab(x + 90, top + 176, 16, "+", () -> false, () -> adjust(1));
        tab(right - 69, top + 176, 30, "开多", () -> !shortSide, () -> shortSide = false);
        tab(right - 37, top + 176, 30, "开空", () -> shortSide, () -> shortSide = true);
        buy = addRenderableWidget(new FlatButton(right - 74, top + 198, 67, 21, "确认开多", () -> true, () -> {
            if (buyState() != null) return;
            nextTrade = ticks + 12;
            ModNetworking.sendToServer(new StockBuyC2SPacket(selected, leverage, quantity, currency, shortSide));
        }));
    }

    private void select(int index, int scale) {
        selected = index;
        period = scale;
        requestAt = ticks + 4;
    }

    private void adjust(int direction) {
        quantity = Math.max(1, Math.min(10000, quantity + direction * (hasShiftDown() ? 10 : 1)));
    }

    private void switchTab(boolean positions) {
        portfolio = positions;
        rebuildWidgets();
    }

    @Override
    public void tick() {
        super.tick();
        ticks++;
        if (!shown.equals(ClientStockData.positions)) rebuildWidgets();
        if (ticks >= requestAt) {
            ModNetworking.sendToServer(new StockKLineRequestC2SPacket(selected, period));
            requestAt = ticks + 600;
        }
    }

    private int pages() { return Math.max(1, (shown.size() + PAGE_SIZE - 1) / PAGE_SIZE); }

    private void turn(int delta) {
        page = Math.max(0, Math.min(pages() - 1, page + delta));
        rebuildWidgets();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        if (!portfolio || delta == 0) return false;
        turn(delta > 0 ? -1 : 1);
        return true;
    }

    private static ClientStockData.PriceEntry price(StockIndex index) {
        var entry = ClientStockData.priceCache.get(index);
        return entry != null && entry.available && Double.isFinite(entry.price) && entry.price > 0 ? entry : null;
    }

    private static String number(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String signed(double value) { return (value > 0 ? "+" : "") + number(value); }
    private static int color(double value) { return value > 0 ? UP : value < 0 ? DOWN : DIM; }

    private String buyState() {
        var quote = price(INDICES[selected]);
        if (ClientStockData.marketPaused) return "暂停交易";
        if (quote == null) return "暂无报价";
        if (ticks < nextTrade) return "处理中";
        double balance = currency == 0 ? ClientUtils.VBNUM : VpDataHandler.clientVpValue;
        double cost = quote.price * quantity;
        return balance < cost + cost * StockTradingSystem.BUY_FEE_RATE ? "余额不足" : null;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        g.fill(left, top, right, top + 228, INK);
        g.blit(LIGHT, left + 2, top + 2, 0, 0, right - left - 4, 224, right - left - 4, 224);
        g.fill(left + 2, top + 2, right - 2, top + 23, 0xCEFFFFFF);
        boolean paused = ClientStockData.marketPaused;
        text(g, paused ? "已暂停" : "交易中", left + 106, top + 9, paused ? UP : DOWN);
        int room = (right - left - 163) / 2;
        fit(g, "VB " + number(ClientUtils.VBNUM), left + 136, top + 9, room - 3, 0xFF8A5100);
        fit(g, "VP " + number(VpDataHandler.clientVpValue), left + 136 + room, top + 9, room, BLUE);
        if (portfolio) drawPositions(g);
        else drawMarket(g, mx, my);
        super.render(g, mx, my, partial);
    }

    private void quote(GuiGraphics g, int i, int y, boolean hot) {
        int x = left + 5;
        boolean current = selected == i;
        g.fill(x, y, split - 4, y + 17, current ? 0xFFF2FFFF : hot ? 0xDDFFFFFF : 0x80F1FAFF);
        if (current) g.fill(x, y, x + 3, y + 17, BLUE);
        var entry = price(INDICES[i]);
        if (split - left < 155) {
            fit(g, INDICES[i].getDisplayName(), x + 5, y + 1, split - x - 12, INK);
            fit(g, entry == null ? "--" : number(entry.price), x + 5, y + 9, 48, DIM);
            boolean hasChange = entry != null && Double.isFinite(entry.changePercent);
            rightText(g, hasChange ? signed(entry.changePercent) + "%" : "--", split - 8, y + 9, 49,
                    hasChange ? color(entry.changePercent) : DIM);
            return;
        }
        int cell = (split - left - 17) / 4;
        fit(g, INDICES[i].getDisplayName(), x + 5, y + 5, split - x - 16 - cell * 2, INK);
        rightText(g, entry == null ? "--" : number(entry.price), split - 10 - cell, y + 5, cell - 1, INK);
        boolean valid = entry != null && Double.isFinite(entry.changePercent);
        rightText(g, valid ? signed(entry.changePercent) + "%" : "--", split - 7, y + 5, cell,
                valid ? color(entry.changePercent) : DIM);
    }

    private void drawMarket(GuiGraphics g, int mx, int my) {
        int x = split + 7;
        g.fill(split, top + 23, split + 1, top + 226, 0x88457799);
        int cell = (split - left - 17) / 4;
        text(g, "交易品种", left + 10, top + 30, INK);
        if (split - left < 155) {
            rightText(g, "现价 / 涨跌幅", split - 8, top + 30, 60, INK);
        } else {
            rightText(g, "现价", split - 10 - cell, top + 30, cell, INK);
            rightText(g, "涨跌幅", split - 7, top + 30, cell, INK);
        }
        fit(g, INDICES[selected].getDisplayName(), x, top + 33, right - x - 94, INK);
        drawChart(g, x, top + 48, right - 7, top + 152, mx, my);
        text(g, "杠杆", x, top + 161, INK);
        text(g, "数量", x, top + 180, INK);
        g.fill(x + 39, top + 176, x + 88, top + 191, 0xCEFFFFFF);
        center(g, String.valueOf(quantity), x + 63, top + 180, INK);
        g.fill(x, top + 195, right - 7, top + 222, 0xAEFFFFFF);
        var quote = price(INDICES[selected]);
        double cost = quote == null ? 0 : quote.price * quantity;
        double fee = cost * StockTradingSystem.BUY_FEE_RATE;
        String unit = currency == 0 ? " VB" : " VP";
        int width = right - 82 - x;
        fit(g, "手续费  " + (quote == null ? "--" : number(fee) + unit), x + 4, top + 198, width, DIM);
        fit(g, "合计  " + (quote == null ? "--" : number(cost + fee) + unit), x + 4, top + 210, width, INK);
        String state = buyState();
        buy.active = state == null;
        buy.setMessage(Component.literal(state == null ? (shortSide ? "确认开空" : "确认开多") : state));
        if (mx >= x && mx < right - 76 && my >= top + 195 && my < top + 222 && quote != null) {
            g.renderTooltip(font, Component.literal("投资 " + number(cost) + unit + "  ·  手续费 " + number(fee) + unit), mx, my);
        }
    }

    private String sellState(StockPosition position) {
        if (ClientStockData.marketPaused) return "暂停交易";
        if (price(position.getIndex()) == null) return "暂无报价";
        if (ticks < nextTrade) return "处理中";
        long remaining = position.getBuyTimestamp() + StockMarketData.POLL_INTERVAL_MS * 2 - System.currentTimeMillis();
        return remaining > 0 ? (remaining + 999) / 1000 + "s" : null;
    }

    private final Button[] sell = new Button[PAGE_SIZE];

    private void initPositions() {
        for (int row = 0; row < PAGE_SIZE && page * PAGE_SIZE + row < shown.size(); row++) {
            int index = page * PAGE_SIZE + row;
            StockPosition position = shown.get(index);
            sell[row] = addRenderableWidget(new FlatButton(right - 61, top + 47 + row * 26, 50, 17,
                    "平仓", () -> true, () -> {
                if (!shown.equals(ClientStockData.positions) || sellState(position) != null) return;
                nextTrade = ticks + 12;
                ModNetworking.sendToServer(new StockSellC2SPacket(index));
            }));
        }
        int mid = (left + right) / 2;
        tab(mid - 46, top + 205, 20, "←", () -> false, () -> turn(-1)).active = page > 0;
        tab(mid + 26, top + 205, 20, "→", () -> false, () -> turn(1)).active = page + 1 < pages();
    }

    private void drawPositions(GuiGraphics g) {
        int mid = (left + right) / 2;
        int cell = (right - left - 80) / 3;
        int x = left + 12;
        text(g, "持仓 / 杠杆", x, top + 30, INK);
        text(g, "开仓价 / 现价", x + cell, top + 30, INK);
        text(g, "浮动盈亏", x + cell * 2, top + 30, INK);
        center(g, "操作", right - 36, top + 30, INK);
        for (int row = 0; row < PAGE_SIZE && page * PAGE_SIZE + row < shown.size(); row++) {
            int y = top + 43 + row * 26;
            var pos = shown.get(page * PAGE_SIZE + row);
            var quote = price(pos.getIndex());
            g.fill(left + 6, y, right - 6, y + 24, 0xBFFFFFFF);
            fit(g, pos.getIndex().getDisplayName(), x, y + 3, cell - 5, INK);
            fit(g, pos.side() + " " + pos.getLeverage() + "×  ·  " + pos.getQuantity() + " 份", x, y + 14, cell - 5, DIM);
            fit(g, number(pos.getBuyPrice()), x + cell, y + 3, cell - 5, DIM);
            fit(g, quote == null ? "--" : number(quote.price), x + cell, y + 14, cell - 5, INK);
            double profit = quote == null ? 0 : pos.profit(quote.price);
            String unit = " " + pos.getCurrencyType();
            fit(g, quote == null ? "--" : signed(profit) + unit, x + cell * 2, y + 3, cell - 6, color(profit));
            fit(g, "本金 " + number(pos.getInvestment()) + unit, x + cell * 2, y + 14, cell - 6, DIM);
            String state = sellState(pos);
            sell[row].active = state == null;
            sell[row].setMessage(Component.literal(state == null ? "平仓" : state));
        }
        if (shown.isEmpty()) center(g, "暂无持仓", mid, top + 109, DIM);
        center(g, (page + 1) + " / " + pages(), mid, top + 209, INK);
    }

    private void drawChart(GuiGraphics g, int x, int y, int end, int bottom, int mx, int my) {
        g.fill(x, y, end, bottom, 0xEDFAFDFF);
        List<StockKLineData> bars = ClientStockData.chart(selected, period);
        if (bars == null || bars.isEmpty()) {
            center(g, bars == null && requestAt - ticks > 300 ? "加载中…" : "暂无图表 · 点击周期重试",
                    (x + end) / 2, (y + bottom) / 2 - 4, DIM);
            return;
        }
        int px = x + 5, py = y + 8, pw = end - px - 46, ph = bottom - py - 17;
        int n = bars.size();
        double min = Double.MAX_VALUE, max = 0;
        for (StockKLineData bar : bars) {
            min = Math.min(min, period == 0 ? bar.getClose() : value(bar.getLow(), bar));
            max = Math.max(max, period == 0 ? bar.getClose() : value(bar.getHigh(), bar));
        }
        double padding = Math.max(0.01, (max - min) * 0.05);
        min -= padding;
        double range = max + padding - min;
        for (int i = 0; i <= 4; i++) {
            int gy = py + ph * i / 4;
            g.fill(px, gy, px + pw, gy + 1, 0x33457691);
            rightText(g, number(min + range * (4 - i) / 4), end - 3, gy - 4, 40, DIM);
        }
        int prevX = px, prevY = py;
        for (int i = 0; i < n; i++) {
            StockKLineData bar = bars.get(i);
            int cx = px + (2 * i + 1) * pw / (2 * n);
            int close = chartY(bar.getClose(), min, range, py, ph);
            if (period == 0) {
                int color = color(bar.getClose() - bars.get(0).getClose());
                if (i > 0) drawLine(g, prevX, prevY, cx, close, color);
                else g.fill(cx, close, cx + 2, close + 2, color);
                prevX = cx;
                prevY = close;
            } else {
                int open = chartY(value(bar.getOpen(), bar), min, range, py, ph);
                int high = chartY(value(bar.getHigh(), bar), min, range, py, ph);
                int low = chartY(value(bar.getLow(), bar), min, range, py, ph);
                int color = color(bar.getClose() - bar.getOpen());
                int body = Math.max(1, Math.min(7, pw / n - 1));
                int bodyX = cx - body / 2;
                g.fill(cx, high, cx + 1, low + 1, color);
                g.fill(bodyX, Math.min(open, close), bodyX + body, Math.max(open, close) + 1, color);
            }
        }
        int labels = Math.min(n, Math.max(2, pw / 38));
        for (int i = 0; i < labels; i++) {
            int index = i * (n - 1) / Math.max(1, labels - 1);
            String time = bars.get(index).getTime();
            fit(g, time, px + pw * i / labels, bottom - 12, pw / labels - 2, DIM);
        }
        if (mx >= px && mx < px + pw && my >= py && my <= py + ph) {
            StockKLineData bar = bars.get((mx - px) * n / pw);
            g.fill(mx, py, mx + 1, py + ph, 0x9946759A);
            g.renderComponentTooltip(font, List.of(Component.literal(bar.getTime()),
                    Component.literal("开 " + number(value(bar.getOpen(), bar)) + "   收 " + number(bar.getClose())),
                    Component.literal("高 " + number(value(bar.getHigh(), bar)) + "   低 " + number(value(bar.getLow(), bar)))), mx, my);
        }
    }

    private static double value(double v, StockKLineData bar) {
        return Double.isFinite(v) && v > 0 ? v : bar.getClose();
    }

    private static int chartY(double price, double min, double range, int y, int h) {
        return y + h - (int) Math.round(Math.max(0, Math.min(1, (price - min) / range)) * h);
    }

    private void drawLine(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
        int dx = Math.abs(x2 - x1);
        int dy = -Math.abs(y2 - y1);
        int sx = x1 < x2 ? 1 : -1;
        int sy = y1 < y2 ? 1 : -1;
        int err = dx + dy;
        while (true) {
            g.fill(x1, y1, x1 + 1, y1 + 1, color);
            if (x1 == x2 && y1 == y2) break;
            int e2 = 2 * err;
            if (e2 >= dy) { err += dy; x1 += sx; }
            if (e2 <= dx) { err += dx; y1 += sy; }
        }
    }

    private void text(GuiGraphics g, String value, int x, int y, int color) {
        g.drawString(font, value, x, y, color, false);
    }

    private void center(GuiGraphics g, String value, int x, int y, int color) {
        text(g, value, x - font.width(value) / 2, y, color);
    }

    private void rightText(GuiGraphics g, String value, int right, int y, int width, int color) {
        fit(g, value, right - Math.min(width, font.width(value)), y, width, color);
    }

    private void fit(GuiGraphics g, String value, int x, int y, int width, int color) {
        float scale = Math.min(1f, (float) width / Math.max(1, font.width(value)));
        g.pose().pushPose();
        g.pose().translate(x, y + 4 * (1 - scale), 0);
        g.pose().scale(scale, scale, 1);
        text(g, value, 0, 0, color);
        g.pose().popPose();
    }

    private Button tab(int x, int y, int w, String label, BooleanSupplier selected, Runnable action) {
        return addRenderableWidget(new FlatButton(x, y, w, 15, label, selected, action));
    }

    private final class FlatButton extends Button {
        private final BooleanSupplier selected;

        FlatButton(int x, int y, int w, int h, String label, BooleanSupplier selected, Runnable action) {
            super(x, y, w, h, Component.literal(label), b -> action.run(), DEFAULT_NARRATION);
            this.selected = selected;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            boolean on = selected.getAsBoolean();
            int fill = !active ? 0xFFA9C6DB : on ? isHoveredOrFocused() ? 0xFF007A84 : BLUE
                    : isHoveredOrFocused() ? WHITE : 0xDDDBF5FF;
            g.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), fill);
            center(g, getMessage().getString(), getX() + getWidth() / 2, getY() + (getHeight() - 8) / 2,
                    active && on ? WHITE : INK);
        }
    }
}
