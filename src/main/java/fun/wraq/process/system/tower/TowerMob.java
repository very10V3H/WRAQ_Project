package fun.wraq.process.system.tower;

import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.registry.ModItems;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.events.mob.MobSpawnController;
import fun.wraq.events.mob.chapter1.ForestZombieSpawnController;
import fun.wraq.events.mob.chapter1.MineSkeletonSpawnController;
import fun.wraq.events.mob.chapter1.PlainZombieSpawnController;
import fun.wraq.events.mob.chapter2.SearedSpiritSpawnController;
import fun.wraq.events.mob.instance.instances.element.PlainInstance;
import fun.wraq.events.mob.instance.instances.element.PurpleIronInstance;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Stray;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Random;

public class TowerMob {

    /**
     * AI-Generated, 2026-12-13
     * 本源回廊 - I（第 0 层）的波次召唤，共两波：
     * <ul>
     *     <li>第一波：平原僵尸 / 森林僵尸 / 炽魂 / 被遗忘的矿工 各 4 只，共 16 只；</li>
     *     <li>第二波：普莱尼 ×1 + 紫水晶巨蟹 ×1。</li>
     * </ul>
     * <b>数值来源不在这里手写</b>：
     * <ul>
     *     <li>普通怪走 {@link MobSpawnController#spawnMobAt(Vec3, int)}，属性由各自控制器
     *         {@code getMobAttributes()} + {@code MobSpawnControllerAttributeOverrides} 解析，
     *         因此 {@code /vmd mobattr} 可调；</li>
     *     <li>Boss 走 {@link PlainInstance#spawnBossAt(Level, Vec3)} /
     *         {@link PurpleIronInstance#spawnBossAt(Level, Vec3)}，属性档案与副本一致
     *         （{@code PlainInstance.main} / {@code PurpleIronInstance.main}），
     *         因此 {@code /vmd bossattr} 可调。</li>
     * </ul>
     *
     * @param wave 当前波次，从 1 开始；其它层不区分波次，忽略该参数
     */
    public static void summon1FloorMob(Level level, List<Mob> mobList, List<Vec3> posList, int wave) {
        if (wave >= 2) {
            summon1FloorBossWave(level, mobList, posList);
        } else {
            summon1FloorNormalWave(level, mobList, posList);
        }
    }

    /** 第 0 层第一波：四种普通怪各 4 只，按 posList 轮转均匀分布。 */
    private static void summon1FloorNormalWave(Level level, List<Mob> mobList, List<Vec3> posList) {
        // 选型已核对：SearedSpiritSpawnController 是 averageLevel 20 的版本，
        // SearedSpirit2SpawnController 是 56 级版本，这里必须用前者。
        List<MobSpawnController> controllers = List.of(
                PlainZombieSpawnController.getInstance(level),
                ForestZombieSpawnController.getInstance(level),
                SearedSpiritSpawnController.getInstance(level),
                MineSkeletonSpawnController.getInstance(level)
        );
        Random random = new Random();
        int index = 0;
        for (MobSpawnController controller : controllers) {
            for (int i = 0; i < 4; i++) {
                Vec3 pos = posList.get(index % posList.size());
                index++;
                Vec3 spawnPos = pos.add(random.nextDouble(6) - 3, 0, random.nextDouble(6) - 3);
                // 显示等级取控制器自身的 averageLevel，属性由控制器统一解析（不在此手写数值）。
                Mob mob = controller.spawnMobAt(spawnPos, controller.averageLevel);
                markTowerMob(mob);
                level.addFreshEntity(mob);
                mobList.add(mob);
            }
        }
    }

    /** 第 0 层第二波：普莱尼 + 紫水晶巨蟹，放在前两个刷新点。 */
    private static void summon1FloorBossWave(Level level, List<Mob> mobList, List<Vec3> posList) {
        Vec3 plainiePos = posList.get(0);
        Vec3 crabPos = posList.size() > 1 ? posList.get(1) : plainiePos.add(4, 0, 4);
        // 塔内固定按 1 名玩家的血量召唤（不读副本的 players 集合）。
        Mob plainie = PlainInstance.getInstance().spawnBossAt(level, plainiePos, 1);
        markTowerMob(plainie);
        level.addFreshEntity(plainie);
        mobList.add(plainie);
        Mob crab = PurpleIronInstance.getInstance().spawnBossAt(level, crabPos, 1);
        markTowerMob(crab);
        level.addFreshEntity(crab);
        mobList.add(crab);
    }

