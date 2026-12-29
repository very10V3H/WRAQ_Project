package fun.wraq.render.entity;

import fun.wraq.common.registry.KeyBoradInput;
import fun.wraq.networking.ModNetworking;
import fun.wraq.process.system.skill.skillv2.SkillCharge;
import fun.wraq.process.system.skill.skillv2.network.IaijutsuS2CPacket;
import fun.wraq.process.system.skill.skillv2.network.SkillV2PlayerTryToReleaseSkillC2SPacket;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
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
        int x = g.guiWidth() / 2, y = g.guiHeight() / 2;
        for (int i = 0; i < 4; i++) {
            float t = i < 2 ? (age - 5) / 10 : (age - 15) / 15;
            if (t < 0) continue;
            int dx = i % 2 == 0 ? 1 : -1, dy = i < 2 ? -dx : dx;
            int d = Math.round(22 - 14 * Math.min(t, 1) + 9 * fade);
            float alpha = Math.min(1, .2f + .8f * t);
            if (age > 33) alpha *= .9f + .1f * Mth.cos(age * .4f);
            int rgb = indicatorColor();
            if (age >= 30 && age < 33 || i < 2 && age >= 15 && age < 17)
                rgb = localProfession == 0 ? 0xffdf76 : (rgb | 0xaaaaaa);
            int color = rgb | (int) (255 * alpha * (1 - fade)) << 24;
            int u = x + dx * d, v = y + dy * d;
            g.fill(u, v, u - dx * 7, v - dy * 2, color);
            g.fill(u, v, u - dx * 2, v - dy * 7, color);
        }
    }
}
