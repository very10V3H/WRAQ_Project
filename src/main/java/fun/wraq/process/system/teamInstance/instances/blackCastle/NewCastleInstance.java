package fun.wraq.process.system.teamInstance.instances.blackCastle;

import fun.wraq.common.Compute;
import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.ModEntityType;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.items.ItemAndRate;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.events.mob.chapter6_castle.BeaconSpawnController;
import fun.wraq.events.mob.instance.NoTeamInstanceModule;
import fun.wraq.networking.ModNetworking;
import fun.wraq.networking.misc.ColoredGlowS2CPacket;
import fun.wraq.process.func.item.InventoryOperation;
import fun.wraq.process.system.expired.ExpiredSystem;
import fun.wraq.process.system.teamInstance.NewTeamInstance;
import fun.wraq.process.system.xp.MyExpSystem;
import fun.wraq.projectiles.mana.ManaArrow;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class NewCastleInstance extends NewTeamInstance {

    public static NewTeamInstance instance;

    public static NewTeamInstance getInstance() {
        if (instance == null)
            instance = new NewCastleInstance(false, new Vec3(2417, 152, -1372),
                    Te.s("暗黑城堡", CustomStyle.styleOfCastle),
                    Te.s("暗黑城堡", CustomStyle.styleOfCastle), 5, 80);
        return instance;
    }

    public NewCastleInstance(boolean inChallenging, Vec3 prepareCenterPos,
                             MutableComponent mutableComponent, MutableComponent regionDescription,
                             double detectRange, int levelRequire) {
        super(inChallenging, prepareCenterPos, mutableComponent, regionDescription, detectRange, levelRequire,
                1, 8, 300, Level.OVERWORLD, new Vec2(90, -10));
    }

    public static final String mobNameOf1StageMana = "暗黑城堡遗魂 - 术士";
    public static final String mobNameOf1StageAttack = "暗黑城堡遗魂 - 骑士";

    private enum Stage { GATE_GUARDS, LORD, ESCAPE, REINFORCEMENTS }
    private enum Role {
        // 以骑兵为烽火台哨卫基准，其余兵种沿用相对骑兵的攻防与生命倍率。
        RIDER("暗黑城堡禁军 - 骑兵", 1, 1, 1, 1, 0.42),
        GUARD("暗黑城堡禁军 - 重甲兵", 1, 17d / 15, 17d / 15, 1.6, 0.28),
        MAGE(mobNameOf1StageMana, 1, 16d / 15, 8d / 15, 0.6, 0.3),
        KNIGHT(mobNameOf1StageAttack, 1, 8d / 15, 16d / 15, 1, 0.3),
        LORD("暗黑城堡城主", 4d / 3, 1.2, 1.2, 4, 0.35),
        ESCORT("暗黑城堡禁军 - 护卫", 1, 17d / 15, 17d / 15, 1.6, 0.35),
        COMMANDER("暗黑城堡禁军 - 统领", 7d / 6, 17d / 15, 17d / 15, 2, 0.35);

        final String name;
        final double attackRate, defenceRate, manaDefenceRate, healthRate, speed;

        Role(String name, double attackRate, double defenceRate, double manaDefenceRate,
             double healthRate, double speed) {
            this.name = name;
            this.attackRate = attackRate;
            this.defenceRate = defenceRate;
            this.manaDefenceRate = manaDefenceRate;
            this.healthRate = healthRate;
            this.speed = speed;
        }

        MobAttributes attributes(MobAttributes base, int playerCount) {
            double groupRate = 1 + 0.75 * Math.max(0, playerCount - 1);
            return new MobAttributes(base.attackDamage * attackRate, base.defence * defenceRate,
                    base.manaDefence * manaDefenceRate, base.critRate, base.critDamage,
                    base.defencePenetration, base.defencePenetration0, base.healthSteal,
                    base.maxHealth * healthRate * groupRate, speed, base.healthRecover, base.percentHealthRecover);
        }
    }

    private static final BlockPos GATE_MIN = new BlockPos(2382, 160, -1375);
    private static final BlockPos GATE_MAX = new BlockPos(2382, 163, -1369);
    private static final AABB GATE = new AABB(GATE_MIN, GATE_MAX.offset(1, 1, 1));
    private static final AABB EXIT_APPROACH = new AABB(2377, 159, -1376, 2383, 165, -1368);
    private static final List<Vec3> MAGE_CENTERS = List.of(new Vec3(2353, 160, -1404),
            new Vec3(2335, 160, -1406), new Vec3(2318, 160, -1388), new Vec3(2285, 160, -1386));
    private static final List<Vec3> KNIGHT_CENTERS = List.of(new Vec3(2309, 160, -1348),
            new Vec3(2344, 160, -1345), new Vec3(2286, 160, -1368), new Vec3(2318, 160, -1366));
    private static final List<Vec3> OFFSETS = List.of(new Vec3(0, 0, 1), new Vec3(1, 0, 0),
            new Vec3(0, 0, -1), new Vec3(-1, 0, 0));
    private static final TicketType<ChunkPos> CASTLE_TICKET =
            TicketType.create("vmd_castle", Comparator.comparingLong(ChunkPos::toLong));

    private Stage stage;
    private ServerLevel arena;
    private final Map<Mob, Role> roles = new LinkedHashMap<>();
    private final Map<Mob, SkeletonHorse> mounts = new HashMap<>();
    private final Set<ManaArrow> projectiles = new HashSet<>();
    private final Set<Mob> objectives = new HashSet<>();
    private final Set<Mob> outlined = new HashSet<>();
    private final Map<BlockPos, BlockState> replacedBlocks = new HashMap<>();
    private boolean spawnFailed;

    // 最远的遗魂距准备点超过 130 格，低模拟距离时也要能从原位置出发。
    private void keepArenaActive(boolean active) {
        for (int x = 2284 >> 4; x <= 2417 >> 4; x++) {
            for (int z = -1407 >> 4; z <= -1344 >> 4; z++) {
                ChunkPos chunk = new ChunkPos(x, z);
                if (active) arena.getChunkSource().addRegionTicket(CASTLE_TICKET, chunk, 2, chunk);
                else arena.getChunkSource().removeRegionTicket(CASTLE_TICKET, chunk, 2, chunk);
            }
        }
    }

    @Override
    public void initMobList(Level level) {
        arena = (ServerLevel) level;
        keepArenaActive(true);
        stage = Stage.GATE_GUARDS;
        spawn(Role.RIDER, new Vec3(2382, 160, -1374));
        spawn(Role.RIDER, new Vec3(2382, 160, -1370));
        spawn(Role.GUARD, new Vec3(2372, 160, -1384));
        spawn(Role.GUARD, new Vec3(2372, 160, -1363));
        for (Vec3 center : MAGE_CENTERS) {
            for (Vec3 offset : OFFSETS) spawn(Role.MAGE, center.add(offset));
        }
        for (Vec3 center : KNIGHT_CENTERS) {
            spawn(Role.KNIGHT, center.add(OFFSETS.get(level.random.nextInt(OFFSETS.size()))));
        }
    }

    private void spawn(Role role, Vec3 pos) {
        if (spawnFailed) return;
        boolean mage = role == Role.MAGE;
        PathfinderMob mob = mage || role == Role.KNIGHT || role == Role.LORD
                ? new WitherSkeleton(EntityType.WITHER_SKELETON, arena) : new Zombie(EntityType.ZOMBIE, arena);
        MobAttributes base = BeaconSpawnController.getInstance(arena).getMobAttributes();
        MobSpawn.MobBaseAttributes.setMobBaseAttributes(mob, Te.s(role.name, CustomStyle.styleOfCastle),
                levelRequire, role.attributes(base, players.size()));
        if (role == Role.ESCORT) ((Zombie) mob).setBaby(true);
        mob.setItemSlot(EquipmentSlot.HEAD, (mage || role == Role.ESCORT
                ? ModItems.MOB_ARMOR_BLACK_CASTLE_ONE_FLOOR_MANA_HELMET
                : ModItems.MOB_ARMOR_BLACK_CASTLE_ONE_FLOOR_ATTACK_HELMET).get().getDefaultInstance());
        mob.setItemSlot(EquipmentSlot.CHEST, ModItems.MOB_ARMOR_BLACK_CASTLE_ONE_FLOOR_CHEST.get().getDefaultInstance());
        mob.setItemSlot(EquipmentSlot.LEGS, ModItems.MOB_ARMOR_BLACK_CASTLE_ONE_FLOOR_LEGGINGS.get().getDefaultInstance());
        mob.setItemSlot(EquipmentSlot.FEET, ModItems.MOB_ARMOR_BLACK_CASTLE_ONE_FLOOR_BOOTS.get().getDefaultInstance());
        mob.setItemSlot(EquipmentSlot.MAINHAND, switch (role) {
            case MAGE -> ModItems.CASTLE_SCEPTRE.get().getDefaultInstance();
            case LORD -> ModItems.CASTLE_SOUL_SWORD.get().getDefaultInstance();
            default -> ModItems.CASTLE_SWORD.get().getDefaultInstance();
        });
        mob.setItemSlot(EquipmentSlot.OFFHAND, mage ? ModItems.WITHER_BOOK.get().getDefaultInstance()
                : ModItems.MINE_SHIELD.get().getDefaultInstance());
        mob.setPersistenceRequired();
        mob.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(160);
        mob.targetSelector.removeAllGoals(goal -> true);
        mob.goalSelector.removeAllGoals(goal -> true);
        mob.goalSelector.addGoal(1, new MeleeAttackGoal(mob, 1, true));
        mob.moveTo(pos);
        if (!arena.addFreshEntity(mob)) {
            spawnFailed = true;
            return;
        }
        roles.put(mob, role);
        mobList.add(new ConditionSummonMob(0, mob, pos, 0));
        hasSummonedMobs.add(mob);
        if (role != Role.MAGE && role != Role.KNIGHT) objectives.add(mob);
        if (role == Role.RIDER) {
            SkeletonHorse horse = new SkeletonHorse(EntityType.SKELETON_HORSE, arena);
            horse.setPersistenceRequired();
            horse.setInvulnerable(true);
            horse.goalSelector.removeAllGoals(goal -> true);
            horse.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(role.speed);
            horse.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(64);
            horse.moveTo(pos);
            if (!arena.addFreshEntity(horse) || !mob.startRiding(horse, true)) {
                horse.discard();
                spawnFailed = true;
                return;
            }
            mounts.put(mob, horse);
        }
        updateMobTarget(mob);
        if (role == Role.RIDER && mob.getTarget() != null) mob.getNavigation().moveTo(mob.getTarget(), 1);
        outline(mob, 60);
        outlined.add(mob);
    }

    private boolean activePlayer(Player player) {
        return player.level() == arena && player.isAlive() && !player.isSpectator();
    }

    @Override
    protected void updateMobTarget(Mob mob) {
        if (lastTick % 10 != 0 && mob.getTarget() instanceof Player current
                && players.contains(current) && activePlayer(current) && !current.isCreative()) return;
        Player nearest = players.stream().filter(this::activePlayer)
                .filter(player -> !player.isCreative())
                .min(Comparator.comparingDouble(player -> player.distanceToSqr(mob))).orElse(null);
        if (roles.get(mob) == Role.GUARD && nearest != null && nearest.distanceToSqr(mob) > 16 * 16) {
            nearest = null;
        }
        if (mob.getTarget() != nearest) {
            mob.setTarget(nearest);
            if (nearest == null) mob.getNavigation().stop();
        }
    }

    @Override
    public void handleTick(Level level) {
        if (spawnFailed || roles.keySet().stream().anyMatch(mob -> mob.isRemoved() && !mob.isDeadOrDying())) {
            abort();
            return;
        }
        outlined.removeIf(mob -> {
            if (mob.isAlive()) return false;
            outline(mob, 0);
            SkeletonHorse mount = mounts.remove(mob);
            if (mount != null) mount.discard();
            return true;
        });
        objectives.removeIf(Mob::isDeadOrDying);
        projectiles.removeIf(ManaArrow::isRemoved);
        if (lastTick % 20 == 19) outlined.forEach(mob -> outline(mob, 60));
        for (Mob mob : outlined) {
            if (roles.get(mob) == Role.MAGE && mob.tickCount % 30 == 0
                    && mob.getTarget() instanceof Player player && activePlayer(player)
                    && mob.distanceToSqr(player) <= 32 * 32 && mob.hasLineOfSight(player)) {
                shootManaArrow(mob, player);
            }
        }
        switch (stage) {
            case GATE_GUARDS -> {
                if (objectives.isEmpty()) {
                    stage = Stage.LORD;
                    spawn(Role.LORD, new Vec3(2350, 160, -1368));
                    if (!spawnFailed) announce("城主现身", "前往城内，击杀城主！");
                }
            }
            case LORD -> {
                if (objectives.isEmpty()) {
                    stage = Stage.ESCAPE;
                    announce("城主已倒下", "返回正门撤离！ 2382, 160, -1372");
                }
            }
            case ESCAPE -> {
                if (players.stream().anyMatch(p -> activePlayer(p) && EXIT_APPROACH.contains(p.position()))) {
                    sealGate();
                    stage = Stage.REINFORCEMENTS;
                    for (int z : new int[]{-1378, -1375, -1369, -1366}) {
                        spawn(Role.ESCORT, new Vec3(2374, 160, z));
                    }
                    spawn(Role.COMMANDER, new Vec3(2370, 160, -1374));
                    spawn(Role.COMMANDER, new Vec3(2370, 160, -1370));
                    if (!spawnFailed) announce("正门已封锁", "清理六名援军，突破封锁！");
                }
            }
            case REINFORCEMENTS -> { /* 由通关判定检查援军，不等待其他遗魂。 */ }
        }
        if (spawnFailed) abort();
    }

    private void abort() {
        announce("挑战中止", "副本怪物未能正常入场或已丢失，请重新挑战");
        clear();
    }

    @Override
    protected boolean isChallengeComplete() {
        return stage == Stage.REINFORCEMENTS && objectives.isEmpty() && !spawnFailed;
    }

    @Override
    protected void onChallengeComplete() {
        restoreGate();
        announce("正门已开启", "成功突围！");
    }

    @Override
    protected Component startObjective() {
        return Component.literal("击败两名骑兵和两名重甲兵").withStyle(ChatFormatting.RED);
    }

    @Override
    protected Component progressMessage() {
        return Component.literal(switch (stage) {
            case GATE_GUARDS -> "击败骑兵和重甲兵，剩余 " + objectives.size() + " 名";
            case LORD -> "击杀暗黑城堡城主";
            case ESCAPE -> "返回正门撤离（2382, 160, -1372）";
            case REINFORCEMENTS -> "清理正门援军，剩余 " + objectives.size() + " 名";
        }).withStyle(ChatFormatting.AQUA);
    }

    private void announce(String title, String hint) {
        for (Player player : players) {
            ServerPlayer serverPlayer = (ServerPlayer) player;
            serverPlayer.connection.send(new ClientboundSetSubtitleTextPacket(Te.s(hint, ChatFormatting.AQUA)));
            serverPlayer.connection.send(new ClientboundSetTitleTextPacket(Te.s(title, CustomStyle.styleOfCastle)));
        }
    }

    private void outline(Mob mob, int ticks) {
        int color = CustomStyle.styleOfCastle.getColor().getValue();
        for (Player player : players) {
            ModNetworking.sendToClient(new ColoredGlowS2CPacket(mob.getId(), color, ticks, true), (ServerPlayer) player);
        }
    }

    private void sealGate() {
        // 门洞内的玩家先移至内侧，避免方块生成时卡住玩家。
        for (ServerPlayer player : arena.getEntitiesOfClass(ServerPlayer.class, GATE)) {
            player.teleportTo(2380.5, 160, player.getZ());
        }
        for (BlockPos pos : BlockPos.betweenClosed(GATE_MIN, GATE_MAX)) {
            BlockState old = arena.getBlockState(pos);
            if (old.isAir() && arena.setBlockAndUpdate(pos, Blocks.REINFORCED_DEEPSLATE.defaultBlockState())) {
                replacedBlocks.put(pos.immutable(), old);
            }
        }
    }

    private void restoreGate() {
        replacedBlocks.forEach((pos, state) -> {
            if (arena.getBlockState(pos).is(Blocks.REINFORCED_DEEPSLATE)) arena.setBlockAndUpdate(pos, state);
        });
        replacedBlocks.clear();
    }

    @Override
    protected List<Component> guideSteps() {
        return List.of(Te.s("1. 击败两名骑兵和两名重甲兵，引出城主。"),
                Te.s("2. 击杀城主，任一队员返回正门触发封锁。"),
                Te.s("3. 清除正门的六名援军，立即通关。"),
                Te.s("开局的术士与骑士不影响通关。", ChatFormatting.GRAY));
    }

    @Override
    protected List<Component> rewardNotes() {
        return List.of(Te.s("达标后获得暗黑城堡遗魂 ×4，有效期14天。"),
                Te.s("额外消耗地质学家的笔记书页 ×4，"),
                Te.s("才能获得图鉴所列掉落和经验。"));
    }

    @Override
    public void reward(Player player) {
        ItemStack soul = new ItemStack(ModItems.CASTLE_SOUL.get(), 4);
        ExpiredSystem.setStackExpiredDate(soul, 14, ExpiredSystem.ExpiredType.DISAPPEARED);
        InventoryOperation.giveItemStack(player, soul);
        if (InventoryOperation.checkItemRemoveIfHas(player, List.of(new ItemStack(ModItems.NOTE_PAPER.get(), 4)))) {
            getRewardList().forEach(itemAndRate -> {
                itemAndRate.sendBossReward(player, "BlackCastle", 4, null);
            });
            MyExpSystem.givePercentExpToPlayer(player, 4, PlayerAttributes.expUp(player), 180);
        } else {
            Compute.sendFormatMSG(player, Component.literal("副本").withStyle(ChatFormatting.RED),
                    Component.literal("你的背包中没有 ").withStyle(ChatFormatting.WHITE).
                            append(ModItems.NOTE_PAPER.get().getDefaultInstance().getDisplayName()).
                            append(Te.s(" * 4", ChatFormatting.AQUA)).
                            append(Component.literal(" 因此你无法获得奖励").withStyle(ChatFormatting.WHITE)));
        }
    }

    @Override
    public boolean allowReward(Player player) {
        return NoTeamInstanceModule.getPlayerAllowReward(player, NoTeamInstanceModule.AllowRewardKey.moon);
    }

    @Override
    public Component allowRewardCondition() {
        return Component.literal("需要至少").withStyle(ChatFormatting.WHITE).
                append(Component.literal("锻造").withStyle(ChatFormatting.GRAY)).
                append(Component.literal("过").withStyle(ChatFormatting.WHITE)).
                append(Component.literal("1件").withStyle(ChatFormatting.AQUA)).
                append(Component.literal("魔王武器").withStyle(CustomStyle.styleOfDemon)).
                append(Component.literal("，方能获取奖励。").withStyle(ChatFormatting.WHITE));
    }

    public List<ItemAndRate> getRewardList() {
        return List.of(new ItemAndRate(ModItems.CASTLE_LOOT.get(), 1),
                new ItemAndRate(ModItems.WORLD_SOUL_2.get(), 0.25),
                new ItemAndRate(ModItems.GOLD_COIN_BAG.get(), 0.1),
                new ItemAndRate(ModItems.CASTLE_NECKLACE.get(), 0.08));
    }

    @Override
    public double judgeDamage(Player player, Mob mob, double originDamage) {
        return originDamage;
    }

    @Override
    public void clear() {
        if (arena != null) {
            restoreGate();
            outlined.forEach(mob -> outline(mob, 0));
            projectiles.forEach(ManaArrow::discard);
            mounts.values().forEach(SkeletonHorse::discard);
            // 未击杀的遗魂直接移除，避免清场触发死亡反击及额外掉落。
            roles.keySet().forEach(Mob::discard);
            mobList.clear();
            keepArenaActive(false);
            arena = null;
        }
        outlined.clear();
        projectiles.clear();
        objectives.clear();
        mounts.clear();
        roles.clear();
        stage = null;
        spawnFailed = false;
        super.clear();
    }

    private void shootManaArrow(Mob mob, Player player) {
        ManaArrow arrow = new ManaArrow(ModEntityType.NEW_ARROW.get(), mob, mob.level(), 1);
        Vec3 direction = player.getBoundingBox().getCenter().subtract(arrow.position());
        arrow.shoot(direction.x, direction.y, direction.z, 1.5f, 1);
        arrow.setSilent(true);
        arrow.setNoGravity(true);
        if (mob.level().addFreshEntity(arrow)) projectiles.add(arrow);
    }

    @Override
    public String getKillCountDataKey() {
        return "CastleInstance";
    }
}

