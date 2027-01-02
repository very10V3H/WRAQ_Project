package fun.wraq.series.instance.series.moon.Equip;

import fun.wraq.common.Compute;
import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.util.Utils;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.system.buff.BuffSystem;
import fun.wraq.process.system.expired.ExpiredSystem;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;

@Mod.EventBusSubscriber(modid = Utils.MOD_ID)
public final class MoonAbilities {
    private static final String GRANTED = "vmd_moon_temporary_flight";
    private static final Map<ServerPlayer, Flight> flights = new WeakHashMap<>();
    private static final Map<ServerPlayer, Well> wells = new WeakHashMap<>();
    private static final DustParticleOptions DUST = new DustParticleOptions(new Vector3f(.55f, .77f, 1), 1);
    private record Well(Vec3 center, int end, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension) {}
    private static final class Flight {
        Vec3 last;
        double charge;
        int remaining;
        final Item item;
        Flight(Item item) { this.item = item; }
    }

    static List<Mob> near(Mob target) {
        return target.level().getEntitiesOfClass(Mob.class, target.getBoundingBox().inflate(8),
                m -> m.isAlive() && !m.isDeadOrDying() && m.distanceToSqr(target) <= 64 && Compute.isWraqMob(m));
    }

    static void detonate(Player player, Mob target) {
        for (Mob m : near(target)) Damage.causeAutoAdaptionRateDamageToMob(player, m, 3.5, true);
    }

    static void gravity(ServerPlayer player, Item item) {
        Compute.equipmentActiveCooldown(player, item, 10);
        wells.put(player, new Well(player.position(), player.tickCount + 40, player.level().dimension()));
        BuffSystem.sendEffectLastTime(player, item, 40);
    }

    private static void pull(ServerPlayer player, Well well) {
        if (player.tickCount >= well.end || player.level().dimension() != well.dimension) {
            wells.remove(player);
            return;
        }
        Vec3 center = well.center;
        if (player.tickCount % 2 == 0) {
            for (Mob mob : player.level().getEntitiesOfClass(Mob.class,
                    net.minecraft.world.phys.AABB.ofSize(center, 16, 16, 16))) {
                if (mob.isAlive() && mob.distanceToSqr(center) <= 64 && !player.isAlliedTo(mob)
                        && Compute.isWraqMob(mob)) BuffSystem.causeGatherEffect(mob, 2, center);
            }
        }
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6 + player.tickCount * .16;
            double radius = 8 - (player.tickCount + i % 3 * 4) % 12 * .65;
            player.serverLevel().sendParticles(DUST, center.x + radius * Math.cos(angle),
                    center.y + .18, center.z + radius * Math.sin(angle), 1, 0, .1, 0, 0);
        }
    }

    private static Item leggings(ServerPlayer player) {
        if (player.experienceLevel < 120 || player.isCreative() || player.isSpectator() || !player.isAlive()) return null;
        for (var stack : PlayerAttributes.getEquipBagSlotItems(player)) {
            if (stack.getItem() instanceof MoonArmor armor && armor.getType() == ArmorItem.Type.LEGGINGS
                    && ExpiredSystem.isExpiredDateValid(stack)) return armor;
        }
        return null;
    }

    private static void revoke(ServerPlayer player) {
        if (!player.getPersistentData().getBoolean(GRANTED)) return;
        player.getPersistentData().remove(GRANTED);
        if (!player.isCreative() && !player.isSpectator()) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.fallDistance = 0;
            player.onUpdateAbilities();
        }
    }

    @SubscribeEvent
    public static void cleanup(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            flights.remove(p);
            wells.remove(p);
            revoke(p);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        if (!p.isAlive()) wells.remove(p);
        Well well = wells.get(p);
        if (well != null) pull(p, well);
        Item item = leggings(p);
        Flight state = flights.get(p);
        if (state == null || state.item != item) {
            revoke(p);
            if (state != null) {
                BuffSystem.removeEffectLastTime(p, state.item);
                flights.remove(p);
            }
            if (item == null) return;
            state = new Flight(item);
            flights.put(p, state);
        }
        Vec3 pos = p.position();
        double moved = state.last == null ? 0 : pos.subtract(state.last).horizontalDistance();
        state.last = pos;
        if (state.remaining > 0) {
            if (--state.remaining == 0) revoke(p);
        } else if (!p.isPassenger() && !p.getAbilities().flying && moved <= 2 && state.charge < 50) {
            int old = (int) state.charge;
            state.charge = Math.min(50, state.charge + moved);
            if (old != (int) state.charge) BuffSystem.sendEffectLastTime(p, item, (int) state.charge, true);
        }
    }

    public record Request() {
        public Request(FriendlyByteBuf ignored) { this(); }
        public void write(FriendlyByteBuf ignored) {}
        public void handle(Supplier<NetworkEvent.Context> context) {
            ServerPlayer p = context.get().getSender();
            Flight state = flights.get(p);
            if (p == null || state == null || state.charge < 50 || state.item != leggings(p)
                    || p.isPassenger() || p.getAbilities().mayfly) return;
            state.charge = 0;
            state.remaining = 60;
            p.getPersistentData().putBoolean(GRANTED, true);
            p.getAbilities().mayfly = p.getAbilities().flying = true;
            p.fallDistance = 0;
            p.onUpdateAbilities();
            BuffSystem.sendEffectLastTime(p, state.item, 60);
        }
    }
}
