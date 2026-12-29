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

    static void draw(Mesh m, Vec3 x, Vec3 y, long now, float partial) {
        effects.removeIf(e -> now < e.start || now - e.start >= e.fx.duration());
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
                case BEAM -> beam(m, fx, d, side, up, t, mana);
                case ARROW -> crystalArrow(m, fx, p, d, side, up);
                default -> {}
            }
        }
    }

    private static void beam(Mesh m, SkillVisualS2CPacket fx, Vec3 d, Vec3 side, Vec3 up,
                             double t, int mana) {
        Vec3 origin = fx.from(), end = fx.to();
        double length = origin.distanceTo(end);
        if (length < .3) return;
        double along = m.camera().subtract(origin).dot(d);
        double cameraGap = origin.add(d.scale(along)).distanceTo(m.camera());
        double pulse = Math.sin(Math.PI * Math.pow(t, .62));
        double fade = 1 - t;
        // 轴向视角下，亮芯沿光轴两侧汇聚，宽度垂直于屏幕上的光轨。
        // 近距离也保留一段光束，避免起点越过落点后整条消失。
        if (cameraGap < fx.size() + .8 && along > -3 && along < length + 1) {
            double near = Math.min(length * .36, Math.max(.12, along + 1.35));
            double far = length - Math.min(.35, length * .12);
            double scale = Math.min(1, Math.max(.1, far - along) / 4);
            double strength = Math.sqrt(fade);
            double spread = Math.min(.58, .24 + .09 * fx.size()) * scale;
            for (int sign : new int[]{-1, 1}) {
                Vec3 start = origin.add(d.scale(near)).add(side.scale(sign*spread)).subtract(up.scale(.22*scale));
                Vec3 tip = origin.add(d.scale(far)).add(side.scale(sign*spread*.65));
                Vec3 normal = tip.subtract(start).cross(m.camera().subtract(start)).normalize();
                if (normal.lengthSqr() < .5) normal = up;
                double width = scale * (.035 + .075*pulse);
                Vec3 core = normal.scale(width*.18);
                Vec3 halo = normal.scale(width);
                m.strip(start.subtract(core), tip.subtract(core), core.scale(2), core.scale(2),
                        0xffceff, .83*strength, .83*strength);
                m.strip(start, tip, halo, halo, mana, .72*strength, 0);
                m.strip(start, tip, halo.reverse(), halo.reverse(), mana, .72*strength, 0);
                m.glow(tip, side.scale(spread*.45), up.scale(spread*.8), 0xff95fc, .78*strength);
            }
            return;
        }

        // 侧视保留亮芯和辉光；随镜头接近光轴降低亮度。
        double opacity = fade * Math.min(1, .45 + cameraGap / (fx.size()*2 + 1));
        double width = fx.size() * (.06 + .94*pulse);
        Vec3 start = origin.subtract(up.scale(.24));
        Vec3 span = end.subtract(start);
        for (int i = 0; i < 16; i++) {
            Vec3 a = radial(side, up, TURN*i/16);
            Vec3 b = radial(side, up, TURN*(i+1)/16);
            for (int layer = 1; layer <= 3; layer++) {
                double radius = width * (layer == 1 ? .095 : layer == 2 ? .32 : .62);
                double alpha = opacity * (layer == 1 ? .58 : layer == 2 ? .18 : .06);
                m.strip(start.add(a.scale(radius)), start.add(b.scale(radius)), span, span,
                        layer == 1 ? 0xffedff : mana, alpha, alpha);
            }
        }
        for (int i = 0; i < 3; i++) {
            Vec3 pos = start.lerp(end, (i+t)/3);
            ring(m, pos, side, up, width*.74, .035, 0xffccff, opacity*.48);
        }
    }

    private static void crystalArrow(Mesh m, SkillVisualS2CPacket fx, Vec3 tip, Vec3 d, Vec3 side, Vec3 up) {
        double distance = tip.distanceTo(m.camera());
        if (distance < .7 || d.lengthSqr() < .5) return;
        int color = CustomStyle.styleOfFlexible.getColor().getValue();
        // 斜向展示细长的菱形晶簇，尾部随视角下压，箭尖仍在真实碰撞位置。
        double axial = Math.abs(tip.subtract(m.camera()).normalize().dot(d));
        double tilt = .56 * Math.pow(axial, 5);
        Vec3 back = d.reverse().add(side.scale(.42*tilt)).subtract(up.scale(tilt)).normalize();
        Vec3 across = back.cross(up).normalize();
        Vec3 vertical = across.cross(back).normalize();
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
            Vec3 fin = tail.add(axis.scale(.23)).add(back.scale(.33*size));
            facet(m, tail.subtract(back.scale(1.05*size)), tail, fin, color, .72);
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
