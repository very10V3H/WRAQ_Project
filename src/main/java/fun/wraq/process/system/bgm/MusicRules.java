package fun.wraq.process.system.bgm;

import com.google.gson.Gson;
import com.mojang.logging.LogUtils;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

record MusicRules(int loginMs, int battleMs, int peaceMs, int arrivalMs, int enterMs, int leaveMs, int excludeRecent,
                  Map<String, int[]> gapsSeconds, Map<String, Integer> fadeMs, Map<String, Integer> weights,
                  Map<String, int[]> hours, List<String> milestones, List<Zone> zones) {
    record Zone(String scene, int x, int z, int radius) {}

    static MusicRules load() {
        try (var reader = new InputStreamReader(MusicRules.class.getResourceAsStream(
                "/assets/vmd/music/rules.json"), StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader, MusicRules.class);
        } catch (Exception e) {
            LogUtils.getLogger().error("Cannot load automatic music rules", e);
            return null;
        }
    }

    String period(long dayTime) {
        int hour = (int) ((Math.floorMod(dayTime, 24000) / 1000 + 6) % 24);
        for (var entry : hours.entrySet()) {
            int start = entry.getValue()[0], end = entry.getValue()[1];
            if (start < end ? hour >= start && hour < end : hour >= start || hour < end) return entry.getKey();
        }
        return "day";
    }

    int gap(boolean battle, String area) {
        int[] range = gapsSeconds.get(battle ? "battle" : area.isEmpty() ? "world"
                : area.equals("village") ? "village" : "region");
        return ThreadLocalRandom.current().nextInt(range[0], range[1] + 1) * 1000;
    }

    // A scene's total weight is shared between its eligible tracks.
    int choose(List<MusicLibrary.Track> tracks, List<Integer> recent, Map<String,Integer> scenes,
               java.util.function.IntPredicate available) {
        double[] scores = new double[tracks.size()];
        for (var entry : scenes.entrySet()) {
            List<Integer> pool = new ArrayList<>();
            for (int i = 0; i < tracks.size(); i++) {
                int age = recent.indexOf(i);
                if ((age < 0 || age >= excludeRecent) && tracks.get(i).scenes().contains(entry.getKey())
                        && available.test(i)) pool.add(i);
            }
            for (int i : pool) scores[i] += (double) entry.getValue() / pool.size();
        }
        double total = 0;
        for (int i = 0; i < scores.length; i++) {
            if (recent.contains(i)) scores[i] *= .2;
            total += scores[i];
        }
        if (total <= 0) return -1;
        double draw = ThreadLocalRandom.current().nextDouble(total);
        for (int i = 0; i < scores.length; i++) if ((draw -= scores[i]) < 0) return i;
        return -1;
    }
}
