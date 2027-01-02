package fun.wraq.series.instance.series.taboo;

import fun.wraq.series.gems.CastleGem;

import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.impl.inslot.InCuriosOrEquipSlotAttributesModify;
import fun.wraq.common.registry.ModArmorMaterials;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.fast.Te;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.system.ore.OreItems;
import fun.wraq.render.hud.Mana;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public class TabooManaArmor extends WraqArmor implements InCuriosOrEquipSlotAttributesModify, ForgeItem {

    public TabooManaArmor(ModArmorMaterials Material, Type type, Properties itemProperties) {
        super(Material, type, itemProperties);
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
        ComponentUtils.descriptionPassive(components, Te.s("禁忌秘法-涌动", style));
        components.add(Component.literal(" 根据你最近5s内消耗的").withStyle(ChatFormatting.WHITE).
                append(ComponentUtils.AttributeDescription.manaValue(CastleGem.percent(stack, 0.04))).
                append(Component.literal("来提供等量").withStyle(ChatFormatting.WHITE)).
                append(ComponentUtils.AttributeDescription.adaptivePower("", true)));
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

    @Override
    public List<ItemStack> forgeRecipe() {
        return List.of(
                new ItemStack(ModItems.CONSTRAINT_TABOO.get(), 1),
                new ItemStack(ModItems.PURPLE_IRON_INGOT.get(), 16),
                new ItemStack(OreItems.WRAQ_ORE_3_ITEM.get(), 32)
        );
    }

    public record NearCostMana(int tick, double value) {}

    public static Map<Player, List<NearCostMana>> nearCostListMap = new HashMap<>();

    private static final Map<Player, Double> LAST_MANA_MAP = new WeakHashMap<>();

    @Override
    public void tick(Player player) {
        if (player.level().isClientSide) return;
        double currentMana = Mana.getPlayerCurrentManaNum(player);
        Double lastMana = LAST_MANA_MAP.put(player, currentMana);
        if (lastMana != null && currentMana < lastMana) {
            List<NearCostMana> list = nearCostListMap.computeIfAbsent(player, k -> new ArrayList<>());
            list.add(new NearCostMana(Tick.get() + 100, lastMana - currentMana));
        }
    }

    @Override
    public List<Attribute> getAttributes(Player player, ItemStack stack) {
        return List.of(new Attribute(Utils.adaptivePower, getStoredTotalValue(player) * CastleGem.armorBonus(stack, 0.04)));
    }

    private double getStoredTotalValue(Player player) {
        if (!nearCostListMap.containsKey(player)) return 0;
        List<NearCostMana> list = nearCostListMap.get(player);
        list.removeIf(nearCostMana -> nearCostMana == null || nearCostMana.tick < Tick.get());
        return list.stream().mapToDouble(cost -> cost.value).sum();
    }
}
