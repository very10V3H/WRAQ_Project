package fun.wraq.series.instance.series.castle;

import fun.wraq.series.gems.CastleGem;

import fun.wraq.common.equip.WraqSceptre;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.registry.ModEntityType;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.fast.Te;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.StringUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.system.ore.PickaxeItems;
import fun.wraq.projectiles.mana.ManaArrow;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class CastleSceptre extends WraqSceptre implements ForgeItem, CastleWeapon {

    private final int tier;

    public CastleSceptre(Properties properties, int tier) {
        super(properties);
        Utils.attackDamage.put(this, 80d);
        Utils.manaDamage.put(this, 80d);
        Utils.levelRequire.put(this, 80);
        this.tier = tier;
    }

    @Override
    protected EntityType<ManaArrow> getArrowType() {
        return ModEntityType.NEW_ARROW_SNOW.get();
    }

    @Override
    protected String getParticleType() {
        return StringUtils.ParticleTypes.Sea;
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfCastle;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        Style style = getMainStyle();
        ComponentUtils.descriptionPassive(components, Te.s("暗影秘法", style));
        components.add(Component.literal(" 你的法术攻击将使敌人被拖入暗影之中")
                .withStyle(ChatFormatting.ITALIC).withStyle(style));
        components.add(Component.literal(" 你的").withStyle(ChatFormatting.WHITE)
                .append(Component.literal("法术攻击").withStyle(CustomStyle.styleOfMana))
                .append(ComponentUtils.getAttackEffectDescription())
                .append(Component.literal("，造成").withStyle(ChatFormatting.WHITE))
                .append(ComponentUtils.AttributeDescription.manaDamageValue(CastleGem.effectText(stack, 100)))
                .append(Component.literal("。").withStyle(ChatFormatting.WHITE)));
        components.add(Component.literal(" 普通攻击命中时，额外施加").withStyle(ChatFormatting.WHITE)
                .append(Component.literal("25%").withStyle(CustomStyle.styleOfSea))
                .append(Component.literal("效能的攻击特效。").withStyle(ChatFormatting.WHITE)));
        components.add(Component.literal(" 技能命中时，施加").withStyle(ChatFormatting.WHITE)
                .append(Component.literal("15%").withStyle(CustomStyle.styleOfSea))
                .append(Component.literal("效能的攻击特效。").withStyle(ChatFormatting.WHITE)));
        return components;
    }

    @Override
    public double skillHitEffectRate() {
        return 0.15;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfCastle();
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        if (tier == 0) {
            return List.of(
                    new ItemStack(ModItems.CASTLE_SCEPTRE_PIECE.get(), 1),
                    new ItemStack(ModItems.CASTLE_PIECE.get(), 48),
                    new ItemStack(ModItems.TREE_RUNE.get(), 1),
                    new ItemStack(PickaxeItems.TINKER_GOLD.get(), 4)
            );
        }
        return List.of(
                new ItemStack(ModItems.CASTLE_SCEPTRE.get()),
                new ItemStack(ModItems.COMPLETE_GEM.get(), 26),
                new ItemStack(ModItems.REPUTATION_MEDAL.get(), 104),
                new ItemStack(ModItems.WORLD_SOUL_3.get(), 6)
        );
    }

}
