package fun.wraq.networking.unSorted;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * AI-Generated, 2026-12-05
 * 该包仅保留注册位，用于维持其后续数据包 ID 不位移。
 * 隙石权杖的陨石主动效果已移除，收到该包时直接忽略。
 */
public class SoulSceptreC2SPacket {

    public SoulSceptreC2SPacket() {

    }

    public SoulSceptreC2SPacket(FriendlyByteBuf buf) {

    }

    public void toBytes(FriendlyByteBuf buf) {

    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        return true;
    }
}
