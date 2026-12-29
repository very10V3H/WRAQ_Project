package fun.wraq.entities.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fun.wraq.projectiles.fist.SpiritBullet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * AI-Generated, 2026-12-12
 * 拳术「灵弹」的程序化青白法球渲染器。
 * <p>
 * 沿用 {@link ManaArrowSphereRenderer} 的同心球画法（{@code RenderType.lightning()} 加法混合），
 * 由外向内叠 6 层球面：外层偏青、半透明，内层接近纯白，自内向外叠加出「发光球体 + 光晕」的观感，
 * 与灵环 4 颗环绕灵弹同为青白色调。整体随 tick 做轻微呼吸脉冲，飞行拖尾由
 * {@link SpiritBullet#tick()} 生成的电火花粒子承担。
 * <p>
 * 这里不自定义 RenderType、不手动改 RenderSystem 状态：
 * {@code RenderType.lightning()} 自带加法混合与 {@code NO_CULL}，
 * 由 MultiBufferSource 统一 flush，不会破坏其它实体的渲染批次。
 */
public class SpiritBulletRenderer extends EntityRenderer<SpiritBullet> {

    private static final int SLICES = 18;
    private static final int STACKS = 12;
    private static final float BASE_SCALE = 0.115f;
    /** 外 → 内 */
    private static final float[] INTENSITIES = {0.10f, 0.14f, 0.19f, 0.25f, 0.32f, 0.40f};
    private static final float[] SCALES = {1.55f, 1.30f, 1.05f, 0.82f, 0.60f, 0.40f};
    /** 外圈青色 → 内圈白色 */
    private static final float[] RED = {0.42f, 0.50f, 0.60f, 0.72f, 0.86f, 0.96f};
    private static final float[] GREEN = {0.82f, 0.88f, 0.93f, 0.97f, 0.99f, 1.00f};
    private static final float[] BLUE = {1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f};

    public SpiritBulletRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(SpiritBullet entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        float pulse = 0.92F + 0.10F * Mth.sin((entity.tickCount + partialTick) * 0.55F);
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.lightning());
        for (int layer = 0; layer < INTENSITIES.length; layer++) {
            poseStack.pushPose();
            poseStack.translate(0, entity.getBbHeight() / 2, 0);
            float scale = BASE_SCALE * SCALES[layer] * pulse * entity.visualScale();
            poseStack.scale(scale, scale, scale);

            Matrix4f mat = poseStack.last().pose();
            float intensity = INTENSITIES[layer];
            float r = RED[layer];
            float g = GREEN[layer];
            float b = BLUE[layer];

            for (int stack = 0; stack < STACKS; stack++) {
                double phi1 = Math.PI * stack / STACKS;
                double phi2 = Math.PI * (stack + 1) / STACKS;

                for (int slice = 0; slice < SLICES; slice++) {
                    double theta1 = 2 * Math.PI * slice / SLICES;
                    double theta2 = 2 * Math.PI * (slice + 1) / SLICES;

                    double x1 = Math.sin(phi1) * Math.cos(theta1);
                    double y1 = Math.cos(phi1);
                    double z1 = Math.sin(phi1) * Math.sin(theta1);

                    double x2 = Math.sin(phi2) * Math.cos(theta1);
                    double y2 = Math.cos(phi2);
                    double z2 = Math.sin(phi2) * Math.sin(theta1);

                    double x3 = Math.sin(phi2) * Math.cos(theta2);
                    double y3 = Math.cos(phi2);
                    double z3 = Math.sin(phi2) * Math.sin(theta2);

                    double x4 = Math.sin(phi1) * Math.cos(theta2);
                    double y4 = Math.cos(phi1);
                    double z4 = Math.sin(phi1) * Math.sin(theta2);

                    consumer.vertex(mat, (float) x1, (float) y1, (float) z1)
                            .color(r, g, b, intensity).endVertex();
                    consumer.vertex(mat, (float) x2, (float) y2, (float) z2)
                            .color(r, g, b, intensity).endVertex();
                    consumer.vertex(mat, (float) x3, (float) y3, (float) z3)
                            .color(r, g, b, intensity).endVertex();
                    consumer.vertex(mat, (float) x4, (float) y4, (float) z4)
                            .color(r, g, b, intensity).endVertex();
                }
            }
            poseStack.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(SpiritBullet entity) {
        return null;
    }
}
