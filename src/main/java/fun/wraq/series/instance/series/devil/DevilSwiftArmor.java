package fun.wraq.series.instance.series.devil;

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
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public class DevilSwiftArmor extends WraqArmor implements InCuriosOrEquipSlotAttributesModify, ForgeItem {

    private static final Map<Player, List<Integer>> LAYER_END_TICK_MAP = new WeakHashMap<>();
    private static final int LAYER_DURATION = 100;
    private static final int LAYER_MAX = 30;

    public DevilSwiftArmor(ModArmorMaterials Material, Type Slots, Properties itemProperties) {
        super(Material, Slots, itemProperties);
        Utils.levelRequire.put(this, 150);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfMana;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        Style style = getMainStyle();
        ComponentUtils.descriptionPassive(components, Te.s("猎魔追命", style));
        components.add(Component.literal(" 击杀目标时获得1层").withStyle(ChatFormatting.WHITE).
                append(Component.literal("猎魔追命").withStyle(style)).
                append(Component.literal("，持续5s，至多30层").withStyle(ChatFormatting.WHITE)));
        components.add(Component.literal(" 每层提供1").withStyle(ChatFormatting.WHITE).
                append(ComponentUtils.AttributeDescription.manaRecover("")).
                append(Component.literal("与").withStyle(ChatFormatting.WHITE)).
                append(ComponentUtils.AttributeDescription.movementSpeed(CastleGem.percent(stack, 0.01))));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getDemonAndElementStorySuffix1Sakura();
    }

    @Override
    public boolean isFoil(ItemStack p_41453_) {
        return true;
    }

    private static List<Integer> getLayers(Player player) {
        List<Integer> layers = LAYER_END_TICK_MAP.computeIfAbsent(player, key -> new ArrayList<>());
        int now = Tick.get();
        layers.removeIf(endTick -> endTick <= now);
        return layers;
    }

    @Override
    public List<Attribute> getAttributes(Player player, ItemStack stack) {
        if (stack.getItem() != this) {
            return List.of();
        }
        int layers = getLayers(player).size();
        if (layers <= 0) {
            return List.of();
        }
        return List.of(
                new Attribute(Utils.manaRecover, layers),
                new Attribute(Utils.movementSpeedCommon, layers * CastleGem.armorBonus(stack, 0.01))
        );
    }

    /**
     * 击杀目标时获得1层猎魔追命（由 {@link DevilSwiftArmorKillHandler} 调用）。
     */
    public static void addLayer(Player player) {
        if (!player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.DEVIL_SWIFT_BOOTS.get())) {
            return;
        }
        List<Integer> layers = getLayers(player);
        if (layers.size() >= LAYER_MAX) {
            return;
        }
        layers.add(Tick.get() + LAYER_DURATION);
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        return List.of(
                new ItemStack(ModItems.DEVIL_SWIFT_SOUL.get(), 48),
                new ItemStack(OreItems.WRAQ_ORE_3_ITEM.get(), 32)
        );
    }
}
