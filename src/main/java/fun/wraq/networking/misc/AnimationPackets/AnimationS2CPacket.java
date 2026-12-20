package fun.wraq.networking.misc.AnimationPackets;

import fun.wraq.process.func.DelayOperationWithAnimation;
import fun.wraq.render.entity.PlayerActionAnimation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class AnimationS2CPacket {
    private final int playerId;
    private final String animationId;
    private final int lastTick;
    private final float speed;
    private final float yaw;

    public AnimationS2CPacket(int playerID, String animationId, int lastTick, float speed) {
        this(playerID, animationId, lastTick, speed, Float.NaN);
    }

    public AnimationS2CPacket(int playerID, String animationId, int lastTick, float speed, float yaw) {
        this.yaw = yaw;
        this.playerId = playerID;
        this.animationId = animationId;
        this.lastTick = lastTick;
        this.speed = speed;
    }

    public AnimationS2CPacket(FriendlyByteBuf buf) {
        this.playerId = buf.readInt();
        this.animationId = buf.readUtf();
        this.lastTick = buf.readInt();
        this.speed = buf.readFloat();
        this.yaw = buf.isReadable() ? buf.readFloat() : Float.NaN;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.playerId);
        buf.writeUtf(this.animationId);
        buf.writeInt(this.lastTick);
        buf.writeFloat(this.speed);
        if (Float.isFinite(yaw)) buf.writeFloat(yaw);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            var localPlayer = Minecraft.getInstance().player;
            if (localPlayer == null) {
                return;
            }
            Entity entity = localPlayer.level().getEntity(playerId);
            if (entity instanceof AbstractClientPlayer player
                    && PlayerActionAnimation.play(player, animationId, speed, yaw)
                    && player == localPlayer
                    && !DelayOperationWithAnimation.Animation.equipRotate.equals(animationId)) {
                DelayOperationWithAnimation.clientPlayerAnimationPlayingLeftTick = lastTick;
            }
        });
        return true;
    }
}
