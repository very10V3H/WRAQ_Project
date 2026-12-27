package fun.wraq.process.system.wayPoints.networking;

import fun.wraq.events.mob.MobSpawn;
import fun.wraq.events.mob.MobSpawnController;
import fun.wraq.events.mob.instance.NoTeamInstanceModule;
import fun.wraq.process.system.wayPoints.SpawnWaypoints;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** One server snapshot per login. Coordinates describe spawn sites, not live entities. */
public record SpawnWaypointsS2CPacket(List<Site> sites) {
    public record Site(ResourceLocation dimension, BlockPos pos, String name, int level, boolean boss) {}

    public static SpawnWaypointsS2CPacket snapshot() {
        MobSpawn.getAllControllers(true);
        List<Site> sites = new ArrayList<>();
        collect(sites, Level.OVERWORLD, MobSpawn.overWolrdList);
        collect(sites, Level.NETHER, MobSpawn.netherList);
        collect(sites, Level.END, MobSpawn.endList);
        return new SpawnWaypointsS2CPacket(List.copyOf(sites));
    }

    private static void collect(List<Site> sites, ResourceKey<Level> dimension, List<MobSpawnController> controllers) {
        // 同名怪物可能来自不同区域。只合并同一维度、同一实现类的刷新点。
        Map<Class<?>, Group> groups = new LinkedHashMap<>();
        for (MobSpawnController controller : controllers) {
            if (controller.canSpawnPos.isEmpty()) continue;
            Group group = groups.computeIfAbsent(controller.getClass(), key ->
                    new Group(controller.mobName.getString(), controller.averageLevel, false));
            group.positions().addAll(controller.canSpawnPos);
        }
        for (var instance : NoTeamInstanceModule.getMap().getOrDefault(dimension, List.of())) {
            groups.computeIfAbsent(instance.getClass(), key ->
                    new Group(instance.name.getString(), instance.level, true)).positions().add(instance.pos);
        }
        for (Group group : groups.values()) {
            sites.add(new Site(dimension.location(), group.center(), group.name(), group.level(), group.boss()));
        }
    }

    private record Group(String name, int level, boolean boss, List<Vec3> positions) {
        Group(String name, int level, boolean boss) {
            this(name, level, boss, new ArrayList<>());
        }

        BlockPos center() {
            double x = 0, y = 0, z = 0;
            for (Vec3 pos : positions) {
                x += pos.x;
                y += pos.y;
                z += pos.z;
            }
            int count = positions.size();
            return BlockPos.containing(x / count, y / count, z / count);
        }
    }

    public SpawnWaypointsS2CPacket(FriendlyByteBuf buf) {
        this(buf.readList(b -> new Site(b.readResourceLocation(), b.readBlockPos(), b.readUtf(),
                b.readVarInt(), b.readBoolean())));
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeCollection(sites, (b, site) -> {
            b.writeResourceLocation(site.dimension());
            b.writeBlockPos(site.pos());
            b.writeUtf(site.name());
            b.writeVarInt(site.level());
            b.writeBoolean(site.boss());
        });
    }

    public boolean handle(Supplier<NetworkEvent.Context> context) {
        SpawnWaypoints.replace(sites);
        return true;
    }
}
