/** AI-Generated, 2026-05-17 */
package fun.wraq.process.func.guide.waypoint;

import com.lootbeams.ClientSetup;
import com.mojang.blaze3d.systems.RenderSystem;
import fun.wraq.common.util.ClientUtils;
import fun.wraq.events.client.ClientAttackEvent;
import fun.wraq.process.system.missions.mainline.MainQuestHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import org.joml.Vector3f;

import java.util.Comparator;
import java.util.List;

public class WaypointHud {

    public static final Minecraft mc = Minecraft.getInstance();
    private static final Font font = mc.font;
    private static final int FOCUS_RADIUS = 16;

    private static void drawMainTarget(GuiGraphics graphics, int x, int y, boolean focused,
                                       String name, double distance) {
        // 深色轮廓、金色菱形和亮色中心，保证在不同背景上都能看清。
        for (int dy = -5; dy <= 5; dy++) {
            int half = 5 - Math.abs(dy);
            graphics.fill(x - half, y + dy, x + half + 1, y + dy + 1, 0xC023180B);
            if (half >= 1) {
                int color = focused ? 0xFFFFF0A2 : 0xFFFFBE32;
                graphics.fill(x - half + 1, y + dy, x - half + 2, y + dy + 1, color);
                graphics.fill(x + half - 1, y + dy, x + half, y + dy + 1, color);
            }
        }
        graphics.fill(x - 1, y, x + 2, y + 1, 0xFFFFEA95);
        graphics.fill(x, y - 1, x + 1, y + 2, 0xFFFFEA95);
        if (!focused) return;

        graphics.pose().pushPose();
        graphics.pose().translate(x + 0.5F, y + 8, 0);
        graphics.pose().scale(0.8F, 0.8F, 1);
        graphics.drawCenteredString(font, name, 0, 0, 0xFFFFBE32);
        graphics.pose().scale(0.85F, 0.85F, 1);
        graphics.drawCenteredString(font, String.format(java.util.Locale.ROOT, "%.1f m", distance),
                0, 13, 0xFFFFFFFF);
        graphics.pose().popPose();
    }

    public static final IGuiOverlay WAYPOINT_HUD = ((gui, guiGraphics, partialTick, width, height) -> {
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null) return;

        List<WaypointData> allWaypoints = WaypointClientManager.getWaypoints();
        if (allWaypoints.isEmpty()) return;

        String currentDim = player.level().dimension().location().toString();
        Vec3 playerPos = player.getPosition(partialTick);
        boolean hideMainTarget = ClientUtils.isInBattle || player.hurtTime > 0
                || ClientAttackEvent.hasRecentCombatInput(player);

        List<WaypointData> visible = allWaypoints.stream()
                .filter(wp -> wp.dimension.equals(currentDim))
                // 战斗中隐藏主线目标指引，避免覆盖战斗视野
                .filter(wp -> !(hideMainTarget && MainQuestHelper.isMainQuestWaypoint(wp.name)))
                .sorted(Comparator.comparingDouble(wp -> wp.distanceTo(playerPos.x, playerPos.y, playerPos.z)))
                .toList();
        if (visible.isEmpty()) return;

        GuiGraphics offGraph = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        int count = 0;
        for (WaypointData wp : visible) {
            if (count >= 10) break;

            Vec3 worldPos = new Vec3(wp.x, wp.y + 0.5, wp.z);
            Vector3f screenPos = ClientSetup.worldToScreenSpace(worldPos, partialTick);

            // worldToScreenSpace 在相机前方返回 z < 0（视图空间约定）。
            // 旧代码写成 z <= 0 跳过，结果只绘制身后的目标、且 xy 镜像，表现为「位置与真实相反」。
            if (screenPos.z() >= 0) continue;

            int sx = (int) screenPos.x();
            int sy = (int) screenPos.y();

            double distance = wp.distanceTo(playerPos.x, playerPos.y, playerPos.z);
            if (MainQuestHelper.isMainQuestWaypoint(wp.name)) {
                float dx = screenPos.x() - width / 2F;
                float dy = screenPos.y() - height / 2F;
                drawMainTarget(offGraph, sx, sy, dx * dx + dy * dy <= FOCUS_RADIUS * FOCUS_RADIUS,
                        wp.name, distance);
                count++;
                continue;
            }
            Component nameComp = Component.literal(wp.name).withStyle(ChatFormatting.GOLD);
            Component distComp = Component.literal(String.format("%.1f m", distance)).withStyle(ChatFormatting.WHITE);

            int nameWidth = font.width(nameComp);
            int distWidth = font.width(distComp);
            int maxWidth = Math.max(nameWidth, distWidth);

            int drawX = sx - maxWidth / 2;
            int drawY = sy - 14;

            offGraph.fill(drawX - 2, drawY - 1, drawX + maxWidth + 2, drawY + 21,
                    (int) (0.35f * 255) << 24);

            offGraph.drawString(font, nameComp,
                    drawX + (maxWidth - nameWidth) / 2, drawY, 0xFFFFFFFF);
            offGraph.drawString(font, distComp,
                    drawX + (maxWidth - distWidth) / 2, drawY + 10, 0xFFFFFFFF);

            count++;
        }
    });
}
