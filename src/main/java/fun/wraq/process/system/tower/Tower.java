package fun.wraq.process.system.tower;

import com.mojang.logging.LogUtils;
import fun.wraq.common.Compute;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.util.Utils;
import fun.wraq.events.core.InventoryCheck;
import fun.wraq.events.mob.MobSkillUtil;
import fun.wraq.items.m.BackSpawn;
import fun.wraq.networking.ModNetworking;
import fun.wraq.process.func.guide.Guide;
import fun.wraq.process.func.item.InventoryOperation;
import fun.wraq.process.func.plan.PlanPlayer;
import fun.wraq.process.system.element.Element;
import fun.wraq.process.system.achievement.AchievementManager;
import fun.wraq.process.system.missions.mainline.MainQuestHelper;
import fun.wraq.process.system.respawn.MyRespawnRule;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.Ignited_Revenant_Entity;
import fun.wraq.events.mob.instance.instances.dimension.NetherInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;

import java.io.IOException;
import java.sql.SQLException;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Tower {
    private Vec3 playerTpPos;
    private List<Vec3> mobSummonPos;

    private boolean isChallenging;
    private List<Mob> mobList;
    private int mobSummonTimes;
    private Player currentPlayer;
    private int summonDelay;
    private int startTime;

    private final Vec3 upperBound;
    private final Vec3 downBound;

    public static final String[] numToRoma = {"I", "II", "III", "IV", "V", "VI"};
    /*, "VII", "VIII", "IX", "X"*/
    public static final int[] levelRequire = {20, 40, 60, 80, 160, 200};
    static final int FOUR_STAR_SECONDS = 20;
    static final int THREE_STAR_SECONDS = 40;
    static final int TWO_STAR_SECONDS = 60;
    static final int ONE_STAR_SECONDS = 120;
    static final int LIMIT = ONE_STAR_SECONDS * 20;
    static final int ICE_FLOOR = 2;
    private ServerBossEvent iceBar;

    private static int waves(int index) {
        return index == ICE_FLOOR ? 1 : 2;
    }

    public static String rewardGetRecordKey = "towerRewardGetRecord";
    public static String rewardGetRecordValue = "0".repeat(80);

    public Tower(Vec3 playerTpPos, List<Vec3> mobSummonPos, Vec3 upperBound, Vec3 downBound) {
        this.playerTpPos = playerTpPos;
        this.mobSummonPos = mobSummonPos;

        this.isChallenging = false;
        this.mobList = new ArrayList<>();
        this.mobSummonTimes = -1;
        this.currentPlayer = null;
        this.summonDelay = -1;
        this.startTime = -1;
        this.upperBound = upperBound;
        this.downBound = downBound;
    }

    public static List<Tower> instanceList = new ArrayList<>() {{

        // update to 2.0 new world
        int xOffset = 585;
        int zOffset = -1018;

        add(new Tower(new Vec3(371 + xOffset, -62.5, 948.5 + zOffset),
                List.of(new Vec3(371 + xOffset, -62, 964 + zOffset), new Vec3(396 + xOffset, -62, 989 + zOffset),
                        new Vec3(371 + xOffset, -62, 1014 + zOffset), new Vec3(346 + xOffset, -62, 989 + zOffset)),
                new Vec3(419 + xOffset, -44, 1037 + zOffset), new Vec3(322 + xOffset, -64, 940 + zOffset)));
        add(new Tower(new Vec3(371 + xOffset, -44.5, 948.5 + zOffset),
                List.of(new Vec3(371 + xOffset, -44, 964 + zOffset), new Vec3(396 + xOffset, -44, 989 + zOffset),
                        new Vec3(371 + xOffset, -44, 1014 + zOffset), new Vec3(346 + xOffset, -44, 989 + zOffset)),
                new Vec3(419 + xOffset, -44 + 18, 1037 + zOffset), new Vec3(322 + xOffset, -64 + 18, 940 + zOffset)));
        add(new Tower(new Vec3(371 + xOffset, -26.5, 948.5 + zOffset),
                List.of(new Vec3(371 + xOffset, -26, 964 + zOffset), new Vec3(396 + xOffset, -26, 989 + zOffset),
                        new Vec3(371 + xOffset, -26, 1014 + zOffset), new Vec3(346 + xOffset, -26, 989 + zOffset)),
                new Vec3(419 + xOffset, -44 + 36, 1037 + zOffset), new Vec3(322 + xOffset, -64 + 36, 940 + zOffset)));

        add(new Tower(new Vec3(371 + xOffset, -8.5, 948.5 + zOffset),
                List.of(new Vec3(371 + xOffset, -8, 964 + zOffset), new Vec3(396 + xOffset, -8, 989 + zOffset),
                        new Vec3(371 + xOffset, -8, 1014 + zOffset), new Vec3(346 + xOffset, -8, 989 + zOffset)),
                new Vec3(419 + xOffset, -44 + 54, 1037 + zOffset), new Vec3(322 + xOffset, -64 + 54, 940 + zOffset)));
        add(new Tower(new Vec3(371 + xOffset, 10.5, 948.5 + zOffset),
                List.of(new Vec3(371 + xOffset, 10, 964 + zOffset), new Vec3(396 + xOffset, 10, 989 + zOffset),
                        new Vec3(371 + xOffset, 10, 1014 + zOffset), new Vec3(346 + xOffset, 10, 989 + zOffset)),
                new Vec3(419 + xOffset, -44 + 72, 1037 + zOffset), new Vec3(322 + xOffset, -64 + 72, 940 + zOffset)));
        add(new Tower(new Vec3(371 + xOffset, 28.5, 948.5 + zOffset),
                List.of(new Vec3(371 + xOffset, 28, 964 + zOffset), new Vec3(396 + xOffset, 28, 989 + zOffset),
                        new Vec3(371 + xOffset, 28, 1014 + zOffset), new Vec3(346 + xOffset, 28, 989 + zOffset)),
                new Vec3(419 + xOffset, -44 + 90, 1037 + zOffset), new Vec3(322 + xOffset, -64 + 90, 940 + zOffset)));
    }};

    public static void playerInChallengingDeadOrLogout(Player player) {
        for (Tower tower : instanceList) {
            if (tower.currentPlayer == player) {
                tower.reset();
            }
        }
    }

    private boolean allMobIsClear() {
        for (Mob mob : mobList) {
            if (mob.isAlive()) return false;
        }
        return true;
    }

    public static void tick(TickEvent.LevelTickEvent event) throws SQLException, IOException, ParseException {
        if (event.side.isServer() && event.phase.equals(TickEvent.Phase.START) && event.level.equals(event.level.getServer().getLevel(Level.OVERWORLD))) {
            Level level = event.level;
            int tickCount = Tick.get();
            for (Tower tower : instanceList) {
                if (!tower.isChallenging) continue;
                int serialNum = instanceList.indexOf(tower);

                if (tower.currentPlayer.level() != level || !tower.currentPlayer.isAlive()
                        || tower.currentPlayer.position().x > tower.upperBound.x
                        || tower.currentPlayer.position().y > tower.upperBound.y
                        || tower.currentPlayer.position().z > tower.upperBound.z
                        || tower.currentPlayer.position().x < tower.downBound.x
                        || tower.currentPlayer.position().y < tower.downBound.y
                        || tower.currentPlayer.position().z < tower.downBound.z) {
                    sendMSG(tower.currentPlayer, Te.s("离开了挑战区域."));
                    tower.reset();
                    continue;
                }

                if (tickCount - tower.startTime > LIMIT) {
                    sendMSG(tower.currentPlayer, Te.s("挑战超时"));
                    tower.reset();
                    continue;
                }
                if (!tower.allMobIsClear()) {

                    if (serialNum == 5) {
                        TowerMob.tickControl6Floor(tower.mobList);
                    }
                    if (serialNum == ICE_FLOOR) {
                        Mob knight = tower.mobList.get(0);
                        tower.iceBar.setProgress(knight.getHealth() / knight.getMaxHealth());
                        Element.provideElement(knight, Element.ice, 4);
                    } else if (serialNum == 3) {
                        fun.wraq.process.system.teamInstance.instances.blackCastle.NewCastleInstance.tickCorridor();
                    } else if (serialNum < 5) {
                        // 冰霜骑士使用自己的法杖与冰锥，不额外发射回廊法球。
                        Player target = tower.currentPlayer;
                        if (target != null && target.isAlive()) {
                            Style projectileStyle = switch (serialNum) {
                                case 0 -> CustomStyle.styleOfLife;
                                case 1 -> CustomStyle.styleOfWater;
                                case 3 -> CustomStyle.styleOfStone;
                                default -> CustomStyle.styleOfIce;
                            };
                            for (Mob mob : tower.mobList) {
                                if (mob.isAlive() && mob.tickCount % 60 == 0) {
                                    MobSkillUtil.shootManaProjectile(mob, target, false, 0.6f,
                                            MobAttributes.attackDamage(mob), projectileStyle, 0, 0);
                                }
                            }
                        }
                    }
                    if (serialNum == 1 && tower.currentPlayer != null) {
                        for (Mob mob : tower.mobList) {
                            if (mob instanceof Ignited_Revenant_Entity boss && boss.isAlive() && boss.tickCount % 20 == 0) {
                                NetherInstance.fireBones(boss, List.of(tower.currentPlayer));
                            }
                        }
                    }
                    if (serialNum > 3) {
                        String[] elementType = {Element.life, Element.water, Element.fire,
                                Element.stone, Element.ice, Element.lightning};
                        tower.mobList.forEach(mob -> {
                            Element.provideElement(mob, elementType[serialNum], 5);
                        });
                    }
                }

                // 生成多波怪物
                if (tower.summonDelay <= tickCount && tower.mobSummonTimes > 0) {
                    int wave = waves(serialNum) - tower.mobSummonTimes + 1;
                    int previousCount = tower.mobList.size();
                    TowerMob.summonMob(serialNum, level, tower.mobList, tower.mobSummonPos, wave);
                    if (tower.mobList.size() == previousCount || tower.mobList.subList(previousCount, tower.mobList.size())
                            .stream().anyMatch(mob -> !mob.isAddedToWorld())) {
                        sendMSG(tower.currentPlayer, Te.s("怪物召唤失败，请重新挑战。"));
                        tower.reset();
                        continue;
                    }
                    if (wave == 1) tower.startTime = tickCount;
                    if (serialNum == ICE_FLOOR) {
                        tower.iceBar = new ServerBossEvent(tower.mobList.get(0).getDisplayName(),
                                BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
                        tower.iceBar.addPlayer((ServerPlayer) tower.currentPlayer);
                    }
                    --tower.mobSummonTimes;
                    tower.summonDelay = Integer.MAX_VALUE;
                }

                // 生成延迟
                if (tower.allMobIsClear() && tower.mobSummonTimes > 0 && tower.summonDelay == Integer.MAX_VALUE) {
                    tower.summonDelay = tickCount + 20;
                }

                // 清理完毕
                if (tower.allMobIsClear() && tower.mobSummonTimes == 0) {
                    if (tower.mobList.stream().allMatch(Mob::isDeadOrDying)) tower.reward();
                    else sendMSG(tower.currentPlayer, Te.s("怪物异常消失，本次挑战不计成绩。"));
                    tower.reset();
                }
            }
        }
    }

    private void reset() {
        if (this == instanceList.get(3)) fun.wraq.process.system.teamInstance.instances.blackCastle.NewCastleInstance.endCorridor();
        if (iceBar != null) {
            iceBar.removeAllPlayers();
            iceBar = null;
        }
        if (currentPlayer != null) MyRespawnRule.respawnPlayer(this.currentPlayer);
        isChallenging = false;
        mobSummonTimes = -1;
        currentPlayer = null;
        for (Mob mob : this.mobList) mob.remove(Entity.RemovalReason.KILLED);
        this.mobList = new ArrayList<>();
        this.summonDelay = -1;
    }

    public static int getPlayerStatus(Player player, int index) {
        return Integer.parseInt(getPlayerStatus(player).substring(index, index + 1));
    }

    public static String getPlayerStatus(Player player) {
        return PlanPlayer.getTowerStatus(player);
    }

    public static void putPlayerStatus(Player player, String status) {
        PlanPlayer.setTowerStatus(player, status);
    }

    static int starsFor(int ticks) {
        if (ticks <= 0 || ticks > LIMIT) return 0;
        if (ticks <= FOUR_STAR_SECONDS * 20) return 4;
        if (ticks <= THREE_STAR_SECONDS * 20) return 3;
        if (ticks <= TWO_STAR_SECONDS * 20) return 2;
        return 1;
    }

    private void reward() {
        int elapsed = Tick.get() - startTime;
        int stage = starsFor(elapsed);
        int index = instanceList.indexOf(this);
        ServerPlayer player = (ServerPlayer) currentPlayer;
        boolean best = TowerRecords.get(player).record(player.getUUID(), player.getGameProfile().getName(), index, elapsed);
        int minus = stage - getPlayerStatus(currentPlayer, index);
        if (minus > 0) {
            givePlayerStar(this.currentPlayer, minus * (PlanPlayer.getPlayerTier(this.currentPlayer) > 0 ? 2 : 1), "本源塔挑战");
            if (PlanPlayer.getPlayerTier(this.currentPlayer) > 0) {
                Compute.sendFormatMSG(this.currentPlayer, Component.literal("本源").withStyle(CustomStyle.styleOfWorld),
                        Component.literal("计划为你额外提供了 ").withStyle(ChatFormatting.WHITE).
                                append(Component.literal(minus + "*").withStyle(CustomStyle.styleOfWorld)).
                                append(ModItems.WORLD_SOUL_5.get().getDefaultInstance().getDisplayName()));
            }
            StringBuilder stringBuilder = new StringBuilder(getPlayerStatus(this.currentPlayer));
            stringBuilder.setCharAt(index, String.valueOf(stage).charAt(0));
            putPlayerStatus(this.currentPlayer, stringBuilder.toString());
            ModNetworking.sendToClient(new TowerStatusS2CPacket(stringBuilder.toString()), (ServerPlayer) this.currentPlayer);
        }
        Compute.sendFormatMSG(this.currentPlayer, Te.s("本源", CustomStyle.styleOfWorld),
                Te.s(this.currentPlayer, " 完成了 ",
                        "本源回廊 - " + Tower.numToRoma[instanceList.indexOf(this)], CustomStyle.styleOfWorld, " 的 ",
                        stage + "★", CustomStyle.styleOfWorld, "挑战，用时 ", TowerBoard.time(elapsed), ChatFormatting.AQUA,
                        best ? "  个人新纪录！" : "", ChatFormatting.GOLD));
        MainQuestHelper.recordTower(this.currentPlayer, index);
        fun.wraq.process.system.compute.OriginCompute.towerScore(this.currentPlayer);
        AchievementManager.onTowerClear(this.currentPlayer, index);
        Guide.trigV2(currentPlayer, Guide.StageV2.CORRIDOR);
    }

    public static void playerTryToChallenging(ServerPlayer serverPlayer, int index) throws SQLException {
        if (index < 0 || index >= instanceList.size() || !serverPlayer.isAlive()) return;
        if (serverPlayer.position().distanceTo(BackSpawn.spawnPos) >= 512) {
            sendMSG(serverPlayer, Component.literal("你需要在天空城附近才能进入本源回廊").withStyle(ChatFormatting.WHITE));
            return;
        }
        Tower tower = instanceList.get(index);
        if (playerIsChallengingTower(serverPlayer) != -1) {
            sendMSG(serverPlayer, Component.literal("请先完成已有挑战").withStyle(ChatFormatting.WHITE));
            return;
        }
        if (tower.isChallenging) {
            sendMSG(serverPlayer, Component.literal("该回廊已有玩家在挑战").withStyle(ChatFormatting.WHITE));
            return;
        }
        if (serverPlayer.experienceLevel < Tower.levelRequire[index]) {
            sendMSG(serverPlayer, Component.literal("等级未达到需求").withStyle(ChatFormatting.WHITE));
            return;
        }

        serverPlayer.teleportTo(serverPlayer.getServer().getLevel(Level.OVERWORLD),
                tower.playerTpPos.x, tower.playerTpPos.y, tower.playerTpPos.z, 0, 0);
        tower.isChallenging = true;
        tower.mobSummonTimes = waves(index);
        tower.currentPlayer = serverPlayer;
        tower.summonDelay = Tick.get() + 100;
        tower.startTime = tower.summonDelay;
        TowerBoard.send(serverPlayer);
        ClientboundSetTitleTextPacket clientboundSetTitleTextPacket =
                new ClientboundSetTitleTextPacket(Component.literal("本源回廊 - " + Tower.numToRoma[index]).withStyle(CustomStyle.styleOfWorld));
        serverPlayer.connection.send(clientboundSetTitleTextPacket);
    }

    public static String clientTowerStatus;

    public static void resetData(Player player) {
        sendMSG(player, Component.literal("本源回廊的挑战进度已被重置").withStyle(CustomStyle.styleOfWorld));
        putPlayerStatus(player, rewardGetRecordValue);
    }

    public static void sendMSG(Player player, Component component) {
        Compute.sendFormatMSG(player, Component.literal("本源回廊").withStyle(CustomStyle.styleOfWorld), component);
    }

    public static void broad(Level level, Component component) {
        Compute.formatBroad(level, Component.literal("本源回廊").withStyle(CustomStyle.styleOfWorld), component);
    }

    public static int playerIsChallengingTower(Player player) {
        for (Tower tower : instanceList) {
            if (tower.isChallenging && tower.currentPlayer.equals(player)) return instanceList.indexOf(tower);
        }
        return -1;
    }

    public static int mobIsTowerMob(Mob mob) {
        for (Tower tower : instanceList) {
            if (tower.isChallenging && tower.mobList.contains(mob)) return instanceList.indexOf(tower);
        }
        return -1;
    }

    public List<Mob> getMobList() {
        return this.mobList;
    }

    public Player getCurrentPlayer() {
        return this.currentPlayer;
    }

    public int getStartTime() {
        return this.startTime;
    }

    public static Map<String, Integer> playerStarGetCounts = new HashMap<>();

    public static void givePlayerStar(Player player, int count, String type) {
        String playerName = player.getName().getString();

        // 给予
        ItemStack starStack = new ItemStack(ModItems.WORLD_SOUL_5.get(), count);
        InventoryCheck.addOwnerTagToItemStack(player, starStack);
        InventoryOperation.giveItemStackWithMSGByBatch(player, starStack);
        LogUtils.getLogger().info("{} {} * {} by {}", playerName, Utils.LogTypes.worldSoul5, count, type);

        // 增加
        PlanPlayer.addStarCounts(player, count);
    }
}
