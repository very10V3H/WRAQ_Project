package fun.wraq.series.fist;

import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.equip.impl.FistWeapon;
import fun.wraq.common.fast.Te;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * AI-Generated, 2026-12-12
 * 第 4 套技能组「拳术」的占位主手物品「拳套」。
 * <p>
 * 本身不提供任何基础属性（{@code Utils.*} 一项都不写），只用于把主手判定切到拳术：
 * 手持时普攻走拳击动画与两段伤害，并在服务端通过 {@link FistWeapon} 识别。
 * 第一版仅放进创造模式物品栏，后续再接正式获取途径与属性。
 */
public class FistPlaceholder extends WraqSword implements FistWeapon {

    public FistPlaceholder(Properties properties) {
        super(properties);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfFist;
    }

    @Override
    public Component getType() {
        return Component.literal("拳术").withStyle(CustomStyle.styleOfFist);
    }

    @Override
    public Component getMainHandTypeDescription() {
        return Component.literal("可作主手               ").withStyle(ChatFormatting.AQUA);
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        return List.of();
    }

    @Override
    public List<Component> getDescriptionComponents(ItemStack stack) {
        return List.of(Te.m("缠于指节的布条，握紧时便是一副拳。", ChatFormatting.GRAY));
    }

    @Override
    public boolean showBasicAttributeSection() {
        return false;
    }

    @Override
    public Component getSuffix() {
        return Te.s("拳术", ChatFormatting.ITALIC, CustomStyle.styleOfFist);
    }
}
