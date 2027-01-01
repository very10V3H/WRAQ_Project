package fun.wraq.process.system.compute;

import fun.wraq.common.registry.ModItems;
import fun.wraq.events.core.InventoryCheck;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.networking.ModNetworking;
import fun.wraq.process.system.tower.Tower;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.time.*;
import java.util.function.Supplier;

@Mod.EventBusSubscriber
public final class OriginCompute {
    private static final String KEY = "OriginCompute";
    enum Material {
        PLAIN("平原根源", "平原僵尸", ModItems.PLAIN_SOUL),
        FOREST("森林根源", "森林僵尸", ModItems.FOREST_SOUL),
        VOLCANO("火山根源", "炽魂", ModItems.VOLCANO_SOUL),
        LAKE("澈源根源", "澈源溺尸", ModItems.LAKE_SOUL);

        final String title, mob;
        final Supplier<Item> item;

        Material(String title, String mob, Supplier<Item> item) {
            this.title = title;
            this.mob = mob;
            this.item = item;
        }
    }

    static final Material[] MATERIALS = Material.values();
    static final int REQUIRED = 100;
    static final int VIEW = 0, ADD = 1, CANCEL = 2, CLAIM = 3, ADJUST = 4;

    static long nextRefresh(CompoundTag tag) {
        long now = tag.getLong("Now");
        long due = Math.min(tag.getLong("Next"), tag.getLong("Reset"));
        return System.currentTimeMillis() + Math.min(5000L, Math.max(50L, due - now));
    }

    static QuotaLedger read(CompoundTag tag) {
        QuotaLedger ledger = new QuotaLedger(MATERIALS.length, tag.getLong("Day"));
        ledger.quota = tag.getInt("Quota");
        if (tag.contains("EfficiencyOverride")) ledger.efficiencyOverride = tag.getInt("EfficiencyOverride");
        ledger.today = tag.getInt("Today");
        ledger.weekBest = tag.getInt("Week");
        ledger.previousBest = tag.getInt("LastWeek");
        ledger.completed = tag.getInt("Completed");
        for (Material m : MATERIALS) {
            CompoundTag data = tag.getCompound(m.name());
            var job = ledger.jobs[m.ordinal()];
            job.remaining = data.getInt("Remaining");
            job.paid = data.getInt("Paid");
            job.price = data.getInt("Price");
            job.stored = data.getInt("Stored");
            job.next = data.getLong("Next");
            // 旧存档记录的是下一分钟末，保留本分钟已经经过的时间。
            if (job.remaining > 0 && !tag.getBoolean("FiveSecondSteps")) {
                job.next -= QuotaLedger.MINUTE - QuotaLedger.STEP;
            }
        }
        return ledger;
    }

