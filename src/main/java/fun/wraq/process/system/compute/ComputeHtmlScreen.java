package fun.wraq.process.system.compute;

import com.cinemamod.mcef.MCEF;
import com.cinemamod.mcef.MCEFBrowser;
import com.google.gson.Gson;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import fun.wraq.networking.ModNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import fun.wraq.render.gui.html.HtmlItemIcons;
import fun.wraq.render.gui.html.HtmlScreen;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static fun.wraq.process.system.compute.OriginCompute.*;

final class ComputeHtmlScreen extends Screen implements HtmlScreen, ComputeScreen.StateReceiver {
    private static final Gson JSON = new Gson();
    private MCEFBrowser browser;
    private Path page;
    private String icons;
    private int ticks;
    private long refreshAt;
    private long lastCommand;
    private boolean ready;

    private ComputeHtmlScreen() {
        super(Component.literal("本源计算"));
    }

    static boolean tryOpen(Minecraft mc) {
        if (!MCEF.isInitialized()) return false;
        mc.setScreen(new ComputeHtmlScreen());
        return true;
    }

    @Override
    protected void init() {
        if (browser == null) {
            try (var input = getClass().getResourceAsStream("/assets/vmd/html/compute/index.html")) {
                if (input == null) throw new IOException("Missing compute page");
                page = Files.createTempFile("vmd-compute-", ".html");
                // MCEF 以临时文件加载页面，将图鉴光晕嵌入，避免相对路径失效。
                try (var image = getClass().getResourceAsStream("/assets/vmd/textures/gui/illustrate_ambient.png")) {
                    if (image == null) throw new IOException("Missing ambient texture");
                    String uri = "data:image/png;base64," + java.util.Base64.getEncoder().encodeToString(image.readAllBytes());
                    Files.writeString(page, new String(input.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)
                            .replace("../../textures/gui/illustrate_ambient.png", uri));
                }
                icons = JSON.toJson(HtmlItemIcons.renderDataUris(Arrays.stream(MATERIALS)
                        .map(m -> new ItemStack(m.item.get())).toList()));
                browser = MCEF.createBrowser(page.toUri().toString(), true);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }
        resizeBrowser();
        browser.setFocus(true);
    }

    // 页面只提交动作、材料索引和数量。序号用于防止重复消费同一个 URL 片段。
    @Override
    public void tick() {
        ticks++;
        String url = browser.getURL();
        if (url != null && url.contains("#compute:")) {
            String[] args = url.substring(url.indexOf("#compute:") + 9).split(":");
            if (args.length == 4) {
                try {
                    long serial = Long.parseLong(args[0]);
                    int action = Integer.parseInt(args[1]);
                    int id = Integer.parseInt(args[2]);
                    int amount = Integer.parseInt(args[3]);
                    if (serial > lastCommand && id >= 0 && id < MATERIALS.length) {
                        lastCommand = serial;
                        if (action == -1) {
                            onClose();
                            return;
                        }
                        if (action == VIEW) {
                            ready = true;
                            browser.executeJavaScript("window.setIcons(" + icons + ")", "", 0);
                        }
                        if (ready && action >= VIEW && action <= ADJUST) {
                            ModNetworking.sendToServer(new ComputePackets.Request(action, id, amount));
                        }
                        browser.executeJavaScript("window.ack(" + serial + ")", "", 0);
                        return;
                    }
                } catch (NumberFormatException ignored) {
                    // Ignore malformed navigation fragments.
                }
            }
        }
        if (!ready && ticks >= 160) minecraft.setScreen(new ComputeScreen());
        else if (ready && System.currentTimeMillis() >= refreshAt) {
            refreshAt = System.currentTimeMillis() + 5000;
            ModNetworking.sendToServer(new ComputePackets.Request(VIEW, 0, 0));
        }
    }

    private record Row(String title, String mob, int kills, int due, QuotaLedger.Job job) {}
    private record Model(int quota, int price, int slots, int today, int previous, int completed,
                         int efficiency, boolean manual,
                         long now, long reset, boolean sunday, String message, int required,
                         String color, List<Row> rows) {}

    @Override
    public void update(CompoundTag tag) {
        if (!ready || browser == null) return;
        refreshAt = OriginCompute.nextRefresh(tag);
        var data = OriginCompute.read(tag);
        int[] kills = tag.getIntArray("Kills");
        var rows = Arrays.stream(MATERIALS)
                .map(m -> new Row(m.title, m.mob, kills[m.ordinal()], data.jobs[m.ordinal()].due(data.price()), data.jobs[m.ordinal()])).toList();
        var model = new Model(data.quota, data.price(), data.slots(), data.today, data.previousBest,
                data.completed, data.efficiency(), data.efficiencyOverride >= 0, tag.getLong("Now"), tag.getLong("Reset"),
                LocalDate.ofEpochDay(data.day + 1).getDayOfWeek() == DayOfWeek.SUNDAY,
                tag.getString("Message"), REQUIRED,
                String.format("#%06x", CustomStyle.styleOfWorld.getColor().getValue()), rows);
        browser.executeJavaScript("window.setState(" + JSON.toJson(model) + ")", "", 0);
    }

    @Override
    public void removed() {
        if (browser != null) browser.close();
        browser = null;
        if (page != null) {
            try {
                Files.deleteIfExists(page);
            } catch (IOException e) {
                page.toFile().deleteOnExit();
            }
        }
        super.removed();
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(guiGraphics);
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
            // MCEF 在按下和释放时都会自行转换 GLFW 的右键和中键编号。
            browser.sendMousePress(browserX(mouseX), browserY(mouseY), button);
            browser.setFocus(true);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (browser != null) {
            browser.sendMouseRelease(browserX(mouseX), browserY(mouseY), button);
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
        if (ComputeScreen.handleInventoryKey(keyCode, scanCode)) return true;
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (ready) browser.executeJavaScript("window.escapePanel()", "", 0);
            else onClose();
            return true;
        }
        browser.sendKeyPress(keyCode, scanCode, modifiers);
        return true;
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

    private void resizeBrowser() {
        if (browser == null) {
            return;
        }
        browser.resize((int) Math.round(width * guiScale()), (int) Math.round(height * guiScale()));
    }
}
