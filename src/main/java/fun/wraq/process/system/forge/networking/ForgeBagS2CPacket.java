package fun.wraq.process.system.forge.networking;

import fun.wraq.common.util.ClientUtils;
import fun.wraq.networking.ModNetworking;
import fun.wraq.process.system.equipbag.EquipBagStorage;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;
import java.util.function.Supplier;

/** 锻造界面没有容器同步，打开时和消耗装备后由服务端发送额外槽位。 */
public record ForgeBagS2CPacket(boolean open, List<ItemStack> stacks) {
    public static void send(ServerPlayer player, boolean open) {
        ModNetworking.sendToClient(new ForgeBagS2CPacket(open,
                EquipBagStorage.getStacks(player).stream().map(ItemStack::copy).toList()), player);
    }

    public ForgeBagS2CPacket(FriendlyByteBuf buf) {
        this(buf.readBoolean(), buf.readList(FriendlyByteBuf::readItem));
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(open);
        buf.writeCollection(stacks, FriendlyByteBuf::writeItem);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        supplier.get().enqueueWork(() -> {
            var player = Minecraft.getInstance().player;
            if (player == null) return;
            EquipBagStorage.updateClientStacks(player, stacks);
            if (open) ClientUtils.clientScreenSetFlag = 4;
        });
        return true;
    }
}
