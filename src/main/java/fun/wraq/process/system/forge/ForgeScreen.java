package fun.wraq.process.system.forge;

import fun.wraq.render.gui.trade.TradeUi;
import fun.wraq.series.gems.MoontainGem;
import fun.wraq.series.moontain.equip.MoontainEquip;

import fun.wraq.blocks.blocks.forge.ForgeRecipe;
import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.equip.WraqMainHandEquip;
import fun.wraq.common.fast.Te;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.impl.forge.ForgeRandomEquip;
import fun.wraq.common.impl.forge.ForgeRandomEquipUtils;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ClientUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.networking.ModNetworking;
import fun.wraq.process.func.item.InventoryOperation;
import fun.wraq.process.system.forge.networking.ForgeC2SPacket;
import fun.wraq.process.system.forge.networking.OpenForgingStationC2SPacket;
import fun.wraq.process.system.profession.smith.SmithHammer;
import fun.wraq.render.gui.WraqScreen;
import fun.wraq.render.gui.illustrate.Illustrate;
import fun.wraq.render.gui.blocks.ForgingBlockScreen;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

@OnlyIn(Dist.CLIENT)
public class ForgeScreen extends WraqScreen {
    private static final int SLOT_SIZE = 20;
    private static final int ICON_INSET = (SLOT_SIZE - 16) / 2;
    private static final int CELL = SLOT_SIZE + 2;
    private static final int DETAIL_WIDTH = 144;
    private static final int MATERIAL_COLUMNS = 4;
    private static final int MAX_MATERIALS = 2 * MATERIAL_COLUMNS;
    private static final int MAX_HAMMER_ICONS = 3;
    private static final int INK = 0xFF193958;
    private static final int LINE = 0x6344759F;
    private static final Font fontRenderer = mc.font;

    private enum Category {
        WEAPON("武器"), ARMOR("防具"), CURIO("饰品"), OTHER("其他");

        final String label;

        Category(String label) {
            this.label = label;
        }

        static Category of(Item item) {
            if (Utils.offHandTag.containsKey(item)) return WEAPON;
            if (Utils.armorTag.containsKey(item)) return ARMOR;
            if (Utils.curiosList.contains(item)) return CURIO;
            if (Utils.weaponList.contains(item) || Utils.mainHandTag.containsKey(item)) return WEAPON;
            return OTHER;
        }
    }

    // 左栏坐标以可滚动内容的左上角为原点，绘制和点击共用同一套位置。
    private record Entry(ItemStack stack, int x, int y) {}
    private record Heading(Category category, int y) {}
    private final List<Entry> entries = new ArrayList<>();
    private final List<Heading> headings = new ArrayList<>();
    private Button previousSource, nextSource;
    private MoontainGemRecipe.Choice source;
    private ItemStack preview = ItemStack.EMPTY;
    private ItemStack selected = ItemStack.EMPTY;
    private ItemStack hoveredMaterialStack;
    private Button forgeButton;
    private Button reforgeButton;
    private int left, top, split, bottom, detailX;
    private int scroll, maxScroll;
    private boolean draggingScroll;

    public ForgeScreen() {
        super(Component.translatable("menu.forge"));
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(352, width - 8);
        int panelHeight = Math.min(224, height - 8);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        split = left + panelWidth - DETAIL_WIDTH;
        bottom = top + panelHeight;
        detailX = split + DETAIL_WIDTH / 2;
        draggingScroll = false;
        buildCatalog();
        addRenderableWidget(Button.builder(Component.literal("×"), b -> onClose())
                .bounds(split + DETAIL_WIDTH - 18, top + 5, 13, 13).build());
        addRenderableWidget(Button.builder(Component.literal("强化/宝石镶嵌"), b -> {
            ForgingBlockScreen.markNextOpenedFromForge();
            ModNetworking.sendToServer(new OpenForgingStationC2SPacket());
        }).bounds(left + 9, bottom - 23, 90, 18).build());
        forgeButton = addRenderableWidget(Button.builder(Component.literal("尝试锻造"), b -> submit(ItemStack.EMPTY))
                .bounds(detailX - 36, bottom - 62, 72, 18).build());
        previousSource = addRenderableWidget(Button.builder(Component.literal("←"), b -> cycleSource(-1))
                .bounds(detailX - 65, bottom - 62, 18, 18).build());
        nextSource = addRenderableWidget(Button.builder(Component.literal("→"), b -> cycleSource(1))
                .bounds(detailX + 47, bottom - 62, 18, 18).build());
        reforgeButton = addRenderableWidget(Button.builder(Component.literal("重铸"), b -> submit(ItemStack.EMPTY))
                .bounds(detailX - 36, bottom - 32, 72, 18).build());
        updateActions();
    }

