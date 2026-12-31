package fun.wraq.series.nether.equip.attack;

import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.registry.ModArmorMaterials;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class NetherArmor extends WraqArmor implements ForgeItem {

    public NetherArmor(ModArmorMaterials material, Type type, Properties properties) {
        super(material, type, properties);
        Utils.defence.put(this, 40d);
        Utils.manaDefence.put(this, 40d);
        Utils.maxHealth.put(this, 500d);
        if (type == Type.HELMET) {
            Utils.critResistance.put(this, 0.15d);
        } else if (type == Type.LEGGINGS) {
            Utils.projectileResistance.put(this, 0.15d);
        } else if (type == Type.CHESTPLATE) {
            Utils.critDamageDecrease.put(this, 0.15d);
        }
        Utils.levelRequire.put(this, 40);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfNether;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfNether();
    }

    @Override
    public boolean isFoil(ItemStack p_41453_) {
        return true;
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        return fun.wraq.blocks.blocks.forge.ForgeRecipe.netherArmor(type);
    }
}
