package fun.wraq.render.hud.networking;

import fun.wraq.common.util.ClientUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class PlayerIsInBattleS2CPacket {

    private final boolean isInBattle;
    private final boolean inTower;

    public PlayerIsInBattleS2CPacket(boolean isInBattle) {
        this(isInBattle, false);
    }

    public PlayerIsInBattleS2CPacket(boolean isInBattle, boolean inTower) {
        this.inTower = inTower;
        this.isInBattle = isInBattle;
    }

    public PlayerIsInBattleS2CPacket(FriendlyByteBuf buf) {
        this(buf.readBoolean(), buf.isReadable() && buf.readBoolean());
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(isInBattle);
        buf.writeBoolean(inTower);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ClientUtils.isInBattle = isInBattle;
            ClientUtils.inTower = inTower;
        });
        return true;
    }
}
