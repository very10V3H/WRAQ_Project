package fun.wraq.process.system.tower;

import com.github.L_Ender.cataclysm.init.ModEntities;
import fun.wraq.common.registry.ModEntityType;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.Utils;
import fun.wraq.networking.ModNetworking;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

import java.util.List;

public class TowerScreen extends Screen {
    private static final ResourceLocation LIGHT = new ResourceLocation(Utils.MOD_ID, "textures/gui/illustrate_ambient.png");
    private static final int INK = 0xFF153C5A, TEAL = 0xFF006880, MUTED = 0xFF446783;
    private static final int[] MEDALS = {0xFFAC6300, 0xFF526B85, 0xFFA44520};
    private static final List<Component> STARS = List.of(
            Component.literal("今日星级 · 每日刷新").withStyle(ChatFormatting.AQUA),
            Component.literal("四星 ≤ " + Tower.FOUR_STAR_SECONDS + " 秒    三星 ≤ " + Tower.THREE_STAR_SECONDS + " 秒"),
            Component.literal("二星 ≤ " + Tower.TWO_STAR_SECONDS + " 秒    一星 ≤ " + Tower.ONE_STAR_SECONDS + " 秒"),
            Component.literal("满星后可继续竞速，不重复发放星级奖励"));
    private int left, right, split, top, selected, ticks, lastUpdate;
    private int requested = -1;
    private TowerBoard board;
    private Button start;
    private Mob portrait;

    public TowerScreen(int floor) {
        super(Component.literal("本源回廊"));
        selected = Math.max(0, Math.min(Tower.levelRequire.length - 1, floor));
    }

    @Override
    protected void init() {
        int w = Math.min(width - 8, 396);
        left = (width - w) / 2;
        right = left + w;
        split = left + Math.min(127, w / 3 + 5);
        top = height / 2 - 112;
        addRenderableWidget(Button.builder(Component.literal("×"), b -> onClose())
                .pos(right - 20, top + 3).size(16, 16).build());
        start = addRenderableWidget(Button.builder(Component.literal("同步中"), b -> {
            requested = ticks;
            b.active = false;
            ModNetworking.sendToServer(new TowerChallengeC2SPacket(selected));
        }).pos((split + right) / 2 - 55, top + 198).size(110, 20).build());
        start.active = false;
        ModNetworking.sendToServer(new TowerBoard.Request());
    }

    void receive(TowerBoard update) {
        if (update.floors().size() != Tower.levelRequire.length) return;
        board = update;
        lastUpdate = ticks;
        if (requested >= 0 && board.floors().stream().anyMatch(TowerBoard.Floor::ownRun)) onClose();
    }

