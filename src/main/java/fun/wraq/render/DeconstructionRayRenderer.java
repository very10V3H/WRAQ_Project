package fun.wraq.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import fun.wraq.series.nether.equip.mana.DeconstructionRayS2CPacket;
import fun.wraq.series.nether.equip.mana.NetherSceptre;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DeconstructionRayRenderer {
    private record Beam(long lastTick, int tier) {}
    private record Burst(long tick, Vec3 center, int color) {}
    private static final Map<Integer, Beam> BEAMS = new HashMap<>();
    private static final ArrayDeque<Burst> BURSTS = new ArrayDeque<>();
    private static final float SIXTH = (float) (Math.PI / 3);
    private static final int CORE = 0xffe7ba;
    private static final int LIFE = 9;

    private static int tint(int tier) {
        return tier >= 2 ? 0xc446ff : tier == 1 ? 0xff2362 : 0xff3814;
    }

    public static void receive(DeconstructionRayS2CPacket packet) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        long tick = level.getGameTime();
        BEAMS.put(packet.caster(), new Beam(tick, packet.tier()));
        for (Vec3 point : packet.impacts()) {
            if (BURSTS.size() >= 64) BURSTS.removeFirst();
            BURSTS.addLast(new Burst(tick, point, tint(packet.tier())));
        }
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            BEAMS.clear();
            BURSTS.clear();
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        long tick = mc.level.getGameTime();
        BEAMS.values().removeIf(beam -> tick - beam.lastTick >= 4);
        while (!BURSTS.isEmpty() && tick - BURSTS.peekFirst().tick >= LIFE) BURSTS.removeFirst();
        if (BEAMS.isEmpty() && BURSTS.isEmpty()) return;

        float partial = event.getPartialTick();
        Vec3 camera = event.getCamera().getPosition();
        Matrix4f view = event.getPoseStack().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        try {
            Tesselator tess = Tesselator.getInstance();
            BufferBuilder buffer = tess.getBuilder();
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            for (var entry : BEAMS.entrySet()) {
                if (!(mc.level.getEntity(entry.getKey()) instanceof Player player)
                        || !player.isAlive() || player.isInvisibleTo(mc.player)
                        || player.distanceToSqr(camera) > 96 * 96) continue;
                Beam beam = entry.getValue();
                boolean local = player == event.getCamera().getEntity() && mc.options.getCameraType().isFirstPerson();
                float fade = Math.min(1f, (4 - (tick - beam.lastTick) - partial) / 3f);
                drawBeam(buffer, view, camera, player, local, beam.tier, partial, fade);
            }
            for (Burst burst : BURSTS) {
                if (burst.center.distanceToSqr(camera) > 64 * 64) continue;
                fragments(buffer, view, burst.center.subtract(camera), burst.color, (tick - burst.tick + partial) / LIFE);
            }
            tess.end();
        } finally {
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }
    }

    private static void drawBeam(BufferBuilder b, Matrix4f view, Vec3 camera, Player player,
                                 boolean local, int tier, float partial, float fade) {
        Vec3 forward = player.getViewVector(partial);
        double yaw = Math.toRadians(player.getViewYRot(partial));
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 up = right.cross(forward);
        int side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        Vec3 eye = local ? camera : player.getEyePosition(partial);
        Vec3 origin = eye.add(forward.scale(local ? 0.85 : 0.58))
                .add(right.scale(side * (local ? 0.31 : 0.36))).subtract(up.scale(local ? 0.21 : 0.32));
        Vec3 axis = eye.add(forward.scale(NetherSceptre.range(tier))).subtract(origin);
        Vec3 offset = origin.subtract(camera);
        // 局部 +Z 指向准星，沿轴绘制连续棱柱，侧视和正视都保留厚度。
        Matrix4f m = new Matrix4f(view).translate((float) offset.x, (float) offset.y, (float) offset.z)
                .rotateY((float) Math.atan2(axis.x, axis.z))
                .rotateX((float) -Math.atan2(axis.y, Math.hypot(axis.x, axis.z)));
        float time = (player.tickCount % 1200 + partial);
        float length = (float) axis.length();
        float radius = (0.035f + tier * 0.005f) * fade;
        int color = tint(tier);
        tube(b, m, length, radius * 3.8f, color, 0.055f * fade);
        tube(b, m, length, radius * 2.1f, color, 0.16f * fade);
        tube(b, m, length, radius, color, 0.42f * fade);
        tube(b, m, length, radius * 0.48f, CORE, 0.54f * fade);

        float spin = time * SIXTH / 10;
        float seal = (local ? 0.125f : 0.24f) * fade;
        ring(b, m, 0, seal, spin, color, fade);
        ring(b, m, 0.015f, seal * 0.74f, -spin, CORE, fade * 0.85f);
        for (int i = 0; i < 6; i++) {
            float angle = spin + i * SIXTH;
            float x = (float) Math.cos(angle) * seal, y = (float) Math.sin(angle) * seal;
            ring(b, new Matrix4f(m).translate(x, y, 0), 0, seal * 0.15f, -spin, CORE, fade);
        }
        // 每半秒从阵心发出一环，起点渐显、末端渐隐。
        for (float z = time % 10 * 0.46f; z < length; z += 4.6f) {
            float intensity = fade * Math.min(1, Math.min(z, length - z));
            float size = (0.14f + tier * 0.025f + z * 0.004f) * fade;
            ring(b, m, z, size, spin - z, color, intensity);
            ring(b, m, z, size * 0.82f, spin - z, CORE, intensity * 0.62f);
            tube(b, new Matrix4f(m).translate(0, 0, z), Math.min(0.12f, length - z),
                    size, color, intensity * 0.13f);
        }
    }

    private static void tube(BufferBuilder b, Matrix4f m, float length, float radius, int color, float alpha) {
        for (int i = 0; i < 6; i++) {
            float a = i * SIXTH;
            polar(b, m, a, radius, 0, color, alpha);
            polar(b, m, a + SIXTH, radius, 0, color, alpha);
            polar(b, m, a + SIXTH, radius, length, color, alpha);
            polar(b, m, a, radius, length, color, alpha);
        }
    }

    private static void ring(BufferBuilder b, Matrix4f m, float z, float r, float angle, int color, float alpha) {
        for (int i = 0; i < 6; i++) {
            float a = angle + i * SIXTH;
            polar(b, m, a, r, z, color, alpha);
            polar(b, m, a + SIXTH, r, z, color, alpha);
            polar(b, m, a + SIXTH, r * 0.89f, z, color, alpha);
            polar(b, m, a, r * 0.89f, z, color, alpha);
        }
    }

    private static void polar(BufferBuilder b, Matrix4f m, float angle, float radius, float z, int rgb, float alpha) {
        vertex(b, m, (float) Math.cos(angle) * radius, (float) Math.sin(angle) * radius, z, rgb, alpha);
    }

    private static void vertex(BufferBuilder b, Matrix4f m, float x, float y, float z, int rgb, float alpha) {
        b.vertex(m, x, y, z).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (255 * alpha)).endVertex();
    }

    private static void fragments(BufferBuilder b, Matrix4f view, Vec3 center, int color, float age) {
        float travel = 1 - (1 - age) * (1 - age);
        for (int i = 0; i < 9; i++) {
            float angle = i * 2.4f;
            float y = (i - 4) * 0.21f;
            float radius = (float) Math.sqrt(1 - y * y) * (0.18f + travel * 0.58f);
            Matrix4f m = new Matrix4f(view).translate((float) center.x, (float) center.y, (float) center.z)
                    .rotateY(angle).translate(0, y * travel + age * 0.27f, radius)
                    .rotateX(angle + age * 4).rotateZ(age * 5);
            float size = (1 - age) * 0.068f;
            for (int face = 0; face < 6; face++) {
                if (face == 4) m.rotateX((float) Math.PI / 2);
                if (face == 5) m.rotateX((float) Math.PI);
                int tint = face == 0 ? CORE : color;
                float alpha = (1 - age) * (face == 0 ? 0.85f : 0.42f);
                vertex(b, m, -size, -size, size, tint, alpha);
                vertex(b, m, size, -size, size, tint, alpha);
                vertex(b, m, size, size, size, tint, alpha);
                vertex(b, m, -size, size, size, tint, alpha);
                if (face < 4) m.rotateY((float) Math.PI / 2);
            }
        }
    }
}
