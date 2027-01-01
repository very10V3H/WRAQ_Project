package fun.wraq.process.system.wayPoints;

import com.google.common.collect.Iterators;
import fun.wraq.process.system.wayPoints.networking.SpawnWaypointsS2CPacket.Site;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import xaero.map.WorldMapSession;
import xaero.map.gui.GuiMap;
import xaero.map.mods.SupportXaeroMinimap;
import xaero.map.mods.gui.Waypoint;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

@Mod.EventBusSubscriber(value = Dist.CLIENT)
public final class SpawnWaypoints {
    private static final Map<ResourceLocation, List<Site>> sites = new HashMap<>();
    private static final Map<ResourceLocation, List<Waypoint>> markers = new HashMap<>();
    private static final Map<ResourceLocation, List<Waypoint>> teamMarkers = new HashMap<>();

    private static final Map<Waypoint, Site> bosses = new java.util.IdentityHashMap<>();

    public static Site boss(Waypoint point) {
        if (point == null) return null;
        Site site = bosses.get(point);
        if (site != null || !"★".equals(point.getSymbol())) return site;
        // 菜单可能使用转换后的副本，不能只按对象引用匹配。
        WorldMapSession session = WorldMapSession.getCurrentSession();
        if (session == null || session.getMapProcessor() == null) return null;
        var world = session.getMapProcessor().getMapWorld();
        if (world == null || world.getCurrentDimensionId() == null) return null;
        return nearbyBoss(world.getCurrentDimensionId().location(), point.getX(), point.getZ());
    }

    public static Site nearbyBoss(ResourceLocation dimension, int x, int z) {
        Site nearest = null;
        double best = 12 * 12;
        for (Site site : sites.getOrDefault(dimension, List.of())) {
            if (site.team()) continue;
            double dx = (double) x - site.pos().getX(), dz = (double) z - site.pos().getZ();
            double distance = dx * dx + dz * dz;
            if (distance <= best) {
                best = distance;
                nearest = site;
            }
        }
        return nearest != null && nearest.boss() ? nearest : null;
    }

    private SpawnWaypoints() {}

    public static void replace(List<Site> snapshot) {
        sites.clear();
        markers.clear();
        teamMarkers.clear();
        bosses.clear();
        for (Site site : snapshot) {
            sites.computeIfAbsent(site.dimension(), ignored -> new ArrayList<>()).add(site);
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        replace(List.of());
    }

    public static Iterator<Waypoint> append(Iterator<Waypoint> original, SupportXaeroMinimap minimap) {
        if (original == null || !(Minecraft.getInstance().screen instanceof GuiMap map)) return original;
        WorldMapSession session = WorldMapSession.getCurrentSession();
        if (session == null || session.getMapProcessor() == null) return original;
        var world = session.getMapProcessor().getMapWorld();
        if (world == null || world.getCurrentDimensionId() == null) return original;
        // Coordinates are already native to the viewed dimension, even when browsing another world.
        ResourceLocation dimension = world.getCurrentDimensionId().location();
        List<Site> points = sites.get(dimension);
        if (points == null) return original;
        List<Waypoint> entrances = teamMarkers.computeIfAbsent(dimension, ignored ->
                points.stream().filter(Site::team).map(site -> marker(minimap, site)).toList());
        if (!entrances.isEmpty()) original = Iterators.concat(original, entrances.iterator());
        if (map.getUserScale() <= 1.0) return original;
        List<Waypoint> visible = markers.computeIfAbsent(dimension, ignored ->
                points.stream().filter(site -> !site.team()).map(site -> marker(minimap, site)).toList());
        return Iterators.concat(original, visible.iterator());
    }

    @SuppressWarnings("deprecation")
    private static Waypoint marker(SupportXaeroMinimap minimap, Site site) {
        var pos = site.pos();
        String label = site.name() + (site.level() > 0 ? " Lv." + site.level() : "");
        if (site.team()) label = "组队副本 · " + label;
        String symbol = site.team() ? "◆" : site.boss() ? "★" : "•";
        int color = site.team() ? 13 : site.boss() ? 6 : 12;
        var point = new xaero.common.minimap.waypoints.Waypoint(pos.getX(), pos.getY(), pos.getZ(),
                label, symbol, color, 0, false);
        point.setTemporary(true);
        Waypoint marker = minimap.convertWaypoint(point, false, site.team() ? "组队副本" : "刷怪点", 1.0);
        if (site.boss()) bosses.put(marker, site);
        return marker;
    }
}
