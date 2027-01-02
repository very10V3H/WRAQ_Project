/** AI-Generated, 2026-07-12 */
package fun.wraq.process.system.tp;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fun.wraq.common.Compute;
import fun.wraq.events.mob.instance.NoTeamInstanceModule;
import fun.wraq.events.mob.instance.instances.element.PlainInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.networking.ModNetworking;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.series.overworld.chapter7.star.StarBottle;
import fun.wraq.process.system.tp.networking.MapArrivalS2CPacket;
import fun.wraq.process.func.guide.Guide;
import fun.wraq.process.system.missions.mainline.MainQuestHelper;
import fun.wraq.process.system.tp.networking.WaypointTeleportS2CPacket;
import fun.wraq.process.system.wayPoints.MyWayPoint;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.events.spring2024.FireworkGun;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.*;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Mod.EventBusSubscriber
public class WaypointTeleportHandler {

    /** 传送锚点信息 */
    public record WaypointInfo(Vec3 pos, Style style) {}

    /**
     * 允许传送的目的地列表（名称 → 信息）：直接由 {@link MyWayPoint} 归档的路径点生成。
     * <p>
     * 这样一来，世界地图上能看到的本 mod 路径点（村落 + 潮汐城一带）都能右键传送，
     * 以后在 {@code MyWayPoint} 里增删路径点也不需要再改这里。
     * 目前只收录主世界的列表 —— 传送统一落在主世界。
     */
    public static final Map<String, WaypointInfo> ALLOWED_WAYPOINTS = new LinkedHashMap<>();

    static {
        addAllowedWaypoints(MyWayPoint.overworldPointList);
        addAllowedWaypoints(MyWayPoint.VillageWayPoint.getAllVillageWayPoints());
    }

    private static void addAllowedWaypoints(List<MyWayPoint> points) {
        for (MyWayPoint point : points) {
            ALLOWED_WAYPOINTS.put(point.name, new WaypointInfo(point.pos,
                    point.style != null ? point.style : Style.EMPTY.withColor(0xFFD700)));
        }
    }

    /** 获取指定锚点的颜色值（用于网络包序列化） */
    public static int getWaypointColor(String name) {
        WaypointInfo info = ALLOWED_WAYPOINTS.get(name);
        if (info != null && info.style().getColor() != null) {
            return info.style().getColor().getValue();
        }
        return 0xFFD700;
    }

    /** 获取指定锚点的 Style */
    public static Style getWaypointStyle(String name) {
        WaypointInfo info = ALLOWED_WAYPOINTS.get(name);
        return info != null ? info.style() : Style.EMPTY.withColor(0xFFD700);
    }

    /** 坐标匹配容差 (方块半径) */
    private static final double MATCH_TOLERANCE = 3.0;

    /**
     * 非注册点的吸附半径（格）。
     * <p>
     * Xaero 世界地图上右键路径点「Teleport」时，客户端传出的坐标来自图标/点击位置，
     * 与注册点坐标天然存在几格偏差；50 格足以覆盖路径点图标、入口附近的正常点选误差，
     * 又不会把明显属于另一处地点的点击「张冠李戴」地吸到相隔很远的注册点上。
     * 超过该半径的点仍然拒绝传送。
     */
    private static final double SNAP_RANGE = 50.0;

    /** 解锁交互范围 */
    private static final double UNLOCK_RANGE = 4.0;

    /** 匹配 /tp @s <x> <y> <z> 格式 */
    private static final Pattern TP_SELF_COORDS_PATTERN =
            Pattern.compile("^/?tp @s (-?\\d+(?:\\.\\d+)?) (-?\\d+(?:\\.\\d+)?) (-?\\d+(?:\\.\\d+)?)$");

    // =================================================================
    //  待传送队列：冷却时记录目标，冷却结束后自动传送
    // =================================================================

    /** 玩家名 → {目标坐标, 锚点名} */
    private static final Map<String, PendingTeleport> pendingTeleports = new HashMap<>();

