package fun.wraq.common.impl.onshoot;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

/**
 * AI-Generated, 2026-12-06
 * 主手装备在释放技能后的回调接口。
 * 与 {@link OnReleaseSkillCurios}（饰品/Curios 槽位）区分，本接口只检查主手物品。
 */
public interface OnReleaseSkillEquip {

    /**
     * 玩家成功释放技能后触发。
     *
     * @param player 释放技能的玩家
     */
    void onReleaseSkill(Player player);

    /**
     * 通知玩家主手上的装备：玩家刚刚释放了一个技能。
     *
     * @param player 释放技能的玩家
     */
    static void release(Player player) {
        if (player == null) {
            return;
        }
        Item mainHandItem = player.getMainHandItem().getItem();
        if (mainHandItem instanceof OnReleaseSkillEquip equip) {
            equip.onReleaseSkill(player);
        }
    }
}
