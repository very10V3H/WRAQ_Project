package fun.wraq.process.system.forge.networking;

import fun.wraq.events.core.BlockEvent;
import fun.wraq.networking.ModNetworking;
import fun.wraq.networking.misc.TeamPackets.ScreenSetS2CPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * AI-Generated, 2026-10-31
 * 从锻造台 GUI 打开锻造装备界面；由服务端关闭容器后再切换界面，
 * 避免客户端 closeContainer() 把鼠标重新抓回准星。
 */
public class OpenForgeScreenC2SPacket {

    public OpenForgeScreenC2SPacket() {
    }

    public OpenForgeScreenC2SPacket(FriendlyByteBuf buf) {
    }

    public void toBytes(FriendlyByteBuf buf) {
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) {
                return;
            }
            BlockEvent.removePlayerLimit(player);
            player.closeContainer();
            ModNetworking.sendToClient(new ScreenSetS2CPacket(4), player);
        });
        return true;
    }
}
