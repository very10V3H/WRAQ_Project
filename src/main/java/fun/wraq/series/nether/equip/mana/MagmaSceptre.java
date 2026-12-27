package fun.wraq.series.nether.equip.mana;

import fun.wraq.common.equip.WraqSceptre;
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

public class MagmaSceptre extends WraqSceptre implements ForgeItem {

    public MagmaSceptre(Properties p_42964_, int tier) {
        super(p_42964_.rarity(CustomStyle.MagmaItalic));
        Utils.manaPenetration.put(this, 0.20d);
        Utils.levelRequire.put(this, 40);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfPower;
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
                new ItemStack(ModItems.NETHER_QUARTZ.get(), 60),
                new ItemStack(ModItems.MAGMA_SOUL.get(), 60),
                new ItemStack(ModItems.FADING_EMBER.get(), 5),
                new ItemStack(ModItems.GOLD_COIN.get(), 30));
    }
}
