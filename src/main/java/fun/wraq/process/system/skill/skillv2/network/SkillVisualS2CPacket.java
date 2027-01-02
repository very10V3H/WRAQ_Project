package fun.wraq.process.system.skill.skillv2.network;

import fun.wraq.networking.ModNetworking;
import fun.wraq.render.entity.SkillVisualRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;
import java.util.List;
import java.util.function.Supplier;

public record SkillVisualS2CPacket(Kind kind, int id, Vec3 from, Vec3 to, double size, int duration,
                                   List<Vec3> hits) {
    public enum Kind { ORB, FLIGHT, IMPACT, BEAM, ARROW, STOP, BLADE_START, BLADE_HIT, BLADE_END,
        FRACTURE, RIFT, RIFT_PULSE, CASTLE_BEAM, CASTLE_FRACTURE, LIGHTNING, ELECTROCUTE, FROST_WAVE }

    public SkillVisualS2CPacket(Kind kind, int id, Vec3 from, Vec3 to, double size, int duration) {
        this(kind, id, from, to, size, duration, List.of());
    }

    public static void lightning(net.minecraft.world.level.Level level, Vec3 pos, boolean electrocute) {
        if (!(level instanceof net.minecraft.server.level.ServerLevel server)) return;
        var packet = new SkillVisualS2CPacket(electrocute ? Kind.ELECTROCUTE : Kind.LIGHTNING,
                0, pos.add(0, electrocute ? 12 : 36, 0), pos, 1, 9);
        for (var viewer : server.players()) {
            if (viewer.distanceToSqr(pos) <= 192 * 192) ModNetworking.sendToClient(packet, viewer);
        }
    }

    public void send(Player player) {
        ModNetworking.sendToClientsTrackingEntity(this, player);
        ModNetworking.sendToClient(this, player);
    }

    public SkillVisualS2CPacket(FriendlyByteBuf buf) {
        this(buf.readEnum(Kind.class), buf);
    }

    private SkillVisualS2CPacket(Kind kind, FriendlyByteBuf buf) {
        this(kind, buf.readInt(), read(buf), read(buf), buf.readFloat(), buf.readVarInt(),
                kind == Kind.RIFT_PULSE ? buf.readList(SkillVisualS2CPacket::read) : List.of());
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
        if (kind == Kind.RIFT_PULSE) {
            b.writeCollection(hits, (out, pos) -> out.writeDouble(pos.x).writeDouble(pos.y).writeDouble(pos.z));
        }
    }

    public boolean handle(Supplier<NetworkEvent.Context> context) {
        SkillVisualRenderer.receive(this);
        return true;
    }
}
