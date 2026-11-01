package fun.wraq.process.system.vp;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.wraq.common.fast.Te;
import fun.wraq.common.attribute.BasicAttributeDescription;
import fun.wraq.common.util.ClientUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.networking.ModNetworking;
import fun.wraq.process.func.plan.PlanPlayer;
import fun.wraq.process.func.plan.SimpleTierPaper;
import fun.wraq.process.func.plan.SupplyBox;
import fun.wraq.process.system.lottery.NewLotteries;
import fun.wraq.process.func.rank.RankData;
import fun.wraq.process.system.vp.networking.VpStoreBuyC2SPacket;
import fun.wraq.render.gui.WraqScreen;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;

@OnlyIn(Dist.CLIENT)
public class VpStoreScreen extends WraqScreen {
    ResourceLocation GUI_TEXTURE = new ResourceLocation(Utils.MOD_ID, "textures/gui/vp_store.png");
    public static final Minecraft mc = Minecraft.getInstance();
    private static final Font fontRenderer = mc.font;
    private int page = 0;
    private List<SupplyReward> supplyPanelRewards;
    private Component supplyPanelTitle;
    private record SupplyReward(ItemStack stack, double rate) {}

    public VpStoreScreen() {
        super(Component.translatable("menu.reputation_store0"));
    }

    protected void init() {
        this.createMenu();
    }

    private void createMenu() {

        this.addRenderableWidget(Button.builder(Component.translatable("←"), (p_280814_) -> {
            if (page > 0) page--;
        }).pos(this.width / 2 - 39 + 5, this.height / 2 - 20 + 97).size(20, 20).build());

        this.addRenderableWidget(Button.builder(Component.translatable("→"), (p_280814_) -> {
            if (page < (fun.wraq.process.system.vp.VpStore.priceMap.size() - 1) / 10) page++;
        }).pos(this.width / 2 + 20 - 4, this.height / 2 - 20 + 97).size(20, 20).build());

        this.addRenderableWidget(Button.builder(Component.translatable("x"), (p_280814_) -> {
            this.minecraft.setScreen(null);
            this.minecraft.mouseHandler.grabMouse();
        }).pos(this.width / 2 + 136, this.height / 2 - 98).size(12, 12).build());

        for (int i = 0; i < 5; i++) {
            int finalI = i;
            this.addRenderableWidget(Button.builder(Component.translatable("购买"), (p_280814_) -> {
                if (page * 10 + finalI < VpStore.priceMap.size()) {
                    ModNetworking.sendToServer(new VpStoreBuyC2SPacket(VpStore.getGoodsList().get(page * 10 + finalI).getDefaultInstance()));
                }
            }).pos(this.width / 2 - 35, this.height / 2 - 83 + 32 * i).size(32, 16).build());
        }

        for (int i = 0; i < 5; i++) {
            int finalI = i;
            this.addRenderableWidget(Button.builder(Component.translatable("购买"), (p_280814_) -> {
                if (page * 10 + 5 + finalI < VpStore.priceMap.size())
                    ModNetworking.sendToServer(new VpStoreBuyC2SPacket(VpStore.getGoodsList().get(page * 10 + 5 + finalI).getDefaultInstance()));
            }).pos(this.width / 2 - 35 + 140, this.height / 2 - 83 + 32 * i).size(32, 16).build());
        }
    }

    public void tick() {
        super.tick();
    }

