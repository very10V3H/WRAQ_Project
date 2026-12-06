package fun.wraq.series.overworld.sakura.BloodMana;

import fun.wraq.common.Compute;
import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.equip.WraqOffHandItem;
import fun.wraq.common.impl.attackeffect.AttackEffectEquip;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.fast.Te;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public class ManaKnife extends WraqOffHandItem implements ForgeItem, AttackEffectEquip {

    public ManaKnife(Properties properties) {
        super(properties, Component.literal("匕首").withStyle(CustomStyle.styleOfBloodMana));
        Utils.levelRequire.put(this, 125);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfBloodMana;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        Style style = getMainStyle();
        ComponentUtils.descriptionPassive(components, Te.s("旧世猎魔遗忆", style));
        components.add(Component.literal(" ").withStyle(ChatFormatting.WHITE).
                append(ComponentUtils.getAttackEffectDescription()));
        components.add(Component.literal(" 普通攻击命中后，为你恢复").withStyle(ChatFormatting.WHITE).
                append(ComponentUtils.AttributeDescription.attackDamage("1%")).
                append(ComponentUtils.AttributeDescription.health("")));
        ComponentUtils.descriptionPassive(components, Te.s("新世猎魔传技", style));
        components.add(Component.literal(" 将你的").withStyle(ChatFormatting.WHITE).
                append(ComponentUtils.AttributeDescription.healthSteal("")).
                append(Component.literal("以1:1全部转化为").withStyle(ChatFormatting.WHITE)).
                append(ComponentUtils.AttributeDescription.critDamage("")));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getDemonAndElementStorySuffix1Sakura();
    }

    @Override
    public boolean isFoil(ItemStack p_41453_) {
        return true;
    }

    @Override
    public void onAttackEffect(Player player, LivingEntity target, double rate) {
        Compute.playerHeal(player, PlayerAttributes.attackDamage(player) * 0.01 * rate);
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        return new ArrayList<>() {{
            add(new ItemStack(ModItems.BLOOD_MANA_RUNE.get(), 8));
            add(new ItemStack(ModItems.EARTH_MANA_RUNE.get(), 8));
            add(new ItemStack(Items.IRON_INGOT, 64));
            add(new ItemStack(ModItems.GOLD_COIN.get(), 64));
        }};
    }
}
