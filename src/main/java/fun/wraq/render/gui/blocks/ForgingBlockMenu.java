package fun.wraq.render.gui.blocks;

import fun.wraq.blocks.entity.ForgingBlockEntity;
import fun.wraq.common.registry.ModBlocks;
import fun.wraq.process.system.equipbag.EquipBagRules;
import fun.wraq.process.system.equipbag.EquipBagStorage;
import fun.wraq.render.gui.equipbag.EquipBagSlot;
import fun.wraq.render.gui.testAndHelper.ModMenuTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.SlotItemHandler;

public class ForgingBlockMenu extends AbstractContainerMenu {
    public final ForgingBlockEntity blockEntity;
    private final Level level;
    private final ContainerData data;

    public ForgingBlockMenu(int id, Inventory inventory, FriendlyByteBuf extraData) {
        this(id, inventory, inventory.player.level().getBlockEntity(extraData.readBlockPos()), new SimpleContainerData(4));
    }

    public ForgingBlockMenu(int id, Inventory inventory, BlockEntity entity, ContainerData data) {
        super(ModMenuTypes.FIRST_MENU.get(), id);
        checkContainerSize(inventory, 5);
        blockEntity = ((ForgingBlockEntity) entity);
        this.level = inventory.player.level();
        this.data = data;
        addPlayerInventory(inventory);
        addPlayerHotbar(inventory);

        this.blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(handler -> {
            this.addSlot(new SlotItemHandler(handler, 0, 33, 15));
            this.addSlot(new SlotItemHandler(handler, 1, 33, 43));
            this.addSlot(new SlotItemHandler(handler, 2, 83, 43));
            this.addSlot(new SlotItemHandler(handler, 3, 135, 15));
            this.addSlot(new SlotItemHandler(handler, 4, 135, 43));
        });

        // 追加在原有 36 个背包槽和 5 个操作槽之后，保持锻造台槽位编号不变。
        var bag = EquipBagStorage.getContainer(inventory.player);
        for (int row = 0; row < 4; row++) {
            int y = PANEL_Y + 18 + row * 18;
            addSlot(new EquipBagSlot(inventory, 39 - row, EquipBagRules.SLOT_HEAD + row,
                    inventory.player, PANEL_X + 11, y));
            if (row < EquipBagStorage.SLOT_COUNT) {
                addSlot(new EquipBagSlot(bag, row, EquipBagRules.SLOT_NEW_START + row,
                        inventory.player, PANEL_X + 29, y));
            } else {
                addSlot(new EquipBagSlot(inventory, 40, EquipBagRules.SLOT_OFFHAND,
                        inventory.player, PANEL_X + 29, y));
            }
        }
        addDataSlots(data);
    }

    public boolean isCrafting() {
        return data.get(0) > 0;
    }

    public int getScaledProgress() {
        int progress = this.data.get(0);
        int maxProgress = this.data.get(1);  // Max Progress
        int progressArrowSize = 26; // This is the height in pixels of your arrow

        return maxProgress != 0 && progress != 0 ? progress * progressArrowSize / maxProgress : 0;
    }

    static final int PANEL_X = 180;
    static final int PANEL_Y = 12;
    static final int PANEL_WIDTH = 56;
    static final int PANEL_HEIGHT = 96;
    static final int STATION_START = 36;
    static final int EQUIPMENT_START = STATION_START + 5;
    private static final int EQUIPMENT_INPUT = STATION_START + 1;

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot source = slots.get(index);
        if (!source.hasItem() || !source.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = source.getItem();
        ItemStack original = stack.copy();
        boolean moved;
        if (index < STATION_START) {
            moved = moveItemStackTo(stack, STATION_START, EQUIPMENT_START, false);
        } else if (index < EQUIPMENT_START) {
            moved = moveItemStackTo(stack, 0, STATION_START, false);
        } else {
            if (slots.get(EQUIPMENT_INPUT).hasItem()) return ItemStack.EMPTY;
            moved = moveItemStackTo(stack, EQUIPMENT_INPUT, EQUIPMENT_INPUT + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) source.set(ItemStack.EMPTY);
        else source.setChanged();
        source.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(level, blockEntity.getBlockPos()), player, ModBlocks.FORGING_BLOCK.get());
    }

    private void addPlayerInventory(Inventory playerInventory) {
        for (int i = 0; i < 3; ++i) {
            for (int l = 0; l < 9; ++l) {
                this.addSlot(new Slot(playerInventory, l + i * 9 + 9, 8 + l * 18, 86 + i * 18));
            }
        }
    }

    private void addPlayerHotbar(Inventory playerInventory) {
        for (int i = 0; i < 9; ++i) {
            this.addSlot(new Slot(playerInventory, i, 8 + i * 18, 144));
        }
    }
}
