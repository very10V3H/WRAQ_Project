package fun.wraq.render.entity;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import fun.wraq.process.system.skill.skillv2.network.IaijutsuS2CPacket;
import fun.wraq.projectiles.mana.swordair.SwordAir;
import fun.wraq.process.system.skill.skillv2.sword.IaijutsuWave;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(value = Dist.CLIENT)
public final class IaijutsuRenderer {
    private record Burst(IaijutsuS2CPacket fx, long start) {}
    private static final List<Burst> bursts = new ArrayList<>();
    private static final Map<AbstractClientPlayer, Vector3f> grips = new HashMap<>();

    // 原版和 Mo' Bends 都在主手物品绘制前提供握持矩阵。每帧仅消费一次，避免复用旧姿势。
    public static boolean captureGrip(AbstractClientPlayer player, PoseStack pose) {
        if (!IaijutsuClient.isSword(player)) return false;
        grips.put(player, pose.last().pose().getTranslation(new Vector3f()));
        return true;
    }

    static void clear() { bursts.clear(); grips.clear(); SkillVisualRenderer.clear(); }
    static void spawn(IaijutsuS2CPacket fx) {
        bursts.add(new Burst(fx, Minecraft.getInstance().level.getGameTime()));
    }

    record Mesh(VertexConsumer b, Matrix4f view, Vec3 camera) {
        void point(Vec3 p, int rgb, double alpha) {
            Vec3 v = p.subtract(camera);
            b.vertex(view, (float)v.x, (float)v.y, (float)v.z)
                    .color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255,
                            (int)(255 * Mth.clamp(alpha, 0, 1))).endVertex();
        }

        void strip(Vec3 a, Vec3 c, Vec3 offsetA, Vec3 offsetC, int color, double alpha, double edge) {
            point(a, color, alpha);
            point(c, color, alpha);
            point(c.add(offsetC), color, edge);
            point(a.add(offsetA), color, edge);
        }

