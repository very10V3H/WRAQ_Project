package fun.wraq.render.gui.equipbag;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * AI-Generated, 2026-12-05
 * 服务端把原头盔槽位的物品同步给客户端，供 {@link EquipBagScreen} 在槽位物品丢失时兜底绘制。
 */
public class SyncEquipBagHeadS2CPacket {

    private final ItemStack stack;

    public SyncEquipBagHeadS2CPacket(ItemStack stack) {
        this.stack = stack.copy();
    }

    public SyncEquipBagHeadS2CPacket(FriendlyByteBuf buf) {
        this.stack = buf.readItem();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeItem(this.stack);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> EquipBagScreen.setHeadDisplayStack(this.stack));
        });
        return true;
    }
}
