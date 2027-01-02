package fun.wraq.process.system.tower;

import fun.wraq.events.mob.chapter1.LakeDrownSpawnController;
import fun.wraq.events.mob.chapter2.HuskSpawnController;
import fun.wraq.events.mob.chapter3_nether.MagmaSpawnController;
import fun.wraq.events.mob.chapter3_nether.PiglinSpawnController;
import fun.wraq.events.mob.chapter3_nether.NetherSkeletonSpawnController;
import fun.wraq.events.mob.chapter3_nether.WitherSkeletonSpawnController;
import fun.wraq.events.mob.instance.instances.dimension.NetherInstance;
import net.minecraft.world.entity.monster.piglin.Piglin;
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
import fun.wraq.process.system.skill.skillv2.network.SkillVisualS2CPacket;
import net.minecraft.world.entity.Mob;
import fun.wraq.events.mob.instance.instances.element.IceInstance;
import net.minecraft.world.entity.monster.Skeleton;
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

    public static void summon2FloorMob(Level level, List<Mob> mobList, List<Vec3> points, int wave) {
        if (wave == 1) {
            spawnGroup(level, mobList, points.get(0), LakeDrownSpawnController.getInstance(level), 0);
            spawnGroup(level, mobList, points.get(1), HuskSpawnController.getInstance(level), 0);
            spawnGroup(level, mobList, points.get(2), MagmaSpawnController.getInstance(level), 0);
            spawnGroup(level, mobList, points.get(3), PiglinSpawnController.getInstance(level), 0);
        } else {
            Vec3 center = points.get(0);
            Mob boss = NetherInstance.getInstance().spawnBossAt(level, center, 1);
            var element = NetherInstance.getInstance().getElementUnit();
            fun.wraq.process.system.element.Element.provideElement(boss, element.type(), element.value());
            addTowerMob(level, mobList, boss);
            spawnGroup(level, mobList, center, NetherSkeletonSpawnController.getInstance(level), -2);
            spawnGroup(level, mobList, center, WitherSkeletonSpawnController.getInstance(level), 2);
        }
    }

    private static void spawnGroup(Level level, List<Mob> mobs, Vec3 center, MobSpawnController controller, int z) {
        for (int i = -1; i <= 1; i++) {
            Mob mob = controller.spawnMobAt(level, center.add(2 * i, 0, z));
            if (mob instanceof Piglin piglin) piglin.setImmuneToZombification(true);
            addTowerMob(level, mobs, mob);
        }
    }

    private static void addTowerMob(Level level, List<Mob> mobs, Mob mob) {
        markTowerMob(mob);
        level.addFreshEntity(mob);
        mobs.add(mob);
    }

    public static void summon3FloorMob(Level level, List<Mob> mobList, List<Vec3> posList) {
        Player challenger = Tower.instanceList.get(Tower.ICE_FLOOR).getCurrentPlayer();
        if (challenger == null) return;
        var knight = IceInstance.getInstance().createKnight(level, posList.get(0), 1, 18);
        knight.setChallenger(challenger);
        markTowerMob(knight);
        if (level.addFreshEntity(knight)) mobList.add(knight);
    }

    static void equipElement(Mob mob, int floor, Item helmet) {
        mob.setItemSlot(EquipmentSlot.HEAD, helmet.getDefaultInstance());
        switch (floor) {
            case 3 -> {
                mob.setItemSlot(EquipmentSlot.CHEST, ModItems.MOB_ARMOR_STONE_ELEMENT_CHEST.get().getDefaultInstance());
                mob.setItemSlot(EquipmentSlot.LEGS, ModItems.MOB_ARMOR_STONE_ELEMENT_LEGGINGS.get().getDefaultInstance());
                mob.setItemSlot(EquipmentSlot.FEET, ModItems.MOB_ARMOR_STONE_ELEMENT_BOOTS.get().getDefaultInstance());
                mob.setItemSlot(EquipmentSlot.MAINHAND, ModItems.MINE_SWORD_0.get().getDefaultInstance());
            }
            case 4 -> {
                mob.setItemSlot(EquipmentSlot.CHEST, ModItems.MOB_ARMOR_ICE_ELEMENT_CHEST.get().getDefaultInstance());
                mob.setItemSlot(EquipmentSlot.LEGS, ModItems.MOB_ARMOR_ICE_ELEMENT_LEGGINGS.get().getDefaultInstance());
                mob.setItemSlot(EquipmentSlot.FEET, ModItems.MOB_ARMOR_ICE_ELEMENT_BOOTS.get().getDefaultInstance());
                mob.setItemSlot(EquipmentSlot.MAINHAND, ModItems.ICE_SWORD.get().getDefaultInstance());
            }
            case 5 -> {
                mob.setItemSlot(EquipmentSlot.CHEST, ModItems.MOB_ARMOR_LIGHTNING_ELEMENT_CHEST.get().getDefaultInstance());
                mob.setItemSlot(EquipmentSlot.LEGS, ModItems.MOB_ARMOR_LIGHTNING_ELEMENT_LEGGINGS.get().getDefaultInstance());
                mob.setItemSlot(EquipmentSlot.FEET, ModItems.MOB_ARMOR_LIGHTNING_ELEMENT_BOOTS.get().getDefaultInstance());
                mob.setItemSlot(EquipmentSlot.MAINHAND, Items.IRON_SWORD.getDefaultInstance());
            }
        }
    }

    public static void summon4FloorMob(Level level, List<Mob> mobs, List<Vec3> points, int wave) {
        Player challenger = Tower.instanceList.get(3).getCurrentPlayer();
        if (challenger == null) return;
        if (wave == 1) {
            var bones = fun.wraq.series.overworld.wind.mob.WindSkeletonSpawnController.getInstance(level);
            var callers = fun.wraq.series.overworld.wind.mob.WindJungleMob0SpawnController.getInstance();
            for (Vec3 point : points) {
                spawnGroup(level, mobs, point, bones, -1);
                addTowerMob(level, mobs, callers.createCaller(level, point.add(0, 0, 1)));
            }
            for (Mob mob : mobs) mob.setTarget(challenger);
        } else {
            Vec3 center = points.get(0).lerp(points.get(2), .5);
            fun.wraq.process.system.teamInstance.instances.blackCastle.NewCastleInstance.startCorridor(
                    (net.minecraft.server.level.ServerLevel) level, challenger, center, mobs);
        }
    }

    public static void summon5FloorMob(Level level, List<Mob> mobList, List<Vec3> posList) {
        for (Vec3 pos : posList) {
            for (int i = 0; i < 3; i++) {
                Zombie zombie = new Zombie(EntityType.ZOMBIE, level);

                Item helmet = ModItems.MOB_ARMOR_TOWER_5_FLOOR_HELMET.get();

                MobSpawn.setMobCustomName(zombie, helmet, Component.literal("本源凛冰元素").withStyle(CustomStyle.styleOfIce));
                equipElement(zombie, 4, helmet);

                MobSpawn.MobBaseAttributes.xpLevel.put(MobSpawn.getMobOriginName(zombie), 180);
                MobSpawn.MobBaseAttributes.setMobBaseAttributes(zombie, 2500, 200, 200,
                        0.5, 5, 0.4, 55, 25, 800 * Math.pow(10, 4), 0.45);

                zombie.setHealth(zombie.getMaxHealth());
                zombie.setBaby(true);

                Random random = new Random();
                zombie.moveTo(pos.add(random.nextDouble(6) - 3, 0, random.nextDouble(6) - 3));
                addTowerMob(level, mobList, zombie);
            }
        }
    }

    public static void summon6FloorMob(Level level, List<Mob> mobList, List<Vec3> posList) {
        for (Vec3 pos : posList) {
            Zombie zombie = new Zombie(EntityType.ZOMBIE, level);

            Item helmet = ModItems.MOB_ARMOR_TOWER_6_FLOOR_HELMET.get();

            MobSpawn.setMobCustomName(zombie, helmet, Component.literal("本源怒雷元素").withStyle(CustomStyle.styleOfLightning));
            equipElement(zombie, 5, helmet);

            MobSpawn.MobBaseAttributes.xpLevel.put(MobSpawn.getMobOriginName(zombie), 200);
            MobSpawn.MobBaseAttributes.setMobBaseAttributes(zombie, 3500, 250, 250,
                    0.5, 5, 0.5, 70, 25, 3000 * Math.pow(10, 4), 0.45);

            zombie.setHealth(zombie.getMaxHealth());

            zombie.moveTo(pos);
            addTowerMob(level, mobList, zombie);
        }
    }

    public static boolean playerIsChallenging2Floor(Player player) {
        fun.wraq.process.system.tower.Tower tower = fun.wraq.process.system.tower.Tower.instanceList.get(1);
        if (tower != null && tower.getCurrentPlayer() != null) {
            return tower.getCurrentPlayer().equals(player);
        }
        return false;
    }

    public static double playerIsChallenging5FloorDamageDecrease(Player player) {
        fun.wraq.process.system.tower.Tower tower = fun.wraq.process.system.tower.Tower.instanceList.get(4);
        if (tower != null && tower.getCurrentPlayer() != null) {
            if (player.equals(tower.getCurrentPlayer()))
                // 第五层按原速衰减，调整星级时限不改变同一时刻的伤害。
                return (double) Math.max(0, Tick.get() - tower.getStartTime()) / (240 * 20);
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
                        SkillVisualS2CPacket.lightning(player.level(), player.position(), false);
                    }
                });
            }
        }
    }

    public static void summonMob(int serialNum, Level level, List<Mob> mobList, List<Vec3> posList, int wave) {
        switch (serialNum) {
            case 0 -> summon1FloorMob(level, mobList, posList, wave);
            case 1 -> summon2FloorMob(level, mobList, posList, wave);
            case Tower.ICE_FLOOR -> summon3FloorMob(level, mobList, posList);
            case 3 -> summon4FloorMob(level, mobList, posList, wave);
            case 4 -> summon5FloorMob(level, mobList, posList);
            case 5 -> summon6FloorMob(level, mobList, posList);
        }
    }
}
