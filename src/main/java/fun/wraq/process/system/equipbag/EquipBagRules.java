package fun.wraq.process.system.equipbag;

import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.equip.WraqSlotEquip;
import fun.wraq.common.util.Utils;
import fun.wraq.process.func.item.InventoryOperation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * AI-Generated, 2026-11-29
 * 八槽装备（四甲 + 副手 + 新增 3 槽）的通用规则：
 * 1. 只允许 VMD 产出的 Wraq 装备，排除 Curios 饰品与宝石，原版物品不可放入；
 *    唯一例外：原版鞘翅允许放入胸甲槽（底层即原版胸甲槽，滑翔可正常生效）；
 * 2. 同类装备至多一件（盔甲按注册物品判定，其他装备按实现类判定，含共用实现类的不同注册物品），
 *    主手优先保留；
 * 3. 打开装备界面时校验八槽 + 主手，非法/重复物品退回背包，背包满则掉落至玩家脚下。
 */
public final class EquipBagRules {

    /** 八槽下标：0-3 头盔/胸甲/护腿/靴子，4 副手，5-7 新增三槽（与 getEquipBagSlotItems 顺序一致） */
    public static final int SLOT_HEAD = 0;
    public static final int SLOT_CHEST = 1;
    public static final int SLOT_LEGS = 2;
    public static final int SLOT_FEET = 3;
    public static final int SLOT_OFFHAND = 4;
    public static final int SLOT_NEW_START = 5;

    private EquipBagRules() {
    }

    /**
     * 是否为可放入八槽的 Wraq 装备。
     * 判定：VMD 命名空间注册，且属于盔甲 / 主手 / 副手 / 常驻被动装备之一，
     * 并排除 Curios 饰品与宝石。
     */
    public static boolean isWraqEquipment(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        if (item instanceof ICurioItem) {
            return false;
        }
        if (Utils.curiosList.contains(item)) {
            return false;
        }
        if (Utils.gemsTag.containsKey(item)) {
            return false;
        }
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
        if (key == null || !Utils.MOD_ID.equals(key.getNamespace())) {
            return false;
        }
        return Utils.armorTag.containsKey(item) || Utils.mainHandTag.containsKey(item)
                || Utils.offHandTag.containsKey(item) || item instanceof WraqSlotEquip;
    }

    /**
     * 原版鞘翅：仅允许放入胸甲槽（底层即原版胸甲槽，滑翔可生效）
     */
    public static boolean isElytra(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.is(Items.ELYTRA);
    }

    /**
     * 同类判定键。
     * 盔甲按注册物品判定：同一实现类注册的头盔/胸甲/护腿/靴子视为不同装备，保证整套可穿；
     * 其他装备按实现类判定：共用同一实现类的不同注册物品视为同类。
     * 判定依据为 WraqArmor 子类或 Utils.armorTag 中的盔甲。
     */
    public static Object uniquenessKey(ItemStack stack) {
        Item item = stack.getItem();
        if (item instanceof fun.wraq.common.equip.ExclusiveEquipment group) return group.exclusiveTag();
        if (item instanceof WraqArmor || Utils.armorTag.containsKey(item)) {
            return item;
        }
        return item.getClass();
    }

    /**
     * 两件物品是否属于同类装备（盔甲按注册物品，其他装备按实现类）。
     */
    public static boolean sameItemClass(ItemStack a, ItemStack b) {
        return !a.isEmpty() && !b.isEmpty() && uniquenessKey(a).equals(uniquenessKey(b));
    }

    /**
     * 判断某件装备能否放入八槽的指定下标（供界面槽位的 mayPlace 使用）。
     * 规则：必须是 Wraq 装备，且主手与八槽其他位置都没有同类装备。
     *
     * @param slotIndex 八槽下标，0-3 四甲，4 副手，5-7 新增三槽
     */
    public static boolean canPlaceInSlot(Player player, ItemStack stack, int slotIndex) {
        if (slotIndex == SLOT_CHEST && isElytra(stack)) {
            return true;
        }
        if (!isWraqEquipment(stack)) {
            return false;
        }
        if (!fun.wraq.common.equip.ExclusiveEquipment.allowed(player, stack, slotIndex, null)) return false;
        Object key = uniquenessKey(stack);
        ItemStack mainHand = player.getMainHandItem();
        if (mainHand != stack && isWraqEquipment(mainHand) && key.equals(uniquenessKey(mainHand))) {
            return false;
        }
        List<ItemStack> bagItems = PlayerAttributes.getEquipBagSlotItems(player);
        for (int i = 0; i < bagItems.size(); i++) {
            if (i == slotIndex) {
                continue;
            }
            ItemStack other = bagItems.get(i);
            if (!other.isEmpty() && key.equals(uniquenessKey(other))) {
                return false;
            }
        }
        return true;
    }

    /**
     * 将物品退回玩家背包，背包无空位时掉落至玩家脚下。
     */
    public static void returnToPlayer(Player player, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        InventoryOperation.giveItemStack(player, stack);
    }

    /**
     * 打开装备界面时调用：校验八槽 + 主手。
     * 主手优先：主手 Wraq 装备先占用其实现类，八槽中同类物品视为重复；
     * 八槽中的非 Wraq 物品、同类重复物品会被移出并退回背包。
     * 例外：胸甲槽中的原版鞘翅视为合法并保留（仅胸甲槽，其它槽位仍退回）。
     * 主手物品本身不做移出处理（主手是玩家当前手持物品，不属于八槽管理范围）。
     *
     * @return 被退回的物品列表（副本）
     */
    public static List<ItemStack> sanitize(Player player) {
        List<ItemStack> returned = new ArrayList<>();
        if (player.level().isClientSide || EquipmentLock.active(player)) {
            return returned;
        }
        Set<Object> claimed = new HashSet<>();
        ItemStack mainHand = player.getMainHandItem();
        if (isWraqEquipment(mainHand)) {
            claimed.add(uniquenessKey(mainHand));
        }
        List<ItemStack> bagItems = PlayerAttributes.getEquipBagSlotItems(player);
        for (int i = 0; i < bagItems.size(); i++) {
            ItemStack stack = bagItems.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (i == SLOT_CHEST && isElytra(stack)) {
                claimed.add(uniquenessKey(stack));
                continue;
            }
            if (isWraqEquipment(stack) && claimed.add(uniquenessKey(stack))) {
                continue;
            }
            clearSlot(player, i);
            ItemStack returnedStack = stack.copy();
            returnToPlayer(player, returnedStack);
            returned.add(returnedStack);
        }
        return returned;
    }

    /**
     * 清空八槽中的指定下标（0-3 四甲，4 副手，5-7 新增三槽）。
     */
    private static void clearSlot(Player player, int index) {
        if (index < 4) {
            EquipmentSlot slot = switch (index) {
                case 0 -> EquipmentSlot.HEAD;
                case 1 -> EquipmentSlot.CHEST;
                case 2 -> EquipmentSlot.LEGS;
                default -> EquipmentSlot.FEET;
            };
            player.setItemSlot(slot, ItemStack.EMPTY);
        } else if (index == 4) {
            player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        } else {
            EquipBagStorage.getContainer(player).setItem(index - 5, ItemStack.EMPTY);
        }
    }
}