    public static Vec3 resolveDeathDestination(ServerPlayer player, Vec3 origin, Vec3 fallback) {
        // 阵亡后取消排队中的地图传送，避免冷却结束时再次传走。
        pendingTeleports.remove(player.getName().getString());
        Set<BlockPos> excluded = new HashSet<>();
        excluded.add(BlockPos.containing(PlainInstance.WAYPOINT_POS));
        for (var boss : NoTeamInstanceModule.getMap().getOrDefault(Level.OVERWORLD, List.of())) {
            excluded.add(BlockPos.containing(boss.pos));
        }
        return ALLOWED_WAYPOINTS.entrySet().stream()
                .filter(entry -> isWaypointUnlocked(player, entry.getKey()))
                .map(entry -> entry.getValue().pos())
                .filter(pos -> !excluded.contains(BlockPos.containing(pos)))
                .min(Comparator.comparingDouble(origin::distanceToSqr))
                .orElse(fallback);
    }

    private record PendingTeleport(Vec3 pos, String name, ResourceKey<Level> bossDimension) {}

    public static void requestBoss(ServerPlayer player, ResourceLocation dimension, BlockPos marker) {
        // 客户端只指定星标，实际维度、落点和朝向均取自服务器领主注册表。
        for (var entry : NoTeamInstanceModule.getMap().entrySet()) {
            if (!entry.getKey().location().equals(dimension)) continue;
            for (var boss : entry.getValue()) {
                if (!BlockPos.containing(boss.pos).equals(marker)) continue;
                var request = new PendingTeleport(boss.pos, boss.name.getString(), entry.getKey());
                String key = player.getName().getString();
                if (GateWay.playerTPCooldownMap.getOrDefault(key, 0) > Tick.get()) {
                    pendingTeleports.put(key, request);
                    player.sendSystemMessage(Component.literal("冷却结束后将自动传送至 " + request.name()));
                } else {
                    pendingTeleports.remove(key);
                    teleportBoss(player, request);
                }
                return;
            }
        }
    }

    // 兼容旧版普莱尼独立锚点和地图的 /tp @s 坐标入口。
    private static boolean tryBossMarker(ServerPlayer player, Vec3 target) {
        if (player.level().dimension().equals(Level.OVERWORLD)
                && BlockPos.containing(target).equals(BlockPos.containing(PlainInstance.WAYPOINT_POS))) {
            requestBoss(player, Level.OVERWORLD.location(), BlockPos.containing(PlainInstance.POS));
            return true;
        }
        // /tp @s 可能携带地表高度或 32767（地图高度未知），只在当前维度做水平吸附。
        // 跨维度星标使用 BossTeleportRequest，仍兼容精确的旧坐标。
        BlockPos clicked = BlockPos.containing(target);
        BlockPos nearest = null;
        double best = 12 * 12;
        for (var entry : NoTeamInstanceModule.getMap().entrySet()) {
            for (var boss : entry.getValue()) {
                BlockPos marker = BlockPos.containing(boss.pos);
                if (marker.equals(clicked)) {
                    requestBoss(player, entry.getKey().location(), marker);
                    return true;
                }
                if (!entry.getKey().equals(player.level().dimension())) continue;
                double dx = (double) clicked.getX() - marker.getX();
                double dz = (double) clicked.getZ() - marker.getZ();
                double distance = dx * dx + dz * dz;
                if (distance <= best) {
                    best = distance;
                    nearest = marker;
                }
            }
        }
        if (nearest == null || matchWaypointName(target) != null) return false;
        requestBoss(player, player.level().dimension().location(), nearest);
        return true;
    }

    private static void teleportBoss(ServerPlayer player, PendingTeleport request) {
        ServerLevel level = player.server.getLevel(request.bossDimension());
        if (level == null) return;
        Vec3 spawn = request.pos();
        Vec3 landing = spawn.add(0, 0, 8);
        var arrival = arrivalInfo(player, request.name());
        float pitch = (float) Math.toDegrees(Math.atan2(landing.y + player.getEyeHeight() - spawn.y, landing.z - spawn.z));
        player.teleportTo(level, landing.x, landing.y, landing.z, 180F, pitch);
        if (player.level() != level || player.position().distanceToSqr(landing) >= 1) return;
        GateWay.playerTPCooldownMap.put(player.getName().getString(), Tick.get() + 60);
        notifyArrival(player, arrival);
        MainQuestHelper.recordMapTeleport(player, request.name());
        player.sendSystemMessage(Component.literal("已传送至 " + request.name() + " 南侧").withStyle(ChatFormatting.GREEN));
    }