        void glow(Vec3 center, Vec3 x, Vec3 y, int color, double alpha) {
            for (int i = 0; i < 16; i++) {
                Vec3 a = radial(x, y, i * Math.PI / 8);
                Vec3 c = radial(x, y, (i + 1) * Math.PI / 8);
                strip(center, center, a, c, color, alpha, 0);
            }
        }
    }

    static Vec3 radial(Vec3 x, Vec3 y, double angle) {
        return x.scale(Math.cos(angle)).add(y.scale(Math.sin(angle)));
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float partial = e.getPartialTick();
        long now = mc.level.getGameTime();
        bursts.removeIf(v -> now < v.start || now - v.start >= Math.max(6,
                v.fx.travel() / IaijutsuWave.speed(v.fx.ticks()) + 3));
        if (bursts.isEmpty() && grips.isEmpty() && !SkillVisualRenderer.active() && !BladeDanceRenderer.active()) {
            grips.clear();
            return;
        }
        var camera = e.getCamera();
        Vec3 x = new Vec3(new Vector3f(1, 0, 0).rotate(camera.rotation()));
        Vec3 y = new Vec3(new Vector3f(0, 1, 0).rotate(camera.rotation()));
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        try {
            var tess = Tesselator.getInstance();
            var b = tess.getBuilder();
            Mesh mesh = new Mesh(b, e.getPoseStack().last().pose(), camera.getPosition());
            boolean manaRifts = SkillVisualRenderer.prepareFrame(now);
            if (manaRifts || BladeDanceRenderer.hasRifts(now)) {
                RenderSystem.defaultBlendFunc();
                b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
                BladeDanceRenderer.drawRifts(mesh, now, partial);
                if (manaRifts) SkillVisualRenderer.drawRifts(mesh, x, y, now, partial);
                tess.end();
                RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            }
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            Matrix4f inverse = new Matrix4f(mesh.view()).invert();
            IaijutsuClient.holds.forEach((p, start) -> {
                double age = p.tickCount - start + partial;
                if (age < 4) return;
                double t = Math.min(age / 30, 1);
                Vector3f hand = grips.get(p);
                if (hand == null) return;
                Vec3 grip = mesh.camera().add(new Vec3(inverse.transformPosition(hand)));
                double r = .1 + .27*t;
                mesh.glow(grip, x.scale(r), y.scale(r), IaijutsuClient.power(), .25 + .7*t);
                mesh.glow(grip, x.scale(r*.3), y.scale(r*.3), 0xffe4ac, t);
                for (int i = 0; i < 8; i++) {
                    double f = (age * .08 + i * .37) % 1;
                    Vec3 spark = grip.add(radial(x, y, i*2.4 + age*.04).scale(.55*(1-f)));
                    mesh.glow(spark, x.scale(.026), y.scale(.026), IaijutsuClient.power(), f*t);
                }
                if (age >= 30 && age < 34) {
                    mesh.glow(grip, x.scale(.85), y.scale(.045), 0xffebba, (34-age)/4);
                    mesh.glow(grip, x.scale(.045), y.scale(.55), 0xffebba, (34-age)/4);
                }
            });
            for (Burst v : bursts) draw(mesh, v.fx, now - v.start + partial);
            SkillVisualRenderer.draw(mesh, x, y, now, partial);
            BladeDanceRenderer.draw(mesh, x, y, now, partial);
            tess.end();
        } finally {
            grips.clear();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }
    }

    private static void draw(Mesh mesh, IaijutsuS2CPacket fx, double age) {
        Vec3 dir = fx.direction().normalize(), side = IaijutsuWave.bladeAxis(dir), up = dir.cross(side);
        int orange = IaijutsuClient.power();
        if (age < 6) {
            // 扇环切线沿刀刃，内沿向施法者收束；略微倾出斩击面，使正面也能看到厚度。
            double radius = fx.radius() * 1.15;
            Vec3 outward = dir.scale(.92).add(up.scale(.392)).normalize();
            Vec3 pivot = fx.origin().add(dir.scale(fx.distance() - .05)).subtract(outward.scale(radius));
            for (int i = -32; i < 32; i++) {
                double u = i / 32d, v = (i + 1) / 32d;
                if (u > age * 1.8 - .45) break;
                Vec3 a = radial(outward, side, u * 1.08);
                Vec3 c = radial(outward, side, v * 1.08);
                Vec3 p = pivot.add(a.scale(radius)), q = pivot.add(c.scale(radius));
                double taper = 1 - Math.pow((u+v)*.5, 2);
                double alpha = (1-age/6) * Math.sqrt(taper);
                double width = radius * .42 * taper;
                mesh.strip(p, q, a.scale(-width), c.scale(-width), orange, alpha, 0);
                mesh.strip(p, q, a.scale(.13), c.scale(.13), orange, alpha, 0);
                mesh.strip(p, q, a.scale(-.09), c.scale(-.09), 0xffefcc, alpha, alpha);
            }
        }
        if (fx.travel() <= 0) return;
        double speed = IaijutsuWave.speed(fx.ticks());
        double fade = Math.max(0, age - fx.travel()/speed);
        if (fade >= 3) return;
        double distance = Math.min(fx.travel(), age * speed);
        Vec3 center = fx.origin().add(dir.scale(distance));
        drawCrescent(mesh, center, dir, side, distance, fade, IaijutsuWave.halfWidth(fx.ticks()),
                1, orange, 0xffefcf, 1);
    }

    public static void drawInfusedBlade(VertexConsumer buffer, Matrix4f pose, Vec3 dir,
                                        SwordAir.Slash slash, double age) {
        Vec3 left = IaijutsuWave.side(dir);
        Vec3 up = dir.cross(left);
        // 从持剑者视角，以挥剑起点为负端，向正端展开。
        Vec3 axis = switch (slash) {
            case FIRST -> left.scale(.5).subtract(up.scale(Math.sqrt(3) / 2));
            case SECOND -> left.scale(-Math.sqrt(3) / 2).subtract(up.scale(.5));
            case IAIJUTSU -> IaijutsuWave.bladeAxis(dir);
        };
        double scale = .8;
        drawCrescent(new Mesh(buffer, pose, Vec3.ZERO), Vec3.ZERO, dir, axis, age * 3, 0,
                IaijutsuWave.halfWidth(15) * scale, scale, 0xffffff, 0xffffff,
                slash == SwordAir.Slash.IAIJUTSU ? 1 : Math.min(1, age / 2));
    }

    private static void drawCrescent(Mesh mesh, Vec3 center, Vec3 dir, Vec3 side, double distance,
                                     double fade, double w, double scale, int color, int highlight,
                                     double sweep) {
        Vec3 up = dir.cross(side);
        for (int i = -32; i < 32; i++) {
            double u = i/32d, v = (i+1)/32d;
            if (u >= sweep * 2 - 1) break;
            double taper = 1 - Math.pow((u+v)*.5, 2);
            double alpha = Math.sqrt(taper) * (1 - fade/3);
            Vec3 offset = up.scale(fade * .13 * Math.sin(i*13.7));
            Vec3 p = center.add(side.scale(w*u)).add(dir.scale(-.35*w*u*u)).add(offset);
            Vec3 q = center.add(side.scale(w*v)).add(dir.scale(-.35*w*v*v)).add(offset);
            Vec3 tail = dir.scale(-Math.min(distance, w*.54*taper));
            Vec3 h = up.scale(.28 * scale * taper);
            mesh.strip(p, q, tail, tail, color, alpha*.8, 0);
            mesh.strip(p, q, h, h, color, alpha, 0);
            mesh.strip(p, q, h.reverse(), h.reverse(), color, alpha, 0);
            Vec3 edge = up.scale(.052 * scale * taper);
            mesh.strip(p.subtract(edge), q.subtract(edge), edge.scale(2), edge.scale(2), highlight, alpha, alpha);
        }
    }
}
