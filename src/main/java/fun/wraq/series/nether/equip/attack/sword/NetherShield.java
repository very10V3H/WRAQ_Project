package fun.wraq.series.nether.equip.attack.sword;

import fun.wraq.common.equip.WraqOffHandItem;
import fun.wraq.common.impl.display.ForgeItem;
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

public class NetherShield extends WraqOffHandItem implements ForgeItem {

    public NetherShield(Properties properties) {
        super(properties, Component.literal("手盾").withStyle(CustomStyle.styleOfMine));
        Utils.defence.put(this, 20d);
        Utils.manaDefence.put(this, 20d);
        Utils.expUp.put(this, 0.2);
        Utils.critDamage.put(this, 0.1);
        Utils.shieldTag.put(this, 1d);
        Utils.levelRequire.put(this, 40);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfNether;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        return List.of();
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
        return new ArrayList<>() {{
            add(new ItemStack(ModItems.NETHER_RUNE.get(), 4));
            add(new ItemStack(ModItems.RUBY.get(), 128));
            add(new ItemStack(ModItems.NETHER_QUARTZ.get(), 32));
            add(new ItemStack(Items.IRON_INGOT, 64));
            add(new ItemStack(ModItems.GOLD_COIN.get(), 64));
        }};
    }

}
