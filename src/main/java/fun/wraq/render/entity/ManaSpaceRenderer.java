package fun.wraq.render.entity;

import fun.wraq.process.system.skill.skillv2.network.SkillVisualS2CPacket;
import fun.wraq.render.entity.IaijutsuRenderer.Mesh;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static fun.wraq.render.entity.IaijutsuRenderer.radial;

/** 崩碎和撕裂共用的空间切痕。除裂口暗部外均使用加色混合。 */
final class ManaSpaceRenderer {
    private static final Vec3 X = new Vec3(1, 0, 0), Y = new Vec3(0, 1, 0), Z = new Vec3(0, 0, 1);
    private static final double TURN = 2 * Math.PI;

    private static double unit(double value) {
        return Mth.clamp(value, 0, 1);
    }

    private static void streak(Mesh m, Vec3 a, Vec3 b, double width, int color, double alpha) {
        if (alpha < .01) return;
        Vec3 n = b.subtract(a).cross(m.camera().subtract(a)).normalize().scale(width);
        m.strip(a.subtract(n), b.subtract(n), n.scale(2), n.scale(2), color, alpha, alpha);
    }

    private static void crack(Mesh m, Vec3 a, Vec3 b, double width, int mana, double alpha) {
        crack(m, a, b, width, mana, 0xffdbff, alpha);
    }

    private static void crack(Mesh m, Vec3 a, Vec3 b, double width, int mana, int core, double alpha) {
        double near = Math.min(a.distanceTo(m.camera()), b.distanceTo(m.camera()));
        alpha *= unit((near - .65) / 2.1);
        streak(m, a, b, width * 3, mana, .37 * alpha);
        streak(m, a, b, width, core, alpha);
    }

    // 采样框与世界坐标轴对齐。每根主裂纹沿自身方向延伸至所在采样框的表面。
    static void fracture(Mesh m, SkillVisualS2CPacket fx, Vec3 d, Vec3 side, Vec3 up, double age, int mana) {
        if (age < 1 || age >= 7) return;
        int core = fx.kind() == SkillVisualS2CPacket.Kind.CASTLE_FRACTURE ? mana : 0xffdbff;
        int samples = (int) Math.round(fx.from().distanceTo(fx.to()));
        int groups = Math.min(samples, 3 + samples / 5);
        double radius = fx.size() / 2;
        int rays = radius >= 2.5 ? 6 : 4;
        double grow = unit((age - 1) / 1.4);
        double flash = unit(1 - Math.abs(age - 3.1) / 1.1);
        double fade = unit((7 - age) / 3);
        for (int i = 0; i < groups; i++) {
            int step = groups == 1 ? samples : 1 + Math.round(i * (samples - 1f) / (groups - 1));
            Vec3 center = fx.from().add(d.scale(step));
            for (int j = 0; j < rays; j++) {
                double phase = i * 2.4 + TURN * j / rays + .21 * Math.sin(13 * i + j);
                if (i % 2 == 0 && j % (rays / 2) == 0) phase = TURN * j / rays;
                Vec3 axis = radial(side, up, phase);
                double extent = radius / Math.max(Math.abs(axis.x), Math.max(Math.abs(axis.y), Math.abs(axis.z)));
                Vec3 tangent = d.cross(axis);
                // 第一人称沿光轴观察时，裂纹避开准星，保留光束中心。
                Vec3 prev = center.add(axis.scale(extent * .12 * grow));
                for (int k = 1; k <= 4; k++) {
                    double u = k / 4.0;
                    double bend = Math.sin(7.3 * i + 3.8 * k + j) * .14 * (1 - u);
                    Vec3 next = center.add(axis.scale(extent * u * grow)).add(tangent.scale(radius * bend * grow));
                    double alpha = (.42 + .53 * flash) * fade * (1 - .35 * u);
                    if (age < 4 || (i + j + k) % 3 != 0) {
                        crack(m, prev, next, .012 + .016 * flash, mana, core, alpha);
                        if (k == 2 || k == 3 && rays >= 5) {
                            Vec3 fork = next.add(tangent.scale((k == 2 ? .26 : -.16) * radius * grow));
                            crack(m, prev, fork, .009, mana, core, .65 * alpha);
                        }
                    }
                    prev = next;
                }
            }
        }
    }

