package fun.wraq.process.system.missions.side;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.util.List;

/**
 * AI-Generated, 2026-10-28
 * 支线「元素学」：玩家达到 135 级后解锁。
 * <p>
 * 任务阶段定义集中在 {@link SideQuestData}，解锁/进度/奖励由 {@link SideQuestHelper} 统一处理。
 */
public final class ElementStudyQuest {

    private ElementStudyQuest() {
    }

    public static boolean canAccept(Player player) {
        return SideQuestHelper.canAccept(player, SideQuestData.ELEMENT_I);
    }

    public static void refreshUnlock(Player player) {
        SideQuestHelper.refreshUnlock(player);
    }

    public static void onOpenedRoulette(Player player) {
        SideQuestHelper.recordRoulette(player);
    }

    public static boolean hasOpenedRoulette(Player player) {
        return SideQuestHelper.hasOpenedRoulette(player);
    }

    public static void claimReward(Player player) {
        SideQuestHelper.claim(player, SideQuestData.ELEMENT_I);
    }

    public static List<Component> rewardDescription() {
        return SideQuestHelper.rewardDescription(SideQuestData.ELEMENT_I);
    }
}
