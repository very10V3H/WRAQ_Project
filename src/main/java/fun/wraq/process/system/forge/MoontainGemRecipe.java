package fun.wraq.process.system.forge;

import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.Utils;
import fun.wraq.items.forge.WraqForge;
import fun.wraq.process.func.item.InventoryOperation;
import fun.wraq.process.system.equipbag.EquipBagStorage;
import fun.wraq.series.gems.MoontainGem;
import fun.wraq.series.gems.WraqGem;
import fun.wraq.series.moontain.equip.MoontainEquip;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class MoontainGemRecipe {
    public static final int COST = 16;

    public record Choice(boolean bag, int slot, ItemStack source) {
        public ItemStack request() {
            ItemStack request = MoontainGem.create(source);
            CompoundTag tag = request.getOrCreateTagElement(Utils.MOD_ID);
            tag.putBoolean("bag", bag);
            tag.putInt("slot", slot);
            tag.putInt("quality", ForgeEquipUtils.getEquipForgeQuality(source));
            tag.putInt("level", ForgeEquipUtils.getForgeLevel(source));
            return request;
        }

        public boolean current(Player player) {
            Container container = bag ? EquipBagStorage.getContainer(player) : player.getInventory();
            ItemStack actual = container.getItem(slot);
            if (!actual.is(source.getItem()) || !ForgeMaterials.usable(player, actual, source.getItem())) return false;
            return matches(request(), actual) && socketed() == (WraqGem.lastOccupiedSocket(actual.getTagElement(Utils.MOD_ID)) > 0);
        }

        public boolean socketed() {
            return WraqGem.lastOccupiedSocket(source.getTagElement(Utils.MOD_ID)) > 0;
        }
    }

    public static List<Choice> choices(Player player) {
        List<Choice> result = new ArrayList<>();
        for (Container container : List.of(player.getInventory(), EquipBagStorage.getContainer(player))) {
            for (int i = 0; i < container.getContainerSize(); i++) {
                ItemStack stack = container.getItem(i);
                if (stack.getItem() instanceof MoontainEquip && ForgeMaterials.usable(player, stack, stack.getItem())) {
                    result.add(new Choice(container != player.getInventory(), i, stack.copy()));
                }
            }
        }
        return result;
    }

    public static ItemStack crystals() {
        return new ItemStack(ModItems.COMPLETE_GEM.get(), COST);
    }

    // Hovering an equipment stack can change its display tag on the client.
    private static boolean matches(ItemStack request, ItemStack source) {
        CompoundTag tag = request.getTagElement(Utils.MOD_ID);
        var expected = MoontainGem.read(request);
        var actual = MoontainGem.read(MoontainGem.create(source));
        return tag != null && expected != null && actual != null && expected.source() == actual.source()
                && expected.tier() == actual.tier()
                && tag.getInt("quality") == ForgeEquipUtils.getEquipForgeQuality(source)
                && tag.getInt("level") == ForgeEquipUtils.getForgeLevel(source);
    }

    // The forge packet has already checked the zone. Never use client-supplied stats as output.
    public static void forge(ServerPlayer player, ItemStack request) {
        CompoundTag tag = request.getTagElement(Utils.MOD_ID);
        if (tag == null || !tag.contains("slot") || !tag.contains("quality") || !tag.contains("level")) return;
        boolean bag = tag.getBoolean("bag");
        int slot = tag.getInt("slot");
        Container container = bag ? EquipBagStorage.getContainer(player) : player.getInventory();
        if (slot < 0 || slot >= container.getContainerSize()) return;
        ItemStack source = container.getItem(slot);
        if (!(source.getItem() instanceof MoontainEquip) || !ForgeMaterials.usable(player, source, source.getItem())
                || !matches(request, source)) {
            WraqForge.sendFormatMSG(player, Component.literal("装备已变化，请重新选择望山装备。"));
            return;
        }
        if (WraqGem.lastOccupiedSocket(source.getTagElement(Utils.MOD_ID)) > 0) {
            WraqForge.sendFormatMSG(player, Component.literal("请先拆下原装备上的宝石。"));
            return;
        }
        ForgeMaterials materials = new ForgeMaterials(player, List.of(crystals()));
        if (!player.isCreative() && !materials.missing().isEmpty()) {
            WraqForge.sendFormatMSG(player, Component.literal("锻造望山宝石需要水晶 ×" + COST));
            return;
        }
        ItemStack result = MoontainGem.create(source);
        var stats = MoontainGem.read(result);
        if (stats == null) return;
        materials.selectEquipment(container, slot);
        materials.consume();
        InventoryOperation.giveItemStack(player, result);
        WraqForge.sendFormatMSG(player, Component.literal("已锻造望山宝石 · ").append(stats.origin()));
    }
}
