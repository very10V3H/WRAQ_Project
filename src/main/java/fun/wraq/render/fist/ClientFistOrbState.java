package fun.wraq.render.fist;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AI-Generated, 2026-12-12
 * 客户端的「灵环」环绕灵弹状态表：玩家实体 id -> 结束 tick + 记录时的维度。
 * <p>
 * 只由 {@code FistOrbStateS2CPacket} 写入、由 {@link FistOrbRenderer} 读取与过期清理，
 * 不保存任何服务端状态；维度用于在玩家换维度后丢弃残留的旧记录。
 * endTick 与服务端 {@code Tick.get()} 同一条时间轴（客户端由 ServerTickS2CPacket 同步），
 * 因此客户端直接用 {@code ClientUtils.serverTick} 比较即可，无需额外计时。
 */
public class ClientFistOrbState {

    /**
     * 单个玩家的灵环状态。
     *
     * @param endTick   灵环结束的服务端 tick
     * @param dimension 下发该状态时所在的维度（可能为 null，表示客户端尚未拿到世界）
     */
    public record OrbState(int endTick, ResourceKey<Level> dimension) {
    }

    private static final Map<Integer, OrbState> STATES = new ConcurrentHashMap<>();

    /**
     * 写入/更新状态。endTick <= 0 视为结束，直接移除。
     */
    public static void set(int playerId, int endTick, Level level) {
        if (endTick <= 0) {
            STATES.remove(playerId);
            return;
        }
        STATES.put(playerId, new OrbState(endTick, level == null ? null : level.dimension()));
    }

    /**
     * 只读视图：渲染器遍历时使用（ConcurrentHashMap 的弱一致迭代器不会因并发写入抛异常）。
     */
    public static Map<Integer, OrbState> getStates() {
        return STATES;
    }

    public static void clear() {
        STATES.clear();
    }
}
