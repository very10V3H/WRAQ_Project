package fun.wraq.process.system.equipbag;

import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.equip.WraqMainHandEquip;
import fun.wraq.common.equip.WraqOffHandItem;
import fun.wraq.common.equip.impl.WraqMainHandOrPassiveEquip;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.Set;

/**
 * AI-Generated, 2026-11-29
 * 八槽装备常驻被动 tick 处理。
 * 服务端每个玩家 tick 执行一次：遍历八槽（四甲 + 副手 + 新增 3 槽）中的 Wraq 装备，
 * 调用其安全的常驻 tick；主手由 WraqMainHandEquip#serverTick 单独处理，不会重复 tick。
 * 说明：
 * - 盔甲、副手按原逻辑执行 tick；
 * - 主手武器类装备仅在其实现 WraqMainHandOrPassiveEquip（常驻被动武器）时执行 tick，
 *   避免部分主手武器 tick 假定自己处于主手（例如 SuperColdDragon系列会自动索敌攻击）。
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
            } else if (item instanceof WraqMainHandEquip mainHandEquip
                    && item instanceof WraqMainHandOrPassiveEquip) {
                mainHandEquip.tick(player);
            }
        }
    }
}
