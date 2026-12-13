package fun.wraq.common.impl.onhit;

import fun.wraq.process.func.item.InventoryOperation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

/**
 * 主武器暴击攻击附加效果
 */
public interface OnCritHitEffectEquip {
    void onCritHit(Player player, Mob mob);

    static void critHit(Player player, Mob mob) {
        InventoryOperation.getAllEquipSlotItems(player)
                .stream()
                .filter(stack -> stack.getItem() instanceof OnCritHitEffectEquip)
                .map(stack -> (OnCritHitEffectEquip) stack.getItem())
                .forEach(equip -> {
                    equip.onCritHit(player, mob);
                });
    }
}
