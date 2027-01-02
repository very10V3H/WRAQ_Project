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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
    private static final int LOCAL_SPAWN_RADIUS = 16;
    private static final int LOCAL_SPAWN_THRESHOLD = 16;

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
    protected boolean singleMobPerPoint = false;
    protected boolean fixedSpawnLevel;
    private final Map<UUID, Vec3> spawnOrigins = new HashMap<>();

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
            // 单怪点按出生坐标占位，追击离开原位也不会在下一轮重复刷新。
            if (singleMobPerPoint) {
                spawnOrigins.keySet().retainAll(mobList.stream().map(Mob::getUUID).collect(Collectors.toSet()));
                spawnedPos.addAll(spawnOrigins.values());
            }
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
            spawnOrigins.clear();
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
            // 只检查玩家附近的刷新点，避免对远处节点做实体查询。
            if (players.stream().noneMatch(player -> player.position().distanceToSqr(pos) < 48 * 48)) {
                return;
            }
            // 该点探测附近玩家列表
            Set<Player> playerList = Compute.getNearPlayer(level, pos, detectionRange);
            // 玩家距离此刷新点距离小于指定格则不生成怪物
            if (playerList.stream()
                    .anyMatch(player -> player.position().distanceTo(pos) < preventRefreshDistance)) {
                return;
            }
            if (isSpawnPointCrowded(pos)) {
                return;
            }
            // 满足条件。开始生成怪物，并将该点标记为已生成。
            spawnedPos.add(pos);
            spawnMob(playerList, pos);
        });
    }

    private boolean isSpawnPointCrowded(Vec3 pos) {
        // 共用一次查询，保留原有中心 16×16×16 方盒内的防堆积判定。
        AABB core = AABB.ofSize(pos, 16, 16, 16);
        int diameter = LOCAL_SPAWN_RADIUS * 2;
        String name = mobName.getString();
        int coreCount = 0, nearbyCount = 0;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, AABB.ofSize(pos, diameter, diameter, diameter))) {
            if (!mob.isAlive() || !name.equals(MobSpawn.getMobOriginName(mob))) continue;
            if (core.intersects(mob.getBoundingBox()) && ++coreCount >= 8) return true;
            if (mob.distanceToSqr(pos) <= LOCAL_SPAWN_RADIUS * LOCAL_SPAWN_RADIUS
                    && ++nearbyCount > LOCAL_SPAWN_THRESHOLD) return true;
        }
        return false;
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
                        returnToSpawn(mob);
                    }
                } else if (mob.getX() > boundaryUpX || mob.getX() < boundaryDownX
                        || mob.getY() > boundaryUpY || mob.getY() < boundaryDownY
                        || mob.getZ() > boundaryUpZ || mob.getZ() < boundaryDownZ) {
                    returnToSpawn(mob);
                }
            }
        });
    }

    private void returnToSpawn(Mob mob) {
        Vec3 origin = spawnOrigins.get(mob.getUUID());
        mob.moveTo(origin != null ? origin : canSpawnPos.get(new Random().nextInt(canSpawnPos.size())));
    }

    private void spawnMob(Set<Player> playerList, Vec3 pos) {
        int summonTimes = singleMobPerPoint ? 1 : 3 + (canSpawnPos.size() == 1 ? playerList.size() : 0);
        Random r = new Random();
        for (int i = 0; i < summonTimes; i++) {
            Mob mob = this.setMobItem();
            // AI-Generated, 2026-12-13: 生成怪物的全套装备打上「不可破坏」，防止耐久被打掉
            makeEquipmentUnbreakable(mob);

            int xpLevel = fixedSpawnLevel ? averageLevel : Math.max(1, averageLevel + 5 - r.nextInt(11));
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
            boolean added = this.level.addFreshEntity(mob);
            if (singleMobPerPoint) {
                if (!added) {
                    mobList.remove(mob);
                    return;
                }
                spawnOrigins.put(mob.getUUID(), pos);
            }
            LivingEntity mounts = getMounts();
            if (mounts != null) {
                mounts.moveTo(mob.position());
                level.addFreshEntity(mounts);
                mob.startRiding(mounts);
                MobSpawn.mountsMap.put(mounts, mob);
            }
        }
    }

    /**
     * AI-Generated, 2026-12-13
     * 在指定位置生成一只本控制器的怪物，供副本 / 本源回廊等外部系统复用。
     * <p>
     * <b>属性解析链路与 {@link #spawnMob(Set, Vec3)} 完全一致</b>：先 {@link #setMobItem()} 造怪，
     * 写显示名（属性表的 key）后经
     * {@link MobSpawnControllerAttributeOverrides#resolve(String, MobAttributes, double)} 解析属性，
     * 再交给 {@link MobSpawn.MobBaseAttributes#setMobBaseAttributes(Mob, MobAttributes)} 登记。
     * 因此 {@code /vmd mobattr} 对该控制器的调整会同样作用到这些怪身上。
     * <p>
     * <b>只构建怪物，不负责入场</b>：方法返回后由调用方按需打标并 {@code level.addFreshEntity(mob)}。
     * 这样既能让外部系统的怪物在入场前完成打标（例如本源回廊的塔内怪物标记），
     * 也避免把怪物加入 {@link #mobList} —— 该列表由刷怪控制器自己的 tick 管理（越界传送、无玩家清理），
     * 外部系统的怪物一旦加进去就会被拉回控制器的刷新点 / 被清掉。
     *
     * @param pos           生成位置（直接使用，不额外加偏移）
     * @param xpLevel       显示等级（同时写入属性表的等级）
     * @param attributeRate 属性倍率；外部系统通常传 1.0（不额外缩放）
     * @return 已设置好名称 / 属性 / 元素，尚未加入世界、也未加入 {@link #mobList} 的怪物
     */
    public Mob spawnMobAt(Vec3 pos, int xpLevel, double attributeRate) {
        return prepareSpawn(setMobItem(), pos, xpLevel, attributeRate);
    }

    // 跨维度副本只指定本次创建实体的世界，不修改野外控制器绑定的世界。
    public Mob spawnMobAt(Level target, Vec3 pos) {
        return prepareSpawn(setMobItem(target), pos, averageLevel, 1.0);
    }

    protected Mob setMobItem(Level target) {
        if (target != level) throw new IllegalArgumentException("Controller requires its own level");
        return setMobItem();
    }

    private Mob prepareSpawn(Mob mob, Vec3 pos, int xpLevel, double attributeRate) {
        makeEquipmentUnbreakable(mob);
        MobSpawn.setMobCustomName(mob, mobName, xpLevel);
        MobSpawn.MobBaseAttributes.xpLevel.put(MobSpawn.getMobOriginName(mob), xpLevel);
        MobAttributes effectiveAttributes = MobSpawnControllerAttributeOverrides.resolve(
                getAttributeId(), getMobAttributes(), attributeRate);
        MobSpawn.MobBaseAttributes.setMobBaseAttributes(mob, effectiveAttributes);
        mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(attributeRate);
        Element.Unit element = getElement();
        if (element != null) {
            Element.provideElement(mob, element.type(), element.value());
        }
        mob.setHealth(mob.getMaxHealth());
        mob.moveTo(pos);
        return mob;
    }

    /** 使用控制器自身的平均等级、1.0 倍属性倍率生成怪物。 */
    public Mob spawnMobAt(Vec3 pos) {
        return spawnMobAt(pos, averageLevel, 1.0);
    }

    /** 使用 1.0 倍属性倍率生成怪物。 */
    public Mob spawnMobAt(Vec3 pos, int xpLevel) {
        return spawnMobAt(pos, xpLevel, 1.0);
    }

    /**
     * AI-Generated, 2026-12-13
     * 给生成怪物的全部装备（主手 / 副手 / 四件护甲）打上原版「不可破坏」标签，
     * 防止怪物装备的耐久被消耗掉。空槽跳过。
     */
    private static void makeEquipmentUnbreakable(Mob mob) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = mob.getItemBySlot(slot);
            if (!stack.isEmpty()) {
                stack.getOrCreateTag().putBoolean("Unbreakable", true);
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
