package fun.wraq.mixin;

import fun.wraq.process.system.wayPoints.SpawnWaypoints;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xaero.map.mods.SupportXaeroMinimap;
import xaero.map.mods.gui.Waypoint;

import java.util.Iterator;

@Pseudo
@Mixin(targets = "xaero.map.mods.gui.WaypointRenderProvider", remap = false)
public abstract class SpawnWaypointRenderMixin {
    @Shadow @Final private SupportXaeroMinimap minimap;
    @Shadow private Iterator<Waypoint> iterator;

    // Extend only the world map's current render pass. Never modify the user's waypoint set.
    @Inject(method = "begin(Lxaero/map/element/render/ElementRenderLocation;Lxaero/map/mods/gui/WaypointRenderContext;)V",
            at = @At("RETURN"))
    private void wraq$appendSpawnSites(CallbackInfo ci) {
        iterator = SpawnWaypoints.append(iterator, minimap);
    }
}
