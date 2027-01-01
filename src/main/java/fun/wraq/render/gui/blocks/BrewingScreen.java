package fun.wraq.render.gui.blocks;

import fun.wraq.blocks.blocks.brew.BrewPlan;
import fun.wraq.blocks.blocks.brew.BrewPlan.Mode;
import fun.wraq.blocks.blocks.brew.BrewingNote;
import fun.wraq.common.registry.ModBlocks;
import fun.wraq.common.util.Utils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public class BrewingScreen extends AbstractContainerScreen<BrewingMenu> {
    private static final int INK = 0xFF193958, LINE = 0xFF347DA6, NAVY = 0xFF154D85;
    private static final int PAGE_SIZE = 24;
    private Mode mode = Mode.BREW;
    private int selected, page;
    private int amount = BrewingMenu.MAX_BATCH;
    private int mx, my;
    private ItemStack hover = ItemStack.EMPTY;
    private final List<Component> tooltip = new ArrayList<>();
    private final List<Action> actions = new ArrayList<>();

    private record Action(int x, int y, int w, int h, Runnable run) {
        boolean contains(double px, double py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    public BrewingScreen(BrewingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 312;
        imageHeight = 216;
    }

    @Override
    public void render(GuiGraphics g, int x, int y, float partialTick) {
        if (menu.progress() > 0) {
            mode = menu.activeMode();
            selected = menu.activeIndex();
            page = selected / PAGE_SIZE;
            amount = menu.activeAmount();
        }
        renderBackground(g);
        actions.clear();
        hover = ItemStack.EMPTY;
        tooltip.clear();
        mx = x - leftPos;
        my = y - topPos;
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        renderBg(g, partialTick, x, y);
        g.pose().popPose();
        if (!tooltip.isEmpty()) g.renderComponentTooltip(font, tooltip, x, y);
        else if (!hover.isEmpty()) g.renderTooltip(font, hover, x, y);
    }

    @Override
    protected void renderBg(GuiGraphics g, float tick, int x, int y) {
        g.fill(0, 0, 312, 216, INK);
        g.fill(1, 1, 311, 215, 0xFFE3FCFF);
        g.fill(2, 2, 310, 214, LINE);
        g.fill(2, 2, 310, 21, 0xFFC6EFFF);
        g.fillGradient(2, 22, 154, 214, 0xFF98F1FC, 0xFF70D0F5);
        g.fillGradient(155, 22, 310, 214, 0xFFB0EAFF, 0xFF8BBEFF);
        g.renderItem(new ItemStack(ModBlocks.BREWING_BLOCK.get()), 6, 3);
        label(g, "酿造台", 25, 7);
        g.renderItem(new ItemStack(Items.WRITABLE_BOOK), 194, 3);
        label(g, "酿造笔记 · " + Utils.BrewingLevelName[menu.rank()].getString(), 212, 7);
        if (over(193, 2, 98, 19)) note();
        button(g, 293, 4, 15, 15, "×", true, true, this::onClose);
        catalog(g);
        details(g, BrewPlan.list(mode).get(selected));
    }

    private void note() {
        int rank = menu.rank();
        tooltip.add(Component.literal("酿造笔记  ").append(Utils.BrewingLevelName[rank]));
        tooltip.add(Component.literal("基础酿造节省配料概率 " + rank * 5 + "%").withStyle(ChatFormatting.AQUA));
        if (rank < 6) {
            int next = rank + 1;
            tooltip.add(Component.literal("晋升" + Utils.BrewingLevelName[next].getString() + "需 "
                    + BrewingNote.REQUIRED_TYPES[next] + " 项基础经验达到 " + BrewingNote.REQUIRED_EXP[next])
                    .withStyle(ChatFormatting.YELLOW));
        }
        for (int i = 0; i < BrewingNote.Keys.ITEMS.size(); i++) {
            if (i == 0 || i == 8) tooltip.add(Component.literal(i == 0 ? "基础经验" : "进阶经验")
                    .withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.empty().append(BrewingNote.Keys.ITEMS.get(i).getDescription())
                    .append("  " + menu.experience(i)));
        }
    }

    private void catalog(GuiGraphics g) {
        modeButton(g, Mode.BREW, 6, 26, 71);
        modeButton(g, Mode.MATERIAL, 79, 26, 71);
        modeButton(g, Mode.CONCENTRATE, 6, 190, 46);
        modeButton(g, Mode.EXTEND, 55, 190, 46);
        modeButton(g, Mode.SPLASH, 104, 190, 46);
        g.fill(6, 185, 150, 186, LINE);
        List<BrewPlan> entries = BrewPlan.list(mode);
        boolean brewing = mode == Mode.BREW;
        heading(g, brewing ? "基础药水" : mode.title, 47, mode == Mode.SPLASH);
        if (brewing) heading(g, "进阶药水", 140, true);
        int basic = 0, advanced = 0;
        for (int i = page * PAGE_SIZE; i < Math.min(entries.size(), (page + 1) * PAGE_SIZE); i++) {
            BrewPlan plan = entries.get(i);
            boolean master = brewing && plan.requiredLevel() > 0;
            int index = master ? advanced++ : basic++;
            int x = 7 + index % 6 * 24, y = (master ? 157 : 64) + index / 6 * 24;
            boolean locked = menu.rank() < plan.requiredLevel();
            boolean hot = over(x, y, 22, 22);
            box(g, x, y, 22, 22, selected == i ? NAVY : LINE,
                    selected == i ? 0xFFFFE8A6 : hot ? 0xFFFFFFFF : 0xFFCBEDFF);
            ItemStack stack = plan.output().getDefaultInstance();
            g.renderItem(stack, x + 3, y + 3);
            if (locked) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 210);
                g.fill(x + 1, y + 1, x + 21, y + 21, 0xAA97B6CF);
                g.pose().popPose();
            }
            if (hot) hover = stack;
            int target = i;
            if (menu.progress() == 0) actions.add(new Action(x, y, 22, 22, () -> selected = target));
        }
        int pages = (entries.size() + PAGE_SIZE - 1) / PAGE_SIZE;
        if (pages > 1) {
            boolean idle = menu.progress() == 0;
            button(g, 37, 164, 18, 16, "←", false, idle && page > 0, () -> changePage(-1));
            center(g, (page + 1) + " / " + pages, 78, 168, INK);
            button(g, 101, 164, 18, 16, "→", false, idle && page + 1 < pages, () -> changePage(1));
        }
    }

    private void changePage(int delta) {
        page += delta;
        selected = page * PAGE_SIZE;
    }

    private void heading(GuiGraphics g, String text, int y, boolean master) {
        g.fill(6, y, 150, y + 14, 0x77FFFFFF);
        label(g, text, 9, y + 3);
        if (master && menu.rank() < 6) label(g, "需酿造大师", 106, y + 3);
    }

    private void modeButton(GuiGraphics g, Mode target, int x, int y, int w) {
        button(g, x, y, w, 18, target.title, mode == target, menu.progress() == 0, () -> {
            mode = target;
            page = selected = 0;
        });
    }

    private void details(GuiGraphics g, BrewPlan plan) {
        Inventory inventory = minecraft.player.getInventory();
        boolean idle = menu.progress() == 0;
        boolean locked = plan.requiredLevel() > menu.rank();
        boolean enough = plan.available(inventory, amount);
        boolean ready = !locked && enough && plan.hasRoom(inventory, amount);
        boolean material = mode == Mode.MATERIAL;
        ItemStack output = new ItemStack(plan.output(), amount);
        fit(g, output.getHoverName().getString(), 232, 29, 144);
        box(g, 215, 42, 34, 34, LINE, 0xFFDAF5FF);
        icon(g, output, 232, 59, 1.75f, Component.literal(String.valueOf(amount)));
        var costs = plan.costs(amount);
        int spacing = costs.size() == 3 ? 50 : 68;
        int half = spacing * (costs.size() - 1) / 2;
        g.fill(232, 76, 233, 82, INK);
        g.fill(232 - half, 81, 233 + half, 82, INK);
        int i = 0;
        for (var cost : costs.entrySet()) {
            int x = 232 - half + spacing * i;
            g.fill(x, 82, x + 1, 90, INK);
            box(g, x - 13, 90, 26, 26, LINE, 0xFFCCEEFF);
            int have = BrewPlan.count(inventory, cost.getKey());
            int need = cost.getValue();
            Component count = Component.literal(String.valueOf(have))
                    .withStyle(have >= need ? ChatFormatting.AQUA : ChatFormatting.RED)
                    .append(Component.literal("/" + need).withStyle(ChatFormatting.WHITE));
            ItemStack stack = cost.getKey().getDefaultInstance();
            icon(g, stack, x, 103, 1.25f, count);
            String prefix = costs.size() < 3 || i == 0 ? "" : i == 1 ? "①" : "②";
            fit(g, prefix + stack.getHoverName().getString(), x, 119, spacing - 3);
            i++;
        }
        center(g, mode == Mode.BREW ? "材料按顺序自动放入" : "自动从背包取材", 232, 134, NAVY);
        g.fill(161, 147, 304, 148, LINE);
        label(g, material ? "加工数量" : "酿造数量", 163, 155);
        button(g, 225, 151, 17, 16, "−", false, idle && amount > 1, () -> amount--);
        center(g, amount + (material ? " 件" : " 瓶"), 264, 155, INK);
        button(g, 286, 151, 17, 16, "+", false, idle && amount < BrewingMenu.MAX_BATCH, () -> amount++);
        label(g, "所需时间", 163, 173);
        label(g, BrewingMenu.DURATION / 20 + " 秒", 284, 173);
        if (idle) {
            String text = locked ? "需酿造大师" : !enough ? "材料不足" : !ready ? "背包空间不足"
                    : material ? "开始加工" : "开始酿造";
            button(g, 163, 188, 139, 21, text, true, ready, () -> {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BrewingMenu.configure(mode, amount));
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, selected);
            });
        } else {
            box(g, 163, 188, 139, 21, INK, NAVY);
            g.fill(164, 189, 164 + 137 * menu.progress() / BrewingMenu.DURATION, 208, 0xFF128FA6);
            center(g, (material ? "加工中 " : "酿造中 ") + menu.progress() * 100 / BrewingMenu.DURATION + "%",
                    232, 194, 0xFFFFFFFF);
            if (over(163, 188, 139, 21)) tooltip.add(Component.literal("关闭界面将取消本次操作，不消耗材料"));
        }
    }

    private void icon(GuiGraphics g, ItemStack stack, int x, int y, float scale, Component count) {
        int half = (int) (8 * scale);
        if (over(x - half - 3, y - half - 3, 2 * half + 6, 2 * half + 6)) hover = stack;
        g.pose().pushPose();
        g.pose().translate(x - half, y - half, 0);
        g.pose().scale(scale, scale, 1);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
        g.pose().pushPose();
        g.pose().translate(x + half + 2, y + half - 5, 220);
        float size = Math.min(0.9f, (2 * half + 6f) / font.width(count));
        g.pose().scale(size, size, 1);
        g.drawString(font, count, -font.width(count), 0, 0xFFFFFFFF);
        g.pose().popPose();
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, String text, boolean active,
                        boolean enabled, Runnable run) {
        boolean hot = enabled && over(x, y, w, h);
        int color = !enabled ? 0xFF83ABC3 : active ? (hot ? LINE : NAVY) : hot ? 0xFFFFFFFF : 0xFFCAEEFF;
        box(g, x, y, w, h, INK, color);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x88FFFFFF);
        center(g, text, x + w / 2, y + (h - 8) / 2, active || !enabled ? 0xFFFFFFFF : INK);
        if (enabled) actions.add(new Action(x, y, w, h, run));
    }

    private void box(GuiGraphics g, int x, int y, int w, int h, int border, int fill) {
        g.fill(x, y, x + w, y + h, border);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    private void label(GuiGraphics g, String text, int x, int y) {
        g.drawString(font, text, x, y, INK, false);
    }

    private void center(GuiGraphics g, String text, int x, int y, int color) {
        g.drawString(font, text, x - font.width(text) / 2, y, color, false);
    }

    private void fit(GuiGraphics g, String text, int x, int y, int width) {
        float scale = Math.min(1f, (float) width / font.width(text));
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        center(g, text, 0, 0, INK);
        g.pose().popPose();
    }

    private boolean over(int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button != 0) return false;
        for (Action action : actions) {
            if (action.contains(x - leftPos, y - topPos)) {
                action.run().run();
                actions.clear();
                return true;
            }
        }
        return false;
    }
}
