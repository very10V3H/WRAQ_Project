package fun.wraq.process.system.forge;

import fun.wraq.common.Compute;
import fun.wraq.common.registry.ModItems;
import fun.wraq.events.core.InventoryCheck;
import fun.wraq.process.func.item.InventoryOperation;
import fun.wraq.process.system.equipbag.EquipBagStorage;
import fun.wraq.process.system.expired.ExpiredSystem;
import fun.wraq.process.system.forge.networking.ForgeBagS2CPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 仅锻造配方允许消耗额外装备槽。先选定全部材料，再统一扣除。 */
public final class ForgeMaterials {
    private record Slot(Container container, int index, int count) {
        ItemStack stack() {
            return container.getItem(index);
        }
    }

    private final Map<Item, List<Slot>> selected = new LinkedHashMap<>();
    private final Map<Item, Integer> missing = new LinkedHashMap<>();
    private final Player player;
    private double vbCost;

    static boolean usable(Player player, ItemStack stack, Item item) {
        return stack.is(item) && InventoryCheck.itemOwnerCorrect(player, stack)
                && ExpiredSystem.checkValid(stack.copy());
    }

    public static int count(Player player, Item item) {
        int count = 0;
        for (Container container : List.of(player.getInventory(), EquipBagStorage.getContainer(player))) {
            for (int i = 0; i < container.getContainerSize(); i++) {
                ItemStack stack = container.getItem(i);
                if (usable(player, stack, item)) count += stack.getCount();
            }
        }
        return count;
    }

    public ForgeMaterials(Player player, List<ItemStack> recipe) {
        this.player = player;
        Map<Item, Integer> required = new LinkedHashMap<>();
        for (ItemStack stack : recipe) required.merge(stack.getItem(), stack.getCount(), Integer::sum);
        double balance = Compute.getCurrentVB(player);
        required.forEach((item, amount) -> {
            List<Slot> slots = new ArrayList<>();
            selected.put(item, slots);
            int left = amount;
            if (item != ModItems.GOLDEN_VB.get()) {
                for (Container source : List.of(player.getInventory(), EquipBagStorage.getContainer(player))) {
                    for (int i = 0; left > 0 && i < source.getContainerSize(); i++) {
                        ItemStack stack = source.getItem(i);
                        if (!usable(player, stack, item)) continue;
                        int take = Math.min(left, stack.getCount());
                        slots.add(new Slot(source, i, take));
                        left -= take;
                    }
                }
            }
            if (left == 0) return;
            // 延续背包的金币不足时整笔使用 VB 支付的规则。
            int unit = item == ModItems.GOLDEN_VB.get() ? 1 : InventoryOperation.coinVbValue(item);
            double cost = (double) unit * amount;
            if (unit > 0 && balance >= vbCost + cost) {
                slots.clear();
                vbCost += cost;
            } else {
                missing.put(item, left);
            }
        });
    }

    public Map<Item, Integer> missing() {
        return missing;
    }

    public ItemStack first(Item item) {
        List<Slot> slots = selected.get(item);
        return slots.isEmpty() ? ItemStack.EMPTY : slots.get(0).stack();
    }

    void selectEquipment(Container container, int slot) {
        selected.put(container.getItem(slot).getItem(), List.of(new Slot(container, slot, 1)));
    }

    public void consume() {
        if (player.isCreative()) return;
        if (!missing.isEmpty()) throw new IllegalStateException("Incomplete forge materials");
        boolean bagChanged = false;
        for (List<Slot> slots : selected.values()) {
            for (Slot slot : slots) {
                slot.container.removeItem(slot.index, slot.count);
                bagChanged |= slot.container != player.getInventory();
            }
        }
        if (vbCost > 0) Compute.VBExpenseAndMSGSend(player, vbCost);
        if (bagChanged && player instanceof ServerPlayer serverPlayer) ForgeBagS2CPacket.send(serverPlayer, false);
    }
}
