package fun.wraq.networking.bowAndSceptreActive;

import fun.wraq.common.Compute;
import fun.wraq.process.system.skill.skillv2.SkillCharge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class CommonActiveC2SPacket {

    private final ItemStack itemStack;

    public CommonActiveC2SPacket(ItemStack itemStack) {
        this.itemStack = itemStack;
    }

    public CommonActiveC2SPacket(FriendlyByteBuf buf) {
        this.itemStack = buf.readItem();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeItem(itemStack);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        ServerPlayer serverPlayer = context.getSender();
        context.enqueueWork(() -> {
            if (serverPlayer == null || SkillCharge.active(serverPlayer)) return;
            Compute.use(serverPlayer, itemStack.getItem());
        });
        return true;
    }
}
