package fun.wraq.networking.misc.SkillPackets;

import fun.wraq.common.util.StringUtils;
import fun.wraq.process.system.mastery.MasteryData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SkillRequestC2SPacket {
    public SkillRequestC2SPacket() {

    }

    public SkillRequestC2SPacket(FriendlyByteBuf buf) {

    }

    public void toBytes(FriendlyByteBuf buf) {

    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            CompoundTag data = player.getPersistentData();
            int xpLevel = player.experienceLevel;

            if (!data.contains(StringUtils.SkillPoint_Total)) {
                data.putInt(StringUtils.SkillPoint_Total, xpLevel / 2);
            }

            if (!data.contains(StringUtils.AbilityPoint_Total)) {
                data.putInt(StringUtils.AbilityPoint_Total, xpLevel / 2);
            }

            if (!data.contains(StringUtils.SkillPoint_Used)) {
                data.putInt(StringUtils.SkillPoint_Used, 0);
            }

            if (!data.contains(StringUtils.AbilityPoint_Used)) {
                data.putInt(StringUtils.AbilityPoint_Used, 0);
            }

            for (int i = 0; i < 5; i++) {
                if (!data.contains(StringUtils.AbilityArray[i])) {
                    data.putInt(StringUtils.AbilityArray[i], 0);
                }
            }

            // AI-Generated, 2026-10-18 精通系统：打开身份卡时一并同步
            MasteryData.sync(player);
        });
        return true;
    }
}
