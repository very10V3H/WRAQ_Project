package fun.wraq.networking.misc.MasteryPackets;

import fun.wraq.process.system.mastery.MasteryEffectId;
import fun.wraq.render.hud.main.MasteryHud;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;
import java.util.function.Supplier;

/** End times use the same clock as ServerTickS2CPacket. */
public record MasteryHudS2CPacket(List<Entry> entries) {
    public enum Mode { READY, ACTIVE, ACTIVE_READY, COOLDOWN, STACKS, FULL, CHARGE, BONUS }

    public record Entry(MasteryEffectId id, Mode mode, long end, int duration, int value) {
        private Entry(FriendlyByteBuf buf) {
            this(buf.readEnum(MasteryEffectId.class), buf.readEnum(Mode.class),
                    buf.readVarLong(), buf.readVarInt(), buf.readVarInt());
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeEnum(id).writeEnum(mode).writeVarLong(end).writeVarInt(duration).writeVarInt(value);
        }
    }

    public MasteryHudS2CPacket(FriendlyByteBuf buf) {
        this(buf.readList(Entry::new));
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeCollection(entries, (out, entry) -> entry.write(out));
    }

    public boolean handle(Supplier<NetworkEvent.Context> context) {
        MasteryHud.update(entries);
        return true;
    }
}
