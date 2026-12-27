package fun.wraq.process.system.entrustment.mob;

import fun.wraq.common.Compute;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.registry.MySound;
import fun.wraq.common.util.Utils;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.events.mob.MobSpawnController;
import fun.wraq.events.mob.chapter2.EvokerSpawnController;
import fun.wraq.events.mob.chapter2.SkyVexSpawnController;
import fun.wraq.events.mob.chapter7.StarVexSpawnController;
import fun.wraq.events.mob.instance.NoTeamInstanceModule;
import fun.wraq.networking.ModNetworking;
import fun.wraq.process.func.guide.Guide;
import fun.wraq.process.func.item.InventoryOperation;
import fun.wraq.process.func.plan.PlanPlayer;
import fun.wraq.process.func.rank.RankData;
import fun.wraq.process.system.bank.Bank;
import fun.wraq.process.system.data.PersistentDataUtil;
import fun.wraq.process.system.dialog.DialogManager;
import fun.wraq.process.system.profession.smith.SmithPlayerData;
import fun.wraq.process.system.reputation.ReputationSystem;
import fun.wraq.process.system.tower.Tower;
import fun.wraq.process.system.xp.MyExpSystem;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.events.SpecialEventCommon;
import fun.wraq.series.events.SpecialEventItems;
import fun.wraq.series.events.labourDay.LabourDayOldCoin;
import fun.wraq.series.events.qingMing.QingTuan;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/**
 * AI-Generated, 2026-10-17
 * 委托任务系统：接取、击杀进度、完成评级、单次奖励以及每日/每周进度奖励。
 *
 * <h2>接取与击杀数量</h2>
 * <ul>
 *     <li>接取等级：20 级。</li>
 *     <li>可接取怪物从当前阶段等级以下的普通刷新控制器中随机选择。</li>
 *     <li>击杀数量下限 = {@code min(玩家等级, 原档位下限)}：原档位下限按计划/职级 Tier 为
 *         96 / 80 / 64 / 48。</li>
 *     <li>击杀数量上限 = 下限 × 2，最终在 {@code [下限, 上限]} 内随机。</li>
 * </ul>
 *
 * <h2>完成时间评级</h2>
 * <ul>
 *     <li>普通玩家：≤4min A+（倍率 2）；≤5min A（1.8）；≤8min B+（1.5）；
 *         ≤10min B（1.25）；≤12min C（1）；超过 12min 为 D，基础倍率 0.8。</li>
 *     <li>计划/职级 Tier &gt; 0 的玩家：使用更宽松的表，
 *         ≤5min A+（2）；≤6min A（1.8）；超过 6min 按 B+ 显示，基础倍率 0.8。</li>
 *     <li>评级倍率记为 {@code rate}，未进入任何档位时使用默认 0.8。</li>
 * </ul>
 *
 * <h2>单次完成奖励</h2>
 * <p>每次提交委托都会结算：</p>
 * <ol>
 *     <li><b>声望</b>：
 *         {@code rate * (玩家等级 / 20) * (1 + 声望加成 * 6) + 8}。</li>
 *     <li><b>声望加成</b>：声望 &lt; 5 时为 0；5~9 时为 {@code (声望 - 5) * 0.1}；
 *         ≥10 时固定为 0.5。</li>
 *     <li><b>职级额外声望</b>：若 {@link fun.wraq.process.func.rank.RankData}
 *         返回额外倍率，则再发放 {@code 基础声望奖励 * 额外倍率}。</li>
 *     <li><b>银行 GB</b>：声望 &gt; 5 时，额外获得 {@code 声望加成 * 0.5} GB。</li>
 *     <li><b>经验</b>：按当前等级经验需求发放
 *         {@code 0.05 * (1 + rate) * (1 + 声望加成)} 的比例经验；
 *         {@code MyExpSystem} 内部还会叠加精通经验加成。</li>
 *     <li><b>固定物品</b>：1 张 {@code NOTE_PAPER}。</li>
 *     <li><b>高评级额外奖励</b>：普通玩家在 B+ 或更高（≤8min），
 *         以及所有计划/职级玩家，会额外获得 1 个金豆、声望 +1（上限 15），
 *         并刷新 10 分钟声望保护时间；同时推进铁匠委托进度。</li>
 * </ol>
 *
 * <h2>每日完成次数奖励</h2>
 * <ul>
 *     <li>5 次：传送券 ×2、聚星 ×5、{@code 50 * 玩家等级} VB。</li>
 *     <li>10 次：传送券 ×2、债券 ×1、金豆 ×2、{@code 100 * 玩家等级} VB。</li>
 *     <li>15 次：传送券 ×3、聚星 ×5、{@code 150 * 玩家等级} VB。</li>
 *     <li>20 次：传送券 ×3、启航补给包 ×1、金豆 ×2、
 *         {@code 200 * 玩家等级} VB。</li>
 *     <li>活动期间额外发放青团活动宝箱；具体由 {@code QingTuan} 日期决定。</li>
 * </ul>
 *
 * <h2>每周完成次数奖励</h2>
 * <ul>
 *     <li>20 次：特殊债券 ×1、聚星 ×10、非凡补给包 ×1。</li>
 *     <li>40 次：特殊债券 ×1、聚星 ×20、矿物补给包 ×1。</li>
 *     <li>60 次：特殊债券 ×1、聚星 ×30、启航补给包 ×1。</li>
 *     <li>80 次：特殊债券 ×1、聚星 ×40、高级药剂补给包 ×1。</li>
 *     <li>100 次：特殊债券 ×1、聚星 ×50、远洋补给包 ×1。</li>
 * </ul>
 *
 * <p>此外，委托完成还会触发职级、铁匠、活动、指南与主线委托目标等外部奖励/进度钩子；
 * 平均完成时间仅用于统计与 HUD 展示。高评级设置的“声望保护时间”耗尽后，
 * 每分钟会衰减 1 点声望，从而影响后续委托的声望加成与奖励。</p>
 */