    private void buildCatalog() {
        entries.clear();
        headings.clear();
        Item previous = selected.getItem();
        selected = ItemStack.EMPTY;
        if (mc.player == null) return;
        Map<Item, ItemStack> products = new LinkedHashMap<>();
        for (ItemStack stack : ForgeEquipUtils.getPlayerInZoneItemList(mc.player)) {
            Item item = stack.getItem();
            if (recipeFor(item).isEmpty()) continue;
            ItemStack owned = canReforge(stack) ? InventoryOperation.findFirstItem(mc.player, item) : null;
            products.putIfAbsent(item, (owned == null ? stack : owned).copy());
        }
        int columns = Math.max(1, (split - left - 20) / CELL);
        int y = 0;
        for (Category category : Category.values()) {
            List<ItemStack> group = products.values().stream()
                    .filter(stack -> Category.of(stack.getItem()) == category)
                    .sorted(Comparator.comparingInt(this::displayOrder)).toList();
            if (group.isEmpty()) continue;
            headings.add(new Heading(category, y));
            y += 15;
            for (int i = 0; i < group.size(); i++) {
                ItemStack stack = group.get(i);
                entries.add(new Entry(stack, i % columns * CELL, y + i / columns * CELL));
                if (stack.is(previous)) selected = stack;
            }
            y += (group.size() + columns - 1) / columns * CELL + 4;
        }
        maxScroll = Math.max(0, y - viewportHeight());
        scroll = Math.min(scroll, maxScroll);
    }

    private int displayOrder(ItemStack stack) {
        if (stack.is(ModItems.FOREST_SWORD_0.get())) return 0;
        if (stack.is(ModItems.LIFE_SCEPTRE_X.get())) return 1;
        return canReforge(stack) ? 2 : 3;
    }

    private int viewportHeight() {
        return bottom - top - 56;
    }

    private void cycleSource(int step) {
        if (mc.player == null) return;
        var choices = MoontainGemRecipe.choices(mc.player);
        int index = -1;
        for (int i = 0; source != null && i < choices.size(); i++) {
            var choice = choices.get(i);
            if (source.slot() == choice.slot() && source.bag() == choice.bag()) index = i;
        }
        source = choices.isEmpty() ? null : choices.get(index < 0 ? 0 : Math.floorMod(index + step, choices.size()));
        preview = source == null ? ItemStack.EMPTY : MoontainGem.create(source.source());
        updateActions();
    }

    private void submit(ItemStack hammer) {
        if (selected.getItem() instanceof MoontainGem) {
            if (source != null && forgeButton.active) {
                ModNetworking.sendToServer(new ForgeC2SPacket(source.request()));
                source = null;
                preview = ItemStack.EMPTY;
                updateActions();
            }
            return;
        }
        if (!selected.isEmpty()) ModNetworking.sendToServer(new ForgeC2SPacket(selected, hammer));
    }

    private void updateActions() {
        forgeButton.visible = !selected.isEmpty() && ForgeEquipUtils.ignoresForgeQuality(selected.getItem());
        boolean converting = selected.getItem() instanceof MoontainGem;
        previousSource.visible = nextSource.visible = converting;
        forgeButton.setY(bottom - (converting ? 32 : 62));
        forgeButton.setMessage(Component.literal(converting ? "转为宝石" : "尝试锻造"));
        forgeButton.active = !converting || (source != null && !source.socketed() && mc.player != null
                && (mc.player.isCreative() || ForgeMaterials.count(mc.player, ModItems.COMPLETE_GEM.get()) >= MoontainGemRecipe.COST));
        reforgeButton.visible = !selected.isEmpty() && canReforge(selected);
    }

    @Override
    public void tick() {
        super.tick();
        if (selected.getItem() instanceof MoontainGem && source != null && mc.player != null
                && !source.current(mc.player)) {
            source = null;
            preview = ItemStack.EMPTY;
        }
        updateActions();
    }