    /**
     * AI-Generated, 2026-12-13
     * 给塔内怪物打上「塔内怪物」标记：{@link MobSpawn#drop} 据此在掉落/经验发放前早退。
     * 只影响掉落判定，不参与属性、元素与击杀统计。
     */
    private static void markTowerMob(Mob mob) {
        mob.getPersistentData().putBoolean(MobSpawn.TOWER_MOB_TAG, true);
    }

    public static void summon2FloorMob(Level level, List<Mob> mobList, List<Vec3> posList) {
        for (Vec3 pos : posList) {
            Stray stray = new Stray(EntityType.STRAY, level);

            Item helmet = ModItems.MOB_ARMOR_TOWER_2_FLOOR_HELMET.get();

            MobSpawn.setMobCustomName(stray, helmet, Component.literal("本源碧水元素").withStyle(CustomStyle.styleOfWater));
            stray.setItemSlot(EquipmentSlot.HEAD, helmet.getDefaultInstance());
            stray.setItemSlot(EquipmentSlot.CHEST, ModItems.MOB_ARMOR_WATER_ELEMENT_CHEST.get().getDefaultInstance());
            stray.setItemSlot(EquipmentSlot.LEGS, ModItems.MOB_ARMOR_WATER_ELEMENT_LEGGINGS.get().getDefaultInstance());
            stray.setItemSlot(EquipmentSlot.FEET, ModItems.MOB_ARMOR_WATER_ELEMENT_BOOTS.get().getDefaultInstance());
            stray.setItemSlot(EquipmentSlot.MAINHAND, ModItems.WATER_ELEMENT_SCEPTRE.get().getDefaultInstance());

            MobSpawn.MobBaseAttributes.xpLevel.put(MobSpawn.getMobOriginName(stray), 120);
            MobSpawn.MobBaseAttributes.setMobBaseAttributes(stray, 800, 70, 70, 0.4,
                    4, 0.25, 20, 20, 180000, 0.35);

            stray.setHealth(stray.getMaxHealth());

            stray.moveTo(pos);
            mobList.add(stray);
            level.addFreshEntity(stray);
        }
    }

    public static void summon3FloorMob(Level level, List<Mob> mobList, List<Vec3> posList) {
        for (Vec3 pos : posList) {
            for (int i = 0; i < 4; i++) {
                Blaze blaze = new Blaze(EntityType.BLAZE, level);

                Item helmet = ModItems.MOB_ARMOR_TOWER_3_FLOOR_HELMET.get();

                MobSpawn.setMobCustomName(blaze, helmet, Component.literal("本源炽焰元素").withStyle(CustomStyle.styleOfFire));
                blaze.setItemSlot(EquipmentSlot.HEAD, helmet.getDefaultInstance());
                blaze.setItemSlot(EquipmentSlot.CHEST, ModItems.MOB_ARMOR_FIRE_ELEMENT_CHEST.get().getDefaultInstance());
                blaze.setItemSlot(EquipmentSlot.LEGS, ModItems.MOB_ARMOR_FIRE_ELEMENT_LEGGINGS.get().getDefaultInstance());
                blaze.setItemSlot(EquipmentSlot.FEET, ModItems.MOB_ARMOR_FIRE_ELEMENT_BOOTS.get().getDefaultInstance());
                blaze.setItemSlot(EquipmentSlot.MAINHAND, ModItems.FIRE_ELEMENT_SWORD.get().getDefaultInstance());

                MobSpawn.MobBaseAttributes.xpLevel.put(MobSpawn.getMobOriginName(blaze), 140);
                MobSpawn.MobBaseAttributes.setMobBaseAttributes(blaze, 1200, 90, 90,
                        0.45, 5, 0.3, 45, 25, 480000, 0.4);

                blaze.setHealth(blaze.getMaxHealth());

                Random random = new Random();
                blaze.moveTo(pos.add(random.nextDouble(6) - 3, 0, random.nextDouble(6) - 3));
                mobList.add(blaze);
                level.addFreshEntity(blaze);
            }
        }
    }

