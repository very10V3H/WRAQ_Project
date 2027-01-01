package fun.wraq.process.system.smelt;

import fun.wraq.common.Compute;
import fun.wraq.common.util.ClientUtils;
import fun.wraq.common.util.items.ItemAndRate;
import fun.wraq.networking.ModNetworking;
import fun.wraq.process.func.item.InventoryOperation;
import fun.wraq.process.func.rank.RankData;
import fun.wraq.render.gui.trade.TradeUi;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@OnlyIn(Dist.CLIENT)
public class SmeltRecipeScreen extends Screen {
    private static final int PANEL = 0xFF444444, WELL = 0xFF232323, EDGE = 0xFF878787;
    private static final int WHITE = 0xFFFFFFFF, MUTED = 0xFFD0D0D0;
    private static final int AQUA = 0xFF55FFFF, GREEN = 0xFF55FF55;
    private static final int COLUMNS = 6, ROWS = 5, CELL = 24;
    private static final EnumSet<SmeltRecipe> CONSUMABLES = EnumSet.range(
            SmeltRecipe.HEAT_INJECTION_0, SmeltRecipe.MIXTURE_PENETRATION0_0);
    private static final List<SmeltRecipe> MATERIALS = Arrays.stream(SmeltRecipe.values())
            .filter(recipe -> !CONSUMABLES.contains(recipe))
            .sorted(java.util.Comparator.comparingInt(SmeltRecipeScreen::catalogOrder)).toList();

    private static int catalogOrder(SmeltRecipe recipe) {
        return switch (recipe) {
            case PLAIN_COMPLETE_GEM_SINGLE -> SmeltRecipe.PLAIN_COMPLETE_GEM.ordinal() * 2 + 1;
            case ICE_COMPLETE_GEM_SINGLE -> SmeltRecipe.ICE_COMPLETE_GEM.ordinal() * 2 + 1;
            default -> recipe.ordinal() * 2;
        };
    }

    private enum Tab {
        MATERIAL("材料", MATERIALS), CONSUMABLE("消耗品", List.copyOf(CONSUMABLES)),
        PROGRESS("进程", List.of());

        final String label;
        final List<SmeltRecipe> recipes;

        Tab(String label, List<SmeltRecipe> recipes) {
            this.label = label;
            this.recipes = recipes;
        }
    }

    private record Job(int slot, SmeltRecipe recipe, long finish) {}

    private final List<Job> jobs = new ArrayList<>();
    private final List<Button> tabs = new ArrayList<>();
    private Tab tab = Tab.MATERIAL;
    private SmeltRecipe selected = MATERIALS.get(0);
    private Job job;
    private CompoundTag snapshot;
    private String serverTime;
    private long now;
    private int left, top, split, bottom, center, page;
    private Button previous, next, action;
    private ItemStack tooltip;
    private final Map<Item, Integer> materialCounts = new HashMap<>();
    private SmeltRecipe recipeTooltip;
    private boolean expanded, switchHovered;
    private Item substitute;

    void resetChoice() {
        expanded = false;
        substitute = null;
    }

    private List<Integer> availableSlots(SmeltRecipe recipe, Item item) {
        List<Integer> slots = new ArrayList<>();
        if (minecraft.player != null) {
            for (int i = 0; i < minecraft.player.getInventory().items.size(); i++) {
                if (recipe.eligible(minecraft.player, i, item)) slots.add(i);
            }
        }
        return slots;
    }

    private int count(SmeltRecipe recipe, ItemStack stack) {
        if (recipe.substitutes.contains(stack.getItem())) return availableSlots(recipe, stack.getItem()).size();
        return materialCounts.computeIfAbsent(stack.getItem(), item ->
                minecraft.player == null ? 0 : InventoryOperation.itemStackCount(minecraft.player, item));
    }

    private boolean overSwitch(SmeltRecipe recipe, double x, double y) {
        int cx = center - (Math.min(4, recipe.needMaterialList.size()) - 1) * 16;
        return x >= cx - 16 && x < cx + 16 && y >= top + 70 && y < top + 94;
    }

    private int optionX(int index) {
        return center + (2 * index - selected.substitutes.size()) * 14;
    }

    private int optionAt(double x, double y) {
        if (y >= top + 106 && y < top + 129) {
            for (int i = 0; i <= selected.substitutes.size(); i++) {
                if (x >= optionX(i) - 14 && x < optionX(i) + 14) return i;
            }
        }
        return -1;
    }

