package fun.wraq.series.worldsoul;

import fun.wraq.common.equip.WraqBow;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

public class SoulBow extends WraqBow {

    public SoulBow(Properties properties) {
        super(properties);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfWorld;
    }

    @Override
    public Component getType() {
        return Component.literal("弓术").withStyle(CustomStyle.styleOfFlexible);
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
        return SoulEquipDescription.of("由隙石锻造而成的锻弓，散发着本源能量。");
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
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand interactionHand) {
        return interactionHand.equals(InteractionHand.MAIN_HAND)
                ? InteractionResultHolder.success(player.getMainHandItem()) : InteractionResultHolder.success(player.getOffhandItem());
    }

    @Override
    public boolean isFoil(ItemStack p_41453_) {
        return true;
    }
}