    private static CompoundTag save(Player player, QuotaLedger ledger) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("FiveSecondSteps", true);
        tag.putLong("Day", ledger.day);
        tag.putInt("Quota", ledger.quota);
        if (ledger.efficiencyOverride >= 0) tag.putInt("EfficiencyOverride", ledger.efficiencyOverride);
        tag.putInt("Today", ledger.today);
        tag.putInt("Week", ledger.weekBest);
        tag.putInt("LastWeek", ledger.previousBest);
        tag.putInt("Completed", ledger.completed);
        long next = Long.MAX_VALUE;
        for (Material m : MATERIALS) {
            var job = ledger.jobs[m.ordinal()];
            CompoundTag data = new CompoundTag();
            data.putInt("Remaining", job.remaining);
            data.putInt("Paid", job.paid);
            data.putInt("Price", job.price);
            data.putInt("Stored", job.stored);
            data.putLong("Next", job.next);
            if (job.remaining > 0) next = Math.min(next, job.next);
            tag.put(m.name(), data);
        }
        tag.putLong("Next", next);
        player.getPersistentData().put(KEY, tag);
        return tag;
    }

    private static QuotaLedger current(Player player, long now) {
        ZoneId zone = ZoneId.systemDefault();
        var data = player.getPersistentData();
        if (!data.contains(KEY)) {
            var initial = new QuotaLedger(MATERIALS.length, QuotaLedger.dayAt(now, zone));
            initial.score(stars(player));
            return initial;
        }
        QuotaLedger ledger = read(data.getCompound(KEY));
        ledger.advance(now, zone);
        return ledger;
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player.tickCount % 20 != 0 || !player.getPersistentData().contains(KEY)) return;
        long now = System.currentTimeMillis();
        CompoundTag data = player.getPersistentData().getCompound(KEY);
        if (!data.getBoolean("FiveSecondSteps") || data.getLong("Next") <= now) {
            save(player, current(player, now));
        }
    }

    public static void commission(Player player) {
        var ledger = current(player, System.currentTimeMillis());
        ledger.replenish(500);
        save(player, ledger);
    }

    public static void towerScore(Player player) {
        var ledger = current(player, System.currentTimeMillis());
        ledger.score(stars(player));
        save(player, ledger);
    }

    private static int stars(Player player) {
        return Tower.getPlayerStatus(player).chars().filter(c -> c >= '1' && c <= '4').map(c -> c - '0').sum();
    }

    static QuotaLedger configure(ServerPlayer player, java.util.function.Consumer<QuotaLedger> change) {
        var ledger = current(player, System.currentTimeMillis());
        change.accept(ledger);
        save(player, ledger);
        return ledger;
    }

    static void request(ServerPlayer player, int action, int id, int amount) {
        if (player == null || !player.isAlive() || id < 0 || id >= MATERIALS.length) return;
        long now = System.currentTimeMillis();
        var ledger = current(player, now);
        var job = ledger.jobs[id];
        int active = 0;
        for (var other : ledger.jobs) if (other.remaining > 0) active++;
        int[] kills = new int[MATERIALS.length];
        for (Material m : MATERIALS) kills[m.ordinal()] = MobSpawn.getPlayerKillCount(player, m.mob);
        String message = "";
        switch (action) {
            case ADD -> {
                if (kills[id] < REQUIRED) message = "击杀数量不足";
                else if (job.remaining == 0 && active >= ledger.slots()) message = "并行任务已满";
                else if (!job.add(amount, now)) message = "每种材料最多排队 999 个";
            }
            case ADJUST -> {
                if (!job.adjust(amount)) message = "剩余数量已变化，请重新调整";
            }
            case CANCEL -> {
                if (job.paid != amount) message = "任务进度已变化，请重新确认取消";
                else job.cancel();
            }
            case CLAIM -> {
                if (job.stored == 0) break;
                ItemStack stack = new ItemStack(MATERIALS[id].item.get());
                int count = Math.min(job.stored, stack.getMaxStackSize());
                stack.setCount(count);
                InventoryCheck.addOwnerTagToItemStack(player, stack);
                // 只转移实际装入背包的数量，包括创造模式背包满时。
                while (!stack.isEmpty()) {
                    int slot = player.getInventory().getSlotWithRemainingSpace(stack);
                    if (slot < 0) slot = player.getInventory().getFreeSlot();
                    if (slot < 0) break;
                    int before = stack.getCount();
                    player.getInventory().add(slot, stack);
                    if (stack.getCount() == before) break;
                }
                job.stored -= count - stack.getCount();
                if (!stack.isEmpty()) message = "背包空间不足，剩余材料已保留";
            }
            case VIEW -> {}
            default -> { return; }
        }
        CompoundTag snapshot = save(player, ledger).copy();
        snapshot.putIntArray("Kills", kills);
        snapshot.putLong("Now", now);
        snapshot.putLong("Reset", QuotaLedger.resetAt(ledger.day + 1, ZoneId.systemDefault()));
        snapshot.putString("Message", message);
        ModNetworking.sendToClient(new ComputePackets.State(snapshot), player);
    }
}
