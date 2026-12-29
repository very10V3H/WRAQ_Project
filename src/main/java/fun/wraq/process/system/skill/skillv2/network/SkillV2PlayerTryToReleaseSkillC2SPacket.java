package fun.wraq.process.system.skill.skillv2.network;

import fun.wraq.process.system.skill.skillv2.SkillV2;
import fun.wraq.process.system.skill.skillv2.SkillCharge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SkillV2PlayerTryToReleaseSkillC2SPacket {

    private final int skillType;
    private final float movementYaw;

    public SkillV2PlayerTryToReleaseSkillC2SPacket(int skillType) {
        this(skillType, Float.NaN);
    }

    public SkillV2PlayerTryToReleaseSkillC2SPacket(int skillType, float movementYaw) {
        this.skillType = skillType;
        this.movementYaw = movementYaw;
    }

    public SkillV2PlayerTryToReleaseSkillC2SPacket(FriendlyByteBuf buf) {
        this.skillType = buf.readInt();
        this.movementYaw = skillType == 3 && buf.readableBytes() >= Float.BYTES ? buf.readFloat() : Float.NaN;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(skillType);
        if (skillType == 3 && Float.isFinite(movementYaw)) buf.writeFloat(movementYaw);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) {
                return;
            }
            if (skillType == SkillCharge.RELEASE || skillType == SkillCharge.CANCEL) {
                SkillCharge.end(player, skillType == SkillCharge.RELEASE);
                return;
            }
            if (skillType == 1 && SkillCharge.begin(player, skillType)) return;
            float yaw = Float.isFinite(movementYaw) ? movementYaw % 360 : player.getYRot();
            SkillV2.onPlayerTryToReleaseSkillBySkillType(player, skillType, yaw);
        });
        return true;
    }
}
