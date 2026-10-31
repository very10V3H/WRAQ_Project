package fun.wraq.events.mob;

import fun.wraq.common.Compute;
import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.util.MobAttrCsvLoader;
import fun.wraq.common.util.items.ItemAndRate;
import fun.wraq.events.mob.attribute.MobSpawnControllerAttributeOverrides;
import fun.wraq.process.system.element.Element;
import fun.wraq.series.events.dragonboat.DragonBoatFes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.IPlantable;

import java.util.*;
import java.util.stream.Collectors;

public abstract class MobSpawnController {
    public final Component mobName;
    public List<Mob> mobList = new ArrayList<>();
    public List<Vec3> canSpawnPos;
    public final int maxMobNum;
    public final int boundaryUpX;
    public final int boundaryUpY;
    public final int boundaryUpZ;
    public final int boundaryDownX;
    public final int boundaryDownY;
    public final int boundaryDownZ;
    public Level level;
    public final int mobPlayerRate;
    public final int averageLevel;
    public final int detectionRange;
    public final double summonOffset;
    public List<Boundary> multiBoundaryList = new ArrayList<>();
    public int preventRefreshDistance = 8;
    public boolean spawnFlag = false;

    /**
     * @return 怪物刷新间隔（单位：tick）。默认 36 秒（720 ticks），子类可覆写。
     */
    public int getSpawnInterval() {
        return Tick.s(36);
    }

    public Vec3 averagePos;
    public Set<Vec3> spawnedPos = new HashSet<>();
    public Map<Vec3, RateAttr> posToAttrAndDropMap = new HashMap<>();

    public static class RateAttr {

        // 生成等级
        public int xpLevel;

        // 属性倍率
        public double attributesRate;

        // 掉落物数量倍率
        public double dropRate;

        public RateAttr(int xpLevel, double attributesRate, double dropRate) {
            this.xpLevel = xpLevel;
            this.attributesRate = attributesRate;
            this.dropRate = dropRate;
        }

        public RateAttr(int xpLevel) {
            this.xpLevel = xpLevel;
            this.attributesRate = 1;
            this.dropRate = 1;
        }
    }

    public record Boundary(Vec3 upPos, Vec3 downPos) {
    }

    public MobSpawnController(Component mobName, List<Vec3> canSpawnPos, int maxMobNum,
                              int boundaryUpX, int boundaryUpY, int boundaryUpZ,
                              int boundaryDownX, int boundaryDownY, int boundaryDownZ,
                              double summonOffset, int detectionRange, Level level,
                              int mobPlayerRate, int averageLevel, int preventRefreshDistance) {
        this.canSpawnPos = canSpawnPos;
        this.maxMobNum = maxMobNum;
        this.boundaryUpX = boundaryUpX;
        this.boundaryUpY = boundaryUpY;
        this.boundaryUpZ = boundaryUpZ;
        this.boundaryDownX = boundaryDownX;
        this.boundaryDownY = boundaryDownY;
        this.boundaryDownZ = boundaryDownZ;
        this.summonOffset = summonOffset;
        this.detectionRange = detectionRange;
        this.level = level;
        this.mobPlayerRate = mobPlayerRate;
        this.averageLevel = averageLevel;
        this.mobName = mobName;
        this.preventRefreshDistance = preventRefreshDistance;

        if (!canSpawnPos.isEmpty()) {
            double averageX = 0;
            double averageY = 0;
            double averageZ = 0;
            for (Vec3 canSpawnPo : canSpawnPos) {
                averageX += canSpawnPo.x;
                averageY += canSpawnPo.y;
                averageZ += canSpawnPo.z;
            }
            averageX /= canSpawnPos.size();
            averageY /= canSpawnPos.size();
            averageZ /= canSpawnPos.size();
            averagePos = new Vec3(averageX, averageY, averageZ);
        }

        if (level != null && !level.isClientSide) {
            fun.wraq.process.system.afk.AfkSystem.register(this);
        }
    }

    public MobSpawnController(Component mobName, List<Vec3> canSpawnPos, int maxMobNum,
                              int boundaryUpX, int boundaryUpY, int boundaryUpZ,
                              int boundaryDownX, int boundaryDownY, int boundaryDownZ,
                              double summonOffset, int detectionRange, Level level, int mobPlayerRate, int averageLevel) {
        this(mobName, canSpawnPos, maxMobNum,
                boundaryUpX, boundaryUpY, boundaryUpZ,
                boundaryDownX, boundaryDownY, boundaryDownZ,
                summonOffset, detectionRange, level,
                mobPlayerRate, averageLevel, 8);
    }

