package fun.wraq.events.core;

import com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.Amethyst_Crab_Entity;
import com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.Ignited_Revenant_Entity;
import com.github.L_Ender.cataclysm.entity.projectile.Amethyst_Cluster_Projectile_Entity;
import com.github.L_Ender.cataclysm.entity.projectile.Blazing_Bone_Entity;
import fun.wraq.events.fight.MonsterAttackEvent;
import fun.wraq.process.system.teamInstance.instances.blackCastle.NewCastleInstance.CastleArrow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber
public final class BossProjectiles {
    private static final int HIT_INTERVAL = 5;
    private static final int BONE_LIFETIME = 100;
    private static final String TEMPORARY_BONE = "vmd:revenant_bone";
    private static final Map<Mob, Map<UUID, Integer>> NEXT_HIT = new WeakHashMap<>();
    private static final Map<Blazing_Bone_Entity, Long> BONES = new HashMap<>();

    static boolean handles(Projectile projectile) {
        return projectile instanceof CastleArrow
                || projectile instanceof Amethyst_Cluster_Projectile_Entity
                || projectile instanceof Blazing_Bone_Entity
                || (projectile instanceof SmallFireball && projectile.getOwner() instanceof Blaze);
    }

    static boolean handleImpact(ProjectileImpactEvent event) {
        Projectile shot = event.getProjectile();
        if (!handles(shot)) return false;
        // Only the server consumes the projectile. Do not also run the original impact damage.
        event.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT);
        if (shot.level().isClientSide || shot.isRemoved()) return true;
        var owner = shot.getOwner();
        shot.discard();
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof ServerPlayer player)
                || !player.isAlive() || player.isSpectator() || player.isCreative()
                || !(owner instanceof Mob boss) || !boss.isAlive()) return true;

        // 单次射击独立结算，不受多弹幕命中间隔限制。
        if (shot instanceof SmallFireball || shot instanceof CastleArrow) {
            MonsterAttackEvent.causeRangedAttackToPlayer(boss, player, 1);
            return true;
        }
        boolean crystal = shot instanceof Amethyst_Cluster_Projectile_Entity;
        if (crystal ? !(boss instanceof Amethyst_Crab_Entity) : !(boss instanceof Ignited_Revenant_Entity)) {
            return true;
        }
        var next = NEXT_HIT.computeIfAbsent(boss, ignored -> new HashMap<>());
        if (boss.tickCount >= next.getOrDefault(player.getUUID(), 0)) {
            next.put(player.getUUID(), boss.tickCount + HIT_INTERVAL);
            MonsterAttackEvent.causeRangedAttackToPlayer(boss, player, crystal ? 0.5 : 0.4);
        }
        return true;
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof Blazing_Bone_Entity bone)) return;
        // Transient combat entities must not be restored when an unloaded chunk returns.
        if (event.loadedFromDisk() && bone.getPersistentData().getBoolean(TEMPORARY_BONE)) {
            event.setCanceled(true);
            return;
        }
        if (bone.getOwner() instanceof Ignited_Revenant_Entity) {
            bone.getPersistentData().putBoolean(TEMPORARY_BONE, true);
            BONES.put(bone, event.getLevel().getGameTime() + BONE_LIFETIME);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        BONES.entrySet().removeIf(entry -> {
            var bone = entry.getKey();
            if (bone.isRemoved()) return true;
            var owner = bone.getOwner();
            if (owner == null || !owner.isAlive() || owner.level() != bone.level()
                    || bone.level().getGameTime() >= entry.getValue()) {
                bone.discard();
                return true;
            }
            return false;
        });
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        BONES.clear();
        NEXT_HIT.clear();
    }
}
