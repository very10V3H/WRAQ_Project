package fun.wraq.render.hud.main;

import fun.wraq.common.util.ClientUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.networking.misc.MasteryPackets.MasteryHudS2CPacket.Entry;
import fun.wraq.networking.misc.MasteryPackets.MasteryHudS2CPacket.Mode;
import fun.wraq.process.system.mastery.MasteryEffectId;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import java.lang.ref.WeakReference;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static fun.wraq.process.system.mastery.MasteryEffectId.*;

public final class MasteryHud {
    private record Icon(ResourceLocation color, ResourceLocation gray, int border) {
        Icon(String name, int border) {
            this(texture(name), texture(name + "_gray"), border);
        }
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(Utils.MOD_ID, "textures/hud/mastery/" + name + ".png");
    }

    private static final ResourceLocation RING = texture("ring");
    private static final Map<MasteryEffectId, Icon> ICONS = Map.of(
            CONQUEROR, new Icon("conqueror", 0xffffcf45),
            LETHAL_TEMPO, new Icon("tempo", 0xffffcf45),
            D_AMBUSH, new Icon("ambush", 0xffff485b),
            D_THIRD_HIT, new Icon("thunder", 0xffff485b),
            S_PERIODIC_EMPOWER, new Icon("empower", 0xffc785ff),
            S_MANA_BURST, new Icon("burst", 0xff75dfff),
            R_PERIODIC_SHIELD, new Icon("guardian", 0xff70ffab),
            R_MISSING_HEALTH, new Icon("last_stand", 0xff70ffab),
            R_UNDYING, new Icon("undying", 0xff70ffab));
    private static final Map<MasteryEffectId, Integer> flashes = new EnumMap<>(MasteryEffectId.class);
    private static List<Entry> entries = List.of();
    private static WeakReference<Object> owner = new WeakReference<>(null);

    private MasteryHud() {}

    public static void update(List<Entry> next) {
        var player = Minecraft.getInstance().player;
        if (owner.get() != player) {
            entries = List.of();
            flashes.clear();
            owner = new WeakReference<>(player);
        }
        for (Entry entry : next) {
            for (Entry old : entries) {
                if (old.id() != entry.id()) continue;
                if ((entry.mode() == Mode.READY && old.mode() == Mode.COOLDOWN)
                        || (entry.id() == R_PERIODIC_SHIELD && entry.end() > old.end())) {
                    flashes.put(entry.id(), ClientUtils.serverTick + 6);
                }
            }
        }
        entries = next;
    }

    record Offset(int x, int y) {}
    private static final Offset NONE = new Offset(0, 0);

    static Offset render(GuiGraphics gui, int x, int y, int available) {
        var player = Minecraft.getInstance().player;
        if (entries.isEmpty() || player == null || owner.get() != player || !player.isAlive()) return NONE;
        int columns = Math.max(1, available / 16);
        for (int i = 0; i < entries.size(); i++) {
            draw(gui, entries.get(i), x + i % columns * 16, y - i / columns * 16);
        }
        int occupied = entries.size() * 16 + 4;
        return occupied + 32 <= available ? new Offset(occupied, 0)
                : new Offset(0, -4 - 16 * ((entries.size() + columns - 1) / columns));
    }

    static void drawRing(GuiGraphics gui, int x, int y, int left, int duration, boolean cooldown) {
        if (duration <= 0) return;
        int frame = Math.max(0, Math.min(63, Math.round(63f * left / duration)));
        if (cooldown) frame = 63 - frame;
        gui.blit(RING, x, y, frame % 16 * 16, frame / 16 * 16, 16, 16, 256, 64);
    }

    private static void draw(GuiGraphics gui, Entry entry, int x, int y) {
        Icon icon = ICONS.get(entry.id());
        if (icon == null) return;
        Mode mode = entry.mode();
        int now = ClientUtils.serverTick;
        int left = (int) Math.max(0, entry.end() - now);
        boolean gray = mode == Mode.COOLDOWN || mode == Mode.CHARGE;
        gui.blit(gray ? icon.gray() : icon.color(), x, y, 0, 0, 16, 16, 16, 16);
        if (mode == Mode.CHARGE) {
            int height = Math.max(1, entry.value() * 16 / 100);
            gui.blit(icon.color(), x, y + 16 - height, 0, 16 - height, 16, height, 16, 16);
        } else if (entry.duration() > 0) {
            drawRing(gui, x, y, left, entry.duration(), gray);
        }
        if (mode == Mode.READY || mode == Mode.FULL) gui.renderOutline(x, y, 16, 16, icon.border());
        if (mode == Mode.ACTIVE_READY) {
            gui.fill(x, y, x + 5, y + 5, 0xff420819);
            gui.fill(x + 1, y + 1, x + 4, y + 4, 0xffff3848);
        }
        int flash = flashes.getOrDefault(entry.id(), 0) - now;
        if (flash > 0 && flash <= 6) gui.fill(x, y, x + 16, y + 16, (flash * 20 << 24) | 0xffffff);
        String label = switch (mode) {
            case STACKS, FULL, CHARGE -> Integer.toString(entry.value());
            case BONUS -> (entry.value() % 10 == 0 ? Integer.toString(entry.value() / 10)
                    : Double.toString(entry.value() / 10.0)) + "%";
            default -> left > 0 ? Integer.toString((left + 19) / 20) : "";
        };
        if (!label.isEmpty()) {
            int color = mode == Mode.FULL ? 0xffffd343 : mode == Mode.CHARGE ? 0xff81eaff : 0xffffffff;
            drawLabel(gui, label, x, y, color);
        }
    }

    static void drawLabel(GuiGraphics gui, String label, int x, int y, int color) {
        Font font = Minecraft.getInstance().font;
        int width = font.width(label);
        float scale = Math.min(.8f, 15f / width);
        gui.pose().pushPose();
        gui.pose().translate(x + 16, y + 16, 10);
        gui.pose().scale(scale, scale, 1);
        gui.fill(-width - 1, -10, 0, 0, 0x9906101e);
        gui.drawString(font, label, -width, -9, color, false);
        gui.pose().popPose();
    }
}