    public MobSpawnController(Component mobName, List<Vec3> canSpawnPos, int maxMobNum,
                              int boundaryUpX, int boundaryUpZ, int boundaryDownX, int boundaryDownZ,
                              int detectionRange, Level level, int mobPlayerRate, int averageLevel,
                              int preventRefreshDistance) {
        this(mobName, canSpawnPos, maxMobNum, boundaryUpX, Integer.MAX_VALUE, boundaryUpZ,
                boundaryDownX, -Integer.MAX_VALUE, boundaryDownZ, 2, detectionRange,
                level, mobPlayerRate, averageLevel, preventRefreshDistance);
    }

    public MobSpawnController(Component mobName, List<Vec3> canSpawnPos,
                              int boundaryUpX, int boundaryUpZ, int boundaryDownX, int boundaryDownZ,
                              int detectionRange, Level level, int mobPlayerRate, int averageLevel) {
        this(mobName, canSpawnPos, canSpawnPos.size() * 3, boundaryUpX, Integer.MAX_VALUE, boundaryUpZ,
                boundaryDownX, -Integer.MAX_VALUE, boundaryDownZ, 2, detectionRange,
                level, mobPlayerRate, averageLevel);
    }

    public MobSpawnController(Component mobName, List<Vec3> canSpawnPos,
                              int boundaryUpX, int boundaryUpZ,
                              int boundaryDownX, int boundaryDownZ,
                              Level level, int averageLevel) {
        this(mobName, canSpawnPos, canSpawnPos.size() * 3, boundaryUpX, Integer.MAX_VALUE, boundaryUpZ,
                boundaryDownX, -Integer.MAX_VALUE, boundaryDownZ, 2, 16,
                level, 1, averageLevel);
    }

    public MobSpawnController(Component mobName, List<Vec3> canSpawnPos,
                              int boundaryUpX, int boundaryUpY, int boundaryUpZ,
                              int boundaryDownX, int boundaryDownY, int boundaryDownZ,
                              Level level, int averageLevel) {
        this(mobName, canSpawnPos, canSpawnPos.size() * 3, boundaryUpX, boundaryUpY, boundaryUpZ,
                boundaryDownX, boundaryDownY, boundaryDownZ, 2, 16,
                level, 1, averageLevel);
    }

    public MobSpawnController(Component mobName, List<Vec3> canSpawnPos,
                              int boundaryUpX, int boundaryUpY, int boundaryUpZ,
                              int boundaryDownX, int boundaryDownY, int boundaryDownZ,
                              int preventRefreshDistance, Level level, int averageLevel) {
        this(mobName, canSpawnPos, canSpawnPos.size() * 3, boundaryUpX, boundaryUpY, boundaryUpZ,
                boundaryDownX, boundaryDownY, boundaryDownZ, 2, 16,
                level, 1, averageLevel);
        this.preventRefreshDistance = preventRefreshDistance;
    }

    public MobSpawnController(Component mobName, List<Vec3> canSpawnPos,
                              int detectionRange, Level level, int mobPlayerRate, int averageLevel,
                              List<Boundary> multiBoundaryList) {
        this(mobName, canSpawnPos, canSpawnPos.size() * 3,
                Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE,
                -Integer.MAX_VALUE, -Integer.MAX_VALUE, -Integer.MAX_VALUE, 2, detectionRange,
                level, mobPlayerRate, averageLevel);
        this.multiBoundaryList = multiBoundaryList;
    }

    public MobSpawnController(Component mobName, Map<Vec3, RateAttr> attrAndDropRateMap,
                              Level level, List<Boundary> multiBoundaryList) {
        this(mobName, attrAndDropRateMap.keySet().stream().toList(),
                attrAndDropRateMap.size() * 3, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE,
                -Integer.MAX_VALUE, -Integer.MAX_VALUE, -Integer.MAX_VALUE, 2, 16,
                level, 1, averageLevel(attrAndDropRateMap));
        this.posToAttrAndDropMap = attrAndDropRateMap;
        this.multiBoundaryList = multiBoundaryList;

        Map<Integer, Double> dropRateMap = new HashMap<>();
        for (Map.Entry<Vec3, RateAttr> entry : attrAndDropRateMap.entrySet()) {
            dropRateMap.put(entry.getValue().xpLevel, entry.getValue().dropRate);
        }
        MobSpawn.MobBaseAttributes.mobXpDropRateMap.put(mobName.getString(), dropRateMap);
    }

