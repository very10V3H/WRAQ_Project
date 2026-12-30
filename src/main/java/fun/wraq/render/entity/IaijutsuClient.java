package fun.wraq.render.entity;

import com.mojang.blaze3d.vertex.VertexConsumer;
import fun.wraq.common.registry.KeyBoradInput;
import fun.wraq.networking.ModNetworking;
import fun.wraq.process.system.skill.skillv2.SkillCharge;
import fun.wraq.process.system.skill.skillv2.network.IaijutsuS2CPacket;
import fun.wraq.process.system.skill.skillv2.network.SkillV2PlayerTryToReleaseSkillC2SPacket;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(value = Dist.CLIENT)
public final class IaijutsuClient {
    static final Map<AbstractClientPlayer, Integer> holds = new HashMap<>();
    private static final Map<AbstractClientPlayer, Integer> professions = new java.util.WeakHashMap<>();
    private static int localProfession;
    private static boolean pressed;
    private static int released = -100;
    private static int lastCharge;

    public static void press() {
        if (pressed) return;
        pressed = true;
        ModNetworking.sendToServer(new SkillV2PlayerTryToReleaseSkillC2SPacket(1));
    }

    public static void receive(IaijutsuS2CPacket fx) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (fx.ticks() >= 5) {
            IaijutsuRenderer.spawn(fx);
            return;
        }
        if (!(mc.level.getEntity(fx.player()) instanceof AbstractClientPlayer p)) return;
        if (fx.ticks() != IaijutsuS2CPacket.STOP) {
            holds.put(p, p.tickCount - SkillCharge.HOLD_TICKS);
            int profession = switch (fx.ticks()) {
                case IaijutsuS2CPacket.BOW_START -> 1;
                case IaijutsuS2CPacket.MANA_START -> 2;
                case IaijutsuS2CPacket.FIST_START -> 3;
                default -> 0;
            };
            professions.put(p, profession);
            if (p == mc.player) localProfession = profession;
            PlayerActionAnimation.play(p, switch (profession) {
                case 1 -> "heavy_arrow_hold";
                case 2 -> "mana_channel_hold";
                case 3 -> "knuckle_heavy_hold";
                default -> "iaijutsu_hold";
            }, 1);
        } else {
            Integer since = holds.remove(p);
            if (since == null) return;
            if (p == mc.player) {
                released = p.tickCount;
                lastCharge = p.tickCount - since;
            }
            PlayerActionAnimation.play(p, "none", 1);
            professions.remove(p);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null) return;
        boolean cancel = mc.screen != null || !mc.isWindowActive() || !p.isAlive();
        if (pressed && (cancel || !KeyBoradInput.NEW_SKILL_1.isDown())
                && fun.wraq.common.util.ClientUtils.clientPacketLimit > 1) {
            pressed = false;
            ModNetworking.sendToServer(new SkillV2PlayerTryToReleaseSkillC2SPacket(
                    cancel ? SkillCharge.CANCEL : SkillCharge.RELEASE));
        }
        holds.keySet().removeIf(player -> player.isRemoved() || player.level() != mc.level);
        Integer since = holds.get(p);
        if (since != null && !mc.isPaused() && p.tickCount - since == 30) {
            p.playSound(SoundEvents.TRIDENT_RETURN, 0.65f, 1.8f);
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        holds.clear();
        pressed = false;
        released = -100;
        IaijutsuRenderer.clear();
    }

    @SubscribeEvent
    public static void move(MovementInputUpdateEvent e) {
        if (!isSword(e.getEntity())) return;
        e.getInput().forwardImpulse *= 0.4f;
        e.getInput().leftImpulse *= 0.4f;
    }

    public static boolean isChargingRangedSkill(Player player) {
        int profession = professions.getOrDefault(player, -1);
        return holds.containsKey(player) && (profession == 1 || profession == 2);
    }

    static boolean isSword(Player p) {
        return holds.containsKey(p) && professions.getOrDefault(p, -1) == 0;
    }

    static int power() { return CustomStyle.styleOfPower.getColor().getValue(); }

