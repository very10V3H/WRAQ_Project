package fun.wraq.common.impl.damage;

import fun.wraq.process.func.item.InventoryOperation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

/**
 * AI-Generated, 2026-12-27
 */
public interface OnWithStandDamageEquip {
    void onWithStandDamage(Player player, Mob mob, double damage);

    static void withStandDamage(Player player, Mob mob, double damage) {
        InventoryOperation.getAllEquipSlotItems(player).stream()
                .filter(stack -> stack.getItem() instanceof OnWithStandDamageEquip)
                .map(stack -> (OnWithStandDamageEquip) stack.getItem())
                .forEach(equip -> equip.onWithStandDamage(player, mob, damage));
    }
}
