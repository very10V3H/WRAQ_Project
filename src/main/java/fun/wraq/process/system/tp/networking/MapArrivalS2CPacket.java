package fun.wraq.process.system.tp.networking;

import fun.wraq.process.system.bgm.InventoryMusic;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record MapArrivalS2CPacket(boolean changedRegion, boolean wasFighting, boolean newCombat) {
    public MapArrivalS2CPacket(FriendlyByteBuf buf) {
        this(buf.readBoolean(), buf.readBoolean(), buf.readBoolean());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeBoolean(changedRegion);
        buf.writeBoolean(wasFighting);
        buf.writeBoolean(newCombat);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        if (newCombat) InventoryMusic.onCombatAfterArrival();
        else InventoryMusic.onMapArrival(changedRegion, wasFighting);
        context.get().setPacketHandled(true);
    }
}
