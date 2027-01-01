package fun.wraq.common.equip.impl;

import net.minecraft.world.entity.player.Player;

public interface ActiveItem {
    /** 返回八槽主动名称。空名称表示此物品或当前阶级不提供八槽主动。 */
    default String equipActiveName() {
        return "";
    }

    void active(Player player);

    double manaCost(Player player);
}
