package fun.wraq.process.system.skill.skillv2.sword;

import fun.wraq.common.Compute;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.system.skill.skillv2.network.IaijutsuS2CPacket;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Mod.EventBusSubscriber
public final class IaijutsuWave {
    public static double speed(int ticks) {
        return 1.6 + 1.6 * Math.min(15, Math.max(0, ticks - 15)) / 15.0;
    }
    private static final List<IaijutsuWave> waves = new ArrayList<>();
    private final Player owner;
    private final Level level;
    private final Vec3 start, forward, side, up;
    private final double width, limit, damage, speed;
    private final Set<Integer> hit = new HashSet<>();
    private double traveled;

    public static double halfWidth(int ticks) { return 2 + (ticks - 15) * 0.2; }

    public static Vec3 side(Vec3 dir) {
        Vec3 v = new Vec3(dir.z, 0, -dir.x);
        return v.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : v.normalize();
    }

    // 从持剑者视角沿左下至右上的刀锋斜线展开，碰撞与绘制共用同一基向量。
    public static Vec3 bladeAxis(Vec3 dir) {
        Vec3 left = side(dir);
        return dir.cross(left).scale(.5).subtract(left.scale(Math.sqrt(3) / 2)).normalize();
    }

    private IaijutsuWave(Player p, IaijutsuS2CPacket fx, double damage) {
        owner = p;
        level = p.level();
        start = fx.origin();
        forward = fx.direction();
        side = bladeAxis(forward);
        up = forward.cross(side);
        width = halfWidth(fx.ticks());
        speed = speed(fx.ticks());
        limit = fx.travel();
        this.damage = damage;
    }

    public static void launch(Player p, int ticks, double distance, double radius, double baseDamage, double enhance) {
        Vec3 start = p.getEyePosition();
        Vec3 dir = p.getLookAngle();
        double travel = ticks < 15 ? 0 : 16 + (ticks - 15) * 0.8;
        Vec3 end = start.add(dir.scale(Math.max(distance, travel)));
        double wall = start.distanceTo(p.level().clip(new ClipContext(start, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation());
        var fx = new IaijutsuS2CPacket(p.getId(), ticks, start, dir,
                Math.min(distance, wall), radius, Math.min(travel, wall));
        fx.send(p);
        if (fx.travel() > 0) {
            double progress = (ticks - 15) / 15.0;
            double damage = (1 + (baseDamage * 2 - 1) * progress) * enhance;
            waves.add(new IaijutsuWave(p, fx, damage));
        }
    }

    private boolean finished() {
        if (!owner.isAlive() || owner.isRemoved() || owner.level() != level) return true;
        double next = Math.min(traveled + speed, limit);
        Vec3 from = start.add(forward.scale(traveled));
        Vec3 to = start.add(forward.scale(next));
        // 扫过整段，边缘按弦月曲线向后偏移。
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(from, to).inflate(width + 1))) {
            if (!mob.isAlive() || hit.contains(mob.getId()) || !Compute.isWraqMob(mob)) continue;
            Vec3 center = mob.getBoundingBox().getCenter();
            Vec3 offset = center.subtract(start);
            double x = Math.abs(offset.dot(side));
            double r = mob.getBbWidth() / 2;
            double z = offset.dot(forward);
            double arc = 0.35 * x * x / width;
            if (x > width + r || Math.abs(offset.dot(up)) > mob.getBbHeight() / 2 + 0.45
                    || z < -r || z + arc < traveled - r || z + arc > next + r) continue;
            if (level.clip(new ClipContext(start, center, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, owner)).getType() != HitResult.Type.MISS) continue;
            hit.add(mob.getId());
            Damage.causeAttackDamageToMonster_RateAdDamage(owner, mob, damage);
        }
        traveled = next;
        return next >= limit;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END) waves.removeIf(IaijutsuWave::finished);
    }

    @SubscribeEvent
    public static void stop(ServerStoppedEvent e) { waves.clear(); }
}
