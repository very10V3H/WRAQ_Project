package fun.wraq.render.hud.main;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.registry.ModBlocks;
import fun.wraq.process.system.forge.ForgeEquipUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.List;

/**
 * AI-Generated, 2026-11-01
 * 准星选中锻造台方块时，在方块上方渲染区域名称与可锻造装备。
 */
@Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ForgingBlockHoverRenderer {

    private static final Minecraft mc = Minecraft.getInstance();
    private static final float TEXT_SCALE = 0.025f;
    private static final float ICON_SCALE = 0.42f;
    private static final float ICON_SPACING = 0.5f;
    private static final float NAME_Y = -0.5f;
    private static final float ITEM_BASE_Y = 0.12f;
    private static final int MAX_COLUMNS = 5;

    private ForgingBlockHoverRenderer() {
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        if (mc.player == null || mc.level == null || mc.screen != null || mc.options.hideGui) {
            return;
        }
        if (!(mc.hitResult instanceof BlockHitResult hitResult)) {
            return;
        }

        if (!mc.level.getBlockState(hitResult.getBlockPos()).is(ModBlocks.FORGING_BLOCK.get())) {
            return;
        }

        ForgeItem.Zone zone = ForgeEquipUtils.getZoneAt(
                hitResult.getBlockPos().getX() + 0.5, hitResult.getBlockPos().getY() + 0.5,
                hitResult.getBlockPos().getZ() + 0.5);
        Component zoneName = ForgeEquipUtils.getZoneName(zone);
        List<ItemStack> items = ForgeEquipUtils.getZoneItemList(zone);
        if (zone == null && items.isEmpty()) {
            return;
        }

        Vec3 cameraPos = event.getCamera().getPosition();
        double dx = hitResult.getBlockPos().getX() + 0.5 - cameraPos.x;
        double dy = hitResult.getBlockPos().getY() + 1.05 - cameraPos.y;
        double dz = hitResult.getBlockPos().getZ() + 0.5 - cameraPos.z;
        AABB bounds = new AABB(
                hitResult.getBlockPos().getX(), hitResult.getBlockPos().getY(),
                hitResult.getBlockPos().getZ(), hitResult.getBlockPos().getX() + 1,
                hitResult.getBlockPos().getY() + 3.5, hitResult.getBlockPos().getZ() + 1);
        if (!event.getFrustum().isVisible(bounds)) {
            return;
        }

        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffer = mc.renderBuffers().bufferSource();
        Vec3 blockCenter = new Vec3(
                hitResult.getBlockPos().getX() + 0.5,
                hitResult.getBlockPos().getY() + 1.05,
                hitResult.getBlockPos().getZ() + 0.5);
        Vec3 towardPlayer = mc.player.getEyePosition().subtract(blockCenter).normalize().scale(0.5);

        poseStack.pushPose();
        poseStack.translate(dx, dy, dz);
        poseStack.mulPose(mc.gameRenderer.getMainCamera().rotation());
        renderItems(poseStack, buffer, items);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(dx + towardPlayer.x, dy + towardPlayer.y, dz + towardPlayer.z);
        poseStack.mulPose(mc.gameRenderer.getMainCamera().rotation());
        renderName(poseStack, buffer, zoneName);
        poseStack.popPose();
        buffer.endBatch();
    }

    private static void renderName(PoseStack poseStack, MultiBufferSource buffer, Component name) {
        poseStack.pushPose();
        poseStack.translate(0, NAME_Y, 0);
        poseStack.scale(-TEXT_SCALE, -TEXT_SCALE, TEXT_SCALE);
        Matrix4f matrix = poseStack.last().pose();
        Font font = mc.font;
        font.drawInBatch(name, -font.width(name) / 2f, 0, 0xFFFFFFFF, false, matrix, buffer,
                Font.DisplayMode.SEE_THROUGH, 0, LightTexture.FULL_BRIGHT);
        poseStack.popPose();
    }

    private static void renderItems(PoseStack poseStack, MultiBufferSource buffer, List<ItemStack> items) {
        if (items.isEmpty()) {
            return;
        }
        int columns = Math.min(MAX_COLUMNS, items.size());
        for (int i = 0; i < items.size(); i++) {
            int row = i / columns;
            int column = i % columns;
            int columnsInRow = Math.min(columns, items.size() - row * columns);
            float x = (column - (columnsInRow - 1) / 2f) * ICON_SPACING;
            float y = ITEM_BASE_Y + row * ICON_SPACING;

            poseStack.pushPose();
            poseStack.translate(x, y, 0);
            poseStack.scale(ICON_SCALE, ICON_SCALE, ICON_SCALE);
            poseStack.mulPose(Axis.YP.rotationDegrees(180));
            mc.getItemRenderer().renderStatic(items.get(i), ItemDisplayContext.GROUND,
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    poseStack, buffer, mc.level, 0);
            poseStack.popPose();
        }
    }
}
