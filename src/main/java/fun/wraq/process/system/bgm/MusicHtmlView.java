package fun.wraq.process.system.bgm;

import com.cinemamod.mcef.MCEF;
import com.cinemamod.mcef.MCEFBrowser;
import com.google.gson.Gson;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

final class MusicHtmlView {
    // Both views share one transparent texture. Expanding only changes the sampled region.
    static final int WIDTH = 840, STRIP = 80, PANEL = 460;
    private static final Gson JSON = new Gson();
    private MCEFBrowser browser;
    private Path page;
    private boolean failed, ready;
    private boolean visible;
    private final long created = Util.getMillis();
    private long nextSync;
    private String lastState;
    private int lastX = -1, lastY = -1;

    boolean visible() { return visible; }

    String message() {
        return failed || Util.getMillis() - created > 10000 ? "音乐界面未加载，请检查 MCEF" : "音乐播放器加载中";
    }

    private void open() {
        try (var stream = getClass().getResourceAsStream("/assets/vmd/html/music/index.html")) {
            if (stream == null) throw new IOException("Missing music HTML");
            page = Files.createTempFile("vmd-music-", ".html");
            Files.copy(stream, page, StandardCopyOption.REPLACE_EXISTING);
            browser = MCEF.createBrowser(page.toUri().toString(), true);
            browser.resize(WIDTH, STRIP + PANEL);
        } catch (IOException | RuntimeException e) {
            failed = true;
            LogUtils.getLogger().warn("Cannot open music player", e);
        }
    }

    void close() {
        if (browser != null) browser.close();
        if (page != null) {
            try {
                Files.deleteIfExists(page);
            } catch (IOException e) {
                page.toFile().deleteOnExit();
            }
        }
    }

    private void sync() {
        long now = Util.getMillis();
        if (now < nextSync) return;
        nextSync = now + 50;
        String state = JSON.toJson(new Object[]{InventoryMusic.track(), InventoryMusic.stripTitle(),
                InventoryMusic.status(), InventoryMusic.position(), InventoryMusic.playing(),
                InventoryMusic.enabled(), InventoryMusic.volume(), InventoryMusic.elapsed(),
                InventoryMusic.modeName(), MusicPanel.TABS.state()});
        if (!state.equals(lastState)) {
            browser.executeJavaScript("window.updateMusic(..." + state + ")", "", 0);
            lastState = state;
        }
    }

    boolean render(GuiGraphics graphics, MusicPanel.Box box, boolean expanded, int mouseX, int mouseY) {
        visible = false;
        if (failed || !MCEF.isInitialized()) return false;
        if (browser == null) open();
        if (browser == null) return false;
        if (!ready) {
            String url = browser.getURL();
            ready = url != null && url.endsWith("#ready");
            if (!ready) return false;
        }
        sync();
        int texture = browser.getRenderer().getTextureID();
        if (texture <= 0) return false;
        int mx = -1, my = -1;
        if (box.contains(mouseX, mouseY)) {
            mx = (int) box.localX(mouseX);
            my = (int) box.localY(mouseY, expanded) + (expanded ? STRIP : 0);
        }
        if (mx != lastX || my != lastY) {
            browser.sendMouseMove(mx, my);
            lastX = mx;
            lastY = my;
        }

        graphics.flush();
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShaderTexture(0, texture);
        float split = (float) STRIP / (STRIP + PANEL);
        float v0 = expanded ? split : 0, v1 = expanded ? 1 : split;
        int x = box.x(), y = box.y(), right = x + box.w(), bottom = y + box.h();
        var tess = Tesselator.getInstance();
        var buffer = tess.getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.vertex(x, bottom, 0).uv(0, v1).endVertex();
        buffer.vertex(right, bottom, 0).uv(1, v1).endVertex();
        buffer.vertex(right, y, 0).uv(1, v0).endVertex();
        buffer.vertex(x, y, 0).uv(0, v0).endVertex();
        tess.end();
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
        visible = true;
        return true;
    }
}
