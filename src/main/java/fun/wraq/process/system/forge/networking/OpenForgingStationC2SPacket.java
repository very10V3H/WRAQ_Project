package fun.wraq.process.system.forge.networking;

import fun.wraq.blocks.entity.ForgingBlockEntity;
import fun.wraq.common.Compute;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;

import java.util.function.Supplier;

/**
 * AI-Generated, 2026-10-31
 * 从锻造装备界面请求打开附近的锻造台。
 */
public class OpenForgingStationC2SPacket {

    public OpenForgingStationC2SPacket() {
    }

    public OpenForgingStationC2SPacket(FriendlyByteBuf buf) {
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
            ServerLevel level = player.serverLevel();
            BlockPos center = player.blockPosition();
            BlockPos nearest = null;
            double nearestDistance = Double.MAX_VALUE;
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-8, -6, -8), center.offset(8, 6, 8))) {
                if (!level.getBlockState(pos).is(ModBlocks.FORGING_BLOCK.get())) {
                    continue;
                }
                double distance = pos.distSqr(center);
                if (distance < nearestDistance) {
                    nearestDistance = distance;
                    nearest = pos.immutable();
                }
            }
            if (nearest != null) {
                BlockEntity blockEntity = level.getBlockEntity(nearest);
                if (blockEntity instanceof ForgingBlockEntity forgingBlockEntity) {
                    NetworkHooks.openScreen(player, forgingBlockEntity, nearest);
                    return;
                }
            }
            Compute.sendFormatMSG(player, Te.s("锻造", ChatFormatting.AQUA),
                    Te.s("附近没有锻造台。"));
        });
        return true;
    }
}