    public static void summon4FloorMob(Level level, List<Mob> mobList, List<Vec3> posList) {
        for (Vec3 pos : posList) {
            Skeleton skeleton = new Skeleton(EntityType.SKELETON, level);

            Item helmet = ModItems.MOB_ARMOR_TOWER_4_FLOOR_HELMET.get();

            MobSpawn.setMobCustomName(skeleton, helmet, Component.literal("本源层岩元素").withStyle(CustomStyle.styleOfStone));
            skeleton.setItemSlot(EquipmentSlot.HEAD, helmet.getDefaultInstance());
            skeleton.setItemSlot(EquipmentSlot.CHEST, ModItems.MOB_ARMOR_STONE_ELEMENT_CHEST.get().getDefaultInstance());
            skeleton.setItemSlot(EquipmentSlot.LEGS, ModItems.MOB_ARMOR_STONE_ELEMENT_LEGGINGS.get().getDefaultInstance());
            skeleton.setItemSlot(EquipmentSlot.FEET, ModItems.MOB_ARMOR_STONE_ELEMENT_BOOTS.get().getDefaultInstance());
            skeleton.setItemSlot(EquipmentSlot.MAINHAND, ModItems.MINE_SWORD_0.get().getDefaultInstance());

            MobSpawn.MobBaseAttributes.xpLevel.put(MobSpawn.getMobOriginName(skeleton), 160);
            MobSpawn.MobBaseAttributes.setMobBaseAttributes(skeleton, 2000, 150, 150,
                    0.5, 5, 0.35, 55, 25, 600 * Math.pow(10, 4), 0.45);

            skeleton.setHealth(skeleton.getMaxHealth());

            skeleton.moveTo(pos);
            mobList.add(skeleton);
            level.addFreshEntity(skeleton);
        }
    }

    public static void summon5FloorMob(Level level, List<Mob> mobList, List<Vec3> posList) {
        for (Vec3 pos : posList) {
            for (int i = 0; i < 3; i++) {
                Zombie zombie = new Zombie(EntityType.ZOMBIE, level);

                Item helmet = ModItems.MOB_ARMOR_TOWER_5_FLOOR_HELMET.get();

                MobSpawn.setMobCustomName(zombie, helmet, Component.literal("本源凛冰元素").withStyle(CustomStyle.styleOfIce));
                zombie.setItemSlot(EquipmentSlot.HEAD, helmet.getDefaultInstance());
                zombie.setItemSlot(EquipmentSlot.CHEST, ModItems.MOB_ARMOR_ICE_ELEMENT_CHEST.get().getDefaultInstance());
                zombie.setItemSlot(EquipmentSlot.LEGS, ModItems.MOB_ARMOR_ICE_ELEMENT_LEGGINGS.get().getDefaultInstance());
                zombie.setItemSlot(EquipmentSlot.FEET, ModItems.MOB_ARMOR_ICE_ELEMENT_BOOTS.get().getDefaultInstance());
                zombie.setItemSlot(EquipmentSlot.MAINHAND, ModItems.ICE_SWORD.get().getDefaultInstance());

                MobSpawn.MobBaseAttributes.xpLevel.put(MobSpawn.getMobOriginName(zombie), 180);
                MobSpawn.MobBaseAttributes.setMobBaseAttributes(zombie, 2500, 200, 200,
                        0.5, 5, 0.4, 55, 25, 800 * Math.pow(10, 4), 0.45);

                zombie.setHealth(zombie.getMaxHealth());
                zombie.setBaby(true);

                Random random = new Random();
                zombie.moveTo(pos.add(random.nextDouble(6) - 3, 0, random.nextDouble(6) - 3));
                mobList.add(zombie);
                level.addFreshEntity(zombie);
            }
        }
    }

