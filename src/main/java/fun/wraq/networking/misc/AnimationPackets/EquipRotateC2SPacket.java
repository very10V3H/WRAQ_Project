package fun.wraq.networking.misc.AnimationPackets;

import fun.wraq.networking.ModNetworking;
import fun.wraq.process.func.DelayOperationWithAnimation;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * AI-Generated, 2026-12-12
 * 玩家切换到 WraqMainHandEquip 武器时由客户端发起的“转动手持物品”动画请求。
 * 服务端校验后将 equip_rotate_0 动画广播给同维度 48 格内的玩家。
 */
public class EquipRotateC2SPacket {

    public EquipRotateC2SPacket() {}

    public EquipRotateC2SPacket(FriendlyByteBuf buf) {}

    public void toBytes(FriendlyByteBuf buf) {}

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) return;
            if (player.getServer() == null) return;
            player.getServer().getPlayerList().getPlayers().stream()
                    .filter(serverPlayer -> serverPlayer.level().equals(player.level())
                            && serverPlayer.distanceTo(player) <= 48)
                    .forEach(serverPlayer -> ModNetworking.sendToClient(
                            new AnimationS2CPacket(player.getId(),
                                    DelayOperationWithAnimation.Animation.equipRotate, 13, 1.0F)
                            , serverPlayer));
        });
        return true;
    }
}
