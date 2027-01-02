package fun.wraq.render.entity;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import fun.wraq.entities.entities.skinmob.IceKnight;
import fun.wraq.events.mob.instance.instances.element.IceInstance;
import fun.wraq.render.entity.IaijutsuRenderer.Mesh;
import fun.wraq.render.mobEffects.ModEffects;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Locale;

import static fun.wraq.entities.entities.skinmob.IceKnight.*;

@Mod.EventBusSubscriber(value = Dist.CLIENT)
public final class IceStormRenderer {
    private static final int ICE = CustomStyle.styleOfIce.getColor().getValue();
    private static final double TAU = Math.PI * 2;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private static IceKnight active() {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return null;
        var box = mc.player.getBoundingBox().inflate(SKILL_RANGE + 2);
        for (IceKnight knight : mc.level.getEntitiesOfClass(IceKnight.class, box)) {
            if (knight.canAffect(mc.player) && knight.stormAge() >= 0 && knight.stormAge() < STORM_END) return knight;
        }
        return null;
    }

    @SubscribeEvent
    public static void castBar(CustomizeGuiOverlayEvent.BossEventProgress e) {
        if (!e.getBossEvent().getName().getString().contains(IceInstance.mobName)) return;
        IceKnight knight = active();
        if (knight == null || knight.stormAge() >= CHANNEL) return;
        var g = e.getGuiGraphics();
        float remaining = CHANNEL - knight.stormAge() - e.getPartialTick();
        int x = e.getX() + 91, y = e.getY() + 8;
        String label = String.format(Locale.ROOT, "极寒风暴  %.1fs", Math.ceil(remaining / 2) / 10);
        g.drawCenteredString(Minecraft.getInstance().font, Component.literal(label).withStyle(CustomStyle.styleOfIce),
                x, y, 0xffffff);
        g.fill(x - 61, y + 10, x + 61, y + 15, 0xce09253b);
        g.fill(x - 60, y + 11, x - 60 + Math.round(120 * remaining / CHANNEL), y + 14, 0xff000000 | ICE);
        e.setIncrement(e.getIncrement() + 19);
    }

