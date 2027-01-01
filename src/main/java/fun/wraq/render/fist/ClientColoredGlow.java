package fun.wraq.render.fist;

import fun.wraq.common.util.ClientUtils;
import fun.wraq.common.util.Utils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AI-Generated, 2026-12-13
 * 客户端的「自定义彩色发光」状态表：实体 id -> {颜色, 到期 tick}。
 * <p>
 * 只由 {@code ColoredGlowS2CPacket} 写入、由 {@code EntityGlowColorMixin} 读取与惰性清理，
 * 不保存任何服务端状态。到期 tick 与服务端 {@code Tick.get()} 同一条时间轴
 * （客户端由 ServerTickS2CPacket 同步到 {@code ClientUtils.serverTick}），因此无需额外计时。
 * <p>
 * 本类刻意不引用任何只是客户端才存在的类型（只有 common 的 {@link ClientUtils}/{@link Utils}），
 * 保证被服务端加载时也不会崩溃；本类的 {@code @Mod.EventBusSubscriber(value = Dist.CLIENT)}
 * 只在客户端注册。
 */
@Mod.EventBusSubscriber(modid = Utils.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ClientColoredGlow {

    /**
     * 单个实体的发光状态。
     *
     * @param rgb        0xRRGGBB
     * @param expireTick 到期的服务端 tick
     */
    public record Entry(int rgb, int expireTick) {
    }

    private static final Map<Integer, Entry> ENTRIES = new ConcurrentHashMap<>();

    // 拳术标记优先，消耗或到期后恢复副本描边。
    private static final Map<Integer, Entry> INSTANCE_OUTLINES = new ConcurrentHashMap<>();

    public static void applyInstanceOutline(int entityId, int rgb, int durationTick) {
        if (durationTick <= 0) INSTANCE_OUTLINES.remove(entityId);
        else INSTANCE_OUTLINES.put(entityId, new Entry(rgb, ClientUtils.serverTick + durationTick));
    }

    /**
     * 写入 / 刷新发光。durationTick <= 0 视为清除。
     */
    public static void apply(int entityId, int rgb, int durationTick) {
        if (durationTick <= 0) {
            ENTRIES.remove(entityId);
            return;
        }
        ENTRIES.put(entityId, new Entry(rgb, ClientUtils.serverTick + durationTick));
    }

    public static void clear(int entityId) {
        ENTRIES.remove(entityId);
    }

    /**
     * 读取发光；过期时顺带清理并返回 null。
     */
    public static Entry get(int entityId) {
        Entry mark = get(ENTRIES, entityId);
        return mark != null ? mark : get(INSTANCE_OUTLINES, entityId);
    }

    private static Entry get(Map<Integer, Entry> entries, int entityId) {
        Entry entry = entries.get(entityId);
        if (entry == null) {
            return null;
        }
        if (ClientUtils.serverTick > entry.expireTick()) {
            entries.remove(entityId, entry);
            return null;
        }
        return entry;
    }

    /**
     * 退出世界 / 换维度时清空全部状态。
     */
    public static void clearAll() {
        ENTRIES.clear();
        INSTANCE_OUTLINES.clear();
    }

    /**
     * 客户端卸载世界（退出存档 / 换维度）时清空，避免实体 id 复用时误发光。
     */
    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            clearAll();
        }
    }
}
