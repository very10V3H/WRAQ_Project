package fun.wraq.process.func.item;

import fun.wraq.common.Compute;
import fun.wraq.common.fast.Name;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.Utils;
import fun.wraq.events.core.InventoryCheck;
import fun.wraq.networking.ModNetworking;
import fun.wraq.process.func.security.Security;
import fun.wraq.process.system.equipbag.EquipBagRules;
import fun.wraq.process.system.equipbag.EquipBagStorage;
import fun.wraq.process.system.expired.ExpiredSystem;
import fun.wraq.render.hud.networking.ItemGetS2CPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.*;

public class InventoryOperation {
    public static int itemStackCount(Inventory inventory, Item item) {
        int existNum = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack itemStack = inventory.getItem(i);
            if (!ExpiredSystem.checkValid(itemStack)) {
                return 0;
            }
            if (InventoryCheck.containOwnerTag(itemStack)
                    && !InventoryCheck.itemOwnerCorrect(inventory.player, itemStack)) {
                return 0;
            }
            if (itemStack.is(item) && InventoryCheck.itemOwnerCorrect(inventory.player, itemStack)) {
                existNum += itemStack.getCount();
            }
        }
        return existNum;
    }

    public static int itemStackCount(Player player, Item item) {
        Inventory inventory = player.getInventory();
        return itemStackCount(inventory, item);
    }

    public static boolean checkPlayerHasItem(Player player, Item item, int requirementNum) {
        return checkPlayerHasItem(player.getInventory(), item, requirementNum);
    }

    public static boolean checkPlayerHasItem(Inventory inventory, Item item, int requirementNum) {
        if (requirementNum <= 0) {
            return true;
        }
        Player player = inventory.player;
        if (item == ModItems.GOLDEN_VB.get()) {
            return player != null && Compute.getCurrentVB(player) >= requirementNum;
        }
        int coinValue = coinVbValue(item);
        if (coinValue > 0 && itemStackCount(inventory, item) < requirementNum) {
            return player != null && Compute.getCurrentVB(player) >= (double) requirementNum * coinValue;
        }
        return itemStackCount(inventory, item) >= requirementNum;
    }

    private static int coinVbValue(Item item) {
        if (item == ModItems.COPPER_COIN.get()) {
            return 1;
        }
        if (item == ModItems.SILVER_COIN.get()) {
            return 10;
        }
        if (item == ModItems.GOLD_COIN.get()) {
            return 100;
        }
        return 0;
    }

    public static boolean checkPlayerHasItem(Player player, List<ItemStack> list) {
        for (ItemStack itemStack : list) {
            if (!checkPlayerHasItem(player.getInventory(), itemStack.getItem(), itemStack.getCount())) {
                return false;
            }
        }
        return true;
    }

    public static boolean checkItemRemoveIfHas(Player player, List<ItemStack> list) {
        if (checkPlayerHasItem(player, list)) {
            list.forEach(stack -> {
                removeItem(player.getInventory(), stack.getItem(), stack.getCount());
            });
            return true;
        }
        return false;
    }

    public static void itemStackRemoveIgnoreVB(Inventory inventory, Item item, int removeNum) {
        removeItem(inventory, item, removeNum);
    }

    public static void removeItemWithoutCheck(Player player, List<ItemStack> list) {
        list.forEach(stack -> {
            removeItem(player.getInventory(), stack.getItem(), stack.getCount());
        });
    }

    public static void removeItemWithoutCheck(Player player, ItemStack itemStack) {
        removeItem(player.getInventory(), itemStack.getItem(), itemStack.getCount());
    }

    public static boolean removeItem(Player player, Item item, int removeNum) {
        return removeItem(player.getInventory(), item, removeNum);
    }

    public static boolean removeItem(Inventory inventory, Item item, int removeNum) {
        if (removeNum <= 0) {
            return true;
        }
        Player player = inventory.player;
        if (item == ModItems.GOLDEN_VB.get()) {
            if (player == null || Compute.getCurrentVB(player) < removeNum) {
                return false;
            }
            Compute.VBExpenseAndMSGSend(player, removeNum);
            return true;
        }
        int coinValue = coinVbValue(item);
        if (coinValue > 0 && itemStackCount(inventory, item) < removeNum) {
            double vbCost = (double) removeNum * coinValue;
            if (player == null || Compute.getCurrentVB(player) < vbCost) {
                return false;
            }
            Compute.VBExpenseAndMSGSend(player, vbCost);
            return true;
        }
        if (itemStackCount(inventory, item) < removeNum) {
            return false;
        }
        int num = removeNum;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(item)) {
                ItemStack itemStack = inventory.getItem(i);
                if (itemStack.getCount() < num) {
                    num -= itemStack.getCount();
                    itemStack.setCount(0);
                    inventory.setItem(i, itemStack);
                } else {
                    itemStack.setCount(itemStack.getCount() - num);
                    inventory.setItem(i, itemStack);
                    return true;
                }
            }
        }
        return false;
    }

    public static int checkItem(Player player, ItemStack itemStack) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.items.size(); i++) {
            if (!inventory.items.get(i).isEmpty() && inventory.getItem(i).is(itemStack.getItem())) return i;
        }
        return -1;
    }

    public static Map<Item, Integer> itemExpiredDateMap = new HashMap<>() {{
        put(ModItems.NOTE_PAPER.get(), 8);
        put(ModItems.SUPPLY_BOX_TIER_0.get(), 8);
        put(ModItems.SUPPLY_BOX_TIER_1.get(), 8);
        put(ModItems.SUPPLY_BOX_TIER_2.get(), 8);
        put(ModItems.SUPPLY_BOX_TIER_3.get(), 8);
    }};

    public static void giveItemStack(Player player, ItemStack itemStack) {
        itemStack.hideTooltipPart(ItemStack.TooltipPart.MODIFIERS);
        if (itemStack.getCount() > 0) {
            if (InventoryCheck.getBoundingList().contains(itemStack.getItem())) {
                InventoryCheck.addOwnerTagToItemStack(player, itemStack);
            }
            if (itemExpiredDateMap.containsKey(itemStack.getItem())
                    && ExpiredSystem.getStackExpiredDate(itemStack) == null) {
                Calendar calendar = Calendar.getInstance();
                calendar.add(Calendar.DATE, 8);
                calendar.set(Calendar.HOUR_OF_DAY, 0);
                calendar.set(Calendar.MINUTE, 0);
                calendar.set(Calendar.SECOND, 0);
                calendar.set(Calendar.MILLISECOND, 0);
                ExpiredSystem.setStackExpiredDate(itemStack, calendar);
            }
            Inventory inventory = player.getInventory();
            if (inventory.getFreeSlot() != -1) {
                ModNetworking.sendToClient(new ItemGetS2CPacket(itemStack), (ServerPlayer) player);
                player.addItem(itemStack);
            } else {
                Security.recordToss(Name.get(player), itemStack);
                ItemEntity itemEntity = new ItemEntity(EntityType.ITEM, player.level());
                itemEntity.setItem(itemStack);
                itemEntity.moveTo(player.position());
                player.level().addFreshEntity(itemEntity);
                if (!Compute.PlayerIgnore.ignoreItemGet(player)) {
                    Compute.sendFormatMSG(player, Component.literal("物品").withStyle(ChatFormatting.GREEN),
                            Te.s("背包已无空位，请注意。无法放入背包的物品将掉落在地上"));
                }
            }
        }
    }

    public static void giveItemStack(Player player, Item item) {
        giveItemStack(player, new ItemStack(item));
    }

    public static void giveItemStackWithMSG(Player player, Item item, int count) {
        giveItemStackWithMSG(player, new ItemStack(item, count));
    }

    public static void giveItemStackWithMSG(Player player, ItemStack itemStack) {
        if (!Compute.PlayerIgnore.ignoreItemGet(player)) {
            Compute.sendFormatMSG(player, Te.s("物品", ChatFormatting.GREEN),
                    Te.s("你获得了", itemStack.getDisplayName(),
                            " * " + itemStack.getCount(), ChatFormatting.AQUA));
        }
        giveItemStack(player, itemStack);
    }

    public static void giveItemStackWithMSGByBatch(Player player, ItemStack itemStack) {
        Item item = itemStack.getItem();
        int count = itemStack.getCount();
        for (int i = 0 ; i < count / 64 ; i ++) {
            giveItemStackWithMSG(player, new ItemStack(item, 64));
        }
        giveItemStackWithMSG(player, new ItemStack(item, count % 64));
    }

    public static void giveItemStackWithMSG(Player player, Item item) {
        ItemStack itemStack = item.getDefaultInstance();
        giveItemStackWithMSG(player, itemStack);
    }

    public static void giveItemStackByRate(ItemStack itemStack, double rate, Player player) {
        Random r = new Random();
        if (rate > 1) {
            int Count = (int) rate;
            if (r.nextDouble() < rate % 1) Count++;
            InventoryOperation.giveItemStack(player, new ItemStack(itemStack.getItem(), Count));
        } else {
            if (r.nextDouble(1.0d) < rate) {
                if (rate <= 0.01) {
                    ClientboundSoundPacket clientboundSoundPacket = new ClientboundSoundPacket(Holder.direct(SoundEvents.PLAYER_LEVELUP), SoundSource.PLAYERS, player.getX(), player.getY(), player.getZ(), 1, 1, 0);
                    ServerPlayer serverPlayer = (ServerPlayer) player;
                    serverPlayer.connection.send(clientboundSoundPacket);
                    Compute.formatBroad(player.level(), Component.literal("稀有掉落").withStyle(ChatFormatting.LIGHT_PURPLE),
                            Component.literal(player.getName().getString() + "获得了").withStyle(ChatFormatting.WHITE).
                                    append(itemStack.getDisplayName()));
                }
                InventoryOperation.giveItemStack(player, itemStack);
            }
        }
    }

    public static void giveBoundingItemStack(Player player, ItemStack itemStack) {
        InventoryCheck.addOwnerTagToItemStack(player, itemStack);
        giveItemStackWithMSG(player, itemStack);
    }

    public static void itemTrade(Player player, ItemStack needItem, ItemStack targetItem) throws IOException {
        int playerInventoryNeedItemCount = InventoryOperation.itemStackCount(player, needItem.getItem());
        if (playerInventoryNeedItemCount >= needItem.getCount()) {
            InventoryOperation.itemStackRemoveIgnoreVB(player.getInventory(), needItem.getItem(), needItem.getCount());
            InventoryOperation.giveItemStack(player, new ItemStack(targetItem.getItem(), targetItem.getCount()));
        } else {
            Compute.sendFormatMSG(player, Component.literal("交易").withStyle(ChatFormatting.GOLD),
                    Component.literal("背包中似乎没有足够数量的 ").withStyle(ChatFormatting.WHITE).
                            append(needItem.getDisplayName()));
        }
    }

    public static List<ItemStack> getPassiveEquip(Player player) {
        List<ItemStack> passiveEquip = new ArrayList<>();
        Inventory inventory = player.getInventory();
        for (int i = 3; i < 9; i++) {
            ItemStack stack = inventory.getItem(i);
            if (Utils.passiveEquipTag.containsKey(stack.getItem())) {
                passiveEquip.add(stack);
            }
        }
        return passiveEquip;
    }

    public static List<ItemStack> getArmors(Player player) {
        return List.of(player.getItemBySlot(EquipmentSlot.HEAD),
                player.getItemBySlot(EquipmentSlot.CHEST), player.getItemBySlot(EquipmentSlot.LEGS),
                player.getItemBySlot(EquipmentSlot.FEET));
    }

    public static List<ItemStack> getDistinctArmors(Player player) {
        List<ItemStack> list = getArmors(player);
        List<ItemStack> distinctArmors = new ArrayList<>();
        Set<Class<? extends Item>> set = new HashSet<>();
        for (ItemStack itemStack : list) {
            if (!set.contains(itemStack.getItem().getClass())) {
                set.add(itemStack.getItem().getClass());
                distinctArmors.add(itemStack);
            }
        }
        return distinctArmors;
    }

    public static List<ItemStack> getAllEquipSlotItems(Player player) {
        List<ItemStack> list = new ArrayList<>(getArmors(player));
        // AI-Generated, 2026-11-29: 八槽装备新增 3 个独立装备槽
        list.addAll(EquipBagStorage.getStacks(player));
        if (Utils.mainHandTag.containsKey(player.getMainHandItem().getItem())) list.add(player.getMainHandItem());
        // AI-Generated, 2026-11-29: 副手槽可放任意 Wraq 装备（含盔甲/武器），非空且为 Wraq 装备即计入属性
        ItemStack offHandItem = player.getOffhandItem();
        if (!offHandItem.isEmpty() && EquipBagRules.isWraqEquipment(offHandItem)) list.add(offHandItem);
        return list;
    }

    /**
     * 仅主手装备（用于主动行为分发：攻击/技能/OnHit/OnKill/OnShoot/OnCostMana 等）。
     * 八槽中的装备只提供属性与常驻被动，不接管主手主动行为。
     */
    public static List<ItemStack> getPrimaryEquipSlotItems(Player player) {
        List<ItemStack> list = new ArrayList<>();
        if (Utils.mainHandTag.containsKey(player.getMainHandItem().getItem())) list.add(player.getMainHandItem());
        return list;
    }

    public static List<ItemStack> getDistinctAllEquipSlotItems(Player player) {
        List<ItemStack> list = getAllEquipSlotItems(player);
        List<ItemStack> distinctAllEquipSlotItems = new ArrayList<>();
        Set<Class<? extends Item>> set = new HashSet<>();
        for (ItemStack itemStack : list) {
            if (!set.contains(itemStack.getItem().getClass())) {
                set.add(itemStack.getItem().getClass());
                distinctAllEquipSlotItems.add(itemStack);
            }
        }
        return distinctAllEquipSlotItems;
    }

    public static @Nullable ItemStack findFirstItem(Player player, Item item) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(item)) {
                return stack;
            }
        }
        return null;
    }

    public static boolean hasRemainSpaceToPick(Player player, ItemStack stack) {
        Inventory inventory = player.getInventory();
        if (inventory.getFreeSlot() != -1) {
            return true;
        } else {
            int leftSpaceCount = 0;
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack stackInSlot = inventory.getItem(i);
                if (stackInSlot.is(stack.getItem())) {
                    leftSpaceCount += stack.getItem().getMaxStackSize(stack) - stackInSlot.getCount();
                }
            }
            return leftSpaceCount >= stack.getCount();
        }
    }
}
