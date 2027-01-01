package fun.wraq.render.hud.networking;

import fun.wraq.common.util.ClientUtils;
import fun.wraq.process.system.skill.skillv2.SkillV2;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class PlayerIsInBattleS2CPacket {

    private final boolean isInBattle;
    private final boolean inTower;
    public enum Transition { UPDATE, DEATH, RESPAWN, BATTLE_DEATH }
    private final Transition transition;
    private final int slots;

    public PlayerIsInBattleS2CPacket(Transition transition) {
        this(false, false, transition);
    }

    public PlayerIsInBattleS2CPacket(boolean isInBattle) {
        this(isInBattle, false);
    }

    public PlayerIsInBattleS2CPacket(boolean isInBattle, boolean inTower) {
        this(isInBattle, inTower, Transition.UPDATE);
    }

    private PlayerIsInBattleS2CPacket(boolean isInBattle, boolean inTower, Transition transition) {
        this(isInBattle, inTower, transition, 0);
    }

    public PlayerIsInBattleS2CPacket(boolean isInBattle, boolean inTower, int slots) {
        this(isInBattle, inTower, Transition.UPDATE, slots);
    }

    private PlayerIsInBattleS2CPacket(boolean isInBattle, boolean inTower, Transition transition, int slots) {
        this.slots = slots;
        this.transition = transition;
        this.inTower = inTower;
        this.isInBattle = isInBattle;
    }

    public PlayerIsInBattleS2CPacket(FriendlyByteBuf buf) {
        this(buf.readBoolean(), buf.isReadable() && buf.readBoolean(),
                buf.isReadable() ? buf.readEnum(Transition.class) : Transition.UPDATE,
                buf.readableBytes() >= 2 ? buf.readUnsignedShort() : 0);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(isInBattle);
        buf.writeBoolean(inTower);
        if (transition != Transition.UPDATE || slots != 0) buf.writeEnum(transition);
        if (slots != 0) buf.writeShort(slots);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        // ModNetworking 已使用 consumerMainThread，不再重复排队。
        if (transition == Transition.DEATH || transition == Transition.BATTLE_DEATH) {
            fun.wraq.process.system.bgm.InventoryMusic.onDeath(transition == Transition.BATTLE_DEATH);
        }
        ClientUtils.isInBattle = isInBattle;
        SkillV2.clientSlotStates = isInBattle ? slots : 0;
        ClientUtils.inTower = inTower;
        if (transition == Transition.RESPAWN) fun.wraq.process.system.bgm.InventoryMusic.onRespawn();
        return true;
    }
}
