package fun.wraq.series.overworld.wind;

import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.fast.Te;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.registry.ModArmorMaterials;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class WindBoots extends WraqArmor implements ForgeItem {

    private final int tier;
    public WindBoots(ModArmorMaterials Material, Type Slots, int tier) {
        super(Material, Slots, new Properties().rarity(CustomStyle.KazeItalic));
        Utils.movementSpeedCommon.put(this, 0.2);
        Utils.levelRequire.put(this, 80);
        this.tier = tier;
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfKaze;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionPassive(components, Te.s("翠绿", CustomStyle.styleOfKaze));
        components.add(Component.literal(" 不受风之高地的风影响").withStyle(CustomStyle.styleOfKaze));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfWind();
    }

    @Override
    public boolean isFoil(ItemStack p_41453_) {
        return true;
    }

    /**
     * 是否免疫风之高地环境的「风」。风环境系统尚未实现，此方法供环境系统接入时调用。
     */
    public static boolean isImmuneToWind(Player player) {
        return player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof WindBoots;
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        if (tier == 3) {
            return List.of(
                    new ItemStack(ModItems.COLLEGE_SENIOR_EQUIP_TICKET.get())
            );
        }
        return List.of();
    }
}
