package fun.wraq.networking.misc.AnimationPackets;

import fun.wraq.common.util.ClientUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class RollingS2CPacket {
    private final double Rate;

    private final float movementYaw;

    private final boolean airborne;

    public RollingS2CPacket(double rate, float movementYaw, boolean airborne) {
        this.airborne = airborne;
        this.Rate = rate;
        this.movementYaw = movementYaw;
    }

    public RollingS2CPacket(FriendlyByteBuf buf) {
        this(buf.readDouble(), buf.readFloat(), buf.isReadable() && buf.readBoolean());
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeDouble(this.Rate);
        buf.writeFloat(movementYaw);
        buf.writeBoolean(airborne);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ClientUtils.RollingFlag = true;
            ClientUtils.RollingRate = Rate;
            ClientUtils.rollingAirborne = airborne;
            ClientUtils.rollingYaw = movementYaw;
        });
        return true;
    }
}