public class MobKillEntrustment {
    public Component mobName;
    public int targetCount;
    public int startServerTick;

    public MobKillEntrustment(Component mobName, int targetCount, int startServerTick) {
        this.mobName = mobName;
        this.targetCount = targetCount;
        this.startServerTick = startServerTick;
    }

    public static Map<String, MobKillEntrustment> playerCurrentEntrustmentMap = new HashMap<>();
    public static Map<String, Integer> playerNextAllowAcceptTickMap = new HashMap<>();
    public static Map<String, Integer> playerKillProcessMap = new HashMap<>();

    public static final String PLAYER_DATA_KEY = "MobKillEntrustmentData";

    public static CompoundTag getPlayerData(Player player) {
        return PersistentDataUtil.getPlayerSpecificKeyCompoundTagData(player, PLAYER_DATA_KEY);
    }

    public static final String REPUTATION_DATA_KEY = "Reputation";

    public static int getPlayerReputation(Player player) {
        return getPlayerData(player).getInt(REPUTATION_DATA_KEY);
    }

    public static void setPlayerReputation(Player player, int reputation) {
        getPlayerData(player).putInt(REPUTATION_DATA_KEY, reputation);
    }

    public static void incrementPlayerReputation(Player player, int increment) {
        setPlayerReputation(player, getPlayerReputation(player) + increment);
        if (increment > 0) {
            sendMSG(player, Te.s("+" + increment, ChatFormatting.GREEN,
                    "悬赏声望", CustomStyle.styleOfWorld));
        } else {
            sendMSG(player, Te.s("-" + Math.abs(increment), ChatFormatting.RED,
                    "悬赏声望", CustomStyle.styleOfWorld));
        }
    }

    public static double getExRateOfReputation(int reputation) {
        if (reputation < 5) {
            return 0;
        } else if (reputation < 10) {
            return (reputation - 5) * 0.1;
        } else {
            return 0.5;
        }
    }

    public static final String EXPIRED_LEFT_MIN_KEY = "ExpiredLeftMin";

    public static int getExpiredLeftMin(Player player) {
        return getPlayerData(player).getInt(EXPIRED_LEFT_MIN_KEY);
    }

    public static void setExpiredLeftMin(Player player, int expiredLeftMin) {
        getPlayerData(player).putInt(EXPIRED_LEFT_MIN_KEY, expiredLeftMin);
    }

    public static void incrementExpiredLeftMin(Player player, int increment) {
        setExpiredLeftMin(player, getExpiredLeftMin(player) + increment);
    }

    public static final String DAILY_FINISHED_TIMES_KEY = "DailyFinishedTimes";

    public static int getDailyFinishedTimes(Player player) {
        return getPlayerData(player).getInt(DAILY_FINISHED_TIMES_KEY);
    }

    public static void setDailyFinishedTimes(Player player, int dailyFinishedTime) {
        getPlayerData(player).putInt(DAILY_FINISHED_TIMES_KEY, dailyFinishedTime);
    }

