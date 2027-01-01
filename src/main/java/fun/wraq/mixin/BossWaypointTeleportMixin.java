package fun.wraq.mixin;

import fun.wraq.networking.ModNetworking;
import fun.wraq.process.system.tp.networking.BossTeleportRequest;
import fun.wraq.process.system.wayPoints.SpawnWaypoints;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xaero.map.gui.IRightClickableElement;
import xaero.map.mods.gui.Waypoint;
import xaero.map.mods.gui.WaypointReader;

// Xaero World Map 6778091 的路径点右键「传送」选项。只处理服务器同步的领主星标。
@Mixin(targets = "xaero.map.mods.gui.WaypointReader$4", remap = false)
public abstract class BossWaypointTeleportMixin {
    // 直接保留菜单创建时的路径点，避免 Mixin 0.8.5 解析匿名类的合成字段。
    @Unique private Waypoint vmd$waypoint;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void rememberWaypoint(WaypointReader reader, String name, int index,
                                  IRightClickableElement target, Waypoint waypoint, CallbackInfo ci) {
        vmd$waypoint = waypoint;
    }

    @Inject(method = "isActive", at = @At("HEAD"), cancellable = true)
    private void enableBossTeleport(CallbackInfoReturnable<Boolean> result) {
        if (SpawnWaypoints.boss(vmd$waypoint) != null) result.setReturnValue(true);
    }

    @Inject(method = "onAction", at = @At("HEAD"), cancellable = true)
    private void teleportToBoss(Screen screen, CallbackInfo ci) {
        var site = SpawnWaypoints.boss(vmd$waypoint);
        if (site == null) return;
        ci.cancel();
        ModNetworking.sendToServer(new BossTeleportRequest(site.dimension(), site.pos()));
        Minecraft.getInstance().setScreen(null);
    }
}
