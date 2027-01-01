package fun.wraq.series.overworld.chapter1.plain;

import fun.wraq.common.Compute;
import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.equip.impl.ActiveItem;
import fun.wraq.common.fast.Te;
import fun.wraq.common.impl.onhit.OnHitEffectEquip;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 平原短匕：攻速+12%、生命+100。
 * 被动「平原祝福」：每次普通攻击回复3生命。
 */
public class PlainSword extends WraqSword implements OnHitEffectEquip, ActiveItem {
    private static final int COOLDOWN = 15;

    public PlainSword(Properties properties, int num) {
        super(properties);
        Utils.attackSpeedEnhance.put(this, 0.12);
        Utils.maxHealth.put(this, 100d);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfPlain;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionPassive(components, Component.literal("平原祝福").withStyle(CustomStyle.styleOfPlain));
        components.add(Te.s(" 每次普通攻击回复", ComponentUtils.AttributeDescription.health("3")));
        ComponentUtils.descriptionActive(components, Component.literal(equipActiveName()).withStyle(getMainStyle()));
        components.add(Te.s(" 立即回复相当于", ComponentUtils.AttributeDescription.maxHealth("15%"), "的生命值。"));
        ComponentUtils.coolDownTimeDescription(components, COOLDOWN);
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfChapterI();
    }

    @Override
    public String equipActiveName() {
        return "焕发";
    }

    @Override
    public double manaCost(Player player) {
        return 0;
    }

    @Override
    public void active(Player player) {
        Compute.playerHeal(player, player.getMaxHealth() * 0.15);
        Compute.equipmentActiveCooldown(player, this, COOLDOWN);
    }

    @Override
    public void onHit(Player player, Mob mob) {
        Compute.playerHeal(player, 3);
    }
}
