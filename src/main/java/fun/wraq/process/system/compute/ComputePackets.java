package fun.wraq.process.system.compute;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public final class ComputePackets {
    public record Request(int action, int id, int amount) {
        public Request(FriendlyByteBuf buf) {
            this(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
        }

        public void write(FriendlyByteBuf buf) {
            buf.writeVarInt(action).writeVarInt(id).writeVarInt(amount);
        }

        public void handle(Supplier<NetworkEvent.Context> context) {
            OriginCompute.request(context.get().getSender(), action, id, amount);
        }
    }

    public record State(CompoundTag tag) {
        public State(FriendlyByteBuf buf) {
            this(buf.readNbt());
        }

        public void write(FriendlyByteBuf buf) {
            buf.writeNbt(tag);
        }

        public void handle(Supplier<NetworkEvent.Context> context) {
            ComputeScreen.receive(tag);
        }
    }
}
