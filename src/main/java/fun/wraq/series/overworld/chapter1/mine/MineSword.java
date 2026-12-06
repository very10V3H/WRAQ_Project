package fun.wraq.series.overworld.chapter1.mine;

import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.attackeffect.AttackEffectEquip;
import fun.wraq.common.impl.onhit.OnHitEffectEquip;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.func.EffectOnMob;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 层岩粉碎者：暴击伤害+10%、固定法术穿透+8。
 * 被动「凿击」：普通攻击命中使目标减速20%，持续1s；技能命中使目标减速30%，持续1.5s。
 */
public class MineSword extends WraqSword implements OnHitEffectEquip, AttackEffectEquip {

    private final int tier;

    public MineSword(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
        Utils.critDamage.put(this, 0.10);
        Utils.manaPenetration0.put(this, 8d);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfMine;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionPassive(components, Component.literal("凿击").withStyle(ChatFormatting.GRAY));
        components.add(Te.s(" 普通攻击命中使目标减速", ComponentUtils.AttributeDescription.movementSpeedDecrease("20%"),
                "，持续1s", ChatFormatting.WHITE));
        components.add(Te.s(" 技能命中使目标减速", ComponentUtils.AttributeDescription.movementSpeedDecrease("30%"),
                "，持续1.5s", ChatFormatting.WHITE));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfChapterI();
    }

    @Override
    public void onHit(Player player, Mob mob) {
        EffectOnMob.addSlowDownEffect(mob, Tick.s(1), 0.20);
    }

    @Override
    public boolean triggerableBySkillHit() {
        return true;
    }

    @Override
    public void onSkillHitEffect(Player player, LivingEntity target, double rate) {
        if (target instanceof Mob mob) {
            EffectOnMob.addSlowDownEffect(mob, 30, 0.30);
        }
    }

    public int getWraqTier() {
        return tier;
    }
}
