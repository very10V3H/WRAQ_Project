package fun.wraq.render.gui.equipbag;

import fun.wraq.networking.ModNetworking;
import fun.wraq.process.system.equipbag.EquipBagContainer;
import fun.wraq.process.system.equipbag.EquipBagRules;
import fun.wraq.process.system.equipbag.EquipBagStorage;
import fun.wraq.render.gui.testAndHelper.ModMenuTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.common.inventory.container.CuriosContainerV2;

/**
 * AI-Generated, 2026-11-29
 * 按 E 打开的玩家背包界面：复用 Curios 的 V2 容器（原版背包/合成/四甲/副手/饰品面板），
 * 并把四甲、副手替换为受 {@link EquipBagRules} 约束的槽位，再追加 3 个新增槽位。
 * <p>
 * 槽位下标约定：0 合成结果；1-4 合成网格；5-8 四甲（HEAD/CHEST/LEGS/FEET）；9-35 主背包；
 * 36-44 快捷栏；45 副手；46 起为 Curios 饰品槽；最后 3 个为新增槽位。
 */
public class EquipBagMenu extends CuriosContainerV2 {

    private final EquipBagContainer equipBagContainer;

    public EquipBagMenu(int windowId, Inventory inventory) {
        super(windowId, inventory);
        this.equipBagContainer = EquipBagStorage.getContainer(this.player);
        if (this.player != null && !this.player.level().isClientSide) {
            // 打开界面时由核心逻辑退回非法/重复装备
            EquipBagRules.sanitize(this.player);
        }
        // 重新构建一遍槽位：此时四甲/副手已被替换，并在末尾追加新增三槽
        this.setPage(this.currentPage);
        if (this.player != null && !this.player.level().isClientSide && this.slots.size() > 5) {
            // 与 EquipBagSlot#set 相同，给客户端提供原头盔槽位的显示物品
            ModNetworking.sendToClient(new SyncEquipBagHeadS2CPacket(this.slots.get(5).getItem()), this.player);
        }
    }

    public EquipBagMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory);
    }

    @Override
    public MenuType<?> getType() {
        return ModMenuTypes.EQUIP_BAG_MENU.get();
    }

    @Override
    protected Slot addSlot(Slot slot) {
        // 父类构造期间 this.player 尚未赋值，直接透传，这些槽稍后会被 setPage 重建
        if (this.player != null && slot.container instanceof Inventory inventory
                && slot.getContainerSlot() >= 36 && slot.getContainerSlot() <= 40) {
            int containerSlot = slot.getContainerSlot();
            // 容器槽 39=HEAD, 38=CHEST, 37=LEGS, 36=FEET, 40=副手槽
            int logicalIndex = containerSlot == 40
                    ? EquipBagRules.SLOT_OFFHAND : 39 - containerSlot;
            return super.addSlot(new EquipBagSlot(inventory, containerSlot, logicalIndex, this.player, slot.x, slot.y));
        }
        return super.addSlot(slot);
    }

    @Override
    public void setPage(int page) {
        super.setPage(page);
        // 父类构造期间 equipBagContainer 尚未赋值，等构造完成后再补齐
        if (this.equipBagContainer == null || this.player == null) {
            return;
        }
        for (int i = 0; i < EquipBagStorage.SLOT_COUNT; i++) {
            super.addSlot(new EquipBagSlot(this.equipBagContainer, i, EquipBagRules.SLOT_NEW_START + i,
                    this.player, 77, 8 + 18 * i));
        }
    }

    /**
     * 新增三槽始终追加在最末尾，返回它们的起始下标。
     */
    public int getEquipBagSlotStart() {
        return this.slots.size() - EquipBagStorage.SLOT_COUNT;
    }

    public boolean isEquipBagSlotIndex(int index) {
        return index >= this.getEquipBagSlotStart();
    }

    @Override
    public ItemStack quickMoveStack(Player playerIn, int index) {
        if (index < 0 || index >= this.slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem() || !slot.mayPickup(playerIn)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int newSlotStart = this.getEquipBagSlotStart();
        if (index == 0) { // 合成结果
            if (!this.moveItemStackTo(stack, 9, 45, true)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(stack, original);
        } else if (index >= newSlotStart) { // 新增三槽 -> 玩家背包
            if (!this.moveItemStackTo(stack, 9, 45, false)) {
                return ItemStack.EMPTY;
            }
        } else if (index <= 8) { // 合成网格 / 四甲槽 -> 玩家背包
            if (!this.moveItemStackTo(stack, 9, 45, false)) {
                return ItemStack.EMPTY;
            }
        } else if (index == 45) { // 副手 -> 玩家背包
            if (!this.moveItemStackTo(stack, 9, 45, false)) {
                return ItemStack.EMPTY;
            }
        } else if (index < 46) { // 玩家背包 / 快捷栏
            if (!this.quickMoveFromInventory(stack, index)) {
                return ItemStack.EMPTY;
            }
        } else { // Curios 饰品槽 -> 玩家背包
            if (!this.moveItemStackTo(stack, 9, 45, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(playerIn, stack);
        if (index == 0) {
            playerIn.drop(stack, false);
        }
        return original;
    }

    /**
     * 玩家背包 Shift 点击：依次尝试对应四甲槽、副手槽、其余空装备槽、Curios 饰品槽，最后在背包内换位。
     */
    private boolean quickMoveFromInventory(ItemStack stack, int fromIndex) {
        EquipmentSlot equip = LivingEntity.getEquipmentSlotForItem(stack);
        if (equip.getType() == EquipmentSlot.Type.ARMOR) {
            int armorIndex = 8 - equip.getIndex();
            Slot armorSlot = this.slots.get(armorIndex);
            if (!armorSlot.hasItem() && armorSlot.mayPlace(stack)
                    && this.moveItemStackTo(stack, armorIndex, armorIndex + 1, false)) {
                return true;
            }
        }
        if (EquipBagRules.isWraqEquipment(stack)) {
            if (fun.wraq.process.system.equipbag.EquipmentLock.blocked(player)) return false;
            if (equip == EquipmentSlot.OFFHAND && !this.slots.get(45).hasItem()
                    && this.slots.get(45).mayPlace(stack)
                    && this.moveItemStackTo(stack, 45, 46, false)) {
                return true;
            }
            for (int i = 0; i < this.slots.size(); i++) {
                if (!(this.slots.get(i) instanceof EquipBagSlot target)) continue;
                if (!target.hasItem() && target.mayPlace(stack)
                        && this.moveItemStackTo(stack, i, i + 1, false)) {
                    return true;
                }
            }
        }
        if (!CuriosApi.getItemStackSlots(stack, this.player.level()).isEmpty()
                && this.moveItemStackTo(stack, 46, this.getEquipBagSlotStart(), false)) {
            return true;
        }
        if (fromIndex < 36) {
            return this.moveItemStackTo(stack, 36, 45, false);
        }
        return this.moveItemStackTo(stack, 9, 36, false);
    }
}
