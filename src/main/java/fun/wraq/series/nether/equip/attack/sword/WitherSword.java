package fun.wraq.series.nether.equip.attack.sword;

import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class WitherSword extends WraqSword implements ForgeItem {

    private final int tier;

    public WitherSword(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
        Utils.defencePenetration0.put(this, 10d);
        Utils.defencePenetration.put(this, 0.1);
        Utils.percentMaxHealthEnhance.put(this, -0.1);
        Utils.levelRequire.put(this, 40);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfWither;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        return new ArrayList<>();
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfNether();
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        return List.of(
                new ItemStack(ModItems.RUBY.get(), 60),
                new ItemStack(ModItems.WITHER_SKELETON_SOUL.get(), 60),
                new ItemStack(ModItems.HUSK_SOUL.get(), 30),
                new ItemStack(ModItems.GOLD_COIN.get(), 30));
    }
}
