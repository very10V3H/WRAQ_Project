package fun.wraq.series.nether.equip.attack.bow;

import fun.wraq.blocks.blocks.forge.ForgeRecipe;
import fun.wraq.common.equip.WraqBow;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class WitherBow extends WraqBow {
    public final int tier;

    public WitherBow(Properties p_40524_, int tier) {
        super(p_40524_);
        this.tier = tier;
        Utils.attackSpeedEnhance.put(this, 0.15);
        Utils.percentMaxHealthEnhance.put(this, -0.15);
        Utils.levelRequire.put(this, 40);

        ForgeRecipe.recipes.put(this, List.of(
                new ItemStack(ModItems.RUBY.get(), 60),
                new ItemStack(ModItems.NETHER_SKELETON_SOUL.get(), 60),
                new ItemStack(ModItems.HUSK_SOUL.get(), 30),
                new ItemStack(ModItems.GOLD_COIN.get(), 30)));
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfNether;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfNether();
    }
}
