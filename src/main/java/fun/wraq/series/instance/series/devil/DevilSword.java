package fun.wraq.series.instance.series.devil;

import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.impl.onhit.OnCritHitEffectMainHandWeapon;
import fun.wraq.common.impl.onhit.OnHitEffectEquip;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.system.ore.PickaxeItems;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class DevilSword extends WraqSword implements OnCritHitEffectMainHandWeapon, OnHitEffectEquip,
        ForgeItem {

    private final int tier;

    public DevilSword(Properties properties) {
        this(properties, 1);
    }

    public DevilSword(Properties properties, int tier) {
        super(properties);
        Utils.attackDamage.put(this, 100d);
        Utils.critRate.put(this, 0.20);
        Utils.healthSteal.put(this, 0.04);
        Utils.defencePenetration0.put(this, 25d);
        Utils.coolDownDecrease.put(this, 0.25);
        Utils.levelRequire.put(this, 150);
        this.tier = tier;
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfBloodMana;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        DevilIceWeaponHelper.description(components, false);
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfIce();
    }

    @Override
    public boolean isFoil(ItemStack p_41453_) {
        return true;
    }

    @Override
    public void onHit(Player player, Mob mob) {
        DevilIceWeaponHelper.checkTenLayersBuff(player, mob, false);
    }

    @Override
    public void onCritHit(Player player, Mob mob) {
        DevilIceWeaponHelper.addLayer(player, mob);
        DevilIceWeaponHelper.checkTenLayersBuff(player, mob, false);
    }


    @Override
    public List<ItemStack> forgeRecipe() {
        if (tier == 0) {
            return List.of(
                    new ItemStack(ModItems.ICE_COMPLETE_GEM.get(), 8),
                    new ItemStack(ModItems.GOLD_COIN.get(), 256),
                    new ItemStack(PickaxeItems.TINKER_GOLD.get(), 8)
            );
        }
        return List.of(
                new ItemStack(ModItems.ICE_SWORD.get()),
                new ItemStack(ModItems.COMPLETE_GEM.get(), 6),
                new ItemStack(ModItems.REPUTATION_MEDAL.get(), 48),
                new ItemStack(ModItems.WORLD_SOUL_3.get(), 2)
        );
    }
}
