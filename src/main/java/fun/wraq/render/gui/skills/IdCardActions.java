package fun.wraq.render.gui.skills;

import fun.wraq.networking.ModNetworking;
import fun.wraq.networking.misc.SkillPackets.SkillRequestC2SPacket;
import fun.wraq.networking.misc.SmartPhonePackets.MarketScreenC2SPacket;
import fun.wraq.networking.misc.TeamPackets.TeamScreenOpenRequestC2SPacket;
import fun.wraq.process.func.guide.Guide;
import fun.wraq.process.func.guide.networking.GuideFinishC2SPacket;
import fun.wraq.process.system.achievement.AchievementScreen;
import fun.wraq.process.func.plan.networking.DailySupplyC2SPacket;
import fun.wraq.process.system.missions.netWorking.MissionScreenOpenC2SPacket;
import fun.wraq.process.system.tower.TowerScreen;
import fun.wraq.process.system.vp.VpStoreScreen;
import fun.wraq.render.gui.equipbag.EquipBagScreen;
import fun.wraq.render.gui.illustrate.Illustrate;
import fun.wraq.render.gui.mission.ReputationStore;
import fun.wraq.render.gui.trade.weekly.WeeklyStoreScreenC2SPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

/**
 * AI-Generated, 2026-10-25
 * 身份卡功能入口，供独立 {@link IdCardGui} 和原版物品栏面板共用。
 * <p>
 * 这里只负责触发，不持有界面；所有服务端交互仍走原有 C2S 包。
 */
public final class IdCardActions {

    /**
     * 记录打开功能界面的来源，用于按 E 关闭时回到物品栏。
     * 仅当功能界面是从物品栏身份卡打开时记录；从独立身份卡或其他界面打开时不记录。
     */
    private static final int ORIGIN_NONE = 0;
    private static final int ORIGIN_SURVIVAL_INVENTORY = 1;
    private static final int ORIGIN_CREATIVE_INVENTORY = 2;
    private static int inventoryOrigin = ORIGIN_NONE;

    private IdCardActions() {
    }

    private static void recordInventoryOrigin() {
        Screen screen = Minecraft.getInstance().screen;
        if (screen instanceof EquipBagScreen || screen instanceof InventoryScreen) {
            inventoryOrigin = ORIGIN_SURVIVAL_INVENTORY;
        } else if (screen instanceof CreativeModeInventoryScreen) {
            inventoryOrigin = ORIGIN_CREATIVE_INVENTORY;
        } else {
            inventoryOrigin = ORIGIN_NONE;
        }
    }

    /**
     * 取出一次来源标记；取出后清空，避免影响下一次界面打开。
     *
     * @return 1=生存物品栏，2=创造物品栏，0=非物品栏来源
     */
    public static int consumeInventoryOrigin() {
        int origin = inventoryOrigin;
        inventoryOrigin = ORIGIN_NONE;
        return origin;
    }

    public static void requestData() {
        ModNetworking.sendToServer(new SkillRequestC2SPacket());
    }

    public static void openMastery(Screen parent) {
        recordInventoryOrigin();
        MasteryScreen.tryOpen(parent);
    }

    public static void claimSupply() {
        ModNetworking.sendToServer(new DailySupplyC2SPacket());
    }

    public static void openResearch() {
        recordInventoryOrigin();
        ModNetworking.sendToServer(new WeeklyStoreScreenC2SPacket());
    }

    public static void openAchievements() {
        recordInventoryOrigin();
        Minecraft.getInstance().setScreen(new AchievementScreen(-1, 0));
    }

    public static void openMissions() {
        recordInventoryOrigin();
        ModNetworking.sendToServer(new MissionScreenOpenC2SPacket(2));
    }

    public static void openStock() {
        var connection = Minecraft.getInstance().getConnection();
        if (connection == null) return;
        recordInventoryOrigin();
        connection.sendCommand(fun.wraq.common.util.Utils.MOD_ID + " stock");
    }

    public static void openMarket() {
        recordInventoryOrigin();
        ModNetworking.sendToServer(new MarketScreenC2SPacket(0));
    }

    public static void openReputation() {
        recordInventoryOrigin();
        Minecraft.getInstance().setScreen(new ReputationStore(true));
    }

    public static void openVpStore() {
        recordInventoryOrigin();
        Minecraft.getInstance().setScreen(new VpStoreScreen());
    }

    public static void openIllustrate() {
        recordInventoryOrigin();
        Minecraft.getInstance().setScreen(new Illustrate(true, 0));
        ModNetworking.sendToServer(new GuideFinishC2SPacket(Guide.StageV2.ILLUSTRATE));
    }

    public static void openTower() {
        recordInventoryOrigin();
        Minecraft.getInstance().setScreen(new TowerScreen(0));
    }

    public static void openTeam() {
        recordInventoryOrigin();
        ModNetworking.sendToServer(new TeamScreenOpenRequestC2SPacket());
    }
}
