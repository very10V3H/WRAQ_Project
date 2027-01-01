package fun.wraq.events.client;

import fun.wraq.process.system.compute.ComputeScreen;

import fun.wraq.common.fast.Te;
import fun.wraq.common.util.ClientUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.networking.ModNetworking;
import fun.wraq.process.func.plan.DailySupply;
import fun.wraq.process.func.rank.RankData;
import fun.wraq.process.system.reason.Reason;
import fun.wraq.process.system.mastery.MasteryAllocation;
import fun.wraq.process.system.mastery.MasteryClientData;
import fun.wraq.process.system.mastery.MasteryTree;
import fun.wraq.process.system.vp.VpDataHandler;
import fun.wraq.render.gui.equipbag.EquipBagScreen;
import fun.wraq.render.gui.equipbag.OpenEquipBagC2SPacket;
import fun.wraq.render.gui.skills.IdCardActions;
import fun.wraq.render.gui.skills.IdCardGui;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * AI-Generated, 2026-10-25
 * 原版物品栏 / Curios 界面的身份卡整合：
 * <ul>
 *     <li>隐藏原版合成配方书按钮；</li>
 *     <li>按 E 时拦截原版物品栏，改为打开自定义八槽装备界面；</li>
 *     <li>在上方/下方横放 8 个功能按钮，在右侧放置精通/每日补给，</li>
 *     <li>右侧保留精通五路径点数概览、精通入口、每日补给物品渲染与悬停查看。</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = Utils.MOD_ID, value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class InventoryUiTweaks {

    private static final int RECIPE_BUTTON_X = 104;
    /** 原版 height/2 - 22，对 166 高的容器等于 top + 61。 */
    private static final int RECIPE_BUTTON_Y = 61;
    private static final int RECIPE_BUTTON_WIDTH = 20;
    private static final int RECIPE_BUTTON_HEIGHT = 18;

    private static final int PANEL_WIDTH = 100;
    private static final int PANEL_HEIGHT = 166;
    private static final int BAR_WIDTH = 196;
    private static final int BAR_HEIGHT = 20;
    private static final int BAR_BORDER = 2;
    private static final int BUTTON_HEIGHT = 16;

    /** 新旧身份卡底色的中间值，避免过深或过白。 */
    private static final int CARD_BG = 0xF2A7E6FF;
    private static final int CARD_HEADER = 0xFFBBECFF;
    private static final int CARD_LINE = 0xFF6DB7F6;
    private static final int CARD_LAVENDER = 0xFFC0B8F3;
    private static final int CARD_TEXT = 0xFF143F66;

    private InventoryUiTweaks() {
    }

    /**
     * 按 E 时客户端会先尝试打开原版物品栏，这里取消并请求服务端打开八槽装备界面。
     * 创造模式的原版流程是：先创建 {@link InventoryScreen}，再在它的 {@code init()}
     * 中替换成 {@link CreativeModeInventoryScreen}。因此创造模式不能在这里取消，
     * 否则会停留在生存物品栏流程；让原版完成替换后，再由 {@link #onScreenInit} 附加身份卡。
     */
    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        Screen newScreen = event.getNewScreen();
        if (newScreen == null || newScreen instanceof CreativeModeInventoryScreen) {
            return;
        }
        if (newScreen instanceof InventoryScreen
                && (Minecraft.getInstance().player == null
                || !Minecraft.getInstance().player.isCreative())) {
            event.setCanceled(true);
            ModNetworking.sendToServer(new OpenEquipBagC2SPacket());
        }
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)) {
            return;
        }
        if (!isTargetScreen(screen)) {
            return;
        }
        if (!(screen instanceof CreativeModeInventoryScreen)) {
            int recipeX = screen.getGuiLeft() + RECIPE_BUTTON_X;
            int recipeY = screen.getGuiTop() + RECIPE_BUTTON_Y;
            for (GuiEventListener listener : screen.children()) {
                if (listener instanceof ImageButton button
                        && button.getWidth() == RECIPE_BUTTON_WIDTH
                        && button.getHeight() == RECIPE_BUTTON_HEIGHT
                        && button.getX() == recipeX
                        && button.getY() == recipeY) {
                    button.visible = false;
                    button.active = false;
                }
            }
        }
        addIdCardUi(screen, event);
        Minecraft mc = Minecraft.getInstance();
        if (screen instanceof EquipBagScreen && mc.player != null && mc.player.isCreative()) {
            int x = Math.max(screen.getGuiLeft() + screen.getXSize() + 4, (screen.width + BAR_WIDTH) / 2 + 4);
            int y = Math.max(2, screen.getGuiTop() - 20);
            if (x + 58 > screen.width || screen.getGuiTop() < 18) {
                x = 4;
                y = Math.max(2, screen.height - BUTTON_HEIGHT - 4);
            }
            addButton(event, x, y, 58, "创造物品栏", ChatFormatting.AQUA, button -> {
                var player = mc.player;
                if (player == null || !player.isCreative() || !screen.getMenu().getCarried().isEmpty()) return;
                player.closeContainer();
                mc.setScreen(new CreativeModeInventoryScreen(player, player.level().enabledFeatures(),
                        mc.options.operatorItemsTab().get()));
            });
        }
    }

    /**
     * 布局：
     * <pre>
     *             [研发采购][全球市场][VP商店][声望商店][本源计算][股市]     ← 上方横排
     *  ┌────────────────────┐   ┌──────────────┐
     *  │ 原版/Curios 物品栏  │   │ 身份卡       │
     *  │                    │   │ 精通五路径概览│
     *  │                    │   │ [精通]       │
     *  │                    │   │ 每日补给 [物] │
     *  │                    │   │ [领取补给]   │
     *  └────────────────────┘   └──────────────┘
     *             [图鉴][本源回廊][任务列表][组队副本][成就]        ← 下方横排
     * </pre>
     */
    private static void addIdCardUi(AbstractContainerScreen<?> screen, ScreenEvent.Init.Post event) {
        boolean creative = screen instanceof CreativeModeInventoryScreen;
        int panelY = Math.max(4, Math.min(screen.getGuiTop(), screen.height - PANEL_HEIGHT - 4));
        int panelX = findPanelX(screen);
        int barX = (screen.width - BAR_WIDTH) / 2;
        // 创造模式物品栏贴靠屏幕顶部，横排放到物品栏下方，避免遮住原有页签。
        int barTopY = creative
                ? screen.getGuiTop() + screen.getYSize() + 34
                : panelY - 24;
        int barBottomY = creative
                ? barTopY + BAR_HEIGHT + 4
                : panelY + PANEL_HEIGHT + 4;

        boolean fullLayoutFits = panelX >= 0
                && barX >= 4 && barX + BAR_WIDTH <= screen.width - 4
                && barTopY >= 4
                && barBottomY + BAR_HEIGHT <= screen.height - 4;
        if (!fullLayoutFits) {
            addFallbackButton(screen, event);
            return;
        }

        IdCardPanelWidget panel = new IdCardPanelWidget(panelX, panelY, PANEL_WIDTH, PANEL_HEIGHT);
        event.addListener(panel);
        event.addListener(new IdCardBarWidget(barX, barTopY, BAR_WIDTH, BAR_HEIGHT));
        event.addListener(new IdCardBarWidget(barX, barBottomY, BAR_WIDTH, BAR_HEIGHT));

        // 上方横排
        addBarButton(event, barX, barTopY, 6, 0, "研发采购",
                CustomStyle.styleOfWorld, b -> IdCardActions.openResearch());
        addBarButton(event, barX, barTopY, 6, 1, "全球市场",
                ChatFormatting.GOLD, b -> IdCardActions.openMarket());
        addBarButton(event, barX, barTopY, 6, 2, "VP商店",
                ChatFormatting.AQUA, b -> IdCardActions.openVpStore());
        addBarButton(event, barX, barTopY, 6, 3, "声望商店",
                ChatFormatting.YELLOW, b -> IdCardActions.openReputation());
        addBarButton(event, barX, barTopY, 6, 4, "本源计算",
                CustomStyle.styleOfWorld, b -> ComputeScreen.open());

        addBarButton(event, barX, barTopY, 6, 5, "股市",
                ChatFormatting.GREEN, b -> IdCardActions.openStock());

        // 右侧：精通 + 每日补给
        addButton(event, panelX + 4, panelY + 102, 92, "精通",
                CustomStyle.styleOfWorld, b -> IdCardActions.openMastery(screen));
        event.addListener(panel.claimButton);

        // 下方横排
        addBarButton(event, barX, barBottomY, 5, 0, "图鉴",
                CustomStyle.styleOfSunIsland, b -> IdCardActions.openIllustrate());
        addBarButton(event, barX, barBottomY, 5, 1, "本源回廊",
                CustomStyle.styleOfWorld, b -> IdCardActions.openTower());
        addBarButton(event, barX, barBottomY, 5, 2, "任务列表",
                CustomStyle.styleOfKaze, b -> IdCardActions.openMissions());
        addBarButton(event, barX, barBottomY, 5, 3, "组队副本",
                ChatFormatting.AQUA, b -> IdCardActions.openTeam());
        addBarButton(event, barX, barBottomY, 5, 4, "成就",
                CustomStyle.styleOfGold, b -> IdCardActions.openAchievements());

        // tooltip 最后加入，保证鼠标停在补给物品上时不会被按钮覆盖。
        event.addListener(new SupplyOrReasonTooltip(panelX, panelY + 119));
    }

    private static int findPanelX(AbstractContainerScreen<?> screen) {
        int rightX = screen.getGuiLeft() + screen.getXSize() + 4;
        // 右侧只剩 1px 也要保留；否则 640 宽、431 宽 Curios 下会误回退。
        if (rightX + PANEL_WIDTH <= screen.width) {
            return rightX;
        }
        int leftX = screen.getGuiLeft() - 4 - PANEL_WIDTH;
        if (leftX >= 4) {
            return leftX;
        }
        return -1;
    }

    private static void addBarButton(ScreenEvent.Init.Post event, int barX, int barY, int columns, int column,
                                     String label, Object style, Button.OnPress onPress) {
        // 按相邻分界点计算宽度，余数分摊到各按钮，两端紧贴边框内沿。
        int innerWidth = BAR_WIDTH - 2 * BAR_BORDER;
        int start = innerWidth * column / columns;
        int end = innerWidth * (column + 1) / columns;
        event.addListener(new Button(barX + BAR_BORDER + start, barY + BAR_BORDER, end - start,
                BUTTON_HEIGHT, Te.s(label, style), onPress, button -> button.get()) {
            @Override
            public void renderString(GuiGraphics g, Font font, int color) {
                float scale = Math.min(1f, (getWidth() - 4f) / font.width(getMessage()));
                g.pose().pushPose();
                g.pose().translate(getX() + getWidth() / 2f, getY() + getHeight() / 2f, 0);
                g.pose().scale(scale, scale, 1);
                g.drawCenteredString(font, getMessage(), 0, -4, color);
                g.pose().popPose();
            }
        });
    }

    private static void addButton(ScreenEvent.Init.Post event, int x, int y, int width,
                                  String label, Object style, Button.OnPress onPress) {
        event.addListener(Button.builder(Te.s(label, style), onPress)
                .pos(x, y).size(width, BUTTON_HEIGHT).build());
    }

    /** 极高 GUI Scale 下放不下完整布局：保留一个「身份卡」入口，打开旧界面。 */
    private static void addFallbackButton(AbstractContainerScreen<?> screen, ScreenEvent.Init.Post event) {
        addButton(event, Math.max(4, screen.width - 52), 40, 48, "股市",
                ChatFormatting.GREEN, b -> IdCardActions.openStock());
        addButton(event, Math.max(4, screen.width - 52), 22, 48, "本源计算",
                CustomStyle.styleOfWorld, b -> ComputeScreen.open());
        event.addListener(Button.builder(Te.s("身份卡", Style.EMPTY.withColor(CARD_TEXT)),
                        b -> Minecraft.getInstance().setScreen(new IdCardGui(true)))
                .pos(Math.max(4, screen.width - 52), 4)
                .size(48, 16).build());
    }

    private static ItemStack dailySupplyItem() {
        return DailySupply.getRewardItemMap()
                .getOrDefault(DailySupply.clientSupplyStatus, ItemStack.EMPTY);
    }

    /** 右侧身份卡面板，领取每日补给后原位展示理智。 */
    private static final class IdCardPanelWidget extends AbstractWidget {
        private static final int ROW_START = 18;
        private static final int ROW_STEP = 16;
        private final Button claimButton;

        private IdCardPanelWidget(int x, int y, int width, int height) {
            super(x, y, width, height, Component.empty());
            this.active = false;
            claimButton = Button.builder(Te.s("领取补给", ChatFormatting.GOLD), b -> {
                if (DailySupply.clientSupplyStatus >= 0) IdCardActions.claimSupply();
            }).pos(x + 24, y + 132).size(72, BUTTON_HEIGHT).build();
            claimButton.visible = DailySupply.clientSupplyStatus >= 0;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int x = getX();
            int y = getY();
            int right = x + getWidth();
            int bottom = y + getHeight();
            graphics.fill(x, y, right, bottom, CARD_BG);
            graphics.fill(x, y, right, y + 2, 0xFFFFFFFF);
            graphics.fill(x, bottom - 2, right, bottom, 0xFFFFFFFF);
            graphics.fill(x, y, x + 2, bottom, 0xFFFFFFFF);
            graphics.fill(right - 2, y, right, bottom, 0xFFFFFFFF);
            graphics.fill(x + 2, y + 2, right - 2, y + 14, CARD_HEADER);

            var font = Minecraft.getInstance().font;
            // 标题使用无样式文本，避免 CustomStyle.styleOfWorld 自带的亮色覆盖 CARD_TEXT。
            graphics.drawString(font, Component.literal("身份卡"),
                    x + 5, y + 4, CARD_TEXT, false);
            graphics.drawString(font, MasteryClientData.used() + "/" + MasteryClientData.total,
                    x + 68, y + 4, CARD_TEXT, false);

            for (int i = 0; i < MasteryTree.values().length; i++) {
                MasteryTree tree = MasteryTree.values()[i];
                int rowY = y + ROW_START + i * ROW_STEP;
                int color = tree.getNameColor();
                drawTriangle(graphics, x + 4, rowY + 2, color);
                graphics.drawString(font, tree.getDisplayName(), x + 12, rowY + 4, color, false);
                int points = MasteryAllocation.treeTotal(MasteryClientData.allocation[tree.ordinal()]);
                graphics.fill(x + 72, rowY + 1, x + 92, rowY + 14, CARD_LAVENDER);
                graphics.drawCenteredString(font, Component.literal(String.valueOf(points)),
                        x + 82, rowY + 4, 0xFF2F2F4F);
            }

            claimButton.visible = DailySupply.clientSupplyStatus >= 0;
            if (claimButton.visible) {
                graphics.drawString(font, Component.literal("每日补给"),
                        x + 4, y + 120, CARD_TEXT, false);
                ItemStack supply = dailySupplyItem();
                if (!supply.isEmpty()) {
                    graphics.renderItem(supply, x + 4, y + 132);
                    graphics.renderItemDecorations(font, supply, x + 4, y + 132);
                }
            } else {
                drawReason(graphics, x + 4, y + 122, getWidth() - 8);
            }

            int middle = x + getWidth() / 2;
            graphics.fill(x + 2, y + 150, right - 2, bottom - 2, CARD_HEADER);
            graphics.fill(middle, y + 152, middle + 1, bottom - 4, CARD_LINE);
            drawBalance(graphics, x + 4, y + 157, middle - x - 6, "VB", ClientUtils.VBNUM, 0xFF894500);
            drawBalance(graphics, middle + 2, y + 157, right - middle - 6, "VP", VpDataHandler.clientVpValue, 0xFF006078);
        }

        private static void drawReason(GuiGraphics graphics, int x, int y, int width) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            String rank = RankData.clientPlayerCurrentRankMap.getOrDefault(mc.player.getUUID(), "null");
            int limit = Reason.getReasonUpperLimitByRank(RankData.getRankSerial(rank));
            int current = Reason.clientReasonValue;
            String value = current + " / " + limit;
            graphics.drawString(mc.font, "理智", x, y, CARD_TEXT, false);
            graphics.drawString(mc.font, value, x + width - mc.font.width(value), y,
                    current > limit ? 0xFF6240A0 : CARD_TEXT, false);

            int filled = Math.round((width - 2) * Math.min(1F, Math.max(0, current) / (float) limit));
            graphics.fill(x, y + 13, x + width, y + 21, CARD_TEXT);
            graphics.fill(x + 1, y + 14, x + width - 1, y + 20, CARD_HEADER);
            if (filled > 0) {
                int end = x + 1 + filled;
                graphics.fill(x + 1, y + 14, end, y + 20, 0xFF098596);
                graphics.fill(x + 1, y + 14, end, y + 16, 0xFF4DE5DD);
            }
        }

        private static void drawBalance(GuiGraphics graphics, int x, int centerY, int width,
                                        String currency, double balance, int color) {
            var font = Minecraft.getInstance().font;
            String text = String.format(java.util.Locale.ROOT, "%s %.2f", currency, balance);
            int textWidth = font.width(text);
            float scale = Math.min(1F, (float) width / textWidth);
            graphics.pose().pushPose();
            graphics.pose().translate(x + (width - textWidth * scale) / 2F,
                    centerY - (font.lineHeight - 1) * scale / 2F, 0);
            graphics.pose().scale(scale, scale, 1F);
            graphics.drawString(font, text, 0, 0, color, false);
            graphics.pose().popPose();
        }

        private static void drawTriangle(GuiGraphics graphics, int x, int y, int color) {
            for (int i = 0; i < 5; i++) {
                int half = i <= 2 ? i : 4 - i;
                graphics.fill(x + i, y + 3 - half, x + i + 1, y + 4 + half, color);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
        }
    }

    /** 上下两条横排的底板。 */
    private static final class IdCardBarWidget extends AbstractWidget {
        private IdCardBarWidget(int x, int y, int width, int height) {
            super(x, y, width, height, Component.empty());
            this.active = false;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int x = getX();
            int y = getY();
            int right = x + getWidth();
            int bottom = y + getHeight();
            graphics.fill(x, y, right, bottom, CARD_BG);
            graphics.fill(x, y, right, y + BAR_BORDER, CARD_LINE);
            graphics.fill(x, bottom - BAR_BORDER, right, bottom, CARD_LINE);
            graphics.fill(x, y, x + BAR_BORDER, bottom, CARD_LINE);
            graphics.fill(right - BAR_BORDER, y, right, bottom, CARD_LINE);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
        }
    }

    /** 补给物品与领取后的理智区域共用最后一层提示。 */
    private static final class SupplyOrReasonTooltip extends AbstractWidget {
        private SupplyOrReasonTooltip(int x, int y) {
            super(x, y, PANEL_WIDTH, 31, Component.empty());
            this.active = false;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            if (mouseX < getX() || mouseX >= getX() + getWidth()
                    || mouseY < getY() || mouseY >= getY() + getHeight()) {
                return;
            }
            if (DailySupply.clientSupplyStatus < 0) {
                graphics.renderComponentTooltip(Minecraft.getInstance().font, java.util.List.of(
                        Te.s("理智", CustomStyle.styleOfFlexible, "（服务器时间）", ChatFormatting.GRAY),
                        Te.s("下次补充  ", Reason.clientNextRecovery, ChatFormatting.AQUA),
                        Te.s("下次重置  ", Reason.clientNextReset, ChatFormatting.GOLD)
                ), mouseX, mouseY);
                return;
            }
            int itemX = getX() + 4, itemY = getY() + 13;
            if (mouseX < itemX || mouseX >= itemX + 16 || mouseY < itemY || mouseY >= itemY + 16) return;
            ItemStack supply = dailySupplyItem();
            if (!supply.isEmpty()) {
                graphics.renderTooltip(Minecraft.getInstance().font, supply, mouseX, mouseY);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
        }
    }

    /**
     * 只处理原版物品栏、自定义八槽装备界面与 Curios 的两个界面；Curios 界面按类名匹配，
     * 避免直接依赖其客户端实现。
     */
    public static boolean isTargetScreen(AbstractContainerScreen<?> screen) {
        if (screen instanceof InventoryScreen
                || screen instanceof CreativeModeInventoryScreen
                || screen instanceof EquipBagScreen) {
            return true;
        }
        String name = screen.getClass().getName();
        return name.equals("top.theillusivec4.curios.client.gui.CuriosScreen")
                || name.equals("top.theillusivec4.curios.client.gui.CuriosScreenV2");
    }
}
