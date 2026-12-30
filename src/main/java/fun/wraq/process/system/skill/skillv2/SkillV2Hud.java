package fun.wraq.process.system.skill.skillv2;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.wraq.common.fast.Te;
import fun.wraq.common.util.ClientUtils;
import fun.wraq.process.system.skill.skillv2.sword.SwordNewSkillBase1_0;
import fun.wraq.render.hud.Mana;
import fun.wraq.render.hud.main.QuickUseHud;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.List;

public class SkillV2Hud {
    public static final Minecraft mc = Minecraft.getInstance();
    private static final Font font = mc.font;
    public static final IGuiOverlay SKILL_V2_HUD = ((gui, poseStack, partialTick, width, height) -> {

        if (ClientUtils.isInBattle || SkillV2.clientLastReleaseTick + 100 > ClientUtils.serverTick) {
            int y = height / 2;

            int xOffset = 2;
            int yOffset = -110;
            int yDifference = 32;
            GuiGraphics guiGraphics = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

            int professionType = SkillV2.clientProfessionType;
            List<SkillV2> skillV2List = SkillV2.getSkillV2ListByProfession(professionType);
            for (int i = 0; i < 5; i++) {
                int skillType = i;
                int serial = SkillV2.clientCurrentSkillSerial.get(skillType);
                List<SkillV2> typeSkillV2List = skillV2List
                        .stream().filter(skillV2 -> skillV2.skillType == skillType).toList();
                SkillV2 skillV2 = typeSkillV2List.get(serial);

                int left = SkillV2.clientLeftCooldownTick.getOrDefault(skillType, 0);
                boolean unavailable = left > 0 || skillV2.manaCost > Mana.getCurrentMana();
                Style keyStyle = unavailable ? CustomStyle.styleOfStone : CustomStyle.styleOfWorld;
                ResourceLocation skillTexture = unavailable ? skillV2.getTexture0() : skillV2.getTexture1();
                int iconY = y + yOffset + i * yDifference;
                drawFrame(guiGraphics, xOffset, iconY, left > 0);
                guiGraphics.blit(skillTexture, xOffset, iconY, 0, 0, 24, 24, 24, 24);
                if (left > 0) {
                    int total = SkillV2.clientOriginCooldownTick.getOrDefault(skillType, 0);
                    drawCooldown(guiGraphics, xOffset, iconY, left, total, skillV2 instanceof SwordNewSkillBase1_0);
                }

                if (!(skillV2 instanceof SkillV2PassiveSkill)) {
                    guiGraphics.drawCenteredString(font, Te.s(QuickUseHud.getKeyName(i - 1), keyStyle),
                            xOffset + 24, iconY + 20, 0);
                }
            }
            guiGraphics.drawString(font,
                    Te.s("[" + QuickUseHud.getKeyName(6) + "]配置"),
                    xOffset, y + yOffset + 5 * yDifference + 4, 0);

/*            List<Integer> skillLevelList;
            switch (professionType) {
                default -> skillLevelList = SkillV2.clientSwordSkillLevel;
                case 1 -> skillLevelList = SkillV2.clientBowSkillLevel;
                case 2 -> skillLevelList = SkillV2.clientManaSkillLevel;
            }
            int skillIndex = skillV2List.indexOf(skillV2);
            if (skillIndex < skillLevelList.size()) {
                int skillLevel = skillLevelList.get(skillIndex);
                guiGraphics.drawCenteredString(font, Te.s(String.valueOf(skillLevel)), xOffset,
                        y + yOffset + i * yDifference + 24, 0);
            }*/
        }
    });

    private static void drawFrame(GuiGraphics graphics, int x, int y, boolean cooling) {
        int top = cooling ? 0xFF9DAFC5 : 0xFFB8EFFF;
        int bottom = cooling ? 0xFF455368 : 0xFF4578BD;
        // 外框四角内收一像素，内沿将浅色图标与高光隔开。
        graphics.fillGradient(x - 2, y - 1, x + 26, y + 25, top, bottom);
        graphics.fill(x - 1, y - 2, x + 25, y - 1, top);
        graphics.fill(x - 1, y + 25, x + 25, y + 26, bottom);
        graphics.fillGradient(x - 1, y - 1, x + 25, y + 25, 0xFF476789, 0xFF182C47);
    }

    private static void drawCooldown(GuiGraphics graphics, int x, int y, int left, int total, boolean showTenths) {
        if (total > 0) {
            int height = (int) Math.ceil(24.0 * Math.min(left, total) / total);
            graphics.fill(x, y + 24 - height, x + 24, y + 24, 0x8208172C);
        }
        // 向上取整，避免技能尚未就绪时显示 0。
        int tenths = (left + 1) / 2;
        String time = showTenths || left <= 60
                ? tenths / 10 + "." + tenths % 10 : Integer.toString((left + 19) / 20);
        int halfWidth = (font.width(time) + 1) / 2 + 1;
        int textY = y + (24 - font.lineHeight + 1) / 2;
        graphics.fill(x + 12 - halfWidth, textY - 1, x + 12 + halfWidth, textY + font.lineHeight, 0xA0000814);
        graphics.drawCenteredString(font, time, x + 12, textY, 0xFFFFFFFF);
    }
}
