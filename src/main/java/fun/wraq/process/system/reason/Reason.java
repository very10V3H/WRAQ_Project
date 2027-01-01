package fun.wraq.process.system.reason;

import fun.wraq.common.Compute;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.util.CalendarUtil;
import fun.wraq.networking.ModNetworking;
import fun.wraq.networking.misc.PsValueS2CPacket;
import fun.wraq.process.func.plan.PlanPlayer;
import fun.wraq.process.func.rank.RankData;
import fun.wraq.process.system.endlessinstance.instance.ManaPlainTemple;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.events.SpecialEventCommon;
import fun.wraq.series.events.labourDay.LabourDayOldCoin;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.Calendar;

/**
 * 理智
 */
public class Reason {

    public static int clientReasonValue = 0;
    public static String clientNextRecovery = "待同步";
    public static String clientNextReset = "待同步";

    public static final String REASON_KEY = "REASON";
    public static int getPlayerReasonValue(Player player) {
        return player.getPersistentData().getInt(REASON_KEY);
    }

    public static void setPlayerReasonValue(Player player, int value) {
        player.getPersistentData().putInt(REASON_KEY, value);
        sendReasonValuePacketToClient(player);
    }

    public static final String REASON_LastRecoverTime = "REASON_LastRecoverTime";
    public static String getPlayerLastRecoverTime(Player player) {
        return player.getPersistentData().getString(REASON_LastRecoverTime);
    }

    public static void setPlayerLastRecoverTime(Player player, String time) {
        player.getPersistentData().putString(REASON_LastRecoverTime, time);
    }

    public static int getPlayerReasonUpperLimit(Player player) {
        return getReasonUpperLimitByRank(RankData.getRankSerial(player));
    }

    public static int getReasonUpperLimitByRank(int rankSerial) {
        if (rankSerial == 0) {
            return 100;
        } else if (rankSerial <= 2) { // 13C 13B
            return 105;
        } else if (rankSerial <= 3) { // 13A
            return 110;
        } else if (rankSerial <= 5) { // 14C 14B
            return 115;
        } else if (rankSerial <= 6) { // 14A
            return 120 + rankSerial - 6;
        } else {
            return 120 + (rankSerial - 6) * 5;
        }
    }

    public static int getPlayerReasonRecoverPerHour(Player player) {
        int planTier = PlanPlayer.getPlayerTier(player);
        if (planTier <= 0) {
            return 5;
        } else if (planTier == 1) {
            return 10;
        }
        else if (planTier == 2) {
            return 20;
        }
        else if (planTier == 3) {
            return 30;
        }
        return 5;
    }

    public static void addOrCostPlayerReasonValue(Player player, int value) {
        if (value == 0) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        int reasonValue = getPlayerReasonValue(player);
        int maxReasonValue = getPlayerReasonUpperLimit(player);
        if (reasonValue >= maxReasonValue && value > 0) return;
        if (reasonValue + value < 0) return;
        reasonValue += value;
        if (value < 0) {
            data.putInt(REASON_KEY, reasonValue);
            sendReasonValuePacketToClient(player);
            sendFormatMSG(player, Te.s("失去了", ChatFormatting.RED, -value + "理智", CustomStyle.styleOfFlexible,
                    "，当前拥有", getPlayerReasonValue(player) + "理智", CustomStyle.styleOfFlexible));
        } else {
            data.putInt(REASON_KEY, Math.min(reasonValue, maxReasonValue));
            sendReasonValuePacketToClient(player);
            sendFormatMSG(player, Te.s("恢复了", ChatFormatting.GREEN, value + "理智", CustomStyle.styleOfFlexible,
                    "，当前拥有", getPlayerReasonValue(player) + "理智", CustomStyle.styleOfFlexible));
        }
    }

