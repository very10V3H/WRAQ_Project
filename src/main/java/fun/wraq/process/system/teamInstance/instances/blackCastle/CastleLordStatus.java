package fun.wraq.process.system.teamInstance.instances.blackCastle;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/** 按 Boss 条 UUID 关联，队员无需加载城主所在区块。 */
public record CastleLordStatus(UUID bar, int mages, int guards, int phase, long castEnd) {
    public static int channelTicks(int phase) {
        return phase == 3 ? 10 : 20;
    }
    public static final int HEAL_PER_MAGE = 200;
    public static final int RESIST_PER_GUARD = 30;

    private static CastleLordStatus client;

    public CastleLordStatus(FriendlyByteBuf buf) {
        this(buf.readUUID(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readLong());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(bar).writeVarInt(mages).writeVarInt(guards).writeVarInt(phase).writeLong(castEnd);
    }

    public boolean handle(Supplier<NetworkEvent.Context> context) {
        client = this;
        return true;
    }

    public static CastleLordStatus forBar(UUID id) {
        return client != null && client.bar.equals(id) ? client : null;
    }
}
