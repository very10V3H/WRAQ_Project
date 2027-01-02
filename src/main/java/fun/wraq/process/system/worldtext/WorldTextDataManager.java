/** AI-Generated, 2026-07-19 */
package fun.wraq.process.system.worldtext;

import fun.wraq.networking.ModNetworking;
import fun.wraq.process.system.worldtext.networking.WorldTextS2CPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 服务端世界文字数据管理器。
 * 由 {@code Compute.summonArmorStand} / {@code Compute.removeNearArmorStand} 驱动，
 * 记录当前所有应显示的世界文字条目（位置 + 文本），
 * 并在每个 ServerTick 中将有变更的维度同步给该维度内的所有玩家。
 */
public class WorldTextDataManager {

    public record Entry(Vec3 pos, Component text) {
    }

    private static final Map<ResourceKey<Level>, List<Entry>> ENTRIES = new HashMap<>();
    private static final Set<ResourceKey<Level>> DIRTY = ConcurrentHashMap.newKeySet();

    public static void addEntry(ServerLevel level, Vec3 pos, Component text) {
        ResourceKey<Level> dim = level.dimension();
        List<Entry> list = ENTRIES.computeIfAbsent(dim, k -> new ArrayList<>());
        int existingIdx = -1;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).pos().equals(pos)) {
                existingIdx = i;
                break;
            }
        }
        if (existingIdx >= 0) {
            list.set(existingIdx, new Entry(pos, text));
        } else {
            list.add(new Entry(pos, text));
        }
        DIRTY.add(dim);
    }

    public static void removeEntriesAt(ServerLevel level, Set<Vec3> positions) {
        List<Entry> entries = ENTRIES.get(level.dimension());
        if (entries != null && entries.removeIf(entry -> positions.contains(entry.pos()))) {
            DIRTY.add(level.dimension());
        }
    }

    public static void removeEntriesInRadius(ServerLevel level, Vec3 pos, double radius) {
        ResourceKey<Level> dim = level.dimension();
        List<Entry> list = ENTRIES.get(dim);
        if (list == null || list.isEmpty()) return;
        double radiusSq = radius * radius;
        list.removeIf(entry -> entry.pos().distanceToSqr(pos) < radiusSq);
        DIRTY.add(dim);
    }

    /**
     * 每个 ServerTick 调用一次，将脏维度的条目快照同步给该维度所有在线玩家。
     */
    public static void tick(MinecraftServer server) {
        if (DIRTY.isEmpty()) return;
        List<ServerPlayer> allPlayers = server.getPlayerList().getPlayers();

        for (ResourceKey<Level> dim : Set.copyOf(DIRTY)) {
            DIRTY.remove(dim);

            List<Entry> entries = ENTRIES.get(dim);
            // 空快照也必须发送：客户端只有收到空列表才会清除该维度的缓存，
            // 若跳过，最后一条文字被删除后仍会永久残留在客户端。
            List<Entry> snapshot = entries == null || entries.isEmpty()
                    ? List.of() : List.copyOf(entries);
            if (snapshot.isEmpty()) {
                // 空快照已发出，同时回收该维度的空条目，避免服务端列表泄漏。
                ENTRIES.remove(dim);
            }

            // 仅发送给处于该维度的玩家
            WorldTextS2CPacket packet = new WorldTextS2CPacket(dim, snapshot);
            for (ServerPlayer player : allPlayers) {
                if (player.level().dimension().equals(dim)) {
                    ModNetworking.sendToClient(packet, player);
                }
            }
        }
    }

    /**
     * 单独向玩家同步其当前维度的世界文字快照（没有条目时发送空列表）。
     * 登录或换维度时客户端可能还留着旧缓存，而按脏维度广播不会覆盖这些玩家。
     */
    public static void syncToPlayer(ServerPlayer player) {
        ResourceKey<Level> dim = player.level().dimension();
        List<Entry> entries = ENTRIES.get(dim);
        List<Entry> snapshot = entries == null || entries.isEmpty()
                ? List.of() : List.copyOf(entries);
        ModNetworking.sendToClient(new WorldTextS2CPacket(dim, snapshot), player);
    }

    /**
     * 服务器关闭时清理。
     */
    public static void clear() {
        ENTRIES.clear();
        DIRTY.clear();
    }
}
