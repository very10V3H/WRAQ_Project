package fun.wraq.process.system.forge.networking;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fun.wraq.render.gui.blocks.ForgingBlockMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class CraftC2SPacket {

    private final BlockPos blockPos;

    public CraftC2SPacket(BlockPos blockPos) {
        this.blockPos = blockPos;
    }

    public CraftC2SPacket(FriendlyByteBuf buf) {
        this.blockPos = buf.readBlockPos();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBlockPos(this.blockPos);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer serverPlayer = context.getSender();

            if (serverPlayer == null || !(serverPlayer.containerMenu instanceof ForgingBlockMenu menu)
                    || !menu.blockEntity.getBlockPos().equals(blockPos) || !menu.stillValid(serverPlayer)
                    || serverPlayer.level().getBlockEntity(blockPos) != menu.blockEntity) {
                return;
            }
            try {
                menu.blockEntity.craft(serverPlayer);
            } catch (CommandSyntaxException e) {
                throw new RuntimeException(e);
            }
        });
        return true;
    }
}
