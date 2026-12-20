package fun.wraq.render.hud.main;

import fun.wraq.common.registry.KeyBoradInput;
import fun.wraq.common.util.ClientUtils;
import fun.wraq.process.system.missions.mainline.MainQuestHelper;
import fun.wraq.process.system.missions.mission2.MissionV2;
import fun.wraq.process.system.missions.mission2.MissionV2Helper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.ArrayList;
import java.util.List;

/** 左上角任务追踪，战斗时隐藏。 */
public final class MainQuestHud {

    public static final Minecraft mc = Minecraft.getInstance();
    private static final int X = 6;
    private static final int Y = 6;
    private static final int MAIN = 0xFF85E3FF;
    private static final int SIDE = 0xFF96EAC0;
    private static final int PAD = 7;
    private static final int LINE = 12;

    private MainQuestHud() {
    }

    private record Row(String badge, FormattedCharSequence text, int accent, int y) {}
    private record Layout(List<Row> rows, int width, int height, Component hint) {}

    private static Layout layout() {
        Font font = mc.font;
        int limit = Math.min(180, mc.getWindow().getGuiScaledWidth() / 2);
        List<Row> rows = new ArrayList<>();
        int y = 6;
        var main = MainQuestHelper.clientCurrent();
        if (main != null) {
            rows.add(new Row("主线", main.title().getVisualOrderText(), MAIN, y));
            y += 15;
            for (Component objective : MainQuestHelper.clientObjectiveLines()) {
                for (var line : font.split(objective, limit)) {
                    rows.add(new Row(null, line, MAIN, y));
                    y += LINE;
                }
            }
        }

        int available = 0;
        for (MissionV2 mission : clientSideQuests()) {
            if (clientStatus(mission).equals(MissionV2.Status.NOT_ACCEPTED)) {
                available++;
                continue;
            }
            if (!rows.isEmpty()) y += 7;
            rows.add(new Row("支线", mission.title.getVisualOrderText(), SIDE, y));
            y += 15;
            for (var line : font.split(mission.description, limit)) {
                rows.add(new Row(null, line, SIDE, y));
                y += LINE;
            }
        }
        if (available > 0) {
            if (!rows.isEmpty()) y += 7;
            rows.add(new Row("支线", Component.literal(available + " 个任务可接取").getVisualOrderText(), SIDE, y));
            y += 14;
        }

        Component hint = Component.literal("[").append(KeyBoradInput.Mission.getTranslatedKeyMessage())
                .append("] 任务列表");
        int width = Math.max(96, font.width(hint));
        for (Row row : rows) {
            int indent = row.badge == null ? 0 : font.width(row.badge) + 10;
            width = Math.max(width, indent + font.width(row.text));
        }
        return new Layout(rows, width + PAD * 2, y + 18, hint);
    }

    public static final IGuiOverlay MAIN_QUEST_HUD = (gui, graphics, partialTick, width, height) -> {
        if (!shouldShow()) return;
        Layout layout = layout();
        Font font = mc.font;
        int right = X + layout.width;
        int bottom = Y + layout.height;
        int left = X + PAD;
        graphics.fillGradient(X, Y + 1, right, bottom - 1, 0xDC162E49, 0xC50C192D);
        graphics.fill(X + 1, Y, right - 1, Y + 1, 0x997FCBEC);
        graphics.fill(X + 1, bottom - 1, right - 1, bottom, 0x903C6284);
        for (Row row : layout.rows) {
            int y = Y + row.y;
            if (row.badge != null) {
                if (row.y > 6) {
                    graphics.fill(left, y - 6, right - PAD, y - 5, 0x467AB9DD);
                }
                int badgeEnd = left + font.width(row.badge) + 6;
                graphics.fill(left, y - 2, badgeEnd, y + 10, row.accent);
                graphics.drawString(font, row.badge, left + 3, y, 0xFF14324B, false);
                graphics.drawString(font, row.text, badgeEnd + 4, y, 0xFFFFEBB4, true);
            } else {
                graphics.drawString(font, row.text, left, y, 0xFFE3EFFB, true);
            }
        }
        graphics.fill(X + 1, bottom - 16, right - 1, bottom - 1, 0x303D80AD);
        graphics.drawString(font, layout.hint, left, bottom - 12, 0xFFB8D9F0, false);
    };

    /** 与委托 HUD 共用实际换行后的高度。 */
    public static int height() {
        return layout().height;
    }

    public static boolean shouldShow() {
        return mc.player != null && mc.screen == null && !mc.options.hideGui && !ClientUtils.isInBattle
                && (MainQuestHelper.clientCurrent() != null || !clientSideQuests().isEmpty());
    }

    /**
     * 客户端侧已解锁支线：状态为「可接取」或「进行中」。
     * 状态来自任务同步包，尚未解锁的空状态不会显示。
     */
    private static List<MissionV2> clientSideQuests() {
        CompoundTag data = MissionV2.clientMissionData;
        if (data == null || !data.contains(MissionV2Helper.MISSION_V2_STATUS_KEY)) {
            return List.of();
        }
        CompoundTag statusData = data.getCompound(MissionV2Helper.MISSION_V2_STATUS_KEY);
        List<MissionV2> result = new ArrayList<>();
        for (MissionV2 mission : MissionV2.values()) {
            if (mission.getCategory() != MissionV2.Category.SIDE) {
                continue;
            }
            String status = statusData.getString(mission.name());
            if (status.equals(MissionV2.Status.NOT_ACCEPTED)
                    || status.equals(MissionV2.Status.IN_PROGRESS)) {
                result.add(mission);
            }
        }
        return result;
    }

    private static String clientStatus(MissionV2 mission) {
        CompoundTag data = MissionV2.clientMissionData;
        if (data == null || !data.contains(MissionV2Helper.MISSION_V2_STATUS_KEY)) {
            return "";
        }
        return data.getCompound(MissionV2Helper.MISSION_V2_STATUS_KEY).getString(mission.name());
    }
}
