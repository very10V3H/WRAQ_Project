package fun.wraq.events.mob.instance;

import fun.wraq.common.Compute;
import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.Utils;
import fun.wraq.common.util.items.AdjustStackBeforeGive;
import fun.wraq.common.util.items.ItemAndRate;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.events.mob.attribute.BossAttributeOverrides;
import fun.wraq.process.func.item.InventoryOperation;
import fun.wraq.process.system.achievement.AchievementManager;
import fun.wraq.process.system.element.Element;
import fun.wraq.process.system.forge.ForgeEquipUtils;
import fun.wraq.process.system.missions.mainline.MainQuestHelper;
import fun.wraq.process.system.missions.mission2.MissionV2Helper;
import fun.wraq.process.system.reason.Reason;
import fun.wraq.process.system.worldtext.WorldTextDataManager;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.instance.series.purple.PurpleIronCommon;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.RandomUtils;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.CopyOnWriteArraySet;

public abstract class NoTeamInstance {
    public List<ServerBossEvent> bossInfoList = new ArrayList<>();
    public final Vec3 pos;
    public final double range;
    public List<Mob> mobList = new ArrayList<>();
    public Mob lastMob;
    public int summonTick = 0;
    public int delayTick;
    public boolean inChallenge;
    public final Vec3 armorStandPos;
    public final MutableComponent name;
    private static final int MARKER_RADIUS = 16;
    private static final int MARKER_DELAY = 60;
    // 望山阁不同楼层的领主范围重叠，只清除本实例登记的文字。
    private final Set<Vec3> worldTextPositions = new HashSet<>();
    private BossSummonMarker marker;
    private int markerSummonTick = -1;
    private UUID markerClicker;
    boolean ready;
    public final int level;
    public Set<Player> players = new CopyOnWriteArraySet<>();
    public int spawnTick = 0;
    public int clearTick = 0;
    /** 主 Boss 死亡只记录一次主线通关目标，不等待信徒等小怪清空。 */
    private boolean mainBossRecorded;
    protected long startTime;

    public NoTeamInstance(final Vec3 pos, final double range, final int delayTick,
                          final Vec3 armorStandPos, final MutableComponent name, int level) {
        this.pos = pos;
        this.range = range;
        this.delayTick = delayTick;
        this.inChallenge = false;
        this.armorStandPos = armorStandPos;
        this.name = name;
        this.ready = false;
        this.level = level;
    }

    public boolean anyMobAlive() {
        return mobList.stream().anyMatch(mob -> mob != null && mob.isAlive());
    }

    /** 主 Boss 死亡即记录主线通关目标，信徒仍存活也不阻止记录。 */
    protected boolean mainBossDefeated() {
        return !mobList.get(0).isAlive();
    }

    private void recordMainBossDefeat() {
        if (mainBossRecorded || mobList.isEmpty()) {
            return;
        }
        Mob mainBoss = mobList.get(0);
        if (mainBoss == null || !mainBossDefeated()) {
            return;
        }
        mainBossRecorded = true;
        players.forEach(player -> {
            if (player != null) {
                MainQuestHelper.recordInstance(player, name.getString());
                AchievementManager.onInstanceClear(player, name.getString());
            }
        });
    }

    private boolean canSummon(ServerLevel level, int tick) {
        if (markerSummonTick >= 0) {
            if (tick < markerSummonTick) {
                return false;
            }
            UUID clicker = markerClicker;
            clearMarker();
            if (requiresMarkerClick()) {
                Player player = clicker == null ? null : level.getPlayerByUUID(clicker);
                return player != null && isInRange(player) && allowSummon(player);
            }
            return level.players().stream().anyMatch(player -> isInRange(player) && allowSummon(player));
        }
        if (!allowAutoStart()) {
            return ready;
        }
        if (requiresMarkerClick() || level.players().stream().anyMatch(this::isNearMarker)) {
            if (marker == null || !marker.isActive()) {
                clearMarker();
                marker = new BossSummonMarker(level, pos, getMarkerItem());
                summonLeftSecondsArmorStand(level);
            }
            return false;
        }
        clearMarker();
        return level.players().stream().anyMatch(player -> isInRange(player) && allowSummon(player));
    }

