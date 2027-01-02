package fun.wraq.series.overworld.chapter1.forest;

import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.equip.impl.AxeWeapon;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.onhit.OnHitEffectEquip;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.func.StableTierAttributeModifier;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 森林粉碎者：护甲穿透+8（固定）、暴击几率+10%。
 * 被动「切割」：普通攻击命中削减目标1%护甲与1点护甲，持续5秒，最多叠加30层。
 */
public class ForestSword extends WraqSword implements OnHitEffectEquip, AxeWeapon {

    private final int tier;

    public ForestSword(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
        Utils.defencePenetration0.put(this, 8d);
        Utils.critRate.put(this, 0.10);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfForest;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionPassive(components, Component.literal("切割").withStyle(CustomStyle.styleOfForest));
        components.add(Te.s(" 每次普通攻击命中削减目标", ComponentUtils.AttributeDescription.defence("1%"),
                "与", ComponentUtils.AttributeDescription.defence("1"), "，持续5秒，最多叠加",
                "20", ChatFormatting.GRAY, "层", ChatFormatting.WHITE));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfChapterI();
    }

    @Override
    public void onHit(Player player, Mob mob) {
        StableTierAttributeModifier.addM(mob, StableTierAttributeModifier.percentDefence,
                "forestSwordCutPercent", -0.01, Tick.get() + 100, 20);
        StableTierAttributeModifier.addM(mob, StableTierAttributeModifier.mobDefence,
                "forestSwordCutDefence", -1, Tick.get() + 100, 20);
    }
}
