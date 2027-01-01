package fun.wraq.process.func;

import fun.wraq.common.fast.Tick;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.networking.ModNetworking;
import fun.wraq.networking.misc.ParticlePackets.SlowDownParticleS2CPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class EffectOnMob {
    /**
     * 怪物减速效果表（全局，不区分维度）：key 为怪物，value 为到期游戏刻与减速比例。
     * 合并为单张 ConcurrentHashMap：同一怪物的到期刻与比例作为不可变状态一次性写入，
     * 不会出现两张表不同步；客户端线程不再触碰此表，服务端遍历时按需安全删除条目。
     */
    private static final Map<Mob, SlowDownState> SLOW_DOWN_EFFECTS = new ConcurrentHashMap<>();

    /** 减速状态：expireTick 为到期服务器游戏刻，rate 为减速比例。 */
    private record SlowDownState(int expireTick, double rate) {
    }

    public static void addSlowDownEffect(Mob mob, int lastTick, double rate) {
        SLOW_DOWN_EFFECTS.put(mob, new SlowDownState(Tick.get() + lastTick, rate));

        List<ServerPlayer> playerList = mob.level().getServer().getPlayerList().getPlayers();
        playerList.forEach(serverPlayer -> {
            ModNetworking.sendToClient(new SlowDownParticleS2CPacket(mob.getId(), lastTick), serverPlayer);
        });
    }

    public static void levelTick(TickEvent.LevelTickEvent event) {
        // 仅服务端主线程、每 tick 的 START 阶段处理：客户端线程的 LevelTickEvent 直接返回，
        // 不再读取/修改共享表；END 阶段也直接返回，避免每 tick 重复处理同一批怪物。
        if (!event.side.isServer() || event.phase != TickEvent.Phase.START) return;
        // 表按 Mob 全局存储（不区分维度），只由主世界 START 事件驱动，每个服务器 tick 恰好处理一次。
        if (event.level.dimension() != Level.OVERWORLD) return;

        int now = Tick.get();
        // ConcurrentHashMap 的 entrySet 迭代器弱一致，允许遍历期间 remove(key, value)，不会抛出 CME。
        for (Map.Entry<Mob, SlowDownState> entry : SLOW_DOWN_EFFECTS.entrySet()) {
            Mob mob = entry.getKey();
            SlowDownState state = entry.getValue();
            if (!mob.isAlive()) {
                // 实体已死，无需恢复速度，直接移除条目。
                SLOW_DOWN_EFFECTS.remove(mob, state);
                continue;
            }
            AttributeInstance movementSpeed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
            if (movementSpeed == null) {
                // 无法应用/恢复速度，直接清理条目，避免僵尸条目永久残留。
                SLOW_DOWN_EFFECTS.remove(mob, state);
                continue;
            }
            double baseSpeed = MobSpawn.MobBaseAttributes.getMobBaseAttribute(
                    mob, MobSpawn.MobBaseAttributes.movementSpeed);
            if (state.expireTick() > now) {
                movementSpeed.setBaseValue(baseSpeed * (1 - state.rate()));
            } else {
                // 到期只恢复一次速度并移除条目，不再每 tick 重复 setBaseValue。
                movementSpeed.setBaseValue(baseSpeed);
                SLOW_DOWN_EFFECTS.remove(mob, state);
            }
        }
    }
}