    public static void addOrCostPlayerReasonValueIgnoreLimit(Player player, int value) {
        if (value == 0) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        int reasonValue = getPlayerReasonValue(player);
        if (reasonValue + value < 0) return;
        reasonValue += value;
        data.putInt(REASON_KEY, reasonValue);
        sendReasonValuePacketToClient(player);
        if (value < 0) {
            sendFormatMSG(player, Te.s("失去了", ChatFormatting.RED, value + "理智", CustomStyle.styleOfFlexible,
                    "，当前拥有", getPlayerReasonValue(player) + "理智", CustomStyle.styleOfFlexible));
        } else {
            sendFormatMSG(player, Te.s("恢复了", ChatFormatting.GREEN, value + "理智", CustomStyle.styleOfFlexible,
                    "，当前拥有", getPlayerReasonValue(player) + "理智", CustomStyle.styleOfFlexible));
        }
    }

    public static void sendReasonValuePacketToClient(Player player) {
        Calendar now = Calendar.getInstance();
        Calendar next = Compute.castStringToCalendar(getPlayerLastRecoverTime(player));
        next.add(Calendar.MINUTE, MINUTE_INTERVAL);
        var format = new java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.ROOT);
        ModNetworking.sendToClient(new PsValueS2CPacket(getPlayerReasonValue(player),
                format.format(next.getTime()), format.format(CalendarUtil.nextDailyReset(now).getTime())),
                (ServerPlayer) player);
    }

    public static void sendFormatMSG(Player player, Component content) {
        Compute.sendFormatMSG(player, Te.s("理智", CustomStyle.styleOfFlexible), content);
    }

/*    public static int serverLastReasonRecoverHour = -1;
    public static void serverTick() {
        if (serverLastReasonRecoverHour != Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            serverLastReasonRecoverHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            Tick.server.getPlayerList().getPlayers().forEach(serverPlayer -> {
                try {
                    double exRate = 0;
                    exRate += LabourDayOldCoin.getExReasonRecoverRate();
                    exRate += SpecialEventCommon.getExReasonRecoverRate();
                    addOrCostPlayerReasonValue(serverPlayer,
                            (int) (getPlayerReasonRecoverPerHour(serverPlayer) * (1 + exRate)));
                } catch (ParseException e) {
                    throw new RuntimeException(e);
                }
            });
        }
    }*/

    private static double getExRate(Player player) {
        double exRate = 0;
        exRate += LabourDayOldCoin.getExReasonRecoverRate();
        exRate += SpecialEventCommon.getExReasonRecoverRate();
        return exRate;
    }

    public static void tip(Player player) {
        if (player.tickCount != 0 && player.tickCount % Tick.min(60) == 0 && getPlayerReasonValue(player) == 100) {
            sendFormatMSG(player, Te.s("今天的", "理智", CustomStyle.styleOfFlexible, "似乎还没有使用呢。"));
            if (player.experienceLevel < 230) {
                sendFormatMSG(player, Te.s("考虑一下前往", "无尽熵增 - ", ManaPlainTemple.getInstance().name,
                        "完成挑战获取", "大量经验值", ChatFormatting.LIGHT_PURPLE, "吧!"));
            }
        }
    }

    public static int MINUTE_INTERVAL = 60;
    public static void recoverPlayerReason(Player player) {
        Calendar now = Calendar.getInstance();
        int amount;
        if (getPlayerLastRecoverTime(player).isEmpty()) {
            setPlayerLastRecoverTime(player, Compute.castCalendarToString(now));
            amount = 100;
        } else {
            Calendar last = Compute.castStringToCalendar(getPlayerLastRecoverTime(player));
            long elapsed = Compute.calenderMinuteDifference(now, last);
            if (elapsed < MINUTE_INTERVAL) return;
            int periods = (int) (elapsed / MINUTE_INTERVAL);
            last.add(Calendar.MINUTE, periods * MINUTE_INTERVAL);
            setPlayerLastRecoverTime(player, Compute.castCalendarToString(last));
            amount = (int) (periods * getPlayerReasonRecoverPerHour(player) * (1 + getExRate(player)));
        }
        // 即使已满，客户端也需要新的补充时间。先推进周期，再同步数值。
        int gain = Math.min(amount, getPlayerReasonUpperLimit(player) - getPlayerReasonValue(player));
        if (gain > 0) addOrCostPlayerReasonValue(player, gain);
        else sendReasonValuePacketToClient(player);
    }

    public static void handlePlayerTick(Player player) {
        if (player.tickCount % Tick.s(1) == 0) {
            recoverPlayerReason(player);
        }
    }
}
