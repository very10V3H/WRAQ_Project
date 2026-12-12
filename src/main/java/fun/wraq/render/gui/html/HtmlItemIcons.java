package fun.wraq.render.gui.html;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * AI-Generated, 2026-12-07
 * 把 ItemStack 离屏渲染成 64x64 的透明 PNG，并转成 data URI 供 MCEF 页面使用。
 * 必须在客户端渲染线程调用（HtmlPrototypeScreen 在 Screen#init 中调用）。
 */
public final class HtmlItemIcons {

    public static final int ICON_SIZE = 64;

    private HtmlItemIcons() {
    }

    /**
     * 依次把每个 ItemStack 渲染到独立的离屏帧缓冲并读回，返回与入参顺序一致的
     * {@code data:image/png;base64,...} 列表。
     */
    public static List<String> renderDataUris(List<ItemStack> stacks) {
        Minecraft minecraft = Minecraft.getInstance();
        TextureTarget target = new TextureTarget(ICON_SIZE, ICON_SIZE, true, false);

        Matrix4f previousProjection = RenderSystem.getProjectionMatrix();
        VertexSorting previousSorting = RenderSystem.getVertexSorting();
        PoseStack modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.pushPose();
        modelViewStack.setIdentity();
        modelViewStack.translate(0.0F, 0.0F, -11000.0F);
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(
                new Matrix4f().setOrtho(0.0F, ICON_SIZE, ICON_SIZE, 0.0F, 1000.0F, 21000.0F),
                VertexSorting.ORTHOGRAPHIC_Z);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        Lighting.setupFor3DItems();

        MultiBufferSource.BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
        ItemRenderer itemRenderer = minecraft.getItemRenderer();
        PoseStack poseStack = new PoseStack();
        List<String> icons = new ArrayList<>(stacks.size());
        for (ItemStack stack : stacks) {
            target.bindWrite(true);
            RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 0.0F);
            RenderSystem.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
            poseStack.pushPose();
            poseStack.translate(ICON_SIZE / 2.0F, ICON_SIZE / 2.0F, 150.0F);
            poseStack.scale(ICON_SIZE, -ICON_SIZE, ICON_SIZE);
            BakedModel model = itemRenderer.getModel(stack, minecraft.level, minecraft.player, 0);
            itemRenderer.render(stack, ItemDisplayContext.GUI, false, poseStack, bufferSource,
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, model);
            poseStack.popPose();
            bufferSource.endBatch();
            icons.add("data:image/png;base64," + readPng(target));
        }

        modelViewStack.popPose();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(previousProjection, previousSorting);
        RenderSystem.clearColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        minecraft.getMainRenderTarget().bindWrite(true);
        target.destroyBuffers();
        return icons;
    }

    private static String readPng(TextureTarget target) {
        GlStateManager._activeTexture(GL13.GL_TEXTURE0);
        GlStateManager._bindTexture(target.getColorTextureId());
        NativeImage image = new NativeImage(NativeImage.Format.RGBA, ICON_SIZE, ICON_SIZE, false);
        try {
            // 第一个参数是 mipmap level（0），不是纹理 id；纹理已在上方绑定。
            image.downloadTexture(0, false);
            image.flipY();
            return Base64.getEncoder().encodeToString(image.asByteArray());
        } catch (Exception e) {
            throw new IllegalStateException("Failed to read item icon from framebuffer", e);
        } finally {
            image.close();
        }
    }
}
