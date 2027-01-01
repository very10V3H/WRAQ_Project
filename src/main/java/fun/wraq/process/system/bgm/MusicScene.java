package fun.wraq.process.system.bgm;

import fun.wraq.commands.ClientTimeCommand;
import fun.wraq.common.equip.WraqSceptre;
import fun.wraq.common.util.ClientUtils;
import fun.wraq.process.system.missions.mission2.MissionV2;
import fun.wraq.process.system.missions.mission2.MissionV2Helper;
import fun.wraq.process.system.wayPoints.MyWayPoint;
import fun.wraq.series.overworld.divine.DivineUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.level.Level;

import java.util.*;

final class MusicScene {
    private final MusicRules rules;
    private String candidate = "", period = "";
    private long entered, combatSince = -1, peacefulSince = -1;
    private boolean raining, mage, overworld, fireworks;
    private Set<String> completed;
    String area = "";
    boolean battle;
    String event = "";
    final Set<String> visited = new HashSet<>();

    MusicScene(MusicRules rules) { this.rules = rules; }

    private long arrivalAt = -1;
    private boolean ignorePreviousBattle;

    void arrive(long now, boolean stillFighting) {
        arrivalAt = now + rules.arrivalMs();
        ignorePreviousBattle = stillFighting;
        combatSince = peacefulSince = -1;
        battle = false;
        event = area = candidate = "";
    }

    void respawn(long now) {
        arrive(now, false);
        arrivalAt = now;
    }

    boolean waiting(long now) { return arrivalAt > now; }

    boolean arrived(long now) { return arrivalAt >= 0 && now >= arrivalAt; }

    void resumeCombat(long now) {
        ignorePreviousBattle = false;
        updateBattle(now, true);
    }

    boolean needsSample(long now) {
        return arrived(now) || (ClientUtils.isInBattle && !ignorePreviousBattle && combatSince < 0)
                || (!ClientUtils.isInBattle && (ignorePreviousBattle || combatSince >= 0));
    }

    void updateBattle(long now, boolean fighting) {
        if (!fighting) ignorePreviousBattle = false;
        if (ignorePreviousBattle) return;
        if (fighting) {
            peacefulSince = -1;
            if (combatSince < 0) combatSince = now;
            if (now - combatSince >= rules.battleMs()) battle = true;
        } else {
            combatSince = -1;
            if (peacefulSince < 0) peacefulSince = now;
            if (now - peacefulSince >= rules.peaceMs()) battle = false;
        }
    }

    void sample(long now) {
        var mc = Minecraft.getInstance();
        var p = mc.player;
        var level = mc.level;
        updateBattle(now, ClientUtils.isInBattle);
        overworld = level.dimension().equals(Level.OVERWORLD);
        raining = overworld && level.isRaining();
        period = rules.period(ClientTimeCommand.displayTime(level));
        mage = p.getMainHandItem().getItem() instanceof WraqSceptre;
        String observed = region(p);
        if (arrived(now) || (battle && waiting(now))) {
            area = observed;
            arrivalAt = -1;
        }
        if (!candidate.equals(observed)) {
            candidate = observed;
            entered = now;
        }
        if (now - entered >= (candidate.isEmpty() ? rules.leaveMs() : rules.enterMs())) area = candidate;

        boolean show = overworld && period.equals("night") && !level.getEntitiesOfClass(
                FireworkRocketEntity.class, p.getBoundingBox().inflate(64)).isEmpty();
        if (show && !fireworks && !battle && event.isEmpty()) event = "fireworks";
        fireworks = show;

        var data = MissionV2.clientMissionData;
        if (data == null || !data.contains(MissionV2Helper.MISSION_V2_STATUS_KEY)) return;
        var status = data.getCompound(MissionV2Helper.MISSION_V2_STATUS_KEY);
        Set<String> finished = new HashSet<>();
        for (String id : rules.milestones()) {
            if (MissionV2.Status.FINISHED.equals(status.getString(id))) {
                finished.add(id);
                if (completed != null && !completed.contains(id)) event = "milestone";
            }
        }
        completed = finished;
    }

    private String region(Player p) {
        if (p.level().dimension().equals(Level.END)) return "end";
        if (!overworld) return "";
        if (DivineUtils.isInDivineIsland(p)) return "divine";
        if (WraqBgm.inArea(p, List.of(WraqBgm.SKY_CITY))) return "sky";
        if (WraqBgm.inArea(p, List.of(WraqBgm.LIVING_AREA_CLOUD, WraqBgm.LIVING_AREA_YULIN))) return "community";
        for (var z : rules.zones()) {
            if (Math.hypot(p.getX() - z.x(), p.getZ() - z.z()) <= z.radius()) return z.scene();
        }
        for (var point : MyWayPoint.VillageWayPoint.getAllVillageWayPoints()) {
            if (p.position().distanceToSqr(point.pos) <= 10000) return "village";
        }
        var biome = p.level().getBiome(p.blockPosition());
        return biome.is(BiomeTags.IS_BEACH) || biome.is(BiomeTags.IS_OCEAN) ? "coast" : "";
    }

    Map<String,Integer> weights() {
        Map<String,Integer> result = new LinkedHashMap<>();
        var w = rules.weights();
        if (battle) {
            result.put("battle", w.get("battle"));
            if (mage) result.put("mage", w.get("mage"));
            if (raining) result.put("rainBattle", w.get("rainBattle"));
            if (overworld && period.equals("night")) result.put("nightBattle", w.get("nightBattle"));
            if (area.equals("island") || area.equals("sakuraVillage")) result.put("islandBattle", w.get("islandBattle"));
        } else {
            if (!area.isEmpty()) result.put(area, w.get(area.equals("village") ? "village" : "region"));
            if (overworld) {
                result.put("world", w.get("world"));
                result.put(period, w.get("time"));
                if (raining) result.put("rain", w.get("rain"));
            }
        }
        return result;
    }
}
