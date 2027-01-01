package fun.wraq.mixin;

import fun.wraq.networking.ModNetworking;
import fun.wraq.process.system.tp.networking.BossTeleportRequest;
import fun.wraq.process.system.wayPoints.SpawnWaypoints;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xaero.map.teleport.MapTeleporter;
import xaero.map.world.MapWorld;

// 地图地形菜单与路径点菜单是两个入口。使用转换维度前的地图原坐标。
@Mixin(value = MapTeleporter.class, remap = false)
public abstract class BossMapTeleportMixin {
    @Inject(method = "teleport", at = @At("HEAD"), cancellable = true)
    private void teleportNearBoss(Screen screen, MapWorld world, int x, int y, int z,
                                  ResourceKey<Level> dimension, CallbackInfo ci) {
        if (world.getCurrentDimensionId() == null) return;
        var boss = SpawnWaypoints.nearbyBoss(world.getCurrentDimensionId().location(), x, z);
        if (boss == null) return;
        ci.cancel();
        ModNetworking.sendToServer(new BossTeleportRequest(boss.dimension(), boss.pos()));
        Minecraft.getInstance().setScreen(null);
    }
}
