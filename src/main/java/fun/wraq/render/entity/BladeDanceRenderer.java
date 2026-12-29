package fun.wraq.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fun.wraq.process.system.skill.skillv2.network.SkillVisualS2CPacket;
import fun.wraq.render.entity.IaijutsuRenderer.Mesh;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

import static fun.wraq.process.system.skill.skillv2.network.SkillVisualS2CPacket.Kind.*;
import static fun.wraq.process.system.skill.skillv2.sword.SwordNewSkillFinal1.*;
import static fun.wraq.render.entity.IaijutsuRenderer.radial;

@Mod.EventBusSubscriber(value = Dist.CLIENT)
public final class BladeDanceRenderer {
    private static final Map<Integer, Cast> casts = new HashMap<>();
    private static final Vec3 X = new Vec3(1,0,0), Y = new Vec3(0,1,0), Z = new Vec3(0,0,1);
    private static final int[] ANGLES = {45, -45, 90, 180, 225, 135, -90, 0};

    private record Cut(Vec3 center, int index, long start, Vec3 axis, Vec3 normal) {}

    private static final class Cast {
        final AbstractClientPlayer player;
        Vec3 anchor;
        final long start;
        final List<Cut> cuts = new ArrayList<>();
        Vec3 center;
        long finish = -1;
        BladeShadow shadow;

        Cast(AbstractClientPlayer player, SkillVisualS2CPacket fx, long start) {
            this.player = player;
            this.start = start;
            this.anchor = fx.from();
            this.center = fx.to();
        }

        void hit(SkillVisualS2CPacket fx, long time) {
            center = fx.to();
            anchor = fx.from();
            int i = fx.duration();
            if (i == COUNT) {
                finish = time;
                return;
            }
            Vec3 across = radial(X, Z, Math.toRadians(ANGLES[i]));
            double tilt = (i % 2 == 0 ? 1 : -1) * (.12 + .14 * (i / 2));
            Vec3 axis = radial(across, Y, tilt);
            Vec3 normal = radial(radial(Y, across, -tilt), across.cross(Y), (i%4 - 1.5)*.53);
            cuts.add(new Cut(center, i, time, axis, normal));
        }
    }

