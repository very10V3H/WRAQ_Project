package fun.wraq.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fun.wraq.entities.entities.MoonMirror;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** 双镜共用冠体，坐标以玩家头部的模型像素为单位，面朝 -Z。 */
final class ArtemisDiademLayer extends RenderLayer<MoonMirror, MoonMirrorRenderer.MirrorModel> {
    private static final RenderType METAL = RenderType.entityCutoutNoCull(
            new ResourceLocation("minecraft", "textures/block/snow.png"));
    private static final int DARK = 0, RIM = 1, BAND = 2, MOON = 3, GEM = 4, SPARK = 5;
    private static final int[] GOLD = {0x393052, 0xAC622C, 0xFFB941, 0xFFE58D, 0xFFCB41, 0xFFFBD8};
    private static final int[] SILVER = {0x292C60, 0x5864AF, 0xACBBFF, 0xE6F5FF, 0x57DFFF, 0xECFFFF};
    private static final List<Face> FACES = buildCrown();

    ArtemisDiademLayer(MoonMirrorRenderer parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, MoonMirror mob,
                       float swing, float amount, float partial, float age, float yaw, float pitch) {
        if (mob.isInvisible() || !getParentModel().head.visible) return;
        pose.pushPose();
        getParentModel().head.translateAndRotate(pose);
        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
        VertexConsumer out = buffers.getBuffer(METAL);
        int[] palette = mob.isSky() ? SILVER : GOLD;
        for (Face face : FACES) {
            int rgb = palette[face.material];
            int brightness = face.material >= GEM ? LightTexture.FULL_BRIGHT : light;
            for (Vec3 p : face.points) {
                out.vertex(pose.last().pose(), (float) p.x, (float) p.y, (float) p.z)
                        .color(rgb >> 16, rgb >> 8 & 255, rgb & 255, 255).uv(.5f, .5f)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(brightness)
                        .normal(pose.last().normal(), (float) face.normal.x, (float) face.normal.y,
                                (float) face.normal.z).endVertex();
            }
        }
        pose.popPose();
    }

    private record Face(int material, Vec3 normal, Vec3[] points) {
        Face(int material, Vec3 a, Vec3 b, Vec3 c, Vec3 d) {
            this(material, b.subtract(a).cross(c.subtract(a)).normalize(), new Vec3[]{a, b, c, d});
        }
    }

    private static List<Face> buildCrown() {
        List<Face> faces = new ArrayList<>();
        // 帽层外沿为 ±4.5，冠带绕过两侧，在额头中央向上收拢。
        for (int side : new int[]{-1, 1}) {
            Vec3 temple = new Vec3(side * 4.64, -5.78, -4.64);
            Vec3 joint = new Vec3(side * 3.10, -5.78, -4.68);
            Vec3 center = new Vec3(side * 1.12, -6.98, -4.72);
            band(faces, center, joint);
            band(faces, joint, temple);
            band(faces, temple, new Vec3(side * 4.64, -5.78, 4.64));
            jewel(faces, side * 3.10, -5.26, -4.81, .22, .61);
            jewel(faces, side * 4.54, -5.34, -4.77, .18, .43);
        }
        band(faces, new Vec3(-4.64, -5.78, 4.64), new Vec3(4.64, -5.78, 4.64));

        // 两条圆弧在尖端相交。中脊比内外缘再突出一些，形成金属切面。
        Vec3 center = new Vec3(0, -6.99, -4.86);
        double radius = 1.62, inner = 1.39, offset = .57, angle = -1.04;
        Vec3 inset = radial(center, angle, offset);
        double cross = (radius * radius - inner * inner + offset * offset) / (2 * offset);
        double start = Math.acos(cross / radius);
        double startInner = Math.acos((cross - offset) / inner);
        Vec3 outer = null, inside = null, ridge = null;
        for (int i = 0; i <= 24; i++) {
            double t = i / 24.0;
            Vec3 a = radial(center, angle + start + t * (2 * Math.PI - 2 * start), radius);
            Vec3 b = radial(inset, angle + startInner + t * (2 * Math.PI - 2 * startInner), inner);
            Vec3 mid = a.lerp(b, .5).add(0, 0, -.22 * Math.sin(t * Math.PI));
            if (outer != null) {
                faces.add(new Face(BAND, outer, a, mid, ridge));
                faces.add(new Face(MOON, ridge, mid, b, inside));
                faces.add(new Face(RIM, outer, outer.add(0, 0, .3), a.add(0, 0, .3), a));
                faces.add(new Face(RIM, inside, b, b.add(0, 0, .3), inside.add(0, 0, .3)));
                faces.add(new Face(BAND, outer.add(0, 0, .3), inside.add(0, 0, .3),
                        b.add(0, 0, .3), a.add(0, 0, .3)));
            }
            outer = a;
            inside = b;
            ridge = mid;
        }
        // 深色珐琅衬底遮住原有平面额饰，中央嵌入自发光四芒星。
        Vec3 base = center.add(0, 0, .14);
        for (int i = 0; i < 16; i++) {
            double theta = i * Math.PI / 8;
            faces.add(new Face(DARK, base, radial(base, theta, 1.44),
                    radial(base, theta + Math.PI / 8, 1.44), base));
        }
        jewel(faces, .32, -7.28, -5.03, .21, .85);
        jewel(faces, .32, -7.28, -5.06, .70, .20);
        return List.copyOf(faces);
    }

    private static Vec3 radial(Vec3 center, double angle, double radius) {
        return center.add(radius * Math.cos(angle), radius * Math.sin(angle), 0);
    }

    private static void band(List<Face> faces, Vec3 a, Vec3 b) {
        faces.add(new Face(BAND, a.add(0, -.16, 0), b.add(0, -.16, 0), b, a));
        faces.add(new Face(RIM, a, b, b.add(0, .15, 0), a.add(0, .15, 0)));
    }

    private static void jewel(List<Face> faces, double x, double y, double z, double w, double h) {
        Vec3 top = new Vec3(x, y - h, z), bottom = new Vec3(x, y + h, z);
        Vec3 left = new Vec3(x - w, y, z), right = new Vec3(x + w, y, z);
        Vec3 tip = new Vec3(x, y, z - .22);
        faces.add(new Face(SPARK, top, left, tip, top));
        faces.add(new Face(GEM, left, bottom, tip, left));
        faces.add(new Face(SPARK, bottom, right, tip, bottom));
        faces.add(new Face(GEM, right, top, tip, right));
        faces.add(new Face(GEM, top, right, bottom, left));
    }
}
