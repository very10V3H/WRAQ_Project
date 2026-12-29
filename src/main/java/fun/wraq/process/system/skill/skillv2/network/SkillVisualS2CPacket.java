package fun.wraq.process.system.skill.skillv2.network;

import fun.wraq.networking.ModNetworking;
import fun.wraq.render.entity.SkillVisualRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

public record SkillVisualS2CPacket(Kind kind, int id, Vec3 from, Vec3 to, double size, int duration) {
    public enum Kind { ORB, FLIGHT, IMPACT, BEAM, ARROW, STOP, BLADE_START, BLADE_HIT, BLADE_END }

    public void send(Player player) {
        ModNetworking.sendToClientsTrackingEntity(this, player);
        ModNetworking.sendToClient(this, player);
    }

    public SkillVisualS2CPacket(FriendlyByteBuf buf) {
        this(buf.readEnum(Kind.class), buf.readInt(), read(buf), read(buf), buf.readFloat(), buf.readVarInt());
    }

    private static Vec3 read(FriendlyByteBuf b) {
        return new Vec3(b.readDouble(), b.readDouble(), b.readDouble());
    }

    public void write(FriendlyByteBuf b) {
        b.writeEnum(kind).writeInt(id);
        b.writeDouble(from.x).writeDouble(from.y).writeDouble(from.z);
        b.writeDouble(to.x).writeDouble(to.y).writeDouble(to.z);
        b.writeFloat((float) size);
        b.writeVarInt(duration);
    }

    public boolean handle(Supplier<NetworkEvent.Context> context) {
        SkillVisualRenderer.receive(this);
        return true;
    }
}
