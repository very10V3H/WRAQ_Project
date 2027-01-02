package fun.wraq.series.overworld.cold.sc4;

import fun.wraq.series.gems.CastleGem;

import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.fast.Te;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.system.element.Element;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class ColdIronArmor extends WraqArmor implements ForgeItem {

    public final int tier;

    public ColdIronArmor(ArmorMaterial armorMaterial, Type type, Properties properties, int tier) {
        super(armorMaterial, type, properties);
        this.tier = tier;
        if (type.equals(Type.HELMET)) {
            Utils.percentHealthRecover.put(this, new double[]{0.01, 0.011, 0.012}[tier]);
        }
        if (type.equals(Type.CHESTPLATE)) {
            Utils.defence.put(this, new double[]{60d, 70d, 80d}[tier]);
            Utils.manaDefence.put(this, new double[]{60d, 70d, 80d}[tier]);
        }
        if (type.equals(Type.LEGGINGS)) {
            Utils.maxHealth.put(this, new double[]{800d, 900d, 1000d}[tier]);
        }
        Element.iceElementValue.put(this, new double[]{0.35, 0.5, 0.8}[tier]);
        Utils.movementSpeedCommon.put(this, -0.25);
        Utils.levelRequire.put(this, 230);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfIce;
    }

    public static double[] getCritDamageReductionRate = new double[]{0.2, 0.3, 0.5};

    public static double getPlayerCritDamageReductionRate(Player player) {
        if (player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof ColdIronArmor armor) {
            return CastleGem.armorBonus(player.getItemBySlot(EquipmentSlot.HEAD), getCritDamageReductionRate[armor.tier]);
        }
        return 0;
    }

    public static double[] getWithstandDamageReductionRate = new double[]{0.1, 0.15, 0.25};

    public static double getWithstandDamageRate(Player player) {
        if (player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof ColdIronArmor armor) {
            return -CastleGem.armorBonus(player.getItemBySlot(EquipmentSlot.CHEST), getWithstandDamageReductionRate[armor.tier]);
        }
        return 0;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionPassive(components, Te.s("寒铁坚甲", getMainStyle()));
        if (getType().equals(Type.HELMET)) {
            components.add(Te.s(" ",
                    ComponentUtils.AttributeDescription.critDamage(
                            "减少" + CastleGem.percent(stack, getCritDamageReductionRate[tier]) + "受到的")));
        }
        if (getType().equals(Type.CHESTPLATE)) {
            components.add(Te.s(" ",
                    ComponentUtils.AttributeDescription.damageTaken(
                            "减少" + CastleGem.percent(stack, getWithstandDamageReductionRate[tier]))));
        }
        if (getType().equals(Type.LEGGINGS)) {
            if (tier >= 2) {
                components.add(Te.s(" 免疫", "减速效果", CustomStyle.styleOfSnow,
                        "与", "禁锢效果", CustomStyle.styleOfMine));
            } else {
                components.add(Te.s(" 免疫", "减速效果", CustomStyle.styleOfSnow));
            }
            components.add(Te.s(" 免疫不包括装备带来的移动速度影响", ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfSuperCold();
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        return List.of(
                new ItemStack(ModItems.COLLEGE_SENIOR_EQUIP_TICKET.get())
        );
    }
}