    private boolean canReforge(ItemStack stack) {
        if (mc.player == null) {
            return false;
        }
        Item item = stack.getItem();
        return (item instanceof WraqMainHandEquip || item instanceof WraqArmor)
                && InventoryOperation.checkPlayerHasItem(mc.player, item, 1);
    }

    private List<ItemStack> getForgeHammers() {
        List<ItemStack> result = new ArrayList<>();
        if (mc.player == null) {
            return result;
        }
        List<ItemStack> candidates = new ArrayList<>();
        for (ItemStack stack : mc.player.getInventory().items) {
            if (isForgeHammer(stack)) {
                candidates.add(stack);
            }
        }
        for (ItemStack stack : mc.player.getInventory().offhand) {
            if (isForgeHammer(stack)) {
                candidates.add(stack);
            }
        }
        candidates.sort(Comparator.comparingInt(this::hammerTier).reversed());
        List<Item> seenItems = new ArrayList<>();
        for (ItemStack stack : candidates) {
            if (seenItems.contains(stack.getItem())) {
                continue;
            }
            seenItems.add(stack.getItem());
            result.add(stack);
            if (result.size() >= MAX_HAMMER_ICONS) {
                break;
            }
        }
        return result;
    }

    private static boolean isForgeHammer(ItemStack stack) {
        return stack != null && !stack.isEmpty()
                && (stack.getItem() instanceof ForgeHammer || stack.getItem() instanceof SmithHammer);
    }

    private int hammerTier(ItemStack stack) {
        if (stack.getItem() instanceof ForgeHammer hammer) {
            return hammer.getTier();
        }
        if (stack.getItem() instanceof SmithHammer hammer) {
            return hammer.getTier();
        }
        return 0;
    }

    private static boolean inside(double x, double y, int x0, int y0, int w, int h) {
        return x >= x0 && x < x0 + w && y >= y0 && y < y0 + h;
    }

    private Entry entryAt(double x, double y) {
        if (!inside(x, y, left, top + 26, split - left, viewportHeight())) return null;
        for (Entry entry : entries) {
            if (inside(x, y, left + 9 + entry.x(), top + 26 + entry.y() - scroll, SLOT_SIZE, SLOT_SIZE)) {
                return entry;
            }
        }
        return null;
    }

    private int thumbHeight() {
        int h = viewportHeight();
        return Math.max(12, h * h / (h + maxScroll));
    }

