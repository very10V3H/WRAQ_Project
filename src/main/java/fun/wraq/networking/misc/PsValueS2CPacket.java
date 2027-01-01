package fun.wraq.networking.misc;

import fun.wraq.process.system.reason.Reason;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class PsValueS2CPacket {
    private final int reasonValue;

    private final String nextRecovery;
    private final String nextReset;

    public PsValueS2CPacket(int reasonValue, String nextRecovery, String nextReset) {
        this.reasonValue = reasonValue;
        this.nextRecovery = nextRecovery;
        this.nextReset = nextReset;
    }

    public PsValueS2CPacket(FriendlyByteBuf buf) {
        this(buf.readInt(), buf.isReadable() ? buf.readUtf(32) : "待同步",
                buf.isReadable() ? buf.readUtf(32) : "待同步");
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.reasonValue);
        buf.writeUtf(nextRecovery, 32);
        buf.writeUtf(nextReset, 32);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            Reason.clientReasonValue = this.reasonValue;
            Reason.clientNextRecovery = nextRecovery;
            Reason.clientNextReset = nextReset;
        });
        return true;
    }
}
