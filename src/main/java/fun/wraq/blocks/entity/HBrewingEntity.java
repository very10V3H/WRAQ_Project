package fun.wraq.blocks.entity;

import fun.wraq.blocks.blocks.brew.BrewingNote;
import fun.wraq.common.util.Utils;
import fun.wraq.render.gui.blocks.BrewingMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;

public class HBrewingEntity extends BlockEntity implements MenuProvider {
    // Only used to recover contents saved by the previous slot-based workstation.
    private final ItemStackHandler legacy = new ItemStackHandler(11);

    public HBrewingEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HBrewing_BLOCK_ENTITY.get(), pos, state);
    }

    public static int BrewingLevel(ItemStack stack) {
        return BrewingNote.rank(stack.getOrCreateTagElement(Utils.MOD_ID));
    }

    @Override
    public Component getDisplayName() {
        return Component.literal("酿造台");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        for (int slot = 0; slot < legacy.getSlots(); slot++) {
            ItemStack stack = legacy.extractItem(slot, Integer.MAX_VALUE, false);
            if (stack.isEmpty()) continue;
            player.getInventory().placeItemBackInInventory(stack);
            setChanged();
        }
        BrewingNote.importNotes(player);
        return new BrewingMenu(id, inventory, worldPosition);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        tag.put("inventory", legacy.serializeNBT());
        super.saveAdditional(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("inventory")) legacy.deserializeNBT(tag.getCompound("inventory"));
    }

    public void drops() {
        SimpleContainer inventory = new SimpleContainer(legacy.getSlots());
        for (int i = 0; i < legacy.getSlots(); i++) {
            inventory.setItem(i, legacy.extractItem(i, Integer.MAX_VALUE, false));
        }
        Containers.dropContents(level, worldPosition, inventory);
    }
}
