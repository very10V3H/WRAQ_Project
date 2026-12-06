package fun.wraq.series.instance.series.devil;

import fun.wraq.common.equip.WraqSceptre;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.impl.onhit.OnPowerCauseDamageEquip;
import fun.wraq.common.registry.ModEntityType;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.StringUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.system.ore.PickaxeItems;
import fun.wraq.projectiles.mana.ManaArrow;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class DevilSceptre extends WraqSceptre implements OnPowerCauseDamageEquip, ForgeItem {

    private final int tier;

    public DevilSceptre(Properties properties) {
        this(properties, 1);
    }

    public DevilSceptre(Properties properties, int tier) {
        super(properties);
        Utils.manaDamage.put(this, 100d);
        Utils.manaRecover.put(this, 15d);
        Utils.manaPenetration0.put(this, 25d);
        Utils.coolDownDecrease.put(this, 0.25);
        Utils.levelRequire.put(this, 150);
        this.tier = tier;
    }

    @Override
    protected EntityType<ManaArrow> getArrowType() {
        return ModEntityType.NEW_ARROW_WORLD.get();
    }

    @Override
    protected String getParticleType() {
        return StringUtils.ParticleTypes.Sky;
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfBloodMana;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        DevilIceWeaponHelper.description(components, true);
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
    public void onCauseDamage(Player player, Mob mob) {
        DevilIceWeaponHelper.addLayer(player, mob);
        DevilIceWeaponHelper.checkTenLayersBuff(player, mob, true);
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
                new ItemStack(ModItems.ICE_SCEPTRE.get()),
                new ItemStack(ModItems.COMPLETE_GEM.get(), 6),
                new ItemStack(ModItems.REPUTATION_MEDAL.get(), 48),
                new ItemStack(ModItems.WORLD_SOUL_3.get(), 2)
        );
    }
}
