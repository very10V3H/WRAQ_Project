package fun.wraq.series.gems;

import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.equip.WraqMainHandEquip;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.gems.passive.WraqPassiveGem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

public final class CastleGem extends WraqPassiveGem implements EquipmentAmplifier {
    private final boolean weapon;

    CastleGem(boolean weapon) {
        super(new Item.Properties().rarity(CustomStyle.CastleBold), List.of(), CustomStyle.styleOfCastle,
                Component.literal(weapon ? "仅可用于武器" : "仅可用于防具").withStyle(CustomStyle.styleOfCastleCrystal), ComponentUtils.getSuffixOfCastle());
        this.weapon = weapon;
    }

    @Override
    public List<Component> getAdditionDescription() {
        return List.of(Component.literal(weapon ? "武器被动附带的攻击特效提升30%。"
                : "防具基础数值和被动的百分比加成提升30%。").withStyle(CustomStyle.styleOfCastleCrystal));
    }

    @Override
    public boolean accepts(ItemStack stack) {
        return weapon ? stack.getItem() instanceof WraqMainHandEquip : Utils.armorTag.containsKey(stack.getItem());
    }

    @Override
    public double rate(Map<Item, Double> attribute, Source source) {
        if (weapon) return source == Source.ATTACK_EFFECT ? 0.30 : 0;
        return switch (source) {
            case BASE, PERCENT_PASSIVE -> 0.30;
            case PASSIVE -> attribute == Utils.movementSpeedCommon || attribute == Utils.percentDefenceEnhance
                    || attribute == Utils.percentManaDefenceEnhance ? 0.30 : 0;
            case ATTACK_EFFECT -> 0;
        };
    }

    public static double attackEffect(ItemStack stack, double value) {
        return EquipmentAmplifier.apply(stack, null, Source.ATTACK_EFFECT, value);
    }

    public static double armorBonus(ItemStack stack, double value) {
        return EquipmentAmplifier.apply(stack, null, Source.PERCENT_PASSIVE, value);
    }

    public static double equippedArmorBonus(Player player, Item item, double value) {
        return PlayerAttributes.getAllEquipSlotItems(player).stream()
                .filter(stack -> stack.is(item))
                .mapToDouble(stack -> armorBonus(stack, value)).max().orElse(0);
    }

    public static String effectText(ItemStack stack, double value) {
        return number(attackEffect(stack, value));
    }

    public static String percent(ItemStack stack, double value) {
        return number(armorBonus(stack, value) * 100) + "%";
    }

    private static String number(double value) {
        return BigDecimal.valueOf(value)
                .setScale(4, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
