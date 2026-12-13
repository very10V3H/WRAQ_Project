package fun.wraq.process.system.skill.skillv2.network;

import fun.wraq.common.util.ClientUtils;
import fun.wraq.render.fist.ClientFistOrbState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * AI-Generated, 2026-12-12
 * 拳术终极「灵环」的环绕灵弹客户端同步包（服务端 -> 客户端）。
 * <p>
 * {@code playerId}：施法者的实体 id；{@code endTick}：灵环结束的服务端 tick，
 * {@code 0} 表示立即结束（持续时间到 / 死亡 / 换维度）。
 * 客户端收到后写入 {@link ClientFistOrbState}，由
 * {@code fun.wraq.render.fist.FistOrbRenderer} 按与服务端完全相同的公式渲染 4 颗灵弹。
 */
public class FistOrbStateS2CPacket {

    private final int playerId;
    private final int endTick;

    public FistOrbStateS2CPacket(int playerId, int endTick) {
        this.playerId = playerId;
        this.endTick = endTick;
    }

    public FistOrbStateS2CPacket(FriendlyByteBuf buf) {
        this.playerId = buf.readInt();
        this.endTick = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.playerId);
        buf.writeInt(this.endTick);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() ->
                ClientFistOrbState.set(playerId, endTick, ClientUtils.clientLevel));
        return true;
    }
}
