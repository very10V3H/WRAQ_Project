package fun.wraq.series.instance.series.moon.Equip;

import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.equip.impl.ActiveItem;
import fun.wraq.common.Compute;
import fun.wraq.common.impl.attackeffect.AttackEffectHelper;
import fun.wraq.process.system.buff.BuffSystem;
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

public class MoonSword extends WraqSword implements ActiveItem, ForgeItem {

    private final int tier;

    private static final java.util.Map<Player, MoonSword> pending = new java.util.WeakHashMap<>();
    public MoonSword(Properties properties, double activeRate, int tier) {
        super(properties);
        Utils.adaptivePower.put(this, 60d);
        Utils.levelRequire.put(this, 120);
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
        ComponentUtils.descriptionActive(components, Te.s("永升之星", style));
        components.add(Te.s(" 下次普攻命中时，对目标周围8格的敌人各攻击一次，"));
        components.add(Te.s(" 附带100%效能的", ComponentUtils.getAttackEffectDescription()));
        components.add(Te.s(" 每种敌人提供20%最大生命值护盾，至多100%，持续3秒。"));
        ComponentUtils.coolDownTimeDescription(components, 10);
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

    @Override public String equipActiveName() { return "永升之星"; }
    @Override public double manaCost(Player player) { return 0; }

    @Override
    public void active(Player player) {
        pending.put(player, this);
        Compute.equipmentActiveCooldown(player, this, 10);
        BuffSystem.sendEffectLastTime(player, this, 1, true);
    }

    public static void onNormalHit(Player player, Mob target) {
        MoonSword sword = pending.remove(player);
        if (sword == null) return;
        BuffSystem.removeEffectLastTime(player, sword);
        if (fun.wraq.common.attribute.PlayerAttributes.getAllEquipSlotItems(player).stream()
                .noneMatch(stack -> stack.is(sword))) return;
        var enemies = MoonAbilities.near(target);
        var names = new java.util.HashSet<String>();
        names.add(MobSpawn.getMobOriginName(target));
        for (Mob enemy : enemies) {
            names.add(MobSpawn.getMobOriginName(enemy));
            Damage.causeAttackDamageToMonster_RateAdDamage(player, enemy, 1.0);
            AttackEffectHelper.triggerFixed(player, enemy, 1);
        }
        if (!names.isEmpty()) Shield.providePlayerShield(player, Tick.s(3),
                player.getMaxHealth() * Math.min(5, names.size()) * .2);
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        if (tier == 0) {
            return List.of(
                    new ItemStack(ModItems.MOON_COMPLETE_GEM.get(), 4),
                    new ItemStack(ModItems.GOLD_COIN.get(), 128),
                    new ItemStack(PickaxeItems.TINKER_IRON.get(), 6),
                    new ItemStack(PickaxeItems.TINKER_COPPER.get(), 6)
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
