package fun.wraq.series.instance.series.moon.Equip;

import fun.wraq.common.Compute;
import fun.wraq.common.equip.WraqBow;
import fun.wraq.common.fast.Te;
import fun.wraq.common.impl.attackeffect.AttackEffectHelper;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.impl.onhit.OnHitEffectEquip;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.system.ore.PickaxeItems;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class MoonBow extends WraqBow implements OnHitEffectEquip, ForgeItem {

    private final int tier;

    public MoonBow(Properties properties, double activeRate, int tier) {
        super(properties);
        Utils.attackSpeedEnhance.put(this, 0.15);
        Utils.critRate.put(this, 0.15);
        Utils.levelRequire.put(this, 160);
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
        ComponentUtils.descriptionPassive(components, Component.literal("飓风").withStyle(style));
        components.add(Te.s(" 你的", "普通箭矢攻击", CustomStyle.styleOfFlexible, "命中目标时，会对目标半径",
                "6格", style, "内至多", "2个", style, "其他目标造成", "25%倍率", style, "的普通攻击伤害"));
        components.add(Te.s(" 该效果造成的伤害将对目标", ComponentUtils.getAttackEffectDescription(),
                "（", "100%", CustomStyle.styleOfSea, "效能）"));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfMoon();
    }

    /**
     * AI-Generated, 2026-12-05
     * 尘风被动「飓风」：普攻命中后对目标半径6格内至多2个其他目标造成25%倍率普攻，
     * 并对溅射目标触发100%攻击特效（该调用位于OnHitEffectEquip中，不在AttackEffectHelper回调内，可安全触发）。
     */
    @Override
    public void onHit(Player player, Mob mob) {
        mob.level().getEntitiesOfClass(Mob.class, AABB.ofSize(mob.position(), 12, 12, 12))
                .stream()
                .filter(mob1 -> !mob1.equals(mob) && mob1.isAlive() && mob1.distanceTo(mob) <= 6
                        && Compute.isWraqMob(mob1))
                .sorted(Comparator.comparingDouble(mob1 -> mob1.distanceTo(mob)))
                .limit(2)
                .forEach(mob1 -> {
                    Damage.causeAttackDamageToMonster_RateAdDamage(player, mob1, 0.25);
                    AttackEffectHelper.triggerNormalAttack(player, mob1, 1.0);
                });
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
                new ItemStack(ModItems.MOON_BOW.get()),
                new ItemStack(ModItems.COMPLETE_GEM.get(), 20),
                new ItemStack(ModItems.REPUTATION_MEDAL.get(), 80),
                new ItemStack(ModItems.WORLD_SOUL_3.get(), 8)
        );
    }
}
