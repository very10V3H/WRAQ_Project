package fun.wraq.process.system.equipbag;

import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.equip.WraqOffHandItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.Set;

/**
 * 盔甲、副手在八槽中执行 tick。武器由 WraqMainHandEquip.serverTick 统一遍历主手与八槽。
 */
public final class EquipBagTickHandler {

    private EquipBagTickHandler() {
    }

    public static void tick(Player player) {
        if (player.level().isClientSide) {
            return;
        }
        Set<Item> tickedItems = new HashSet<>();
        for (ItemStack stack : PlayerAttributes.getEquipBagSlotItems(player)) {
            if (stack.isEmpty() || !EquipBagRules.isWraqEquipment(stack)) {
                continue;
            }
            Item item = stack.getItem();
            if (!tickedItems.add(item)) {
                continue;
            }
            if (item instanceof WraqArmor armor) {
                armor.tick(player);
            } else if (item instanceof WraqOffHandItem offHandItem) {
                offHandItem.tick(player);
            }
        }
    }
}
