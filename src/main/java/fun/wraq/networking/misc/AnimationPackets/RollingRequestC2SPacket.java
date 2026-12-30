package fun.wraq.networking.misc.AnimationPackets;

import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.registry.ModSounds;
import fun.wraq.common.registry.MySound;
import fun.wraq.common.util.StringUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.customized.uniform.bow.normal.BowCurios0;
import fun.wraq.networking.ModNetworking;
import fun.wraq.process.func.DelayOperationWithAnimation;
import fun.wraq.process.func.RollDirection;
import fun.wraq.process.func.effect.SpecialEffectOnPlayer;
import fun.wraq.process.func.guide.Guide;
import fun.wraq.process.system.missions.mainline.MainQuestHelper;
import fun.wraq.render.hud.SwiftData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class RollingRequestC2SPacket {


    private final RollDirection direction;
    private final float yaw;

    public RollingRequestC2SPacket(RollDirection direction, float yaw) {
        this.direction = direction;
        this.yaw = yaw;
    }

    public RollingRequestC2SPacket(FriendlyByteBuf buf) {
        this(buf.isReadable() ? buf.readEnum(RollDirection.class) : RollDirection.FORWARD,
                buf.isReadable() ? buf.readFloat() : Float.NaN);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeEnum(direction);
        buf.writeFloat(yaw);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer serverPlayer = context.getSender();
            if (serverPlayer == null || !serverPlayer.isAlive()
                    || fun.wraq.process.system.skill.skillv2.sword.SwordNewSkillFinal1.locksActions(serverPlayer)) return;
            float facing = Float.isFinite(yaw) ? yaw % 360 : serverPlayer.getYRot();
            if (SpecialEffectOnPlayer.inVertigo(serverPlayer)) {
                ModNetworking.sendToClient(new AnimationTickResetS2CPacket(), serverPlayer);
            } else {
                CompoundTag data = serverPlayer.getPersistentData();
                if (serverPlayer.isFallFlying()) return;
                boolean airborne = !serverPlayer.onGround();
                if (airborne) {
                    var feet = serverPlayer.getBoundingBox();
                    var below = new net.minecraft.world.phys.AABB(feet.minX, feet.minY - 1.500001, feet.minZ,
                            feet.maxX, feet.minY, feet.maxZ);
                    if (!serverPlayer.level().getBlockCollisions(serverPlayer, below).iterator().hasNext()) return;
                }
                if (data.getDouble(StringUtils.Swift) >= 100.0 / 3) {
                    fun.wraq.process.system.skill.skillv2.SkillCharge.end(serverPlayer, false);
                    DelayOperationWithAnimation.remove(serverPlayer);

                    DelayOperationWithAnimation.addToQueue(new DelayOperationWithAnimation(
                            direction.animation, 8, 8, serverPlayer, 0, 1
                    ) {
                        @Override
                        protected float animationYaw() {
                            return facing;
                        }

                        @Override
                        public void trig() {}
                    });

                    ModNetworking.sendToClient(new RollingS2CPacket(PlayerAttributes.extraSwiftness(serverPlayer) / 10.0,
                            facing + direction.yawOffset, airborne), serverPlayer);
                    if (!serverPlayer.isCreative()) SwiftData.changePlayerSwift(serverPlayer, -100.0 / 3);
                    Utils.rollingTickMap.put(serverPlayer.getName().getString(), Tick.get() + 10);
                    MySound.soundToNearPlayer(serverPlayer, ModSounds.Rolling.get());

                    BowCurios0.onReleaseRolling(serverPlayer);
                    Guide.trigV2(serverPlayer, Guide.StageV2.ROLLING);
                    MainQuestHelper.recordRoll(serverPlayer);
                }
            }
        });
        return true;
    }
}
