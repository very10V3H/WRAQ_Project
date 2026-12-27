package fun.wraq.render.gui.equipbag;

import com.mojang.datafixers.util.Pair;
import fun.wraq.process.system.equipbag.EquipmentLock;
import fun.wraq.networking.ModNetworking;
import fun.wraq.process.system.equipbag.EquipBagRules;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.jetbrains.annotations.Nullable;

/**
 * AI-Generated, 2026-11-29
 * 八槽装备界面的槽位：四甲（0-3）、副手（4）、新增三槽（5-7）。
 * 放置校验交给核心 {@link EquipBagRules}，空槽不绘制任何剪影/材质。
 */
public class EquipBagSlot extends Slot {

    private final Player player;
    private final int logicalIndex;
    @Nullable
    private final EquipmentSlot equipmentSlot;

    public EquipBagSlot(Container container, int containerSlot, int logicalIndex, Player player, int x, int y) {
        super(container, containerSlot, x, y);
        this.player = player;
        this.logicalIndex = logicalIndex;
        this.equipmentSlot = equipmentSlotOf(logicalIndex);
    }

    @Nullable
    private static EquipmentSlot equipmentSlotOf(int logicalIndex) {
        return switch (logicalIndex) {
            case EquipBagRules.SLOT_HEAD -> EquipmentSlot.HEAD;
            case EquipBagRules.SLOT_CHEST -> EquipmentSlot.CHEST;
            case EquipBagRules.SLOT_LEGS -> EquipmentSlot.LEGS;
            case EquipBagRules.SLOT_FEET -> EquipmentSlot.FEET;
            default -> null;
        };
    }

    public int getLogicalIndex() {
        return this.logicalIndex;
    }

    /**
     * 四甲槽沿用 Curios 原始槽位的底层索引（玩家库存 36..39），
     * 但替换成普通 Slot 后需要补上原 ArmorSlot 的装备事件通知。
     */
    @Override
    public void set(ItemStack stack) {
        if (this.equipmentSlot != null) {
            ItemStack oldStack = this.getItem();
            super.set(stack);
            this.player.onEquipItem(this.equipmentSlot, oldStack, stack);
            if (this.logicalIndex == EquipBagRules.SLOT_HEAD && !this.player.level().isClientSide) {
                // 客户端头盔槽的物品数据会被 Curios 重建流程清掉，这里单独同步给界面做兜底渲染。
                ModNetworking.sendToClient(new SyncEquipBagHeadS2CPacket(stack), this.player);
            }
            return;
        }
        super.set(stack);
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        if (stack.isEmpty() || this.player == null) {
            return false;
        }
        // 八槽语义一致：只允许 Wraq 装备（饰品除外），且八槽 + 主手内同类不能重复。
        // 不再按原版 EquipmentSlot 额外限制，武器/防具可放入任意八槽。
        return EquipBagRules.canPlaceInSlot(this.player, stack, this.logicalIndex) && !EquipmentLock.blocked(player);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    /**
     * 返回 null 以抑制原版空槽剪影（四甲头盔/胸甲等图标、副手盾牌图标）。
     */
    @Override
    @Nullable
    public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
        return null;
    }

    @Override
    public boolean mayPickup(Player player) {
        if (EquipmentLock.blocked(player)) return false;
        ItemStack stack = this.getItem();
        if (this.equipmentSlot != null && !stack.isEmpty() && !player.isCreative()
                && EnchantmentHelper.hasBindingCurse(stack)) {
            return false;
        }
        return super.mayPickup(player);
    }
}