    boolean isInRange(Player player) {
        return player.isAlive() && !player.isSpectator()
                && Compute.getHorizonDistance(player.position(), pos) < range;
    }

    private boolean isNearMarker(Player player) {
        return player.isAlive() && !player.isSpectator()
                && player.position().distanceToSqr(pos) <= MARKER_RADIUS * MARKER_RADIUS;
    }

    boolean clickMarker(ServerLevel level, Player player, Entity target) {
        if (marker == null || !marker.matches(target)) {
            return false;
        }
        int tick = Tick.get();
        if (inChallenge || tick < summonTick || !isNearMarker(player) || target.level() != level) {
            return true;
        }
        if (!allowSummon(player)) {
            if (disallowReason(player) != null) {
                Compute.sendFormatMSG(player, prefix(), disallowReason(player));
            }
            return true;
        }
        marker.dissolve(level);
        marker = null;
        markerClicker = player.getUUID();
        markerSummonTick = tick + MARKER_DELAY;
        ready = false;
        summonLeftSecondsArmorStand(level);
        return true;
    }

    void clearMarker() {
        if (marker != null) {
            marker.discard();
            marker = null;
        }
        markerSummonTick = -1;
        markerClicker = null;
    }

    public void detectAndSummonThenHandleTick(ServerLevel level) {
        int tick = Tick.get();
        if (!inChallenge && tick >= summonTick && !anyMobAlive() && canSummon(level, tick)) {
            mobList.clear();
            bossInfoList.clear();
            mainBossRecorded = false;
            inChallenge = true;
            spawnTick = Tick.get();
            players.addAll(getNearPlayers(level));
            clearWorldText(level);
            summonModule(level);
            startTime = System.currentTimeMillis();
        }
        if (inChallenge && getNearPlayers(level).isEmpty()
                && (players.isEmpty() || players.stream().allMatch(LivingEntity::isDeadOrDying))) {
            reset(tick, true);
            clearWorldText(level);
        }
        if (inChallenge && spawnTick != Tick.get()) {
            players.removeIf(Objects::isNull);
            recordMainBossDefeat();
            tickModule();
            if (clearTick == Tick.get()) {
                rewardPlayers();
                reset(tick, false);
                clearWorldText(level);
                return;
            }
            if (!anyMobAlive() && clearTick < Tick.get()) {
                clearTick = Tick.get() + 60;
            } else {
                for (Mob mob : mobList) {
                    if (mob != null && mob.isAlive()) {
                        if (Compute.getHorizonDistance(mob.position(), pos) > range) {
                            mob.moveTo(pos);
                        }
                        lastMob = mob;
                        if (getElementUnit() != null) {
                            Element.provideElement(mob, getElementUnit().type(), getElementUnit().value());
                        }
                    }
                }
            }
        }
    }

    public void tickModule() {

    }

    public Element.Unit getElementUnit() {
        return null;
    }

    public abstract void summonModule(Level level);

    public Item getSummonNeedItem() {
        return ModItems.NOTE_PAPER.get();
    }

    public Item getRewardNeedItem() {
        return ModItems.REASON.get();
    }

    public int getRewardNeedCount() {
        return 1;
    }

    public Component getRewardCostDescription() {
        if (getRewardNeedItem() == ModItems.REASON.get()) {
            return Te.s(getRewardNeedCount() + "理智", CustomStyle.styleOfFlexible);
        }
        return Te.s(getRewardNeedCount() + " 个", CustomStyle.styleOfFlexible,
                getRewardNeedItem().getDefaultInstance().getHoverName());
    }

    public int getRewardNum() {
        return 1;
    }

    private boolean checkReason(Player player) {
        if (getRewardNeedItem().equals(ModItems.REASON.get())) {
            return Reason.getPlayerReasonValue(player) >= getRewardNeedCount();
        }
        return false;
    }

