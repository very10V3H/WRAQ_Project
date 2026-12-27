package fun.wraq.series.instance.series.purple;

import fun.wraq.blocks.entity.Decomposable;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.gems.passive.WraqPassiveGem;
import fun.wraq.series.gems.EquipmentAmplifier;
import net.minecraft.world.item.Item;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class PurpleIronHeartGem extends WraqPassiveGem
        implements PurpleIronCommon, EquipmentAmplifier, Decomposable {

    private final int tier;

    public PurpleIronHeartGem(Properties properties, int tier) {
        super(properties, List.of(), CustomStyle.styleOfPurpleIron,
                Te.s("紫晶骑士的意志凝聚而成的宝石。", CustomStyle.styleOfPurpleIron),
                ComponentUtils.getSuffixOfPurpleIron());
        this.tier = tier;
    }

    @Override
    public int getPassiveTier() {
        return tier;
    }

    @Override
    public List<Component> getAdditionDescription() {
        List<Component> components = new java.util.ArrayList<>();
        ComponentUtils.descriptionPassive(components, Te.s("紫晶之心", CustomStyle.styleOfPurpleIron));
        components.add(Te.s(" 使该装备基础属性与被动提供的护甲、魔抗提升", "15%", getHoverStyle(), "。"));
        return components;
    }

    @Override
    public double rate(Map<Item, Double> attribute, Source source) {
        return attribute == Utils.xpLevelDefence || attribute == Utils.xpLevelManaDefence
                || attribute == Utils.defence || attribute == Utils.manaDefence
                || attribute == Utils.percentDefenceEnhance || attribute == Utils.percentManaDefenceEnhance ? 0.15 : 0;
    }

    @Override
    public ItemStack getProduct() {
        return new ItemStack(ModItems.PURPLE_IRON_BUD_1.get(), 2);
    }
}
