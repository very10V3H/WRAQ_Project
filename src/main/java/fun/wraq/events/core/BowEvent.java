package fun.wraq.events.core;

import fun.wraq.common.Compute;
import fun.wraq.common.fast.Tick;
import fun.wraq.core.ManaAttackModule;
import fun.wraq.core.bow.MyArrow;
import fun.wraq.events.fight.MonsterAttackEvent;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.networking.ModNetworking;
import fun.wraq.networking.misc.ParticlePackets.ManaAttackParticleS2CPacket;
import fun.wraq.process.system.skill.skillv2.SkillV2;
import fun.wraq.process.system.skill.skillv2.bow.BowNewSkillBase3_0;
import fun.wraq.projectiles.mana.ManaArrow;
import fun.wraq.projectiles.mana.swordair.SwordAir;
import fun.wraq.series.overworld.cold.sc4.SuperColdSnowGolemSpawnController;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

@Mod.EventBusSubscriber
public class BowEvent {

    public static Map<Entity, Set<Integer>> causeDamageList = new HashMap<>();

    public static void handleServerTick() {
        List<Entity> removeList = new ArrayList<>();
        causeDamageList.forEach((k, v) -> {
            if (k.isRemoved()) removeList.add(k);
        });
        removeList.forEach(e -> causeDamageList.remove(e));
    }

