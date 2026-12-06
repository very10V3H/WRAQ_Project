package fun.wraq.series.instance.series.castle;

import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.impl.attackeffect.AttackEffectEquip;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.fast.Te;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.system.ore.PickaxeItems;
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
 * AI-Generated, 2026-12-05
 * 暗黑烬刃：基础属性为攻击力与法术攻击；被动「暗影之刃」为攻击特效，
 * 普攻命中时以 25% 效能由 {@link fun.wraq.common.impl.attackeffect.AttackEffectHelper} 统一结算。
 */
public class CastleSword extends WraqSword implements ForgeItem, AttackEffectEquip {

    private final int tier;

    public CastleSword(Properties properties, int tier) {
        super(properties);
        Utils.attackDamage.put(this, 80d);
        Utils.manaDamage.put(this, 80d);
        Utils.levelRequire.put(this, 180);
        this.tier = tier;
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfCastle;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        Style style = getMainStyle();
        ComponentUtils.descriptionPassive(components, Te.s("暗影之刃", style));
        components.add(Component.literal(" 你的普通攻击将使敌人被拖入暗影之中")
                .withStyle(ChatFormatting.ITALIC).withStyle(style));
        components.add(Component.literal(" 你的").withStyle(ChatFormatting.WHITE)
                .append(Component.literal("普通攻击").withStyle(CustomStyle.styleOfPower))
                .append(ComponentUtils.getAttackEffectDescription())
                .append(Component.literal("，造成").withStyle(ChatFormatting.WHITE))
                .append(ComponentUtils.AttributeDescription.manaDamageValue("100"))
                .append(Component.literal("。").withStyle(ChatFormatting.WHITE)));
        components.add(Component.literal(" 普通攻击命中时施加").withStyle(ChatFormatting.WHITE)
                .append(Component.literal("25%").withStyle(CustomStyle.styleOfSea))
                .append(Component.literal("效能的攻击特效。").withStyle(ChatFormatting.WHITE)));
        return components;
    }

    /**
     * 攻击特效伤害：100 点魔法伤害。
     */
    @Override
    public double attackEffectDamage(Player player, LivingEntity target) {
        return 100;
    }

    /**
     * 普攻命中时的攻击特效效能：25%。
     */
    @Override
    public double normalAttackEffectRate() {
        return 0.25;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfCastle();
    }

    @Override
    public boolean isFoil(ItemStack p_41453_) {
        return true;
    }

    /**
     * 保留旧调用签名（由 AttackEvent 调用）：暗影之刃已改为攻击特效，
     * 由攻击特效框架统一结算，此处不再重复结算数值伤害。
     */
    public static void onNormalAttack(Player player, Mob mob, double damage) {
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        if (tier == 0) {
            return List.of(
                    new ItemStack(ModItems.CASTLE_SWORD_PIECE.get(), 12),
                    new ItemStack(ModItems.CASTLE_PIECE.get(), 192),
                    new ItemStack(ModItems.BLAZE_RUNE.get(), 8),
                    new ItemStack(PickaxeItems.TINKER_GOLD.get(), 12)
            );
        }
        return List.of(
                new ItemStack(ModItems.CASTLE_SWORD.get()),
                new ItemStack(ModItems.COMPLETE_GEM.get(), 26),
                new ItemStack(ModItems.REPUTATION_MEDAL.get(), 104),
                new ItemStack(ModItems.WORLD_SOUL_3.get(), 6)
        );
    }

}
