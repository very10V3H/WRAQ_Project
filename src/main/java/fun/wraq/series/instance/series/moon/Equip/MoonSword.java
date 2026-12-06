package fun.wraq.series.instance.series.moon.Equip;

import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.damage.OnCauseFinalDamageEquip;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.common.util.struct.Shield;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.system.ore.PickaxeItems;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class MoonSword extends WraqSword implements OnCauseFinalDamageEquip, ForgeItem {

    private final int tier;

    /**
     * AI-Generated, 2026-12-05
     * 星蚀：被动「永升之星」在命中目标的首个普攻/技能伤害结算时触发。
     * 通过目标持久化数据标记（玩家维度的目标首次命中），先置标记再结算额外伤害，天然防止递归。
     */
    public MoonSword(Properties properties, double activeRate, int tier) {
        super(properties);
        Utils.adaptivePower.put(this, 60d);
        Utils.levelRequire.put(this, 160);
        Utils.coolDownDecrease.put(this, 0.15);
        this.tier = tier;
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfMoon1;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        Style style = getMainStyle();
        ComponentUtils.descriptionPassive(components, Component.literal("永升之星").withStyle(style));
        components.add(Te.s(" 你对一个目标的首个", "普通攻击", CustomStyle.styleOfPower, "或", "技能",
                CustomStyle.styleOfMana, "命中，将额外造成", "100%基础倍率", style, "的普通攻击伤害"));
        components.add(Te.s(" 并为你提供等同于该目标", ComponentUtils.AttributeDescription.attackDamage(""),
                "的", "护盾", CustomStyle.styleOfStone, "，持续5s"));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfMoon();
    }

    @Override
    public boolean isFoil(ItemStack p_41453_) {
        return true;
    }

    @Override
    public void onCauseFinalDamage(Player player, Mob mob, double damage) {
        if (damage <= 0) {
            return;
        }
        String key = "MOON_SWORD_FIRST_HIT_" + player.getStringUUID();
        if (mob.getPersistentData().getBoolean(key)) {
            return;
        }
        mob.getPersistentData().putBoolean(key, true);
        Damage.causeAttackDamageToMonster_RateAdDamage(player, mob, 1.0);
        Shield.providePlayerShield(player, Tick.s(5),
                MobSpawn.MobBaseAttributes.getMobBaseAttribute(mob, MobSpawn.MobBaseAttributes.attackDamage));
    }


    @Override
    public List<ItemStack> forgeRecipe() {
        if (tier == 0) {
            return List.of(
                    new ItemStack(ModItems.MOON_COMPLETE_GEM.get(), 12),
                    new ItemStack(ModItems.GOLD_COIN.get(), 384),
                    new ItemStack(PickaxeItems.TINKER_IRON.get(), 16),
                    new ItemStack(PickaxeItems.TINKER_COPPER.get(), 16)
            );
        }
        return List.of(
                new ItemStack(ModItems.MOON_SWORD.get()),
                new ItemStack(ModItems.COMPLETE_GEM.get(), 20),
                new ItemStack(ModItems.REPUTATION_MEDAL.get(), 80),
                new ItemStack(ModItems.WORLD_SOUL_3.get(), 8)
        );
    }
}
