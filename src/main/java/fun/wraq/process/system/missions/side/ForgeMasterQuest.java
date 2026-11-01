package fun.wraq.process.system.missions.side;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

import java.util.List;

/**
 * AI-Generated, 2026-10-26
 * 支线「锻造师」系列任务。
 * <p>
 * 任务阶段定义集中在 {@link SideQuestData}，解锁/进度/奖励由 {@link SideQuestHelper} 统一处理。
 */
public final class ForgeMasterQuest {

    private ForgeMasterQuest() {
    }

    public static boolean canAccept(Player player) {
        return SideQuestHelper.canAccept(player, SideQuestData.FORGE_I);
    }

    public static boolean canAcceptII(Player player) {
        return SideQuestHelper.canAccept(player, SideQuestData.FORGE_II);
    }

    public static boolean canAcceptIII(Player player) {
        return SideQuestHelper.canAccept(player, SideQuestData.FORGE_III);
    }

    public static void refreshUnlock(Player player) {
        SideQuestHelper.refreshUnlock(player);
    }

    public static void onForge(Player player, Item forgedItem) {
        SideQuestHelper.recordForge(player, forgedItem);
    }

    public static void onInjected(Player player, Item product) {
        SideQuestHelper.recordInjected(player, product);
    }

    public static void onEnhance(Player player) {
        SideQuestHelper.recordEnhance(player);
    }

    public static boolean hasEnhancedToLevel2(Player player) {
        return SideQuestHelper.hasEnhancedToLevel2(player);
    }

    public static boolean hasForgedPlainWeapon(Player player) {
        return SideQuestHelper.hasForgedPlainWeapon(player);
    }

    public static boolean hasForgedIII(Player player) {
        return SideQuestHelper.hasForgedIII(player);
    }

    public static void claimReward(Player player) {
        SideQuestHelper.claim(player, SideQuestData.FORGE_I);
    }

    public static List<Component> rewardDescription() {
        return SideQuestHelper.rewardDescription(SideQuestData.FORGE_I);
    }

    public static void claimRewardII(Player player) {
        SideQuestHelper.claim(player, SideQuestData.FORGE_II);
    }

    public static List<Component> rewardDescriptionII() {
        return SideQuestHelper.rewardDescription(SideQuestData.FORGE_II);
    }

    public static void claimRewardIII(Player player) {
        SideQuestHelper.claim(player, SideQuestData.FORGE_III);
    }

    public static List<Component> rewardDescriptionIII() {
        return SideQuestHelper.rewardDescription(SideQuestData.FORGE_III);
    }
}
