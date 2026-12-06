package fun.wraq.series.overworld.sakura.BloodMana;

import fun.wraq.common.equip.WraqCurios;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.func.StableAttributesModifier;
import fun.wraq.process.system.buff.BuffSystem;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.instance.series.devil.DevilAttackArmor;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class BloodManaCurios extends WraqCurios {

    public BloodManaCurios(Properties p_41383_, int tier) {
        super(p_41383_);
        Utils.manaDefence.put(this, tier == 0 ? 10d : 20d);
        Utils.attackDamage.put(this, tier == 0 ? 20d : 30d);
        Utils.healthSteal.put(this, tier == 0 ? 0.04 : 0.08);
        Utils.manaRecover.put(this, tier == 0 ? 4d : 8d);
        Utils.curiosList.add(this);
    }

    @Override
    public Component getTypeDescription() {
        return ComponentUtils.getDefenceTypeDescriptionOfCurios();
    }

    @Override
    public List<Component> additionHoverText(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        Style style = hoverMainStyle();
        ComponentUtils.descriptionPassive(components, Component.literal("旧世仁慈魔浴").withStyle(style));
        components.add(Component.literal(" 当你受到").withStyle(ChatFormatting.WHITE).
                append(ComponentUtils.AttributeDescription.manaDamageValue("")).
                append(Component.literal("时，为你提供持续3s的").withStyle(ChatFormatting.WHITE)).
                append(ComponentUtils.AttributeDescription.healthRecover("5%")));
        return components;
    }

    @Override
    public Style hoverMainStyle() {
        return CustomStyle.styleOfBloodMana;
    }

    @Override
    public Component suffix() {
        return ComponentUtils.getDemonAndElementStorySuffix1Sakura();
    }

    public static void passive(Player player) {
        DevilAttackArmor.onMagicDamageTaken(player);
        if (WraqCurios.hasCurios(player, ModItems.BLOOD_MANA_CURIOS.get())
                || WraqCurios.hasCurios(player, ModItems.EARTH_MANA_CURIOS.get())
                || WraqCurios.hasCurios(player, ModItems.DEVIL_BLOOD_MANA_CURIOS.get())
                || WraqCurios.hasCurios(player, ModItems.DEVIL_EARTH_MANA_CURIOS.get())) {
            StableAttributesModifier.addAttributeModifier(player, StableAttributesModifier.playerHealthRecoverModifier,
                    new StableAttributesModifier("manaCuriosPassiveHealthRecover",
                            player.getMaxHealth() * 0.05, Tick.get() + 60));
            if (WraqCurios.hasCurios(player, ModItems.BLOOD_MANA_CURIOS.get())
                    || WraqCurios.hasCurios(player, ModItems.DEVIL_BLOOD_MANA_CURIOS.get())) {
                BuffSystem.sendEffectLastTime(player, ModItems.BLOOD_MANA_CURIOS.get(), 60);
            } else {
                BuffSystem.sendEffectLastTime(player, ModItems.EARTH_MANA_CURIOS.get(), 60);
            }
        }
    }
}
