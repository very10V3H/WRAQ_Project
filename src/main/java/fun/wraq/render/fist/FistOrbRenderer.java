package fun.wraq.render.fist;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import fun.wraq.common.util.ClientUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.system.skill.skillv2.fist.FistCombat;
import fun.wraq.process.system.skill.skillv2.fist.FistNewSkillFinal0;
import fun.wraq.projectiles.fist.SpiritBullet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * AI-Generated, 2026-12-12
 * 拳术终极「灵环」4 颗环绕灵弹的客户端可视化。
 * <p>
 * <b>位置：</b>完全复用服务端 {@link FistNewSkillFinal0#getOrbPosition(Player, int, float)} 的公式
 * （眼睛为圆心、视线构造 right/up 基向量、半径 0.9 格、30°/70°/110°/150° 排布），
 * 并且眼睛/视线按 {@code partialTick} 插值，保证每帧连续、不随 20Hz 的逻辑 tick 抽搐；
 * 服务端发射点仍用 2 参版本，两端在 tick 边界上一致。
 * <p>
 * <b>状态：</b>只认 {@link ClientFistOrbState} 中由 {@code FistOrbStateS2CPacket} 下发的玩家；
 * 结束 tick 用 {@code ClientUtils.serverTick} 比较。玩家死亡 / 实体不在当前客户端维度 /
 * 维度不符 / 已过期时逐帧跳过并清理，不会残留渲染。
 * <p>
 * <b>绘制：</b>{@link RenderLevelStageEvent.Stage#AFTER_PARTICLES} 阶段，用
 * {@code fist_orb.png} 径向光晕画朝向相机的 billboard 四边形，加法混合
 * （{@code SRC_ALPHA, ONE}）。
 * <p>
 * <b>为什么每帧都重新 {@code disableCull()}：</b>1.20.1 的缓冲区 flush / clearState 会把
 * 背面剔除重新打开，本项目已经踩过这个坑；因此禁用剔除的调用放在「开始写入」和
 * 「flush 之前」两次，绘制完成后统一恢复 cull / depthMask / 混合函数。
 * <p>
 * <b>轮转下标：</b>服务端 {@link FistCombat#getNextOrbIndex(Player)} 的下标没有单独同步，
 * 客户端改为检测「离某颗灵弹最近的灵弹实体」来短暂增亮那颗球；没有检测到时 4 颗球统一亮度，
 * 不会因为不同步而报错或闪烁异常。
 */
@Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class FistOrbRenderer {

    private static final ResourceLocation ORB_TEXTURE =
            new ResourceLocation(Utils.MOD_ID, "textures/particle/fist_orb.png");

    /** 单颗光球的半边长（格） */
    private static final double ORB_HALF_SIZE = 0.22D;
    /** 超过该距离不再渲染（服务端广播范围 48，留一点余量） */
    private static final double MAX_RENDER_DISTANCE = 64.0D;
    /** 被灵弹「带走」时判定为刚轮到的距离（格） */
    private static final double HOT_RADIUS = 1.5D;
    /** 常亮强度 / 轮到时的强度 */
    private static final float BASE_ALPHA = 0.62F;
    private static final float HOT_ALPHA = 1.0F;

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        // 退出世界 / 换维度：丢弃所有残留状态，避免实体 id 复用时误渲染
        if (event.getLevel().isClientSide()) {
            ClientFistOrbState.clear();
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        Map<Integer, ClientFistOrbState.OrbState> states = ClientFistOrbState.getStates();
        if (states.isEmpty()) {
            return;
        }

        int now = ClientUtils.serverTick;
        // 过期、死亡、换维度、实体不在本维度的记录直接清掉
        states.entrySet().removeIf(entry -> now > entry.getValue().endTick());

        List<Vec3> positions = new ArrayList<>();
        List<Float> brightness = new ArrayList<>();
        List<Integer> ownerIds = new ArrayList<>();
        for (Map.Entry<Integer, ClientFistOrbState.OrbState> entry : states.entrySet()) {
            int playerId = entry.getKey();
            ClientFistOrbState.OrbState state = entry.getValue();
            if (state.dimension() != null && !state.dimension().equals(mc.level.dimension())) {
                continue;
            }
            Entity entity = mc.level.getEntity(playerId);
            if (!(entity instanceof Player player)) {
                continue;
            }
            if (!player.isAlive() || player.isDeadOrDying()) {
                states.remove(playerId);
                continue;
            }
            if (player.distanceToSqr(mc.player) > MAX_RENDER_DISTANCE * MAX_RENDER_DISTANCE) {
                continue;
            }
            // 刚发射的灵弹还停在环位附近 → 认为这颗球「刚被轮到」
            List<SpiritBullet> nearbyBullets =
                    mc.level.getEntitiesOfClass(SpiritBullet.class, player.getBoundingBox().inflate(3.0D));
            for (int i = 0; i < FistCombat.FINAL_ORB_COUNT; i++) {
                // 逐帧插值：眼睛位置与视线按 partialTick 插值，避免锚点 20Hz 跳动造成抽搐
                Vec3 pos = FistNewSkillFinal0.getOrbPosition(player, i, event.getPartialTick());
                if (!event.getFrustum().isVisible(
                        new AABB(pos.x - 0.4, pos.y - 0.4, pos.z - 0.4, pos.x + 0.4, pos.y + 0.4, pos.z + 0.4))) {
                    continue;
                }
                boolean hot = false;
                for (SpiritBullet bullet : nearbyBullets) {
                    if (bullet.position().distanceToSqr(pos) <= HOT_RADIUS * HOT_RADIUS) {
                        hot = true;
                        break;
                    }
                }
                positions.add(pos);
                brightness.add(hot ? HOT_ALPHA : BASE_ALPHA);
                ownerIds.add(playerId);
            }
        }
        if (positions.isEmpty()) {
            return;
        }

        Vec3 camPos = event.getCamera().getPosition();
        Quaternionf cameraRotation = event.getCamera().rotation();
        Vector3f right = new Vector3f(1.0F, 0.0F, 0.0F).rotate(cameraRotation);
        Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F).rotate(cameraRotation);
        PoseStack poseStack = event.getPoseStack();
        float time = now + event.getPartialTick();

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.depthMask(false);
        // 1.20.1：flush / clearState 会重新开启背面剔除，必须在写入前先关一次
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, ORB_TEXTURE);

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int i = 0; i < positions.size(); i++) {
            Vec3 pos = positions.get(i);
            float base = brightness.get(i);
            float pulse = 0.88F + 0.12F * (float) Math.sin(time * 0.30F + ownerIds.get(i) * 0.7F
                    + i * 1.3F);
            float alpha = base * pulse;
            float half = (float) (ORB_HALF_SIZE * (base > BASE_ALPHA ? 1.12F : 1.0F));
            poseStack.pushPose();
            poseStack.translate(pos.x - camPos.x, pos.y - camPos.y, pos.z - camPos.z);
            Matrix4f mat = poseStack.last().pose();
            appendBillboard(buffer, mat, right, up, half, alpha);
            poseStack.popPose();
        }
        // flush 之前再确认一次剔除状态，避免中途被其他渲染状态改回
        RenderSystem.disableCull();
        tesselator.end();

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    /**
     * 追加一个朝向相机的四边形：顶点为「球心 ± right*size ± up*size」，
     * right/up 由相机旋转四元数变换到世界空间。
     */
    private static void appendBillboard(BufferBuilder buffer, Matrix4f mat,
                                        Vector3f right, Vector3f up, float half, float alpha) {
        float r = 0.66F;
        float g = 0.93F;
        float b = 1.0F;
        float rx = right.x * half;
        float ry = right.y * half;
        float rz = right.z * half;
        float ux = up.x * half;
        float uy = up.y * half;
        float uz = up.z * half;
        vertex(buffer, mat, -rx - ux, -ry - uy, -rz - uz, r, g, b, alpha, 0.0F, 1.0F);
        vertex(buffer, mat, rx - ux, ry - uy, rz - uz, r, g, b, alpha, 1.0F, 1.0F);
        vertex(buffer, mat, rx + ux, ry + uy, rz + uz, r, g, b, alpha, 1.0F, 0.0F);
        vertex(buffer, mat, -rx + ux, -ry + uy, -rz + uz, r, g, b, alpha, 0.0F, 0.0F);
    }

    private static void vertex(BufferBuilder buffer, Matrix4f mat, float x, float y, float z,
                               float r, float g, float b, float a, float u, float v) {
        // 1.20.1 的 DefaultVertexFormat.POSITION_TEX_COLOR 元素顺序是 Position -> UV0 -> Color，
        // 必须先 uv 再 color；写成 color -> uv 会在 endVertex() 抛 "Not filled all elements of the vertex"。
        buffer.vertex(mat, x, y, z).uv(u, v).color(r, g, b, a).endVertex();
    }
}
