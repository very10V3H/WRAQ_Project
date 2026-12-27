package fun.wraq.series.nether.equip.mana;

import fun.wraq.render.DeconstructionRayRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;
import java.util.function.Supplier;

/** 持续施法时刷新光束。仅在结算命中时携带碎片中心，客户端独立插值朝向。 */
public record DeconstructionRayS2CPacket(int caster, int tier, List<Vec3> impacts) {
    public DeconstructionRayS2CPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readVarInt(),
                buf.readList(b -> new Vec3(b.readDouble(), b.readDouble(), b.readDouble())));
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(caster);
        buf.writeVarInt(tier);
        buf.writeCollection(impacts, (b, p) -> {
            b.writeDouble(p.x);
            b.writeDouble(p.y);
            b.writeDouble(p.z);
        });
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DeconstructionRayRenderer.receive(this);
    }
}
