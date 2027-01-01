package fun.wraq.render.gui.blocks;

import fun.wraq.blocks.blocks.brew.BrewPlan;
import fun.wraq.blocks.blocks.brew.BrewPlan.Mode;
import fun.wraq.blocks.blocks.brew.BrewingNote;
import fun.wraq.common.Compute;
import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.registry.ModBlocks;
import fun.wraq.process.system.xp.MyExpSystem;
import fun.wraq.render.gui.testAndHelper.ModMenuTypes;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class BrewingMenu extends AbstractContainerMenu {
    public static final int DURATION = 40;
    public static final int MAX_BATCH = 4;
    // Vanilla menu buttons are signed bytes. 0..79 select a recipe, 80..99 configure the batch.
    private static final int CONFIG = 80;
    private final SimpleContainerData data = new SimpleContainerData(3 + BrewingNote.Keys.ALL.size() * 2);
    private final Inventory inventory;
    private final BlockPos pos;
    private final ContainerLevelAccess access;
    private Mode mode = Mode.BREW;
    private int amount = 1;
    private BrewPlan pending;
    private long started;

    public BrewingMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory, buf.readBlockPos());
    }

    public BrewingMenu(int id, Inventory inventory, BlockPos pos) {
        super(ModMenuTypes.BREWING_MENU.get(), id);
        this.inventory = inventory;
        this.pos = pos;
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);
        // Synchronize the inventory while this menu is open, without exposing movable slots.
        for (int i = 0; i < inventory.items.size(); i++) {
            addSlot(new Slot(inventory, i, -1000, -1000) {
                @Override public boolean isActive() { return false; }
            });
        }
        if (!inventory.player.level().isClientSide) syncExperience();
        addDataSlots(data);
    }

    private void syncExperience() {
        data.set(1, BrewingNote.level(inventory.player));
        CompoundTag exp = inventory.player.getPersistentData().getCompound(BrewingNote.DATA);
        // Menu data uses signed shorts on the wire.
        for (int i = 0; i < BrewingNote.Keys.ALL.size(); i++) {
            int value = exp.getInt(BrewingNote.Keys.ALL.get(i));
            data.set(3 + i * 2, value & 0xffff);
            data.set(4 + i * 2, value >>> 16);
        }
    }

    public int experience(int i) {
        return (data.get(3 + i * 2) & 0xffff) | (data.get(4 + i * 2) << 16);
    }

    public Mode activeMode() { return Mode.values()[data.get(2) / CONFIG / MAX_BATCH]; }
    public int activeAmount() { return data.get(2) / CONFIG % MAX_BATCH + 1; }
    public int activeIndex() { return data.get(2) % CONFIG; }
    public int rank() { return data.get(1); }
    public int progress() { return data.get(0); }

    public static int configure(Mode mode, int amount) {
        return CONFIG + mode.ordinal() * MAX_BATCH + amount - 1;
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (player != inventory.player || player.level().isClientSide || pending != null
                || button < 0 || !stillValid(player)) return false;
        if (button >= CONFIG) {
            int group = (button - CONFIG) / MAX_BATCH;
            if (group >= Mode.values().length) return false;
            mode = Mode.values()[group];
            amount = (button - CONFIG) % MAX_BATCH + 1;
            return true;
        }
        if (button >= BrewPlan.list(mode).size()) return false;
        BrewPlan plan = BrewPlan.list(mode).get(button);
        if (BrewingNote.level(player) < plan.requiredLevel() || !plan.available(inventory, amount)
                || !plan.hasRoom(inventory, amount)) return false;
        pending = plan;
        started = player.level().getGameTime();
        // Keep the mode, batch size and recipe index atomic across menu sync packets.
        data.set(2, (configure(mode, amount) - CONFIG) * CONFIG + button);
        data.set(0, 1);
        return true;
    }

    @Override
    public void broadcastChanges() {
        Player player = inventory.player;
        if (pending != null && player.containerMenu == this) {
            long elapsed = player.level().getGameTime() - started;
            if (elapsed >= DURATION) {
                BrewPlan plan = pending;
                pending = null;
                data.set(0, 0);
                if (stillValid(player) && player.isAlive() && BrewingNote.level(player) >= plan.requiredLevel()
                        && plan.available(inventory, amount) && plan.hasRoom(inventory, amount)) {
                    finish(player, plan);
                }
            } else data.set(0, Math.max(1, (int) elapsed));
        }
        super.broadcastChanges();
    }

    private void finish(Player player, BrewPlan plan) {
        boolean saved = false;
        if (plan.recipe() != null) {
            BrewingNote.award(player, plan.recipe(), amount);
            syncExperience();
            saved = player.getRandom().nextInt(100) < rank() * 5;
        }
        for (var cost : plan.costs(amount).entrySet()) {
            if (saved && cost.getKey() != plan.input()) continue;
            int left = cost.getValue();
            for (ItemStack stack : inventory.items) {
                if (!stack.is(cost.getKey())) continue;
                int take = Math.min(left, stack.getCount());
                stack.shrink(take);
                left -= take;
                if (left == 0) break;
            }
        }
        inventory.setChanged();
        inventory.placeItemBackInInventory(new ItemStack(plan.output(), amount));
        if (saved) {
            Compute.sendFormatMSG(player, Component.literal("酿造").withStyle(CustomStyle.styleOfBrew),
                    Component.literal("本次酿造节省了配料，并获得额外经验。"));
            MyExpSystem.givePercentExpToPlayer(player, 0.02, PlayerAttributes.expUp(player), player.experienceLevel);
        }
        player.level().playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.7f, 1);
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {}

    @Override
    public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }

    @Override
    public boolean stillValid(Player player) {
        return access.evaluate((level, blockPos) -> player.level() == level, false)
                && stillValid(access, player, ModBlocks.BREWING_BLOCK.get());
    }
}
