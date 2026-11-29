package fun.wraq.render.gui.equipbag;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;

import java.util.function.Supplier;

/**
 * AI-Generated, 2026-11-29
 * 客户端请求打开八槽装备界面（按 E 时由客户端拦截原版物品栏后发送）。
 */
public class OpenEquipBagC2SPacket {

    public OpenEquipBagC2SPacket() {
    }

    public OpenEquipBagC2SPacket(FriendlyByteBuf buf) {
    }

    public void toBytes(FriendlyByteBuf buf) {
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) {
                return;
            }
            NetworkHooks.openScreen(player,
                    new SimpleMenuProvider((id, inventory, p) -> new EquipBagMenu(id, inventory), Component.empty()),
                    buf -> {
                    });
        });
        return true;
    }
}