    private void drawOptions(GuiGraphics g, int mx, int my) {
        g.drawCenteredString(font, "可替换材料", center, top + 96, AQUA);
        int hover = optionAt(mx, my);
        for (int i = 0; i <= selected.substitutes.size(); i++) {
            Item item = i == 0 ? null : selected.substitutes.get(i - 1);
            ItemStack stack = item == null ? selected.needMaterialList.get(0) : new ItemStack(item);
            int cx = optionX(i);
            frame(g, cx - 13, top + 106, 26, 23, substitute == item, hover == i);
            TradeUi.drawMaterial(g, stack, cx - 8, top + 108, count(selected, stack));
            if (hover == i) tooltip = stack;
        }
    }

    public SmeltRecipeScreen() {
        super(Component.literal("炼造台"));
    }

    @Override
    protected void init() {
        int w = Math.min(352, width - 8);
        left = (width - w) / 2;
        top = (height - 224) / 2;
        bottom = top + 224;
        split = left + w - 148;
        center = split + 74;
        tabs.clear();
        int stride = (split - left - 12) / 3;
        for (Tab target : Tab.values()) {
            tabs.add(button(target.label, left + 7 + target.ordinal() * stride, top + 24,
                    stride - 2, () -> selectTab(target)));
        }
        addRenderableWidget(Button.builder(Component.literal("×"), b -> onClose())
                .bounds(split + 129, top + 5, 13, 13).build());
        int mid = (left + split) / 2;
        previous = button("←", mid - 47, bottom - 49, 22, () -> changePage(-1));
        next = button("→", mid + 25, bottom - 49, 22, () -> changePage(1));
        action = button("", center - 42, bottom - 27, 84, this::submit);
        refresh();
    }

