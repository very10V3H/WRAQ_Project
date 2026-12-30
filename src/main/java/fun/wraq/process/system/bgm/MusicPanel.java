package fun.wraq.process.system.bgm;

import fun.wraq.common.util.Utils;
import fun.wraq.events.client.InventoryUiTweaks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import static fun.wraq.process.system.bgm.MusicHtmlView.*;

@Mod.EventBusSubscriber(modid = Utils.MOD_ID, value = Dist.CLIENT)
public final class MusicPanel {
    static final PlayerTabs TABS = new PlayerTabs();
    private static MusicHtmlView view;
    private static boolean expanded;
    private static boolean adjustingVolume;
    private static int capturedButton = -1;

    record Box(int x, int y, int w, int h) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }

        double localX(double mx) { return (mx - x) * WIDTH / w; }
        double localY(double my, boolean open) { return (my - y) * (open ? PANEL : STRIP) / h; }
    }

    private static Box bounds(Screen screen) {
        if (!(screen instanceof AbstractContainerScreen<?> bag) || !InventoryUiTweaks.isTargetScreen(bag)) return null;
        if (expanded) {
            int w = Math.min(284, Math.min(screen.width - 8, (screen.height - 8) * WIDTH / PANEL));
            int h = w * PANEL / WIDTH;
            return new Box((screen.width - w) / 2, (screen.height - h) / 2, w, h);
        }
        if (bag instanceof CreativeModeInventoryScreen) return new Box(3, 3, 146, 14);
        int space = bag.getGuiTop() - 24;
        int height = Math.max(12, Math.min(19, space - 2));
        int width = Math.min(196, height * WIDTH / STRIP);
        return new Box((screen.width - width) / 2, Math.max(0, space - height - 2), width, height);
    }

    @SubscribeEvent
    public static void close(ScreenEvent.Closing event) {
        if (view != null) view.close();
        view = null;
        reset();
    }

    @SubscribeEvent
    public static void init(ScreenEvent.Init.Post event) {
        reset();
    }

    private static void reset() {
        TABS.reset();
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
        if (view == null) view = new MusicHtmlView();
        if (expanded) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 600);
            g.fill(0, 0, screen.width, screen.height, 0xa015243c);
            g.pose().popPose();
        }
        if (!view.render(g, b, expanded, event.getMouseX(), event.getMouseY())) {
            g.drawCenteredString(Minecraft.getInstance().font, view.message(),
                    b.x + b.w / 2, b.y + b.h / 2 - 4, 0xffffffff);
        }
    }

    // Coordinates in the HTML panel, independent of GUI scale.
    private static final Box CLOSE = new Box(768, 10, 56, 56);
    private static final Box ENABLE = new Box(42, 390, 276, 54);
    private static final Box VOLUME = new Box(426, 390, 272, 54);

    private static Box control(int step) {
        return step == 0 ? new Box(544, 276, 84, 84) : new Box(547 + step * 115, 279, 78, 78);
    }

    @SubscribeEvent
    public static void click(ScreenEvent.MouseButtonPressed.Pre event) {
        Box b = bounds(event.getScreen());
        if (b == null || view == null || !view.visible()) return;
        boolean inside = b.contains(event.getMouseX(), event.getMouseY());
        if (!inside && !expanded) return;
        event.setCanceled(true);
        capturedButton = event.getButton();
        if (event.getButton() != 0) return;
        double x = b.localX(event.getMouseX()), y = b.localY(event.getMouseY(), expanded);
        if (!expanded) {
            if (x >= 752) {
                TABS.openTime();
                expanded = true;
            } else if (x >= 680) InventoryMusic.toggle();
            else expanded = true;
        } else if (!inside || CLOSE.contains(x, y)) {
            TABS.reset();
            expanded = false;
        } else if (TABS.click(x, y)) return;
        else if (ENABLE.contains(x, y)) InventoryMusic.toggleEnabled();
        else if (x >= VOLUME.x - 12 && x <= VOLUME.x + VOLUME.w + 12 && y >= 390 && y < 444) {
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
        TABS.drag(b.localX(event.getMouseX()), b.localY(event.getMouseY(), expanded));
        if (adjustingVolume && expanded) updateVolume(b.localX(event.getMouseX()));
    }

    @SubscribeEvent
    public static void release(ScreenEvent.MouseButtonReleased.Pre event) {
        TABS.release();
        if (bounds(event.getScreen()) == null || capturedButton != event.getButton()) return;
        event.setCanceled(true);
        capturedButton = -1;
        if (adjustingVolume) InventoryMusic.save();
        adjustingVolume = false;
    }

    @SubscribeEvent
    public static void scroll(ScreenEvent.MouseScrolled.Pre event) {
        if (expanded && bounds(event.getScreen()) != null) {
            TABS.scroll(event.getScrollDelta() > 0 ? 1 : -1);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void typed(ScreenEvent.CharacterTyped.Pre event) {
        if (expanded && bounds(event.getScreen()) != null && TABS.type(event.getCodePoint())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void key(ScreenEvent.KeyPressed.Pre event) {
        if (!expanded || bounds(event.getScreen()) == null) return;
        if (TABS.key(event.getKeyCode())) {
            event.setCanceled(true);
            return;
        }
        if (event.getKeyCode() == GLFW.GLFW_KEY_ESCAPE ||
                Minecraft.getInstance().options.keyInventory.matches(event.getKeyCode(), event.getScanCode())) {
            TABS.reset();
            expanded = false;
        }
        event.setCanceled(true);
    }
}
