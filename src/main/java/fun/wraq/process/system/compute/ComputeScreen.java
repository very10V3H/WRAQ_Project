package fun.wraq.process.system.compute;

import fun.wraq.networking.ModNetworking;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static fun.wraq.process.system.compute.OriginCompute.*;

public final class ComputeScreen extends Screen {
    private static final net.minecraft.resources.ResourceLocation AMBIENT =
            new net.minecraft.resources.ResourceLocation("vmd", "textures/gui/illustrate_ambient.png");
    private static final int TEXT = 0xff183552, MUTED = 0xff385475, AQUA = 0xff006687, WARN = 0xff994017;
    private static final int CARD = 148, TASK = 94, ROW = 69;
    private record Hit(int x, int y, int w, Runnable action) {}
    private final List<Hit> hits = new ArrayList<>();
    private QuotaLedger data;
    private int[] kills;
    private int page, taskPage, editing = -1, quantity = 1, confirm = -1, waste;
    private int left, top, cols, rows, taskCols, w, h, mx, my;
    private long refreshAt;
    private long now, reset, received, messageUntil;
    private String message = "";
    private float scale;
    private boolean waiting;

    public ComputeScreen() {
        super(Component.literal("本源计算"));
    }

    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.closeContainer();
        try {
            if (ComputeHtmlScreen.tryOpen(mc)) return;
        } catch (LinkageError | RuntimeException error) {
            com.mojang.logging.LogUtils.getLogger().warn("本源计算 HTML 界面不可用，使用原生界面", error);
        }
        mc.setScreen(new ComputeScreen());
    }

    static boolean handleInventoryKey(int keyCode, int scanCode) {
        Minecraft mc = Minecraft.getInstance();
        if (keyCode != GLFW.GLFW_KEY_E && !mc.options.keyInventory.matches(keyCode, scanCode)) {
            return false;
        }
        // 打开计算页时已关闭旧容器。走物品栏正常打开流程，让 InventoryUiTweaks 处理生存装备栏。
        mc.setScreen(null);
        if (mc.player != null && mc.player.isAlive()) {
            mc.setScreen(new InventoryScreen(mc.player));
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return handleInventoryKey(keyCode, scanCode) || super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void init() {
        scale = Math.min(1f, Math.min(width / 514f, height / 250f));
        int available = (int) (width / scale) - 26;
        taskCols = 2;
        cols = Math.min(4, (available - taskCols * TASK) / CARD);
        rows = Math.max(1, Math.min(4, ((int) (height / scale) - 108) / ROW));
        w = cols * CARD + taskCols * TASK + 22;
        h = rows * ROW + 104;
        left = (width - (int) (w * scale)) / 2;
        top = (height - (int) (h * scale)) / 2;
        request(VIEW, 0, 0);
    }

    private void request(int action, int id, int amount) {
        if (waiting && action != VIEW) return;
        waiting = true;
        ModNetworking.sendToServer(new ComputePackets.Request(action, id, amount));
    }

    interface StateReceiver {
        void update(CompoundTag tag);
    }

    static void receive(CompoundTag tag) {
        if (Minecraft.getInstance().screen instanceof StateReceiver receiver) {
            receiver.update(tag);
            return;
        }
        if (!(Minecraft.getInstance().screen instanceof ComputeScreen s)) return;
        var previous = s.data;
        s.data = OriginCompute.read(tag);
        if (s.editing >= 0 && previous.jobs[s.editing].remaining != s.data.jobs[s.editing].remaining) {
            s.editing = -1;
        }
        s.kills = tag.getIntArray("Kills");
        s.refreshAt = OriginCompute.nextRefresh(tag);
        s.now = tag.getLong("Now");
        s.reset = tag.getLong("Reset");
        s.received = System.currentTimeMillis();
        s.waiting = false;
        if (!tag.getString("Message").isEmpty()) {
            s.message = tag.getString("Message");
            s.messageUntil = s.received + 3500;
        }
    }

    @Override
    public void tick() {
        if (System.currentTimeMillis() >= refreshAt) {
            refreshAt = System.currentTimeMillis() + 5000;
            request(VIEW, 0, 0);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }

    private static String pct(int units) {
        return java.math.BigDecimal.valueOf(units, 3).stripTrailingZeros().toPlainString() + "%";
    }

    private String time(long end) {
        long seconds = Math.max(0, (end - now - (System.currentTimeMillis() - received) + 999) / 1000);
        return String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
    }

    private void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(font, s, x, y, color, false);
    }

    private void button(GuiGraphics g, int x, int y, int width, String label, Runnable action) {
        boolean hover = mx >= x && mx < x + width && my >= y && my < y + 16;
        int color = action == null ? 0xffd8e3ed : hover ? 0xff8fe2fa : 0xffc5eafa;
        g.fill(x, y, x + width, y + 16, color);
        text(g, label, x + (width - font.width(label)) / 2, y + 4, action == null ? MUTED : TEXT);
        if (action != null) hits.add(new Hit(x, y, width, action));
    }

    private void pager(GuiGraphics g, int x, int index, int last, boolean tasks) {
        button(g, x, 60, 15, "<", index == 0 ? null : () -> { if (tasks) taskPage--; else page--; });
        text(g, (index + 1) + "/" + (last + 1), x + 19, 64, MUTED);
        button(g, x + 43, 60, 15, ">", index >= last ? null : () -> { if (tasks) taskPage++; else page++; });
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        hits.clear();
        mx = (int) ((mouseX - left) / scale);
        my = (int) ((mouseY - top) / scale);
        g.pose().pushPose();
        g.pose().translate(left, top, 0);
        g.pose().scale(scale, scale, 1);
        g.blit(AMBIENT, 0, 0, w, h, 0, 0, 848, 452, 848, 452);
        g.fill(0, 0, w, 2, AQUA);
        text(g, "本源计算", 10, 10, AQUA);
        button(g, w - 24, 6, 18, "×", this::onClose);
        if (data == null) text(g, "正在读取算力配额…", 10, 35, MUTED);
        else drawPanel(g);
        if (confirm >= 0) drawConfirm(g);
        g.pose().popPose();
    }

    private void drawPanel(GuiGraphics g) {
        List<Integer> active = new ArrayList<>();
        for (int i = 0; i < data.jobs.length; i++) if (data.jobs[i].remaining > 0) active.add(i);
        int split = 12 + cols * CARD;
        text(g, "配额利用率 +" + data.efficiency() + "%   上周最高 " + data.previousBest + "★   今日 " + data.today + "★", 66, 10, TEXT);
        text(g, "算力配额  " + pct(data.quota) + " / 125%", 10, 29, TEXT);
        int bar = w / 2 - 20;
        g.fill(10, 44, 10 + bar, 50, 0xffe7f5ff);
        g.fill(10, 44, 10 + bar * data.quota / QuotaLedger.LIMIT, 50, AQUA);
        boolean sunday = LocalDate.ofEpochDay(data.day + 1).getDayOfWeek() == DayOfWeek.SUNDAY;
        text(g, "下次补充 " + time(reset) + (sunday ? "  重置至 100%" : "  +20%"), w / 2, 27, AQUA);
        text(g, "每日 04:00 +20% · 周日重置至 100% · 委托 +0.5%", w / 2, 42, MUTED);
        int size = rows * cols, rightSize = rows * taskCols;
        int last = (MATERIALS.length - 1) / size, rightLast = Math.max(0, (active.size() - 1) / rightSize);
        page = Math.min(page, last);
        taskPage = Math.min(taskPage, rightLast);
        text(g, "解码材料", 10, 64, TEXT);
        pager(g, split - 66, page, last, false);
        text(g, "当前任务 " + active.size() + "/" + data.slots(), split + 2, 64, TEXT);
        pager(g, w - 68, taskPage, rightLast, true);
        for (int k = 0; k < size && page * size + k < MATERIALS.length; k++) {
            card(g, page * size + k, 8 + k % cols * CARD, 80 + k / cols * ROW);
        }
        if (active.isEmpty()) text(g, "暂无任务", split + 4, 89, MUTED);
        for (int k = 0; k < rightSize && taskPage * rightSize + k < active.size(); k++) {
            int id = active.get(taskPage * rightSize + k);
            var job = data.jobs[id];
            int x = split + k % taskCols * TASK, y = 80 + k / taskCols * ROW;
            g.fill(x, y, x + TASK - 4, y + ROW - 4, 0xe6f4fcff);
            g.renderItem(new ItemStack(MATERIALS[id].item.get()), x + 4, y + 3);
            text(g, MATERIALS[id].title, x + 24, y + 7, AQUA);
            text(g, "剩余 " + job.remaining + " 个", x + 5, y + 23, TEXT);
            int due = job.due(data.price());
            if (data.quota < due) text(g, "配额不足 · 暂停", x + 5, y + 36, WARN);
            else text(g, "下次 " + time(job.next), x + 5, y + 36, MUTED);
            button(g, x + 4, y + 47, TASK - 12, progress(job) + "  查看", () -> { page = id / size; editing = -1; });
        }
        String footer = editing >= 0 ? "每5秒结算 · 每分钟0.1% · 按住 Shift 点击加减可调整 10 个 · 单项上限 999 个"
                : "每5秒结算 · 每项每分钟0.1% · 每解码 100 个增加 1 个并行位 · 距下次还差 " + (100 - data.completed % 100) + " 个";
        boolean notice = System.currentTimeMillis() < messageUntil;
        text(g, notice ? message : footer, 10, h - 16, notice ? WARN : MUTED);
    }

    private String progress(QuotaLedger.Job job) {
        return (job.price == 0 ? 0 : job.paid * 100 / job.price) + "%";
    }

    private void card(GuiGraphics g, int id, int x, int y) {
        var material = MATERIALS[id];
        var job = data.jobs[id];
        g.fill(x, y, x + CARD - 4, y + ROW - 4, 0xe6ffffff);
        g.renderItem(new ItemStack(material.item.get()), x + 4, y + 4);
        text(g, material.title, x + 24, y + 8, TEXT);
        int price = job.price == 0 ? data.price() : job.price;
        text(g, "0.5%", x + 70, y + 8, price == QuotaLedger.BASE ? AQUA : MUTED);
        if (price != QuotaLedger.BASE) {
            g.fill(x + 69, y + 12, x + 71 + font.width("0.5%"), y + 13, MUTED);
            g.fill(x + 96, y + 6, x + 142, y + 19, 0xff175172);
            g.drawString(font, Component.literal(pct(price)).withStyle(CustomStyle.styleOfWorld), x + 98, y + 8, AQUA, false);
        }
        text(g, "已存 " + job.stored, x + 6, y + 28, MUTED);
        button(g, x + 99, y + 24, 40, "领取", job.stored == 0 ? null : () -> request(CLAIM, id, 0));
        int line = y + 44;
        if (kills[id] < REQUIRED) {
            text(g, material.mob + "  " + kills[id] + "/100 解锁", x + 6, line + 4, WARN);
        } else if (editing == id) {
            button(g, x + 4, line, 16, "-", () -> quantity = Math.max(1, quantity - (hasShiftDown() ? 10 : 1)));
            text(g, String.valueOf(quantity), x + 23, line + 4, TEXT);
            button(g, x + 44, line, 16, "+", () -> quantity = Math.min(999, quantity + (hasShiftDown() ? 10 : 1)));
            button(g, x + 63, line, 48, job.remaining > 0 ? "确定" : "开始", () -> {
                request(job.remaining > 0 ? ADJUST : ADD, id, quantity - job.remaining);
                editing = -1;
            });
            button(g, x + 114, line, 25, "×", () -> editing = -1);
        } else if (job.remaining > 0) {
            text(g, progress(job), x + 6, line + 4, AQUA);
            button(g, x + 46, line, 45, "调整", () -> edit(id));
            button(g, x + 94, line, 45, "取消", () -> {
                if (job.paid == 0) request(CANCEL, id, 0);
                else { confirm = id; waste = job.paid; }
            });
        } else {
            button(g, x + 5, line, 134, "开始计算", () -> edit(id));
        }
    }

    private void edit(int id) {
        editing = id;
        quantity = Math.max(1, data.jobs[id].remaining);
    }

    private void drawConfirm(GuiGraphics g) {
        hits.clear();
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        g.fill(0, 0, w, h, 0xbe070e18);
        int x = w / 2 - 130, y = h / 2 - 46;
        g.fill(x, y, x + 260, y + 92, 0xfff2faff);
        text(g, "取消计算 · " + MATERIALS[confirm].title, x + 12, y + 11, TEXT);
        text(g, "当前材料尚未完成，将浪费 " + pct(waste) + " 算力配额。", x + 12, y + 29, WARN);
        text(g, "剩余队列将清空，已存材料保留。", x + 12, y + 44, MUTED);
        button(g, x + 12, y + 65, 113, "确定", () -> { request(CANCEL, confirm, waste); confirm = -1; });
        button(g, x + 135, y + 65, 113, "取消", () -> confirm = -1);
        g.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button != 0) return false;
        double px = (x - left) / scale, py = (y - top) / scale;
        for (Hit hit : hits) {
            if (px >= hit.x && px < hit.x + hit.w && py >= hit.y && py < hit.y + 16) {
                hit.action.run();
                hits.clear();
                return true;
            }
        }
        return false;
    }

    @Override
    public void onClose() {
        hits.clear();
        if (confirm >= 0) confirm = -1;
        else if (editing >= 0) editing = -1;
        else super.onClose();
    }
}
