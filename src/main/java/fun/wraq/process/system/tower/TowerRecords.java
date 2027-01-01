package fun.wraq.process.system.tower;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class TowerRecords extends SavedData {
    private static final String KEY = "vmd_tower_records";
    private final Map<UUID, Times> times = new HashMap<>();
    private final Map<Integer, List<Result>> rankings = new HashMap<>();
    private long week;

    private static final class Times {
        String name;
        final int[] best = new int[Tower.levelRequire.length];
        final int[] weekly = new int[Tower.levelRequire.length];
    }

    public record Result(UUID id, String name, int ticks) {}

    static long weekAt(LocalDateTime now) {
        return now.minusHours(4).toLocalDate()
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY)).toEpochDay();
    }

    static TowerRecords get(ServerPlayer player) {
        TowerRecords records = player.serverLevel().getServer().overworld().getDataStorage()
                .computeIfAbsent(TowerRecords::load, TowerRecords::new, KEY);
        records.rollWeek(weekAt(LocalDateTime.now()));
        Times entry = records.times.get(player.getUUID());
        String name = player.getGameProfile().getName();
        if (entry != null && !name.equals(entry.name)) {
            entry.name = name;
            records.changed();
        }
        return records;
    }

    void rollWeek(long current) {
        if (week == current) return;
        week = current;
        times.values().forEach(t -> java.util.Arrays.fill(t.weekly, 0));
        changed();
    }

    private void changed() {
        rankings.clear();
        setDirty();
    }

    boolean record(UUID id, String name, int floor, int ticks) {
        if (ticks <= 0 || ticks > Tower.LIMIT) return false;
        Times entry = times.computeIfAbsent(id, ignored -> new Times());
        entry.name = name;
        boolean personalBest = entry.best[floor] == 0 || ticks < entry.best[floor];
        if (personalBest) entry.best[floor] = ticks;
        if (entry.weekly[floor] == 0 || ticks < entry.weekly[floor]) {
            entry.weekly[floor] = ticks;
            changed();
        }
        return personalBest;
    }

    int personal(UUID id, int floor, boolean weekly) {
        Times entry = times.get(id);
        return entry == null ? 0 : (weekly ? entry.weekly : entry.best)[floor];
    }

    List<Result> top(int floor, boolean weekly) {
        return rankings.computeIfAbsent(floor * 2 + (weekly ? 1 : 0), ignored -> {
            List<Result> results = new ArrayList<>();
            times.forEach((id, entry) -> {
                int ticks = personal(id, floor, weekly);
                if (ticks > 0) results.add(new Result(id, entry.name, ticks));
            });
            return results.stream().sorted(Comparator.comparingInt(Result::ticks).thenComparing(Result::id))
                    .limit(3).toList();
        });
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLong("Week", week);
        ListTag list = new ListTag();
        times.forEach((id, entry) -> {
            CompoundTag row = new CompoundTag();
            row.putUUID("Id", id);
            row.putString("Name", entry.name);
            row.putIntArray("Best", entry.best);
            row.putIntArray("Weekly", entry.weekly);
            list.add(row);
        });
        tag.put("Players", list);
        return tag;
    }

    static TowerRecords load(CompoundTag tag) {
        TowerRecords records = new TowerRecords();
        records.week = tag.getLong("Week");
        for (Tag element : tag.getList("Players", Tag.TAG_COMPOUND)) {
            CompoundTag row = (CompoundTag) element;
            if (!row.hasUUID("Id")) continue;
            Times entry = new Times();
            entry.name = row.getString("Name");
            int[] best = row.getIntArray("Best"), weekly = row.getIntArray("Weekly");
            System.arraycopy(best, 0, entry.best, 0, Math.min(best.length, entry.best.length));
            System.arraycopy(weekly, 0, entry.weekly, 0, Math.min(weekly.length, entry.weekly.length));
            records.times.put(row.getUUID("Id"), entry);
        }
        return records;
    }
}
