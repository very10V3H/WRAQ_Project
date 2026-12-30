package fun.wraq.process.system.bgm;

import fun.wraq.commands.ClientTimeCommand;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

import java.util.*;

final class PlayerTabs {
    private String tab = "", query = "";
    private int target, page;
    private boolean dragging;

    void reset() {
        tab = query = "";
        page = 0;
        dragging = false;
    }

    private static int minutes(long ticks) {
        return Math.floorMod(ticks + 6000, 24000) * 60 / 1000;
    }

    void openTime() {
        tab = "clock";
        target = minutes(ClientTimeCommand.displayTime(Minecraft.getInstance().level));
    }

    private List<Integer> matches() {
        var tracks = InventoryMusic.tracks();
        var result = new ArrayList<Integer>();
        String needle = query.toLowerCase(Locale.ROOT);
        for (int i = 0; i < tracks.size(); i++) {
            var t = tracks.get(i);
            if ((t.title() + " " + t.artist() + " " + t.group()).toLowerCase(Locale.ROOT).contains(needle)) result.add(i);
        }
        return result;
    }

    Object state() {
        if (tab.equals("clock")) {
            var level = Minecraft.getInstance().level;
            return Map.of("tab",tab,"target",target,"shown",minutes(ClientTimeCommand.displayTime(level)),
                    "server",minutes(level.getDayTime()),"fixed",ClientTimeCommand.isFixed());
        }
        if (!tab.equals("list")) return Map.of("tab", "");
        List<Integer> ids = matches();
        var rows = new ArrayList<>();
        for (int i : ids.stream().skip(page * 5L).limit(5).toList()) {
            var t = InventoryMusic.tracks().get(i);
            rows.add(Map.of("title", t.title(), "group", t.group(), "durationMs", t.durationMs(),
                    "current", i == InventoryMusic.selected()));
        }
        return Map.of("tab",tab,"page",(page + 1) + " / " + Math.max(1,(ids.size() + 4) / 5),
                "query",query,"rows",rows);
    }

    boolean click(double x, double y) {
        if (tab.equals("clock")) {
            if (Math.hypot(x - 221, y - 230) <= 203) {
                dragging = true;
                drag(x, y);
            } else if (y >= 304 && y <= 364 && ((x >= 450 && x <= 609) || (x >= 621 && x <= 780))) {
                ClientTimeCommand.setDisplayMinutes(x < 610 ? -1 : target);
                reset();
            }
        } else if (tab.equals("list")) {
            if (x >= 28 && x < 812 && y >= 82 && y < 377) {
                var ids = matches();
                int row = page * 5 + (int) ((y - 82) / 59);
                if (row < ids.size()) {
                    InventoryMusic.select(ids.get(row));
                    reset();
                }
            } else if (y >= 390 && y <= 442) {
                if (x >= 202 && x < 332) scroll(1);
                if (x >= 508 && x < 638) scroll(-1);
            }
        } else if (y >= 12 && y <= 64 && x >= 385 && x < 545) InventoryMusic.cycleMode();
        else if (y >= 12 && y <= 64 && x >= 559 && x < 685) {
            tab = "list";
            page = InventoryMusic.selected() / 5;
        } else return false;
        return true;
    }

    void drag(double x, double y) {
        if (!dragging || Math.hypot(x - 221, y - 230) < 20) return;
        double angle = Math.atan2(x - 221, 230 - y);
        target = Math.floorMod(720 + (int) Math.round(angle * 720 / Math.PI), 1440);
    }

    void release() { dragging = false; }

    void scroll(int direction) {
        if (tab.equals("clock")) target = Math.floorMod(target + direction * 5, 1440);
        if (tab.equals("list")) page = Math.max(0, Math.min((matches().size() - 1) / 5, page - direction));
    }

    boolean type(char c) {
        if (!tab.equals("list")) return false;
        if (!Character.isISOControl(c) && query.length() < 48) {
            query += c;
            page = 0;
        }
        return true;
    }

    boolean key(int key) {
        if (tab.isEmpty()) return false;
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            reset();
            return true;
        }
        if (!tab.equals("list")) return false;
        if (key == GLFW.GLFW_KEY_BACKSPACE && !query.isEmpty()) {
            query = query.substring(0,query.offsetByCodePoints(query.length(),-1));
            page = 0;
        } else if (Screen.isPaste(key)) {
            for (char c : Minecraft.getInstance().keyboardHandler.getClipboard().toCharArray()) type(c);
        }
        return true;
    }
}
