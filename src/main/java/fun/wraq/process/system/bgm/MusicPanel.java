package fun.wraq.process.system.bgm;

import com.mojang.math.Axis;
import fun.wraq.common.util.Utils;
import fun.wraq.events.client.InventoryUiTweaks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

@Mod.EventBusSubscriber(modid = Utils.MOD_ID, value = Dist.CLIENT)
public final class MusicPanel {
    private static final ResourceLocation LIGHT = new ResourceLocation(Utils.MOD_ID, "textures/gui/illustrate_ambient.png");
    private static final int INK = 0xff173958, MUTED = 0xff406585, ACCENT = 0xff3856b2;
    private static final int WIDTH = 252, HEIGHT = 136;
    private static boolean expanded;
    private static boolean adjustingVolume;
    private static int capturedButton = -1;

    private record Box(int x, int y, int w, int h) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }

        void fill(GuiGraphics g, int color) {
            g.fill(x, y, x + w, y + h, color);
        }
    }

    private static Box bounds(Screen screen) {
        if (!(screen instanceof AbstractContainerScreen<?> bag) || !InventoryUiTweaks.isTargetScreen(bag)) return null;
        if (expanded) return new Box((screen.width - WIDTH) / 2, (screen.height - HEIGHT) / 2, WIDTH, HEIGHT);
        if (bag instanceof CreativeModeInventoryScreen) return new Box(3, 3, 146, 14);
        int space = bag.getGuiTop() - 24;
        int height = space < 19 ? 12 : 18;
        return new Box((screen.width - 196) / 2, Math.max(0, space - height - 2), 196, height);
    }

    @SubscribeEvent
    public static void init(ScreenEvent.Init.Post event) {
        if (adjustingVolume) InventoryMusic.save();
        adjustingVolume = false;
        capturedButton = -1;
        expanded = false;
    }

    @SubscribeEvent
    public static void draw(ScreenEvent.Render.Post event) {
        Screen screen = event.getScreen();
        Box b = bounds(screen);
        if (b == null) return;
        GuiGraphics g = event.getGuiGraphics();
        int mx = event.getMouseX() - b.x, my = event.getMouseY() - b.y;
        g.pose().pushPose();
        g.pose().translate(b.x, b.y, 600);
        if (expanded) {
            g.fill(-b.x, -b.y, screen.width - b.x, screen.height - b.y, 0xa015243c);
            panel(g, mx, my);
        } else {
            strip(g, b, mx, my);
        }
        g.pose().popPose();
    }

    private static void label(GuiGraphics g, String s, int x, int y, int width, int color) {
        var font = Minecraft.getInstance().font;
        if (font.width(s) > width) s = font.plainSubstrByWidth(s, width - font.width("...")) + "...";
        g.drawString(font, s, x, y, color, false);
    }

    private static String time(long ms) {
        return String.format(Locale.ROOT, "%d:%02d", ms / 60000, ms / 1000 % 60);
    }

    private static void progress(GuiGraphics g, int x, int y, int w) {
        var t = InventoryMusic.track();
        int filled = t == null ? 0 : (int) (w * InventoryMusic.elapsed() / t.durationMs());
        g.fill(x, y, x + w, y + 2, 0xffa5c8e2);
        g.fill(x, y, x + filled, y + 2, ACCENT);
    }

    private static void strip(GuiGraphics g, Box b, int mx, int my) {
        boolean hover = mx >= 0 && mx < b.w && my >= 0 && my < b.h;
        g.fill(0, 0, b.w, b.h, hover ? 0xfff3fcff : 0xf5cdeeff);
        int cy = (b.h - 2) / 2;
        circle(g, 9, cy, cy - 1, INK);
        circle(g, 9, cy, 2, 0xff85e6ff);
        label(g, InventoryMusic.stripTitle(), 20, cy - 4, b.w - 78, INK);
        label(g, time(InventoryMusic.elapsed()), b.w - 54, cy - 4, 32, MUTED);
        transport(g, b.w - 10, cy, 0, hover && mx >= b.w - 20 ? ACCENT : INK);
        progress(g, 0, b.h - 2, b.w);
    }

    private static void circle(GuiGraphics g, int x, int y, int r, int color) {
        for (int i = -r; i <= r; i++) {
            int dx = (int) Math.sqrt(r * r - i * i);
            g.fill(x - dx, y + i, x + dx + 1, y + i + 1, color);
        }
    }

    private static void record(GuiGraphics g) {
        circle(g, 55, 70, 43, 0x503e6090);
        circle(g, 54, 67, 43, 0xff172339);
        for (int r = 40; r > 17; r -= 4) {
            circle(g, 54, 67, r, 0xff33445d);
            circle(g, 54, 67, r - 1, 0xff202f49);
        }
        g.pose().pushPose();
        g.pose().translate(54, 67, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(InventoryMusic.elapsed() % 8000 * 0.045f));
        for (int i = 0; i < 2; i++) {
            for (int j = 16; j < 40; j++) {
                g.fill(j, -j / 4, j + 1, j / 5, 0x28b6e7ff);
            }
            g.pose().mulPose(Axis.ZP.rotationDegrees(180));
        }
        circle(g, 0, 0, 16, 0xff90e2ed);
        circle(g, 0, -10, 2, 0xff4766a7);
        circle(g, 0, 0, 4, INK);
        circle(g, 0, 0, 2, 0xffebfaff);
        g.pose().popPose();
    }

    private static void transport(GuiGraphics g, int x, int y, int step, int color) {
        if (step == 0 && InventoryMusic.playing()) {
            g.fill(x - 3, y - 4, x - 1, y + 4, color);
            g.fill(x + 1, y - 4, x + 3, y + 4, color);
            return;
        }
        int dir = step < 0 ? -1 : 1;
        for (int i = 0; i <= 6; i++) {
            int dx = x + dir * (i - 3);
            int dy = (6 - i) * 2 / 3;
            g.fill(dx, y - dy, dx + 1, y + dy + 1, color);
        }
        if (step != 0) g.fill(x + dir * 5, y - 4, x + dir * 5 + 1, y + 5, color);
    }

    private static final Box CLOSE = new Box(218, 4, 30, 16);
    private static final Box ENABLE = new Box(9, 114, 90, 16);
    private static final Box VOLUME = new Box(132, 114, 75, 16);

    private static Box control(int step) {
        return new Box(160 + step * 35, 84, 26, 24);
    }

    private static void panel(GuiGraphics g, int mx, int my) {
        g.blit(LIGHT, 0, 0, WIDTH, HEIGHT, 0, 0, 848, 452, 848, 452);
        g.fill(1, 1, WIDTH - 1, HEIGHT - 1, 0x9affffff);
        g.fill(105, 24, 244, 110, 0x88ffffff);
        var t = InventoryMusic.track();
        label(g, InventoryMusic.status(), 10, 8, 132, INK);
        label(g, InventoryMusic.position(), 164, 8, 50, MUTED);
        label(g, "收起", 223, 8, 24, CLOSE.contains(mx, my) ? ACCENT : INK);
        g.drawManaged(() -> record(g));
        if (t != null) {
            label(g, t.title(), 111, 30, 128, INK);
            label(g, t.artist(), 111, 44, 128, MUTED);
            label(g, t.group(), 111, 57, 128, ACCENT);
            progress(g, 111, 69, 126);
            label(g, time(InventoryMusic.elapsed()), 111, 74, 34, MUTED);
            label(g, time(t.durationMs()), 205, 74, 34, MUTED);
        }
        for (int step = -1; step <= 1; step++) {
            Box box = control(step);
            int cx = box.x + 13, cy = box.y + 12;
            if (step == 0 || box.contains(mx, my)) {
                circle(g, cx, cy, 11, box.contains(mx, my) ? 0xff5975d1 : ACCENT);
            }
            transport(g, cx, cy, step, step == 0 || box.contains(mx, my) ? 0xffffffff : INK);
        }
        ENABLE.fill(g, ENABLE.contains(mx, my) ? 0xffffffff : 0x88ffffff);
        label(g, InventoryMusic.enabled() ? "关闭音乐" : "开启音乐", 34, 118, 62, INK);
        label(g, "音量", 106, 118, 26, INK);
        int knob = VOLUME.x + (VOLUME.w - 1) * InventoryMusic.volume() / 100;
        g.fill(VOLUME.x, 121, VOLUME.x + VOLUME.w, 124, 0xffa5c8e2);
        g.fill(VOLUME.x, 121, knob, 124, ACCENT);
        circle(g, knob, 122, 3, VOLUME.contains(mx, my) ? INK : ACCENT);
        label(g, InventoryMusic.volume() + "%", 214, 118, 34, INK);
    }

    @SubscribeEvent
    public static void click(ScreenEvent.MouseButtonPressed.Pre event) {
        Box b = bounds(event.getScreen());
        if (b == null) return;
        boolean inside = b.contains(event.getMouseX(), event.getMouseY());
        if (!inside && !expanded) return;
        event.setCanceled(true);
        capturedButton = event.getButton();
        if (event.getButton() != 0) return;
        double x = event.getMouseX() - b.x, y = event.getMouseY() - b.y;
        if (!expanded) {
            if (x >= b.w - 20) InventoryMusic.toggle();
            else expanded = true;
        } else if (!inside || CLOSE.contains(x, y)) expanded = false;
        else if (ENABLE.contains(x, y)) InventoryMusic.toggleEnabled();
        else if (VOLUME.contains(x, y)) {
            adjustingVolume = true;
            updateVolume(x);
        }
        else if (control(0).contains(x, y)) InventoryMusic.toggle();
        else if (control(-1).contains(x, y)) InventoryMusic.play(-1);
        else if (control(1).contains(x, y)) InventoryMusic.play(1);
    }

    private static void updateVolume(double x) {
        InventoryMusic.setVolume((int) Math.round((x - VOLUME.x) * 100 / (VOLUME.w - 1)));
    }

    @SubscribeEvent
    public static void drag(ScreenEvent.MouseDragged.Pre event) {
        Box b = bounds(event.getScreen());
        if (b == null || (!expanded && capturedButton < 0)) return;
        event.setCanceled(true);
        if (adjustingVolume && expanded) updateVolume(event.getMouseX() - b.x);
    }

    @SubscribeEvent
    public static void release(ScreenEvent.MouseButtonReleased.Pre event) {
        if (bounds(event.getScreen()) == null || capturedButton != event.getButton()) return;
        event.setCanceled(true);
        capturedButton = -1;
        if (adjustingVolume) InventoryMusic.save();
        adjustingVolume = false;
    }

    @SubscribeEvent
    public static void scroll(ScreenEvent.MouseScrolled.Pre event) {
        if (expanded && bounds(event.getScreen()) != null) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void key(ScreenEvent.KeyPressed.Pre event) {
        if (!expanded || bounds(event.getScreen()) == null) return;
        if (event.getKeyCode() == GLFW.GLFW_KEY_ESCAPE ||
                Minecraft.getInstance().options.keyInventory.matches(event.getKeyCode(), event.getScanCode())) {
            expanded = false;
        }
        event.setCanceled(true);
    }
}
