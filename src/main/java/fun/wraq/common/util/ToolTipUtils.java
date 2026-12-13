/** AI-Generated, 2026-12-13 */
package fun.wraq.common.util;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.List;

public final class ToolTipUtils {
    private ToolTipUtils() {}

    /** 移除原版属性修饰符区块（"主手时/副手时/护甲时..." 及每条属性行），替代旧的 hideTooltipPart 做法 */
    public static void hideVanillaAttributeLines(List<Component> tooltip) {
        tooltip.removeIf(ToolTipUtils::isVanillaAttributeLine);
    }

    private static boolean isVanillaAttributeLine(Component component) {
        if (component.getContents() instanceof TranslatableContents translatable) {
            String key = translatable.getKey();
            return key.startsWith("item.modifiers.") || key.startsWith("attribute.modifier.");
        }
        return false;
    }
}