    /** RateAttr 刷新点没有显式 averageLevel 时，以刷新点等级均值作为图鉴显示等级。 */
    private static int averageLevel(Map<Vec3, RateAttr> attrAndDropRateMap) {
        if (attrAndDropRateMap.isEmpty()) {
            return 1;
        }
        double average = attrAndDropRateMap.values().stream()
                .mapToInt(rateAttr -> rateAttr.xpLevel)
                .average()
                .orElse(1);
        return Math.max(1, (int) Math.round(average));
    }

    public void handleTick() {
        mobList.removeIf(mob -> !mob.isAlive());
        judgeOverBoundary();
        // 若允许生成，则将生成标记清零，生成就绪。
        if (spawnFlag) {
            spawnFlag = false;
            spawnedPos.clear();
        }
        Set<Player> players
                = this.level.getServer().getPlayerList().getPlayers().stream()
                .filter(player -> canSpawnPos.stream().anyMatch(pos -> player.position().distanceTo(pos) < 48))
                .collect(Collectors.toSet());
        // 区域内无玩家，则清理怪物。
        if (players.isEmpty()) {
            mobList.forEach(mob -> {
                mob.remove(Entity.RemovalReason.KILLED);
            });
            mobList.clear();
            return;
        }
        // 区域怪物数量达上限，返回。
        if (averagePos != null && level.getEntitiesOfClass(Mob.class,
                        AABB.ofSize(averagePos, 96, 96, 96)).stream()
                .filter(mob -> MobSpawn.getMobOriginName(mob).equals(mobName.getString()))
                .count() > maxMobNum) {
            return;
        }
        if (this.mobList.size() > maxMobNum) {
            return;
        }
        // 遍历节点，尝试生成怪物。
        canSpawnPos.forEach(pos -> {
            // 循环内再次判断怪物数量。
            if (this.mobList.size() > maxMobNum) {
                return;
            }
            // 如果在一个周期内，这个节点生成过怪物，则返回。
            if (spawnedPos.contains(pos)) {
                return;
            }
            // 若该点附近8格内怪物数量大于8，则不生成
            if (level.getEntitiesOfClass(Mob.class, AABB.ofSize(pos,
                            16, 16, 16))
                    .stream().filter(mob
                            -> MobSpawn.getMobOriginName(mob).equals(mobName.getString())).count() >= 8) {
                return;
            }
            // 该点探测附近玩家列表
            Set<Player> playerList = Compute.getNearPlayer(level, pos, detectionRange);
            // 玩家距离此刷新点距离小于指定格则不生成怪物
            if (playerList.stream()
                    .anyMatch(player -> player.position().distanceTo(pos) < preventRefreshDistance)) {
                return;
            }
            // 若没有玩家距离该点在48格内，则不生成
            if (players.stream().noneMatch(player -> player.position().distanceTo(pos) < 48)) {
                return;
            }
            // 满足条件。开始生成怪物，并将该点标记为已生成。
            spawnedPos.add(pos);
            spawnMob(playerList, pos);
        });
    }

    private void judgeOverBoundary() {
        mobList.forEach(mob -> {
            if (mob != null && mob.isAlive()) {
                if (!(mob instanceof Animal)) {
                    Player player = Compute.getNearestPlayer(mob, 32);
                    if (player != null && !player.isCreative() && !player.isSpectator()) {
                        mob.setTarget(player);
                    }
                }
                if (getElement() != null) {
                    Element.provideElement(mob, getElement().type(), getElement().value());
                }
                eachMobTick(mob);
                // 若怪物越过边界 则将怪物随机传送至可重生地点
                if (!multiBoundaryList.isEmpty()) {
                    boolean mobIsInBoundary = false;
                    for (Boundary boundary : multiBoundaryList) {
                        if (mob.getX() > boundary.downPos.x && mob.getY() > boundary.downPos.y
                                && mob.getZ() > boundary.downPos.z && mob.getX() < boundary.upPos.x
                                && mob.getY() < boundary.upPos.y && mob.getZ() < boundary.upPos.z) {
                            mobIsInBoundary = true;
                            break;
                        }
                    }
                    if (!mobIsInBoundary) {
                        mob.moveTo(canSpawnPos.get(new Random().nextInt(canSpawnPos.size())));
                    }
                } else if (mob.getX() > boundaryUpX || mob.getX() < boundaryDownX
                        || mob.getY() > boundaryUpY || mob.getY() < boundaryDownY
                        || mob.getZ() > boundaryUpZ || mob.getZ() < boundaryDownZ) {
                    mob.moveTo(canSpawnPos.get(new Random().nextInt(canSpawnPos.size())));
                }
            }
        });
    }

