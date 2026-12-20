package fun.wraq.render.gui.blocks;

import com.google.common.collect.ImmutableMap;
import com.mojang.blaze3d.systems.RenderSystem;
import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.equip.WraqMainHandEquip;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.Utils;
import fun.wraq.items.forge.ForgeEnhancePaper;
import fun.wraq.items.forge.ForgeProtect;
import fun.wraq.networking.ModNetworking;
import fun.wraq.networking.misc.Limit.ScreenCloseC2SPacket;
import fun.wraq.process.system.forge.EquipPiece;
import fun.wraq.process.system.forge.networking.OpenForgeScreenC2SPacket;
import fun.wraq.process.system.forge.ForgeEquipUtils;
import fun.wraq.process.system.forge.networking.CraftC2SPacket;
import fun.wraq.process.system.forge.networking.DecomposeC2SPacket;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.events.ForgePaper;
import fun.wraq.series.gems.GemItems;
import fun.wraq.series.gems.WraqGem;
import fun.wraq.series.overworld.forging.ForgingMaterial;
import fun.wraq.series.overworld.forging.ForgingStone0;
import fun.wraq.series.overworld.forging.ForgingStone1;
import fun.wraq.series.overworld.forging.ForgingStone2;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ForgingBlockScreen extends AbstractContainerScreen<ForgingBlockMenu> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(Utils.MOD_ID, "textures/gui/gem_infusing_station_gui3.png");

    private static final int[] SLOT_X = {33, 33, 83, 135, 135};
    private static final int[] SLOT_Y = {15, 43, 43, 15, 43};
    private static final int[] SLOT_COLORS = {
            0xFFFF5555, 0xFFFFB84D, 0xFF66DD66, 0xFF55AAFF, 0xFFFFB84D
    };

    public ForgingBlockScreen(ForgingBlockMenu menu, Inventory inventory, Component component) {
        super(menu, inventory, component);
    }

    public static int doubleClick = 0;
    public static int lossRecipe = 0;

    /**
     * 一次性静态标记：锻造装备界面(ForgeScreen)点击「强化/宝石镶嵌」打开锻造台前置位，
     * 由随后创建的锻造台界面 init() 消费。
     */
    private static boolean nextOpenedFromForge;
    private static long nextOpenedFromForgeExpireAt;

    /** 本次打开的锻造台界面是否由锻造装备界面进入；是则按 E 返回锻造装备界面。 */
    private boolean returnToForge;

    /** 锻造装备界面点击「强化/宝石镶嵌」时调用，标记随后打开的锻造台界面来自锻造装备界面。 */
    public static void markNextOpenedFromForge() {
        nextOpenedFromForge = true;
        nextOpenedFromForgeExpireAt = System.currentTimeMillis() + 5000;
    }

    @Override
    protected void init() {
        super.init();
        // 消费一次性标记：仅在 5 秒内生效，避免附近没有锻造台导致界面未打开时留下陈旧标记。
        if (nextOpenedFromForge && System.currentTimeMillis() <= nextOpenedFromForgeExpireAt) {
            returnToForge = true;
        }
        nextOpenedFromForge = false;
        nextOpenedFromForgeExpireAt = 0;
        this.addRenderableWidget(Button.builder(Component.translatable("分解"), (p_280814_) -> {
            ModNetworking.sendToServer(new DecomposeC2SPacket(menu.blockEntity.getBlockPos()));
        }).pos(this.width / 2 - 13, this.height / 2 - 16).size(32, 16).build());

        this.addRenderableWidget(Button.builder(Component.translatable("锻造"), (p_280814_) -> {
            ModNetworking.sendToServer(new CraftC2SPacket(menu.blockEntity.getBlockPos()));
        }).pos(this.width / 2 - 13, this.height / 2 - 64).size(32, 16).build());

        this.addRenderableWidget(Button.builder(Component.literal("锻造装备"), (p_280814_) -> {
            ModNetworking.sendToServer(new OpenForgeScreenC2SPacket());
        }).pos(this.width / 2 + 88, this.height / 2 - 92).size(64, 16).build());
    }

    /**
     * 从锻造装备界面进入的锻造台：按 E 通过服务端回到锻造装备界面，而不是关闭到游戏。
     * 正常右键打开的锻造台不会置位 returnToForge，仍走原版逻辑。
     */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_E && returnToForge) {
            returnToForge = false;
            ModNetworking.sendToServer(new OpenForgeScreenC2SPacket());
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float PartialTick, int pMouseX, int pMouseY) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.setShaderTexture(0, TEXTURE);
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;

        guiGraphics.blit(TEXTURE, x, y, 0, 0, imageWidth, imageHeight);

        if (menu.isCrafting()) {
            guiGraphics.blit(TEXTURE, x + 105, y + 33, 176, 0, 8, menu.getScaledProgress());
        }

        renderEquipmentPanel(guiGraphics);
        renderSlotHints(guiGraphics);
    }

    private void renderEquipmentPanel(GuiGraphics graphics) {
        int x = leftPos + ForgingBlockMenu.PANEL_X;
        int y = topPos + ForgingBlockMenu.PANEL_Y;
        int right = x + ForgingBlockMenu.PANEL_WIDTH;
        int bottom = y + ForgingBlockMenu.PANEL_HEIGHT;
        graphics.fill(x + 1, y, right - 1, bottom, 0xFF151515);
        graphics.fill(x, y + 1, right, bottom - 1, 0xFF151515);
        graphics.fill(x + 1, y + 1, right - 1, bottom - 1, 0xFF656565);
        graphics.fill(x + 1, y + 1, right - 3, bottom - 3, 0xFFFFFFFF);
        graphics.fill(x + 3, y + 3, right - 3, bottom - 3, 0xFFC6C6C6);
        String title = "装备栏";
        graphics.drawString(font, title, x + (ForgingBlockMenu.PANEL_WIDTH - font.width(title)) / 2,
                y + 6, 0xFF404040, false);
        for (int i = ForgingBlockMenu.EQUIPMENT_START; i < menu.slots.size(); i++) {
            Slot slot = menu.slots.get(i);
            // 复用锻造台背包区的空槽框。
            graphics.blit(TEXTURE, leftPos + slot.x - 1, topPos + slot.y - 1, 7, 85, 18, 18);
        }
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        double x = mouseX - left - ForgingBlockMenu.PANEL_X;
        double y = mouseY - top - ForgingBlockMenu.PANEL_Y;
        if (x >= 0 && x < ForgingBlockMenu.PANEL_WIDTH && y >= 0 && y < ForgingBlockMenu.PANEL_HEIGHT) {
            return false;
        }
        return super.hasClickedOutside(mouseX, mouseY, left, top, button);
    }

    /** 五个锻造槽位的彩色边框，并给玩家背包中可放入对应槽位的物品标色。 */
    private void renderSlotHints(GuiGraphics graphics) {
        for (int i = 0; i < SLOT_X.length; i++) {
            drawSlotBorder(graphics, leftPos + SLOT_X[i], topPos + SLOT_Y[i], SLOT_COLORS[i]);
        }
        for (int i = 0; i < menu.slots.size(); i++) {
            if (i >= ForgingBlockMenu.STATION_START && i < ForgingBlockMenu.EQUIPMENT_START) continue;
            Slot slot = menu.slots.get(i);
            int targetSlot = matchingSlot(slot.getItem());
            if (targetSlot >= 0) {
                drawSlotBorder(graphics, leftPos + slot.x, topPos + slot.y, SLOT_COLORS[targetSlot]);
            }
        }
    }

    private static void drawSlotBorder(GuiGraphics graphics, int slotX, int slotY, int color) {
        int left = slotX - 1;
        int top = slotY - 1;
        int right = slotX + 17;
        int bottom = slotY + 17;
        graphics.fill(left, top, right, top + 1, color);
        graphics.fill(left, bottom - 1, right, bottom, color);
        graphics.fill(left, top, left + 1, bottom, color);
        graphics.fill(right - 1, top, right, bottom, color);
    }

    private static int matchingSlot(ItemStack stack) {
        if (stack.isEmpty()) {
            return -1;
        }
        Item item = stack.getItem();
        if (item instanceof WraqMainHandEquip || item instanceof WraqArmor) {
            return 1;
        }
        if (item == ModItems.FORGE_TEMPLATE.get()
                || item instanceof ForgeProtect
                || item instanceof ForgeEnhancePaper
                || item instanceof ForgePaper
                || item == GemItems.OPEN_SLOT.get()
                || item == GemItems.OPEN_SLOT_GOLDEN.get()
                || item == GemItems.OPEN_SLOT_DIAMOND.get()
                || item == GemItems.DISMANTLE.get()) {
            return 3;
        }
        if (item instanceof ForgingMaterial
                || item instanceof WraqGem
                || item == ModItems.WORLD_FORGE_STONE.get()
                || item instanceof EquipPiece
                || item == ModItems.CASTLE_CRYSTAL.get()
                || item == ModItems.CASTLE_CRYSTAL_NORTH.get()
                || item == ModItems.CASTLE_CRYSTAL_SOUTH.get()) {
            return 0;
        }
        return -1;
    }

    public static List<Component> components = new ArrayList<>() {{
        add(Component.literal("维瑞阿契锻造").withStyle(ChatFormatting.AQUA));
        add(Component.literal("1.强化").withStyle(ChatFormatting.AQUA));
        add(Component.literal(" 将").withStyle(ChatFormatting.WHITE).
                append(Component.literal("强化石").withStyle(ChatFormatting.AQUA)).
                append(Component.literal("放置于左上").withStyle(ChatFormatting.WHITE)));
        add(Component.literal(" 将要强化的").withStyle(ChatFormatting.WHITE).
                append(Component.literal("装备").withStyle(ChatFormatting.AQUA)).
                append(Component.literal("放置于左下").withStyle(ChatFormatting.WHITE)));
        add(Component.literal(" [可选]:").withStyle(ChatFormatting.GOLD).
                append(Component.literal("可在右侧两个位置放置").withStyle(ChatFormatting.WHITE)).
                append(ModItems.FORGE_PROTECT.get().getDefaultInstance().getDisplayName()).
                append(Component.literal("或").withStyle(ChatFormatting.WHITE)).
                append(ModItems.FORGE_ENHANCE_2.get().getDefaultInstance().getDisplayName()));
        add(Component.literal("2.开孔").withStyle(ChatFormatting.AQUA));
        add(Component.literal("").withStyle(ChatFormatting.AQUA).
                append(Component.literal(" 将").withStyle(ChatFormatting.WHITE)).
                append(GemItems.OPEN_SLOT.get().getDefaultInstance().getDisplayName()).
                append(Component.literal("放置于右上").withStyle(ChatFormatting.WHITE)));
        add(Component.literal(" 将要强化的").withStyle(ChatFormatting.WHITE).
                append(Component.literal("装备").withStyle(ChatFormatting.AQUA)).
                append(Component.literal("放置于右下").withStyle(ChatFormatting.WHITE)));
        add(Component.literal("3.镶嵌").withStyle(ChatFormatting.AQUA));
        add(Component.literal("").withStyle(ChatFormatting.AQUA).
                append(Component.literal(" 将").withStyle(ChatFormatting.WHITE)).
                append(Component.literal("任意宝石").withStyle(ChatFormatting.LIGHT_PURPLE)).
                append(Component.literal("放置于左上").withStyle(ChatFormatting.WHITE)));
        add(Component.literal(" 将要镶嵌的").withStyle(ChatFormatting.WHITE).
                append(Component.literal("装备").withStyle(ChatFormatting.AQUA)).
                append(Component.literal("放置于左下").withStyle(ChatFormatting.WHITE)));
        add(Component.literal("4.拆卸宝石").withStyle(ChatFormatting.AQUA));
        add(Component.literal("").withStyle(ChatFormatting.AQUA).
                append(Component.literal(" 将").withStyle(ChatFormatting.WHITE)).
                append(GemItems.DISMANTLE.get().getDefaultInstance().getDisplayName()).
                append(Component.literal("放置于右上").withStyle(ChatFormatting.WHITE)));
        add(Component.literal(" 将要强化的").withStyle(ChatFormatting.WHITE).
                append(Component.literal("装备").withStyle(ChatFormatting.AQUA)).
                append(Component.literal("放置于右下").withStyle(ChatFormatting.WHITE)));
        add(Component.literal("5.分解锻造简易装备/随机饰品").withStyle(ChatFormatting.AQUA));
        add(Component.literal("").withStyle(ChatFormatting.AQUA).
                append(Component.literal(" 将").withStyle(ChatFormatting.WHITE)).
                append(Component.literal("锻造装备/随机饰品").withStyle(ChatFormatting.GOLD)).
                append(Component.literal("放置于中间槽位后，双击分解按钮").withStyle(ChatFormatting.WHITE)));
        add(Component.literal("6.合成高阶锻造碎片").withStyle(ChatFormatting.AQUA));
        add(Component.literal("").withStyle(ChatFormatting.AQUA).
                append(Component.literal(" 将").withStyle(ChatFormatting.WHITE)).
                append(Component.literal("任意锻造碎片 * 4").withStyle(ChatFormatting.GOLD)).
                append(Component.literal("放置于左上").withStyle(ChatFormatting.WHITE)));
        add(Component.literal("").withStyle(ChatFormatting.AQUA).
                append(Component.literal(" 将").withStyle(ChatFormatting.WHITE)).
                append(Component.literal("粗糙锻造碎片 * 1").withStyle(ChatFormatting.GRAY)).
                append(Component.literal("放置于左下").withStyle(ChatFormatting.WHITE)));
        add(Component.literal("7.使用锻造碎片提高锻造品质").withStyle(ChatFormatting.AQUA));
        add(Component.literal("").withStyle(ChatFormatting.AQUA).
                append(Component.literal(" 将").withStyle(ChatFormatting.WHITE)).
                append(Component.literal("下一阶锻造碎片 * 2").withStyle(ChatFormatting.GOLD)).
                append(Component.literal("放置于左上").withStyle(ChatFormatting.WHITE)));
        add(Component.literal("").withStyle(ChatFormatting.AQUA).
                append(Component.literal(" 将").withStyle(ChatFormatting.WHITE)).
                append(Component.literal("要提高锻造品质的装备").withStyle(ChatFormatting.GRAY)).
                append(Component.literal("放置于左下").withStyle(ChatFormatting.WHITE)));
        add(Te.s("8.剪切强化等级:", ChatFormatting.AQUA));
        add(Te.s(" 将装备置于锻造台", "右上", CustomStyle.styleOfWorld));
        add(Te.s(" 将", ModItems.FORGE_TEMPLATE, "置于锻造台", "右下", CustomStyle.styleOfWorld));
        add(Te.s("9.粘贴强化等级", ChatFormatting.AQUA));
        add(Te.s(" 将装备置于锻造台", "左上", CustomStyle.styleOfWorld));
        add(Te.s(" 将", ModItems.FORGE_TEMPLATE, "置于锻造台", "左下", CustomStyle.styleOfWorld));
    }};

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float delta) {
        renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, delta);
        renderCarriedSlotBorder(guiGraphics, mouseX, mouseY);
        renderTooltip(guiGraphics, mouseX, mouseY);

        Minecraft mc = Minecraft.getInstance();
        Font fontRenderer = mc.font;
        int X = this.width / 2;
        int Y = this.height / 2;

        int offsetX = -86;
        int offsetY = -92;
        if (lossRecipe > 0) {
            guiGraphics.drawString(fontRenderer,
                    Component.literal("这件物品不能被分解").withStyle(ChatFormatting.AQUA),
                    X + offsetX, Y + offsetY, 0);
        } else {
            if (doubleClick > 0) {
                guiGraphics.drawString(fontRenderer,
                        Component.literal("再次点击以分解物品").withStyle(ChatFormatting.AQUA),
                        X + offsetX, Y + offsetY, 0);
            } else {
                guiGraphics.drawString(fontRenderer,
                        Component.literal("光标移动至此处可查看简单文字教程").withStyle(ChatFormatting.WHITE),
                        X + offsetX, Y + offsetY, 0);
                if (mouseX > X + offsetX && mouseX < X + 56 && mouseY > Y + offsetY - 6 && mouseY < Y + offsetY + 12) {
                    guiGraphics.renderComponentTooltip(fontRenderer, components, mouseX, mouseY);
                }
            }
        }

        ItemStack stone = this.getMenu().blockEntity.getItemStackHandler().getStackInSlot(0);
        ItemStack equip = this.getMenu().blockEntity.getItemStackHandler().getStackInSlot(1);
        ItemStack enhancePaper = this.getMenu().blockEntity.getItemStackHandler().getStackInSlot(3);

        if ((stone.getItem() instanceof ForgingMaterial || stone.is(ModItems.WORLD_FORGE_STONE.get()))
                && (equip.getItem() instanceof WraqMainHandEquip || equip.getItem() instanceof WraqArmor)) {
            CompoundTag data = equip.getTagElement(Utils.MOD_ID);
            if (data != null) {
                int forgelevel = 0;
                double successRate = 0;

                Map<Item, Double> enhanceRateMap = ImmutableMap.of(
                        ModItems.FORGE_ENHANCE_0.get(), 1.25,
                        ModItems.FORGE_ENHANCE_1.get(), 1.5,
                        ModItems.FORGE_ENHANCE_2.get(), 2d,
                        ModItems.FORGE_ENHANCE_3.get(), 2.5d
                );
                double enhanceRate = enhanceRateMap.getOrDefault(enhancePaper.getItem(), 1d);

                if (data.contains("Forging")) {
                    forgelevel = data.getInt("Forging");
                }
                if (stone.getItem() instanceof ForgingStone0) {
                    successRate = ((10 - forgelevel) / 10d) * enhanceRate;
                }

                if (stone.getItem() instanceof ForgingStone1) {
                    successRate = ((20 - forgelevel) / 20d) * enhanceRate;
                }

                if (stone.getItem() instanceof ForgingStone2) {
                    successRate = ((24 - forgelevel) / 24d) * enhanceRate;
                }

                if (stone.getItem().equals(ModItems.WORLD_FORGE_STONE.get())) {
                    if (forgelevel < 24) {
                        successRate = 1;
                    } else {
                        int minus = 32 - forgelevel;
                        successRate = (0.01 + minus * 0.005) * enhanceRate;
                    }
                }

                if (successRate < 0) successRate = 0;
                guiGraphics.drawString(fontRenderer, Component.literal("成功率:").withStyle(ChatFormatting.WHITE).
                                append(Component.literal(String.format("%.2f%%", successRate * 100)).withStyle(ChatFormatting.AQUA))
                        , X + offsetX + 135, Y + offsetY, 0);
            }
        } else {
            guiGraphics.drawString(fontRenderer, Te.s("?锻造品质", ChatFormatting.GREEN),
                    X + offsetX + 135, Y + offsetY, 0);
            if (mouseX > X + offsetX + 135 && mouseX < X + offsetX + 200 + 28 && mouseY > Y + offsetY - 6 && mouseY < Y + offsetY + 12) {
                guiGraphics.renderComponentTooltip(fontRenderer, ForgeEquipUtils.getTierAndValueDescription(), mouseX, mouseY);
            }
        }
    }

    /** 鼠标拿着物品时，为光标上的物品绘制对应槽位的颜色边框。 */
    private void renderCarriedSlotBorder(GuiGraphics graphics, int mouseX, int mouseY) {
        ItemStack carried = menu.getCarried();
        if (carried.isEmpty()) {
            return;
        }
        int targetSlot = matchingSlot(carried);
        if (targetSlot < 0) {
            return;
        }
        // 原版光标物品以鼠标为中心绘制在 16x16 区域内。
        drawSlotBorder(graphics, mouseX - 8, mouseY - 8, SLOT_COLORS[targetSlot]);
    }

    @Override
    public void onClose() {
        super.onClose();
        ModNetworking.sendToServer(new ScreenCloseC2SPacket());
    }

    @Override
    protected void containerTick() {
        if (doubleClick > 0) doubleClick--;
        if (lossRecipe > 0) lossRecipe--;
        super.containerTick();
    }
}
