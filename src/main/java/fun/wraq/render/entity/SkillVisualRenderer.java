package fun.wraq.render.entity;

import fun.wraq.process.system.skill.skillv2.network.SkillVisualS2CPacket;
import fun.wraq.process.system.skill.skillv2.SkillFlight;
import fun.wraq.process.system.skill.skillv2.sword.IaijutsuWave;
import fun.wraq.render.entity.IaijutsuRenderer.Mesh;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static fun.wraq.process.system.skill.skillv2.network.SkillVisualS2CPacket.Kind.*;
import static fun.wraq.render.entity.IaijutsuRenderer.radial;

public final class SkillVisualRenderer {
    private record Effect(SkillVisualS2CPacket fx, long start) {}
    private static final List<Effect> effects = new ArrayList<>();
    private static final double TURN = 2 * Math.PI;

    public static void receive(SkillVisualS2CPacket fx) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        switch (fx.kind()) {
            case BLADE_START, BLADE_HIT, BLADE_END -> {
                BladeDanceRenderer.receive(fx);
                return;
            }
            default -> {}
        }
        if (fx.id() != 0) effects.removeIf(e -> e.fx.id() == fx.id());
        if (fx.kind() != STOP) effects.add(new Effect(fx, level.getGameTime()));
    }

    static boolean active() { return !effects.isEmpty(); }
    static void clear() { effects.clear(); }

    static boolean prepareFrame(long now) {
        effects.removeIf(e -> now < e.start || now - e.start >= e.fx.duration());
        for (Effect e : effects) if (e.fx.kind() == RIFT) return true;
        return false;
    }

    static void drawRifts(Mesh m, Vec3 x, Vec3 y, long now, float partial) {
        for (Effect e : effects) {
            if (e.fx.kind() != RIFT) continue;
            double pulse = 0;
            for (Effect hit : effects) {
                if (hit.fx.kind() == RIFT_PULSE && hit.fx.from().equals(e.fx.from())) {
                    pulse = Math.max(pulse, 1 - (now - hit.start + partial) / hit.fx.duration());
                }
            }
            ManaSpaceRenderer.slit(m, e.fx, x, y, now - e.start + partial, pulse);
        }
    }

    static void draw(Mesh m, Vec3 x, Vec3 y, long now, float partial) {
        int mana = CustomStyle.styleOfMana.getColor().getValue();
        for (Effect e : effects) {
            var fx = e.fx;
            double age = now - e.start + partial;
            double t = Math.min(1, age / fx.duration());
            if (fx.kind() == ARROW) t = SkillFlight.arrowProgress(age, fx.size(), fx.from().distanceTo(fx.to()));
            Vec3 p = fx.from().lerp(fx.to(), t);
            Vec3 d = fx.to().subtract(fx.from()).normalize();
            Vec3 side = IaijutsuWave.side(d), up = d.cross(side);
            double r = fx.size();
            switch (fx.kind()) {
                case FROST_WAVE -> IceStormRenderer.frostWave(m, fx.from(), fx.size(), t);
                case LIGHTNING, ELECTROCUTE -> lightning(m, fx, x, y, age, e.start);
                case ORB, FLIGHT -> {
                    if (fx.kind() == ORB) r *= Math.min(1, .15 + age / 5);
                    else ribbon(m, p, p.subtract(d.scale(Math.min(3, age*1.6))), x, y, r, mana, .42);
                    m.glow(p, x.scale(1.6*r), y.scale(1.6*r), mana, .8);
                    m.glow(p, x.scale(r), y.scale(r), 0xffb6ff, 1);
                    m.glow(p, x.scale(.5*r), y.scale(.5*r), 0xffffff, 1);
                    ring(m, p, x, y, r, .07*r, mana, .95);
                    for (int i = 0; i < 3; i++) {
                        double angle = age*.19 + i*TURN/3;
                        Vec3 axis = radial(x, y, angle);
                        Vec3 tilt = radial(x, y, angle+Math.PI/2).scale(.42).add(x.cross(y).scale(.91));
                        ring(m, p, axis, tilt, 1.14*r, .045*r, 0xffbaff, .92);
                        Vec3 spark = p.add(radial(axis, tilt, age*.34 + i).scale(1.14*r));
                        m.glow(spark, x.scale(.18), y.scale(.18), 0xffffff, 1);
                    }
                }
                case IMPACT -> {
                    double f = 1-t, radius = r*(1-f*f*f);
                    m.glow(p, x.scale(1.1*radius), y.scale(1.1*radius), mana, f);
                    m.glow(p, x.scale(r*f*.55), y.scale(r*f*.55), 0xffedff, f);
                    Vec3 a = new Vec3(1,0,0), b = new Vec3(0,0,1);
                    ring(m, p.add(0,.08,0), a, b, radius, .1 + f*.38, mana, f);
                    ring(m, p, x, y, radius*.8, .16*f, 0xffc2ff, f);
                    for (int i = 0; i < 16; i++) {
                        Vec3 dir = radial(a,b,i*TURN/16).scale(.68+.3*Math.sin(i*8));
                        Vec3 tip = p.add(dir.scale(radius)).add(0, t*f*r*(1.3+.9*Math.sin(i*23)), 0);
                        Vec3 tail = p.lerp(tip, .52+t*.47);
                        ribbon(m, tip, tail, x, y, .12*f, 0xff95fa, f);
                    }
                }
                case CASTLE_BEAM -> beam(m, fx, d, side, up, Math.max(0, age), CustomStyle.styleOfCastle.getColor().getValue());
                case CASTLE_FRACTURE -> ManaSpaceRenderer.fracture(m, fx, d, side, up, age, CustomStyle.styleOfCastle.getColor().getValue());
                case BEAM -> beam(m, fx, d, side, up, Math.max(0, age), mana);
                case FRACTURE -> ManaSpaceRenderer.fracture(m, fx, d, side, up, age, mana);
                case RIFT -> ManaSpaceRenderer.field(m, fx, age, mana);
                case RIFT_PULSE -> ManaSpaceRenderer.pulse(m, fx, x, y, t, e.start, mana);
                case ARROW -> crystalArrow(m, fx, p, d, side, up);
                default -> {}
            }
        }
    }

    private static void lightning(Mesh m, SkillVisualS2CPacket fx, Vec3 x, Vec3 y, double age, long start) {
        boolean red = fx.kind() == ELECTROCUTE;
        int color = red ? 0xff1238 : CustomStyle.styleOfLightning.getColor().getValue();
        Vec3 base = fx.to().add(0, .08, 0);
        double fade = Math.max(0, 1 - age / fx.duration());
        // 固定每段闪光的形状，第二次闪光重新分叉。
        var random = new Random(start ^ base.hashCode() ^ (age >= 4 ? 931L : 0));
        if (red) {
            for (int i = 0; i < 3; i++) {
                double angle = TURN * i / 3 + .3;
                Vec3 tip = base.add(Math.cos(angle) * 1.4, 2.6, Math.sin(angle) * 1.4);
                arc(m, x, y, tip, base.add(0, .8, 0), color, .06, fade, random, false);
            }
            if (age < 1) return;
        }
        double flash = fade * (age < 3 || age >= 4 ? 1 : .25);
        arc(m, x, y, fx.from(), base, color, .14, flash, random, true);
        m.glow(base.add(0, .75, 0), x.scale(1.6), y.scale(2.1), color, flash);
        m.glow(base.add(0, .55, 0), x.scale(.6), y.scale(.95), 0xfff6ed, flash);
        ring(m, base, new Vec3(1, 0, 0), new Vec3(0, 0, 1), .3 + 2 * (1 - fade), .14 * fade, color, flash);
    }

    private static void arc(Mesh m, Vec3 x, Vec3 y, Vec3 from, Vec3 to, int color, double width,
                            double alpha, Random random, boolean branch) {
        int steps = branch ? 24 : 6;
        Vec3 prev = from;
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps;
            double jitter = (branch ? .85 : .24) * Math.sin(Math.PI * t);
            Vec3 next = from.lerp(to, t).add((random.nextDouble() * 2 - 1) * jitter, 0,
                    (random.nextDouble() * 2 - 1) * jitter);
            Vec3 normal = next.subtract(prev).cross(x.cross(y)).normalize().scale(width);
            for (int sign = -1; sign <= 1; sign += 2) {
                Vec3 edge = normal.scale(sign);
                m.strip(prev, next, edge.scale(3), edge.scale(3), color, alpha * .45, 0);
                m.strip(prev, next, edge, edge, color, alpha, 0);
                m.strip(prev, next, edge.scale(.32), edge.scale(.32), 0xffffff, alpha, 0);
            }
            if (branch && i % 5 == 0) {
                Vec3 tip = next.add(random.nextDouble() * 4 - 2, -1.8, random.nextDouble() * 4 - 2);
                arc(m, x, y, next, tip, color, width * .4, alpha * .8, random, false);
            }
            prev = next;
        }
    }

    private static void beam(Mesh m, SkillVisualS2CPacket fx, Vec3 d, Vec3 side, Vec3 up,
                             double age, int mana) {
        Vec3 start = fx.from(), end = fx.to();
        double length = start.distanceTo(end);
        if (length < .01) return;
        boolean castle = fx.kind() == CASTLE_BEAM;
        double charge = fx.size();
        double fade = Math.max(0, Math.min(1, (fx.duration() - age) / 3));
        double radius = (.05 + .05 * charge) * fade;
        double opacity = (.35 + .20 * charge) * fade;

        // 让光束的横截面始终朝向镜头，第一人称与旁观者看到同一条腰部到落点的直线。
        Vec3 normal = d.cross(m.camera().subtract(start)).normalize();
        if (normal.lengthSqr() < .5) normal = side;
        // 贴墙释放时收窄近端，避免光束铺满准星。
        Vec3 base = normal.scale(Math.min(radius, .12 * start.distanceTo(m.camera())));
        Vec3 tip = normal.scale(Math.min(radius, .09 * end.distanceTo(m.camera())));
        for (int sign = -1; sign <= 1; sign += 2) {
            Vec3 a = base.scale(sign), b = tip.scale(sign);
            m.strip(start, end, a, b, mana, .65 * opacity, .42 * opacity);
            m.strip(start, end, a, b, castle ? mana : 0xffdfff, .35 * opacity, 0);
            m.strip(start.add(a), end.add(b), a, b, mana, .16 * opacity, 0);
        }

        // 每两刻更换折线，帧间只沿光束前进和旋转，避免闪电随帧率抖动。
        int strands = 2 + (int) Math.round(2 * charge);
        int sections = (int) Math.ceil(length / 10);
        double spacing = length / (sections * strands);
        double orbit = Math.min(.12 + .13 * charge, spacing * .32) * fade;
        double span = Math.min(2.8, spacing * .66);
        Random jitter = new Random((long) (age / 2));
        for (int i = 0; i < sections * strands; i++) {
            double offset = spacing * (i + .06 + .24 * age / fx.duration());
            double phase = TURN * i / strands + age * .52;
            Vec3 prev = start.add(d.scale(offset));
            for (int j = 1; j <= 10; j++) {
                double u = j / 10.0;
                double angle = phase + u * Math.PI * 1.5 + jitter.nextDouble() - .5;
                double r = orbit * Math.sin(Math.PI * u) * (.55 + .45 * jitter.nextDouble());
                Vec3 next = start.add(d.scale(offset + span * u)).add(radial(side, up, angle).scale(r));
                Vec3 across = next.subtract(prev).cross(m.camera().subtract(prev)).normalize();
                double width = Math.min(.012, prev.distanceTo(m.camera()) * .006) * fade;
                Vec3 core = across.scale(width);
                Vec3 halo = core.scale(3);
                m.strip(prev, next, halo, halo, mana, .44 * fade, 0);
                m.strip(prev, next, halo.reverse(), halo.reverse(), mana, .44 * fade, 0);
                m.strip(prev.subtract(core), next.subtract(core), core.scale(2), core.scale(2),
                        castle ? mana : 0xefdfff, .92 * fade, .92 * fade);
                prev = next;
            }
        }
    }

    private static void crystalArrow(Mesh m, SkillVisualS2CPacket fx, Vec3 tip, Vec3 d, Vec3 side, Vec3 up) {
        double distance = tip.distanceTo(m.camera());
        if (distance < .7 || d.lengthSqr() < .5) return;
        int color = CustomStyle.styleOfFlexible.getColor().getValue();
        // 箭尖、箭杆、尾迹共用发射轨迹。镜头仅影响近处的尺寸。
        Vec3 back = d.reverse();
        Vec3 across = side;
        Vec3 vertical = up;
        double size = Math.min(fx.size(), Math.min(distance / 10, tip.distanceTo(fx.from()) / 6));
        Vec3 shoulder = tip.add(back.scale(2.25*size));
        Vec3 neck = tip.add(back.scale(2.94*size));
        Vec3 tail = tip.add(back.scale(5.2*size));
        Vec3 ridge = shoulder.add(vertical.scale(.31*size));
        Vec3 bottom = shoulder.subtract(vertical.scale(.31*size));
        for (int sign : new int[]{-1, 1}) {
            Vec3 axis = across.scale(sign*size);
            Vec3 edge = shoulder.add(axis.scale(.57));
            // 分开晶体的亮面、暗面和细刃，保留可见的棱线。
            facet(m, tip, edge, ridge, sign > 0 ? 0x74deff : color, .62);
            facet(m, tip, edge, bottom, sign > 0 ? color : 0x46bbed, .28);
            facet(m, edge, neck, ridge, color, .39);
            facet(m, edge, neck, bottom, 0x4598dc, .22);
            Vec3 bevel = axis.scale(-.033);
            m.strip(tip, edge, bevel, bevel, 0xe1ffff, .98, .32);
            // 箭羽有独立的厚度，从正后方也能看到四片羽翼。
            for (Vec3 wing : List.of(axis, vertical.scale(sign*size))) {
                Vec3 fin = tail.add(wing.scale(.29)).add(back.scale(.33*size));
                Vec3 bevelAxis = d.cross(wing).scale(.052);
                Vec3 root = tail.subtract(back.scale(1.05*size));
                facet(m, root, tail.add(bevelAxis), fin, color, .72);
                facet(m, root, tail.subtract(bevelAxis), fin, 0xd7fff1, .58);
            }
            ribbon(m, edge, edge.add(back.scale(2*size)), across, vertical, .042*size, color, .64);
        }
        ribbon(m, tip, ridge, across, vertical, .056*size, 0xeaffff, .92);
        ribbon(m, neck, tail, across, vertical, .085*size, 0xbcefff, 1);
        ribbon(m, tail, tail.add(back.scale(3.2*size)), across, vertical, .14*size, color, .55);
    }

    private static void facet(Mesh m, Vec3 a, Vec3 b, Vec3 c, int color, double alpha) {
        m.strip(a, b, c.subtract(a), c.subtract(b), color, alpha, alpha*.72);
    }

    private static void ribbon(Mesh m, Vec3 p, Vec3 end, Vec3 x, Vec3 y, double width, int rgb, double alpha) {
        for (Vec3 axis : List.of(x, y)) {
            Vec3 a = axis.scale(width);
            m.strip(p.add(a), p.subtract(a), end.subtract(p.add(a)), end.subtract(p.subtract(a)), rgb, alpha, 0);
        }
    }

    private static void ring(Mesh m, Vec3 center, Vec3 x, Vec3 y, double r, double width, int rgb, double alpha) {
        for (int i = 0; i < 48; i++) {
            Vec3 a = radial(x, y, i*TURN/48), b = radial(x, y, (i+1)*TURN/48);
            m.strip(center.add(a.scale(r)), center.add(b.scale(r)), a.scale(-width), b.scale(-width), rgb, alpha, 0);
        }
    }
}
