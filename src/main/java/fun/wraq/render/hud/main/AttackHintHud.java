package fun.wraq.render.hud.main;

import fun.wraq.common.equip.BowAttribute;
import fun.wraq.common.equip.SceptreAttribute;
import fun.wraq.common.equip.SwordAttribute;
import fun.wraq.common.fast.Te;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * AI-Generated, 2026-10-31
 * 连续左键攻击提示：10 秒内点击左键 20 次后，提示可以长按左键持续普攻。
 * 提示展示 5 秒，5 分钟内最多提示一次。
 */
@Mod.EventBusSubscriber(value = Dist.CLIENT)
public final class AttackHintHud {

    private static final long COUNT_WINDOW_MS = 10_000L;
    private static final long HINT_COOLDOWN_MS = 5 * 60_000L;
    private static final long HINT_VISIBLE_MS = 5_000L;
    private static final int CLICK_THRESHOLD = 20;

    private static final Deque<Long> clickTimes = new ArrayDeque<>();
    private static long nextHintAt = 0L;
    private static long hintVisibleUntil = 0L;

    private AttackHintHud() {
    }

    @SubscribeEvent
    public static void onMouseButton(InputEvent.MouseButton.Post event) {
        if (event.getAction() != GLFW.GLFW_PRESS
                || event.getButton() != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.screen != null) {
            return;
        }
        boolean weapon = SwordAttribute.isHandling(player)
                || BowAttribute.isHandling(player)
                || SceptreAttribute.isHandling(player);
        if (!weapon) {
            clickTimes.clear();
            return;
        }

        long now = System.currentTimeMillis();
        if (now < nextHintAt) {
            // 5 分钟冷却期间不保留旧点击，避免冷却结束后用过期点击数触发提示。
            clickTimes.clear();
            return;
        }
        while (!clickTimes.isEmpty() && now - clickTimes.peekFirst() > COUNT_WINDOW_MS) {
            clickTimes.pollFirst();
        }
        clickTimes.addLast(now);
        if (clickTimes.size() >= CLICK_THRESHOLD) {
            clickTimes.clear();
            hintVisibleUntil = now + HINT_VISIBLE_MS;
            nextHintAt = now + HINT_COOLDOWN_MS;
        }
    }

    public static final IGuiOverlay ATTACK_HINT_HUD = (gui, graphics, partialTick, width, height) -> {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.options.hideGui
                || System.currentTimeMillis() >= hintVisibleUntil) {
            return;
        }
        drawHint(graphics, minecraft, width, height);
    };

    private static void drawHint(GuiGraphics graphics, Minecraft minecraft, int width, int height) {
        String text = "长按左键可持续释放普通攻击";
        int textWidth = minecraft.font.width(text);
        int panelWidth = textWidth + 14;
        int panelHeight = 18;
        int x = 6;
        int y = height - 68;
        graphics.fill(x, y, x + panelWidth, y + panelHeight, 0xA0000000);
        graphics.fill(x, y, x + 2, y + panelHeight, 0xFFFFD966);
        graphics.drawString(minecraft.font, Te.s(text, ChatFormatting.GOLD),
                x + 8, y + 5, 0xFFFFD966, false);
    }
}
