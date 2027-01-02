package fun.wraq.series.instance.series.taboo;

import fun.wraq.series.gems.CastleGem;

import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.registry.ModArmorMaterials;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.fast.Te;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.func.StableAttributesModifier;
import fun.wraq.process.system.ore.OreItems;
import fun.wraq.render.hud.Mana;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class TabooSwiftArmor extends WraqArmor implements ForgeItem {

    public TabooSwiftArmor(ModArmorMaterials Material, Type Slots, Properties itemProperties) {
        super(Material, Slots, itemProperties);
        Utils.levelRequire.put(this, 150);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfBloodMana;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        Style style = getMainStyle();
        ComponentUtils.descriptionPassive(components, Te.s("禁忌秘法-狩猎", style));
        components.add(Component.literal(" 每次普攻回复").withStyle(ChatFormatting.WHITE).
                append(ComponentUtils.AttributeDescription.manaValue("3")));
        components.add(Component.literal(" 当普攻时，若拥有高于").withStyle(ChatFormatting.WHITE).
                append(ComponentUtils.AttributeDescription.manaValue("40%")));
        components.add(Component.literal(" ").
                append(Component.literal("则消耗").withStyle(ChatFormatting.WHITE)).
                append(ComponentUtils.AttributeDescription.manaValue("2%")).
                append(Component.literal("，来使本次普攻伤害提升").withStyle(ChatFormatting.WHITE)).
                append(ComponentUtils.AttributeDescription.commonDamage(CastleGem.percent(stack, 0.25))));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getDemonAndElementStorySuffix2Sakura();
    }

    @Override
    public boolean isFoil(ItemStack p_41453_) {
        return true;
    }

    public static boolean IsOn(Player player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.TABOO_SWIFT_HELMET.get());
    }

    public static void onNormalAttack(Player player) {
        if (!IsOn(player)) return;
        Mana.addOrCostPlayerMana(player, 3);
        double maxMana = Mana.getPlayerMaxManaNum(player);
        if (Mana.getPlayerCurrentManaNum(player) / maxMana > 0.4) {
            Mana.addOrCostPlayerMana(player, -maxMana * 0.02);
            StableAttributesModifier.addM(player, StableAttributesModifier.playerCommonDamageEnhance,
                    "TabooSwiftArmor normal attack", CastleGem.armorBonus(player.getItemBySlot(EquipmentSlot.HEAD), 0.25), Tick.get() + 100);
        }
    }

    public static double ExDamage(Player player) {
        onNormalAttack(player);
        return 0;
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        return List.of(
                new ItemStack(ModItems.CONSTRAINT_TABOO.get(), 1),
                new ItemStack(ModItems.PURPLE_IRON_INGOT.get(), 16),
                new ItemStack(OreItems.WRAQ_ORE_3_ITEM.get(), 32)
        );
    }
}
