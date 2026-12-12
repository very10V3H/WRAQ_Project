package fun.wraq.render.gui.html;

import com.cinemamod.mcef.MCEF;
import com.cinemamod.mcef.MCEFBrowser;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import fun.wraq.common.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * AI-Generated, 2026-12-07
 * MCEF HTML GUI 原型界面：把 {@code mod://vmd/prototype/index.html} 渲染到全屏，
 * 物品图标由 Java 离屏渲染后注入页面，悬停 tooltip 由原版 Minecraft 绘制。
 * MCEF 是可选依赖，入口统一走 {@link #open(Minecraft)}。
 */
public class HtmlPrototypeScreen extends Screen {

    private static final Logger LOGGER = LoggerFactory.getLogger("vmd-html-prototype");

    /**
     * MCEF 的 {@code mod://} 协议会把 {@code mod://<modid>/<余下路径>} 映射为
     * {@code /assets/<modid>/html/<余下路径>}（见 {@code com.cinemamod.mcef.ModScheme}），
     * 所以这里不能再重复写一层 {@code html/}。
     */
    private static final String PAGE_URL = "mod://vmd/prototype/index.html";
    private static final String PAGE_RESOURCE = "/assets/vmd/html/prototype/index.html";

    // 与 index.html 中的布局常量保持一致（页面使用 absolute 布局，坐标单位是 GUI 像素）。
    private static final int GRID_X = 24;
    private static final int GRID_Y = 72;
    private static final int SLOT = 20;
    private static final int GAP = 2;
    private static final int COLS = 9;
    private static final int ROWS = 5;
    private static final int PANEL_BORDER = 1;
    private static final int PANEL_WIDTH = GRID_X * 2 + COLS * SLOT + (COLS - 1) * GAP;
    private static final int PANEL_HEIGHT = GRID_Y + ROWS * SLOT + (ROWS - 1) * GAP + 24;

    private final List<ItemStack> items = createItems();
    private final List<String> icons = new ArrayList<>();
    private MCEFBrowser browser;
    private boolean pageLoaded;
    private int pageTicks;
    private boolean textureProbed;
    private int textureWidth;
    private int textureHeight;

    public HtmlPrototypeScreen() {
        super(Component.literal("VMD HTML Prototype"));
    }

    /**
     * 按 F10 的入口：调用方（{@code KeyInput}）已确认 MCEF 模组已加载。
     */
    public static void open(Minecraft minecraft) {
        if (minecraft.screen != null) {
            return;
        }
        if (!MCEF.isInitialized()) {
            message(minecraft, "MCEF 尚未初始化（首次启动需要下载 CEF 运行时）");
            return;
        }
        minecraft.setScreen(new HtmlPrototypeScreen());
    }

    private static void message(Minecraft minecraft, String text) {
        if (minecraft.player != null) {
            minecraft.player.sendSystemMessage(Component.literal("[系统]").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(text).withStyle(ChatFormatting.WHITE)));
        }
    }

    /**
     * 解析页面地址：正常情况下使用 MCEF 的 {@code mod://} 协议；如果当前类加载器无法按 MCEF 的
     * 约定路径（{@code /assets/<modid>/html/...}，带前导斜杠）找到资源，则退化为 data URI。
     * 这样在 dev 环境和正式环境都能加载同一份自包含 HTML。
     */
    private static String resolvePageUrl() {
        // 原型/开发环境：把自包含 HTML 写成临时文件，用 file:// 加载。
        // CEF 会拒绝顶层 data: 导航；MCEF 的 mod:// 在 dev 下依赖 Forge 的 union FS，先绕过。
        try (InputStream in = HtmlPrototypeScreen.class.getResourceAsStream(PAGE_RESOURCE)) {
            if (in == null) {
                LOGGER.error("HTML prototype resource {} is missing", PAGE_RESOURCE);
                return PAGE_URL;
            }
            Path temp = Files.createTempFile("vmd-html-prototype-", ".html");
            Files.copy(in, temp, StandardCopyOption.REPLACE_EXISTING);
            temp.toFile().deleteOnExit();
            LOGGER.info("Loading HTML prototype from {}", temp.toUri());
            return temp.toUri().toString();
        } catch (IOException e) {
            LOGGER.error("Failed to read HTML prototype resource {}", PAGE_RESOURCE, e);
            return PAGE_URL;
        }
    }

    private static List<ItemStack> createItems() {
        return List.of(
                new ItemStack(Items.DIAMOND_SWORD),
                new ItemStack(Items.BOW),
                new ItemStack(Items.GOLDEN_APPLE),
                new ItemStack(Items.ENDER_PEARL),
                new ItemStack(Items.NETHERITE_INGOT),
                new ItemStack(Items.DIAMOND_PICKAXE),
                new ItemStack(ModItems.PLAIN_SWORD_0.get()),
                new ItemStack(ModItems.FOREST_SWORD_0.get()),
                new ItemStack(ModItems.SILVER_COIN.get()),
                new ItemStack(ModItems.SPIDER_SOUL.get()),
                new ItemStack(ModItems.VOLCANO_CORE.get()),
                new ItemStack(ModItems.IRON_HAMMER.get())
        );
    }

    @Override
    protected void init() {
        super.init();
        if (!MCEF.isInitialized()) {
            return;
        }
        if (browser == null) {
            browser = MCEF.createBrowser(resolvePageUrl(), true);
            if (icons.isEmpty()) {
                try {
                    icons.addAll(HtmlItemIcons.renderDataUris(items));
                } catch (RuntimeException e) {
                    LOGGER.error("Failed to render item icons for the VMD HTML prototype", e);
                }
            }
        }
        browser.resize((int) Math.round(width * guiScale()), (int) Math.round(height * guiScale()));
        browser.setFocus(true);
        injectPage();
    }

    @Override
    public void tick() {
        super.tick();
        if (browser == null) {
            return;
        }
        if (browser.isLoading()) {
            pageLoaded = false;
            pageTicks = 0;
            return;
        }
        if (!pageLoaded) {
            String url = browser.getURL();
            if (url == null || url.isEmpty() || "about:blank".equals(url)) {
                return;
            }
            pageLoaded = true;
        }
        // 页面刚就绪时 window.vmd 可能尚未定义，这里在头几秒内重复注入几次；setItems 自身是幂等的。
        pageTicks++;
        if (pageTicks == 1 || pageTicks == 10 || pageTicks == 20 || pageTicks == 40) {
            injectPage();
        }
        if (pageTicks == 60) {
            probeBrowserTexture();
        }
    }

    /**
     * 把视口尺寸与物品图标注入页面；页面用 {@code window.vmd} 做存在性防御。
     */
    private void injectPage() {
        if (browser == null) {
            return;
        }
        StringBuilder script = new StringBuilder("if (window.vmd) {");
        script.append("vmd.setViewport(").append(width).append(',').append(height)
                .append(',').append(guiScale()).append(");");
        script.append("vmd.setItems([");
        for (int i = 0; i < icons.size(); i++) {
            if (i > 0) {
                script.append(',');
            }
            script.append('"').append(icons.get(i)).append('"');
        }
        script.append("]);}");
        browser.executeJavaScript(script.toString(), "", 0);
    }

    /**
     * 一次性读取浏览器纹理的真实尺寸与像素内容，用来区分“页面没加载”和“纹理已画好但没显示”。
     */
    private void probeBrowserTexture() {
        if (textureProbed || browser == null) {
            return;
        }
        int textureId = browser.getRenderer().getTextureID();
        if (textureId == 0) {
            return;
        }
        textureProbed = true;
        GlStateManager._activeTexture(GL13.GL_TEXTURE0);
        GlStateManager._bindTexture(textureId);
        textureWidth = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
        textureHeight = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
        String url = browser.getURL();
        boolean hasDocument = browser.hasDocument();
        long pixels = (long) textureWidth * textureHeight;
        if (textureWidth <= 0 || textureHeight <= 0 || pixels > 16_000_000L) {
            LOGGER.info("Browser texture probe: {}x{} url={} hasDocument={}", textureWidth, textureHeight, url,
                    hasDocument);
            return;
        }
        NativeImage image = new NativeImage(NativeImage.Format.RGBA, textureWidth, textureHeight, false);
        try {
            image.downloadTexture(0, false);
            int step = Math.max(1, (int) Math.sqrt(pixels / 4096.0));
            int sampled = 0;
            int visible = 0;
            for (int y = 0; y < textureHeight; y += step) {
                for (int x = 0; x < textureWidth; x += step) {
                    sampled++;
                    if ((image.getPixelRGBA(x, y) >>> 24) != 0) {
                        visible++;
                    }
                }
            }
            LOGGER.info("Browser texture probe: {}x{} url={} hasDocument={} visiblePixels={}/{}", textureWidth,
                    textureHeight, url, hasDocument, visible, sampled);
        } catch (RuntimeException e) {
            LOGGER.error("Failed to read the MCEF browser texture", e);
        } finally {
            image.close();
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.fill(0, 0, this.width, this.height, 0xFF0D1117);
        if (browser == null || browser.getRenderer().getTextureID() == 0) {
            guiGraphics.drawCenteredString(font, Component.literal("正在启动 MCEF 浏览器…"),
                    width / 2, height / 2, 0xFFD9E2F0);
            return;
        }

        // GuiGraphics.fill/drawString 走的是批处理，要到 GameRenderer 在 Screen.render 返回后才统一 flush；
        // 这里必须先 flush，否则背景会盖住随后用立即模式绘制的浏览器纹理（表现为“只有深色底”）。
        guiGraphics.flush();
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShaderTexture(0, browser.getRenderer().getTextureID());

        // RenderType.gui() 的 NO_CULL 在 flush 的 clearRenderState 阶段会重新开启 GL_CULL_FACE，
        // 所以这里的四边形必须按逆时针（正面）顺序提交，否则会被背面剔除，表现为“只有深色底”。
        // 顶点顺序与 MCEF 示例一致：左下 -> 右下 -> 右上 -> 左上。
        RenderSystem.disableCull();
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.vertex(0.0D, height, 0.0D).uv(0.0F, 1.0F).endVertex();
        buffer.vertex(width, height, 0.0D).uv(1.0F, 1.0F).endVertex();
        buffer.vertex(width, 0.0D, 0.0D).uv(1.0F, 0.0F).endVertex();
        buffer.vertex(0.0D, 0.0D, 0.0D).uv(0.0F, 0.0F).endVertex();
        tesselator.end();
        RenderSystem.enableCull();

        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();

        ItemStack hovered = hoveredStack(mouseX, mouseY);
        if (hovered != null && !hovered.isEmpty()) {
            guiGraphics.renderTooltip(font, hovered, mouseX, mouseY);
        }
    }

    /**
     * 使用与页面完全相同的网格常量计算鼠标所在槽位，命中时返回该槽位的物品。
     */
    private ItemStack hoveredStack(double mouseX, double mouseY) {
        int panelX = (width - PANEL_WIDTH) / 2 + PANEL_BORDER;
        int panelY = (height - PANEL_HEIGHT) / 2 + PANEL_BORDER;
        int localX = (int) mouseX - panelX - GRID_X;
        int localY = (int) mouseY - panelY - GRID_Y;
        if (localX < 0 || localY < 0) {
            return null;
        }
        int cell = SLOT + GAP;
        int col = localX / cell;
        int row = localY / cell;
        if (col >= COLS || row >= ROWS || localX % cell >= SLOT || localY % cell >= SLOT) {
            return null;
        }
        int index = row * COLS + col;
        return index < items.size() ? items.get(index) : null;
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        if (browser != null) {
            browser.sendMouseMove(browserX(mouseX), browserY(mouseY));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (browser != null) {
            browser.sendMousePress(browserX(mouseX), browserY(mouseY), cefButton(button));
            browser.setFocus(true);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (browser != null) {
            browser.sendMouseRelease(browserX(mouseX), browserY(mouseY), cefButton(button));
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (browser != null) {
            browser.sendMouseMove(browserX(mouseX), browserY(mouseY));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (browser != null) {
            browser.sendMouseWheel(browserX(mouseX), browserY(mouseY), delta, 0);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_F10) {
            onClose();
            return true;
        }
        if (browser != null) {
            browser.sendKeyPress(keyCode, scanCode, modifiers);
            browser.setFocus(true);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (browser != null) {
            browser.sendKeyRelease(keyCode, scanCode, modifiers);
            browser.setFocus(true);
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (browser != null && codePoint != 0) {
            browser.sendKeyTyped(codePoint, modifiers);
            browser.setFocus(true);
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public void removed() {
        if (browser != null) {
            browser.close();
            browser = null;
        }
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private double guiScale() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft == null ? 1.0D : minecraft.getWindow().getGuiScale();
    }

    private int browserX(double guiX) {
        return (int) Math.round(guiX * guiScale());
    }

    private int browserY(double guiY) {
        return (int) Math.round(guiY * guiScale());
    }

    /**
     * GLFW 的鼠标键：0 左键、1 右键、2 中键；CEF 的约定是 0 左键、1 中键、2 右键。
     */
    private static int cefButton(int glfwButton) {
        return switch (glfwButton) {
            case GLFW.GLFW_MOUSE_BUTTON_LEFT -> 0;
            case GLFW.GLFW_MOUSE_BUTTON_MIDDLE -> 1;
            case GLFW.GLFW_MOUSE_BUTTON_RIGHT -> 2;
            default -> glfwButton;
        };
    }
}
