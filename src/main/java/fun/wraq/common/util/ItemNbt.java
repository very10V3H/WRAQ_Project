package fun.wraq.common.util;

import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.equip.WraqCurios;
import fun.wraq.common.equip.WraqMainHandEquip;
import fun.wraq.common.equip.WraqOffHandItem;
import fun.wraq.common.equip.WraqPickaxe;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * AI-Generated, 2026-12-13
 * <p>
 * vmd 命名空间 NBT 的统一访问入口。
 * <p>
 * {@link ItemStack#getOrCreateTagElement(String)} 在 tag 不存在时会写入空 {@code vmd:{}}，
 * 导致物品 NBT 不一致而无法堆叠；因此只读场景一律使用 {@link #vmd(ItemStack)}，
 * 只有确实要写入数据时才使用 {@link #vmdOrCreate(ItemStack)}。
 */
public final class ItemNbt {

    private ItemNbt() {
    }

    /**
     * 只读：不存在返回 null，绝不创建
     */
    public static CompoundTag vmd(ItemStack stack) {
        return stack.getTagElement(Utils.MOD_ID);
    }

    /**
     * 仅写入时使用
     */
    public static CompoundTag vmdOrCreate(ItemStack stack) {
        return stack.getOrCreateTagElement(Utils.MOD_ID);
    }

    /**
     * 清理空 vmd 与空根 tag
     */
    public static void normalize(ItemStack stack) {
        CompoundTag vmd = stack.getTagElement(Utils.MOD_ID);
        if (vmd != null && vmd.isEmpty()) {
            stack.removeTagKey(Utils.MOD_ID);
        }
        CompoundTag root = stack.getTag();
        if (root != null && root.isEmpty()) {
            stack.setTag(null);
        }
    }

    /**
     * 非装备一律去掉 HideFlags（旧版本 hideTooltipPart 留下的）
     */
    public static void stripMaterialHideFlags(ItemStack stack) {
        if (isEquipment(stack)) return;
        CompoundTag root = stack.getTag();
        if (root != null && root.contains("HideFlags")) {
            root.remove("HideFlags");
            if (root.isEmpty()) stack.setTag(null);
        }
    }

    /**
     * 装备判定：按项目现有装备基类判断
     */
    public static boolean isEquipment(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof WraqMainHandEquip
                || item instanceof WraqArmor
                || item instanceof WraqCurios
                || item instanceof WraqOffHandItem
                || item instanceof WraqPickaxe;
    }
}
