package fun.wraq.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fun.wraq.entities.entities.skinmob.FrostIcicle;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** AI-Generated, 2026-12-18 */
public final class FrostIcicleRenderer extends EntityRenderer<FrostIcicle> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("minecraft", "textures/block/packed_ice.png");
    private static final int SIDES = 8;
    private static final Vec3[][] MESH = makeMesh();
    private static final int[] FACE_SHADE = {255, 218, 168, 185, 228, 244, 203, 178};

    public FrostIcicleRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(FrostIcicle entity, float yaw, float partialTick, PoseStack matrices,
                       MultiBufferSource buffers, int light) {
        matrices.pushPose();
        matrices.mulPose(new Quaternionf().rotationTo(new Vector3f(0, -1, 0), entity.direction()));
        float scale = entity.visualScale(partialTick);
        matrices.scale(scale, scale, scale);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        for (int side = 0; side < SIDES; side++) {
            int next = (side + 1) % SIDES;
            for (int band = 0; band < MESH.length - 1; band++) {
                Vec3 a = MESH[band][side];
                Vec3 b = MESH[band + 1][side];
                Vec3 c = MESH[band + 1][next];
                Vec3 d = MESH[band][next];
                Vec3 normal = band == MESH.length - 2
                        ? d.subtract(a).cross(b.subtract(a)).normalize()
                        : c.subtract(a).cross(b.subtract(a)).normalize();
                int shade = FACE_SHADE[side];
                emit(buffer, matrices.last(), a, normal, 0, band / 3.0F, shade, light);
                emit(buffer, matrices.last(), b, normal, 0, (band + 1) / 3.0F, shade, light);
                emit(buffer, matrices.last(), c, normal, 1, (band + 1) / 3.0F, shade, light);
                emit(buffer, matrices.last(), d, normal, 1, band / 3.0F, shade, light);
            }
        }
        matrices.popPose();
        super.render(entity, yaw, partialTick, matrices, buffers, light);
    }

    private static Vec3[][] makeMesh() {
        float[] heights = {0.78F, 0.46F, -0.05F, -1.10F};
        float[] radii = {0, 0.75F, 0.54F, 0};
        Vec3[][] points = new Vec3[heights.length][SIDES];
        for (int band = 0; band < heights.length; band++) {
            for (int side = 0; side < SIDES; side++) {
                double angle = side * Math.PI * 2 / SIDES;
                float bevel = (side % 2 == 0 || radii[band] == 0) ? 0 : -0.09F;
                points[band][side] = new Vec3(Math.cos(angle) * radii[band],
                        heights[band] + bevel, Math.sin(angle) * radii[band]);
            }
        }
        return points;
    }

    private static void emit(VertexConsumer buffer, PoseStack.Pose pose, Vec3 point, Vec3 normal,
                             float u, float v, int shade, int light) {
        buffer.vertex(pose.pose(), (float) point.x, (float) point.y, (float) point.z)
                .color(shade * 3 / 4, shade * 9 / 10, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                .normal(pose.normal(), (float) normal.x, (float) normal.y, (float) normal.z).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(FrostIcicle entity) {
        return TEXTURE;
    }
}
