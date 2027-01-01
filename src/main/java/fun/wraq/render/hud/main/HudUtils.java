package fun.wraq.render.hud.main;

import fun.wraq.common.util.Utils;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class HudUtils {
    public static String formatHundredths(double value) {
        return BigDecimal.valueOf(value).movePointRight(2).setScale(2, RoundingMode.HALF_UP)
                .stripTrailingZeros().toPlainString();
    }

    public static void drawAttributeValue(GuiGraphics graphics, Font font, String value, int x, int y,
                                          int color, int maxWidth, boolean centered) {
        int width = font.width(value);
        float scale = Math.min(1f, (float) maxWidth / Math.max(1, width));
        graphics.pose().pushPose();
        graphics.pose().translate(x, y + (1 - scale) * font.lineHeight / 2, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, value, centered ? -width / 2 : 0, 0, color, true);
        graphics.pose().popPose();
    }

    public static final ResourceLocation ATTACK = new ResourceLocation(Utils.MOD_ID,
            "textures/hud/attack0.png");
    public static final ResourceLocation DEFENCE_PENETRATION = new ResourceLocation(Utils.MOD_ID,
            "textures/hud/breakdefence.png");
    public static final ResourceLocation COOL_DOWN = new ResourceLocation(Utils.MOD_ID,
            "textures/hud/cooldown0.png");
    public static final ResourceLocation CRIT_DAMAGE = new ResourceLocation(Utils.MOD_ID,
            "textures/hud/critdamage0.png");
    public static final ResourceLocation CRIT_RATE = new ResourceLocation(Utils.MOD_ID,
            "textures/hud/critrate0.png");
    public static final ResourceLocation DEFENCE = new ResourceLocation(Utils.MOD_ID,
            "textures/hud/defence0.png");
    public static final ResourceLocation MANA_DAMAGE = new ResourceLocation(Utils.MOD_ID,
            "textures/hud/manadamage0.png");
    public static final ResourceLocation MANA_DEFENCE = new ResourceLocation(Utils.MOD_ID,
            "textures/hud/manadefence0.png");
    public static final ResourceLocation MANA_DEFENCE_PENETRATION = new ResourceLocation(Utils.MOD_ID,
            "textures/hud/manadefencebreak0.png");
    public static final ResourceLocation MANA_REPLY = new ResourceLocation(Utils.MOD_ID,
            "textures/hud/manareply0.png");
    public static final ResourceLocation SPEED = new ResourceLocation(Utils.MOD_ID,
            "textures/hud/speed0.png");
    public static final ResourceLocation HEALTH_STEAL = new ResourceLocation(Utils.MOD_ID,
            "textures/hud/healsteal0.png");

    public static final ResourceLocation MANA_HEALTH_STEAL = new ResourceLocation(Utils.MOD_ID,
            "textures/hud/mana_health_steal.png");
    public static final ResourceLocation SWIFT = new ResourceLocation(Utils.MOD_ID,
            "textures/hud/swift.png");
    public static final ResourceLocation DODGE = new ResourceLocation(Utils.MOD_ID,
            "textures/hud/dodge.png");
    public static final ResourceLocation HEALTH_RECOVER = new ResourceLocation(Utils.MOD_ID,
            "textures/hud/healthrecover.png");
    public static final ResourceLocation ATTACK_SPEED = new ResourceLocation(Utils.MOD_ID,
            "textures/hud/attack_speed.png");

    public static final ResourceLocation EMPTYMANA = new ResourceLocation(Utils.MOD_ID,
            "textures/hud/emptymana.png");
    public static final ResourceLocation DEFENCE_PENETRATION0 = new ResourceLocation(Utils.MOD_ID,
            "textures/hud/breakdefence0.png");
    public static final ResourceLocation MANA_PENETRATION0 = new ResourceLocation(Utils.MOD_ID,
            "textures/hud/manabreakdefence0.png");
    public static final ResourceLocation ATTACK_RANGE_UP = new ResourceLocation(Utils.MOD_ID,
            "textures/hud/attackrangeup.png");
    public static final ResourceLocation EXP_UP = new ResourceLocation(Utils.MOD_ID,
            "textures/hud/expup.png");
    public static final ResourceLocation SakuraDemon = new ResourceLocation(Utils.MOD_ID,
            "textures/item/sakurasword.png");
    public static final ResourceLocation ZeusSword = new ResourceLocation(Utils.MOD_ID,
            "textures/item/zeus_sword.png");
}
