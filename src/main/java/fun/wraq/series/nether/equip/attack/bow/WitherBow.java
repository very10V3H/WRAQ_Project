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
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public class WitherBow extends WraqBow {
    public final int tier;

    public WitherBow(Properties p_40524_, int tier) {
        super(p_40524_);
        this.tier = tier;
        Utils.attackSpeedEnhance.put(this, 0.15);
        Utils.percentMaxHealthEnhance.put(this, -0.15);
        Utils.levelRequire.put(this, 80);

        ForgeRecipe.recipes.put(this, new ArrayList<>() {{
            add(new ItemStack(ModItems.NETHER_RUNE.get(), 4));
            add(new ItemStack(ModItems.RUBY.get(), 128));
            add(new ItemStack(ModItems.NETHER_QUARTZ.get(), 32));
            add(new ItemStack(Items.COAL, 192));
            add(new ItemStack(ModItems.GOLD_COIN.get(), 64));
        }});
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
