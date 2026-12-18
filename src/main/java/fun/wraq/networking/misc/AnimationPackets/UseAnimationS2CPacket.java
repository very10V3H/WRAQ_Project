package fun.wraq.networking.misc.AnimationPackets;

import fun.wraq.process.func.DelayOperationWithAnimation;
import fun.wraq.render.entity.PlayerActionAnimation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class UseAnimationS2CPacket {
    private final int playerId;
    private final int count;

    public UseAnimationS2CPacket(int playerID, int count) {
        this.playerId = playerID;
        this.count = count;
    }

    public UseAnimationS2CPacket(FriendlyByteBuf buf) {
        this.playerId = buf.readInt();
        this.count = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.playerId);
        buf.writeInt(this.count);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            var level = Minecraft.getInstance().level;
            if (level == null || !(level.getEntity(playerId) instanceof AbstractClientPlayer player)) {
                return;
            }
            switch (count) {
                case 0 -> PlayerActionAnimation.play(player, DelayOperationWithAnimation.Animation.skill, 1.0F);
                case 1 -> PlayerActionAnimation.play(player, "test_attack2", 1.0F);
                case 2 -> PlayerActionAnimation.play(player, "test_attack3", 1.0F);
            }
        });
        return true;
    }
}