    @SubscribeEvent
    public static void onServerTick(net.minecraftforge.event.TickEvent.ServerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;

        // A new hit can occur before the pre-teleport combat flag ever turns false.
        carriedCombat.entrySet().removeIf(entry -> {
            ServerPlayer player = entry.getKey();
            if (player.isRemoved() || !Damage.playerIsInBattle(player)) return true;
            if (Objects.equals(entry.getValue(), StarBottle.playerLastBattleTick.get(player))) return false;
            ModNetworking.sendToClient(new MapArrivalS2CPacket(false, false, true), player);
            return true;
        });

        Iterator<Map.Entry<String, PendingTeleport>> it = pendingTeleports.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, PendingTeleport> entry = it.next();
            String pName = entry.getKey();
            PendingTeleport pending = entry.getValue();

            int tick = Tick.get();
            int cooldownEnd = GateWay.playerTPCooldownMap.getOrDefault(pName, 0);
            if (tick >= cooldownEnd) {
                ServerPlayer player = Tick.server.getPlayerList().getPlayerByName(pName);
                if (player != null && player.isAlive()) {
                    if (pending.bossDimension() != null) {
                        it.remove();
                        teleportBoss(player, pending);
                        continue;
                    }
                    Vec3 target = pending.pos();
                    teleportToWaypoint(player, target, pending.name());
                    // 冷却结束后补传：同样计入主线「使用世界地图传送」
                    MainQuestHelper.recordMapTeleport(player, pending.name());
                    Compute.sendFormatMSG(player,
                            Component.literal("传送").withStyle(CustomStyle.styleOfEnd),
                            Te.s("冷却结束，已自动传送至 - ", pending.name(), CustomStyle.styleOfWorld));
                    // 引导系统：使用地图传送至潮汐城中央广场
                    if ("潮汐城中央广场".equals(pending.name())) {
                        Guide.trigV2(player, Guide.StageV2.MAP_TELEPORT_TIDE_CENTER);
                    }
                }
                it.remove();
            }
        }
    }


    // =================================================================
    //  玩家 persistentData 存储 key
    // =================================================================

    private static final String WAYPOINT_TP_DATA_KEY = "WaypointTPData";

    /**
     * 获取玩家传送锚点数据所在的 CompoundTag
     */
    private static CompoundTag getWaypointData(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(WAYPOINT_TP_DATA_KEY)) {
            data.put(WAYPOINT_TP_DATA_KEY, new CompoundTag());
        }
        return data.getCompound(WAYPOINT_TP_DATA_KEY);
    }

    /**
     * 判断玩家是否可以使用指定锚点传送。
     * <p>
     * 目前 {@link #ALLOWED_WAYPOINTS} 里的路径点都允许直接传送（不需要到现场右键解锁）；
     * 仍会读取玩家的解锁记录，方便以后给个别锚点重新加回解锁限制。
     */
    public static boolean isWaypointUnlocked(Player player, String waypointName) {
        return ALLOWED_WAYPOINTS.containsKey(waypointName)
                || getWaypointData(player).getBoolean(waypointName);
    }

    /**
     * 设置锚点解锁状态
     */
    private static void setWaypointUnlocked(Player player, String waypointName) {
        getWaypointData(player).putBoolean(waypointName, true);
    }

    /**
     * 获取所有锚点的数据数组（用于 S2C 同步）
     */
    private static String[] getAllWaypointNames() {
        return ALLOWED_WAYPOINTS.keySet().toArray(new String[0]);
    }

    private static int[] getAllWaypointColors() {
        String[] names = getAllWaypointNames();
        int[] colors = new int[names.length];
        for (int i = 0; i < names.length; i++) {
            colors[i] = getWaypointColor(names[i]);
        }
        return colors;
    }

    private static boolean[] getUnlockedStatusArray(Player player) {
        String[] names = getAllWaypointNames();
        boolean[] status = new boolean[names.length];
        for (int i = 0; i < names.length; i++) {
            status[i] = isWaypointUnlocked(player, names[i]);
        }
        return status;
    }

    /**
     * 向客户端同步所有锚点的解锁状态与颜色
     */
    private static void syncAllToClient(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            ModNetworking.sendToClient(
                    new WaypointTeleportS2CPacket(
                            getAllWaypointNames(),
                            getUnlockedStatusArray(player),
                            getAllWaypointColors()),
                    serverPlayer);
        }
    }

    // =================================================================
    //  玩家登录时同步锚点状态
    // =================================================================

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            syncAllToClient(serverPlayer);
        }
    }

    // =================================================================
    //  右键解锁锚点 (监听所有右键方式：物品/空点/方块)
    // =================================================================

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        tryUnlockWaypoint(event);
    }

    @SubscribeEvent
    public static void onRightClickEmpty(PlayerInteractEvent.RightClickEmpty event) {
        tryUnlockWaypoint(event);
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        tryUnlockWaypoint(event);
    }

    private static void tryUnlockWaypoint(PlayerInteractEvent event) {
        if (event.getSide().isClient()) return;
        if (event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer serverPlayer)) return;

        // 检查是否在任意锚点附近且可解锁
        for (Map.Entry<String, WaypointInfo> entry : ALLOWED_WAYPOINTS.entrySet()) {
            String name = entry.getKey();
            Vec3 wpPos = entry.getValue().pos();
            double dist = player.position().distanceTo(wpPos);

            if (dist < UNLOCK_RANGE && !isWaypointUnlocked(player, name)) {
                // 解锁
                setWaypointUnlocked(player, name);

                // 全量同步客户端状态 (避免单点更新覆盖其他条目)
                syncAllToClient(serverPlayer);

                // 播放烟花特效
                FireworkGun.summonFireWork(player.level(), wpPos);
                // 额外在附近随机位置放几个烟花
                Random random = new Random();
                for (int i = 0; i < 3; i++) {
                    Vec3 offset = new Vec3(
                            (random.nextDouble() - 0.5) * 3,
                            0.5,
                            (random.nextDouble() - 0.5) * 3);
                    FireworkGun.summonFireWork(player.level(), wpPos.add(offset));
                }

                Compute.sendFormatMSG(player,
                        Te.s("传送锚点", CustomStyle.styleOfEnd),
                        Te.s("已解锁传送锚点 - ", name, CustomStyle.styleOfWorld,
                                "。按\"M\"打开地图右键路径点进行传送"));

                // 引导系统触发
                if ("潮汐城中央广场".equals(name)) {
                    Guide.trigV2(serverPlayer, Guide.StageV2.UNLOCK_TIDE_CENTER);
                } else if ("潮汐城东北门".equals(name)) {
                    Guide.trigV2(serverPlayer, Guide.StageV2.UNLOCK_TIDE_NORTHEAST);
                } else if ("项潮林".equals(name)) {
                    Guide.trigV2(serverPlayer, Guide.StageV2.UNLOCK_XIANGCHAOLIN);
                } else if ("苍岩隘口".equals(name)) {
                    Guide.trigV2(serverPlayer, Guide.StageV2.UNLOCK_CANGYAN_PASS);
                }

                event.setCanceled(true);
                return;
            }
        }
    }


    // =================================================================
    //  1. 反射移除 /tp 的 OP 要求
    // =================================================================

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        // 通过 getChild 返回的运行时类型找到 /tp 节点，避免直接引用 com.mojang.brigadier.CommandNode
        var tpNode = event.getDispatcher().getRoot().getChild("tp");
        if (tpNode == null) return;

        try {
            // 从实际节点的类层次向上遍历，找到 "requirement" 字段
            // (Brigadier 1.0.18 中 CommandNode.requirement 是 private final Predicate<S>)
            Class<?> clazz = tpNode.getClass();
            Field reqField = null;
            while (clazz != null && reqField == null) {
                try {
                    reqField = clazz.getDeclaredField("requirement");
                } catch (NoSuchFieldException e) {
                    clazz = clazz.getSuperclass();
                }
            }
            if (reqField == null) throw new NoSuchFieldException("requirement");

            reqField.setAccessible(true);

            // 去掉 final 修饰符 (JDK 17+ 需要)
            try {
                Field modifiersField = Field.class.getDeclaredField("modifiers");
                modifiersField.setAccessible(true);
                modifiersField.setInt(reqField, reqField.getModifiers() & ~Modifier.FINAL);
            } catch (Exception ignored) {
            }

            // 设为允许所有玩家 (原为 requires -> hasPermission(2))
            reqField.set(tpNode, (Predicate<CommandSourceStack>) s -> true);
        } catch (Exception e) {
            // 反射失败时记录但不阻塞启动
            System.out.println("[VMD] 无法修改 /tp 权限 (非OP玩家将无法使用路径点传送): " + e.getMessage());
        }

        // 同时注册 /vmd_waypoint_tp 作为备用命令
        event.getDispatcher().register(
                Commands.literal("vmd_waypoint_tp")
                        .then(Commands.argument("x", DoubleArgumentType.doubleArg())
                                .then(Commands.argument("y", DoubleArgumentType.doubleArg())
                                        .then(Commands.argument("z", DoubleArgumentType.doubleArg())
                                                .executes(WaypointTeleportCommandHandler.INSTANCE)))));
    }

    // =================================================================
    //  2. CommandEvent 拦截 /tp → 校验坐标 + 解锁状态 + 冷却
    // =================================================================

    @SubscribeEvent
    public static void onCommand(CommandEvent event) {
        CommandSourceStack source = event.getParseResults().getContext().getSource();
        if (!(source.getEntity() instanceof ServerPlayer player)) return;

        // 只拦截 /tp 命令
        // (getNodes() 返回 Collection，需要用 iterator 而非 get(0))
        var nodesIter = event.getParseResults().getContext().getNodes().iterator();
        if (!nodesIter.hasNext()) return;
        String cmdName = nodesIter.next().getNode().getName();
        if (!"tp".equals(cmdName)) return;

        String fullInput = event.getParseResults().getReader().getString();
        Matcher matcher = TP_SELF_COORDS_PATTERN.matcher(fullInput.trim());
        if (matcher.matches() && tryBossMarker(player, new Vec3(Double.parseDouble(matcher.group(1)),
                Double.parseDouble(matcher.group(2)), Double.parseDouble(matcher.group(3))))) {
            event.setCanceled(true);
            return;
        }
        if (player.isCreative()) {
            // 创造模式直接放行，但世界地图右键传送（/tp @s 锚点坐标）仍要记录主线进度，方便测试
            recordCreativeTeleport(event, player);
            return;
        }

        // 非 OP 玩家 → 拒绝执行，改为 VMD 的受控传送流
        event.setCanceled(true);

        if (!matcher.matches()) {
            source.sendFailure(Component.literal("你没有权限使用此命令").withStyle(ChatFormatting.RED));
            return;
        }

        double x = Double.parseDouble(matcher.group(1));
        double y = Double.parseDouble(matcher.group(2));
        double z = Double.parseDouble(matcher.group(3));

        // 检查是否在允许的路径点列表中（精确命中优先，否则吸附到 SNAP_RANGE 内最近的注册点）
        Vec3 target = new Vec3(x, y, z);
        Map.Entry<String, WaypointInfo> resolved = resolveTeleportTarget(target);

        if (resolved == null) {
            Compute.sendFormatMSG(player,
                    Component.literal("传送").withStyle(CustomStyle.styleOfEnd),
                    Component.literal("此路径点不可传送").withStyle(ChatFormatting.RED));
            return;
        }

        String matchedName = resolved.getKey();
        // 传送坐标一律用注册点坐标：解锁判定、主线记录、引导触发都只认注册点，
        // 若沿用点击的原始坐标，玩家会落在注册点附近没有任何解锁判定的「野点」上，
        // 相当于绕过锚点体系凭空多出一个可传送位置。
        Vec3 destination = resolved.getValue().pos();
        double snapDistance = destination.distanceTo(target);
        boolean exactHit = snapDistance < MATCH_TOLERANCE;

        // 检查锚点是否已解锁
        if (!isWaypointUnlocked(player, matchedName)) {
            Compute.sendFormatMSG(player,
                    Component.literal("传送").withStyle(CustomStyle.styleOfEnd),
                    Te.s("传送锚点 - ", matchedName, CustomStyle.styleOfWorld,
                            " 尚未解锁！请前往该位置右键以解锁"));
            return;
        }

        // 冷却检查 (复用 GateWay 的冷却 Map)
        String pName = player.getName().getString();
        int tick = Tick.get();
        int cooldownEnd = GateWay.playerTPCooldownMap.getOrDefault(pName, 0);
        if (tick < cooldownEnd) {
            // 记录待传送目标，冷却结束后自动传送（存注册点坐标，补传才不会落回点击的原始坐标）
            pendingTeleports.put(pName, new PendingTeleport(destination, matchedName, null));
            Compute.sendFormatMSG(player,
                    Component.literal("传送").withStyle(CustomStyle.styleOfEnd),
                    Te.s("传送冷却中，剩余 ", String.valueOf((cooldownEnd - tick) / 20 + 1), " 秒",
                            CustomStyle.styleOfFlexible, "。冷却结束后将自动传送至 ",
                            matchedName, CustomStyle.styleOfWorld));
            return;
        }

        // 执行传送（始终使用注册点坐标，而不是点击的 x/y/z）
        teleportToWaypoint(player, destination, matchedName);
        // 主线：使用世界地图传送（独立任务）
        MainQuestHelper.recordMapTeleport(player, matchedName);

        // 引导系统：使用地图传送至潮汐城中央广场
        if ("潮汐城中央广场".equals(matchedName)) {
            Guide.trigV2(player, Guide.StageV2.MAP_TELEPORT_TIDE_CENTER);
        }

        // 清除待传送记录（主动传送后不再需要）
        pendingTeleports.remove(pName);

        // 设置传送冷却 (3秒冷却，与 GateWay 的 60 tick 一致)
        GateWay.playerTPCooldownMap.put(pName, tick + 60);

        Compute.sendFormatMSG(player,
                Component.literal("传送").withStyle(CustomStyle.styleOfEnd),
                exactHit
                        ? Component.literal("已传送至目标路径点").withStyle(ChatFormatting.GREEN)
                        : Component.literal("已传送至最近的已注册路径点「" + matchedName
                                + "」（距所选位置 " + Math.round(snapDistance) + " 格）")
                                .withStyle(ChatFormatting.GREEN));
    }

    // =================================================================
    //  3. 备用命令处理器 (/vmd_waypoint_tp <x> <y> <z>)
    //     当反射失效时可手动调用
    // =================================================================

    public static class WaypointTeleportCommandHandler implements Command<CommandSourceStack> {
        public static final WaypointTeleportCommandHandler INSTANCE = new WaypointTeleportCommandHandler();

        @Override
        public int run(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
            ServerPlayer player = context.getSource().getPlayerOrException();
            double x = DoubleArgumentType.getDouble(context, "x");
            double y = DoubleArgumentType.getDouble(context, "y");
            double z = DoubleArgumentType.getDouble(context, "z");

            Vec3 target = new Vec3(x, y, z);
            if (tryBossMarker(player, target)) return 1;
            Map.Entry<String, WaypointInfo> resolved = resolveTeleportTarget(target);

            if (resolved == null) {
                Compute.sendFormatMSG(player,
                        Component.literal("传送").withStyle(CustomStyle.styleOfEnd),
                        Component.literal("此路径点不可传送").withStyle(ChatFormatting.RED));
                return 0;
            }

            String matchedName = resolved.getKey();
            // 同 onCommand：坐标取注册点坐标，避免落到没有解锁判定的野点
            Vec3 destination = resolved.getValue().pos();
            double snapDistance = destination.distanceTo(target);
            boolean exactHit = snapDistance < MATCH_TOLERANCE;

            if (!isWaypointUnlocked(player, matchedName)) {
                Compute.sendFormatMSG(player,
                        Component.literal("传送").withStyle(CustomStyle.styleOfEnd),
                        Te.s("传送锚点 - ", matchedName, CustomStyle.styleOfWorld,
                                " 尚未解锁！请前往该位置右键以解锁"));
                return 0;
            }

            teleportToWaypoint(player, destination, matchedName);
            MainQuestHelper.recordMapTeleport(player, matchedName);
            Compute.sendFormatMSG(player,
                    Component.literal("传送").withStyle(CustomStyle.styleOfEnd),
                    exactHit
                            ? Component.literal("已传送至目标路径点").withStyle(ChatFormatting.GREEN)
                            : Component.literal("已传送至最近的已注册路径点「" + matchedName
                                    + "」（距所选位置 " + Math.round(snapDistance) + " 格）")
                                    .withStyle(ChatFormatting.GREEN));
            return 1;
        }
    }

    /**
     * 解析一次传送请求对应的注册点。
     * <p>
     * 精确命中（距离 &lt; {@link #MATCH_TOLERANCE}）优先；否则在 {@link #SNAP_RANGE} 内
     * 找距离最近的注册点；都没有返回 {@code null}。
     * 返回条目的 {@link WaypointInfo#pos()} 才是真正应该传送到的坐标。
     */
    private static Map.Entry<String, WaypointInfo> resolveTeleportTarget(Vec3 target) {
        Map.Entry<String, WaypointInfo> nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (Map.Entry<String, WaypointInfo> entry : ALLOWED_WAYPOINTS.entrySet()) {
            double distance = entry.getValue().pos().distanceTo(target);
            // 精确命中优先：只要落在容差内就直接返回，不参与后面的吸附比较
            if (distance < MATCH_TOLERANCE) {
                return entry;
            }
            // 非注册点：在吸附半径内取最近的一个
            if (distance <= SNAP_RANGE && distance < nearestDistance) {
                nearest = entry;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    private static final Map<ServerPlayer, Integer> carriedCombat = new WeakHashMap<>();

    private static void notifyArrival(ServerPlayer player, MapArrivalS2CPacket arrival) {
        if (arrival.wasFighting()) carriedCombat.put(player, StarBottle.playerLastBattleTick.get(player));
        else carriedCombat.remove(player);
        ModNetworking.sendToClient(arrival, player);
    }

    private static String regionOf(String waypoint) {
        if (waypoint.endsWith("轻轨站") || waypoint.endsWith("地铁站")) {
            return waypoint.substring(0, waypoint.length() - 3);
        }
        return switch (waypoint) {
            case "潮汐城中央广场", "潮汐城东北门" -> "潮汐城";
            default -> waypoint;
        };
    }

    private static MapArrivalS2CPacket arrivalInfo(ServerPlayer player, String destination) {
        // Use the nearest local waypoint, not the music genre shared by different villages.
        double nearest = 150 * 150;
        String origin = "";
        if (player.level().dimension().equals(Level.OVERWORLD)) {
            for (var entry : ALLOWED_WAYPOINTS.entrySet()) {
                double distance = player.position().distanceToSqr(entry.getValue().pos());
                if (distance < nearest) {
                    nearest = distance;
                    origin = regionOf(entry.getKey());
                }
            }
        }
        return new MapArrivalS2CPacket(!origin.equals(regionOf(destination)), Damage.playerIsInBattle(player), false);
    }

    private static void teleportToWaypoint(ServerPlayer player, Vec3 target, String name) {
        var arrival = arrivalInfo(player, name);
        player.teleportTo(player.server.getLevel(Level.OVERWORLD),
                target.x, target.y, target.z, player.getYRot(), player.getXRot());
        if (player.level().dimension().equals(Level.OVERWORLD) && player.position().distanceToSqr(target) < 1) {
            notifyArrival(player, arrival);
        }
    }

    /** 按坐标精确匹配锚点名（仅创造模式记录主线进度使用）；不在白名单内返回 null。 */
    private static String matchWaypointName(Vec3 target) {
        for (Map.Entry<String, WaypointInfo> entry : ALLOWED_WAYPOINTS.entrySet()) {
            if (entry.getValue().pos().distanceTo(target) < MATCH_TOLERANCE) {
                return entry.getKey();
            }
        }
        return null;
    }

    /**
     * 创造模式玩家不会被拦截（走原版 /tp），但如果是世界地图右键路径点产生的
     * {@code /tp @s x y z}，仍然记录一次主线「使用世界地图传送」进度。
     */
    private static void recordCreativeTeleport(CommandEvent event, ServerPlayer player) {
        String fullInput = event.getParseResults().getReader().getString();
        Matcher matcher = TP_SELF_COORDS_PATTERN.matcher(fullInput.trim());
        if (!matcher.matches()) return;
        Vec3 target = new Vec3(Double.parseDouble(matcher.group(1)),
                Double.parseDouble(matcher.group(2)),
                Double.parseDouble(matcher.group(3)));
        String matchedName = matchWaypointName(target);
        if (matchedName != null) {
            var arrival = arrivalInfo(player, matchedName);
            // Vanilla executes the creative command after this event.
            player.server.tell(new net.minecraft.server.TickTask(player.server.getTickCount(), () -> {
                if (!player.isRemoved() && player.position().distanceToSqr(target) < 1) {
                    notifyArrival(player, arrival);
                }
            }));
            MainQuestHelper.recordMapTeleport(player, matchedName);
        }
    }
}
