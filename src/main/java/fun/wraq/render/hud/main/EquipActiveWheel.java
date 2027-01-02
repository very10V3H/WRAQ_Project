package fun.wraq.render.hud.main;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fun.wraq.commands.CombatHudCommand;
import fun.wraq.commands.CombatHudCommand.Indicator;
import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.render.hud.SwiftData;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.equip.WraqMainHandEquip;
import fun.wraq.common.equip.WraqOffHandItem;
import fun.wraq.common.equip.WraqSlotEquip;
import fun.wraq.common.registry.KeyBoradInput;
import fun.wraq.common.util.ClientUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.networking.ModNetworking;
import fun.wraq.process.system.equipbag.EquipActiveRequest;
import fun.wraq.process.system.skill.skillv2.SkillV2;
import fun.wraq.process.system.skill.skillv2.SkillV2.SlotState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;

@Mod.EventBusSubscriber(modid = Utils.MOD_ID, value = Dist.CLIENT)
public final class EquipActiveWheel {
    private static final Minecraft MC = Minecraft.getInstance();
    // 左列四甲，右列从上到下为三个扩展槽和原版副手。
    private static final int[] SLOTS = {0, 1, 2, 3, 5, 6, 7, 4};
    private static final float[] X = new float[8], Y = new float[8];
    private static final int SEGMENTS = 32;
    private static final float[] COS = new float[SEGMENTS + 1], SIN = new float[SEGMENTS + 1];

    static {
        for (int i = 0; i < 8; i++) {
            double angle = Math.toRadians((i % 4) * 22 - 33);
            X[i] = (float) Math.cos(angle) * (i < 4 ? -13 : 13);
            Y[i] = (float) Math.sin(angle) * 13;
        }
        for (int i = 0; i <= SEGMENTS; i++) {
            double angle = i * 2 * Math.PI / SEGMENTS;
            COS[i] = (float) Math.sin(angle);
            SIN[i] = (float) -Math.cos(angle);
        }
    }

    private static LocalPlayer selecting;
    private static List<ItemStack> initial = List.of();
    private static int direction = -1;
    private static int hovered = -1;
    private static int activeMask;
    private static double dx, dy;

    private EquipActiveWheel() {}

    private static boolean available() {
        return MC.player != null && MC.player.isAlive() && !MC.player.isSpectator()
                && MC.screen == null && MC.getOverlay() == null && !MC.options.hideGui
                && MC.isWindowActive() && MC.mouseHandler.isMouseGrabbed();
    }

    private static void cancel() {
        selecting = null;
        initial = List.of();
        dx = dy = 0;
        direction = hovered = -1;
        activeMask = 0;
    }

