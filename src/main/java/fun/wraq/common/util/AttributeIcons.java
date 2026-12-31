/** AI-Generated, 2026-12-13 */
package fun.wraq.common.util;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;

/**
 * AI-Generated, 2026-12-13
 *
 * <p>VMD 基础属性的自制文字图标。</p>
 *
 * <p>图标贴图直接使用 HUD 原色图标（{@code textures/hud/*0.png} 等 16×16 源图，
 * 以 {@code height: 12} 绘制），通过自定义 bitmap 字体
 * {@code vmd:attribute_icons}（{@code assets/vmd/font/attribute_icons.json}）
 * 以私有使用区码点渲染。{@link #icon(String)} 设置字体并显式指定白色，
 * 使 glyph 按贴图原色绘制、不被属性行文字颜色染色。</p>
 */
public final class AttributeIcons {

    /** 自定义 bitmap 字体：assets/vmd/font/attribute_icons.json */
    public static final ResourceLocation FONT = new ResourceLocation(Utils.MOD_ID, "attribute_icons");

    public static final String ATTACK = "\uE100";
    public static final String DEFENCE = "\uE101";
    public static final String BREAKDEFENCE = "\uE102";
    public static final String BREAKDEFENCE_MANA = "\uE103";
    public static final String CRITRATE = "\uE104";
    public static final String CRITDAMAGE = "\uE105";
    public static final String MANADAMAGE = "\uE106";
    public static final String MANADEFENCE = "\uE107";
    public static final String MANAREPLY = "\uE108";
    public static final String SPEED = "\uE109";
    public static final String HEALSTEAL = "\uE10A";
    public static final String MANA_HEALSTEAL = "\uE10B";
    public static final String MAXHEALTH = "\uE10C";
    public static final String HEALTHRECOVER = "\uE10D";
    public static final String MAXMANA = "\uE10E";
    public static final String EXPUP = "\uE10F";
    public static final String COOLDOWN = "\uE110";
    public static final String ATTACKSPEED = "\uE111";
    public static final String ATTACKRANGE = "\uE112";
    public static final String LUCK = "\uE113";
    public static final String HEALPOWER = "\uE114";
    public static final String EQUIP = "\uE115";
    public static final String SWIFT = "\uE116";
    public static final String ELEMENT = "\uE117";
    public static final String MANACOST = "\uE118";
    public static final String DODGE = "\uE119";

    public static final String TOUGHNESS = "\uE11A";
    public static final String COMMON_DAMAGE = "\uE11B";
    public static final String FINAL_DAMAGE = "\uE11C";

    public static final String ATTACK_DAMAGE_ENHANCE = "\uE11D";
    public static final String MANA_DAMAGE_ENHANCE = "\uE11E";
    public static final String DAMAGE_REDUCTION = "\uE11F";
    public static final String CRIT_RESISTANCE = "\uE120";
    public static final String PROJECTILE_RESISTANCE = "\uE121";
    public static final String CRIT_DAMAGE_DECREASE = "\uE122";

    private AttributeIcons() {
    }

    /**
     * 生成图标组件：设置自定义字体并显式指定白色。
     *
     * <p>MC 的 bitmap glyph 以文字颜色作为贴图的顶点色，显式白色可让 glyph 按贴图原色
     * （HUD 的黄环、白盾、橙色爆裂等）绘制，同时避免被所在属性行的文字颜色染色。</p>
     */
    public static MutableComponent icon(String glyph) {
        return Component.literal(glyph)
                .withStyle(Style.EMPTY.withFont(FONT).withColor(TextColor.fromRgb(0xFFFFFF)));
    }

    /**
     * 图标 + 若干文本片段组成一行属性描述。
     *
     * <p>根组件不带任何颜色（不像 {@code Te.s} 会注入 {@code ChatFormatting.WHITE}），
     * 因此之后 {@code withStyle(...)} 的颜色会作用于数值与属性名（图标自身固定白色、
     * 按贴图原色渲染），保持「整行文字同色」的原始语义。{@link Component} 类型的片段原样 append，
     * 其余片段按 {@link String#valueOf(Object)} 转成文本。</p>
     */
    public static MutableComponent line(String glyph, Object... parts) {
        MutableComponent root = Component.literal("");
        root.append(icon(glyph));
        for (Object part : parts) {
            if (part instanceof Component component) {
                root.append(component);
            } else {
                root.append(Component.literal(String.valueOf(part)));
            }
        }
        return root;
    }
}
