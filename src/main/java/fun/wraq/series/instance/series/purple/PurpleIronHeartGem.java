package fun.wraq.series.instance.series.purple;

import fun.wraq.blocks.entity.Decomposable;
import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.gems.passive.WraqPassiveGem;
import fun.wraq.series.gems.passive.impl.GemOnNormalAttackHit;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** 紫晶之心：将双抗转化为普攻附加真实伤害。 */
public class PurpleIronHeartGem extends WraqPassiveGem
        implements PurpleIronCommon, GemOnNormalAttackHit, Decomposable {

    private final int tier;

    public PurpleIronHeartGem(Properties properties, int tier) {
        super(properties, List.of(new AttributeMapValue(Utils.defence, 20),
                        new AttributeMapValue(Utils.manaDefence, 20)), CustomStyle.styleOfPurpleIron,
                Te.s("紫晶骑士的意志凝聚而成的宝石。", CustomStyle.styleOfPurpleIron),
                ComponentUtils.getSuffixOfPurpleIron());
        this.tier = tier;
    }

    @Override
    public int getPassiveTier() {
        return tier;
    }

    @Override
    public List<Component> getAdditionDescription() {
        List<Component> components = new java.util.ArrayList<>();
        ComponentUtils.descriptionPassive(components, Te.s("紫晶之心", CustomStyle.styleOfPurpleIron));
        components.add(Te.s(" 普攻命中时，附加相当于", "（护甲 + 魔抗）÷ 2", CustomStyle.styleOfPurpleIron,
                " 的", "真实伤害", CustomStyle.styleOfSea, "。"));
        return components;
    }

    @Override
    public void onHit(Player player, Mob mob, double damage) {
        double bonus = (PlayerAttributes.defence(player) + PlayerAttributes.manaDefence(player)) / 2.0;
        if (bonus > 0 && mob.isAlive()) {
            Damage.causeTrueDamageToMonster(player, mob, bonus);
        }
    }

    @Override
    public ItemStack getProduct() {
        return new ItemStack(ModItems.PURPLE_IRON_BUD_1.get(), 2);
    }
}