    // 组合键优先。直接处理按下与抬起，避免 Alt 短按被延迟到下一个 tick。
    public static boolean handleKey(InputEvent.Key event) {
        var active = KeyBoradInput.EquipActive;
        var elements = KeyBoradInput.ElementRoulette;
        while (active.consumeClick()) {}
        while (elements.consumeClick()) {}
        if (event.getAction() == GLFW.GLFW_RELEASE && active.matches(event.getKey(), event.getScanCode())) {
            if (selecting != null) finishSelection(true);
            return false;
        }
        if (event.getAction() != GLFW.GLFW_PRESS || MC.screen != null) return false;
        var key = InputConstants.getKey(event.getKey(), event.getScanCode());
        if (elements.isActiveAndMatches(key)) {
            cancel();
            return true;
        }
        if (selecting != null && event.getKey() == GLFW.GLFW_KEY_ESCAPE) cancel();
        if (active.isActiveAndMatches(key) && available()) {
            var stacks = PlayerAttributes.getEquipBagSlotItems(MC.player);
            if (stacks.stream().anyMatch(s -> !EquipActiveRequest.name(MC.player, s).isEmpty())) {
                cancel();
                // 按键前的转向不参与选取，避免边转身边轻点 Alt 误释放。
                MC.mouseHandler.turnPlayer();
                selecting = MC.player;
                initial = stacks.stream().map(ItemStack::copy).toList();
                for (int i = 0; i < SLOTS.length; i++) {
                    if (!EquipActiveRequest.name(selecting, initial.get(SLOTS[i])).isEmpty()) activeMask |= 1 << i;
                }
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && selecting != null
                && (MC.player != selecting || !available())) cancel();
    }

    public static boolean move(double x, double y) {
        if (selecting == null) return false;
        if (MC.player != selecting || !available()) {
            cancel();
            return false;
        }
        dx += x;
        dy += y;
        int sector = -1;
        if (dx * dx + dy * dy >= 81) {
            double best = -Double.MAX_VALUE;
            for (int i = 0; i < SLOTS.length; i++) {
                double score = dx * X[i] + dy * Y[i];
                if (score > best) {
                    best = score;
                    sector = i;
                }
            }
        }
        // 单独记录鼠标所在扇区，避免跳过空槽后下一帧又反向选回。
        if (sector != hovered) {
            direction = resolveDirection(sector, hovered, direction, activeMask);
            hovered = sector;
        }
        return true;
    }

    static int resolveDirection(int sector, int previous, int selected, int mask) {
        if (sector < 0) return -1;
        if ((mask & (1 << sector)) != 0) return sector;
        // 只有已经选中同侧主动装备时才沿移动方向补位，不跨越准星。
        if (selected < 0 || selected / 4 != sector / 4) return -1;
        int step = Integer.compare(sector, previous);
        if (step == 0) return selected;
        int start = sector / 4 * 4;
        for (int i = sector + step; i >= start && i < start + 4; i += step) {
            if ((mask & (1 << i)) != 0) return i;
        }
        return -1;
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void onMousePress(InputEvent.MouseButton.Pre event) {
        if (selecting == null || event.getAction() != GLFW.GLFW_PRESS) return;
        int button = event.getButton();
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT && button != GLFW.GLFW_MOUSE_BUTTON_RIGHT) return;
        event.setCanceled(true);
        finishSelection(button == GLFW.GLFW_MOUSE_BUTTON_LEFT);
    }

    private static void finishSelection(boolean confirm) {
        if (selecting != MC.player || !available()) {
            cancel();
            return;
        }
        // 消费最后一段鼠标移动，避免关闭后视角跳动或按旧方向释放。
        MC.mouseHandler.turnPlayer();
        if (confirm) release();
        else cancel();
    }

    private static void release() {
        if (direction >= 0 && selecting == MC.player && available()) {
            int slot = SLOTS[direction];
            ItemStack stack = PlayerAttributes.getEquipBagSlotItems(selecting).get(slot);
            if (stack.is(initial.get(slot).getItem()) && !EquipActiveRequest.name(selecting, stack).isEmpty()
                    && !selecting.getCooldowns().isOnCooldown(stack.getItem())) {
                ModNetworking.sendToServer(new EquipActiveRequest(slot, Item.getId(stack.getItem())));
            }
        }
        cancel();
    }

    private static int color(Item item) {
        Style style = item instanceof WraqArmor armor ? armor.getMainStyle()
                : item instanceof WraqMainHandEquip weapon ? weapon.getMainStyle()
                : item instanceof WraqOffHandItem offhand ? offhand.getMainStyle()
                : item instanceof WraqSlotEquip passive ? passive.getMainStyle() : Style.EMPTY;
        return style == null || style.getColor() == null ? 0xFFFFFF : style.getColor().getValue() & 0xFFFFFF;
    }

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        if (!available() || (!ClientUtils.isInBattle && selecting == null)) return;
        GuiGraphics g = event.getGuiGraphics();
        var stacks = PlayerAttributes.getEquipBagSlotItems(MC.player);
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        if (selecting != null) {
            g.pose().pushPose();
            g.pose().translate(cx, g.guiHeight() - 51, 0);
            g.pose().scale(0.75F, 0.75F, 1);
            String key = KeyBoradInput.EquipActive.getTranslatedKeyMessage().getString();
            g.drawCenteredString(MC.font, "松开 " + key + " 或左键释放、右键关闭", 0, 0, 0xFFFFFFFF);
            g.pose().popPose();
        }
        int selected = direction;
        if (selected >= 0) {
            int slot = SLOTS[selected];
            ItemStack current = stacks.get(slot);
            if (!current.is(initial.get(slot).getItem()) || EquipActiveRequest.name(MC.player, current).isEmpty()) {
                selected = -1;
            }
        }
        boolean skills = ClientUtils.isInBattle && SkillV2.clientSlotStates != 0 && CombatHudCommand.visible(Indicator.SKILL);
        boolean rolling = ClientUtils.isInBattle && CombatHudCommand.visible(Indicator.ROLLING);
        if (skills) drawBars(g, cx, cy, event.getPartialTick(), false);
        if (rolling) drawBars(g, cx, cy, event.getPartialTick(), true);
        boolean drawn = skills || rolling;
        boolean active = selecting != null || CombatHudCommand.visible(Indicator.ACTIVE);
        for (int i = 0; active && i < SLOTS.length; i++) {
            ItemStack stack = stacks.get(SLOTS[i]);
            if (i == selected || EquipActiveRequest.name(MC.player, stack).isEmpty()) continue;
            float remaining = MC.player.getCooldowns().getCooldownPercent(stack.getItem(), event.getPartialTick());
            drawDot(g, cx + X[i], cy + Y[i], color(stack.getItem()), remaining, selected >= 0 ? 64 : 255);
            drawn = true;
        }
        if (drawn) g.flush();
        if (selected >= 0) {
            drawSelection(g, stacks.get(SLOTS[selected]), cx + Math.round(X[selected]) + (selected < 4 ? -7 : 7),
                    cy + Math.round(Y[selected]), selected < 4);
        }
        if (selecting != null) drawCursor(g, cx, cy);
    }

