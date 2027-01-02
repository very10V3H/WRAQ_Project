package fun.wraq.process.system.forge.networking;

import fun.wraq.items.forge.WraqForge;
import fun.wraq.process.system.forge.MoontainGemRecipe;
import fun.wraq.series.gems.MoontainGem;
import fun.wraq.process.system.forge.ForgeEquipUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.io.IOException;
import java.util.function.Supplier;

public class ForgeC2SPacket {

    private final ItemStack itemStack;
    /** AI-Generated, 2026-12-13: 客户端指定的锻造锤（背包里的锤子）；空表示沿用「主手持锤」的旧行为 */
    private final ItemStack hammer;

    public ForgeC2SPacket(ItemStack itemStack) {
        this(itemStack, ItemStack.EMPTY);
    }

    public ForgeC2SPacket(ItemStack itemStack, ItemStack hammer) {
        this.itemStack = itemStack;
        this.hammer = hammer == null ? ItemStack.EMPTY : hammer;
    }

    public ForgeC2SPacket(FriendlyByteBuf buf) {
        this.itemStack = buf.readItem();
        this.hammer = buf.readItem();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeItem(this.itemStack);
        buf.writeItem(this.hammer);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer serverPlayer = context.getSender();
            if (serverPlayer == null || ForgeEquipUtils.getPlayerInZoneItemList(serverPlayer).stream()
                    .noneMatch(stack -> stack.is(itemStack.getItem()))) return;
            if (itemStack.getItem() instanceof MoontainGem) {
                MoontainGemRecipe.forge(serverPlayer, itemStack);
                return;
            }
            try {
                // 服务端会重新校验该锻造锤是否真的在玩家背包里，不能只信客户端
                WraqForge.tryToForge(serverPlayer, itemStack.getItem(), hammer);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
        return true;
    }
}
