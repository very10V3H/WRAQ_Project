package fun.wraq.process.system.smelt;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SmeltRequestC2SPacket {

    private final int index;
    private final int slot;
    private final ItemStack expected;

    public SmeltRequestC2SPacket(int index) {
        this(index, -1, ItemStack.EMPTY);
    }

    public SmeltRequestC2SPacket(int index, int slot, ItemStack expected) {
        this.index = index;
        this.slot = slot;
        this.expected = expected;
    }

    public SmeltRequestC2SPacket(FriendlyByteBuf buf) {
        this.index = buf.readInt();
        this.slot = buf.isReadable() ? buf.readInt() : -1;
        this.expected = slot == -1 ? ItemStack.EMPTY : buf.readItem();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(index);
        if (slot != -1) {
            buf.writeInt(slot);
            buf.writeItem(expected);
        }
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            if (context.getSender() == null) return;
            SmeltRecipe.createSmeltProcess(context.getSender(), index, slot, expected);
            Smelt.sendDataToClient(context.getSender());
        });
        return true;
    }
}