    private Button button(String label, int x, int y, int w, Runnable click) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> click.run())
                .bounds(x, y, w, 18).build());
    }

    private void selectTab(Tab target) {
        resetChoice();
        tab = target;
        page = 0;
        if (tab == Tab.PROGRESS) {
            job = jobs.isEmpty() ? null : jobs.get(0);
            ModNetworking.sendToServer(new SmeltDataRequestC2SPacket());
        } else {
            selected = tab.recipes.get(0);
        }
        updateButtons();
    }

    private int pageSize() {
        return tab == Tab.PROGRESS ? ROWS : ROWS * COLUMNS;
    }

    private int pages() {
        int size = tab == Tab.PROGRESS ? jobs.size() : tab.recipes.size();
        return Math.max(1, (size + pageSize() - 1) / pageSize());
    }

    private void changePage(int delta) {
        int target = Math.max(0, Math.min(pages() - 1, page + delta));
        if (target == page) return;
        resetChoice();
        page = target;
        if (tab == Tab.PROGRESS) job = jobs.get(page * ROWS);
        else selected = tab.recipes.get(page * pageSize());
        updateButtons();
    }

    private boolean finished(Job entry) {
        return now >= entry.finish;
    }

    private int idle() {
        return Smelt.getMaxSmeltSlotForClientSide() - jobs.size();
    }

    private void updateButtons() {
        for (Tab choice : Tab.values()) tabs.get(choice.ordinal()).active = choice != tab;
        previous.visible = next.visible = pages() > 1;
        previous.active = page > 0;
        next.active = page + 1 < pages();
        action.visible = tab != Tab.PROGRESS || job != null;
        action.active = tab == Tab.PROGRESS ? job != null : idle() > 0;
        String label = idle() > 0 ? "开始炼造" : "无空闲槽位";
        if (tab == Tab.PROGRESS) label = job != null && finished(job) ? "收取产物" : "取消炼造";
        action.setMessage(Component.literal(label));
    }

    private void submit() {
        if (snapshot != Smelt.clientData) {
            refresh();
            return;
        }
        if (tab != Tab.PROGRESS) {
            expanded = false;
            if (substitute == null) {
                ModNetworking.sendToServer(new SmeltRequestC2SPacket(selected.ordinal()));
            } else if (minecraft.player != null) {
                var choices = availableSlots(selected, substitute);
                if (choices.isEmpty()) {
                    minecraft.player.displayClientMessage(Component.literal("背包中没有可用的该装备，请检查主手和装备栏"), true);
                    expanded = true;
                    return;
                }
                minecraft.setScreen(new SmeltEquipmentScreen(this, selected, choices));
            }
        } else if (job != null) {
            if (finished(job)) ModNetworking.sendToServer(new SmeltHarvestC2SPacket(job.slot));
            else ModNetworking.sendToServer(new SmeltProgressCancelC2SPacket(job.slot));
            job = null;
            updateButtons();
        }
    }

    @Override
    public void tick() {
        super.tick();
        materialCounts.clear();
        if (snapshot != Smelt.clientData || !Objects.equals(serverTime, ClientUtils.serverTime)
                || serverTime == null) refresh();
    }

    private void refresh() {
        serverTime = ClientUtils.serverTime;
        try {
            now = serverTime == null ? System.currentTimeMillis() : Compute.StringToCalendar(serverTime).getTimeInMillis();
        } catch (ParseException e) {
            now = System.currentTimeMillis();
        }
        if (snapshot != Smelt.clientData) {
            snapshot = Smelt.clientData;
            jobs.clear();
            try {
                List<SmeltRecipe> recipes = Smelt.getRecipeByTag(snapshot);
                List<Calendar> times = Smelt.getProgressFinishTimeByTag(snapshot);
                // 空槽不参与排版，收取和取消仍使用原始槽位编号。
                for (int i = 0; i < recipes.size(); i++) {
                    if (recipes.get(i) != null && times.get(i) != null) {
                        jobs.add(new Job(i, recipes.get(i), times.get(i).getTimeInMillis()));
                    }
                }
                page = Math.min(page, pages() - 1);
                int index = jobs.indexOf(job);
                job = index >= 0 && index / ROWS == page ? jobs.get(index) : null;
            } catch (ParseException e) {
                job = null;
            }
        }
        updateButtons();
    }

    private int gridX() {
        return (left + split - COLUMNS * CELL) / 2;
    }

    private int entryAt(double x, double y) {
        int dy = (int) Math.floor(y - top - 48);
        if (dy < 0 || dy >= ROWS * CELL) return -1;
        if (tab == Tab.PROGRESS) {
            int index = page * ROWS + dy / CELL;
            return x >= left + 8 && x < split - 8 && index < jobs.size() ? index : -1;
        }
        int dx = (int) Math.floor(x - gridX());
        int index = page * pageSize() + dy / CELL * COLUMNS + dx / CELL;
        return dx >= 0 && dx < COLUMNS * CELL && index < tab.recipes.size() ? index : -1;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == 0 && tab != Tab.PROGRESS && !selected.substitutes.isEmpty()) {
            if (overSwitch(selected, x, y)) {
                expanded = !expanded;
                return true;
            }
            if (expanded) {
                expanded = false;
                int option = optionAt(x, y);
                if (option >= 0) {
                    substitute = option == 0 ? null : selected.substitutes.get(option - 1);
                    return true;
                }
            }
        }
        int index = entryAt(x, y);
        if (button != 0 || index < 0) return super.mouseClicked(x, y, button);
        if (tab == Tab.PROGRESS) job = jobs.get(index);
        else {
            resetChoice();
            selected = tab.recipes.get(index);
        }
        updateButtons();
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        if (x < left || x >= split || y < top || y >= bottom || pages() <= 1) return false;
        changePage(delta > 0 ? -1 : 1);
        return true;
    }

    private void frame(GuiGraphics g, int x, int y, int w, int h, boolean selected, boolean hovered) {
        g.fill(x, y, x + w, y + h, selected ? AQUA : hovered ? WHITE : EDGE);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, selected ? 0xFF365556 : hovered ? PANEL : WELL);
    }

    private void icon(GuiGraphics g, ItemStack stack, int x, int y, int mx, int my) {
        g.renderItem(stack, x, y);
        g.renderItemDecorations(font, stack, x, y, String.valueOf(stack.getCount()));
        if (mx >= x && mx < x + 16 && my >= y && my < y + 16) tooltip = stack;
    }

    private void drawCatalog(GuiGraphics g, int hover) {
        int start = page * pageSize();
        for (int i = 0; i < pageSize() && start + i < tab.recipes.size(); i++) {
            SmeltRecipe recipe = tab.recipes.get(start + i);
            int x = gridX() + i % COLUMNS * CELL;
            int y = top + 48 + i / COLUMNS * CELL;
            frame(g, x, y, 22, 22, recipe == selected, hover == start + i);
            ItemStack product = recipe.productList.get(0);
            g.renderItem(product, x + 3, y + 3);
            switch (recipe) {
                case PLAIN_COMPLETE_GEM, PLAIN_COMPLETE_GEM_SINGLE, ICE_COMPLETE_GEM, ICE_COMPLETE_GEM_SINGLE ->
                        g.renderItemDecorations(font, product, x + 3, y + 3, String.valueOf(product.getCount()));
            }
            if (hover == start + i) recipeTooltip = recipe;
        }
    }

    private String remaining(Job entry) {
        if (finished(entry)) return "可收取";
        long seconds = (entry.finish - now + 999) / 1000;
        return String.format("%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
    }

    private void drawJobs(GuiGraphics g, int hover) {
        if (jobs.isEmpty()) {
            g.drawCenteredString(font, "暂无炼造进程", (left + split) / 2, top + 103, MUTED);
        }
        for (int i = 0; i < ROWS && page * ROWS + i < jobs.size(); i++) {
            int index = page * ROWS + i;
            Job entry = jobs.get(index);
            int y = top + 48 + i * CELL;
            frame(g, left + 8, y, split - left - 16, 22, entry == job, index == hover);
            g.renderItem(entry.recipe.productList.get(0), left + 11, y + 3);
            String time = remaining(entry);
            int tx = split - 13 - font.width(time);
            g.drawString(font, font.plainSubstrByWidth(entry.recipe.name.getString(), tx - left - 34),
                    left + 31, y + 7, WHITE);
            g.drawString(font, time, tx, y + 7, finished(entry) ? GREEN : AQUA);
            if (index == hover) recipeTooltip = entry.recipe;
        }
    }

    private void drawTree(GuiGraphics g, SmeltRecipe recipe, int mx, int my) {
        int y = top + 43;
        icon(g, recipe.productList.get(0), center - 8, y, mx, my);
        List<ItemStack> materials = recipe.needMaterialList;
        int span = (Math.min(4, materials.size()) - 1) * 16;
        g.fill(center, y + 17, center + 1, y + 24, MUTED);
        g.fill(center - span, y + 23, center + span + 1, y + 24, MUTED);
        for (int i = 0; i < materials.size(); i++) {
            int row = i / 4;
            int columns = Math.min(4, materials.size() - row * 4);
            int x = center + (2 * (i % 4) - columns + 1) * 16;
            int sy = y + 30 + row * 22;
            if (row == 0) g.fill(x, y + 24, x + 1, sy, MUTED);
            ItemStack stack = materials.get(i);
            boolean replaceable = i == 0 && !recipe.substitutes.isEmpty();
            if (replaceable && tab == Tab.PROGRESS) {
                ItemStack paid = Smelt.equipment(snapshot, job.slot + 1);
                if (!paid.isEmpty()) stack = paid;
            } else if (replaceable) {
                if (substitute != null) stack = new ItemStack(substitute);
                switchHovered = overSwitch(recipe, mx, my);
                frame(g, x - 15, sy - 3, 30, 24, expanded || substitute != null, switchHovered);
                // 像素双箭头，避免字库缺少切换符号。
                g.fill(x - 14, sy, x - 7, sy + 1, AQUA);
                g.fill(x - 9, sy - 1, x - 8, sy + 2, AQUA);
                g.fill(x - 14, sy + 4, x - 7, sy + 5, AQUA);
                g.fill(x - 13, sy + 3, x - 12, sy + 6, AQUA);
                if (switchHovered) tooltip = stack;
            }
            TradeUi.drawMaterial(g, stack, x - 8, sy, count(recipe, stack));
            if (mx >= x - 16 && mx < x + 16 && my >= sy && my < sy + 20) tooltip = stack;
        }
    }

    private void drawDetail(GuiGraphics g, SmeltRecipe recipe, int mx, int my) {
        String name = recipe.name.getString();
        g.drawCenteredString(font, font.plainSubstrByWidth(name, 136), center, top + 26, WHITE);
        drawTree(g, recipe, mx, my);
        if (expanded && tab != Tab.PROGRESS) drawOptions(g, mx, my);
        else if (tab != Tab.PROGRESS && !recipe.substitutes.isEmpty()) {
            g.drawCenteredString(font, "点击双箭头切换材料", center, top + 110, AQUA);
        } else g.drawCenteredString(font, "所需材料", center, top + 116, MUTED);
        g.fill(split + 10, top + 130, split + 138, top + 131, EDGE);
        int count = recipe.exProductList.size();
        g.drawCenteredString(font, count == 0 ? "无副产物" : "副产物", center, top + 136, MUTED);
        for (int i = 0; i < count; i++) {
            ItemAndRate extra = recipe.exProductList.get(i);
            int x = center + (2 * i - count + 1) * 30 - 24;
            icon(g, extra.getItemStack(), x, top + 148, mx, my);
            g.drawString(font, Math.round(extra.getRate() * 100) + "%", x + 22, top + 153, WHITE);
        }

        if (tab == Tab.PROGRESS) {
            g.drawCenteredString(font, finished(job) ? "炼造完成" : "剩余时间  " + remaining(job),
                    center, top + 177, finished(job) ? GREEN : AQUA);
        } else {
            String rank = minecraft.player == null ? null
                    : RankData.clientPlayerCurrentRankMap.get(minecraft.player.getUUID());
            int reduction = rank == null ? 0 : RankData.smeltNeedTimeReduction(rank);
            int minutes = Math.max(0, recipe.needMinutes - reduction);
            g.drawCenteredString(font, "所需时间  " + (minutes == 0 ? "立即完成" : minutes + " 分钟"),
                    center, top + 170, AQUA);
            if (reduction > 0) {
                g.drawCenteredString(font, "职级减时 " + Math.min(reduction, recipe.needMinutes) + " 分钟",
                        center, top + 183, GREEN);
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        renderBackground(g);
        switchHovered = false;
        tooltip = null;
        recipeTooltip = null;
        int right = split + 148;
        int mid = (left + split) / 2;
        g.fill(left, top, right, bottom, 0xFF101010);
        g.fillGradient(left + 1, top + 1, right - 1, bottom - 1, 0xFF777777, 0xFF585858);
        g.fill(left + 3, top + 21, right - 3, bottom - 3, PANEL);
        g.fill(split, top + 21, split + 1, bottom - 3, WELL);
        g.drawString(font, title, left + 9, top + 7, WHITE);
        Button activeTab = tabs.get(tab.ordinal());
        g.fill(activeTab.getX(), top + 42, activeTab.getX() + activeTab.getWidth(), top + 44, AQUA);
        g.drawCenteredString(font, tab == Tab.PROGRESS ? "进程详情" : "炼造配方", center, top + 7, WHITE);
        int hover = entryAt(mx, my);
        if (tab == Tab.PROGRESS) {
            drawJobs(g, hover);
            if (job != null) drawDetail(g, job.recipe, mx, my);
            else g.drawCenteredString(font, jobs.isEmpty() ? "暂无进程" : "请选择进程", center, top + 110, MUTED);
        } else {
            drawCatalog(g, hover);
            drawDetail(g, selected, mx, my);
        }
        if (pages() > 1) g.drawCenteredString(font, (page + 1) + " / " + pages(), mid, bottom - 44, WHITE);
        int done = 0;
        for (Job entry : jobs) if (finished(entry)) done++;
        g.fill(left + 4, bottom - 27, split, bottom - 4, 0xFF606060);
        int gap = (split - left) / 3;
        g.drawCenteredString(font, "进行 " + (jobs.size() - done), mid - gap, bottom - 20, AQUA);
        g.drawCenteredString(font, "完成 " + done, mid, bottom - 20, GREEN);
        g.drawCenteredString(font, "空闲 " + idle(), mid + gap, bottom - 20, WHITE);
        super.render(g, mx, my, partialTick);
        if (tooltip != null && switchHovered) {
            List<Component> lines = new ArrayList<>(getTooltipFromItem(minecraft, tooltip));
            lines.add(Component.literal("点击切换替代材料").withStyle(net.minecraft.ChatFormatting.AQUA));
            g.renderComponentTooltip(font, lines, mx, my);
        } else if (tooltip != null) g.renderTooltip(font, tooltip, mx, my);
        if (recipeTooltip != null) g.renderComponentTooltip(font, recipeTooltip.getDescription(), mx, my);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
