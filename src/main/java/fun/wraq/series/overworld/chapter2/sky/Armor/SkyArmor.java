package fun.wraq.series.overworld.chapter2.sky.Armor;

import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.gems.EquipmentAmplifier;
import fun.wraq.series.gems.EquipmentAmplifier.Source;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SkyArmor extends WraqArmor implements ForgeItem {

    public SkyArmor(ArmorMaterial armorMaterial, Type type, Properties properties) {
        super(armorMaterial, type, properties);
        if (type.equals(Type.CHESTPLATE)) {
            Utils.maxHealth.put(this, 500d);
        }
        if (type.equals(Type.BOOTS)) {
            Utils.movementSpeedCommon.put(this, 0.15);
        }
        Utils.levelRequire.put(this, 50);
    }

    public static double passive(Player player, ItemStack chest, Map<Item, Double> attribute) {
        double value = 0;
        if (player.getHealth() > player.getMaxHealth() * 0.8) {
            if (attribute == Utils.adaptivePower) value = 30;
            if (attribute == Utils.movementSpeedCommon) value = 0.05;
        } else if (player.getHealth() < player.getMaxHealth() * 0.5
                && (attribute == Utils.defence || attribute == Utils.manaDefence)) {
            value = 40;
        }
        return EquipmentAmplifier.apply(chest, attribute, Source.PASSIVE, value);
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> lines = new ArrayList<>();
        if (type == Type.CHESTPLATE) {
            ComponentUtils.descriptionPassive(lines, Component.literal("流空之心").withStyle(getMainStyle()));
            lines.add(Component.empty().append(ComponentUtils.AttributeDescription.health("")).append("高于80%时，获得"));
            lines.add(Component.literal("  ").append(ComponentUtils.AttributeDescription.adaptivePower("30", false))
                    .append(EquipmentAmplifier.suffix(stack, Utils.adaptivePower, Source.PASSIVE, 30, false))
                    .append(" 和").append(ComponentUtils.AttributeDescription.movementSpeed("5%"))
                    .append(EquipmentAmplifier.suffix(stack, Utils.movementSpeedCommon, Source.PASSIVE, 0.05, true)));
            lines.add(Component.empty().append(ComponentUtils.AttributeDescription.health("")).append("低于50%时，获得"));
            lines.add(Component.literal("  ").append(ComponentUtils.AttributeDescription.defence("40"))
                    .append(EquipmentAmplifier.suffix(stack, Utils.defence, Source.PASSIVE, 40, false))
                    .append(" 和").append(ComponentUtils.AttributeDescription.manaDefence("40"))
                    .append(EquipmentAmplifier.suffix(stack, Utils.manaDefence, Source.PASSIVE, 40, false)));
        } else if (type == Type.BOOTS) {
            ComponentUtils.descriptionPassive(lines, Component.literal("苍穹之跃").withStyle(getMainStyle()));
            lines.add(Component.literal(" 在空中再次按下跳跃键可二段跳，落地后恢复。"));
        }
        return lines;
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
