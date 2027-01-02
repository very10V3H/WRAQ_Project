package fun.wraq.series.nether.equip.attack.sword;

import fun.wraq.series.gems.CastleGem;

import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.fast.Te;
import fun.wraq.common.impl.attackeffect.AttackEffectEquip;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.hud.Mana;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class ManaSword extends WraqSword implements AttackEffectEquip {

    public ManaSword(Properties properties) {
        super(properties);
        Utils.attackDamage.put(this, 30d);
        Utils.coolDownDecrease.put(this, 0.1);
        Utils.levelRequire.put(this, 40);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfMana;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        Style style = getMainStyle();
        ComponentUtils.descriptionPassive(components, Te.s("魔力灌注", style));
        components.add(Te.s(" 拥有超过", ComponentUtils.AttributeDescription.maxMana("40%"),
                "时，每次普攻会消耗", ComponentUtils.AttributeDescription.manaValue("10"),
                "，使普攻附带", ComponentUtils.AttributeDescription.manaDamageValue(CastleGem.effectText(stack, 20) + "%攻击力"), "。"));
        ComponentUtils.descriptionPassive(components, Te.s("魔力渴望", style));
        components.add(Te.s(" 当生命值满时，每次普攻都会获得",
                ComponentUtils.AttributeDescription.manaRecover(CastleGem.effectText(stack, 3)), "。"));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfNether();
    }

    private boolean canInfuse(Player player) {
        double current = Mana.getPlayerCurrentManaNum(player);
        return current > Mana.getPlayerMaxManaNum(player) * 0.4 && current >= 10;
    }

    @Override
    public double attackEffectDamage(Player player, LivingEntity target) {
        if (canInfuse(player)) {
            return PlayerAttributes.attackDamage(player) * 0.2;
        }
        return 0;
    }

    @Override
    public void onAttackEffect(Player player, LivingEntity target, double rate) {
        if (canInfuse(player)) {
            Mana.addOrCostPlayerMana(player, -10);
        }
        if (player.getHealth() >= player.getMaxHealth()) {
            Mana.addOrCostPlayerMana(player, 3 * rate);
        }
    }
}
