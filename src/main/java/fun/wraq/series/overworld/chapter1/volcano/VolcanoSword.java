package fun.wraq.series.overworld.chapter1.volcano;

import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.func.StableAttributesModifier;
import fun.wraq.process.system.skill.skillv2.SkillV2;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 火山之心：适应之力+20。
 * 被动「喷发」：释放终极技能后获得持续10秒的10%额外攻击力与10%额外法术攻击。
 */
public class VolcanoSword extends WraqSword implements fun.wraq.common.equip.ExclusiveEquipment {
    @Override
    public String exclusiveTag() {
        return "火山之心";
    }

    private static final Map<Player, Integer> LAST_ULTIMATE_ALLOW_TICK = new WeakHashMap<>();

    private final int tier;

    public VolcanoSword(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
        if (tier == 1) Utils.critDamage.put(this, 0.10);
        Utils.adaptivePower.put(this, 20d);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfVolcano;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionPassive(components, Component.literal("喷发").withStyle(ChatFormatting.YELLOW));
        components.add(Te.s(" 释放终极技能后获得持续10秒的",
                ComponentUtils.AttributeDescription.exAttackDamage("10%"), "与",
                ComponentUtils.AttributeDescription.exManaDamage("10%")));
        if (tier == 1) components.add(Te.s(" 同时获得", ComponentUtils.AttributeDescription.critRate("10%")));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfChapterII();
    }

    @Override
    public void tick(Player player) {
        SkillV2 ultimateSkill = SkillV2.getPlayerCurrentSkillByType(player, 4);
        if (ultimateSkill == null) {
            return;
        }
        Map<SkillV2, Integer> allowReleaseTickMap =
                SkillV2.playerSkillV2AllowReleaseTickMap.get(player.getName().getString());
        if (allowReleaseTickMap == null) {
            return;
        }
        int allowReleaseTick = allowReleaseTickMap.getOrDefault(ultimateSkill, 0);
        Integer lastAllowReleaseTick = LAST_ULTIMATE_ALLOW_TICK.put(player, allowReleaseTick);
        if (lastAllowReleaseTick != null && allowReleaseTick > lastAllowReleaseTick) {
            if (tier == 1) {
                StableAttributesModifier.addM(player, StableAttributesModifier.playerCritRateModifier,
                        "volcanoSwordEruptionCrit", 0.10, Tick.get() + 200);
            }
            StableAttributesModifier.addM(player, StableAttributesModifier.playerPercentAttackDamageModifier,
                    "volcanoSwordEruptionAttack", 0.10, Tick.get() + 200);
            StableAttributesModifier.addM(player, StableAttributesModifier.playerPercentManaDamageModifier,
                    "volcanoSwordEruptionMana", 0.10, Tick.get() + 200);
        }
    }
}