    private void spawnMob(Set<Player> playerList, Vec3 pos) {
        int summonTimes = 3;
        if (canSpawnPos.size() == 1) {
            summonTimes = 3 + playerList.size();
        }
        Random r = new Random();
        for (int i = 0; i < summonTimes; i++) {
            Mob mob = this.setMobItem();

            int xpLevel = Math.max(1, averageLevel + 5 - r.nextInt(11));
            // 设置等级
            if (!posToAttrAndDropMap.isEmpty()) {
                xpLevel = posToAttrAndDropMap.get(pos).xpLevel;
            }
            MobSpawn.setMobCustomName(mob, mobName, xpLevel);

            // 设置属性
            double attributeRate = posToAttrAndDropMap.isEmpty() ? 1 : posToAttrAndDropMap.get(pos).attributesRate;
            MobAttributes effectiveAttributes = MobSpawnControllerAttributeOverrides.resolve(
                    getAttributeId(), getMobAttributes(), attributeRate);
            MobSpawn.MobBaseAttributes.setMobBaseAttributes(mob, effectiveAttributes);
            mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(attributeRate);

            // 设置掉落
            MobSpawn.dropList.put(MobSpawn.getMobOriginName(mob), getDropList());
            if (!getDropList(xpLevel).isEmpty()) {
                MobSpawn.dropList.put(mob.getName().getString(), getDropList(xpLevel));
            }

            /*applyCsvAttributes(mob, playerList.size());*/
            DragonBoatFes.handleOnMobSpawn(mob);
            Vec3 offset = Vec3.ZERO;
            if (summonOffset > 0) {
                offset = new Vec3(
                        r.nextDouble(summonOffset) - summonOffset / 2,
                        r.nextDouble(summonOffset) - summonOffset / 2,
                        r.nextDouble(summonOffset) - summonOffset / 2
                );
            }
            Vec3 targetPos = pos.add(0.5, 0.5, 0.5).add(offset);
            Block block = level.getBlockState(
                    new BlockPos((int) targetPos.x, (int) targetPos.y, (int) targetPos.z)).getBlock();
            if (block instanceof IPlantable
                    || block instanceof SnowLayerBlock
                    || block.equals(Blocks.AIR)) {
                mob.moveTo(targetPos);
            } else {
                mob.moveTo(pos.add(0.5, 0.5, 0.5));
            }
            this.mobList.add(mob);
            this.level.addFreshEntity(mob);
            LivingEntity mounts = getMounts();
            if (mounts != null) {
                mounts.moveTo(mob.position());
                level.addFreshEntity(mounts);
                mob.startRiding(mounts);
                MobSpawn.mountsMap.put(mounts, mob);
            }
        }
    }

    public LivingEntity getMounts() {
        return null;
    }

    /** Apply CSV attributes to a spawned mob, overriding hardcoded values if a CSV entry exists */
    private void applyCsvAttributes(Mob mob, int playerCount) {
        String originName = MobSpawn.getMobOriginName(mob);
        MobAttributes csvAttrs = MobAttrCsvLoader.getScaledMobAttributes(originName, playerCount);
        if (csvAttrs != null) {
            MobSpawn.MobBaseAttributes.setMobBaseAttributes(mob, csvAttrs);
        }
    }

    // 生成怪物
    public abstract Mob setMobItem();

    /** 稳定的属性配置 ID，默认使用控制器类名。 */
    public String getAttributeId() {
        return getClass().getSimpleName();
    }

    // 每只怪物的tick
    public void eachMobTick(Mob mob) {

    }

    public List<ItemAndRate> getDropList() {
        return List.of();
    }

    public List<ItemAndRate> getDropList(int xpLevel) {
        return List.of();
    }

    public abstract String getKillCountDataKey();

    public abstract MobAttributes getMobAttributes();

    public Element.Unit getElement() {
        return null;
    }

    public List<Component> getIntroduction() {
        return List.of();
    }
}