    public static void summon6FloorMob(Level level, List<Mob> mobList, List<Vec3> posList) {
        for (Vec3 pos : posList) {
            Zombie zombie = new Zombie(EntityType.ZOMBIE, level);

            Item helmet = ModItems.MOB_ARMOR_TOWER_6_FLOOR_HELMET.get();

            MobSpawn.setMobCustomName(zombie, helmet, Component.literal("本源怒雷元素").withStyle(CustomStyle.styleOfLightning));
            zombie.setItemSlot(EquipmentSlot.HEAD, helmet.getDefaultInstance());
            zombie.setItemSlot(EquipmentSlot.CHEST, ModItems.MOB_ARMOR_LIGHTNING_ELEMENT_CHEST.get().getDefaultInstance());
            zombie.setItemSlot(EquipmentSlot.LEGS, ModItems.MOB_ARMOR_LIGHTNING_ELEMENT_LEGGINGS.get().getDefaultInstance());
            zombie.setItemSlot(EquipmentSlot.FEET, ModItems.MOB_ARMOR_LIGHTNING_ELEMENT_BOOTS.get().getDefaultInstance());
            zombie.setItemSlot(EquipmentSlot.MAINHAND, Items.IRON_SWORD.getDefaultInstance());

            MobSpawn.MobBaseAttributes.xpLevel.put(MobSpawn.getMobOriginName(zombie), 200);
            MobSpawn.MobBaseAttributes.setMobBaseAttributes(zombie, 3500, 250, 250,
                    0.5, 5, 0.5, 70, 25, 3000 * Math.pow(10, 4), 0.45);

            zombie.setHealth(zombie.getMaxHealth());

            zombie.moveTo(pos);
            mobList.add(zombie);
            level.addFreshEntity(zombie);
        }
    }

    public static double mobDefenceUp(Mob mob) {
        fun.wraq.process.system.tower.Tower tower = fun.wraq.process.system.tower.Tower.instanceList.get(1);
        if (tower != null && tower.getMobList() != null && tower.getCurrentPlayer() != null) {
            if (tower.getMobList().contains(mob)) return PlayerAttributes.defence(tower.getCurrentPlayer());
        }
        return 0;
    }

    public static double mobManaDefenceUp(Mob mob) {
        fun.wraq.process.system.tower.Tower tower = fun.wraq.process.system.tower.Tower.instanceList.get(1);
        if (tower != null && tower.getMobList() != null && tower.getCurrentPlayer() != null) {
            if (tower.getMobList().contains(mob)) return PlayerAttributes.manaDefence(tower.getCurrentPlayer());
        }
        return 0;
    }

    public static boolean playerIsChallenging2Floor(Player player) {
        fun.wraq.process.system.tower.Tower tower = fun.wraq.process.system.tower.Tower.instanceList.get(1);
        if (tower != null && tower.getCurrentPlayer() != null) {
            return tower.getCurrentPlayer().equals(player);
        }
        return false;
    }

    public static boolean playerIsChallenging3FloorAndInFire(Player player) {
        if (!player.wasOnFire) return false;
        fun.wraq.process.system.tower.Tower tower = fun.wraq.process.system.tower.Tower.instanceList.get(2);
        if (tower != null && tower.getCurrentPlayer() != null) {
            return tower.getCurrentPlayer().equals(player);
        }
        return false;
    }

    public static double playerIsChallenging5FloorDamageDecrease(Player player) {
        fun.wraq.process.system.tower.Tower tower = fun.wraq.process.system.tower.Tower.instanceList.get(4);
        if (tower != null && tower.getCurrentPlayer() != null) {
            if (player.equals(tower.getCurrentPlayer()))
                return (double) (Tick.get() - tower.getStartTime()) / 4800;
        }
        return 0;
    }

    public static void tickControl6Floor(List<Mob> mobList) {
        fun.wraq.process.system.tower.Tower tower = Tower.instanceList.get(5);
        if (tower != null && tower.getCurrentPlayer() != null) {
            Player player = tower.getCurrentPlayer();
            if (player.tickCount % 100 == 0) {
                mobList.forEach(mob -> {
                    if (mob.isAlive()) {
                        Damage.causeTrueDamageToPlayer(mob, player, player.getMaxHealth() * 0.1);
                        LightningBolt lightningBolt = new LightningBolt(EntityType.LIGHTNING_BOLT, player.level());
                        lightningBolt.setVisualOnly(true);
                        lightningBolt.moveTo(player.position());
                        player.level().addFreshEntity(lightningBolt);
                    }
                });
            }
        }
    }

    public static void summonMob(int serialNum, Level level, List<Mob> mobList, List<Vec3> posList, int wave) {
        switch (serialNum) {
            case 0 -> summon1FloorMob(level, mobList, posList, wave);
            case 1 -> summon2FloorMob(level, mobList, posList);
            case 2 -> summon3FloorMob(level, mobList, posList);
            case 3 -> summon4FloorMob(level, mobList, posList);
            case 4 -> summon5FloorMob(level, mobList, posList);
            case 5 -> summon6FloorMob(level, mobList, posList);
        }
    }
}
