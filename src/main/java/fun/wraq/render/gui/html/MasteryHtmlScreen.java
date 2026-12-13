/** AI-Generated, 2026-12-13 */
package fun.wraq.render.gui.html;

import com.cinemamod.mcef.MCEF;
import com.cinemamod.mcef.MCEFBrowser;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import fun.wraq.networking.ModNetworking;
import fun.wraq.networking.misc.MasteryPackets.MasteryPresetRenameC2SPacket;
import fun.wraq.networking.misc.MasteryPackets.MasteryPresetSwitchC2SPacket;
import fun.wraq.networking.misc.MasteryPackets.MasteryRequestC2SPacket;
import fun.wraq.networking.misc.MasteryPackets.MasterySaveC2SPacket;
import fun.wraq.process.system.mastery.MasteryAllocation;
import fun.wraq.process.system.mastery.MasteryClientData;
import fun.wraq.process.system.mastery.MasteryData;
import fun.wraq.process.system.mastery.MasteryEffectId;
import fun.wraq.process.system.mastery.MasteryKeystones;
import fun.wraq.process.system.mastery.MasteryTree;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import org.cef.browser.CefBrowser;
import org.cef.browser.CefFrame;
import org.cef.browser.CefMessageRouter;
import org.cef.callback.CefQueryCallback;
import org.cef.handler.CefMessageRouterHandlerAdapter;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * AI-Generated, 2026-12-13
 *
 * <p>精通界面的 MCEF HTML 实现：数据与交互逻辑仍在 Java（与旧
 * {@code fun.wraq.render.gui.skills.MasteryScreen} 完全一致），渲染与命中检测由
 * {@code assets/vmd/html/mastery/index.html} 负责。</p>
 *
 * <p>通信架构见 {@code docs/mastery_html_gui.md}：</p>
 * <ul>
 *     <li>Java → 页面：{@code window.vmd.setViewport(...)} / {@code window.vmd.setState(json)}；</li>
 *     <li>页面 → Java：{@code window.cefQuery({request: "vmd-mastery:" + json})}，
 *     由挂在 {@code MCEF.getClient().getHandle()} 上的 {@link CefMessageRouter} 转回主线程；</li>
 *     <li>兜底：页面把命令写进 {@code location.hash}，这里每 tick 轮询 {@link MCEFBrowser#getURL()}。</li>
 * </ul>
 *
 * <p>MCEF 是可选依赖：本类只允许在「已确认 MCEF 已加载并初始化」的路径上被实例化
 * （入口 {@code MasteryScreen.tryOpen} 先检查 {@link #isReady()}）。</p>
 */
public class MasteryHtmlScreen extends Screen implements HtmlScreen {

    private static final Logger LOGGER = LoggerFactory.getLogger("vmd-mastery-html");
    /** 仅用于把状态 JSON 字符串转义成 JS 字符串字面量 */
    private static final Gson GSON = new Gson();

    private static final int TREE_COUNT = MasteryAllocation.TREE_COUNT;
    private static final int ROW_COUNT = MasteryAllocation.ROW_COUNT;
    /** 重命名弹窗、服务端都按 16 个字符截断 */
    private static final int PRESET_NAME_LIMIT = 16;

    private static final String PAGE_RESOURCE = "/assets/vmd/html/mastery/index.html";
    /**
     * MCEF 的 {@code mod://} 协议把 {@code mod://<modid>/<余下路径>} 映射为
     * {@code /assets/<modid>/html/<余下路径>}，所以这里不能再重复写一层 {@code html/}。
     */
    private static final String PAGE_URL = "mod://vmd/mastery/index.html";

    /** 页面命令前缀，与 index.html 中的约定一致 */
    private static final String COMMAND_PREFIX = "vmd-mastery:";
    private static final String FALLBACK_HASH = "#cmd=";

    /** CefMessageRouter 必须强引用，否则被 GC 后页面里的 cefQuery 会失效 */
    private static CefMessageRouter messageRouter;
    private static boolean messageRouterRegistered;
    /** 当前存活的精通界面，供查询回调回到主线程后分发 */
    private static MasteryHtmlScreen active;

    private final Screen parent;

    private MCEFBrowser browser;
    private boolean modelInitialized;
    private boolean pageReady;
    private int readyRetryTicks;
    private boolean stateDirty;

    /** 待提交的草稿与已保存基线 */
    private int[][] draft = MasteryAllocation.empty();
    private int[][] baseline = MasteryAllocation.empty();
    private final int[][] pendingRefund = new int[TREE_COUNT][ROW_COUNT];
    private int seenRevision = -1;

    private int selectedPresetPage = 0;
    private boolean pendingPresetSwitch;

    private boolean keystoneOpen;
    private int keystoneTree = -1;
    private int[][] keystoneBackup;

    private boolean warningOpen;
    private int warningCleared;

    private boolean renameOpen;
    private int renamePage = -1;

    private int noticeId;
    private String noticeText;

    /** 已处理的最大命令序号，用于 cefQuery / URL 两条通道去重 */
    private long lastCommandSeq = -1L;
    /** 上一次轮询到的带 #cmd= 的 URL，避免同一兜底命令重复处理 */
    private String lastPolledUrl;

    public MasteryHtmlScreen(Screen parent) {
        super(Component.literal("精通"));
        this.parent = parent;
    }

    /**
     * MCEF 是否已就绪。MCEF 是可选依赖：类缺失或尚未初始化（首次启动需要下载 CEF 运行时）
     * 时都必须安静地返回 false，不能把 {@link NoClassDefFoundError} 抛给调用方。
     */
    public static boolean isReady() {
        try {
            return MCEF.isInitialized();
        } catch (Throwable t) {
            return false;
        }
    }

    // ------------------------------------------------------------------
    // 生命周期
    // ------------------------------------------------------------------

    @Override
    protected void init() {
        super.init();
        if (!MCEF.isInitialized()) {
            return;
        }
        if (!modelInitialized) {
            draft = MasteryAllocation.copy(MasteryClientData.allocation);
            baseline = MasteryAllocation.copy(MasteryClientData.allocation);
            clearPendingRefund();
            seenRevision = MasteryClientData.revision;
            selectedPresetPage = MasteryClientData.activePresetPage;
            pendingPresetSwitch = false;
            keystoneOpen = false;
            keystoneTree = -1;
            keystoneBackup = null;
            warningOpen = false;
            warningCleared = 0;
            renameOpen = false;
            renamePage = -1;
            modelInitialized = true;
        }
        active = this;
        ModNetworking.sendToServer(new MasteryRequestC2SPacket());
        if (browser == null) {
            ensureMessageRouter();
            browser = MCEF.createBrowser(resolvePageUrl(), true);
            pageReady = false;
            readyRetryTicks = 0;
            stateDirty = true;
        }
        if (browser == null) {
            LOGGER.error("MCEF returned no browser for the mastery screen");
            return;
        }
        resizeBrowser();
        browser.setFocus(true);
        injectViewport();
    }

    /**
     * 解析页面地址：把自包含 HTML 写成临时文件，用 file:// 加载（CEF 拒绝顶层 data: 导航，
     * MCEF 的 mod:// 在 dev 环境下依赖 Forge 的 union FS）。资源缺失时退回 mod:// 协议。
     */
    private static String resolvePageUrl() {
        try (InputStream in = MasteryHtmlScreen.class.getResourceAsStream(PAGE_RESOURCE)) {
            if (in == null) {
                LOGGER.error("Mastery HTML resource {} is missing", PAGE_RESOURCE);
                return PAGE_URL;
            }
            Path temp = Files.createTempFile("vmd-mastery-html-", ".html");
            Files.copy(in, temp, StandardCopyOption.REPLACE_EXISTING);
            temp.toFile().deleteOnExit();
            LOGGER.info("Loading mastery HTML from {}", temp.toUri());
            return temp.toUri().toString();
        } catch (IOException e) {
            LOGGER.error("Failed to read mastery HTML resource {}", PAGE_RESOURCE, e);
            return PAGE_URL;
        }
    }

    /**
     * 把查询路由器挂到全局 CefClient 上，只注册一次。必须先于浏览器创建执行，
     * 否则页面加载完成时发的 {@code ready} 会丢失。
     */
    private static void ensureMessageRouter() {
        if (messageRouterRegistered) {
            return;
        }
        try {
            messageRouterRegistered = true;
            CefMessageRouter router = CefMessageRouter.create(
                    new CefMessageRouter.CefMessageRouterConfig("cefQuery", "cefQueryCancel"));
            router.addHandler(new QueryHandler(), true);
            MCEF.getClient().getHandle().addMessageRouter(router);
            messageRouter = router;
        } catch (Throwable t) {
            // 失败时允许下次打开界面重试
            messageRouterRegistered = false;
            messageRouter = null;
            LOGGER.error("Failed to register the MCEF mastery message router", t);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (browser == null) {
            return;
        }
        pollFallbackCommand();
        syncDraftFromCache();
        if (!pageReady) {
            // 页面就绪前的重试注入：加载中不刷，加载完成后的 1 秒内按 tick 重试，
            // 之后降频到每 2 秒一次（防止 ready 丢失后界面永远空白）。
            // executeJavaScript 自身对 window.vmd 做存在性判断，未就绪时是空操作。
            if (browser.isLoading()) {
                readyRetryTicks = 0;
                return;
            }
            readyRetryTicks++;
            if (readyRetryTicks <= 20 || readyRetryTicks % 40 == 0) {
                pushState();
            }
            return;
        }
        if (stateDirty) {
            pushState();
        }
    }

    /**
     * 同步服务端 revision：只有没有脏草稿（或正在等待精通页切换）时才整体重置。
     */
    private void syncDraftFromCache() {
        if (seenRevision == MasteryClientData.revision) {
            return;
        }
        seenRevision = MasteryClientData.revision;
        if (!isDirty() || pendingPresetSwitch) {
            draft = MasteryAllocation.copy(MasteryClientData.allocation);
            baseline = MasteryAllocation.copy(MasteryClientData.allocation);
            clearPendingRefund();
            selectedPresetPage = MasteryClientData.activePresetPage;
            pendingPresetSwitch = false;
            stateDirty = true;
        }
    }

    @Override
    public void removed() {
        if (browser != null) {
            browser.close();
            browser = null;
        }
        if (active == this) {
            active = null;
        }
        super.removed();
    }

    @Override
    public void onClose() {
        if (parent != null && parent != this) {
            this.minecraft.setScreen(parent);
        } else {
            super.onClose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------
    // 渲染
    // ------------------------------------------------------------------

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // 页面背景是透明的：这里画与旧精通界面相同的浅蓝灰压暗层，
        // 面板四周能透出游戏画面；浏览器纹理未就绪时也不会出现黑色残影。
        guiGraphics.fillGradient(0, 0, this.width, this.height, 0xAA7E9BB8, 0xCCB8CBDD);
        if (browser == null || browser.getRenderer().getTextureID() == 0) {
            guiGraphics.drawCenteredString(font, Component.literal("正在启动 MCEF 浏览器…"),
                    width / 2, height / 2, 0xFF1E2D44);
            return;
        }

        // GuiGraphics.fill/drawString 走的是批处理，要到 Screen.render 返回后才统一 flush；
        // 必须先 flush，否则背景会盖住随后用立即模式绘制的浏览器纹理。
        guiGraphics.flush();
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShaderTexture(0, browser.getRenderer().getTextureID());

        // RenderType.gui() 的 NO_CULL 在 flush 的 clearRenderState 阶段会重新开启 GL_CULL_FACE，
        // 所以四边形必须按逆时针（正面）顺序提交，否则会被背面剔除。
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
    }

    // ------------------------------------------------------------------
    // 输入（全部转发给页面，命中检测由 HTML 完成）
    // ------------------------------------------------------------------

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
        if (renameOpen) {
            // 重命名弹窗打开时除 ESC 外全部交给页面，保证输入框（退格、方向键）可用。
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                closeRename();
                stateDirty = true;
                return true;
            }
            forwardKeyPress(keyCode, scanCode, modifiers);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            // ESC 先关弹窗，再关界面
            if (warningOpen) {
                warningOpen = false;
                stateDirty = true;
                return true;
            }
            if (keystoneOpen) {
                closeKeystone(false);
                stateDirty = true;
                return true;
            }
            onClose();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_E) {
            onClose();
            return true;
        }
        forwardKeyPress(keyCode, scanCode, modifiers);
        return true;
    }

    private void forwardKeyPress(int keyCode, int scanCode, int modifiers) {
        if (browser != null) {
            browser.sendKeyPress(keyCode, scanCode, modifiers);
            browser.setFocus(true);
        }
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

    // ------------------------------------------------------------------
    // 页面通信：Java → 页面
    // ------------------------------------------------------------------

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
     * GLFW 鼠标键：0 左键、1 右键、2 中键；CEF 的约定是 0 左键、1 中键、2 右键。
     */
    private static int cefButton(int glfwButton) {
        return switch (glfwButton) {
            case GLFW.GLFW_MOUSE_BUTTON_LEFT -> 0;
            case GLFW.GLFW_MOUSE_BUTTON_MIDDLE -> 1;
            case GLFW.GLFW_MOUSE_BUTTON_RIGHT -> 2;
            default -> glfwButton;
        };
    }

    private void resizeBrowser() {
        if (browser == null) {
            return;
        }
        browser.resize((int) Math.round(width * guiScale()), (int) Math.round(height * guiScale()));
    }

    private void injectViewport() {
        if (browser == null) {
            return;
        }
        browser.executeJavaScript("if(window.vmd){vmd.setViewport(" + width + "," + height + ","
                + guiScale() + ");}", "", 0);
    }

    /**
     * 推送完整状态：视口 + 状态 JSON 字符串（页面内部 JSON.parse）。
     */
    private void pushState() {
        if (browser == null) {
            return;
        }
        String state = buildStateJson();
        // executeJavaScript 需要的是合法 JS 字面量；这里把 JSON 字符串再转义一层。
        String literal = GSON.toJson(state);
        browser.executeJavaScript("if(window.vmd){vmd.setViewport(" + width + "," + height + ","
                + guiScale() + ");vmd.setState(" + literal + ");}", "", 0);
        stateDirty = false;
    }

    /**
     * 按契约第 3 节组织完整状态 JSON。
     */
    private String buildStateJson() {
        JsonObject state = new JsonObject();
        state.addProperty("synced", MasteryClientData.synced);
        state.addProperty("total", MasteryClientData.total);
        state.addProperty("used", draftUsed());
        state.addProperty("available", draftAvailable());
        state.addProperty("dirty", isDirty());
        state.addProperty("page", selectedPresetPage);

        JsonArray pages = new JsonArray();
        for (int page = 0; page < MasteryData.PRESET_COUNT; page++) {
            pages.add(MasteryClientData.presetName(page));
        }
        state.add("pages", pages);

        state.addProperty("treeCount", TREE_COUNT);

        JsonArray rows = new JsonArray();
        for (int row = 0; row < ROW_COUNT; row++) {
            JsonObject entry = new JsonObject();
            entry.addProperty("name", MasteryAllocation.rowName(row));
            entry.addProperty("cap", MasteryAllocation.rowCap(row));
            entry.addProperty("nodes", MasteryAllocation.rowNodeCount(row));
            rows.add(entry);
        }
        state.add("rows", rows);

        JsonArray trees = new JsonArray();
        for (int treeIndex = 0; treeIndex < TREE_COUNT; treeIndex++) {
            MasteryTree tree = MasteryTree.byIndex(treeIndex);
            int[] points = draft[treeIndex];
            JsonObject treeJson = new JsonObject();
            treeJson.addProperty("name", tree.getDisplayName());
            treeJson.addProperty("sigil", tree.getSigil());
            treeJson.addProperty("color", HtmlTextRuns.hex(tree.getColor()));
            treeJson.addProperty("deep", HtmlTextRuns.hex(tree.getDeepColor()));
            treeJson.addProperty("nameColor", HtmlTextRuns.hex(tree.getNameColor()));
            treeJson.addProperty("desc", tree.getDescription());
            JsonArray pointArray = new JsonArray();
            for (int i = 0; i < MasteryAllocation.NODES_PER_TREE; i++) {
                pointArray.add(points[i]);
            }
            treeJson.add("points", pointArray);
            treeJson.addProperty("total", MasteryAllocation.treeTotal(points));
            treeJson.addProperty("cap", MasteryAllocation.TREE_CAP);

            int keystoneTotal = MasteryAllocation.rowTotal(points, ROW_COUNT - 1);
            int selected = selectedKeystoneIndex(points, tree);
            JsonObject keystone = new JsonObject();
            keystone.addProperty("name",
                    keystoneTotal > 0 ? MasteryKeystones.name(tree, selected) : "");
            keystone.addProperty("selected", keystoneTotal > 0 ? selected : 0);
            treeJson.add("keystone", keystone);
            trees.add(treeJson);
        }
        state.add("trees", trees);

        JsonObject nodes = new JsonObject();
        for (int treeIndex = 0; treeIndex < TREE_COUNT; treeIndex++) {
            int[] points = draft[treeIndex];
            for (int row = 0; row < ROW_COUNT - 1; row++) {
                int count = MasteryAllocation.rowNodeCount(row);
                for (int node = 0; node < count; node++) {
                    int allocated = points[MasteryAllocation.index(row, node)];
                    MasteryEffectId effect = MasteryEffectId.at(treeIndex, row, node);
                    JsonObject nodeJson = new JsonObject();
                    nodeJson.addProperty("name", effect != null
                            ? effect.displayName() : MasteryAllocation.nodeName(row, node));
                    nodeJson.addProperty("alloc", allocated);
                    if (effect != null) {
                        nodeJson.add("desc", HtmlTextRuns.lines(effect.description(allocated)));
                    } else {
                        List<Component> desc = new ArrayList<>();
                        desc.add(Component.literal("效果：按路径总点数换算（详见身份卡）")
                                .withStyle(ChatFormatting.GRAY));
                        nodeJson.add("desc", HtmlTextRuns.lines(desc));
                    }
                    nodes.add(treeIndex + "-" + row + "-" + node, nodeJson);
                }
            }
        }
        state.add("nodes", nodes);

        JsonObject keystones = new JsonObject();
        int keystoneCap = MasteryAllocation.rowCap(ROW_COUNT - 1);
        for (int treeIndex = 0; treeIndex < TREE_COUNT; treeIndex++) {
            MasteryTree tree = MasteryTree.byIndex(treeIndex);
            int[] points = draft[treeIndex];
            JsonObject entry = new JsonObject();
            entry.addProperty("selected", selectedKeystoneIndex(points, tree));
            JsonArray options = new JsonArray();
            int count = MasteryKeystones.count(tree);
            for (int i = 0; i < count; i++) {
                int allocated = points[MasteryAllocation.index(ROW_COUNT - 1, i)];
                MasteryEffectId effect = MasteryKeystones.effect(tree, i);
                JsonObject option = new JsonObject();
                option.addProperty("name", MasteryKeystones.name(tree, i));
                option.addProperty("alloc", allocated);
                // 与旧界面一致：未选择时按本排上限展示档位
                int shownLevel = allocated > 0 ? allocated : keystoneCap;
                option.add("desc", effect != null
                        ? HtmlTextRuns.lines(effect.description(shownLevel)) : new JsonArray());
                options.add(option);
            }
            entry.add("options", options);
            keystones.add(String.valueOf(treeIndex), entry);
        }
        state.add("keystones", keystones);

        JsonObject modal = new JsonObject();
        JsonObject keystoneModal = new JsonObject();
        keystoneModal.addProperty("open", keystoneOpen);
        keystoneModal.addProperty("tree", Math.max(0, keystoneTree));
        modal.add("keystone", keystoneModal);
        JsonObject warning = new JsonObject();
        warning.addProperty("open", warningOpen);
        warning.addProperty("cleared", warningCleared);
        modal.add("warning", warning);
        JsonObject rename = new JsonObject();
        int renameTarget = Math.max(0, renameOpen ? renamePage : selectedPresetPage);
        rename.addProperty("open", renameOpen);
        rename.addProperty("page", renameTarget);
        rename.addProperty("name", MasteryClientData.presetName(renameTarget));
        modal.add("rename", rename);
        state.add("modal", modal);

        if (noticeText != null) {
            JsonObject notice = new JsonObject();
            notice.addProperty("id", noticeId);
            notice.addProperty("text", noticeText);
            state.add("notice", notice);
        } else {
            state.add("notice", JsonNull.INSTANCE);
        }
        return state.toString();
    }

    // ------------------------------------------------------------------
    // 页面通信：页面 → Java
    // ------------------------------------------------------------------

    /**
     * cefQuery 回调（任意 CEF 线程）。
     */
    private static final class QueryHandler extends CefMessageRouterHandlerAdapter {
        @Override
        public boolean onQuery(CefBrowser cefBrowser, CefFrame frame, long queryId,
                               String request, boolean persistent, CefQueryCallback callback) {
            if (request == null || !request.startsWith(COMMAND_PREFIX)) {
                return false;
            }
            String json = request.substring(COMMAND_PREFIX.length());
            Minecraft.getInstance().execute(() -> {
                MasteryHtmlScreen screen = active;
                if (screen != null) {
                    screen.onCommand(json);
                }
            });
            callback.success("ok");
            return true;
        }
    }

    /**
     * 兜底通道：页面把命令写进 {@code location.hash}，这里每 tick 轮询一次。
     */
    private void pollFallbackCommand() {
        if (browser == null) {
            return;
        }
        String url = browser.getURL();
        if (url == null) {
            return;
        }
        int index = url.indexOf(FALLBACK_HASH);
        if (index < 0 || url.equals(lastPolledUrl)) {
            return;
        }
        lastPolledUrl = url;
        String encoded = url.substring(index + FALLBACK_HASH.length());
        String json;
        try {
            json = URLDecoder.decode(encoded, StandardCharsets.UTF_8);
        } catch (RuntimeException e) {
            return;
        }
        onCommand(json);
    }

    /**
     * 分发页面命令。只处理比已处理序号更大的命令，用于两条通道去重。
     */
    private void onCommand(String json) {
        if (json == null || json.isEmpty()) {
            return;
        }
        JsonObject command;
        try {
            JsonElement parsed = JsonParser.parseString(json);
            if (parsed == null || !parsed.isJsonObject()) {
                return;
            }
            command = parsed.getAsJsonObject();
        } catch (RuntimeException e) {
            return;
        }
        String type = readString(command, "t", "");
        long seq = readLong(command, "seq", -1L);
        if ("ready".equals(type)) {
            // 页面（重新）加载完成后 seq 会从 1 重新计数：这里直接接受并重置去重游标，
            // 否则 CEF 崩溃重载后的 ready 会被误判为重复命令而丢弃。
            if (seq >= 0) {
                lastCommandSeq = seq;
            }
            pageReady = true;
            readyRetryTicks = 0;
            // 契约：收到 ready 后立刻推送一次完整状态
            pushState();
            return;
        }
        if (seq >= 0) {
            if (seq <= lastCommandSeq) {
                return;
            }
            lastCommandSeq = seq;
        }
        switch (type) {
            case "add" -> editNode(command, true);
            case "sub" -> editNode(command, false);
            case "openKeystone" -> openKeystoneModal(readInt(command, "tree", -1));
            case "keystonePick" -> pickKeystone(command);
            case "keystoneClear" -> {
                if (keystoneOpen) {
                    clearKeystone();
                }
            }
            case "keystoneConfirm" -> {
                if (keystoneOpen) {
                    closeKeystone(true);
                }
            }
            case "keystoneCancel" -> {
                if (keystoneOpen) {
                    closeKeystone(false);
                }
            }
            case "save" -> saveDraft();
            case "reset" -> resetDraft();
            case "warningSave" -> {
                if (warningOpen) {
                    warningOpen = false;
                    draft = MasteryAllocation.sanitize(draft, MasteryClientData.total);
                    commitDraft();
                }
            }
            case "warningCancel" -> warningOpen = false;
            case "preset" -> switchPreset(readInt(command, "page", selectedPresetPage));
            case "renameOpen" -> openRename(readInt(command, "page", selectedPresetPage));
            case "renameSubmit" -> submitRename(command);
            case "renameCancel" -> closeRename();
            case "close" -> onClose();
            default -> {
                return;
            }
        }
        stateDirty = true;
    }

    private void editNode(JsonObject command, boolean increase) {
        int treeIndex = readInt(command, "tree", -1);
        int row = readInt(command, "row", -1);
        int node = readInt(command, "node", -1);
        if (treeIndex < 0 || treeIndex >= TREE_COUNT) {
            return;
        }
        if (!MasteryClientData.synced) {
            showNotice("正在同步精通数据，请稍候");
            return;
        }
        if (row == ROW_COUNT - 1) {
            // 基石排：旧界面点击基石节点直接打开选择弹窗（右键同样打开）
            if (increase) {
                openKeystoneModal(treeIndex);
            }
            return;
        }
        if (!MasteryAllocation.isValidNode(row, node)) {
            return;
        }
        if (increase) {
            increasePoint(treeIndex, row, node);
        } else {
            decreasePoint(treeIndex, row, node);
        }
    }

    private void pickKeystone(JsonObject command) {
        if (!keystoneOpen) {
            return;
        }
        // tree 仅做校验：弹窗只作用于打开它的那棵树
        int treeIndex = readInt(command, "tree", -1);
        if (treeIndex != keystoneTree) {
            return;
        }
        int option = readInt(command, "i", -1);
        if (option >= 0) {
            selectKeystone(option);
        }
    }

    private void submitRename(JsonObject command) {
        int page = clampPresetPage(readInt(command, "page",
                renameOpen ? renamePage : selectedPresetPage));
        String name = readString(command, "name", "");
        if (name.length() > PRESET_NAME_LIMIT) {
            name = name.substring(0, PRESET_NAME_LIMIT);
        }
        ModNetworking.sendToServer(new MasteryPresetRenameC2SPacket(page, name));
        showNotice("已重命名精通页 " + (page + 1));
        renameOpen = false;
        renamePage = -1;
    }

    // ------------------------------------------------------------------
    // 草稿编辑（逻辑与旧 MasteryScreen 完全一致）
    // ------------------------------------------------------------------

    private int draftUsed() {
        return MasteryAllocation.used(draft);
    }

    private int draftAvailable() {
        return Math.max(0, MasteryClientData.total - draftUsed());
    }

    private boolean isDirty() {
        for (int tree = 0; tree < TREE_COUNT; tree++) {
            for (int i = 0; i < MasteryAllocation.NODES_PER_TREE; i++) {
                if (draft[tree][i] != baseline[tree][i]) {
                    return true;
                }
            }
        }
        return false;
    }

    private void increasePoint(int treeIndex, int row, int node) {
        if (!MasteryClientData.synced || !MasteryAllocation.isValidNode(row, node)) {
            return;
        }
        int[] points = draft[treeIndex];
        int target = MasteryAllocation.index(row, node);
        int cap = MasteryAllocation.rowCap(row);
        int rowTotal = MasteryAllocation.rowTotal(points, row);
        int free = draftAvailable();
        boolean unlocked = MasteryAllocation.rowUnlocked(points, row);
        boolean frontier = MasteryAllocation.pointsBelow(points, row) == 0;
        int donor = findDonor(points, row, node);

        // 1. 优先补回本排刚刚减少的点数（避免“减少后再转移”重复计算）
        if (pendingRefund[treeIndex][row] > 0 && rowTotal < cap) {
            pendingRefund[treeIndex][row]--;
            points[target]++;
            return;
        }
        // 2. 非最后一排，或本排已满/没有剩余点数：同排转移
        if (donor >= 0 && (!frontier || rowTotal >= cap || free <= 0)) {
            points[MasteryAllocation.index(row, donor)]--;
            points[target]++;
            showNotice("已从「" + MasteryAllocation.nodeName(row, donor) + "」转移 1 点");
            return;
        }
        // 3. 最后一排且还有剩余点数：从池里加点
        if (frontier && rowTotal < cap && free > 0) {
            points[target]++;
            // 从公共池加点后，其他排“退回待补”的点数已不再独占，清空避免重复计算
            clearPendingRefund();
            return;
        }
        if (!unlocked) {
            showNotice("需先点满" + MasteryAllocation.rowName(row - 1) + "才能给这一排加点");
        } else if (rowTotal >= cap) {
            showNotice("本排已满，且没有可转移的点数");
        } else if (free <= 0) {
            showNotice("精通点不足，且没有可转移的点数");
        } else {
            showNotice("本排没有可转移的点数");
        }
    }

    private int findDonor(int[] points, int row, int target) {
        int count = MasteryAllocation.rowNodeCount(row);
        for (int i = 0; i < count; i++) {
            if (i != target && points[MasteryAllocation.index(row, i)] > 0) {
                return i;
            }
        }
        return -1;
    }

    private void decreasePoint(int treeIndex, int row, int node) {
        if (!MasteryClientData.synced || !MasteryAllocation.isValidNode(row, node)) {
            return;
        }
        int[] points = draft[treeIndex];
        int index = MasteryAllocation.index(row, node);
        if (points[index] <= 0) {
            return;
        }
        points[index]--;
        pendingRefund[treeIndex][row]++;
        if (!MasteryAllocation.rowUnlocked(points, row)
                && MasteryAllocation.pointsBelow(points, row) > 0) {
            showNotice("后续排将不满足前置，保存时会清空");
        }
    }

    private void clearPendingRefund() {
        for (int tree = 0; tree < TREE_COUNT; tree++) {
            for (int row = 0; row < ROW_COUNT; row++) {
                pendingRefund[tree][row] = 0;
            }
        }
    }

    private void openKeystoneModal(int treeIndex) {
        if (treeIndex < 0 || treeIndex >= TREE_COUNT) {
            return;
        }
        if (!MasteryClientData.synced) {
            showNotice("正在同步精通数据，请稍候");
            return;
        }
        keystoneOpen = true;
        keystoneTree = treeIndex;
        keystoneBackup = MasteryAllocation.copy(draft);
    }

    private void closeKeystone(boolean apply) {
        if (!apply && keystoneBackup != null) {
            draft = MasteryAllocation.copy(keystoneBackup);
        }
        if (keystoneTree >= 0) {
            pendingRefund[keystoneTree][ROW_COUNT - 1] = 0;
        }
        keystoneOpen = false;
        keystoneTree = -1;
        keystoneBackup = null;
    }

    private void selectKeystone(int option) {
        if (keystoneTree < 0
                || !MasteryAllocation.isValidNode(ROW_COUNT - 1, option)) {
            return;
        }
        int[] points = draft[keystoneTree];
        if (!MasteryAllocation.rowUnlocked(points, ROW_COUNT - 1)) {
            showNotice("需先点满" + MasteryAllocation.rowName(ROW_COUNT - 2) + "才能选择基石");
            return;
        }
        int oldTotal = MasteryAllocation.rowTotal(points, ROW_COUNT - 1);
        int available = draftAvailable() + oldTotal;
        int newPoints = Math.min(MasteryAllocation.rowCap(ROW_COUNT - 1), available);
        for (int i = 0; i < MasteryAllocation.MAX_NODES_PER_ROW; i++) {
            points[MasteryAllocation.index(ROW_COUNT - 1, i)] = 0;
        }
        points[MasteryAllocation.index(ROW_COUNT - 1, option)] = newPoints;
        pendingRefund[keystoneTree][ROW_COUNT - 1] = 0;
        if (newPoints <= 0) {
            showNotice("精通点不足");
        } else if (newPoints < MasteryAllocation.rowCap(ROW_COUNT - 1)) {
            showNotice("可用精通点不足，已投入 " + newPoints + " 点");
        }
    }

    private void clearKeystone() {
        if (keystoneTree < 0) {
            return;
        }
        int[] points = draft[keystoneTree];
        for (int i = 0; i < MasteryAllocation.MAX_NODES_PER_ROW; i++) {
            points[MasteryAllocation.index(ROW_COUNT - 1, i)] = 0;
        }
        pendingRefund[keystoneTree][ROW_COUNT - 1] = 0;
        showNotice("已清空基石");
    }

    private void resetDraft() {
        if (!isDirty()) {
            showNotice("当前没有未保存的调整");
            return;
        }
        draft = MasteryAllocation.copy(baseline);
        clearPendingRefund();
        showNotice("已重置为调整前的点数");
    }

    private void saveDraft() {
        if (!MasteryClientData.synced) {
            showNotice("正在同步精通数据，请稍候");
            return;
        }
        if (!isDirty()) {
            showNotice("没有需要保存的调整");
            return;
        }
        int[][] clean = MasteryAllocation.sanitize(draft, MasteryClientData.total);
        int removed = MasteryAllocation.used(draft) - MasteryAllocation.used(clean);
        if (removed > 0) {
            warningCleared = removed;
            warningOpen = true;
            return;
        }
        draft = clean;
        commitDraft();
    }

    private void commitDraft() {
        ModNetworking.sendToServer(new MasterySaveC2SPacket(draft, selectedPresetPage));
        baseline = MasteryAllocation.copy(draft);
        clearPendingRefund();
        showNotice("已保存到精通页 " + (selectedPresetPage + 1));
    }

    private void switchPreset(int page) {
        if (!MasteryClientData.synced) {
            showNotice("正在同步精通数据，请稍候");
            return;
        }
        int target = clampPresetPage(page);
        if (target == selectedPresetPage && !isDirty()) {
            showNotice("当前已是精通页 " + (target + 1));
            return;
        }
        boolean hadChanges = isDirty();
        selectedPresetPage = target;
        pendingPresetSwitch = true;
        ModNetworking.sendToServer(new MasteryPresetSwitchC2SPacket(target));
        if (hadChanges) {
            showNotice("未保存调整已丢弃");
        }
    }

    private void openRename(int page) {
        renamePage = clampPresetPage(page);
        renameOpen = true;
    }

    private void closeRename() {
        renameOpen = false;
        renamePage = -1;
    }

    private void showNotice(String text) {
        noticeId++;
        noticeText = text;
        stateDirty = true;
    }

    private int selectedKeystoneIndex(int[] points, MasteryTree tree) {
        int count = MasteryKeystones.count(tree);
        for (int i = 0; i < count; i++) {
            if (points[MasteryAllocation.index(ROW_COUNT - 1, i)] > 0) {
                return i;
            }
        }
        return 0;
    }

    private static int clampPresetPage(int page) {
        return Math.max(0, Math.min(MasteryData.PRESET_COUNT - 1, page));
    }

    // ------------------------------------------------------------------
    // JSON 读取辅助（容忍缺失/类型错误的字段）
    // ------------------------------------------------------------------

    private static int readInt(JsonObject object, String key, int fallback) {
        JsonElement element = object.get(key);
        if (element == null || !element.isJsonPrimitive()) {
            return fallback;
        }
        try {
            return element.getAsInt();
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static long readLong(JsonObject object, String key, long fallback) {
        JsonElement element = object.get(key);
        if (element == null || !element.isJsonPrimitive()) {
            return fallback;
        }
        try {
            return element.getAsLong();
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static String readString(JsonObject object, String key, String fallback) {
        JsonElement element = object.get(key);
        if (element == null || !element.isJsonPrimitive()) {
            return fallback;
        }
        try {
            return element.getAsString();
        } catch (RuntimeException e) {
            return fallback;
        }
    }
}
