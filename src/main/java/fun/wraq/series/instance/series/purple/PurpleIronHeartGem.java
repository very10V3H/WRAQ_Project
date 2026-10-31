package fun.wraq.series.instance.series.purple;

import fun.wraq.blocks.entity.Decomposable;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.gems.passive.WraqPassiveGem;
import fun.wraq.series.gems.passive.impl.GemOnNormalAttackHit;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * AI-Generated, 2026-10-31
 * 紫晶之心：继承紫晶骑士武器被动的胸甲宝石。
 */
public class PurpleIronHeartGem extends WraqPassiveGem
        implements PurpleIronCommon, GemOnNormalAttackHit, Decomposable {

    private final int tier;

    public PurpleIronHeartGem(Properties properties, int tier) {
        super(properties, List.of(), CustomStyle.styleOfPurpleIron,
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
        PurpleIronCommon.setDescription(components, tier);
        components.add(Te.s(" 仅可镶嵌在胸甲上", ChatFormatting.GRAY, ChatFormatting.ITALIC));
        return components;
    }

    @Override
    public void onHit(Player player, Mob mob, double damage) {
        PurpleIronCommon.onHit(player, mob, this);
    }

    @Override
    public ItemStack getProduct() {
        return new ItemStack(ModItems.PURPLE_IRON_BUD_1.get(), 2);
    }
}