    // 普通透明混合绘制不透光的内核；以镜头平面为基准，避免从侧面看裂口消失。
    static void slit(Mesh m, SkillVisualS2CPacket fx, Vec3 x, Vec3 y, double age, double pulse) {
        double open = unit(age / 4) * unit((fx.duration() - age) / 4);
        double alpha = unit((fx.to().distanceTo(m.camera()) - .6) / 2) * unit(open * 4);
        if (alpha <= 0) return;
        Vec3 axis = radial(y, x, Math.PI / 12), side = radial(x, y, -Math.PI / 12);
        double width = open * (.39 + .035 * Math.sin(age * .37) + .19 * pulse);
        Vec3 previous = fx.to().subtract(axis.scale(2));
        Vec3 last = Vec3.ZERO;
        for (int i = 1; i <= 32; i++) {
            double u = i / 16.0 - 1;
            double taper = 1 - Math.abs(u);
            Vec3 next = fx.to().add(axis.scale(u * 2))
                    .add(side.scale(.065 * taper * Math.sin(i * 2.7 + age * .19)));
            Vec3 half = side.scale(width * Math.pow(taper, .68) * (.94 + .08 * Math.sin(i * 3.7 - age * .26)));
            for (int sign = -1; sign <= 1; sign += 2) {
                Vec3 a = last.scale(sign), b = half.scale(sign);
                m.strip(previous, next, a, b, 0x100521, .95 * alpha, .78 * alpha);
                m.strip(previous.add(a), next.add(b), a.scale(-.48), b.scale(-.48),
                        0x851de9, .8 * alpha, 0);
                Vec3 rim = side.scale(sign * (.022 + .026 * pulse));
                m.strip(previous.add(a), next.add(b), rim.scale(6), rim.scale(6), 0xba34ff, alpha, 0);
                m.strip(previous.add(a), next.add(b), rim, rim, 0xffddff, alpha, .72 * alpha);
            }
            previous = next;
            last = half;
        }
        for (int i = 0; i < 12; i++) {
            double t = (age * .029 + i * .381) % 1;
            Vec3 pos = fx.to().add(axis.scale(1.7 * Math.sin(i * 7.9) * (1 - t)))
                    .add(side.scale(width * .6 * Math.cos(i * 5.7) * (1 - t)));
            m.glow(pos, side.scale(.024), axis.scale(.057), 0xeacaff, alpha * Math.sin(t * Math.PI));
        }
    }

    static void field(Mesh m, SkillVisualS2CPacket fx, double age, int mana) {
        Vec3 center = fx.from();
        double r = fx.size();
        double fade = unit(age / 3) * unit((fx.duration() - age) / 4);
        // 三条断弧都沿实际作用球面绘制，底圈略微抬高以避开地表。
        for (int i = 0; i < 3; i++) {
            Vec3 plane = i == 0 ? Z : radial(Z, Y, i == 1 ? .79 : -.79);
            Vec3 origin = i == 0 ? center.add(0, .04, 0) : center;
            for (int j = 0; j < 96; j++) {
                if (j % 8 >= 6) continue;
                double a = TURN * j / 96 + age * .008;
                Vec3 p = radial(X, plane, a), q = radial(X, plane, a + TURN / 96);
                m.strip(origin.add(p.scale(r)), origin.add(q.scale(r)), p.scale(-.09), q.scale(-.09),
                        0xe68aff, fade * (i == 0 ? .8 : .27), 0);
            }
        }
        for (int i = 0; i < 12; i++) {
            double t = (age * .036 + i / 12.0) % 1;
            double angle = i * 2.4 + age * .025;
            Vec3 prev = null;
            for (int j = 0; j <= 8; j++) {
                double u = unit(t - j * .026);
                Vec3 pos = center.lerp(fx.to(), u).add(radial(X, Z, angle + 1.8 * u).scale(r * (1 - u)))
                        .add(Y.scale(.65 * Math.sin(Math.PI * u) * (1 + Math.sin(i))));
                if (prev != null) streak(m, prev, pos, .016, mana, fade * (1 - j / 9.0) * Math.sin(Math.PI * t));
                prev = pos;
            }
        }
    }

    static void pulse(Mesh m, SkillVisualS2CPacket fx, Vec3 x, Vec3 y, double t, long start, int mana) {
        double angle = (start % 1000) * .37;
        double fade = 1 - t;
        for (int i = 0; i < 4; i++) {
            Vec3 dir = radial(X, Z, angle + i * TURN / 4);
            Vec3 middle = fx.from().add(dir.scale(.43 * fx.size())).add(0, .6 + i * .27, 0);
            Vec3 delta = radial(dir.cross(Y), Y, .43 * (i % 2 == 0 ? 1 : -1)).scale(.61 * fx.size());
            crack(m, middle.subtract(delta), middle.add(delta), .04 * fade, mana, .8 * fade);
        }
        for (Vec3 hit : fx.hits()) {
            Vec3 delta = radial(x, y, angle + hit.x + hit.z).scale(.85);
            crack(m, hit.subtract(delta), hit.add(delta), .055 * fade, mana, fade);
        }
    }
}