    private static int indicatorColor() {
        return switch (localProfession) {
            case 1 -> CustomStyle.styleOfFlexible.getColor().getValue();
            case 2 -> CustomStyle.styleOfMana.getColor().getValue();
            case 3 -> CustomStyle.styleOfFist.getColor().getValue();
            default -> power();
        };
    }

    @SubscribeEvent
    public static void crosshair(RenderGuiOverlayEvent.Post e) {
        if (!VanillaGuiOverlay.CROSSHAIR.id().equals(e.getOverlay().id())) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        Integer since = holds.get(mc.player);
        float fade = since == null ? (mc.player.tickCount - released + e.getPartialTick()) / 2.5f : 0;
        if (fade < 0 || fade >= 1) return;
        float age = since == null ? lastCharge : mc.player.tickCount - since + e.getPartialTick();
        if (age < 5) return;
        GuiGraphics g = e.getGuiGraphics();
        int scale = Math.max(1, (int) mc.getWindow().getGuiScale());
        g.pose().pushPose();
        try {
            g.pose().translate(g.guiWidth() / 2, g.guiHeight() / 2, 0);
            g.pose().scale(1f / scale, 1f / scale, 1);
            Matrix4f pose = g.pose().last().pose();
            VertexConsumer buffer = g.bufferSource().getBuffer(RenderType.gui());
            drawCornerPair(buffer, pose, scale, age, fade, true);
            if (age >= 15) drawCornerPair(buffer, pose, scale, age, fade, false);
            g.flush();
        } finally {
            g.pose().popPose();
        }
    }

    private static void drawCornerPair(VertexConsumer buffer, Matrix4f pose, int scale, float age, float fade, boolean first) {
        float t = first ? (age - 5) / 10 : (age - 15) / 15;
        float distance = (22 - 14 * Math.min(t, 1) + 9 * fade) * scale;
        float alpha = Math.min(1, .2f + .8f * t) * (1 - fade);
        if (age > 33) alpha *= .9f + .1f * Mth.cos(age * .4f);
        int rgb = indicatorColor();
        if (age >= 30 && age < 33 || first && age >= 15 && age < 17)
            rgb = localProfession == 0 ? 0xffdf76 : (rgb | 0xaaaaaa);

        // 在物理像素上计算 7×1 GUI 单位的两条线。首尾像素分摊小数位移，拐角只混合一次。
        int outer = Mth.ceil(distance);
        float edge = distance - (outer - 1);
        int[] cuts = {0, 1, scale, scale + 1, 7 * scale, 7 * scale + 1};
        float[] along = {edge, 1, 1, 1, 1 - edge};
        float[] across = {edge, 1, 1 - edge, 0, 0};
        int dy = first ? -1 : 1;
        for (int i = 0; i < along.length; i++) {
            if (cuts[i] == cuts[i + 1]) continue;
            for (int j = 0; j < along.length; j++) {
                if (cuts[j] == cuts[j + 1]) continue;
                float coverage = along[i] * across[j] + across[i] * (along[j] - across[j]);
                int opacity = Math.round(255 * alpha * coverage);
                if (opacity == 0) continue;
                int color = rgb | (opacity << 24);
                int x0 = outer - cuts[i], x1 = outer - cuts[i + 1];
                int y0 = dy * (outer - cuts[j]), y1 = dy * (outer - cuts[j + 1]);
                fill(buffer, pose, x0, y0, x1, y1, color);
                fill(buffer, pose, -x0, -y0, -x1, -y1, color);
            }
        }
    }

    private static void fill(VertexConsumer buffer, Matrix4f pose, int x0, int y0, int x1, int y1, int color) {
        int left = Math.min(x0, x1), right = Math.max(x0, x1);
        int top = Math.min(y0, y1), bottom = Math.max(y0, y1);
        buffer.vertex(pose, left, top, 0).color(color).endVertex();
        buffer.vertex(pose, left, bottom, 0).color(color).endVertex();
        buffer.vertex(pose, right, bottom, 0).color(color).endVertex();
        buffer.vertex(pose, right, top, 0).color(color).endVertex();
    }
}
