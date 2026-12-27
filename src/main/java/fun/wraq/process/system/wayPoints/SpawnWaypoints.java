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

    private SpawnWaypoints() {}

    public static void replace(List<Site> snapshot) {
        sites.clear();
        markers.clear();
        for (Site site : snapshot) {
            sites.computeIfAbsent(site.dimension(), ignored -> new ArrayList<>()).add(site);
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        replace(List.of());
    }

    public static Iterator<Waypoint> append(Iterator<Waypoint> original, SupportXaeroMinimap minimap) {
        if (original == null || !(Minecraft.getInstance().screen instanceof GuiMap map)
                || !(map.getUserScale() > 1.0)) return original;
        WorldMapSession session = WorldMapSession.getCurrentSession();
        if (session == null || session.getMapProcessor() == null) return original;
        var world = session.getMapProcessor().getMapWorld();
        if (world == null || world.getCurrentDimensionId() == null) return original;
        // Coordinates are already native to the viewed dimension, even when browsing another world.
        ResourceLocation dimension = world.getCurrentDimensionId().location();
        List<Site> points = sites.get(dimension);
        if (points == null) return original;
        List<Waypoint> visible = markers.computeIfAbsent(dimension, ignored ->
                points.stream().map(site -> marker(minimap, site)).toList());
        return Iterators.concat(original, visible.iterator());
    }

    @SuppressWarnings("deprecation")
    private static Waypoint marker(SupportXaeroMinimap minimap, Site site) {
        var pos = site.pos();
        String label = site.name() + (site.level() > 0 ? " Lv." + site.level() : "");
        var point = new xaero.common.minimap.waypoints.Waypoint(pos.getX(), pos.getY(), pos.getZ(),
                label, site.boss() ? "★" : "•", site.boss() ? 6 : 12, 0, false);
        point.setTemporary(true);
        return minimap.convertWaypoint(point, false, "刷怪点", 1.0);
    }
}
