package fun.wraq.process.system.achievement;

import fun.wraq.common.fast.Te;
import fun.wraq.common.util.Utils;
import fun.wraq.networking.ModNetworking;
import fun.wraq.process.system.achievement.networking.AchievementClaimC2SPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public class AchievementScreen extends Screen {
    private static final ResourceLocation AMBIENT =
            new ResourceLocation(Utils.MOD_ID, "textures/gui/illustrate_ambient.png");
    private static final int INK = 0xFF153C5A, DIM = 0xFF42617B, TEAL = 0xFF006F75;
    private static final int ALL = -1, READY = -2, ROWS = 6, ROW_HEIGHT = 27;
    private static final AchievementCategory[] CATEGORIES = AchievementCategory.values();

    private int category, page;
    private int left, top, split, right;
    private CompoundTag snapshot;
    private int completed, claimed;
    private List<Achievement> filtered = List.of();
    private final List<ItemStack> rewards = new ArrayList<>();

    public AchievementScreen(int category, int page) {
        super(Component.literal("成就"));
        this.category = category >= READY && category < CATEGORIES.length ? category : ALL;
        this.page = Math.max(0, page);
    }

    private static boolean unlocked(Achievement a) {
        return AchievementClientData.isUnlocked(a.id());
    }

    private static boolean ready(Achievement a) {
        return unlocked(a) && !AchievementClientData.isClaimed(a.id());
    }

    private static boolean matches(Achievement a, int group) {
        return group == ALL || (group == READY ? ready(a) : a.category().ordinal() == group);
    }

    private static String label(int group) {
        return switch (group) {
            case ALL -> "全部";
            case READY -> "可领取";
            default -> CATEGORIES[group].displayName;
        };
    }

    private static ItemStack icon(int group) {
        if (group == ALL) return Items.BOOK.getDefaultInstance();
        if (group == READY) return Items.CHEST.getDefaultInstance();
        return (switch (CATEGORIES[group]) {
            case EXPLORATION -> Items.COMPASS;
            case COMBAT -> Items.IRON_SWORD;
            case COLLECTION -> Items.EMERALD;
            case INSTANCE -> Items.ENDER_EYE;
            case QUEST -> Items.WRITABLE_BOOK;
            case OTHER -> Items.AMETHYST_SHARD;
        }).getDefaultInstance();
    }

    private int pages() {
        return Math.max(1, (filtered.size() + ROWS - 1) / ROWS);
    }

    @Override
    protected void init() {
        int w = Math.min(width - 8, 400);
        left = (width - w) / 2;
        top = height / 2 - 113;
        right = left + w;
        split = left + Math.min(98, Math.max(82, w / 4));
        snapshot = AchievementClientData.data;
        List<Achievement> all = AchievementRegistry.all();
        completed = (int) all.stream().filter(AchievementScreen::unlocked).count();
        claimed = (int) all.stream().filter(a -> AchievementClientData.isClaimed(a.id())).count();
        filtered = all.stream().filter(a -> matches(a, category)).toList();
        page = Math.min(page, pages() - 1);
        control(right - 21, top + 6, 16, 16, "×", b -> onClose());

        for (int i = 0; i < CATEGORIES.length + 2; i++) {
            int group = i == 0 ? ALL : i == 1 ? READY : i - 2;
            int count = (int) all.stream().filter(a -> matches(a, group)).count();
            int done = (int) all.stream().filter(a -> matches(a, group) && unlocked(a)).count();
            String tally = group == READY ? String.valueOf(count) : done + "/" + count;
            addRenderableWidget(new Control(left + 5, top + 32 + 24 * i, split - left - 10, 21,
                    label(group), b -> {
                category = group;
                page = 0;
                rebuildWidgets();
            }, group, tally));
        }

        rewards.clear();
        for (int row = 0; row < ROWS && page * ROWS + row < filtered.size(); row++) {
            Achievement achievement = filtered.get(page * ROWS + row);
            rewards.add(unlocked(achievement) && !achievement.rewards().isEmpty()
                    ? achievement.rewards().get(0).get() : ItemStack.EMPTY);
            if (ready(achievement)) {
                control(right - 50, rowTop(row) + 4, 40, 17, "领取", b -> {
                    if (ready(achievement)) {
                        ModNetworking.sendToServer(new AchievementClaimC2SPacket(achievement.id()));
                    }
                });
            }
        }
        int mid = (split + right) / 2;
        control(mid - 45, top + 207, 20, 15, "←", b -> turn(-1)).active = page > 0;
        control(mid + 25, top + 207, 20, 15, "→", b -> turn(1)).active = page + 1 < pages();
    }

    private int rowTop(int row) { return top + 44 + row * ROW_HEIGHT; }

    private void turn(int delta) {
        int next = Math.max(0, Math.min(pages() - 1, page + delta));
        if (next != page) {
            page = next;
            rebuildWidgets();
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        if (x < left || x >= right || y < top || y >= top + 226 || delta == 0) return false;
        turn(delta > 0 ? -1 : 1);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        // The server replaces the entire client tag on progress updates and reward claims.
        if (snapshot != AchievementClientData.data) rebuildWidgets();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        renderBackground(g);
        g.fill(left, top, right, top + 226, INK);
        g.blit(AMBIENT, left + 2, top + 2, 0, 0, right - left - 4, 222, right - left - 4, 222);
        g.fill(left + 2, top + 2, right - 2, top + 27, 0xCFFFFFFF);
        g.fill(left + 2, top + 27, right - 2, top + 28, 0x77447799);
        g.fill(left + 2, top + 28, split, top + 224, 0x47FFFFFF);
        g.fill(split, top + 28, split + 1, top + 224, 0x77447799);
        g.renderItem(Items.NETHER_STAR.getDefaultInstance(), left + 7, top + 6);
        text(g, "成就", left + 27, top + 10, INK);
        int total = AchievementRegistry.all().size();
        text(g, "已达成 " + completed + " / " + total, left + 58, top + 5, INK);
        bar(g, left + 58, top + 17, split + 40, completed, total);
        text(g, "可领取 " + (completed - claimed), right - 142, top + 10, TEAL);
        text(g, "已领取 " + claimed, right - 78, top + 10, DIM);

        text(g, label(category) + " · " + filtered.size() + " 项", split + 9, top + 32, INK);
        center(g, "奖励", right - 68, top + 32, DIM);
        center(g, "状态", right - 30, top + 32, DIM);
        Achievement hover = null;
        ItemStack hoverItem = ItemStack.EMPTY;
        for (int row = 0; row < rewards.size(); row++) {
            Achievement a = filtered.get(page * ROWS + row);
            int y = rowTop(row);
            boolean hot = mx >= split + 5 && mx < right - 5 && my >= y && my < y + 25;
            renderRow(g, a, rewards.get(row), y, hot);
            if (hot && mx < right - 83) hover = a;
            if (hot && mx >= right - 80 && mx < right - 56) hoverItem = rewards.get(row);
        }
        int mid = (split + right) / 2;
        if (filtered.isEmpty()) center(g, category == READY ? "暂无可领取的奖励" : "该分类暂无成就",
                mid, top + 117, DIM);
        center(g, (page + 1) + " / " + pages(), mid, top + 211, INK);
        super.render(g, mx, my, partialTick);
        if (!hoverItem.isEmpty()) g.renderTooltip(font, hoverItem, mx, my);
        else if (hover != null) details(g, hover, mx, my);
    }

    private void renderRow(GuiGraphics g, Achievement a, ItemStack reward, int y, boolean hot) {
        int x = split + 5;
        boolean done = unlocked(a);
        g.fill(x, y, right - 5, y + 25, hot ? 0xFFFFFFFF : ready(a) ? 0xEBF1FFFC : 0xCCF7FBFF);
        g.fill(x, y, x + 2, y + 25, ready(a) ? 0xFF00A79E : done ? 0xFF658BAD : 0xFF9EAFC3);
        text(g, a.name(), x + 6, y + 3, INK);
        int descWidth = right - 84 - (x + 6);
        String desc = a.description();
        if (font.width(desc) > descWidth) desc = font.plainSubstrByWidth(desc, descWidth - font.width("…")) + "…";
        text(g, desc, x + 6, y + 14, DIM);
        if (!reward.isEmpty()) {
            g.renderItem(reward, right - 76, y + 4);
            g.renderItemDecorations(font, reward, right - 75, y + 5);
        } else {
            center(g, "?", right - 68, y + 8, DIM);
        }
        if (!done) {
            int progress = AchievementClientData.progress(a.id());
            center(g, progress + "/" + a.target(), right - 30, y + 5, DIM);
            bar(g, right - 48, y + 16, right - 12, progress, a.target());
        } else if (!ready(a)) {
            center(g, "已领取", right - 30, y + 8, TEAL);
        }
    }

    private void details(GuiGraphics g, Achievement a, int x, int y) {
        List<Component> lines = new ArrayList<>();
        lines.add(Te.s(a.category().displayName + " · " + a.name(), a.category().color()));
        lines.add(Te.s(a.description(), ChatFormatting.GRAY));
        if (unlocked(a)) {
            lines.add(Te.s("获取方式  ", ChatFormatting.GOLD, a.acquisition(), ChatFormatting.WHITE));
            for (var reward : a.rewards()) {
                ItemStack stack = reward.get();
                lines.add(Te.s("奖励  ", ChatFormatting.GOLD, stack.getHoverName(), " ×", stack.getCount()));
            }
            lines.add(ready(a) ? Te.s("点击领取获得奖励", ChatFormatting.GREEN)
                    : Te.s("奖励已领取", ChatFormatting.GRAY));
        } else lines.add(Te.s("达成后解锁获取方式及奖励", ChatFormatting.GRAY));
        g.renderComponentTooltip(font, lines, x, y);
    }

    private void bar(GuiGraphics g, int x, int y, int end, int value, int max) {
        g.fill(x, y, end, y + 4, 0xFFB7D5E4);
        int fill = (int) ((end - x) * Math.min(1, (double) value / Math.max(1, max)));
        if (fill > 0) g.fill(x, y, x + fill, y + 4, 0xFF008A91);
    }

    private void text(GuiGraphics g, String label, int x, int y, int color) {
        g.drawString(font, label, x, y, color, false);
    }

    private void center(GuiGraphics g, String label, int x, int y, int color) {
        text(g, label, x - font.width(label) / 2, y, color);
    }

    private Button control(int x, int y, int w, int h, String label, Button.OnPress action) {
        return addRenderableWidget(new Control(x, y, w, h, label, action, null, ""));
    }

    private final class Control extends Button {
        private final Integer group;
        private final String tally;
        private final ItemStack symbol;

        Control(int x, int y, int w, int h, String label, OnPress action, Integer group, String tally) {
            super(x, y, w, h, Component.literal(label), action, DEFAULT_NARRATION);
            this.group = group;
            this.tally = tally;
            symbol = group == null ? ItemStack.EMPTY : icon(group);
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float partialTick) {
            int x = getX(), y = getY(), end = x + getWidth(), bottom = y + getHeight();
            boolean selected = group != null && group == category;
            boolean hot = active && isHoveredOrFocused();
            if (group != null) {
                g.fill(x, y, end, bottom, selected ? 0xFF195780 : hot ? 0xFFFFFFFF : 0x88FFFFFF);
                if (selected) g.fill(x, y, x + 2, bottom, 0xFF45FFF1);
                g.renderItem(symbol, x + 4, y + 2);
                text(g, getMessage().getString(), x + 23, y + 6, selected ? 0xFFFFFFFF : INK);
                int color = selected ? 0xFFAAFFF6 : group == READY ? TEAL : DIM;
                String count = getWidth() < 78 && group == ALL ? String.valueOf(AchievementRegistry.all().size()) : tally;
                text(g, count, end - 4 - font.width(count), y + 6, color);
            } else {
                g.fill(x, y, end, bottom, active ? INK : 0xFF80A8C4);
                g.fill(x + 1, y + 1, end - 1, bottom - 1, !active ? 0xFFBDD6E9
                        : hot ? 0xFF087D87 : getMessage().getString().equals("领取") ? 0xFF066572 : 0xFF245B85);
                center(g, getMessage().getString(), x + getWidth() / 2, y + (getHeight() - 8) / 2,
                        active ? 0xFFFFFFFF : DIM);
            }
        }
    }
}
