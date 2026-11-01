package fun.wraq.process.system.missions.mainline;

import fun.wraq.common.Compute;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.MySound;
import fun.wraq.common.util.StringUtils;
import fun.wraq.process.func.guide.waypoint.WaypointData;
import fun.wraq.process.func.guide.waypoint.WaypointServerManager;
import fun.wraq.process.func.item.InventoryOperation;
import fun.wraq.process.system.mastery.MasteryData;
import fun.wraq.process.system.missions.mainline.MainQuestStage.Kind;
import fun.wraq.process.system.missions.mainline.MainQuestStage.Objective;
import fun.wraq.process.system.missions.mainline.MainQuestStage.QuestWaypoint;
import fun.wraq.process.system.missions.mainline.MainQuestStage.Stage;
import fun.wraq.process.system.achievement.AchievementManager;
import fun.wraq.process.system.missions.mission2.MissionV2;
import fun.wraq.process.system.missions.mission2.MissionV2Helper;
import fun.wraq.process.system.npc.NpcIds;
import fun.wraq.process.system.skill.skillv2.SkillV2;
import fun.wraq.process.system.tower.Tower;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * AI-Generated, 2026-10-18
 * 主线任务运行时：状态机、进度、奖励、路径点与客户端展示。
 * <p>
 * 硬规则：
 * <ul>
 *     <li>击杀 / 到达 / 升级 / 通关只写进度，**绝不**改变阶段状态；</li>
 *     <li>阶段推进只由 {@link #accept(Player, Stage)}（对话）与 {@link #complete(Player, Stage)}（对话）完成；</li>
 *     <li>数据存放在 {@code MissionV2Data.MainQuest} 下，随现有任务数据包每 20 tick 同步。</li>
 * </ul>
 */
public final class MainQuestHelper {

    public static final String DATA_KEY = "MainQuest";
    private static final String PROGRESS_KEY = "Progress";
    private static final String INIT_KEY = "initialized";
    private static final String MAIN_WAYPOINT_NAME = "主线目标";

    /** 判断路径点是否为当前主线目标指引。 */
    public static boolean isMainQuestWaypoint(String waypointName) {
        return MAIN_WAYPOINT_NAME.equals(waypointName);
    }

    private MainQuestHelper() {
    }

    // =================================================================
    // 任务 ↔ 阶段
    // =================================================================

    public static boolean isMainMission(MissionV2 mission) {
        return mission != null && mission.name().startsWith("MAIN_");
    }

    public static Stage stageOf(MissionV2 mission) {
        return mission == null ? null : MainQuestData.byMission(mission.name());
    }

    // =================================================================
    // 服务端状态
    // =================================================================

    private static CompoundTag root(Player player) {
        CompoundTag missionData = MissionV2Helper.getMissionV2Data(player);
        if (!missionData.contains(DATA_KEY)) {
            missionData.put(DATA_KEY, new CompoundTag());
        }
        return missionData.getCompound(DATA_KEY);
    }

    private static CompoundTag progressRoot(Player player) {
        CompoundTag root = root(player);
        if (!root.contains(PROGRESS_KEY)) {
            root.put(PROGRESS_KEY, new CompoundTag());
        }
        return root.getCompound(PROGRESS_KEY);
    }

    private static CompoundTag progress(Player player, Stage stage) {
        CompoundTag root = progressRoot(player);
        if (!root.contains(stage.id())) {
            root.put(stage.id(), new CompoundTag());
        }
        return root.getCompound(stage.id());
    }

    public static String status(Player player, Stage stage) {
        return MissionV2Helper.getMissionV2StatusData(player).getString(stage.mission());
    }

    private static void setStatus(Player player, Stage stage, String status) {
        MissionV2Helper.getMissionV2StatusData(player).putString(stage.mission(), status);
    }

    /** 当前主线阶段：第一个 notAccepted / inProgress 的阶段。 */
    public static Stage current(Player player) {
        CompoundTag status = MissionV2Helper.getMissionV2StatusData(player);
        for (Stage stage : MainQuestData.STAGES) {
            String value = status.getString(stage.mission());
            if (value.equals(MissionV2.Status.NOT_ACCEPTED)
                    || value.equals(MissionV2.Status.IN_PROGRESS)) {
                return stage;
            }
        }
        return null;
    }

    public static void ensureInitialized(Player player) {
        CompoundTag root = root(player);
        if (!root.getBoolean(INIT_KEY)) {
            root.putBoolean(INIT_KEY, true);
            boolean any = MainQuestData.STAGES.stream()
                    .anyMatch(stage -> !status(player, stage).isEmpty());
            if (!any) {
                setStatus(player, MainQuestData.first(), MissionV2.Status.NOT_ACCEPTED);
                applyWaypoint(player, MainQuestData.first().giverWaypoint());
            }
            MissionV2.sendDataToClient(player);
        }
    }

    /** 登录时把路径点对齐到当前阶段（阶段状态可能由命令/存档恢复）。 */
    public static void syncWaypoint(Player player) {
        Stage stage = current(player);
        if (stage == null) {
            applyWaypoint(player, null);
            return;
        }
        if (status(player, stage).equals(MissionV2.Status.NOT_ACCEPTED)) {
            applyWaypoint(player, stage.giverWaypoint());
        } else {
            applyWaypoint(player, stage.targetWaypoint() != null
                    ? stage.targetWaypoint() : stage.giverWaypoint());
        }
    }

    public static void handlePlayerTick(Player player) {
        if (player.tickCount % 20 == 0) {
            ensureInitialized(player);
            ensureChain(player);
            autoComplete(player);
        }
    }

    private static boolean hasAnyPassiveSkillLevel(Player player, int level) {
        for (int profession = 0; profession < 3; profession++) {
            for (SkillV2 skill : SkillV2.getSkillV2ListByProfession(profession)) {
                if (skill.getSkillType() == 0
                        && SkillV2.getPlayerSkillLevelBySkillV2(player, skill) >= level) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 自动完成阶段（{@link Kind#AUTO}）：世界目标达成后直接完成，无需回来交付。
     * 例如「按 M 右键天空城路径点传送」——传送成功后玩家已经在天空城，没必要再跑回站台交付。
     */
    private static void autoComplete(Player player) {
        Stage stage = current(player);
        if (stage == null || stage.kind() != Kind.AUTO) {
            return;
        }
        if (!status(player, stage).equals(MissionV2.Status.IN_PROGRESS)
                || !ready(player, stage)) {
            return;
        }
        complete(player, stage, true);
    }

    /**
     * 版本更新后的链路修复：
     * <ul>
     *     <li>玩家处在最新进度末尾、下一阶段还没有状态（老存档停在上一章末尾）→ 解锁下一阶段；</li>
     *     <li>新阶段被插入在老存档进度之前（玩家后面已经有更后面的阶段状态）→ 直接标记完成，
     *         不能让老玩家被拽回去重做新加的引导任务。</li>
     * </ul>
     */
    public static void ensureChain(Player player) {
        int lastKnown = -1;
        for (int i = 0; i < MainQuestData.STAGES.size(); i++) {
            if (!status(player, MainQuestData.STAGES.get(i)).isEmpty()) {
                lastKnown = i;
            }
        }
        boolean changed = false;
        for (int i = 0; i + 1 < MainQuestData.STAGES.size(); i++) {
            Stage previous = MainQuestData.STAGES.get(i);
            Stage next = MainQuestData.STAGES.get(i + 1);
            if (!status(player, previous).equals(MissionV2.Status.FINISHED)
                    || !status(player, next).isEmpty()) {
                continue;
            }
            if (i + 1 < lastKnown) {
                // 插入在老存档进度之前的新阶段：视为已完成，避免把玩家拽回去重做
                setStatus(player, next, MissionV2.Status.FINISHED);
                changed = true;
                continue;
            }
            // 老存档恰好停在 04B 末尾时，补发精通教学所需的 1 级与 1 点精通。
            if ("main_04c_mastery".equals(next.id())) {
                grantTutorialLevel(player);
                setStatus(player, next, MissionV2.Status.IN_PROGRESS);
            } else {
                setStatus(player, next, MissionV2.Status.NOT_ACCEPTED);
            }
            syncWaypoint(player);
            MissionV2.sendDataToClient(player);
            Compute.sendFormatMSG(player, Te.s("主线", CustomStyle.styleOfFlexible),
                    Te.s("新主线已解锁: ", next.title()));
            return;
        }
        if (changed) {
            syncWaypoint(player);
            MissionV2.sendDataToClient(player);
        }
    }

    // =================================================================
    // 接取 / 交付（唯一推进入口）
    // =================================================================

    public static boolean accept(Player player, Stage stage) {
        if (stage == null || !status(player, stage).equals(MissionV2.Status.NOT_ACCEPTED)) {
            return false;
        }
        progressRoot(player).put(stage.id(), new CompoundTag());
        for (Objective objective : stage.objectives()) {
            if (objective instanceof Objective.Tower tower
                    && Tower.getPlayerStatus(player, tower.index()) >= 1) {
                increment(player, stage, tower.counterKey());
            }
        }
        setStatus(player, stage, MissionV2.Status.IN_PROGRESS);
        applyWaypoint(player, stage.targetWaypoint() != null
                ? stage.targetWaypoint() : stage.giverWaypoint());
        Compute.sendFormatMSG(player, Te.s("主线", CustomStyle.styleOfFlexible),
                Te.s("已接受: ", stage.title()));
        MySound.soundToPlayer(player, SoundEvents.EXPERIENCE_ORB_PICKUP);
        MissionV2.sendDataToClient(player);
        return true;
    }

    public static boolean complete(Player player, Stage stage) {
        return complete(player, stage, false);
    }

    /**
     * 技能组选择完成后赠送 1 级：同步等级 NBT、精通点与客户端数据。
     * 每级 +1 精通点，正好供紧随其后的「配置 1 点精通」教学任务使用。
     */
    private static void grantTutorialLevel(Player player) {
        CompoundTag data = player.getPersistentData();
        int oldLevel = data.contains(StringUtils.ExpLevel)
                ? data.getInt(StringUtils.ExpLevel) : player.experienceLevel;
        int newLevel = oldLevel + 1;
        data.putInt(StringUtils.ExpLevel, newLevel);
        MasteryData.onLevelUp(player, oldLevel, newLevel);
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.setExperienceLevels(newLevel);
            serverPlayer.setExperiencePoints(0);
            MasteryData.sync(serverPlayer);
        }
        Compute.sendFormatMSG(player, Te.s("精通", CustomStyle.styleOfWorld),
                Te.s("你升到了 ", newLevel, " 级，获得 1 点精通点"));
    }

    private static boolean complete(Player player, Stage stage, boolean force) {
        if (stage == null) {
            return false;
        }
        // 纯对话阶段：首次对话直接完成，无需先 accept
        if (stage.kind() == Kind.TALK && status(player, stage).equals(MissionV2.Status.NOT_ACCEPTED)) {
            setStatus(player, stage, MissionV2.Status.IN_PROGRESS);
        }
        if (!status(player, stage).equals(MissionV2.Status.IN_PROGRESS)
                || (!force && !ready(player, stage))) {
            return false;
        }
        setStatus(player, stage, MissionV2.Status.FINISHED);
        if ("main_04b_skill_group".equals(stage.id())) {
            grantTutorialLevel(player);
        }
        stage.rewards().forEach(reward -> {
            ItemStack stack = reward.stack().get();
            if (!stack.isEmpty()) {
                InventoryOperation.giveItemStackWithMSG(player, stack);
            }
        });
        AchievementManager.onMainQuestComplete(player, stage);
        Stage next = MainQuestData.next(stage);
        if (next != null) {
            // 精通教学紧接技能组选择：自动开始，不要求玩家再跑回 PP 对话。
            if ("main_04c_mastery".equals(next.id())) {
                setStatus(player, next, MissionV2.Status.IN_PROGRESS);
            } else {
                setStatus(player, next, MissionV2.Status.NOT_ACCEPTED);
            }
            applyWaypoint(player, next.giverWaypoint());
            Compute.sendFormatMSG(player, Te.s("主线", CustomStyle.styleOfFlexible),
                    Te.s("新主线已解锁: ", next.title()));
        } else {
            applyWaypoint(player, null);
            Compute.sendFormatMSG(player, Te.s("主线", CustomStyle.styleOfFlexible),
                    Te.s("第一章已完成，后续主线开发中。"));
        }
        MySound.soundToPlayer(player, SoundEvents.PLAYER_LEVELUP);
        MissionV2.sendDataToClient(player);
        return true;
    }

    public static boolean ready(Player player, Stage stage) {
        CompoundTag progress = progress(player, stage);
        for (Objective objective : stage.objectives()) {
            if (!objectiveDone(player, objective, progress)) {
                return false;
            }
        }
        return true;
    }

    private static boolean objectiveDone(Player player, Objective objective, CompoundTag progress) {
        if (objective instanceof Objective.Kill kill) {
            return progress.getInt(kill.counterKey()) >= kill.count();
        }
        if (objective instanceof Objective.Reach reach) {
            return player.level().dimension().equals(Level.OVERWORLD)
                    && player.position().distanceTo(reach.pos()) <= reach.radius();
        }
        if (objective instanceof Objective.Level level) {
            return player.experienceLevel >= level.level();
        }
        if (objective instanceof Objective.PassiveSkill passiveSkill) {
            return hasAnyPassiveSkillLevel(player, passiveSkill.level());
        }
        if (objective instanceof Objective.CollectItem item) {
            return InventoryOperation.checkPlayerHasItem(player, item.item().get(), item.count());
        }
        if (objective instanceof Objective.Instance instance) {
            return progress.getInt(instance.counterKey()) >= instance.count();
        }
        if (objective instanceof Objective.Tower tower) {
            return progress.getInt(tower.counterKey()) >= tower.count();
        }
        if (objective instanceof Objective.SupplyPack pack) {
            return progress.getInt(pack.counterKey()) >= pack.count();
        }
        if (objective instanceof Objective.Daily daily) {
            return progress.getInt(daily.counterKey()) >= 1;
        }
        if (objective instanceof Objective.Entrustment entrustment) {
            return progress.getInt(entrustment.counterKey()) >= entrustment.count();
        }
        if (objective instanceof Objective.Roll roll) {
            return progress.getInt(roll.counterKey()) >= roll.count();
        }
        if (objective instanceof Objective.SelectSkillGroup group) {
            return progress.getInt(group.counterKey()) >= group.count();
        }
        if (objective instanceof Objective.MapTeleport teleport) {
            return progress.getInt(teleport.counterKey()) >= 1;
        }
        if (objective instanceof Objective.Mastery mastery) {
            return progress.getInt(mastery.counterKey()) >= mastery.count();
        }
        return true;
    }

    // =================================================================
    // 世界目标进度（只计数，不推进）
    // =================================================================

    public static void recordKill(Player player, String mobName) {
        Stage stage = current(player);
        if (stage == null) {
            return;
        }
        for (Objective objective : stage.objectives()) {
            if (objective instanceof Objective.Kill kill && kill.mob().equals(mobName)) {
                CompoundTag progress = progress(player, stage);
                int current = progress.getInt(kill.counterKey());
                if (current < kill.count()) {
                    int updated = current + 1;
                    progress.putInt(kill.counterKey(), updated);
                    if (updated >= kill.count()) {
                        Compute.sendFormatMSG(player, Te.s("主线", CustomStyle.styleOfFlexible),
                                Te.s("击杀目标完成: ", kill.mob(), " ", kill.count(), "/", kill.count()));
                        MySound.soundToPlayer(player, SoundEvents.EXPERIENCE_ORB_PICKUP);
                    }
                }
                return;
            }
        }
    }

    public static void recordInstance(Player player, String instanceName) {
        Stage stage = current(player);
        if (stage == null) {
            return;
        }
        for (Objective objective : stage.objectives()) {
            if (objective instanceof Objective.Instance instance && instance.name().equals(instanceName)) {
                increment(player, stage, instance.counterKey());
                // 主 Boss 击杀后立即同步进度，避免任务 HUD 最多延迟 1 秒。
                MissionV2.sendDataToClient(player);
                return;
            }
        }
    }

    public static void recordTower(Player player, int towerIndex) {
        Stage stage = current(player);
        if (stage == null) {
            return;
        }
        for (Objective objective : stage.objectives()) {
            if (objective instanceof Objective.Tower tower && tower.index() == towerIndex) {
                increment(player, stage, tower.counterKey());
                MissionV2.sendDataToClient(player);
                return;
            }
        }
    }

    /** 使用任意补给包，完成当前阶段中的补给包目标；自动阶段会立即结算。 */
    public static void recordSupplyPack(Player player) {
        Stage stage = current(player);
        if (stage == null || !status(player, stage).equals(MissionV2.Status.IN_PROGRESS)) {
            return;
        }
        for (Objective objective : stage.objectives()) {
            if (objective instanceof Objective.SupplyPack) {
                increment(player, stage, objective.counterKey());
                MissionV2.sendDataToClient(player);
                if (stage.kind() == Kind.AUTO) {
                    autoComplete(player);
                }
                return;
            }
        }
    }

    public static void recordDaily(Player player, String dailyName) {
        Stage stage = current(player);
        if (stage == null) {
            return;
        }
        for (Objective objective : stage.objectives()) {
            if (objective instanceof Objective.Daily daily && daily.name().equals(dailyName)) {
                increment(player, stage, daily.counterKey());
                return;
            }
        }
    }

    /** 成功使用一次翻滚（Z）：供「翻滚练习」类阶段计数。 */
    public static void recordRoll(Player player) {
        recordCounter(player, "roll");
    }

    /** 完成一次研院委托：供「研院委托」阶段计数。 */
    public static void recordEntrustment(Player player) {
        Stage stage = current(player);
        if (stage == null) {
            return;
        }
        for (Objective objective : stage.objectives()) {
            if (objective instanceof Objective.Entrustment entrustment) {
                increment(player, stage, entrustment.counterKey());
                autoComplete(player);
                return;
            }
        }
    }

    /** 选择一个技能组（N 打开技能界面后选择职业）：供「选择技能组」类阶段计数。 */
    public static void recordSelectSkillGroup(Player player) {
        recordCounter(player, "skill_group");
    }

    /** 在精通页面保存一次“有点数变化”的配置：供精通教学阶段计数。 */
    public static void recordMasteryConfigured(Player player) {
        Stage stage = current(player);
        if (stage == null) {
            return;
        }
        for (Objective objective : stage.objectives()) {
            if (objective instanceof Objective.Mastery mastery) {
                increment(player, stage, mastery.counterKey());
                autoComplete(player);
                return;
            }
        }
    }

    /** 通过世界地图右键路径点传送成功：供「使用世界地图传送」类阶段计数。 */
    public static void recordMapTeleport(Player player, String waypointName) {
        Stage stage = current(player);
        if (stage == null) {
            return;
        }
        for (Objective objective : stage.objectives()) {
            if (objective instanceof Objective.MapTeleport teleport
                    && teleport.target().equals(waypointName)) {
                increment(player, stage, teleport.counterKey());
                // 非创造模式：传送已经完成，立即结束 MAP 阶段并解锁「在天空城寻找贝贝」。
                // 创造模式的记录发生在 /tp 执行前，留给周期 autoComplete 在传送后处理。
                if (!player.isCreative()) {
                    autoComplete(player);
                }
                return;
            }
        }
    }

    /**
     * 兜底：玩家没有使用地图传送，而是直接到达天空城并找到贝贝时，
     * 视为已完成「出发：旭升岛轻轨」，避免卡在贝贝处拿不到 MAIN_02 的基础物资。
     */
    public static void handleSkyCityBeibeiArrival(Player player) {
        Stage stage = current(player);
        if (stage == null
                || !"main_01_depart_xusheng".equals(stage.id())
                || !status(player, stage).equals(MissionV2.Status.IN_PROGRESS)) {
            return;
        }
        recordMapTeleport(player, "天空城");
        Stage after = current(player);
        if (after != null && after.id().equals(stage.id())) {
            // 创造模式记录传送后不会自动完成，这里补一次强制完成。
            complete(player, stage, true);
        }
    }

    /** 只给当前阶段中 counterKey 匹配的目标计数（与世界目标共用同一套「只计数、不推进」规则）。 */
    private static void recordCounter(Player player, String counterKey) {
        Stage stage = current(player);
        if (stage == null) {
            return;
        }
        for (Objective objective : stage.objectives()) {
            if (counterKey.equals(objective.counterKey())) {
                increment(player, stage, counterKey);
                return;
            }
        }
    }

    private static void increment(Player player, Stage stage, String key) {
        CompoundTag progress = progress(player, stage);
        progress.putInt(key, progress.getInt(key) + 1);
    }

    // =================================================================
    // GM / 调试
    // =================================================================

    /** 直接把玩家跳到某个阶段（之前的阶段标记完成）。 */
    public static void forceSetStage(Player player, Stage stage) {
        int index = MainQuestData.indexOf(stage.id());
        for (int i = 0; i < MainQuestData.STAGES.size(); i++) {
            Stage value = MainQuestData.STAGES.get(i);
            if (i < index) {
                setStatus(player, value, MissionV2.Status.FINISHED);
            } else if (i == index) {
                setStatus(player, value, MissionV2.Status.NOT_ACCEPTED);
            } else {
                setStatus(player, value, "");
            }
        }
        root(player).putBoolean(INIT_KEY, true);
        progressRoot(player).put(stage.id(), new CompoundTag());
        syncWaypoint(player);
        MissionV2.sendDataToClient(player);
    }

    /** 强制完成当前阶段（跳过世界目标），供 GM 验收。 */
    public static boolean forceComplete(Player player) {
        Stage stage = current(player);
        if (stage == null) {
            return false;
        }
        setStatus(player, stage, MissionV2.Status.IN_PROGRESS);
        return complete(player, stage, true);
    }

    /** 清空主线进度并从第一阶段重新开始。 */
    public static void reset(Player player) {
        for (Stage stage : MainQuestData.STAGES) {
            setStatus(player, stage, "");
        }
        CompoundTag root = root(player);
        root.put(PROGRESS_KEY, new CompoundTag());
        root.putBoolean(INIT_KEY, false);
        ensureInitialized(player);
        syncWaypoint(player);
        MissionV2.sendDataToClient(player);
    }

    // =================================================================
    // 路径点
    // =================================================================

    private static void applyWaypoint(Player player, QuestWaypoint waypoint) {
        WaypointServerManager.removeWaypoint(player, MAIN_WAYPOINT_NAME);
        if (waypoint != null) {
            WaypointServerManager.addWaypoint(player, new WaypointData(MAIN_WAYPOINT_NAME,
                    waypoint.pos().x, waypoint.pos().y, waypoint.pos().z,
                    waypoint.dimension().location().toString()));
        }
        WaypointServerManager.syncToClient(player);
    }

    // =================================================================
    // 客户端展示（任务列表 / HUD）
    // =================================================================

    public static Stage clientCurrent() {
        CompoundTag data = MissionV2.clientMissionData;
        if (data == null) {
            return null;
        }
        CompoundTag status = data.getCompound(MissionV2Helper.MISSION_V2_STATUS_KEY);
        for (Stage stage : MainQuestData.STAGES) {
            String value = status.getString(stage.mission());
            if (value.equals(MissionV2.Status.NOT_ACCEPTED)
                    || value.equals(MissionV2.Status.IN_PROGRESS)) {
                return stage;
            }
        }
        return null;
    }

    private static String clientStatus(Stage stage) {
        if (MissionV2.clientMissionData == null) {
            return "";
        }
        return MissionV2.clientMissionData.getCompound(MissionV2Helper.MISSION_V2_STATUS_KEY)
                .getString(stage.mission());
    }

    private static CompoundTag clientProgress(Stage stage) {
        if (MissionV2.clientMissionData == null) {
            return new CompoundTag();
        }
        return MissionV2.clientMissionData.getCompound(DATA_KEY)
                .getCompound(PROGRESS_KEY).getCompound(stage.id());
    }

    /** HUD 标题：`「主线」 阶段名`；没有当前阶段时返回 null。 */
    public static Component clientTitle() {
        Stage stage = clientCurrent();
        if (stage == null) {
            return null;
        }
        return Te.s("「主线」", CustomStyle.styleOfSky, " ", stage.title());
    }

    /** HUD 目标行：未接取时提示找 NPC，进行中显示世界目标。 */
    public static Component clientObjective() {
        Stage stage = clientCurrent();
        if (stage == null) {
            return null;
        }
        if (clientStatus(stage).equals(MissionV2.Status.NOT_ACCEPTED)) {
            String name = NpcIds.displayNameOf(stage.npc());
            return Te.s("与 ", name == null ? stage.npc() : name, " 对话", CustomStyle.styleOfSky);
        }
        return objectiveSummary(stage, clientProgress(stage), 1);
    }

    /**
     * 客户端 HUD：当前阶段的全部目标，逐条返回。
     * 未接取时只有一条「与 NPC 对话」。
     */
    public static List<Component> clientObjectiveLines() {
        Stage stage = clientCurrent();
        if (stage == null) {
            return List.of();
        }
        if (clientStatus(stage).equals(MissionV2.Status.NOT_ACCEPTED)) {
            String name = NpcIds.displayNameOf(stage.npc());
            return List.of(Te.s("与 ", name == null ? stage.npc() : name, " 对话", CustomStyle.styleOfSky));
        }
        CompoundTag progress = clientProgress(stage);
        List<Component> lines = new ArrayList<>();
        for (Objective objective : stage.objectives()) {
            lines.add(objective.text(progress));
        }
        // 目标已完成但阶段还未交付时，在目标下方提示交付地点。
        if (stage.kind() == Kind.OBJECTIVE
                && clientStatus(stage).equals(MissionV2.Status.IN_PROGRESS)
                && clientReady(stage)) {
            Component reportPlace = stage.tips();
            if (reportPlace != null) {
                lines.add(Te.s("前往 ", reportPlace, " 交付", CustomStyle.styleOfSky));
            }
        }
        return lines;
    }

    /** 客户端判断当前阶段目标是否全部完成；仅用于 HUD 的交付提示。 */
    private static boolean clientReady(Stage stage) {
        net.minecraft.client.player.LocalPlayer player =
                net.minecraft.client.Minecraft.getInstance().player;
        if (player == null) {
            return false;
        }
        CompoundTag progress = clientProgress(stage);
        for (Objective objective : stage.objectives()) {
            if (!objectiveDone(player, objective, progress)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 客户端战斗 HUD 保持显示用：当前进行中的主线阶段里，要求击杀数量 &gt; 1 的目标怪物名。
     * 数量为 1 的击杀目标不参与（避免与普通战斗 HUD 冲突）。
     */
    public static List<String> clientMultiKillTargets() {
        Stage stage = clientCurrent();
        if (stage == null || !clientStatus(stage).equals(MissionV2.Status.IN_PROGRESS)) {
            return List.of();
        }
        List<String> targets = new ArrayList<>();
        for (Objective objective : stage.objectives()) {
            if (objective instanceof Objective.Kill kill && kill.count() > 1) {
                targets.add(kill.mob());
            }
        }
        return targets;
    }

    /** 把阶段目标拼成一行（击杀类带进度）。 */
    public static Component objectiveText(Stage stage, CompoundTag stageProgress) {
        List<Component> parts = new ArrayList<>();
        for (Objective objective : stage.objectives()) {
            parts.add(objective.text(stageProgress));
        }
        return join(parts);
    }

    /**
     * 精简目标文本：只显示前 {@code max} 项，其余用「等 N 项」概括。
     * 用于任务列表提示与迷你 HUD，避免多目标阶段把界面撑爆；完整目标在悬停详情中展示。
     */
    public static Component objectiveSummary(Stage stage, CompoundTag stageProgress, int max) {
        List<Component> parts = new ArrayList<>();
        for (Objective objective : stage.objectives()) {
            parts.add(objective.text(stageProgress));
        }
        if (parts.size() <= max) {
            return join(parts);
        }
        MutableComponent result = join(parts.subList(0, Math.max(1, max)));
        result.append(Te.s(" 等 ", parts.size(), " 项", ChatFormatting.GRAY));
        return result;
    }

    private static MutableComponent join(List<Component> parts) {
        MutableComponent result = Component.empty();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) {
                result.append(Te.s(" · ", ChatFormatting.GRAY));
            }
            result.append(parts.get(i));
        }
        return result;
    }

    /** 完整目标列表（每项一行），用于任务详情悬停。 */
    public static Component objectiveLines(Stage stage, CompoundTag stageProgress) {
        MutableComponent result = Component.empty();
        List<Objective> objectives = stage.objectives();
        for (int i = 0; i < objectives.size(); i++) {
            if (i > 0) {
                result.append("\n");
            }
            result.append(objectives.get(i).text(stageProgress));
        }
        return result;
    }

    /** 服务端用：读取玩家当前进度并拼接目标文本。 */
    public static Component objectiveText(Player player, Stage stage) {
        return objectiveText(stage, progress(player, stage));
    }

    // =================================================================
    // MissionV2 委托
    // =================================================================

    public static MissionV2.PlayerCondition allow(Stage stage) {
        // 主线只能通过对话接取，任务列表不提供接取入口
        return player -> false;
    }

    public static MissionV2.PlayerCondition condition(Stage stage) {
        return player -> ready(player, stage);
    }

    public static MissionV2.PlayerAction submit(Stage stage) {
        // 主线只能通过对话交付
        return player -> {
        };
    }

    public static List<Component> rewardDescription(Stage stage) {
        return List.of();
    }

    public static MissionV2.ClientComponentOperation tipsOperation(Stage stage) {
        return (mission, data) -> {
            CompoundTag stageProgress = data.getCompound(DATA_KEY)
                    .getCompound(PROGRESS_KEY).getCompound(stage.id());
            String status = data.getCompound(MissionV2Helper.MISSION_V2_STATUS_KEY)
                    .getString(stage.mission());
            if (status.equals(MissionV2.Status.NOT_ACCEPTED)) {
                String name = NpcIds.displayNameOf(stage.npc());
                return Te.s("与 ", name == null ? stage.npc() : name, " 对话",
                        CustomStyle.styleOfSky);
            }
            return objectiveSummary(stage, stageProgress, 1);
        };
    }

    public static MissionV2.ClientComponentOperation detailOperation(Stage stage) {
        return (mission, data) -> {
            CompoundTag stageProgress = data.getCompound(DATA_KEY)
                    .getCompound(PROGRESS_KEY).getCompound(stage.id());
            String status = data.getCompound(MissionV2Helper.MISSION_V2_STATUS_KEY)
                    .getString(stage.mission());
            String giver = NpcIds.displayNameOf(stage.npc());
            String report = NpcIds.displayNameOf(stage.effectiveReportNpc());
            List<Component> lines = new ArrayList<>();
            lines.add(stage.title());
            if (status.equals(MissionV2.Status.NOT_ACCEPTED)) {
                lines.add(Te.s("与 ", giver == null ? stage.npc() : giver,
                        " 对话以接取", CustomStyle.styleOfSky));
            } else {
                lines.add(objectiveLines(stage, stageProgress));
            }
            lines.add(Te.s("完成后与 ", report == null ? stage.effectiveReportNpc() : report,
                    " 对话交付", CustomStyle.styleOfFlexible));
            MutableComponent result = Component.empty();
            for (int i = 0; i < lines.size(); i++) {
                if (i > 0) {
                    result.append("\n");
                }
                result.append(lines.get(i));
            }
            return result;
        };
    }
}