    public void render(GuiGraphics graphics, int x, int y, float v) {
        GuiGraphics guiGraphics = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
        this.renderBackground(guiGraphics);
        if (supplyPanelRewards != null) {
            renderSupplyPanel(guiGraphics, x, y);
            return;
        }
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShaderTexture(0, GUI_TEXTURE);
        int textureWidth = 300;
        int textureHeight = 200;
        guiGraphics.blit(GUI_TEXTURE, this.width / 2 - 150, this.height / 2 - 100, 0, 0,
                300, 200, textureWidth, textureHeight);
        int yOffset = 0;
        int xOffset = -16;
        guiGraphics.drawString(fontRenderer, Te.s("点击补给包图标可以查看物品详情", ChatFormatting.AQUA),
                this.width / 2 - 146, this.height / 2 - 110, 0);
        for (int i = 0; i < 5; i++) {
            if (page * 10 + i < fun.wraq.process.system.vp.VpStore.getGoodsList().size()) {
                ItemStack itemStack = fun.wraq.process.system.vp.VpStore.getGoodsList().get(page * 10 + i).getDefaultInstance();
                Item item = itemStack.getItem();

                guiGraphics.renderItem(itemStack, this.width / 2 - 100 - 17 + xOffset, this.height / 2 - 83 + 32 * i);

                if (fun.wraq.process.system.vp.VpStore.getCountMap().getOrDefault(item, 1) > 1) {
                    guiGraphics.drawCenteredString(font, Component.literal("" + fun.wraq.process.system.vp.VpStore.getCountMap().getOrDefault(item, 1)).withStyle(ChatFormatting.WHITE),
                            this.width / 2 - 100 - 17 + xOffset + 20, this.height / 2 - 83 + 32 * i, 0);
                }

                guiGraphics.drawCenteredString(font, itemStack.getDisplayName(), this.width / 2 - 74, this.height / 2 - 86 + 32 * i, 0);

                Component component = Component.literal(fun.wraq.process.system.vp.VpStore.getPriceMap().get(
                        itemStack.getItem()) + " vp").withStyle(ChatFormatting.WHITE);
                if (fun.wraq.process.system.vp.VpStore.getWorldSoul5Price().containsKey(item)) {
                    component = Component.literal(fun.wraq.process.system.vp.VpStore.getPriceMap().get(itemStack.getItem()) + " vp").withStyle(ChatFormatting.WHITE).
                            append(Component.literal(" 或 ").withStyle(ChatFormatting.WHITE)).
                            append(Component.literal(fun.wraq.process.system.vp.VpStore.getWorldSoul5Price().get(item) + "*").withStyle(ChatFormatting.WHITE)).
                            append(Component.literal("聚星").withStyle(CustomStyle.styleOfWorld));
                }
                guiGraphics.drawCenteredString(font, component, this.width / 2 - 74, this.height / 2 - 71 + 32 * i, 0);

                if (x > this.width / 2 - 100 - 17 + xOffset && x < this.width / 2 - 100 - 17 + 16 + xOffset
                        && y > this.height / 2 - 83 + 32 * i && y < this.height / 2 - 83 + 32 * i + 16) {
                    guiGraphics.renderTooltip(font, itemStack, x, y);
                }
            }
        }

        for (int i = 0; i < 5; i++) {
            if (page * 10 + 5 + i < fun.wraq.process.system.vp.VpStore.getGoodsList().size()) {
                ItemStack itemStack = fun.wraq.process.system.vp.VpStore.getGoodsList().get(page * 10 + 5 + i).getDefaultInstance();
                Item item = itemStack.getItem();

                guiGraphics.renderItem(itemStack,
                        this.width / 2 - 100 - 13 + 140 + xOffset, this.height / 2 - 83 + 32 * i);

                if (fun.wraq.process.system.vp.VpStore.getCountMap().getOrDefault(item, 1) > 1) {
                    guiGraphics.drawCenteredString(font, Component.literal("" + fun.wraq.process.system.vp.VpStore.getCountMap().getOrDefault(item, 1)).withStyle(ChatFormatting.WHITE),
                            this.width / 2 - 100 - 17 + xOffset + 20 + 140, this.height / 2 - 83 + 32 * i + 12, 0);
                }

                guiGraphics.drawCenteredString(font, itemStack.getDisplayName(),
                        this.width / 2 - 74 + 140, this.height / 2 - 86 + 32 * i, 0);

                Component component = Component.literal(fun.wraq.process.system.vp.VpStore.getPriceMap().get(
                        itemStack.getItem()) + " vp").withStyle(ChatFormatting.WHITE);
                if (fun.wraq.process.system.vp.VpStore.getWorldSoul5Price().containsKey(item)) {
                    component = Component.literal(fun.wraq.process.system.vp.VpStore.getPriceMap().get(itemStack.getItem()) + " vp").withStyle(ChatFormatting.WHITE).
                            append(Component.literal(" 或 ").withStyle(ChatFormatting.WHITE)).
                            append(Component.literal(VpStore.getWorldSoul5Price().get(item) + "*").withStyle(ChatFormatting.WHITE)).
                            append(Component.literal("聚星").withStyle(CustomStyle.styleOfWorld));
                }
                guiGraphics.drawCenteredString(font, component, this.width / 2 - 74 + 144, this.height / 2 - 71 + 32 * i, 0);

                if (x > this.width / 2 - 100 - 13 + 140 + xOffset && x < this.width / 2 - 100 - 13 + 16 + 140 + xOffset
                        && y > this.height / 2 - 83 + 32 * i && y < this.height / 2 - 83 + 32 * i + 16) {
                    guiGraphics.renderTooltip(font, itemStack, x, y);
                }
            }
        }
        guiGraphics.drawCenteredString(fontRenderer, Component.literal("当前vp: ").withStyle(ChatFormatting.LIGHT_PURPLE), this.width / 2 + 80, this.height / 2 + 86, 0);
        guiGraphics.drawCenteredString(fontRenderer, Component.literal("" + VpDataHandler.clientVpValue).withStyle(ChatFormatting.WHITE), this.width / 2 + 128, this.height / 2 + 86, 0);

        guiGraphics.drawCenteredString(fontRenderer, Component.literal("" + (page + 1)).withStyle(ChatFormatting.WHITE), this.width / 2, this.height / 2 - 20 + 105, 0);

        if (PlanPlayer.clientPlanTier > 0 && !(x > this.width / 2 - 150 && x < this.width / 2)) {
            List<Component> components = new ArrayList<>();
            components.add(SimpleTierPaper.getTierTitle(PlanPlayer.clientPlanTier));
            components.addAll(SimpleTierPaper.getTierDescription(PlanPlayer.clientPlanTier));

            if (PlanPlayer.clientPlanLeftDate <= 0
                    || RankData.clientPlayerCurrentRankMap.containsKey(ClientUtils.clientPlayer.getUUID())
                    && RankData.getRankSerial(RankData.clientPlayerCurrentRankMap
                    .get(ClientUtils.clientPlayer.getUUID())) > RankData.getRankSerial("15B")) {
                if (RankData.clientPlayerCurrentRankMap.containsKey(ClientUtils.clientPlayer.getUUID())) {
                    String rank = RankData.clientPlayerCurrentRankMap.get(ClientUtils.clientPlayer.getUUID());
                    components.add(Te.s("作为 ", CustomStyle.styleOfWorld, RankData.getRankName(rank), " ",
                            rank, RankData.rankStyleMap.get(rank), " 的职权.", CustomStyle.styleOfWorld));
                }
            } else {
                components.add(Component.literal("计划还剩余: ").withStyle(ChatFormatting.WHITE).
                        append(Component.literal(PlanPlayer.clientPlanLeftDate + "天").withStyle(CustomStyle.styleOfWorld)));
            }
            guiGraphics.renderComponentTooltip(fontRenderer, components, 0, (int) (this.height / 2 / 1.5));
        }
        super.render(graphics, x, y, v);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (supplyPanelRewards != null) {
            supplyPanelRewards = null;
            supplyPanelTitle = null;
            return true;
        }
        if (button == 0) {
            List<Item> goods = VpStore.getGoodsList();
            for (int i = 0; i < 10; i++) {
                int index = page * 10 + i;
                if (index >= goods.size()) {
                    break;
                }
                if (isHover(mouseX, mouseY, goodsIconX(index), goodsIconY(index), 16, 16)) {
                    ItemStack stack = goods.get(index).getDefaultInstance();
                    List<SupplyReward> rewards = null;
                    if (stack.getItem() instanceof SupplyBox supplyBox) {
                        rewards = supplyBox.getSupplyItems().stream()
                                .map(item -> new SupplyReward(item, 1.0)).toList();
                    } else if (stack.getItem() instanceof NewLotteries lottery) {
                        rewards = lotteryRewards(lottery);
                    }
                    if (rewards != null) {
                        supplyPanelRewards = new ArrayList<>(rewards);
                        supplyPanelTitle = Te.s("补给包奖励 · ", stack.getDisplayName());
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static List<SupplyReward> lotteryRewards(NewLotteries lottery) {
        List<NewLotteries.Loot> loots = lottery.getLoots();
        List<SupplyReward> rewards = new ArrayList<>();
        double frontRate = 0;
        for (int i = 0; i < loots.size(); i++) {
            NewLotteries.Loot loot = loots.get(i);
            double rate = i == loots.size() - 1 ? 1 - frontRate : loot.rate();
            frontRate += loot.rate();
            rewards.add(new SupplyReward(loot.itemStack(), rate));
        }
        return rewards;
    }

    private int goodsIconX(int index) {
        int column = index % 10;
        return column < 5 ? this.width / 2 - 133 : this.width / 2 + 11;
    }

    private int goodsIconY(int index) {
        return this.height / 2 - 83 + 32 * (index % 5);
    }

    private void renderSupplyPanel(GuiGraphics graphics, int mouseX, int mouseY) {
        List<SupplyReward> rewards = supplyPanelRewards;
        int columns = Math.min(5, Math.max(1, rewards.size()));
        int rows = Math.max(1, (rewards.size() + columns - 1) / columns);
        int spacing = 34;
        int panelWidth = Math.max(190, columns * spacing + 20);
        int panelHeight = 46 + rows * 36 + 14;
        int left = this.width / 2 - panelWidth / 2;
        int top = this.height / 2 - panelHeight / 2;

        graphics.fillGradient(left, top, left + panelWidth, top + panelHeight,
                0xE8F6FAFD, 0xF7FFFFFF);
        drawBorder(graphics, left, top, left + panelWidth, top + panelHeight, 0xFF2E9BD6);
        graphics.flush();

        graphics.drawCenteredString(fontRenderer, supplyPanelTitle,
                this.width / 2, top + 8, 0xFF1E2D44);
        graphics.drawCenteredString(fontRenderer, Component.literal("点击任意位置关闭"),
                this.width / 2, top + panelHeight - 12, 0xFF5A6B80);

        ItemStack hovered = null;
        for (int i = 0; i < rewards.size(); i++) {
            int column = i % columns;
            int row = i / columns;
            int itemX = left + 12 + column * spacing;
            int itemY = top + 25 + row * 36;
            SupplyReward reward = rewards.get(i);
            ItemStack stack = reward.stack();

            graphics.fill(itemX - 2, itemY - 2, itemX + 18, itemY + 18, 0xFF8C8C8C);
            drawBorder(graphics, itemX - 2, itemY - 2, itemX + 18, itemY + 18, 0xFF5A5A5A);
            graphics.renderItem(stack, itemX, itemY);
            graphics.renderItemDecorations(fontRenderer, stack, itemX, itemY);

            // 概率来自 NewLotteries.Loot rate，显示方式与怪物掉落物一致。
            double rate = reward.rate();
            ChatFormatting color = dropRateColor(rate);
            graphics.pose().pushPose();
            graphics.pose().translate(itemX + 8, itemY + 20, 0);
            graphics.pose().scale(0.75f, 0.75f, 1.0f);
            graphics.drawCenteredString(fontRenderer,
                    BasicAttributeDescription.getDecimal(rate * 100, 3) + "%",
                    0, 0, color.getColor() == null ? 0xFFFFFFFF : color.getColor());
            graphics.pose().popPose();

            if (isHover(mouseX, mouseY, itemX, itemY, 16, 16)) {
                hovered = stack;
            }
        }
        if (hovered != null) {
            graphics.flush();
            graphics.renderTooltip(fontRenderer, hovered, mouseX, mouseY);
        }
    }

    private static void drawBorder(GuiGraphics graphics, int left, int top, int right, int bottom, int color) {
        graphics.fill(left, top, right, top + 1, color);
        graphics.fill(left, bottom - 1, right, bottom, color);
        graphics.fill(left, top, left + 1, bottom, color);
        graphics.fill(right - 1, top, right, bottom, color);
    }

    private static boolean isHover(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private static ChatFormatting dropRateColor(double rate) {
        double percent = rate * 100;
        if (percent < 1) return ChatFormatting.RED;
        if (percent < 5) return ChatFormatting.GOLD;
        if (percent < 10) return ChatFormatting.AQUA;
        return ChatFormatting.WHITE;
    }
}
