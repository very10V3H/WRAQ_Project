package fun.wraq.process.system.equipbag;

import fun.wraq.common.Compute;
import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.equip.impl.ActiveItem;
import fun.wraq.common.util.Utils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record EquipActiveRequest(int slot, int itemId) {
    public EquipActiveRequest(FriendlyByteBuf buf) {
        this(buf.readUnsignedByte(), buf.readVarInt());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeByte(slot);
        buf.writeVarInt(itemId);
    }

    public static String name(Player player, ItemStack stack) {
        if (!(stack.getItem() instanceof ActiveItem active) || !EquipBagRules.isWraqEquipment(stack)
                || Utils.levelRequire.getOrDefault(stack.getItem(), 0) > player.experienceLevel) return "";
        return active.equipActiveName();
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player == null || !player.isAlive() || player.isSpectator()) return;
        var slots = PlayerAttributes.getEquipBagSlotItems(player);
        if (slot < 0 || slot >= slots.size()) return;
        ItemStack stack = slots.get(slot);
        if (Item.getId(stack.getItem()) != itemId || name(player, stack).isEmpty()
                || !EquipBagRules.canPlaceInSlot(player, stack, slot)) return;
        // 复用主动物品的沉默、冷却、等级、法力与释放后处理。
        Compute.use(player, stack.getItem());
    }
}