    public static void incrementDailyFinishedTimes(Player player, int increment) {
        setDailyFinishedTimes(player, getDailyFinishedTimes(player) + increment);
        sendMSG(player, Te.s("今日已完成", getDailyFinishedTimes(player), "次",
                "委托任务", CustomStyle.styleOfWorld));
        sendMSG(player,
                Te.s(Te.c(Te.s("「查看每日进度奖励」", ChatFormatting.LIGHT_PURPLE),
                "/vmd entrustment queryDaily", Te.s("点击以查看每日进度奖励", ChatFormatting.LIGHT_PURPLE)),
                Te.c(Te.s("   「查看每周进度奖励」", ChatFormatting.LIGHT_PURPLE),
                "/vmd entrustment queryWeekly", Te.s("点击以查看每周进度奖励", ChatFormatting.LIGHT_PURPLE))));
        sendAcceptOrBondStoreMSG(player);
        int currentFinishedTime = getDailyFinishedTimes(player);
        LabourDayOldCoin.onFinishMobKillEntrustment(player, currentFinishedTime);
        if (currentFinishedTime == 5) {
            InventoryOperation.giveItemStackWithMSG(player, new ItemStack(ModItems.TP_TICKET.get(), 2));
            if (QingTuan.isInActivityDate()) {
                InventoryOperation.giveItemStackWithMSG(player, SpecialEventItems.QING_MING_REBORN_CHEST.get(), 2);
            }
            Tower.givePlayerStar(player, 5, "委托任务每日进度奖励");
            Compute.VBIncomeAndMSGSend(player, 50 * player.experienceLevel);
        }
        if (currentFinishedTime == 10) {
            InventoryOperation.giveItemStackWithMSG(player, new ItemStack(ModItems.TP_TICKET.get(), 2));
            InventoryOperation.giveItemStackWithMSG(player, new ItemStack(ModItems.BOND.get()));
            InventoryOperation.giveItemStackWithMSG(player, new ItemStack(ModItems.GOLDEN_BEANS.get(), 2));
            if (QingTuan.isInActivityDate()) {
                InventoryOperation.giveItemStackWithMSG(player, SpecialEventItems.QING_MING_REBORN_CHEST.get(), 2);
            }
            Compute.VBIncomeAndMSGSend(player, 100 * player.experienceLevel);
        }
        if (currentFinishedTime == 15) {
            InventoryOperation.giveItemStackWithMSG(player, new ItemStack(ModItems.TP_TICKET.get(), 3));
            if (QingTuan.isInActivityDate()) {
                InventoryOperation.giveItemStackWithMSG(player, SpecialEventItems.QING_MING_REBORN_CHEST.get(), 2);
            }
            Tower.givePlayerStar(player, 5, "委托任务每日进度奖励");
            Compute.VBIncomeAndMSGSend(player, 150 * player.experienceLevel);
        }
        if (currentFinishedTime == 20) {
            InventoryOperation.giveItemStackWithMSG(player, new ItemStack(ModItems.TP_TICKET.get(), 3));
            InventoryOperation.giveItemStackWithMSG(player, new ItemStack(ModItems.JUNIOR_SUPPLY.get()));
            InventoryOperation.giveItemStackWithMSG(player, new ItemStack(ModItems.GOLDEN_BEANS.get(), 2));
            if (QingTuan.isInActivityDate()) {
                InventoryOperation.giveItemStackWithMSG(player, SpecialEventItems.QING_MING_REBORN_CHEST.get(), 2);
            }
            Compute.VBIncomeAndMSGSend(player, 200 * player.experienceLevel);
        }
        incrementWeeklyFinishedTimes(player, increment);
        if (QingTuan.isInActivityDate()) {
            InventoryOperation.giveItemStackWithMSG(player, SpecialEventItems.QING_MING_QING_TUAN_CHEST.get(), 1);
        }
    }

