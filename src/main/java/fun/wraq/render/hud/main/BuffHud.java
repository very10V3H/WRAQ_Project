package fun.wraq.render.hud.main;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.wraq.common.Compute;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ClientUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.common.util.struct.HudIcon;
import fun.wraq.common.util.struct.SkillImage;
import fun.wraq.events.mob.instance.instances.tower.ManaTowerData;
import fun.wraq.process.system.endlessinstance.DailyEndlessInstance;
import fun.wraq.process.system.randomevent.impl.special.SpringMobEvent;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.Comparator;
import java.util.List;

public class BuffHud {
    private static final ResourceLocation SakuraDemon = new ResourceLocation(Utils.MOD_ID,
            "textures/item/sakurasword.png");
    private static final ResourceLocation ZeusSword = new ResourceLocation(Utils.MOD_ID,
            "textures/item/zeus_sword.png");

    public static final Minecraft mc = Minecraft.getInstance();
    private static final Font fontRenderer = mc.font;
    public static final IGuiOverlay HUD_ATTRIBUTE = ((gui, poseStack, partialTick, width, height) -> {

        int x = width / 2;
        int y = height;

        GuiGraphics guiGraphics = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        if (ClientUtils.elementEffects != null) {
            if (ClientUtils.elementEffects.level != 0) {
                guiGraphics.blit(new ResourceLocation(Utils.MOD_ID, "textures/item/" + ClientUtils.elementEffects.itemStack.getItem().toString() + ".png"), x + 79, height - 60, 0, 0, 16, 16, 16, 16);
                guiGraphics.drawCenteredString(fontRenderer, Component.literal("" + ClientUtils.elementEffects.level).withStyle(ChatFormatting.WHITE), x + 11 + 79, height - 52, 10);
            }
        }

        int count = 0;
        int XXOffset = 95;
        MasteryHud.Offset offset = MasteryHud.render(guiGraphics, x + XXOffset, y - 60, width - x - XXOffset);
        XXOffset += offset.x();
        y += offset.y();

        for (int i = 1; i <= 15; i++) {
            if (ClientUtils.Rune_Image[i] != null) {
                SkillImage skillImage = ClientUtils.Rune_Image[i];
                if (skillImage.getTickTime() > 0) {
                    guiGraphics.blit(ClientUtils.RuneResourceLocation[i], x + XXOffset + count * 15, y - 60, 0, 0, 16, 16, 16, 16);
                    int Time = 12 - (int) (skillImage.getTickTime() * 12.0f / skillImage.getMaxTime());
                    guiGraphics.blit(ClientUtils.CdResourceLocation[Time], x + XXOffset + count * 15, y - 60, 0, 0, 16, 16, 16, 16);
                    count++;
                }
            }
        }

        if (mc.player.getItemInHand(InteractionHand.MAIN_HAND).is(ModItems.SAKURA_SWORD.get()) && ClientUtils.ChargedCountsSakuraDemonSword > 0) {
            guiGraphics.blit(SakuraDemon, x + XXOffset + count * 15, y - 60, 0, 0, 16, 16, 16, 16);
            guiGraphics.drawCenteredString(fontRenderer, Component.literal("" + (int) ClientUtils.ChargedCountsSakuraDemonSword).withStyle(ChatFormatting.WHITE), x + XXOffset + count * 15 + 10, y - 52, 0);
            count++;
        }

        for (int i = 1; i <= 15; i++) {
            if (ClientUtils.Demon_Image[i] != null) {
                SkillImage skillImage = ClientUtils.Demon_Image[i];
                if (skillImage.getTickTime() > 0) {
                    if (i == 1) guiGraphics.blit(SakuraDemon, x + XXOffset + count * 15, y - 60, 0, 0, 16, 16, 16, 16);
                    if (i == 2) guiGraphics.blit(ZeusSword, x + XXOffset + count * 15, y - 60, 0, 0, 16, 16, 16, 16);
                    if (skillImage.getNum() > 0)
                        guiGraphics.drawCenteredString(fontRenderer, Component.literal("" + skillImage.getNum()).withStyle(ChatFormatting.WHITE), x + XXOffset + count * 15 + 10, y - 52, 0);
                    int Time = (int) (skillImage.getTickTime() * 12.0f / skillImage.getMaxTime());
                    guiGraphics.blit(ClientUtils.CdResourceLocation[Time], x + XXOffset + count * 15, y - 60, 0, 0, 16, 16, 16, 16);
                    count++;
                }
            }
        }

        ClientUtils.effectTimeLasts.sort(new Comparator<HudIcon>() {
            @Override
            public int compare(HudIcon o1, HudIcon o2) {
                if (o1.lastTick != o2.lastTick) {
                    return o1.lastTick - o2.lastTick;
                } else {
                    return o1.url.compareTo(o2.url);
                }
            }
        });

        int rowWidth = Math.max(1, (width - x - XXOffset) / 16);
        int buffColumns = Math.max(1, Math.min(6, rowWidth - count));
        int yOffset = 0;

        for (int i = 0; i < ClientUtils.effectTimeLasts.size(); i++) {
            HudIcon hudIcon = ClientUtils.effectTimeLasts.get(i);
            int xOffset0 = i / buffColumns * (-16 * buffColumns);
            int yOffset0 = i / buffColumns * -16;
            guiGraphics.blit(new ResourceLocation(Utils.MOD_ID, "textures/" + hudIcon.url + ".png"),
                    x + XXOffset + xOffset0 + count * 16, y - 60 + yOffset + yOffset0,
                    0, 0, 16, 16, 16, 16);
            if (hudIcon.url.equals("item/" + ModItems.QUARTZ_SWORD.get())) {
                int left = x + XXOffset + xOffset0 + count * 16;
                int top = y - 60 + yOffset + yOffset0;
                int color = hudIcon.level == 100 ? 0xFFFFDD55 : 0xFF55FFFF;
                guiGraphics.fill(left, top + 14, left + 16, top + 16, 0xCC101622);
                int fill = 16 * hudIcon.level / 100;
                if (fill > 0) guiGraphics.fill(left, top + 14, left + fill, top + 16, color);
                guiGraphics.pose().pushPose();
                guiGraphics.pose().translate(left + 8, top + 8, 0);
                guiGraphics.pose().scale(0.625f, 0.625f, 1);
                guiGraphics.drawCenteredString(fontRenderer, hudIcon.level + "%", 0, 0, color);
                guiGraphics.pose().popPose();
                count++;
                continue;
            }
            int Time = (int) Math.ceil(hudIcon.lastTick * 12.0f / hudIcon.maxTick);
            if (hudIcon.forever) Time = 12;
            guiGraphics.blit(ClientUtils.CdResourceLocation[Time],
                    x + XXOffset + xOffset0 + count * 16, y - 60 + yOffset + yOffset0,
                    0, 0, 16, 16, 16, 16);
            if (hudIcon.level > 0) {
                guiGraphics.drawCenteredString(fontRenderer,
                        Te.s(Compute.getSimplifiedNumberDescription(hudIcon.level)),
                        x + XXOffset + xOffset0 + count * 16 + 11, y - 52 + yOffset + yOffset0, 10);
            }
            if (hudIcon.lastTick > 0 && hudIcon.level == 0 && !hudIcon.forever) {
                guiGraphics.drawCenteredString(fontRenderer,
                        Component.literal(hudIcon.lastTick >= 20 ? String.format("%.0f", hudIcon.lastTick / 20d)
                                : String.format("%.1f", hudIcon.lastTick / 20d)).withStyle(ChatFormatting.WHITE),
                        x + XXOffset + xOffset0 + count * 16 + 11, y - 52 + yOffset + yOffset0, 10);
            }
            count++;
        }
        if (ClientUtils.effectTimeLasts.size() > buffColumns) {
            count -= (ClientUtils.effectTimeLasts.size() - buffColumns);
        }
        count++;
        int nextRow = -16 * Math.max(1, (ClientUtils.effectTimeLasts.size() + buffColumns - 1) / buffColumns);

        for (HudIcon hudIcon : ClientUtils.coolDownTimes) {
            if (count >= rowWidth) {
                count = 0;
                yOffset = nextRow;
                nextRow -= 16;
            }
            guiGraphics.blit(new ResourceLocation(Utils.MOD_ID, "textures/" + hudIcon.url + ".png"),
                    x + XXOffset + count * 16, y - 60 + yOffset, 0, 0, 16, 16, 16, 16);
            int Time = (int) (12 - hudIcon.lastTick * 12.0f / hudIcon.maxTick);
            guiGraphics.blit(ClientUtils.CdResourceLocation[Time],
                    x + XXOffset + count * 16, y - 60 + yOffset, 0, 0, 16, 16, 16, 16);
            if (hudIcon.lastTick > 0) guiGraphics.drawCenteredString(fontRenderer,
                    Component.literal(hudIcon.lastTick >= 20 ? String.format("%.0f", hudIcon.lastTick / 20d) : String.format("%.1f", hudIcon.lastTick / 20d)).withStyle(ChatFormatting.WHITE),
                    x + XXOffset + count * 16 + 11, y - 52 + yOffset, 10);
            count++;
        }

        count++;

        for (HudIcon hudIcon : ClientUtils.debuffTimes) {
            if (count >= rowWidth) {
                count = 0;
                yOffset = nextRow;
                nextRow -= 16;
            }
            guiGraphics.blit(new ResourceLocation(Utils.MOD_ID, "textures/" + hudIcon.url + ".png"),
                    x + XXOffset + count * 16, y - 60 + yOffset, 0, 0,
                    16, 16, 16, 16);
            int Time = (int) (12 - hudIcon.lastTick * 12.0f / hudIcon.maxTick);
            if (hudIcon.forever) Time = 12;
            guiGraphics.blit(ClientUtils.dCdResourceLocation[Time],
                    x + XXOffset + count * 16, y - 60 + yOffset, 0, 0,
                    16, 16, 16, 16);
            if (hudIcon.level > 0) {
                guiGraphics.drawCenteredString(fontRenderer,
                        Te.s(Compute.getSimplifiedNumberDescription(hudIcon.level)),
                        x + XXOffset + count * 16 + 11, y - 52 + yOffset, 10);
            }
            if (hudIcon.lastTick > 0 && hudIcon.level == 0 && !hudIcon.forever) {
                guiGraphics.drawCenteredString(fontRenderer,
                        Component.literal(hudIcon.lastTick >= 20 ? String.format("%.0f", hudIcon.lastTick / 20d)
                                : String.format("%.1f", hudIcon.lastTick / 20d)).withStyle(ChatFormatting.WHITE),
                        x + XXOffset + count * 16 + 11, y - 52 + yOffset, 10);
            }
            count++;
        }

        count++;

        if (DailyEndlessInstance.clientKillCount > 0 && DailyEndlessInstance.clientLastTick > 0) {
            List<Style> styleList = List.of(CustomStyle.styleOfPlain, CustomStyle.styleOfForest,
                    CustomStyle.styleOfLake, CustomStyle.styleOfVolcano, CustomStyle.styleOfPower);
            guiGraphics.drawCenteredString(fontRenderer, Component.literal(DailyEndlessInstance.clientKillCount
                                    + "!".repeat(DailyEndlessInstance.clientKillCount % 10))
                            .withStyle(styleList.get(Math.min(4, DailyEndlessInstance.clientKillCount / 50))),
                    width / 2 + 16, height / 2 - 16, 0);
        }

        if (SpringMobEvent.clientDamage > 0 && SpringMobEvent.clientDamageDisplayExpiredTick > ClientUtils.serverTick) {
            guiGraphics.drawCenteredString(fontRenderer,
                    Te.s(SpringMobEvent.getLuckyNumberDamageFormatString(SpringMobEvent.clientDamage,
                            SpringMobEvent.clientLuckyNumber)),
                    width / 2 + 16, height / 2 - 16, 0);
        }

        if (ManaTowerData.clientStartTick > 0 && ManaTowerData.clientExpiredTick > ClientUtils.serverTick) {
            guiGraphics.drawString(fontRenderer,
                    ManaTowerData.getRecordTickDescription(ClientUtils.serverTick - ManaTowerData.clientStartTick),
                    width / 2 - 310, height - 24, 0);
        }
    });
}
