package fun.wraq.process.system.tp.networking;

import fun.wraq.process.system.tp.WaypointTeleportHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record BossTeleportRequest(ResourceLocation dimension, BlockPos marker) {
    public BossTeleportRequest(FriendlyByteBuf buf) {
        this(buf.readResourceLocation(), buf.readBlockPos());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeResourceLocation(dimension);
        buf.writeBlockPos(marker);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        var player = context.get().getSender();
        if (player != null && player.isAlive()) WaypointTeleportHandler.requestBoss(player, dimension, marker);
    }
}
