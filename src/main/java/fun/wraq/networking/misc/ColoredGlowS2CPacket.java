package fun.wraq.networking.misc;

import fun.wraq.render.fist.ClientColoredGlow;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * AI-Generated, 2026-12-13
 * 「自定义彩色发光」同步包（服务端 -> 客户端）。
 * <p>
 * 只发给指定的玩家（通常是施加者），因此发光是<b>只对该玩家可见</b>的：
 * 客户端收到后写入 {@link ClientColoredGlow}，由 {@code fun.wraq.mixin.EntityGlowColorMixin}
 * 让原版发光管线（outline buffer + entity_outline 后处理）用该颜色绘制细描边。
 * <p>
 * {@code entityId}：目标实体 id；{@code rgb}：0xRRGGBB；{@code durationTick}：持续时间，
 * {@code <= 0} 表示立即清除该实体的发光。
 */
public class ColoredGlowS2CPacket {

    private final int entityId;
    private final int rgb;
    private final int durationTick;
    private final boolean instanceOutline;

    public ColoredGlowS2CPacket(int entityId, int rgb, int durationTick) {
        this(entityId, rgb, durationTick, false);
    }

    public ColoredGlowS2CPacket(int entityId, int rgb, int durationTick, boolean instanceOutline) {
        this.instanceOutline = instanceOutline;
        this.entityId = entityId;
        this.rgb = rgb;
        this.durationTick = durationTick;
    }

    public ColoredGlowS2CPacket(FriendlyByteBuf buf) {
        this.entityId = buf.readInt();
        this.rgb = buf.readInt();
        this.durationTick = buf.readInt();
        this.instanceOutline = buf.isReadable() && buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.entityId);
        buf.writeInt(this.rgb);
        buf.writeInt(this.durationTick);
        if (instanceOutline) buf.writeBoolean(true);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            if (instanceOutline) {
                ClientColoredGlow.applyInstanceOutline(entityId, rgb, durationTick);
            } else {
                ClientColoredGlow.apply(entityId, rgb, durationTick);
            }
        });
        return true;
    }
}
