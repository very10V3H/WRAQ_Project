package fun.wraq.series.worldsoul;

import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class SoulSword extends WraqSword {

    public SoulSword(Properties properties) {
        super(properties);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfWorld;
    }

    @Override
    public Component getType() {
        return Component.literal("剑术").withStyle(CustomStyle.styleOfPower);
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
        return SoulEquipDescription.of("由隙石锻造而成的尖刃，散发着本源能量。");
    }

    @Override
    public boolean showBasicAttributeSection() {
        return false;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getDemonAndElementStorySuffix1Wraq();
    }

    @Override
    public boolean isFoil(ItemStack p_41453_) {
        return true;
    }
}