    @Override
    public void tick() {
        if (++ticks % 20 == 0) ModNetworking.sendToServer(new TowerBoard.Request());
        if (requested >= 0 && ticks - requested >= 20) requested = -1;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == 0 && x >= left + 2 && x < split && y >= top + 23 && y < top + 221) {
            int index = (int) (y - top - 23) / 33;
            if (selected != index) {
                selected = index;
                portrait = null;
                start.active = false;
            }
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public void render(GuiGraphics g, int x, int y, float partial) {
        renderBackground(g);
        g.fill(left, top, right, top + 224, INK);
        g.blit(LIGHT, left + 2, top + 2, 0, 0, right - left - 4, 220, right - left - 4, 220);
        g.fill(left + 2, top + 2, right - 2, top + 21, 0xAFFFFFFF);
        g.fill(split, top + 21, split + 1, top + 222, 0x88457593);
        text(g, "本源回廊", left + 9, top + 7, INK);
        List<Component> tooltip = null;
        boolean fresh = board != null && ticks - lastUpdate < 60;
        int stars = 0, weeklyStars = 0;
        for (int i = 0; i < Tower.levelRequire.length; i++) {
            TowerBoard.Floor floor = board == null ? null : board.floors().get(i);
            int row = top + 23 + i * 33;
            boolean hot = x >= left + 2 && x < split && y >= row && y < row + 33;
            drawRow(g, i, row, floor, hot);
            if (floor != null) {
                stars += floor.stars();
                if (floor.weekly() > 0) weeklyStars += Tower.starsFor(floor.weekly());
            }
            if (hot) tooltip = STARS;
        }
        text(g, "本周星级  " + (board == null ? "--" : weeklyStars) + " / " + 4 * Tower.levelRequire.length,
                right - 205, top + 7, TEAL);
        text(g, "今日星级  " + (board == null ? "--" : stars) + " / " + 4 * Tower.levelRequire.length,
                right - 108, top + 7, TEAL);
        TowerBoard.Floor floor = board == null ? null : board.floors().get(selected);
        ChallengePreview preview = PREVIEWS.get(selected);
        int dx = split + 8, end = right - 7, mid = (dx + end) / 2;
        g.fill(dx, top + 26, end, top + 79, 0x66FFFFFF);
        text(g, "本源回廊 " + Tower.numToRoma[selected] + "   Lv." + Tower.levelRequire[selected],
                dx + 6, top + 31, INK);
        fit(g, preview.first().getString(), dx + 6, top + 45, end - dx - 60, INK);
        fit(g, preview.second().getString(), dx + 6, top + 56, end - dx - 60, INK);
        text(g, "限时 " + Tower.ONE_STAR_SECONDS + " 秒", dx + 6, top + 68, TEAL);
        drawPortrait(g, end - 27, top + 74, x, y);
        if (x >= dx && x < end && y >= top + 26 && y < top + 79) tooltip = preview.details();

        g.fill(dx, top + 83, end, top + 112, 0xB5FFFFFF);
        g.fill(mid, top + 87, mid + 1, top + 108, 0x66397998);
        personal(g, (dx + mid) / 2, "个人历史最佳", floor == null ? 0 : floor.best(), MEDALS[0]);
        personal(g, (mid + end) / 2, "个人本周最佳", floor == null ? 0 : floor.weekly(), TEAL);
        drawRanking(g, dx, mid - 1, "全服历史最佳", floor == null ? List.of() : floor.top());
        drawRanking(g, mid + 1, end, "全服本周最佳", floor == null ? List.of() : floor.weekTop());
        if ((x >= mid && x < end && y >= top + 83 && y < top + 178)
                || (x >= right - 205 && x < right - 108 && y >= top && y < top + 21)) {
            tooltip = List.of(Component.literal("服务器时间每周日 04:00 刷新周榜"),
                    Component.literal("每人仅保留本层最快通关用时"));
        }

        boolean locked = minecraft.player.experienceLevel < Tower.levelRequire[selected];
        boolean busy = fresh && floor.busy();
        boolean playing = fresh && board.floors().stream().anyMatch(TowerBoard.Floor::ownRun);
        String status = !fresh ? "正在同步回廊状态…" : busy ? "挑战中  " + floor.challenger() + "  " + live(floor)
                : locked ? "需要达到 Lv." + Tower.levelRequire[selected] : "首波出现后计时 · 准备 5 秒";
        center(g, status, mid, top + 184, busy ? 0xFF863809 : INK);
        start.active = fresh && !busy && !playing && !locked && requested < 0;
        start.setMessage(Component.literal(!fresh ? "同步中" : busy || playing ? "挑战中" : locked ? "等级不足"
                : requested >= 0 ? "进入中…" : floor.stars() == 4 ? "再次挑战" : "开始挑战"));
        super.render(g, x, y, partial);
        if (tooltip != null) g.renderComponentTooltip(font, tooltip, x, y);
    }

    private void drawRow(GuiGraphics g, int index, int y, TowerBoard.Floor floor, boolean hot) {
        boolean active = selected == index;
        int x = left + 5;
        boolean busy = floor != null && floor.busy() && ticks - lastUpdate < 60;
        g.fill(x, y, split - 3, y + 32, active ? 0xFF186990 : hot ? 0xBFFFFFFF : 0x55FFFFFF);
        if (active) g.fill(x, y, x + 2, y + 32, 0xFF46FFFF);
        int color = active ? 0xFFFFFFFF : minecraft.player.experienceLevel < Tower.levelRequire[index] ? MUTED : INK;
        text(g, "回廊 " + Tower.numToRoma[index], x + 5, y + (busy ? 1 : 4), color);
        text(g, "Lv." + Tower.levelRequire[index], split - 43, y + (busy ? 1 : 4), color);
        g.pose().pushPose();
        g.pose().translate(x + 3, y + (busy ? 10 : 15), 0);
        g.pose().scale(0.68f, 0.68f, 1);
        for (int j = 0; j < 4; j++) {
            var star = floor != null && floor.stars() > j ? ModItems.WORLD_SOUL_5.get() : ModItems.WORLDSOUL_HOLLOW.get();
            g.renderItem(star.getDefaultInstance(), 15 * j, 0);
        }
        g.pose().popPose();
        String time = best(floor == null ? 0 : floor.weekly());
        text(g, time, split - 7 - font.width(time), y + (busy ? 11 : 17), color);
        if (busy) fit(g, "挑战中 " + floor.challenger() + " " + live(floor), x + 5, y + 22,
                split - x - 11, active ? 0xFFFFE69D : 0xFF883C12);
    }

    private String live(TowerBoard.Floor floor) {
        int elapsed = Math.min(Tower.LIMIT, floor.elapsed() + Math.min(20, ticks - lastUpdate));
        return elapsed < 0 ? "准备 " + ((-elapsed + 19) / 20) + "s" : TowerBoard.time(elapsed);
    }

    private String best(int time) { return TowerBoard.time(time == 0 ? -1 : time); }

    private void personal(GuiGraphics g, int x, String label, int time, int color) {
        center(g, label, x, top + 87, INK);
        center(g, best(time), x, top + 100, color);
    }

    private void drawRanking(GuiGraphics g, int x, int end, String label, List<TowerRecords.Result> results) {
        g.fill(x, top + 116, end, top + 178, 0x94FFFFFF);
        g.fill(x, top + 116, end, top + 131, 0xFF35698D);
        center(g, label, (x + end) / 2, top + 120, 0xFFFFFFFF);
        for (int i = 0; i < 3; i++) {
            int y = top + 135 + i * 15;
            var result = i < results.size() ? results.get(i) : null;
            boolean self = result != null && result.id().equals(minecraft.player.getUUID());
            if (self) g.fill(x, y - 3, end, y + 11, 0x8833EFD6);
            text(g, Integer.toString(i + 1), x + 4, y, MEDALS[i]);
            String time = best(result == null ? 0 : result.ticks());
            int tx = end - 4 - font.width(time);
            fit(g, result == null ? "暂无" : result.name(), x + 15, y, tx - x - 17, INK);
            text(g, time, tx, y, INK);
        }
    }

    private void drawPortrait(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        if (portrait == null) {
            var level = minecraft.level;
            portrait = switch (selected) {
                case 0 -> ModEntityType.PLAINIE.get().create(level);
                case 1 -> ModEntities.IGNITED_REVENANT.get().create(level);
                case 2 -> ModEntityType.ICE_KNIGHT.get().create(level);
                case 3 -> ModEntityType.SKIN_MONSTER.get().create(level);
                default -> EntityType.ZOMBIE.create(level);
            };
            if (portrait == null) return;
            if (selected == 3) {
                ((fun.wraq.entities.entities.skinmob.VmdSkinMonster) portrait).setSkinFile("castle_lord");
                portrait.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, ModItems.CASTLE_SCEPTRE.get().getDefaultInstance());
            }
            if (selected > 3) {
                var helmet = switch (selected) {
                    case 3 -> ModItems.MOB_ARMOR_TOWER_4_FLOOR_HELMET.get();
                    case 4 -> ModItems.MOB_ARMOR_TOWER_5_FLOOR_HELMET.get();
                    default -> ModItems.MOB_ARMOR_TOWER_6_FLOOR_HELMET.get();
                };
                TowerMob.equipElement(portrait, selected, helmet);
                if (selected == 4) portrait.setBaby(true);
            }
        }
        int scale = selected == 1 ? 12 : 20;
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, x, y, scale,
                (x - mouseX) * 0.3f, (y - 24 - mouseY) * 0.3f, portrait);
    }

    private void fit(GuiGraphics g, String text, int x, int y, int width, int color) {
        float scale = Math.min(1f, (float) width / Math.max(1, font.width(text)));
        g.pose().pushPose();
        g.pose().translate(x, y + 4 * (1 - scale), 0);
        g.pose().scale(scale, scale, 1);
        text(g, text, 0, 0, color);
        g.pose().popPose();
    }

    private void text(GuiGraphics g, String text, int x, int y, int color) {
        g.drawString(font, text, x, y, color, false);
    }

    private void center(GuiGraphics g, String text, int x, int y, int color) {
        text(g, text, x - font.width(text) / 2, y, color);
    }

    private record ChallengePreview(Component first, Component second, List<Component> details) {}

    private static Component wave(int number, String description) {
        return Component.literal("第" + number + "波  ").withStyle(ChatFormatting.AQUA)
                .append(Component.literal(description).withStyle(ChatFormatting.WHITE));
    }

    private static final List<ChallengePreview> PREVIEWS = List.of(
            new ChallengePreview(wave(1, "清除 16 只怪物"), wave(2, "普莱尼、紫水晶巨蟹"), List.of(
                    wave(1, "共 16 只"),
                    Component.literal("平原僵尸 ×4、森林僵尸 ×4"),
                    Component.literal("炽魂 ×4、被遗忘的矿工 ×4"),
                    wave(2, "击败两名领主"),
                    Component.literal("普莱尼 ×1、紫水晶巨蟹 ×1"))),
            new ChallengePreview(wave(1, "清除 12 只怪物"), wave(2, "燃魂和 6 名随从"), List.of(
                    wave(1, "共 12 只"),
                    Component.literal("澈源溺尸 ×3、脆弱的岩灵 ×3"),
                    Component.literal("熔岩聚合物 ×3、猪灵 ×3"),
                    wave(2, "击败燃魂及全部随从"),
                    Component.literal("燃魂 ×1、下界遗骸 ×3、凋零骷髅 ×3"))),
            new ChallengePreview(Component.literal("冰霜骑士 ×1").withStyle(CustomStyle.styleOfIce),
                    Component.literal("仅一波，击败即通关"), List.of(
                    wave(1, "冰霜骑士 ×1"),
                    Component.literal("生命降至 50% 时，引导 3 秒后释放暴风雪"),
                    Component.literal("生命低于 25% 时，获得最大生命值 40% 的护盾"))),
            new ChallengePreview(wave(1, "怀德风骨 ×12、唤风者 ×4"), wave(2, "城主与八名援军"),
                    List.of(wave(1, "四个刷新点，每处怀德风骨 ×3、唤风者 ×1"),
                            wave(2, "暗黑城堡城主、护卫 ×4、统领 ×2、弓手 ×2"),
                            Component.literal("击败城主和所有援军后通关"))),
            new ChallengePreview(wave(1, "本源凛冰元素 ×12"), wave(2, "本源凛冰元素 ×12"),
                    List.of(Component.literal("共两波，每波击败 12 只本源凛冰元素"),
                            Component.literal("挑战时间越长，你造成的伤害越低"))),
            new ChallengePreview(wave(1, "本源怒雷元素 ×4"), wave(2, "本源怒雷元素 ×4"),
                    List.of(Component.literal("共两波，每波击败 4 只本源怒雷元素"),
                            Component.literal("存活的怒雷元素会定期召唤落雷")))
    );

    @Override
    public boolean isPauseScreen() {
        return false;
    }

}