    @SubscribeEvent
    public static void onProjectileHit(ProjectileImpactEvent event) {
        Entity entity = event.getProjectile();
        if (entity instanceof ThrownPotion || BossProjectiles.handles(event.getProjectile())) {
            return;
        }
        Level level = event.getEntity().level();
        List<Entity> list = level.getEntitiesOfClass(Entity.class,
                entity.getBoundingBox().expandTowards(entity.getDeltaMovement()).inflate(1.0D));
        List<LivingEntity> list0 = list.stream()
                .filter(entity1 -> entity1 instanceof LivingEntity livingEntity && livingEntity.isAlive())
                .map(entity1 -> (LivingEntity) entity1)
                .toList();
        if (entity.level().isClientSide) {
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
        }
        if (!level.isClientSide
                && entity instanceof Snowball snowball
                && snowball.getOwner() instanceof SnowGolem snowGolem
                && MobSpawn.getMobOriginName(snowGolem).equals(SuperColdSnowGolemSpawnController.mobName)
                && !list.isEmpty() && list.get(0) instanceof Player player) {
            MonsterAttackEvent.causeRangedAttackToPlayer(snowGolem, player, 1);
        }
        if (!list.isEmpty() && (list.get(0) instanceof ArmorStand || list.get(0) instanceof Allay)) {
            Entity hitEntity = list.get(0);
            ProjectileImpactEvent.ImpactResult skip = ProjectileImpactEvent.ImpactResult.SKIP_ENTITY;
            if (hitEntity instanceof ArmorStand) {
                event.setImpactResult(skip);
                return;
            }
            if (hitEntity instanceof Allay) {
                event.setImpactResult(skip);
                return;
            }
            if (hitEntity instanceof LivingEntity livingEntity && livingEntity.isDeadOrDying()) {
                event.setImpactResult(skip);
                return;
            }
        }
        if (!entity.level().isClientSide && entity instanceof MyArrow myArrow) {
            if (!list0.isEmpty()) {
                if (myArrow.player != null) {
                    Player player = myArrow.player;
                    if (BowNewSkillBase3_0.effectExpiredTickMap.getOrDefault(player, 0) > Tick.get()) {
                        SkillV2 skillV2 = SkillV2.getPlayerCurrentSkillByType(player, 3);
                        if (skillV2 == null) {
                            return;
                        }
                        List<Mob> mobList = new ArrayList<>();
                        Vec3 vec = myArrow.getDeltaMovement().normalize();
                        for (int i = 0; i < 20; i++) {
                            Vec3 pos = myArrow.position().add(vec.scale(0.25 * i));
                            List<Mob> list1 = myArrow.level().getEntitiesOfClass(Mob.class,
                                    AABB.ofSize(pos, 0.75, 0.75, 0.75));
                            list1.forEach(mob -> {
                                if (!mobList.contains(mob)) {
                                    mobList.add(mob);
                                }
                            });
                        }
                        mobList.stream().filter(Compute::isWraqMob).forEach(mob -> {
                            if (!causeDamageList.containsKey(myArrow)) {
                                causeDamageList.put(myArrow, new HashSet<>());
                            }
                            Set<Integer> causedList = causeDamageList.get(myArrow);
                            if (!causedList.contains(mob.getId())) {
                                MyArrow.causeDamage(myArrow, mob,
                                        1 + causedList.size() * 0.33 * (1 + skillV2.getEnhanceRate(player)));
                                causedList.add(mob.getId());
                            }
                            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
                        });
                    } else {
                        Vec3 vec = myArrow.getDeltaMovement().normalize();
                        double distance = 100;
                        Mob nearestMob = null;
                        for (int i = 0; i < 20; i++) {
                            Vec3 pos = myArrow.position().add(vec.scale(0.25 * i));
                            List<Mob> mobList = myArrow.level().getEntitiesOfClass(Mob.class,
                                    AABB.ofSize(pos, 0.75, 0.75, 0.75));
                            for (Mob mob : mobList) {
                                if (Compute.isWraqMob(mob) && mob.getEyePosition().distanceTo(pos) < distance) {
                                    distance = mob.getEyePosition().distanceTo(pos);
                                    nearestMob = mob;
                                }
                            }
                        }
                        if (nearestMob != null) {
                            MyArrow.causeDamage(myArrow, nearestMob, 1);
                            myArrow.remove(Entity.RemovalReason.KILLED);
                        } else {
                            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
                        }
                    }
                }
            }
        }
        if (!entity.level().isClientSide && entity instanceof ManaArrow manaArrow && !manaArrow.shootFromMob()) {
            if (!list0.isEmpty()) {
                if (manaArrow.player != null) {
                    Vec3 vec = manaArrow.getDeltaMovement().normalize();
                    double distance = 100;
                    Mob nearestMob = null;
                    for (int i = 0; i < 20; i++) {
                        Vec3 pos = manaArrow.position().add(vec.scale(0.25 * i));
                        List<Mob> mobList = manaArrow.level().getEntitiesOfClass(Mob.class, AABB.ofSize(pos, 0.75, 0.75, 0.75));
                        for (Mob mob : mobList) {
                            if (Compute.isWraqMob(mob) && mob.getEyePosition().distanceTo(pos) < distance) {
                                distance = mob.getEyePosition().distanceTo(pos);
                                nearestMob = mob;
                            }
                        }
                    }
                    if (nearestMob != null && manaArrow.player != null) {
                        ManaAttackModule.causeBaseAttack(manaArrow.player, nearestMob, manaArrow.manaPenetration,
                                manaArrow.manaPenetration0, manaArrow.level(), manaArrow, manaArrow.mainShoot);
                        ModNetworking.sendToClient(new ManaAttackParticleS2CPacket(nearestMob.getX(),
                                nearestMob.getY() + nearestMob.getBbHeight() * 0.4,
                                nearestMob.getZ(), manaArrow.getStyle()), (ServerPlayer) manaArrow.player);
                        manaArrow.remove(Entity.RemovalReason.KILLED);
                    } else {
                        event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
                    }
                }
            }
        }
        if (entity instanceof SwordAir swordAir) {
            if (swordAir.player != null) {
                if (!causeDamageList.containsKey(entity)) {
                    causeDamageList.put(entity, new HashSet<>());
                }
                Set<Integer> causedEntitySet = causeDamageList.get(entity);
                list.stream()
                        .filter(e -> e instanceof Mob mob && Compute.isWraqMob(mob))
                        .map(e -> (Mob) e)
                        .forEach(mob -> {
                            if (!causedEntitySet.contains(mob.getId())) {
                                causedEntitySet.add(mob.getId());
                                swordAir.onHitEntity(mob);
                            }
                        });
            }
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
        }
    }

    @SubscribeEvent
    public static void Bow(ArrowLooseEvent event) {
        if (!event.getLevel().isClientSide) {
            event.setCanceled(true);
        }
    }
}
