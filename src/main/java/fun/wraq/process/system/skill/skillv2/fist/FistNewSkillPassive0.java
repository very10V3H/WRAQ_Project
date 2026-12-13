package fun.wraq.process.system.skill.skillv2.fist;

import fun.wraq.common.fast.Te;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.process.system.skill.skillv2.SkillV2;
import fun.wraq.process.system.skill.skillv2.SkillV2PassiveSkill;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * AI-Generated, 2026-12-12
 * 拳术被动「缠斗」：普攻（以及「重击」）命中同一目标时叠加层数，
 * 每层提高 1% 攻击速度，至多 {@code 15 + 1 * 技能等级} 层；
 * 切换目标或 3 秒内未命中该目标时清空。
 * 实际层数由 {@link FistCombat} 管理，攻速在普攻节拍处结算。
 */
public class FistNewSkillPassive0 extends SkillV2PassiveSkill {

    public FistNewSkillPassive0(Component name, int cooldownTick, int manaCost, int professionType, int skillType, int serial) {
        super(name, cooldownTick, manaCost, professionType, skillType, serial);
    }

    @Override
    protected List<Component> getSkillDescription(int level) {
        List<Component> components = new ArrayList<>();
        components.add(Te.s("普攻", CustomStyle.styleOfPower, "与", "重击", CustomStyle.styleOfFist,
                "命中", "同一目标", CustomStyle.styleOfFist, "时，叠加", "1层", CustomStyle.styleOfFist, "缠斗。"));
        components.add(Te.s("每层:", ComponentUtils.AttributeDescription.getAttackSpeed("1%"),
                "，至多", SkillV2.getLevelDescription(FistCombat.BASE_MAX_STACK,
                        FistCombat.PER_LEVEL_MAX_STACK, level, CustomStyle.styleOfFist), "层",
                "（", SkillV2.getRateDescription(
                        FistCombat.PER_STACK * FistCombat.getMaxStack(level), 0, level,
                        CustomStyle.styleOfPower), "）。"));
        components.add(Te.s("切换目标", CustomStyle.styleOfFist, "或",
                FistCombat.WINDOW_TICK / 20 + "秒", CustomStyle.styleOfFist, "内未命中该目标时，层数清空。"));
        components.add(Te.s("该技能只对", "单体", CustomStyle.styleOfFist, "生效，对群收益急剧下降。",
                ChatFormatting.ITALIC, ChatFormatting.GRAY));
        return components;
    }
}