    static void receive(SkillVisualS2CPacket fx) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        if (fx.kind() == BLADE_END) {
            casts.remove(fx.id());
        } else if (fx.kind() == BLADE_START && level.getEntity(fx.id()) instanceof AbstractClientPlayer p) {
            casts.put(fx.id(), new Cast(p, fx, level.getGameTime()));
        } else if (fx.kind() == BLADE_HIT && casts.containsKey(fx.id())) {
            casts.get(fx.id()).hit(fx, level.getGameTime());
        }
    }

    static boolean active() { return !casts.isEmpty(); }

    private static boolean hidden(int id) {
        Cast cast = casts.get(id);
        if (cast == null) return false;
        long age = cast.player.level().getGameTime() - cast.start;
        return cast.finish < 0 && age < RETURNED;
    }

    @SubscribeEvent public static void player(RenderPlayerEvent.Pre e) {
        if (hidden(e.getEntity().getId())) e.setCanceled(true);
    }

    @SubscribeEvent public static void hand(RenderHandEvent e) {
        var p = Minecraft.getInstance().player;
        if (p != null && hidden(p.getId())) e.setCanceled(true);
    }

    @SubscribeEvent public static void edges(RenderGuiEvent.Pre event) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || !mc.options.getCameraType().isFirstPerson()) return;
        Cast c = casts.get(mc.player.getId());
        if (c == null) return;
        float elapsed = mc.player.level().getGameTime() - c.start + event.getPartialTick();
        if (elapsed >= FINISH) return;
        var g = event.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        int shade = (int)(32 * Mth.clamp(elapsed / FIRST, 0, 1)) << 24;
        g.fill(0, 0, w, h, shade);
        if (c.cuts.isEmpty()) return;
        Cut hit = c.cuts.get(c.cuts.size()-1);
        float t = (mc.player.level().getGameTime() - hit.start + event.getPartialTick()) / INTERVAL;
        if (t < 0 || t >= 1) return;
        int side = hit.index % 2 == 0 ? 1 : -1;
        int slope = hit.index % 4 < 2 ? 1 : -1;
        int center = (int)(h * (.5 + slope*(t-.5)*.65));
        int length = Math.max(16, w / 8);
        for (int i = 0; i < length; i++) {
            float fade = (1-t)*(1-i/(float)length);
            int x = side > 0 ? i : w-1-i;
            int y = center - slope*i/2;
            int glow = (int)(90*fade) << 24 | IaijutsuClient.power();
            g.fillGradient(x, y-6, x+1, y, 0, glow);
            g.fill(x, y, x+1, y+1, (int)(165*fade) << 24 | 0xffe6ae);
        }
    }

    @SubscribeEvent public static void move(MovementInputUpdateEvent e) {
        Cast c = casts.get(e.getEntity().getId());
        if (c == null) return;
        int age = (int) (c.player.level().getGameTime() - c.start);
        if (age >= END) return;
        var input = e.getInput();
        float factor = movementFactor(age);
        input.leftImpulse *= factor;
        input.forwardImpulse *= factor;
        input.jumping = input.shiftKeyDown = false;
        c.player.setDeltaMovement(c.player.getDeltaMovement().multiply(factor, age < FIRST ? 1 : 0, factor));
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || casts.isEmpty()) return;
        var level = Minecraft.getInstance().level;
        casts.values().removeIf(c -> level == null || c.player.level() != level || c.player.isRemoved()
                || !c.player.isAlive() || level.getGameTime() - c.start >= END+5);
    }

    @SubscribeEvent public static void shadows(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || casts.isEmpty()) return;
        Vec3 camera = e.getCamera().getPosition();
        PoseStack pose = e.getPoseStack();
        for (Cast c : casts.values()) {
            float age = c.player.level().getGameTime() - c.start + e.getPartialTick();
            if (c.shadow == null) c.shadow = new BladeShadow(c.player);
            boolean firstPerson = c.player == e.getCamera().getEntity() && !e.getCamera().isDetached();
            if (!firstPerson && age < FIRST) {
                float t = Mth.clamp(age / FIRST, 0, 1);
                transition(pose, c, c.player.getPosition(e.getPartialTick()).subtract(camera),
                        t, -1, 1 - t*t*(3-2*t));
            }
            for (Cut cut : c.cuts) {
                boolean last = cut.index == COUNT-1;
                float elapsed = c.player.level().getGameTime() - cut.start + e.getPartialTick();
                float t = elapsed / (last ? INTERVAL : 5);
                if (t < 0) continue;
                if (t >= 1) {
                    if (last && hidden(c.player.getId())) {
                        float f = Mth.clamp((age - RETURN_START)/(RETURNED - RETURN_START), 0, 1);
                        float ease = f*f*(3-2*f);
                        Vec3 end = cut.center.subtract(cut.axis.scale(3.8)).subtract(0,.96,0);
                        Vec3 offset = end.lerp(c.anchor, ease).subtract(camera);
                        if (!firstPerson || offset.lengthSqr() > 4)
                            transition(pose, c, offset, ease, -2, .78f+.22f*ease);
                    }
                    continue;
                }
                Vec3 offset = cut.center.add(cut.axis.scale(3.8 - 7.6*t)).subtract(camera);
                if (offset.lengthSqr() < .7) continue;
                pose.pushPose();
                try {
                    pose.translate(offset.x, offset.y - .96 + .27*Math.sin(t*Math.PI), offset.z);
                    pose.mulPose(Axis.YP.rotation((float)Math.atan2(-cut.axis.x, -cut.axis.z)));
                    pose.mulPose(Axis.ZP.rotation((cut.index%4-1.5f)*.23f));
                    c.shadow.draw(pose, c.player, t, cut.index, last ? .78f : .78f*(1-t*t));
                } finally {
                    pose.popPose();
                }
            }
        }
    }

    private static void transition(PoseStack pose, Cast c, Vec3 offset, float t, int index, float alpha) {
        pose.pushPose();
        try {
            pose.translate(offset.x, offset.y, offset.z);
            pose.mulPose(Axis.YP.rotationDegrees(-c.player.yBodyRot));
            c.shadow.draw(pose, c.player, t, index, alpha);
        } finally {
            pose.popPose();
        }
    }

    static void draw(Mesh mesh, Vec3 x, Vec3 y, long now, float partial) {
        int fire = IaijutsuClient.power();
        for (Cast cast : casts.values()) {
            double age = now - cast.start + partial;
            if (age < FIRST) {
                double f = age/FIRST;
                ring(mesh, cast.player.getPosition(partial).add(0,.07,0), 2.1-1.7*f, .19, fire, 1);
                for (int i = 0; i < 4; i++) {
                    Vec3 a = x.scale(i%2 == 0 ? 1 : -1), b = y.scale(i<2 ? 1 : -1);
                    Vec3 p = cast.center.add(a.add(b).scale(1.15-.4*f));
                    mesh.strip(p, p.subtract(a.scale(.37)), b.scale(-.08), b.scale(-.08), fire, 1, .8);
                    mesh.strip(p, p.subtract(b.scale(.37)), a.scale(-.08), a.scale(-.08), fire, 1, .8);
                }
            }
            if (cast.finish >= 0) continue;
            double white = Mth.clamp((age-RETURNED)/(FINISH-RETURNED), 0, 1);
            for (Cut cut : cast.cuts) {
                double t = now - cut.start + partial;
                double flash = Math.max(0, 1-t/4);
                double flicker = .5 + .5*Math.sin(1.6*t + cut.index*2.4);
                double strength = .38 + .34*flicker + .55*flash + .4*white;
                double length = halfLength(cut);
                Vec3 normal = cut.normal;
                Vec3 center = cut.center;
                for (int i = -24; i < 24; i++) {
                    double a = i/24d, b = (i+1)/24d;
                    Vec3 p = center.add(cut.axis.scale(a*length));
                    Vec3 q = center.add(cut.axis.scale(b*length));
                    double taper = 1 - Math.pow((a+b)*.5, 2);
                    double w = taper*(.1+.55*flash);
                    Vec3 trail = normal.scale(-w);
                    mesh.strip(p, q, trail, trail, fire, strength, 0);
                    mesh.strip(p, q, trail.scale(-.43), trail.scale(-.43), 0xffae47, strength, 0);
                    Vec3 blade = normal.scale(.045*taper*(1+white+flash));
                    mesh.strip(p, q, blade, blade, 0xfff6de, strength, strength*.55);
                }
                if (flash > 0) {
                    mesh.glow(center, x.scale(1.8), y.scale(.12), 0xffecb5, flash);
                    mesh.glow(center, x.scale(.12), y.scale(1.8), 0xffecb5, flash);
                }
            }
        }
    }

    private static final int RIFT_TICKS = 4;

    private static double halfLength(Cut cut) {
        return cut.index%4 == 3 ? 5.2 : 4.25;
    }

    static boolean hasRifts(long now) {
        for (Cast c : casts.values()) {
            if (c.finish >= 0 && now - c.finish < RIFT_TICKS) return true;
        }
        return false;
    }

    // 普通透明混合保留暗色裂隙。两端和中线都固定在原剑痕上，只改变开口宽度。
    static void drawRifts(Mesh mesh, long now, float partial) {
        for (Cast cast : casts.values()) {
            if (cast.finish < 0) continue;
            double t = (now - cast.finish + partial) / RIFT_TICKS;
            if (t < 0 || t >= 1) continue;
            double opening = Math.sin(Math.PI * Math.pow(t, .64));
            double flash = Math.pow(Math.max(0, Math.cos(t * Math.PI * 3)), 2);
            double alpha = Math.min(1, (1-t)*3);
            for (Cut cut : cast.cuts) {
                Vec3 n = cut.axis.cross(mesh.camera().subtract(cut.center)).normalize();
                if (n.lengthSqr() < .5) n = cut.normal;
                Vec3 span = cut.axis.scale(halfLength(cut));
                Vec3 p = cut.center.subtract(span);
                Vec3 gap = Vec3.ZERO;
                for (int i = 1; i <= 32; i++) {
                    double u = i/16d - 1;
                    Vec3 q = cut.center.add(span.scale(u));
                    double taper = 1 - u*u;
                    double fracture = .82 + .18*Math.sin(i*31.7 + cut.index*9);
                    Vec3 next = n.scale(.19*opening*taper*fracture);
                    mesh.strip(p.subtract(gap), q.subtract(next), gap.scale(2), next.scale(2),
                            0x100a22, .96*alpha, .96*alpha);
                    double edge = (.028 + .068*flash)*alpha;
                    for (int sign = -1; sign <= 1; sign += 2) {
                        Vec3 a = p.add(gap.scale(sign)), b = q.add(next.scale(sign));
                        Vec3 glow = n.scale(sign*(edge + .18*opening));
                        mesh.strip(a, b, glow, glow, 0xff8426, .88*alpha, 0);
                        Vec3 rim = n.scale(sign*edge);
                        mesh.strip(a, b, rim, rim, 0xfff3db, alpha, (.38+.61*flash)*alpha);
                    }
                    p = q;
                    gap = next;
                }
            }
        }
    }

    private static void ring(Mesh mesh, Vec3 center, double radius, double width, int color, double alpha) {
        for (int i = 0; i < 72; i++) {
            Vec3 a = radial(X,Z,i*Math.PI/36), b = radial(X,Z,(i+1)*Math.PI/36);
            mesh.strip(center.add(a.scale(radius)), center.add(b.scale(radius)), a.scale(-width),
                    b.scale(-width), color, alpha, 0);
        }
    }
}
