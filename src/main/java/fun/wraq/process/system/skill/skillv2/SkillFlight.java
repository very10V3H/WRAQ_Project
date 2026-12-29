package fun.wraq.process.system.skill.skillv2;

import fun.wraq.common.Compute;
import fun.wraq.common.fast.Tick;
import fun.wraq.core.bow.MyArrow;
import fun.wraq.process.system.skill.skillv2.network.SkillVisualS2CPacket;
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

import java.util.*;
import java.util.function.Consumer;

import static fun.wraq.process.system.skill.skillv2.network.SkillVisualS2CPacket.Kind.*;

@Mod.EventBusSubscriber
public final class SkillFlight {
    private static final List<SkillFlight> active = new ArrayList<>();
    private static int serial;
    private final int id = ++serial;
    private final Player caster;
    private final Level level;
    private final Vec3 origin;
    private final int launch;
    private final double radius;
    private final MyArrow arrow;
    private final Consumer<Vec3> explode;
    private final Set<Integer> hits = new HashSet<>();
    private Vec3 target;
    private final Mob lock;
    private int duration;
    private static final double ARROW_RADIUS = .55;

    // 箭矢半径与蓄力倍率成正比，客户端收到同一半径后可重建飞行进度。
    public static double arrowSpeed(double radius) {
        return 3.2 * radius / ARROW_RADIUS;
    }

    public static double arrowProgress(double age, double radius, double distance) {
        return distance < 1e-6 ? 1 : Math.min(1, age * arrowSpeed(radius) / distance);
    }

    private SkillFlight(Player p, Vec3 origin, Vec3 target, Mob lock, int delay, double radius,
                        MyArrow arrow, Consumer<Vec3> explode) {
        caster = p;
        level = p.level();
        this.origin = origin;
        this.target = target;
        this.lock = lock;
        this.radius = radius;
        this.arrow = arrow;
        this.explode = explode;
        launch = Tick.get() + delay;
        active.add(this);
        if (arrow == null) new SkillVisualS2CPacket(ORB, id, origin, origin, radius, delay).send(p);
        else fire();
    }

    public static void orb(Player p, Vec3 origin, Vec3 target, Mob lock, int delay, Consumer<Vec3> impact) {
        new SkillFlight(p, origin, target, lock, delay, .65, null, impact);
    }

    public static void arrow(Player p, MyArrow arrow, double scale) {
        Vec3 start = p.getEyePosition();
        new SkillFlight(p, start, start.add(p.getLookAngle().scale(32 * scale)), null, 0,
                ARROW_RADIUS * scale, arrow, null);
    }

    private HitResult clip(Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
    }

    private void fire() {
        if (lock != null && lock.isAlive() && lock.level() == level) target = lock.getBoundingBox().getCenter();
        target = clip(origin, target).getLocation();
        double speed = arrow == null ? 1.65 : arrowSpeed(radius);
        duration = Math.max(1, (int)Math.ceil(origin.distanceTo(target) / speed - 1e-6));
        new SkillVisualS2CPacket(arrow == null ? FLIGHT : ARROW, id, origin, target, radius, duration).send(caster);
    }

    private boolean tick() {
        if (caster.isRemoved() || !caster.isAlive() || caster.level() != level) return true;
        int age = Tick.get() - launch;
        if (age < 0) return false;
        if (duration == 0) fire();
        if (age == 0) return false;
        double distance = origin.distanceTo(target);
        double previous = arrow == null ? (age - 1.0) / duration : arrowProgress(age - 1, radius, distance);
        double progress = arrow == null ? age / (double)duration : arrowProgress(age, radius, distance);
        Vec3 from = origin.lerp(target, previous);
        Vec3 to = age >= duration ? target : origin.lerp(target, progress);
        HitResult wall = clip(from, to);
        Vec3 end = wall.getLocation();
        Vec3 first = null;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(from, end).inflate(radius))) {
            if (!mob.isAlive() || !Compute.isWraqMob(mob) || hits.contains(mob.getId())) continue;
            AABB box = mob.getBoundingBox().inflate(radius);
            Vec3 hit = box.contains(from) ? from : box.clip(from, end).orElse(null);
            if (hit == null || clip(hit, mob.getBoundingBox().getCenter()).getType() != HitResult.Type.MISS) continue;
            if (arrow != null) {
                hits.add(mob.getId());
                arrow.setPos(hit);
                MyArrow.causeDamage(arrow, mob, 1);
            } else if (first == null || hit.distanceToSqr(from) < first.distanceToSqr(from)) first = hit;
        }
        if (first == null && age < duration && wall.getType() == HitResult.Type.MISS) return false;
        if (arrow == null) explode.accept(first == null ? end : first);
        else if (arrow.myArrowHitBlock != null && wall.getType() != HitResult.Type.MISS) {
            arrow.setPos(end);
            arrow.myArrowHitBlock.onHit(arrow);
        }
        new SkillVisualS2CPacket(STOP, id, end, end, 0, 0).send(caster);
        return true;
    }

    @SubscribeEvent
    public static void update(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END) active.removeIf(SkillFlight::tick);
    }

    @SubscribeEvent
    public static void stop(ServerStoppedEvent e) { active.clear(); }
}
