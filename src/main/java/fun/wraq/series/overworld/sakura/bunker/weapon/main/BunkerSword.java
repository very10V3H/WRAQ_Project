package fun.wraq.series.overworld.sakura.bunker.weapon.main;

import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.equip.impl.ExBaseAttributeValueEquip;
import fun.wraq.common.fast.Te;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.instance.series.harbinger.HarbingerItems;
import fun.wraq.series.instance.series.harbinger.weapon.HarbingerMainHand;
import fun.wraq.series.instance.series.harbinger.weapon.HarbingerWeaponMaterial;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class BunkerSword extends WraqSword implements HarbingerMainHand, ExBaseAttributeValueEquip, ForgeItem {

    public BunkerSword(Properties properties) {
        super(properties);
        Utils.attackDamage.put(this, 120d);
        Utils.levelRequire.put(this, 225);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.BUNKER_STYLE;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        Style style = getMainStyle();
        ComponentUtils.descriptionPassive(components, Te.s("高温高压", style));
        components.add(Te.s(" 在", "战斗状态", CustomStyle.styleOfPower, "中，每秒获得2层",
                "「匠」", style, "，持续30s"));
        components.add(Te.s(" 最多", String.valueOf(HarbingerMainHand.getMaxCount(stack)), style,
                "层，每层提供", ComponentUtils.AttributeDescription.attackDamage("1%总")));
        ComponentUtils.descriptionPassive(components, Te.s("熔炼", style));
        components.add(Te.s(" 造成伤害将使目标陷入", "熔融状态", style, "，并使其",
                ComponentUtils.AttributeDescription.defence(""), "与",
                ComponentUtils.AttributeDescription.manaDefence(""), "降低", "25%", CustomStyle.styleOfStone));
        ComponentUtils.descriptionPassive(components, Te.s("铸造", style));
        components.add(Te.s(" 使用",
                HarbingerItems.HARBINGER_INGOT.get().getDefaultInstance().getDisplayName(), "来提升最大层数",
                "(至多50)", CustomStyle.BUNKER_STYLE));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfBunker();
    }

    @Override
    public Style getQuoteStyle() {
        return CustomStyle.styleOfPower;
    }

    @Override
    public Style getExValueStyle() {
        return CustomStyle.styleOfHarbinger;
    }

    @Override
    public Map<Map<Item, Double>, TagAndEachTierValue> getTagAndRateMap() {
        return Map.of(
                Utils.attackDamage, new TagAndEachTierValue(HarbingerMainHand.ATTACK_DAMAGE, 100),
                Utils.percentAttackDamageEnhance, new TagAndEachTierValue(HarbingerMainHand.PERCENT_ATTACK_DAMAGE, 0.01),
                Utils.critDamage, new TagAndEachTierValue(HarbingerMainHand.CRIT_DAMAGE, 0.04)
        );
    }

    @Override
    public void beforeRemoveMaterialOnForge(ItemStack product, ItemStack removingStack) {
        if (product.getItem() instanceof HarbingerMainHand) {
            if (removingStack.is(HarbingerItems.HARBINGER_ROD.get())) {
                ExBaseAttributeValueEquip.getStackExBaseAttributeData(product)
                        .putInt(HarbingerMainHand.ATTACK_DAMAGE, HarbingerWeaponMaterial.getQualityTier(removingStack));
                HarbingerMainHand.addMaterial(product, removingStack);
            }
            if (removingStack.is(HarbingerItems.HARBINGER_WEAPON_CORE.get())) {
                ExBaseAttributeValueEquip.getStackExBaseAttributeData(product)
                        .putInt(HarbingerMainHand.PERCENT_ATTACK_DAMAGE, HarbingerWeaponMaterial.getQualityTier(removingStack));
                HarbingerMainHand.addMaterial(product, removingStack);
            }
            if (removingStack.is(HarbingerItems.HARBINGER_SWORD_BLADE.get())) {
                ExBaseAttributeValueEquip.getStackExBaseAttributeData(product)
                        .putInt(HarbingerMainHand.CRIT_DAMAGE, HarbingerWeaponMaterial.getQualityTier(removingStack));
                HarbingerMainHand.addMaterial(product, removingStack);
            }
            HarbingerMainHand.setMaxCount(product, 20);
        }
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        return BunkerMainHand.getForgeRecipe(HarbingerItems.HARBINGER_SWORD.get());
    }

    @Override
    public void onCauseFinalDamage(Player player, Mob mob, double damage) {
        HarbingerMainHand.onHit(mob, this);
    }
}