    private static void sendAcceptOrBondStoreMSG(Player player) {
        player.sendSystemMessage(Te.s(" ".repeat(4),
                Te.s("「接取委托」").withStyle((s) -> {
            return s.withColor(ChatFormatting.GREEN).withClickEvent(
                            new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                                    "/vmd entrustment accept"))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                            Te.s("点击以", "接取", ChatFormatting.AQUA, "一个新的委托任务")));
        }), " ".repeat(4),
                        Te.s("「打开委托商店」").withStyle((s) -> {
            return s.withColor(CustomStyle.styleOfWorld.getColor()).withClickEvent(
                            new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                                    "/vmd entrustment openStore"))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                            Te.s("点击以打开债委托商店界面")));
        }), " ".repeat(4),
                Te.s("「提升Rank」").withStyle((s) -> {
                    return s.withColor(CustomStyle.styleOfWorld.getColor()).withClickEvent(
                                    new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                                            "/vmd entrustment enhanceRank"))
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                    Te.s("点击尝试使用", ModItems.SPECIAL_BOND.get(), "提升Rank.")));
                })));
    }

    public static void queryDailyTimes(Player player) {
        Compute.sendBlankLine(player, 1);
        int currentFinishedTime = getDailyFinishedTimes(player);
        sendMSG(player, Te.s("委托任务每日进度奖励", CustomStyle.styleOfWorld));
        sendMSG(player, Te.s("今天已完成", getDailyFinishedTimes(player) + "次", CustomStyle.styleOfWorld));
        player.sendSystemMessage(Te.s(" ", getStatus(currentFinishedTime, 5), "5 ", ChatFormatting.GREEN,
                " -> ", ModItems.TP_TICKET, " * 2", " + ", ModItems.WORLD_SOUL_5, " * 5",
                " + ", player.experienceLevel * 50 + "VB", CustomStyle.styleOfGold));
        player.sendSystemMessage(Te.s(" ", getStatus(currentFinishedTime, 10), "10", ChatFormatting.YELLOW,
                " -> ", ModItems.TP_TICKET, " * 2", " + ", ModItems.BOND, " * 1", " + ", ModItems.GOLDEN_BEANS, " * 2",
                " + ", player.experienceLevel * 100 + "VB", CustomStyle.styleOfGold));
        player.sendSystemMessage(Te.s(" ", getStatus(currentFinishedTime, 15), "15", ChatFormatting.LIGHT_PURPLE,
                " -> ", ModItems.TP_TICKET, " * 3", " + ", ModItems.WORLD_SOUL_5, " * 5",
                " + ", player.experienceLevel * 150 + "VB", CustomStyle.styleOfGold));
        player.sendSystemMessage(Te.s(" ", getStatus(currentFinishedTime, 20), "20", ChatFormatting.RED,
                " -> ", ModItems.TP_TICKET, " * 3", " + ", ModItems.JUNIOR_SUPPLY, " * 1",
                " + ", player.experienceLevel * 200 + "VB", CustomStyle.styleOfGold));
        sendMSG(player,
                Te.s(Te.c(Te.s("「查看每日进度奖励」", ChatFormatting.LIGHT_PURPLE),
                                "/vmd entrustment queryDaily", Te.s("点击以查看每日进度奖励", ChatFormatting.LIGHT_PURPLE)),
                        Te.c(Te.s("   「查看每周进度奖励」", ChatFormatting.LIGHT_PURPLE),
                                "/vmd entrustment queryWeekly", Te.s("点击以查看每周进度奖励", ChatFormatting.LIGHT_PURPLE))));
        Compute.sendBlankLine(player, 2);
    }

    public static Component getStatus(int current, int require) {
        return current >= require ?
                Te.s("[", CustomStyle.styleOfStone, "+", ChatFormatting.GREEN, "]", CustomStyle.styleOfStone)
                : Te.s("[-]", CustomStyle.styleOfStone);
    }

    public static final String WEEKLY_FINISHED_TIMES_KEY = "WeeklyFinishedTimes";

    public static int getWeeklyFinishedTimes(Player player) {
        return PersistentDataUtil.getSpecificKeyDataIntValue(player, PLAYER_DATA_KEY, WEEKLY_FINISHED_TIMES_KEY);
    }

    public static void incrementWeeklyFinishedTimes(Player player, int increment) {
        PersistentDataUtil.incrementSpecificKeyDataIntValue(player, PLAYER_DATA_KEY, WEEKLY_FINISHED_TIMES_KEY, increment);
        int currentFinishedTime = PersistentDataUtil.getSpecificKeyDataIntValue(player, PLAYER_DATA_KEY, WEEKLY_FINISHED_TIMES_KEY);
        if (currentFinishedTime == 20) {
            InventoryOperation.giveItemStackWithMSG(player, new ItemStack(ModItems.SPECIAL_BOND.get()));
            Tower.givePlayerStar(player, 10, "委托任务每周进度奖励");
            InventoryOperation.giveItemStackWithMSG(player, new ItemStack(ModItems.SUPPLY_BOX_TIER_0.get()));
        }
        if (currentFinishedTime == 40) {
            InventoryOperation.giveItemStackWithMSG(player, new ItemStack(ModItems.SPECIAL_BOND.get()));
            Tower.givePlayerStar(player, 20, "委托任务每周进度奖励");
            InventoryOperation.giveItemStackWithMSG(player, new ItemStack(ModItems.ORE_SUPPLY.get()));
        }
        if (currentFinishedTime == 60) {
            InventoryOperation.giveItemStackWithMSG(player, new ItemStack(ModItems.SPECIAL_BOND.get()));
            Tower.givePlayerStar(player, 30, "委托任务每周进度奖励");
            InventoryOperation.giveItemStackWithMSG(player, new ItemStack(ModItems.JUNIOR_SUPPLY.get()));
        }
        if (currentFinishedTime == 80) {
            InventoryOperation.giveItemStackWithMSG(player, new ItemStack(ModItems.SPECIAL_BOND.get()));
            Tower.givePlayerStar(player, 40, "委托任务每周进度奖励");
            InventoryOperation.giveItemStackWithMSG(player, new ItemStack(ModItems.SENIOR_POTION_SUPPLY.get()));
        }
        if (currentFinishedTime == 100) {
            InventoryOperation.giveItemStackWithMSG(player, new ItemStack(ModItems.SPECIAL_BOND.get()));
            Tower.givePlayerStar(player, 50, "委托任务每周进度奖励");
            InventoryOperation.giveItemStackWithMSG(player, new ItemStack(ModItems.SENIOR_SUPPLY.get()));
        }
    }

    public static void queryWeeklyTimes(Player player) {
        Compute.sendBlankLine(player, 1);
        sendMSG(player, Te.s("委托任务每周进度奖励", CustomStyle.styleOfWorld));
        sendMSG(player, Te.s("本周已完成", getWeeklyFinishedTimes(player) + "次", CustomStyle.styleOfWorld));
        int currentFinishedTime = getWeeklyFinishedTimes(player);
        player.sendSystemMessage(Te.s(" ", getStatus(currentFinishedTime, 20),
                "20 ", ChatFormatting.GREEN,
                " -> ", ModItems.SPECIAL_BOND, " * 1",
                " + ", ModItems.WORLD_SOUL_5, " * 10",
                " + ", ModItems.SUPPLY_BOX_TIER_0, " * 1"));
        player.sendSystemMessage(Te.s(" ", getStatus(currentFinishedTime, 40),
                "40 ", ChatFormatting.AQUA,
                " -> ", ModItems.SPECIAL_BOND, " * 1",
                " + ", ModItems.WORLD_SOUL_5, " * 20",
                " + ", ModItems.ORE_SUPPLY, " * 1"));
        player.sendSystemMessage(Te.s(" ", getStatus(currentFinishedTime, 60),
                "60 ", ChatFormatting.YELLOW,
                " -> ", ModItems.SPECIAL_BOND, " * 1",
                " + ", ModItems.WORLD_SOUL_5, " * 30",
                " + ", ModItems.JUNIOR_SUPPLY, " * 1"));
        player.sendSystemMessage(Te.s(" ", getStatus(currentFinishedTime, 80),
                "80 ", ChatFormatting.LIGHT_PURPLE,
                " -> ", ModItems.SPECIAL_BOND, " * 1",
                " + ", ModItems.WORLD_SOUL_5, " * 40",
                " + ", ModItems.SENIOR_POTION_SUPPLY, " * 1"));
        player.sendSystemMessage(Te.s(" ", getStatus(currentFinishedTime, 100),
                "100", ChatFormatting.RED,
                " -> ", ModItems.SPECIAL_BOND, " * 1",
                " + ", ModItems.WORLD_SOUL_5, " * 50",
                " + ", ModItems.SENIOR_SUPPLY, " * 1"));
        sendMSG(player,
                Te.s(Te.c(Te.s("「查看每日进度奖励」", ChatFormatting.LIGHT_PURPLE),
                                "/vmd entrustment queryDaily", Te.s("点击以查看每日进度奖励", ChatFormatting.LIGHT_PURPLE)),
                        Te.c(Te.s("   「查看每周进度奖励」", ChatFormatting.LIGHT_PURPLE),
                                "/vmd entrustment queryWeekly", Te.s("点击以查看每周进度奖励", ChatFormatting.LIGHT_PURPLE))));
        Compute.sendBlankLine(player, 1);
    }

    public static void setWeeklyFinishedTimes(Player player, int times) {
        PersistentDataUtil.setSpecificKeyDataIntValue(player, PLAYER_DATA_KEY, WEEKLY_FINISHED_TIMES_KEY, times);
    }

    public static final String TOTAL_FINISHED_TIMES = "TotalFinishedTimes";

    public static int getTotalFinishedTimes(Player player) {
        return getPlayerData(player).getInt(TOTAL_FINISHED_TIMES);
    }

    public static void setTotalFinishedTimes(Player player, int totalFinishedTimes) {
        getPlayerData(player).putInt(TOTAL_FINISHED_TIMES, totalFinishedTimes);
    }

    public static void incrementTotalFinishedTimes(Player player, int increment) {
        setTotalFinishedTimes(player, getTotalFinishedTimes(player) + increment);
    }

    public static final String AVERAGE_FINISHED_TICK_KEY = "AverageFinishedTick";

    public static int getAverageFinishedTick(Player player) {
        return PersistentDataUtil.getSpecificKeyDataIntValue(player, PLAYER_DATA_KEY, AVERAGE_FINISHED_TICK_KEY);
    }

    public static void onFinished(Player player, int costTick) {
        int totalFinishedTimes = getTotalFinishedTimes(player);
        if (totalFinishedTimes == 1) {
            PersistentDataUtil.setSpecificKeyDataIntValue(player, PLAYER_DATA_KEY, AVERAGE_FINISHED_TICK_KEY, totalFinishedTimes);
            return;
        }
        int oldAverageTick = PersistentDataUtil.getSpecificKeyDataIntValue(player, PLAYER_DATA_KEY, AVERAGE_FINISHED_TICK_KEY);
        int newAverageTick = (int) (oldAverageTick * 1.0 * (totalFinishedTimes - 1) / totalFinishedTimes
                + costTick * 1.0 / totalFinishedTimes);
        PersistentDataUtil.setSpecificKeyDataIntValue(player, PLAYER_DATA_KEY, AVERAGE_FINISHED_TICK_KEY, newAverageTick);
    }

    public static void handleTick(Player player) {
        if (player.tickCount % Tick.min(1) == 0) {
            if (getExpiredLeftMin(player) > 0) {
                incrementExpiredLeftMin(player, -1);
                sendPacketToClient(player);
            } else {
                if (getPlayerReputation(player) > 0) {
                    incrementPlayerReputation(player, -1);
                    sendPacketToClient(player);
                }
            }
        }
    }

    public static void playerTryToAccept(Player player) {
        if (Compute.getNearEntity(player, Villager.class, 8).isEmpty()) {
            sendMSG(player, Te.s("似乎需要找到贝贝才能接取", "委托任务", CustomStyle.styleOfWorld));
            return;
        }
        playerTryToAcceptFromNpc(player);
    }

    /**
     * AI-Generated, 2026-10-17
     * 由对话系统进入时的接取入口：NPC 邻近校验已由 DialogManager 的会话完成（绑定实体 + 8 格距离）。
     */
    public static void playerTryToAcceptFromNpc(Player player) {
        String name = player.getName().getString();
        if (player.experienceLevel < 20) {
            sendMSG(player, Te.s("委托任务", CustomStyle.styleOfWorld, "需要达到",
                    Utils.getLevelDescription(20), "才能接取"));
            MySound.soundToPlayer(player, SoundEvents.VILLAGER_NO);
            return;
        }
        if (playerCurrentEntrustmentMap.containsKey(name)) {
            sendMSG(player, Te.s("已经有一个正在进行的委托了"));
            return;
        }
        if (playerNextAllowAcceptTickMap.getOrDefault(name, 0) > Tick.get()) {
            sendMSG(player, Te.s("还需要等待",
                    getDeltaTimeFormatString(playerNextAllowAcceptTickMap.getOrDefault(name, 0),
                            Tick.get()), CustomStyle.styleOfWorld, "才能接取委托任务"));
            return;
        }
        int level = NoTeamInstanceModule.getPlayerCurrentStageLevel(player);
        List<MobSpawnController> controllers = new ArrayList<>();
        Set<String> mobName = new HashSet<>();
        for (MobSpawnController controller : MobSpawn.getAllControllers(true)
                .stream().filter(controller -> {
                    return controller.averageLevel <= level
                            && (!(controller instanceof SkyVexSpawnController)
                            && !(controller instanceof StarVexSpawnController)
                            && !(controller instanceof EvokerSpawnController));
                }).toList()) {
            if (!mobName.contains(controller.mobName.getString())) {
                mobName.add(controller.mobName.getString());
                controllers.add(controller);
            }
        }
        Random random = new Random();
        MobSpawnController controller = controllers.get(random.nextInt(controllers.size()));

        MobKillEntrustment entrustment =
                new MobKillEntrustment(controller.mobName, getCount(player), Tick.get());
        playerCurrentEntrustmentMap.put(name, entrustment);
        for (int i = 0 ; i < 5 ; i ++) {
            player.sendSystemMessage(Component.literal(""));
        }
        sendMSG(player, Te.s("已接取委托: ", "击杀", ChatFormatting.RED,
                entrustment.targetCount + "只", controller.mobName));
        for (int i = 0 ; i < 4 ; i ++) {
            player.sendSystemMessage(Component.literal(""));
        }
        sendPacketToClient(player);
        MySound.soundToPlayer(player, SoundEvents.VILLAGER_TRADE);
        Guide.sendGuideDisplayStatusToClient(player, true);
    }

    private static int getCount(Player player) {
        Random random = new Random();
        int tier = PlanPlayer.getPlayerTier(player);
        int[] originCount = new int[]{96, 80, 64, 48};
        int lower = Math.max(1, Math.min(player.experienceLevel, originCount[tier]));
        int upper = lower * 2;
        return random.nextInt(lower, upper + 1);
    }

    public static void playerTryToCancel(Player player) {
        if (Compute.getNearEntity(player, Villager.class, 8).isEmpty()) {
            sendMSG(player, Te.s("似乎需要找到贝尔才能取消", "委托任务", CustomStyle.styleOfWorld));
            return;
        }
        playerTryToCancelFromNpc(player);
    }

    /**
     * AI-Generated, 2026-10-17
     * 由对话系统进入时的取消入口：NPC 邻近校验已由 DialogManager 的会话完成。
     */
    public static void playerTryToCancelFromNpc(Player player) {
        String name = player.getName().getString();
        if (playerCurrentEntrustmentMap.containsKey(name)) {
            playerCurrentEntrustmentMap.remove(name);
            playerKillProcessMap.remove(name);
            playerNextAllowAcceptTickMap.put(name, Tick.get() + Tick.min(5));
            sendMSG(player, Te.s("已取消委托:", "需要在", "5min", ChatFormatting.AQUA, "后才能再次接取委托任务"));
            sendPacketToClient(player);
            MySound.soundToPlayer(player, SoundEvents.VILLAGER_NO);
        }
    }

    public record TimeAndTier(int minutes, Component component, double rate) {
    }

    public static final String TIER_FINISHED_TIMES_DATA_KEY = "EachTierFinishedTimes";
    public static CompoundTag getEachTierFinishedTimesData(Player player) {
        CompoundTag data = getPlayerData(player);
        if (!data.contains(TIER_FINISHED_TIMES_DATA_KEY)) {
            data.put(TIER_FINISHED_TIMES_DATA_KEY, new CompoundTag());
        }
        return data.getCompound(TIER_FINISHED_TIMES_DATA_KEY);
    }

    public static void incrementEachTierFinishedTimes(Player player, String tier) {
        CompoundTag data = getEachTierFinishedTimesData(player);
        data.putInt(tier, data.getInt(tier) + 1);
    }

    public static int getEachTierFinishedTimes(Player player, String tier) {
        return getEachTierFinishedTimesData(player).getInt(tier);
    }

    public static void queryEachTierFinishedTimes(Player player) {
        sendMSG(player, Te.s("完成情况明细如下:"));
        timeAndTiers.forEach(timeAndTier -> {
            player.sendSystemMessage(Te.s(timeAndTier.component, " ",
                    getEachTierFinishedTimes(player, timeAndTier.component.getString()) + "次", CustomStyle.styleOfWorld));
        });
        player.sendSystemMessage(Te.s(" 平均用时:", getDeltaTimeFormatString(getAverageFinishedTick(player), 0)));
    }

    public static final List<TimeAndTier> timeAndTiers = List.of(
            new TimeAndTier(4, Te.s("A+", ChatFormatting.RED), 2),
            new TimeAndTier(5, Te.s("A", ChatFormatting.GOLD), 1.8),
            new TimeAndTier(8, Te.s("B+", ChatFormatting.LIGHT_PURPLE), 1.5),
            new TimeAndTier(10, Te.s("B", ChatFormatting.AQUA), 1.25),
            new TimeAndTier(12, Te.s("C", ChatFormatting.GRAY), 1)
    );

    public static final List<TimeAndTier> planTimeAndTiers = List.of(
            new TimeAndTier(5, Te.s("A+", ChatFormatting.RED), 2),
            new TimeAndTier(6, Te.s("A", ChatFormatting.GOLD), 1.8)
    );

    public static void playerTryToSubmit(Player player) {
        String name = player.getName().getString();
        if (playerCurrentEntrustmentMap.containsKey(name)) {
            MobKillEntrustment entrustment = playerCurrentEntrustmentMap.get(name);
            if (playerKillProcessMap.getOrDefault(name, 0) >= entrustment.targetCount
                    || player.isCreative()) {
                // reward 与 信息
                int costTick = Tick.get() - entrustment.startServerTick;
                double rate = 0.8;
                TimeAndTier timeAndTier = null;
                if (PlanPlayer.getPlayerTier(player) > 0) {
                    for (TimeAndTier timeAndTier1 : planTimeAndTiers) {
                        if (costTick <= Tick.min(timeAndTier1.minutes)) {
                            rate = timeAndTier1.rate;
                            timeAndTier = timeAndTier1;
                            break;
                        }
                    }
                    player.sendSystemMessage(Component.literal(""));
                    if (timeAndTier != null) {
                        sendMSG(player, Te.s("在",
                                getDeltaTimeFormatString(Tick.get(), entrustment.startServerTick),
                                "内完成了", "委托任务", CustomStyle.styleOfWorld, "，获得了", timeAndTier.component, "评级"));
                        incrementEachTierFinishedTimes(player, timeAndTier.component.getString());
                    } else {
                        sendMSG(player, Te.s("在",
                                getDeltaTimeFormatString(Tick.get(), entrustment.startServerTick),
                                "内完成了", "委托任务", CustomStyle.styleOfWorld, "，获得了", "B+", ChatFormatting.LIGHT_PURPLE, "评级"));
                        incrementEachTierFinishedTimes(player, "B+");
                    }
                    setExpiredLeftMin(player, 10);
                    setPlayerReputation(player, Math.min(getPlayerReputation(player) + 1, 15));
                    InventoryOperation.giveItemStackWithMSG(player, ModItems.GOLDEN_BEANS.get());
                    SmithPlayerData.onPlayerSubmitEntrustment(player);
                } else {
                    for (TimeAndTier timeAndTier1 : timeAndTiers) {
                        if (costTick <= Tick.min(timeAndTier1.minutes)) {
                            rate = timeAndTier1.rate;
                            timeAndTier = timeAndTier1;
                            break;
                        }
                    }
                    if (timeAndTier != null) {
                        sendMSG(player, Te.s("在",
                                getDeltaTimeFormatString(Tick.get(), entrustment.startServerTick),
                                "内完成了", "委托任务", CustomStyle.styleOfWorld, "，获得了", timeAndTier.component, "评级"));
                        if (timeAndTier.minutes <= 8) {
                            setExpiredLeftMin(player, 10);
                            setPlayerReputation(player, Math.min(getPlayerReputation(player) + 1, 15));
                            InventoryOperation.giveItemStackWithMSG(player, ModItems.GOLDEN_BEANS.get());
                            SmithPlayerData.onPlayerSubmitEntrustment(player);
                        }
                        incrementEachTierFinishedTimes(player, timeAndTier.component.getString());
                    } else {
                        sendMSG(player, Te.s("在",
                                getDeltaTimeFormatString(Tick.get(), entrustment.startServerTick),
                                "内完成了", "委托任务", CustomStyle.styleOfWorld));
                        incrementEachTierFinishedTimes(player, "D");
                    }
                }

                double entrustmentReputationReward = rate * ((double) player.experienceLevel / 20)
                        * (1 + getExRateOfReputation(getPlayerReputation(player)) * 6) + 8;
                ReputationSystem.giveReputation(player, entrustmentReputationReward,
                        Te.s("委托任务", CustomStyle.styleOfWorld));
                double rankExReputationRewardRate = RankData.getExReputationMissionRewardRate(player);
                if (rankExReputationRewardRate > 0) {
                    ReputationSystem.giveReputation(player, entrustmentReputationReward * rankExReputationRewardRate,
                            Te.s("职级奖励", CustomStyle.styleOfWorld));
                }
                if (getPlayerReputation(player) > 5) {
                    Bank.incomeGB(player, getExRateOfReputation(getPlayerReputation(player)) * 0.5);
                }
                MyExpSystem.givePercentExpToPlayer(player,
                        0.05 * (1 + rate) * (1 + getExRateOfReputation(getPlayerReputation(player))),
                        0, player.experienceLevel);
                InventoryOperation.giveItemStackWithMSG(player, ModItems.NOTE_PAPER.get());
                incrementDailyFinishedTimes(player, 1);
                incrementTotalFinishedTimes(player, 1);
                onFinished(player, costTick);
                fun.wraq.process.system.missions.mainline.MainQuestHelper.recordEntrustment(player);
                fun.wraq.process.system.compute.OriginCompute.commission(player);
                playerCurrentEntrustmentMap.remove(name);
                playerKillProcessMap.remove(name);
                // 完成委托后保留 1min 显示
                sendPacketToClient(player, true);
                MySound.soundToPlayer(player, SoundEvents.VILLAGER_CELEBRATE);
                MySound.soundToPlayer(player, SoundEvents.PLAYER_LEVELUP);
                SpecialEventCommon.onFinishEntrustment(player);
                Guide.trigV2(player, Guide.StageV2.ENTRUSTMENT);
                Guide.sendGuideDisplayStatusToClient(player, true);
                RankData.onPlayerFinishEntrustment(player);
            }
        }
    }

    public static void sendMSG(Player player, Component content) {
        Compute.sendFormatMSG(player, Te.s("委托任务", CustomStyle.styleOfWorld), content);
    }

    public static void onKill(Player player, Mob mob) {
        String name = player.getName().getString();
        if (playerCurrentEntrustmentMap.containsKey(name)) {
            MobKillEntrustment entrustment = playerCurrentEntrustmentMap.get(name);
            if (entrustment.mobName.getString().equals(MobSpawn.getMobOriginName(mob))) {
                playerKillProcessMap.compute(name, (k, v) -> v == null ? 1 : v + 1);
                sendPacketToClient(player);
            }
        }
    }

    public static void sendPacketToClient(Player player) {
        sendPacketToClient(player, false);
    }

    /**
     * @param showOneMinute 上线同步与完成委托时传 true，客户端会额外保留 1min 显示
     */
    public static void sendPacketToClient(Player player, boolean showOneMinute) {
        String name = player.getName().getString();
        if (playerCurrentEntrustmentMap.containsKey(name)) {
            MobKillEntrustment entrustment = playerCurrentEntrustmentMap.get(name);
            ModNetworking.sendToClient(new MobKillEntrustmentInfoS2CPacket(entrustment.mobName, entrustment.targetCount,
                            playerKillProcessMap.getOrDefault(name, 0), entrustment.startServerTick,
                            getExpiredLeftMin(player), getPlayerReputation(player),
                            getDailyFinishedTimes(player), getWeeklyFinishedTimes(player),
                            getTotalFinishedTimes(player), getAverageFinishedTick(player),
                    playerNextAllowAcceptTickMap.getOrDefault(name, 0), showOneMinute), (ServerPlayer) player);
        } else {
            ModNetworking.sendToClient(new MobKillEntrustmentInfoS2CPacket(Te.s(""), 0, 0, 0,
                            getExpiredLeftMin(player), getPlayerReputation(player),
                            getDailyFinishedTimes(player), getWeeklyFinishedTimes(player),
                            getTotalFinishedTimes(player), getAverageFinishedTick(player),
                    playerNextAllowAcceptTickMap.getOrDefault(name, 0), showOneMinute), (ServerPlayer) player);
        }
    }

    public static final String VILLAGER_NAME = "联合研院秘书 - 贝尔";

    /**
     * AI-Generated, 2026-10-17
     * 改为打开对话界面（DialogManager + DialogScreen），不再向聊天栏发送可点击的命令文本。
     */
    public static void onPlayerInteractWithVillager(Player player, Entity npc) {
        DialogManager.open(player, npc, VILLAGER_NAME);
    }

    /** 旧实现：聊天窗 + /vmd entrustment 命令，保留作为回滚路径。 */
    public static void openLegacyChatDialogue(Player player) {
        String name = player.getName().getString();
        if (playerCurrentEntrustmentMap.containsKey(name)) {
            MobKillEntrustment entrustment = playerCurrentEntrustmentMap.get(name);
            if (playerKillProcessMap.getOrDefault(name, 0) >= entrustment.targetCount
                    || player.isCreative()) {
                playerTryToSubmit(player);
            } else {
                sendMSG(player, Te.s("已经有一个正在进行的委托了，是否取消？"));
                // 取消委托命令
                sendMSG(player, Te.s("「点击此处取消委托」").withStyle((s) -> {
                    return s.withColor(ChatFormatting.RED).withClickEvent(
                                    new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                                            "/vmd entrustment cancel"))
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                    Te.s("点击以", "取消", ChatFormatting.RED, "正在进行的委托")));
                }));
                MySound.soundToPlayer(player, SoundEvents.VILLAGER_AMBIENT);
            }
            return;
        }
        if (playerNextAllowAcceptTickMap.getOrDefault(name, 0) > Tick.get()) {
            sendMSG(player, Te.s("还需要等待",
                    getDeltaTimeFormatString(playerNextAllowAcceptTickMap.getOrDefault(name, 0),
                            Tick.get()), CustomStyle.styleOfWorld, "才能接取委托任务"));
            MySound.soundToPlayer(player, SoundEvents.VILLAGER_NO);
            for (int i = 0 ; i < 4 ; i ++) {
                player.sendSystemMessage(Component.literal(""));
            }
            sendMSG(player, Te.s("「打开委托商店」").withStyle((s) -> {
                return s.withColor(CustomStyle.styleOfWorld.getColor()).withClickEvent(
                                new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                                        "/vmd entrustment openStore"))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                Te.s("点击以打开债委托商店界面")));
            }));
            for (int i = 0 ; i < 4 ; i ++) {
                player.sendSystemMessage(Component.literal(""));
            }
            return;
        }
        sendMSG(player, Te.s("近期如何？ ", player.getName().getString()));
        Compute.sendBlankLine(player, 2);
        // 接取委托命令与债券商店
        sendAcceptOrBondStoreMSG(player);
        Compute.sendBlankLine(player, 1);
        player.sendSystemMessage(Te.s(" ".repeat(4),
                Te.c(Te.s("「查看每日进度奖励」", ChatFormatting.LIGHT_PURPLE),
                        "/vmd entrustment queryDaily",
                        Te.s("点击以查看每日进度奖励", ChatFormatting.LIGHT_PURPLE)),
                Te.c(Te.s("   「查看每周进度奖励」", ChatFormatting.LIGHT_PURPLE),
                        "/vmd entrustment queryWeekly",
                        Te.s("点击以查看每周进度奖励", ChatFormatting.LIGHT_PURPLE))));
        Compute.sendBlankLine(player, 3);
        MySound.soundToNearPlayer(player, SoundEvents.VILLAGER_AMBIENT);
    }

    public static void openStore(Player player) {
        Compute.openTradeScreenByVillagerName(player, VILLAGER_NAME);
        MySound.soundToPlayer(player, SoundEvents.VILLAGER_TRADE);
    }

    public static String getDeltaTimeFormatString(int tick1, int tick2) {
        return (tick1 - tick2) / 1200 + "min" + Tick.toSeconds((tick1 - tick2) % 1200) + "s";
    }
}
