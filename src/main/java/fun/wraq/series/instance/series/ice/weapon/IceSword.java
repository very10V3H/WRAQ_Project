package fun.wraq.series.instance.series.ice.weapon;

import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.impl.onhit.OnCritHitEffectEquip;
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

public class IceSword extends WraqSword implements OnHitEffectEquip, OnCritHitEffectEquip,
        ForgeItem, IceWeapon {
    private final int tier;

    public IceSword(Properties properties, int tier) {
        super(properties);
        Utils.attackDamage.put(this, 70d);
        Utils.critRate.put(this, 0.15);
        Utils.defencePenetration.put(this, 0.15);
        Utils.coolDownDecrease.put(this, 0.15);
        Utils.levelRequire.put(this, 60);
        this.tier = tier;
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfIce;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        IceWeaponHelper.description(components, false);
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
        IceWeaponHelper.checkTenLayersBuff(player, mob, this, false);
    }

    @Override
    public void onCritHit(Player player, Mob mob) {
        IceWeaponHelper.addColdLayer(player, mob);
    }


    @Override
    public List<ItemStack> forgeRecipe() {
        if (tier == 0) {
            return List.of(
                    new ItemStack(ModItems.ICE_COMPLETE_GEM.get(), 8),
                    new ItemStack(ModItems.GOLD_COIN.get(), 256),
                    new ItemStack(PickaxeItems.TINKER_DIAMOND.get(), 8)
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
