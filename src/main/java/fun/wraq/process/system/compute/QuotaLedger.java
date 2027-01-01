package fun.wraq.process.system.compute;

import java.time.*;
import java.util.Arrays;

/** 时间取服务端本地日历，整数单位为 0.001% 配额。 */
final class QuotaLedger {
    static final int FULL = 100_000, LIMIT = 125_000, BASE = 500;
    static final long STEP = 5_000L;
    static final long MINUTE = 60_000L;
    static final int MAX_QUEUE = 999;
    final Job[] jobs;
    int quota = FULL, today, weekBest, previousBest, completed;
    int efficiencyOverride = -1;
    long day;

    static final class Job {
        int remaining, paid, price, stored;
        long next;

        boolean add(int count, long now) {
            if (count < 1 || count > MAX_QUEUE - remaining) return false;
            if (remaining == 0) next = now + STEP;
            remaining += count;
            return true;
        }

        // 以差量修改排队数，避免编辑过程中完成的材料又被加回队列。
        boolean adjust(int delta) {
            if (remaining == 0 || delta < 1 - remaining || delta > MAX_QUEUE - remaining) return false;
            remaining += delta;
            return true;
        }

        // 每 15 秒共 25 个千分之一百分点，按 8、9、8 分摊，整分钟无舍入误差。
        int due(int currentPrice) {
            return Math.min(paid % 25 == 8 ? 9 : 8, (price == 0 ? currentPrice : price) - paid);
        }

        void cancel() {
            remaining = paid = price = 0;
            next = 0;
        }
    }

    QuotaLedger(int size, long day) {
        this.day = day;
        jobs = new Job[size];
        Arrays.setAll(jobs, i -> new Job());
    }

    int slots() { return 4 + completed / 100; }
    int stars() { return Math.max(today, previousBest); }
    int efficiency() { return efficiencyOverride < 0 ? Math.min(99, stars()) : efficiencyOverride; }
    int price() { return BASE * (100 - efficiency()) / 100; }

    void score(int stars) {
        today = Math.max(today, stars);
        weekBest = Math.max(weekBest, today);
    }

    void replenish(int amount) {
        quota = Math.min(LIMIT, quota + amount);
    }

    // 与 LoginInEvent 的日常、回廊刷新时间一致。
    static long dayAt(long now, ZoneId zone) {
        return Instant.ofEpochMilli(now).atZone(zone).toLocalDateTime().minusHours(4).toLocalDate().toEpochDay();
    }

    static long resetAt(long day, ZoneId zone) {
        return LocalDate.ofEpochDay(day).atTime(4, 0).atZone(zone).toInstant().toEpochMilli();
    }

    // 离线与在线走同一时间线。跨日先刷新，再结算刷新时刻到期的任务。
    void advance(long now, ZoneId zone) {
        long target = dayAt(now, zone);
        while (day < target) {
            settle(resetAt(day + 1, zone) - 1);
            if (LocalDate.ofEpochDay(++day).getDayOfWeek() == DayOfWeek.SUNDAY) {
                previousBest = weekBest;
                weekBest = 0;
                quota = FULL;
            } else {
                replenish(20_000);
            }
            today = 0;
        }
        settle(now);
    }

    private void settle(long until) {
        while (true) {
            Job first = null;
            for (Job job : jobs) {
                if (job.remaining > 0 && job.next <= until && (first == null || job.next < first.next)) {
                    first = job;
                }
            }
            if (first == null) return;
            // 每件首次扣费时锁定成本，跨日不追扣。最后一次只收余款。
            int price = first.price == 0 ? price() : first.price;
            int debit = first.due(price);
            if (quota < debit) {
                first.next += ((until - first.next) / STEP + 1) * STEP;
                continue;
            }
            first.price = price;
            quota -= debit;
            first.paid += debit;
            first.next += STEP;
            if (first.paid == price) {
                first.stored++;
                completed++;
                first.paid = first.price = 0;
                if (--first.remaining == 0) first.next = 0;
            }
        }
    }
}