    public void rewardPlayers() {
        players.forEach(player -> {
            if (player != null && !this.mobList.isEmpty() && this.mobList.get(0) != null) {
                // 主线通关目标在 recordMainBossDefeat 中按主 Boss 死亡记录，
                // 不再等到所有信徒死亡后的 rewardPlayers。
                grantFirstClearReward(player);
                if (!player.isCreative() && !allowReward(player) && allowRewardCondition() != null) {
                    Compute.sendFormatMSG(player, Component.literal("副本").withStyle(ChatFormatting.RED),
                            allowRewardCondition());
                    return;
                }
                if (InventoryOperation.checkItemRemoveIfHas(player,
                        List.of(new ItemStack(getRewardNeedItem(), getRewardNeedCount())))
                        || checkReason(player)) {
                    if (checkReason(player)) {
                        Reason.addOrCostPlayerReasonValue(player, -getRewardNeedCount());
                    }
                    List<ItemAndRate> rewardList = getRewardList();
                    rewardList.forEach(itemAndRate -> {
                        ItemStack copyStack = itemAndRate.getItemStack().copy();
                        Item copyItem = copyStack.getItem();
                        AdjustStackBeforeGive adjustStackBeforeGive = stack -> {
                            ForgeEquipUtils.setForgeQualityOnEquip(stack, RandomUtils.nextInt(2, 6));
                        };
                        boolean isEquip
                                = Utils.mainHandTag.containsKey(copyItem) || Utils.armorTag.containsKey(copyItem);
                        ItemStack rewardStack = itemAndRate.sendBossReward(player, getKillCountDataKey(), getRewardNum(),
                                isEquip ? adjustStackBeforeGive : null);
                        boolean reward = !rewardStack.is(Items.AIR);
                        if (itemAndRate.getRate() <= 0.01 && reward) {
                            if (isEquip) {
                                Compute.forgingHoverName(rewardStack);
                            }
                            Compute.formatBroad(prefix(),
                                    Te.s(player.getDisplayName(), "击败", name,
                                            "获得了", rewardStack));
                            if (copyItem instanceof PurpleIronCommon) {
                                NoTeamInstanceModule.putPlayerAllowReward(player,
                                        NoTeamInstanceModule.AllowRewardKey.iceKnight, true);
                            }
                        }
                    });
                    MobSpawn.incrementPlayerKillCount(player, name.getString());
                    exReward(player);
                } else {
                    if (getRewardNeedItem().equals(ModItems.REASON.get()) && !checkReason(player)) {
                        Compute.sendFormatMSG(player, Te.s("副本", CustomStyle.styleOfRed),
                                Te.s("需要至少", getRewardNeedCount() + "理智",
                                        CustomStyle.styleOfFlexible, "才能获取奖励."));
                    } else {
                        Compute.sendFormatMSG(player, Component.literal("副本").withStyle(ChatFormatting.RED),
                                Component.literal("你的背包中没有 ").withStyle(ChatFormatting.WHITE).
                                        append(getRewardNeedItem().getDefaultInstance().getDisplayName()).
                                        append(Te.s(" * " + getRewardNeedCount(), ChatFormatting.AQUA)).
                                        append(Component.literal(" 因此你无法获得奖励").withStyle(ChatFormatting.WHITE)));
                    }
                }
                MissionV2Helper.onChallengeFinished(player, name.getString());
            }
        });
    }

