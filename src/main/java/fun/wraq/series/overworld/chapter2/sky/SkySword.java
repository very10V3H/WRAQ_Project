package fun.wraq.series.overworld.chapter2.sky;

import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.forge.IgnoreForgeQuality;
import fun.wraq.common.impl.onhit.OnHitEffectEquip;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.func.StableAttributesModifier;
import fun.wraq.process.system.buff.BuffSystem;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 天空之锋：攻击力+30、暴击几率+10%。
 * 被动「破空之锋」：普通攻击命中后获得持续5秒的5%移动速度。
 */
public class SkySword extends WraqSword implements OnHitEffectEquip, IgnoreForgeQuality {

    public SkySword(Properties properties) {
        super(properties);
        Utils.levelRequire.put(this, 50);
        Utils.attackDamage.put(this, 30d);
        Utils.critRate.put(this, 0.1);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfSky;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionPassive(components, Te.s("破空之锋", getMainStyle()));
        components.add(Te.s(" 普攻", CustomStyle.styleOfPower, "命中后，获得持续5秒的:"));
        components.add(Te.s(" ", getMainStyle(), ComponentUtils.AttributeDescription.movementSpeed("5%")));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfChapterII();
    }

    @Override
    public void onHit(Player player, Mob mob) {
        StableAttributesModifier.addM(player, StableAttributesModifier.playerMovementSpeedModifier,
                "SkySword passive movementSpeed", 0.05, Tick.get() + 100);
        BuffSystem.sendEffectLastTime(player, ModItems.SKY_SWORD.get(), 100);
    }
}