    private void scrollTo(double y) {
        double ratio = (y - top - 26 - thumbHeight() / 2.0) / (viewportHeight() - thumbHeight());
        scroll = (int) Math.round(maxScroll * Math.max(0, Math.min(1, ratio)));
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        if (maxScroll > 0 && inside(x, y, left, top, split - left, bottom - top)) {
            scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.round(delta * CELL)));
            return true;
        }
        return super.mouseScrolled(x, y, delta);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (draggingScroll && button == 0) {
            scrollTo(y);
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        draggingScroll = false;
        return super.mouseReleased(x, y, button);
    }

    private int hammerX(int index, int count) {
        return detailX + (2 * index - count + 1) * 12 - 10;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == 0) {
            if (maxScroll > 0 && inside(x, y, split - 9, top + 26, 8, viewportHeight())) {
                draggingScroll = true;
                scrollTo(y);
                return true;
            }
            Entry hit = entryAt(x, y);
            if (hit != null) {
                selected = hit.stack();
                if (selected.getItem() instanceof MoontainGem) cycleSource(0);
                setFocused(null);
                updateActions();
                return true;
            }
            if (!selected.isEmpty() && !forgeButton.visible && y >= bottom - 63 && y < bottom - 43) {
                List<ItemStack> hammers = getForgeHammers();
                for (int i = 0; i < hammers.size(); i++) {
                    if (inside(x, y, hammerX(i, hammers.size()), bottom - 63, 20, 20)) {
                        submit(hammers.get(i));
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(x, y, button);
    }

    private void drawCatalog(GuiGraphics graphics, Entry hovered) {
        int y0 = top + 26 - scroll;
        graphics.enableScissor(left + 2, top + 26, split - 1, bottom - 30);
        try {
            for (Heading heading : headings) {
                int y = y0 + heading.y();
                graphics.drawString(font, heading.category().label, left + 9, y + 2, INK, false);
                graphics.fill(left + 33, y + 6, split - 12, y + 7, LINE);
            }
            for (Entry entry : entries) {
                int x = left + 9 + entry.x();
                int y = y0 + entry.y();
                if (y + CELL <= top + 26 || y >= bottom - 30) continue;
                boolean active = entry.stack() == selected;
                graphics.fill(x, y, x + SLOT_SIZE, y + SLOT_SIZE, active ? 0xFF2177A6 : entry == hovered ? 0xFF68B8DE : LINE);
                graphics.fill(x + 1, y + 1, x + SLOT_SIZE - 1, y + SLOT_SIZE - 1,
                        active ? 0xFFFFE8A6 : entry == hovered ? 0xFFFFFFFF : 0xDDE4F5FF);
                graphics.renderItem(entry.stack(), x + ICON_INSET, y + ICON_INSET);
            }
        } finally {
            graphics.disableScissor();
        }
        if (maxScroll > 0) {
            int thumbY = top + 26 + scroll * (viewportHeight() - thumbHeight()) / maxScroll;
            graphics.fill(split - 7, top + 26, split - 4, bottom - 30, LINE);
            graphics.fill(split - 7, thumbY, split - 4, thumbY + thumbHeight(), 0xFF337FAA);
        }
    }

    private void drawName(GuiGraphics graphics) {
        Component name = selected.getDisplayName();
        float scale = Math.min(1F, (DETAIL_WIDTH - 12F) / Math.max(1, font.width(name)));
        graphics.pose().pushPose();
        graphics.pose().translate(detailX, top + 31, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawCenteredString(font, name, 0, 0, 0xFFFFFF);
        graphics.pose().popPose();
    }

    @Override
    public void render(GuiGraphics graphics, int x, int y, float partialTick) {
        renderBackground(graphics);
        int right = split + DETAIL_WIDTH;
        Illustrate.renderPanelBackground(graphics, left, top, right - left, bottom - top);
        graphics.fill(left + 1, top + 1, right - 1, top + 22, 0x55FFFFFF);
        graphics.fill(split, top + 1, split + 1, bottom - 1, LINE);
        graphics.fill(left + 1, top + 22, right - 1, top + 23, LINE);
        graphics.fill(left + 1, bottom - 28, split, bottom - 27, LINE);
        graphics.drawString(font, "装备列表", left + 9, top + 8, INK, false);
        String count = "共 " + entries.size() + " 件";
        graphics.drawString(font, count, split - 10 - font.width(count), top + 8, INK, false);
        graphics.drawString(font, "锻造配方", split + 9, top + 8, INK, false);
        String quality = "锻造品质 ?";
        int qualityX = right - 24 - font.width(quality);
        graphics.drawString(font, quality, qualityX, top + 8, 0xFF166387, false);

        Entry hovered = entryAt(x, y);
        drawCatalog(graphics, hovered);
        ItemStack product = hovered == null ? ItemStack.EMPTY : hovered.stack();
        hoveredMaterialStack = null;
        List<Component> tooltip = null;
        if (selected.isEmpty()) {
            String prompt = entries.isEmpty() ? "当前区域暂无配方" : "点击左侧装备查看配方";
            graphics.drawString(font, prompt, detailX - font.width(prompt) / 2, (top + bottom) / 2, INK, false);
        } else {
            drawName(graphics);
            int iconY = top + 48;
            graphics.fill(detailX - 11, iconY - 3, detailX + 11, iconY + 19, 0x99FFFFFF);
            ItemStack output = selected;
            if (selected.getItem() instanceof MoontainGem) {
                String hint = "请选择望山武器或防具";
                String location = "切换装备";
                if (source != null) {
                    output = preview;
                    var stats = MoontainGem.read(output);
                    hint = stats == null ? "无效的望山装备" : stats.origin().getString();
                    location = (source.bag() ? "装备栏 " : "物品栏 ") + (source.slot() + 1);
                    if (stats != null) {
                        String bonus = stats.bonuses().stream()
                                .map(fun.wraq.common.attribute.BasicAttributeDescription::moontainBonusText)
                                .collect(java.util.stream.Collectors.joining("  "));
                        graphics.drawString(font, bonus, detailX - font.width(bonus) / 2, bottom - 91, 0xFF005A51, false);
                    }
                }
                graphics.drawString(font, hint, detailX - font.width(hint) / 2, bottom - 106, INK, false);
                String warning = source == null ? "水晶 ×16 + 装备 ×1" : source.socketed() ? "请先拆下宝石" : "消耗原装备，继承50%";
                graphics.drawString(font, warning, detailX - font.width(warning) / 2, bottom - 76, 0xFF903026, false);
                graphics.drawString(font, location, detailX - font.width(location) / 2, bottom - 57, INK, false);
            }
            graphics.renderItem(output, detailX - 8, iconY);
            if (inside(x, y, detailX - 11, iconY - 3, 22, 22)) product = output;
            tooltip = renderMaterialTree(graphics, selected, detailX - 8, iconY, x, y);
            if (!forgeButton.visible) {
                List<ItemStack> hammers = getForgeHammers();
                String hint = hammers.isEmpty() ? "需要锻造锤" : "点击锻造锤进行锻造";
                graphics.drawString(font, hint, detailX - font.width(hint) / 2, bottom - 76,
                        hammers.isEmpty() ? 0xFFA83C34 : INK, false);
                for (int i = 0; i < hammers.size(); i++) {
                    int hx = hammerX(i, hammers.size());
                    int hy = bottom - 63;
                    boolean over = inside(x, y, hx, hy, 20, 20);
                    graphics.fill(hx, hy, hx + 20, hy + 20, over ? 0xFFFFE8A6 : 0xBBFFFFFF);
                    graphics.renderItem(hammers.get(i), hx + 2, hy + 2);
                    if (over) hoveredMaterialStack = hammers.get(i);
                }
            }
            if (reforgeButton.visible && reforgeButton.isMouseOver(x, y)) {
                tooltip = List.of(Te.s("需要消耗一个", ForgeEquipUtils.getEquipPieceList()
                        .get(ForgeEquipUtils.getEquipForgeQuality(selected))));
            }
        }
        if (inside(x, y, qualityX, top + 4, font.width(quality), 15)) {
            tooltip = ForgeEquipUtils.getTierAndValueDescription();
        }
        super.render(graphics, x, y, partialTick);
        graphics.flush();
        if (product.getItem() instanceof ForgeRandomEquip randomEquip) {
            List<Component> lines = new ArrayList<>();
            lines.add(product.getDisplayName());
            lines.add(Component.empty());
            lines.addAll(ForgeRandomEquipUtils.getPreviewTooltipLines(randomEquip));
            lines.add(Component.empty());
            lines.add(Component.literal("最终数值 = 随机值 × 锻造品质倍率 (0.8×～2.0×)").withStyle(ChatFormatting.GRAY));
            graphics.renderComponentTooltip(font, lines, x, y);
        } else if (!product.isEmpty()) {
            graphics.renderTooltip(font, product, x, y);
        } else if (hoveredMaterialStack != null) {
            graphics.renderTooltip(font, hoveredMaterialStack, x, y);
        } else if (tooltip != null) {
            graphics.renderComponentTooltip(font, tooltip, x, y);
        }
    }

    /**
     * 在物品图标下方绘制“合成树”：最多八种材料，更多时追加 [...]。
     *
     * @return 鼠标悬停在子材料或 [...] 上时返回对应 tooltip，否则 null
     */
    private List<Component> renderMaterialTree(GuiGraphics guiGraphics, ItemStack product,
                                               int iconX, int iconY, int mouseX, int mouseY) {
        List<ItemStack> materials = new ArrayList<>(recipeFor(product.getItem()));
        if (materials.isEmpty()) {
            return null;
        }
        // 有装备时优先展示装备，其余材料保持原顺序
        materials.sort(Comparator.comparingInt(stack -> isEquipment(stack.getItem()) ? 0 : 1));

        int visible = Math.min(MAX_MATERIALS, materials.size());
        int centerX = iconX + 8;
        int midY = iconY + 22;
        int lineColor = 0xFF2C5A7A;
        int spacing = 32;
        int halfSpan = (Math.min(MATERIAL_COLUMNS, visible) - 1) * spacing / 2;
        guiGraphics.fill(centerX, iconY + 16, centerX + 1, midY, lineColor);
        guiGraphics.fill(centerX - halfSpan, midY, centerX + halfSpan + 1, midY + 1, lineColor);

        int hoveredIndex = -1;
        for (int i = 0; i < visible; i++) {
            int row = i / MATERIAL_COLUMNS;
            int columns = Math.min(MATERIAL_COLUMNS, visible - row * MATERIAL_COLUMNS);
            int childX = iconX + (2 * (i % MATERIAL_COLUMNS) - columns + 1) * spacing / 2;
            int childY = iconY + 27 + row * 22;
            if (row == 0) guiGraphics.fill(childX + 8, midY, childX + 9, childY, lineColor);
            ItemStack stack = materials.get(i);
            TradeUi.drawMaterial(guiGraphics, stack, childX, childY, materialCount(stack));
            if (inside(mouseX, mouseY, childX - 8, childY, 32, 20)) {
                hoveredIndex = i;
            }
        }
        boolean ellipsisHovered = false;
        if (materials.size() > MAX_MATERIALS) {
            int left = centerX - fontRenderer.width("[...]") / 2;
            int top = iconY + 72;
            guiGraphics.drawString(fontRenderer, "[...]", left, top, 0xFF1E3A5F, false);
            ellipsisHovered = mouseX >= left - 2 && mouseX < left + fontRenderer.width("[...]") + 2
                    && mouseY >= top - 1 && mouseY < top + fontRenderer.lineHeight + 1;
        }
        guiGraphics.flush();
        if (hoveredIndex >= 0) {
            // 材料悬浮和锻造产物使用同一种原版物品 tooltip 渲染方式。
            hoveredMaterialStack = materials.get(hoveredIndex);
            return List.of();
        }
        if (ellipsisHovered) {
            return remainingMaterialTooltip(materials);
        }
        return null;
    }

    private List<ItemStack> recipeFor(Item item) {
        if (item instanceof MoontainGem) {
            return source == null ? List.of(MoontainGemRecipe.crystals())
                    : List.of(source.source().copy(), MoontainGemRecipe.crystals());
        }
        List<ItemStack> recipe = item instanceof ForgeItem forgeItem
                ? forgeItem.forgeRecipe() : ForgeRecipe.recipes.get(item);
        return recipe == null ? List.of() : recipe;
    }

    private static boolean isEquipment(Item item) {
        return Utils.weaponList.contains(item)
                || Utils.armorList.contains(item)
                || Utils.curiosList.contains(item)
                || Utils.customizedList.contains(item);
    }

    private int materialCount(ItemStack material) {
        if (source != null && selected.getItem() instanceof MoontainGem && material.getItem() instanceof MoontainEquip) return 1;
        if (material.is(ModItems.GOLDEN_VB.get())) return (int) ClientUtils.VBNUM;
        return mc.player == null ? 0 : ForgeMaterials.count(mc.player, material.getItem());
    }

    private List<Component> materialTooltip(ItemStack material) {
        List<Component> lines = new ArrayList<>();
        int need = material.getCount();
        int owned = materialCount(material);
        int have = TradeUi.materialAmount(material, owned);
        if (owned < need && have >= need) {
            int coinValue = InventoryOperation.coinVbValue(material.getItem());
            lines.add(Te.s(material, " (", have, ChatFormatting.AQUA, "/", need, ")  可用 ", (long) need * coinValue,
                    " VB 抵扣", ChatFormatting.GREEN));
        } else if (have >= need) {
            lines.add(Te.s(material, " (", have, ChatFormatting.AQUA, "/", need,
                    CustomStyle.styleOfMoon, ")", " √", ChatFormatting.GREEN));
        } else {
            lines.add(Te.s(material, " (", have, ChatFormatting.RED, "/", need,
                    CustomStyle.styleOfMoon, ")", " -", ChatFormatting.WHITE));
        }
        if (material.is(ModItems.COLLEGE_SENIOR_EQUIP_TICKET.get())) {
            lines.add(Component.literal("这件物品可由村民兑换/灌注获取.")
                    .withStyle(ChatFormatting.AQUA));
        }
        // 在需求数量下方补充物品完整 tooltip（名称、描述、属性等）。
        lines.addAll(material.getTooltipLines(mc.player,
                mc.options.advancedItemTooltips ? TooltipFlag.Default.ADVANCED : TooltipFlag.Default.NORMAL));
        return lines;
    }

    private List<Component> remainingMaterialTooltip(List<ItemStack> materials) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("还需要").withStyle(ChatFormatting.AQUA));
        for (int i = MAX_MATERIALS; i < materials.size(); i++) {
            lines.addAll(materialTooltip(materials.get(i)));
        }
        return lines;
    }
}