    public boolean playerHasItem(Player player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(getSummonNeedItem())) return true;
        }
        return false;
    }

    @Nullable
    public Component getExtraInfo() {
        return null;
    }

    boolean shouldUpdateWorldText(int tick) {
        if (inChallenge) {
            return false;
        }
        int deadline = markerSummonTick >= 0 ? markerSummonTick : summonTick;
        return tick <= deadline ? (deadline - tick) % Tick.s(1) == 0 : tick % Tick.s(1) == 0;
    }

    public void summonLeftSecondsArmorStand(Level level) {
        clearWorldText(level);
        if (!getNearPlayers(level).isEmpty() && !inChallenge) {
            int tick = Tick.get();
            int count = 2;
            if (tick >= summonTick) {
                if (markerSummonTick >= 0) {
                    int seconds = remainingSeconds(markerSummonTick, tick);
                    summonArmorStand(level, new Vec3(0, -0.25, 0), Te.s("领主将在 ", seconds + " 秒后出现", ChatFormatting.AQUA));
                } else if (marker != null) {
                    summonArmorStand(level, new Vec3(0, -0.25, 0), Te.s("点击", ChatFormatting.AQUA,
                            getMarkerItem().getDefaultInstance().getHoverName(), "，3秒后召唤领主", ChatFormatting.AQUA));
                } else if (allowAutoStart()) {
                    summonArmorStand(level, new Vec3(0, -0.25, 0), Te.s("领主即将出现", ChatFormatting.AQUA));
                } else if (getSummonNeedItem().equals(ModItems.REASON.get())) {
                    summonArmorStand(level, new Vec3(0, -0.25, 0), Te.s("手持",
                            ModItems.NOTE_PAPER.get(), "右键以召唤", ChatFormatting.AQUA));
                } else {
                    summonArmorStand(level, new Vec3(0, -0.25, 0), Te.s("手持",
                            getSummonNeedItem().getDefaultInstance().getDisplayName(),
                            "右键以召唤", ChatFormatting.AQUA));
                }
                if (getRewardNeedCount() > 0) {
                    summonArmorStand(level, new Vec3(0, -0.25 * count, 0),
                            Te.s("获取奖励需要消耗", getRewardCostDescription()));
                    count ++;
                }
                if (getExtraInfo() != null) {
                    summonArmorStand(level, new Vec3(0, -0.25 * count, 0), getExtraInfo());
                }
            } else {
                summonArmorStand(level, new Vec3(0, -0.25, 0), Component.literal("剩余:").withStyle(ChatFormatting.WHITE).
                        append(Component.literal(String.valueOf(remainingSeconds(summonTick, tick))).withStyle(ChatFormatting.WHITE)).
                        append(Component.literal("秒").withStyle(ChatFormatting.WHITE)));
            }
            summonArmorStand(level, new Vec3(0, 0, 0), Te.s(prefix(), ":", name));
        }
    }

    private static int remainingSeconds(int deadline, int tick) {
        return (Math.max(0, deadline - tick) + Tick.s(1) - 1) / Tick.s(1);
    }

    public void summonArmorStand(Level level, Vec3 offset, Component name) {
        // 世界文字会额外上移 1.5 格。把领主的整组文字放在召唤标记上方。
        Vec3 anchor = allowAutoStart() ? new Vec3(armorStandPos.x, Math.max(armorStandPos.y, pos.y + 1.65), armorStandPos.z) : armorStandPos;
        if (level instanceof ServerLevel serverLevel) {
            Vec3 textPos = anchor.add(offset).add(0, 1.5, 0);
            worldTextPositions.add(textPos);
            WorldTextDataManager.addEntry(serverLevel, textPos, name);
        }
    }

    public void exReward(Player player) {

    }

    public List<Player> getNearPlayers(Level level) {
        List<Player> playerList = level.getEntitiesOfClass(Player.class,
                AABB.ofSize(pos, range * 2, 320, range * 2));
        playerList.removeIf(player -> Compute.getHorizonDistance(player.position(), pos) > range);
        Set<Player> players = new HashSet<>(playerList);
        if (!mobList.isEmpty()) {
            for (Mob mob : mobList) {
                players.addAll(level.getEntitiesOfClass(Player.class, AABB.ofSize(mob.position(),
                                range * 2, range * 2, range * 2))
                        .stream().filter(player -> player.distanceTo(mob) < range).toList());
            }
        }
        return players.stream().toList();
    }

    public void bossInfoSet(Level level) {
        for (int i = 0; i < bossInfoList.size(); i++) {
            ServerBossEvent serverBossEvent = bossInfoList.get(i);
            if (!mobList.isEmpty()) {
                Mob mob = mobList.get(i);
                if (serverBossEvent != null) {
                    List<Player> playerList = getNearPlayers(level);
                    for (Player player : playerList) {
                        if (!serverBossEvent.getPlayers().contains((ServerPlayer) player))
                            serverBossEvent.addPlayer((ServerPlayer) player);
                    }
                    serverBossEvent.setProgress(mob.getHealth() / mob.getMaxHealth());
                    List<ServerPlayer> removingPlayer = new ArrayList<>();
                    for (ServerPlayer player : serverBossEvent.getPlayers()) {
                        if (player.distanceTo(mob) > range) removingPlayer.add(player);
                    }
                    for (ServerPlayer serverPlayer : removingPlayer) {
                        serverBossEvent.removePlayer(serverPlayer);
                    }
                }
            }
        }
    }

    public abstract boolean allowReward(Player player);

    public abstract Component allowRewardCondition();

    public void reset(int tick, boolean removeMob) {
        clearMarker();
        summonTick = tick + delayTick;
        inChallenge = false;
        mainBossRecorded = false;
        bossInfoList.forEach(ServerBossEvent::removeAllPlayers);
        bossInfoList.clear();
        mobList.forEach(mob -> mob.remove(Entity.RemovalReason.KILLED));
        mobList.clear();
        ready = false;
        players.clear();
        spawnTick = 0;
    }

    /**
     * 战斗结束或重置后清除该副本范围内的世界文字。
     * reset 只改变挑战状态，不会删除已同步到客户端的文字；若玩家仍在附近，
     * 下一轮 %20 tick 还会重新写回标签，因此退出挑战的调用点必须显式清理。
     * 使用 armorStandPos + range * 2，与原有盔甲架搜索范围保持一致，避免误删其它副本。
     */
    public void clearWorldText(Level level) {
        if (level instanceof ServerLevel serverLevel && !worldTextPositions.isEmpty()) {
            WorldTextDataManager.removeEntriesAt(serverLevel, worldTextPositions);
            worldTextPositions.clear();
        }
    }

    public abstract List<ItemAndRate> getRewardList();

    /** 玩家首次通关该副本的额外奖励；返回空表示没有额外奖励。 */
    public abstract List<ItemAndRate> getFirstClearRewards();

    /**
     * 首次通关额外奖励：每个玩家只发放一次，通过玩家持久化 NBT 记录。
     */
    private void grantFirstClearReward(Player player) {
        List<ItemAndRate> rewards = getFirstClearRewards();
        if (rewards == null || rewards.isEmpty()) {
            return;
        }
        String key = "FirstClearReward_" + getKillCountDataKey();
        if (player.getPersistentData().getBoolean(key)) {
            return;
        }
        rewards.forEach(reward -> {
            ItemStack given = reward.sendWithMSG(player, 1);
            if (given.getItem() instanceof fun.wraq.common.equip.impl.RandomCurios) {
                ItemAndRate.claimDailyCurio(player, getKillCountDataKey());
            }
        });
        player.getPersistentData().putBoolean(key, true);
        Compute.sendFormatMSG(player, prefix(), Te.s("首次通关额外奖励已发放。"));
    }

    public double onMobWithStandDamageRate(Player player, Mob mob) {
        if (!players.contains(player)) {
            return 0;
        }
        return 1;
    }

    public abstract String getKillCountDataKey();

    public int getMaxPlayerNum() {
        return 4;
    }

    public List<Component> getIntroduction() {
        return null;
    }

    public MobAttributes getMainMobAttributes() {
        return null;
    }

    /** 稳定的属性配置 ID，默认使用类名；命令以此为主键。 */
    public String getInstanceId() {
        return getClass().getSimpleName();
    }

    /** 该实例可调整的属性档案；默认只有主 Boss。 */
    public Map<String, Component> getAttributeProfiles() {
        return getMainMobAttributes() == null ? Map.of() : Map.of("main", name);
    }

    public String getProfileId(String role) {
        return getInstanceId() + "." + role;
    }

    /**
     * 召唤时应用属性覆盖：只影响本次及之后召唤的怪物，
     * 不会修改已经存在于 mobList 中的 Boss。
     */
    protected final void applyBossAttributes(Mob mob, String role, MobAttributes base) {
        if (mob == null || base == null) {
            return;
        }
        MobSpawn.MobBaseAttributes.setMobBaseAttributes(mob,
                BossAttributeOverrides.resolve(getProfileId(role), base));
    }

    /** 保留原重载的等级写入，同时应用属性覆盖。 */
    protected final void applyBossAttributes(Mob mob, String role, int xpLevel, MobAttributes base) {
        if (mob == null || base == null) {
            return;
        }
        MobSpawn.MobBaseAttributes.xpLevel.put(mob.getName().getString(), xpLevel);
        applyBossAttributes(mob, role, base);
    }

    protected boolean allowSummon(Player player) {
        return true;
    }

    protected Component disallowReason(Player player) {
        return null;
    }

    protected Component prefix() {
        return Te.s("领主级怪物", CustomStyle.styleOfRed);
    }

    protected Item getMarkerItem() {
        return ModItems.WORLD_SOUL_4.get();
    }

    protected boolean requiresMarkerClick() {
        return false;
    }

    protected boolean allowAutoStart() {
        return true;
    }
}
