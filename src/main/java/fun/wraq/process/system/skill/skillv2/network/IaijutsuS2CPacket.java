package fun.wraq.process.system.skill.skillv2.network;

import fun.wraq.networking.ModNetworking;
import fun.wraq.render.entity.IaijutsuClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

public record IaijutsuS2CPacket(int player, int ticks, Vec3 origin, Vec3 direction,
                               double distance, double radius, double travel) {
    public static final int START = -1, STOP = -2, BOW_START = -3, MANA_START = -4, FIST_START = -5;

    public static void pose(Player p, boolean start, int profession) {
        int begin = switch (profession) {
            case 1 -> BOW_START;
            case 2 -> MANA_START;
            case 3 -> FIST_START;
            default -> START;
        };
        new IaijutsuS2CPacket(p.getId(), start ? begin : STOP, Vec3.ZERO, Vec3.ZERO, 0, 0, 0).send(p);
    }

    public void send(Player p) {
        ModNetworking.sendToClientsTrackingEntity(this, p);
        ModNetworking.sendToClient(this, p);
    }

    public IaijutsuS2CPacket(FriendlyByteBuf b) {
        this(b.readVarInt(), b.readByte(), new Vec3(b.readDouble(), b.readDouble(), b.readDouble()),
                new Vec3(b.readFloat(), b.readFloat(), b.readFloat()), b.readFloat(), b.readFloat(), b.readFloat());
    }

    public void write(FriendlyByteBuf b) {
        b.writeVarInt(player).writeByte(ticks);
        b.writeDouble(origin.x).writeDouble(origin.y).writeDouble(origin.z);
        b.writeFloat((float) direction.x).writeFloat((float) direction.y).writeFloat((float) direction.z);
        b.writeFloat((float) distance).writeFloat((float) radius).writeFloat((float) travel);
    }

    public boolean handle(Supplier<NetworkEvent.Context> ctx) {
        IaijutsuClient.receive(this);
        return true;
    }
}
