package fun.wraq.series.overworld.chapter2.sky.Armor;

import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * 天际套装（拆分后保留胸甲「天空之心」与靴子「天空之迹」）。
 * 天空之心：适应之力+10、护甲+10、魔法抗性+10。
 * 天空之迹：移动速度+15%（被动「登天」由 SkyStepHeightHandler 实现）。
 */
public class SkyArmor extends WraqArmor implements ForgeItem {

    public SkyArmor(ArmorMaterial armorMaterial, Type type, Properties properties) {
        super(armorMaterial, type, properties);
        if (type.equals(Type.HELMET)) {
            Utils.healthRecover.put(this, 20d);
            Utils.defence.put(this, 10d);
        }
        if (type.equals(Type.CHESTPLATE)) {
            Utils.adaptivePower.put(this, 10d);
            Utils.defence.put(this, 10d);
            Utils.manaDefence.put(this, 10d);
        }
        if (type.equals(Type.LEGGINGS)) {
            Utils.maxHealth.put(this, 4000d);
            Utils.defence.put(this, 10d);
        }
        if (type.equals(Type.BOOTS)) {
            Utils.movementSpeedCommon.put(this, 0.15);
        }
        if (type.equals(Type.HELMET) || type.equals(Type.LEGGINGS)) {
            Utils.attackDamage.put(this, 50d);
        }
        Utils.levelRequire.put(this, 50);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfSky;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfChapterII();
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        return List.of(
                new ItemStack(ModItems.SKY_RUNE.get(), 20),
                new ItemStack(Items.DIAMOND, 20),
                new ItemStack(ModItems.GOLD_COIN.get(), 30)
        );
    }
}
