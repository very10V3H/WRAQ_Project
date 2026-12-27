package fun.wraq.common.equip;

import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.fast.Te;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.event.CurioEquipEvent;

import fun.wraq.common.equip.impl.RepeatableCurios;
import fun.wraq.process.system.equipbag.EquipmentLock;
import top.theillusivec4.curios.api.event.CurioUnequipEvent;

import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

public interface ExclusiveEquipment {
    String exclusiveTag();

    static boolean claim(ItemStack stack, Set<String> taken) {
        return !(stack.getItem() instanceof ExclusiveEquipment group) || taken.add(group.exclusiveTag());
    }

    static boolean allowed(Player player, ItemStack candidate, int target, ItemStack replacedCurio) {
        if (!(candidate.getItem() instanceof ExclusiveEquipment group)) return true;
        List<ItemStack> slots = PlayerAttributes.getEquipBagSlotItems(player);
        if (target >= 0) slots.set(target, ItemStack.EMPTY);
        slots.add(player.getMainHandItem());
        CuriosApi.getCuriosInventory(player).ifPresent(handler -> {
            var equipped = handler.getEquippedCurios();
            for (int i = 0; i < equipped.getSlots(); i++) {
                ItemStack other = equipped.getStackInSlot(i);
                if (other != replacedCurio) slots.add(other);
            }
        });
        for (ItemStack other : slots) {
            if (other == candidate || !(other.getItem() instanceof ExclusiveEquipment existing)
                    || !group.exclusiveTag().equals(existing.exclusiveTag())) continue;
            if (!player.level().isClientSide && player.tickCount >= Hooks.nextMessage.getOrDefault(player, 0)) {
                player.sendSystemMessage(Te.s(candidate, "与", other, "同为[", group.exclusiveTag(), "]类型，只能装备一件。"));
                Hooks.nextMessage.put(player, player.tickCount + 20);
            }
            return false;
        }
        return true;
    }

    @Mod.EventBusSubscriber
    final class Hooks {
        private static final WeakHashMap<Player, Integer> nextMessage = new WeakHashMap<>();

        @SubscribeEvent
        public static void checkCurio(CurioEquipEvent event) {
            var slot = event.getSlotContext();
            if (!(slot.entity() instanceof Player player)) return;
            var inventory = CuriosApi.getCuriosInventory(player).resolve();
            if (inventory.isEmpty()) return;
            ItemStack current = inventory.get().getStacksHandler(slot.identifier())
                    .map(handler -> (slot.cosmetic() ? handler.getCosmeticStacks() : handler.getStacks())
                            .getStackInSlot(slot.index())).orElse(ItemStack.EMPTY);
            ItemStack candidate = event.getStack();
            // Curios revalidates installed stacks on login. Never eject them because of a temporary lock.
            if (candidate == current) return;
            if (EquipmentLock.active(player)) {
                event.setResult(Event.Result.DENY);
                return;
            }
            if (slot.cosmetic()) return;
            if (candidate.getItem() instanceof WraqCurios && !(candidate.getItem() instanceof RepeatableCurios)) {
                var equipped = inventory.get().getEquippedCurios();
                for (int i = 0; i < equipped.getSlots(); i++) {
                    ItemStack other = equipped.getStackInSlot(i);
                    if (other != current && other.is(candidate.getItem())) {
                        event.setResult(Event.Result.DENY);
                        return;
                    }
                }
            }
            if (!allowed(player, candidate, -1, current)) event.setResult(Event.Result.DENY);
        }

        @SubscribeEvent
        public static void checkRemoval(CurioUnequipEvent event) {
            if (event.getSlotContext().entity() instanceof Player player && EquipmentLock.active(player)) {
                event.setResult(Event.Result.DENY);
            }
        }
    }
}
