package fun.wraq.series.overworld.chapter2.sky.Armor;

import fun.wraq.common.Compute;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.Utils;
import fun.wraq.networking.ModNetworking;
import fun.wraq.process.system.expired.ExpiredSystem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Supplier;

@Mod.EventBusSubscriber(modid = Utils.MOD_ID)
public final class SkyJump {
    private static final Set<ServerPlayer> used = Collections.newSetFromMap(new WeakHashMap<>());

    private static boolean canJump(Player player) {
        var boots = player.getItemBySlot(EquipmentSlot.FEET);
        return boots.is(ModItems.SKY_BOOTS.get()) && player.isAlive() && !player.isSpectator()
                && !player.onGround() && !player.isInWater() && !player.isInLava() && !player.onClimbable()
                && !player.getAbilities().flying && !player.isFallFlying() && !player.isPassenger()
                && player.experienceLevel >= Utils.levelRequire.getOrDefault(boots.getItem(), 0)
                && ExpiredSystem.isExpiredDateValid(boots) && !Compute.inLowGravityEnvironment(player);
    }

    @SubscribeEvent
    public static void resetOnLanding(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player && player.onGround()) {
            used.remove(player);
        }
    }

    public record Request() {
        public Request(FriendlyByteBuf ignored) { this(); }
        public void write(FriendlyByteBuf ignored) {}

        public void handle(Supplier<NetworkEvent.Context> context) {
            ServerPlayer player = context.get().getSender();
            if (player == null || !canJump(player) || !used.add(player)) return;
            player.fallDistance = 0;
            player.serverLevel().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(),
                    8, 0.22, 0.02, 0.22, 0.025);
        }
    }

    @Mod.EventBusSubscriber(modid = Utils.MOD_ID, value = Dist.CLIENT)
    public static final class Input {
        private static boolean held, jumped;
        private static int lastPress = -20;

        @SubscribeEvent
        public static void onInput(MovementInputUpdateEvent event) {
            Player player = event.getEntity();
            if (player.onGround()) jumped = false;
            boolean pressed = event.getInput().jumping && !held;
            held = event.getInput().jumping;
            if (pressed) {
                int interval = player.tickCount - lastPress;
                lastPress = player.tickCount;
                if (interval > 0 && interval <= 7 && player.experienceLevel >= 120
                        && !player.getAbilities().mayfly
                        && fun.wraq.common.attribute.PlayerAttributes.getEquipBagSlotItems(player).stream()
                        .anyMatch(stack -> stack.is(ModItems.MOON_LEGGINGS.get()) || stack.is(ModItems.MOON_LEGGINGS_BELL.get()))) {
                    ModNetworking.sendToServer(new fun.wraq.series.instance.series.moon.Equip.MoonAbilities.Request());
                    lastPress = -20;
                }
            }
            if (pressed && !jumped && canJump(player)) {
                jumped = true;
                ModNetworking.sendToServer(new Request());
                player.jumpFromGround();
                player.fallDistance = 0;
            }
        }
    }
}
