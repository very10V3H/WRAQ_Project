package fun.wraq.series.overworld.chapter1.waterSystem.equip;

import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.forge.IgnoreForgeQuality;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.func.StableAttributesModifier;
import fun.wraq.process.system.skill.skillv2.SkillV2;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 澈源头盔：技能急速+15。
 * 被动「液冷」：释放终极技能后获得10秒的20技能急速。
 */
public class LakeArmor extends WraqArmor implements IgnoreForgeQuality {

    private static final Map<Player, Integer> LAST_ULTIMATE_ALLOW_TICK = new WeakHashMap<>();

    public LakeArmor(ArmorMaterial armorMaterial, Type type) {
        super(armorMaterial, type, new Properties().rarity(CustomStyle.LakeItalic));
        Utils.coolDownDecrease.put(this, 0.15);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfLake;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionPassive(components, Component.literal("液冷").withStyle(ChatFormatting.BLUE));
        components.add(Te.s(" 释放终极技能后获得持续10秒的", ComponentUtils.AttributeDescription.coolDown("20")));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfChapterI();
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
            StableAttributesModifier.addM(player, StableAttributesModifier.playerCooldownModifier,
                    "lakeArmorLiquidCooling", 0.2, Tick.get() + 200);
        }
    }
}