    @SubscribeEvent
    public static void frost(RenderGuiEvent.Post e) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.isAlive() || mc.options.hideGui) return;
        var chill = mc.player.getEffect(ModEffects.ICE_KNIGHT_CHILL.get());
        if (chill == null) return;
        var g = e.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        float strength = Mth.clamp(chill.getDuration() / (float) CHILL, 0, 1);
        int depth = Math.max(5, h / 18);
        for (int i = 0; i < depth; i++) {
            int color = (int)(90 * strength * (1 - i / (float) depth)) << 24 | ICE;
            g.fill(i, i, w - i, i + 1, color);
            g.fill(i, h - i - 1, w - i, h - i, color);
            g.fill(i, i, i + 1, h - i, color);
            g.fill(w - i - 1, i, w - i, h - i, color);
        }
        for (int i = 0; i < 24; i++) {
            int x = (i * 137 + 7) % w;
            int size = 3 + (i * 17 % depth);
            for (int j = 0; j < size; j++) {
                int half = (size - j) / 4;
                int y = i % 2 == 0 ? j : h - j - 1;
                g.fill(x - half, y, x + half + 1, y + 1, (int)(88 * strength) << 24 | 0xeaffff);
            }
        }
    }

    @SubscribeEvent
    public static void world(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        IceKnight knight = active();
        if (knight == null) return;
        double t = knight.stormAge() + e.getPartialTick();
        Vec3 center = knight.position().add(0, .12, 0);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        try {
            var tess = Tesselator.getInstance();
            var buffer = tess.getBuilder();
            var mesh = new Mesh(buffer, e.getPoseStack().last().pose(), e.getCamera().getPosition());
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            if (t < CHANNEL) {
                charge(mesh, center, t, Math.toRadians(knight.yBodyRot));
            } else {
                storm(mesh, center, t - CHANNEL);
            }
            tess.end();
        } finally {
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
        }
    }

    private static Vec3 radial(double angle, double radius) {
        return new Vec3(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
    }

    private static void ring(Mesh m, Vec3 center, double radius, double width, double alpha) {
        for (int i = 0; i < 96; i++) {
            Vec3 a = radial(i * TAU / 96, 1), b = radial((i + 1) * TAU / 96, 1);
            m.strip(center.add(a.scale(radius)), center.add(b.scale(radius)),
                    a.scale(-width), b.scale(-width), ICE, alpha, 0);
        }
    }

    static void frostWave(Mesh m, Vec3 origin, double radius, double t) {
        Vec3 center = origin.add(0, .09, 0);
        double fade = Math.min(1, (1 - t) * 3);
        double progress = Math.min(1, t * 1.35);
        double front = radius * (1 - Math.pow(1 - progress, 2));
        ring(m, center, front, Math.min(front, 1.6), .52 * fade);
        ring(m, center, front, Math.min(front, .09), .92 * fade);
        // 卷起的雪幕随冲击波向外推进，边缘分裂成冰晶。
        for (int i = 0; i < 12; i++) {
            double angle = i * TAU / 12 + .6 * t;
            Vec3 prev = null;
            for (int j = 0; j <= 12; j++) {
                double f = j / 12.0;
                double crest = Math.sin(Math.PI * f);
                Vec3 p = center.add(radial(angle + f * .56, front * (.75 + f * .25)))
                        .add(0, .35 * crest * progress, 0);
                if (prev != null) {
                    Vec3 lift = UP.scale((.4 + .22 * (i % 3)) * crest);
                    m.strip(prev, p, lift, lift, ICE, .55 * fade * crest, 0);
                    m.strip(prev, p, UP.scale(.06), UP.scale(.06), 0xeaffff, fade * crest, 0);
                }
                prev = p;
            }
        }
        for (int i = 0; i < 84; i++) {
            double a = i * 2.4 + t * .4;
            double height = Math.sin(Math.PI * t) * (.25 + (i % 8) * .16);
            Vec3 p = center.add(radial(a, front * (.45 + (i % 11) * .055))).add(0, height, 0);
            Vec3 edge = radial(a + Math.PI / 2, .04 + .018 * (i % 4));
            Vec3 tip = p.add(radial(a, .18)).add(0, .09 + .05 * (i % 4), 0);
            m.strip(p, tip, edge, Vec3.ZERO, 0xf4ffff, fade, .2 * fade);
            m.strip(p, tip, edge.scale(-1), Vec3.ZERO, ICE, fade, .1 * fade);
        }
    }

    private static void charge(Mesh m, Vec3 c, double t, double yaw) {
        double p = t / CHANNEL, spin = t * (.018 + .04 * p * p);
        double r = 3.2 * Math.min(1, .18 + t / 10);
        ring(m, c, r, .13, .95);
        ring(m, c, r * .84, .08, .8);
        ring(m, c, r, r, .12 + .35 * Math.pow(p, 10));
        Vec3 right = radial(yaw, 1), back = radial(yaw - Math.PI / 2, 1);
        for (int i = 0; i < 6; i++) {
            double a = i * TAU / 6;
            Vec3 arm = radial(a + spin, r * .78);
            Vec3 side = radial(a + spin + Math.PI / 2, .07);
            m.strip(c, c.add(arm), side, side, ICE, 1, .25);
            for (int sign : new int[]{-1, 1}) {
                m.strip(c.add(arm.scale(.48)), c.add(radial(a + spin + sign * .32, r * .56)),
                        side, side, ICE, 1, .25);
            }
            Vec3 mark = c.add(radial(a - spin, r * .96));
            m.strip(mark, c.add(radial(a - spin, r * .85)), radial(a - spin + 1.57, .14),
                    Vec3.ZERO, 0xffffff, .95, .4);
            // Crystal crown, one facet lights up on each half-second beat.
            double tilt = (i - 2.5) * .44;
            Vec3 axis = right.scale(Math.sin(tilt)).add(UP.scale(Math.cos(tilt)));
            Vec3 edge = right.scale(Math.cos(tilt)).add(UP.scale(-Math.sin(tilt))).scale(.21);
            Vec3 gem = c.add(back.scale(.55)).add(0, 1.05, 0).add(axis.scale(1.68 + .04 * Math.sin(t * .2 + i)));
            boolean lit = t >= i * 10;
            Vec3 tip = gem.add(axis.scale(.84)), base = gem.subtract(axis.scale(.51));
            Vec3 front = gem.subtract(back.scale(.15));
            for (int sign : new int[]{-1, 1}) {
                Vec3 flank = gem.add(edge.scale(sign));
                m.point(tip, ICE, .93);
                m.point(front, lit ? 0xffffff : 0x4489c8, .98);
                m.point(base, 0x268bea, .86);
                m.point(flank, lit ? ICE : 0x223b80, .85);
            }
            if (lit) m.glow(gem, edge.scale(2), axis, ICE, .46 + .4 * Math.pow(p, 12));
        }
        for (int i = 0; i < 54; i++) {
            double f = (t / 23 + i * .618) % 1;
            Vec3 pos = c.add(radial(i * 13 + f * 2, 4 * (1 - f))).add(0, f * 2.7, 0);
            m.glow(pos, right.scale(.08), UP.scale(.11), 0xffffff, Math.sin(f * Math.PI));
        }
    }

    private static void storm(Mesh m, Vec3 c, double age) {
        double fade = Math.min(1, (STORM_END - CHANNEL - age) / 9);
        double wave = (age % WAVE_INTERVAL) / WAVE_INTERVAL;
        double front = .8 + wave * SKILL_RANGE;
        ring(m, c, front, .6, fade * (1 - wave * .6));
        ring(m, c, front, Math.min(front, 4), .4 * fade);
        for (int i = 0; i < 12; i++) {
            double radius = 2.4 + i * 3.8;
            double spin = i * 2.4 + age * (.07 + .16 / (1 + i));
            Vec3 prev = null;
            for (int j = 0; j <= 64; j++) {
                double f = j / 64.0, a = spin + f * 4.5;
                double h = .72 + .54 * Math.sin(2 * a + age * .12) + f * (1.2 + i % 3);
                Vec3 next = c.add(radial(a, radius + Math.sin(a * 3) * .44)).add(0, h, 0);
                if (prev != null) {
                    double alpha = Math.sin(Math.PI * f) * fade;
                    Vec3 width = UP.scale(.75 * alpha);
                    m.strip(prev, next, width, width, ICE, .32 * alpha, 0);
                    m.strip(prev, next, UP.scale(.07), UP.scale(.07), 0xf2ffff, .84 * alpha, 0);
                }
                prev = next;
            }
        }
        if (age < 14) {
            for (int i = 0; i < 48; i++) {
                double a = i * 2.4;
                Vec3 pos = c.add(radial(a, 1 + age * (.18 + .06 * (i % 6))))
                        .add(0, 2 + age * (.06 * (i % 7) - .08) - age * age * .013, 0);
                Vec3 edge = radial(a + age * .4, .12);
                m.strip(pos, pos.add(0, .36, 0), edge, Vec3.ZERO, ICE, 1 - age / 14, .05);
            }
        }
        // Keep the airborne flakes local even at the edge of the encounter.
        Vec3 player = Minecraft.getInstance().player.position();
        for (int i = 0; i < 240; i++) {
            double a = i * 2.4 + age * .11;
            double height = 7 - (i * .73 + age * .24) % 8;
            Vec3 pos = player.add(radial(a, 1.5 + (i * .37 % 10))).add(0, height, 0);
            if (pos.distanceToSqr(c) > SKILL_RANGE * SKILL_RANGE) continue;
            Vec3 tail = pos.add(radial(a - 1.57, .22)).add(0, .12, 0);
            m.strip(pos, tail, UP.scale(.05), Vec3.ZERO, 0xffffff, fade * .92, 0);
        }
    }
}
