package fun.wraq.render.toolTip;

import com.mojang.datafixers.util.Either;
import fun.wraq.common.util.AttributeIcons;
import fun.wraq.common.util.Utils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraftforge.client.event.RenderTooltipEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static fun.wraq.common.util.AttributeIcons.*;

/** 保留被动描述中的编号、文字样式及图标顺序。图标直接绘制 HUD 贴图。 */
public final class AttributeTooltip implements ClientTooltipComponent {
    private static final Map<String, ResourceLocation> ICONS = Map.ofEntries(
            Map.entry(ATTACK, TraditionalTooltip.attackDamage),
            Map.entry(DEFENCE, TraditionalTooltip.defence),
            Map.entry(BREAKDEFENCE, TraditionalTooltip.defencePenetration0),
            Map.entry(BREAKDEFENCE_MANA, TraditionalTooltip.manaPenetration),
            Map.entry(CRITRATE, TraditionalTooltip.critRate),
            Map.entry(CRIT_RESISTANCE, TraditionalTooltip.critResistance),
            Map.entry(PROJECTILE_RESISTANCE, TraditionalTooltip.projectileResistance),
            Map.entry(CRIT_DAMAGE_DECREASE, TraditionalTooltip.critDamageDecrease),
            Map.entry(CRITDAMAGE, TraditionalTooltip.critDamage),
            Map.entry(MANADAMAGE, TraditionalTooltip.manaDamage),
            Map.entry(MANADEFENCE, TraditionalTooltip.manaDefence),
            Map.entry(MANAREPLY, TraditionalTooltip.manaRecover),
            Map.entry(SPEED, TraditionalTooltip.movementSpeed),
            Map.entry(HEALSTEAL, TraditionalTooltip.healthSteal),
            Map.entry(MANA_HEALSTEAL, TraditionalTooltip.manaHealthSteal),
            Map.entry(MAXHEALTH, TraditionalTooltip.maxHealth),
            Map.entry(HEALTHRECOVER, TraditionalTooltip.healthRecover),
            Map.entry(MAXMANA, TraditionalTooltip.maxMana),
            Map.entry(EXPUP, TraditionalTooltip.expUp),
            Map.entry(COOLDOWN, TraditionalTooltip.releaseSpeed),
            Map.entry(ATTACKSPEED, TraditionalTooltip.attackSpeed),
            Map.entry(ATTACKRANGE, new ResourceLocation(Utils.MOD_ID, "textures/hud/attackrangeup.png")),
            Map.entry(LUCK, TraditionalTooltip.luckyUp),
            Map.entry(HEALPOWER, TraditionalTooltip.healthStrength),
            Map.entry(EQUIP, TraditionalTooltip.forge),
            Map.entry(SWIFT, TraditionalTooltip.swiftnessUp),
            Map.entry(ELEMENT, TraditionalTooltip.element),
            Map.entry(MANACOST, TraditionalTooltip.manaCost),
            Map.entry(DODGE, new ResourceLocation(Utils.MOD_ID, "textures/hud/dodge.png")),
            Map.entry(TOUGHNESS, TraditionalTooltip.toughness),
            Map.entry(COMMON_DAMAGE, TraditionalTooltip.commonDamageEnhance),
            Map.entry(ATTACK_DAMAGE_ENHANCE, TraditionalTooltip.attackDamageEnhance),
            Map.entry(MANA_DAMAGE_ENHANCE, TraditionalTooltip.manaDamageEnhance),
            Map.entry(DAMAGE_REDUCTION, new ResourceLocation(Utils.MOD_ID, "textures/hud/damage_reduction.png")),
            Map.entry(FINAL_DAMAGE, TraditionalTooltip.finalDamageEnhance));

    public record Line(FormattedText text) implements TooltipComponent {}

    private static boolean hasIcon(FormattedText line) {
        return line.visit((style, text) -> AttributeIcons.FONT.equals(style.getFont()) && ICONS.containsKey(text)
                ? Optional.of(true) : Optional.empty(), Style.EMPTY).isPresent();
    }

    // 在基础属性插入完成后处理，以免换行影响基础属性区的插入位置。
    public static void convert(RenderTooltipEvent.GatherComponents event) {
        var elements = event.getTooltipElements();
        Font font = Minecraft.getInstance().font;
        int width = event.getMaxWidth() > 0 ? event.getMaxWidth() : event.getScreenWidth() - 16;
        for (int i = elements.size() - 1; i >= 0; i--) {
            FormattedText line = elements.get(i).left().orElse(null);
            if (line == null || !hasIcon(line)) continue;
            var rows = font.getSplitter().splitLines(line, Math.max(12, width), Style.EMPTY);
            elements.remove(i);
            for (int j = rows.size() - 1; j >= 0; j--) {
                elements.add(i, Either.right(new Line(rows.get(j))));
            }
        }
    }

    private record Part(Component text, ResourceLocation icon) {}
    private final List<Part> parts = new ArrayList<>();

    public AttributeTooltip(Line line) {
        line.text.visit((style, text) -> {
            ResourceLocation icon = AttributeIcons.FONT.equals(style.getFont()) ? ICONS.get(text) : null;
            parts.add(new Part(Component.literal(text).setStyle(style), icon));
            return Optional.empty();
        }, Style.EMPTY);
    }

    @Override
    public int getHeight() { return 10; }

    @Override
    public int getWidth(Font font) {
        int width = 0;
        for (Part part : parts) width += part.icon == null ? font.width(part.text) : 12;
        return width;
    }

    @Override
    public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
        for (Part part : parts) {
            if (part.icon != null) {
                graphics.blit(part.icon, x, y - 2, 0, 0, 12, 12, 12, 12);
                x += 12;
            } else {
                graphics.drawString(font, part.text, x, y, 0xFFFFFF);
                x += font.width(part.text);
            }
        }
    }
}
