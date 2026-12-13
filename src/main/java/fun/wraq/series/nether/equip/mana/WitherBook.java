package fun.wraq.series.nether.equip.mana;

import fun.wraq.common.equip.WraqOffHandItem;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.damage.OnCauseFinalDamageEquip;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.func.StableTierAttributeModifier;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class WitherBook extends WraqOffHandItem implements OnCauseFinalDamageEquip {

    private static final String PERCENT_TAG = "WitherBook Passive Percent";
    private static final String VALUE_TAG = "WitherBook Passive Value";

    public WitherBook(Properties properties) {
        super(properties, Te.m("魔导书", CustomStyle.styleOfMana));
        Utils.percentMaxHealthEnhance.put(this, -0.2);
        Utils.levelRequire.put(this, 40);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfWither;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionPassive(components, Te.s("凋零秘术", getMainStyle()));
        components.add(Te.s(" 普攻/技能命中时，削减目标",
                ComponentUtils.AttributeDescription.manaDefence("1%"), "与",
                ComponentUtils.AttributeDescription.manaDefence("1"), "，持续5s，至多30层"));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfNether();
    }

    /**
     * 凋零秘术：造成伤害时（普攻/技能命中）削减目标魔法抗性，每层5s，最多30层。
     * 该接口会遍历全部装备槽，因此副手魔导书也能正常生效。
     */
    @Override
    public void onCauseFinalDamage(Player player, Mob mob, double damage) {
        int stopTick = Tick.get() + 100;
        StableTierAttributeModifier.addM(mob, StableTierAttributeModifier.percentManaDefence,
                PERCENT_TAG, -0.01, stopTick, 30);
        StableTierAttributeModifier.addM(mob, StableTierAttributeModifier.mobManaDefence,
                VALUE_TAG, -1, stopTick, 30);
    }
}