    private static void drawCursor(GuiGraphics g, int cx, int cy) {
        double distance = Math.hypot(dx, dy);
        if (distance == 0) return;
        float length = (float) Math.min(17, distance / MC.getWindow().getGuiScale());
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotation((float) Math.atan2(dy, dx)));
        g.pose().scale(.25f, .25f, 1);
        if (length > 3) g.fill(12, -1, Math.round(length * 4), 1, 0xCCFFFFFF);
        g.pose().popPose();
        drawDot(g, cx + (float)(length * dx / distance), cy + (float)(length * dy / distance), 0xFFFFFF, 0, 255);
        g.pose().popPose();
        g.flush();
    }

    private static void drawBars(GuiGraphics g, int cx, int cy, float partialTick, boolean rolling) {
        // 约 17 个 GUI 像素宽，按物理像素对齐。低缩放只画下沿，避免描边吞掉填充。
        float scale = (float) MC.getWindow().getGuiScale();
        int gap = Math.max(1, Math.round(scale));
        int width = Math.max(3, Math.round(3.5f * scale));
        int height = Math.max(2, Math.round(.75f * scale));
        int border = height >= 3 ? 1 : 0;
        int slots = rolling ? 3 : 4;
        int start = Math.round(cx * scale - (slots * width + (slots - 1) * gap) * .5f);
        int y = Math.round((cy + 12) * scale) + (rolling ? height + gap : 0);
        int bottom = y + height - 1;
        var pose = g.pose();
        pose.pushPose();
        pose.scale(1 / scale, 1 / scale, 1);
        Matrix4f matrix = pose.last().pose();
        VertexConsumer out = g.bufferSource().getBuffer(RenderType.gui());
        double charges = rolling ? SwiftData.getCurrentSwift() / (100.0 / 3) : 0;
        for (int slot = 1; slot <= slots; slot++) {
            SlotState state = rolling ? (charges + 1e-9 >= slot ? SlotState.READY : SlotState.COOLING)
                    : SlotState.read(SkillV2.clientSlotStates, slot);
            if (state == SlotState.EMPTY) continue;
            int x = start + (slot - 1) * (width + gap);
            int color = rolling ? CustomStyle.styleOfFlexible.getColor().getValue() : switch (state) {
                case LOW_MANA -> 0x759FFF;
                case BLOCKED -> 0xAAAAAA;
                default -> slot == 4 ? 0xFFD43A : 0x4FFFFF;
            };
            int alpha = switch (state) {
                case READY -> 255;
                case COOLING -> 77;
                default -> 64;
            };
            if (selecting != null) alpha = Math.round(alpha * .25f);
            int fill = width - 2 * border;
            if (rolling) {
                fill = (int) Math.round(fill * Math.max(0, Math.min(1, charges - slot + 1)));
            } else if (state == SlotState.COOLING) {
                int left = SkillV2.clientLeftCooldownTick.getOrDefault(slot, 0);
                int total = SkillV2.clientOriginCooldownTick.getOrDefault(slot, 0);
                float progress = total > 0 ? 1 - (left - partialTick) / total : 0;
                fill = Math.round(fill * Math.max(0, Math.min(1, progress)));
            }
            int edge = x + border + fill;
            int outline = alpha << 24;
            if (border > 0) {
                rect(out, matrix, x, y, x + width, y + 1, outline);
                rect(out, matrix, x, y + 1, x + 1, bottom, outline);
                rect(out, matrix, x + width - 1, y + 1, x + width, bottom, outline);
            }
            rect(out, matrix, x, bottom, x + width, bottom + 1, outline);
            rect(out, matrix, x + border, y + border, edge, bottom, outline | color);
            rect(out, matrix, edge, y + border, x + width - border, bottom, outline | 0x142434);
        }
        pose.popPose();
    }

    private static void rect(VertexConsumer out, Matrix4f matrix, int x, int y, int right, int bottom, int color) {
        if (right <= x) return;
        out.vertex(matrix, x, y, 0).color(color).endVertex();
        out.vertex(matrix, x, bottom, 0).color(color).endVertex();
        out.vertex(matrix, right, bottom, 0).color(color).endVertex();
        out.vertex(matrix, right, y, 0).color(color).endVertex();
    }

    private static void drawSelection(GuiGraphics g, ItemStack stack, int x, int y, boolean left) {
        Item item = stack.getItem();
        String label = EquipActiveRequest.name(MC.player, stack);
        var cooldowns = MC.player.getCooldowns();
        float remaining = cooldowns.getCooldownPercent(item, 0);
        if (remaining > 0) {
            // 相邻两刻的冷却比例差等于总时长的倒数，包含服务端的冷却缩减。
            float step = remaining - cooldowns.getCooldownPercent(item, 1);
            if (step > 0) label += String.format(Locale.ROOT, " %.1fs", remaining / step / 20);
        }
        g.pose().pushPose();
        g.pose().translate(x - 6, y - 6, 0);
        g.pose().scale(0.75f, 0.75f, 1);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
        g.drawString(MC.font, label, left ? x - 9 - MC.font.width(label) : x + 9, y - 4,
                0xFF000000 | color(item), true);
    }

    private static void drawDot(GuiGraphics g, float x, float y, int rgb, float remaining, int alpha) {
        VertexConsumer out = g.bufferSource().getBuffer(RenderType.gui());
        Matrix4f matrix = g.pose().last().pose();
        int edge = alpha << 24;
        int bright = edge | rgb;
        int dim = edge | ((rgb & 0xFCFCFC) >> 2);
        int lit = Math.round((1 - remaining) * SEGMENTS);
        // 内外缘各用约一个物理像素过渡，避免 GUI 缩放后出现阶梯。
        float aa = (float) Math.min(0.36, 0.5 / MC.getWindow().getGuiScale());
        for (int i = 0; i < SEGMENTS; i++) {
            int fill = remaining <= 0 || i < lit ? bright : dim;
            band(out, matrix, x, y, 1.48f - aa, 1.48f + aa, i, edge, 0);
            band(out, matrix, x, y, 1.08f, 1.48f - aa, i, edge, edge);
            band(out, matrix, x, y, 0.98f, 1.08f, i, fill, edge);
            if (remaining <= 0) {
                band(out, matrix, x, y, 0, 0.98f, i, fill, fill);
            } else {
                band(out, matrix, x, y, 0.34f, 0.57f, i, 0, edge);
                band(out, matrix, x, y, 0.57f, 0.68f, i, edge, fill);
                band(out, matrix, x, y, 0.68f, 0.98f, i, fill, fill);
            }
        }
    }

    private static void band(VertexConsumer out, Matrix4f matrix, float x, float y,
                             float inner, float outer, int i, int inside, int outside) {
        out.vertex(matrix, x + COS[i] * inner, y + SIN[i] * inner, 0).color(inside).endVertex();
        out.vertex(matrix, x + COS[i + 1] * inner, y + SIN[i + 1] * inner, 0).color(inside).endVertex();
        out.vertex(matrix, x + COS[i + 1] * outer, y + SIN[i + 1] * outer, 0).color(outside).endVertex();
        out.vertex(matrix, x + COS[i] * outer, y + SIN[i] * outer, 0).color(outside).endVertex();
    }
}
