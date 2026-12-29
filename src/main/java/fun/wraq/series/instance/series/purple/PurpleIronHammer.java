package fun.wraq.series.instance.series.purple;

import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.fast.Te;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class PurpleIronHammer extends WraqSword {
    public PurpleIronHammer() {
        super(new Properties().rarity(CustomStyle.PurpleIronBold));
        Utils.percentDefenceEnhance.put(this, 0.08);
        Utils.percentManaDefenceEnhance.put(this, 0.08);
    }

    @Override
    public Component getMainHandTypeDescription() {
        return Component.literal("武器                       ").withStyle(ChatFormatting.AQUA);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfPurpleIron;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionPassive(components, Te.s("紫晶之心", getMainStyle()));
        components.add(Te.s(" 普攻命中时，附加相当于", "（护甲 + 魔抗）* 25%", getMainStyle(),
                " 的", "真实伤害", CustomStyle.styleOfSea, "。"));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfPurpleIron();
    }

    public static void onNormalHit(Player player, Mob mob) {
        if (!mob.isAlive() || PlayerAttributes.getAllEquipSlotItems(player).stream()
                .noneMatch(stack -> stack.getItem() instanceof PurpleIronHammer)) return;
        double bonus = (PlayerAttributes.defence(player) + PlayerAttributes.manaDefence(player)) * 0.25;
        if (bonus > 0) {
            Damage.causeTrueDamageToMonster(player, mob, bonus);
        }
    }
}
