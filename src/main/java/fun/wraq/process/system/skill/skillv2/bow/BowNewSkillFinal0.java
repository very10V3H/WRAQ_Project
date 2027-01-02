package fun.wraq.process.system.skill.skillv2.bow;

import fun.wraq.common.fast.Te;
import fun.wraq.customized.uniform.bow.normal.BowCurios4;
import fun.wraq.process.system.skill.skillv2.SkillV2;
import fun.wraq.process.system.skill.skillv2.SkillV2FinalSkill;
import fun.wraq.process.system.skill.skillv2.SkillV2AllowReleaseAnyTime;
import fun.wraq.process.system.skill.skillv2.SkillV2InstantCast;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.instance.quiver.WraqQuiver;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

public class BowNewSkillFinal0 extends SkillV2FinalSkill
        implements SkillV2AllowReleaseAnyTime, SkillV2InstantCast {

    public BowNewSkillFinal0(Component name, int cooldownTick, int manaCost, int professionType, int skillType, int serial) {
        super(name, cooldownTick, manaCost, professionType, skillType, serial);
    }

    @Override
    protected void releaseOperation(Player player) {
        int skillLevel = getPlayerSkillLevelBySkillV2(player, this);
        WraqQuiver.batchAddSkillShots(player,
                getRate(skillLevel) * (1 + getEnhanceRate(player)),
                getArrowCount(skillLevel) + BowCurios4.getExArrowCount(player));
    }

    private double getRate(int level) {
        if (level < 3) {
            return 0.7;
        } else if (level < 5) {
            return 0.8;
        } else if (level < 8) {
            return 0.9;
        } else if (level < 11){
            return 1;
        } else {
            return 1.1;
        }
    }

    private int getArrowCount(int level) {
        return 5 + level / 2;
    }

    @Override
    protected List<Component> getSkillDescription(int level) {
        List<Component> components = new ArrayList<>();
        // 箭数是 5 + level / 2 的整数除法（向下取整），不是 5 + 0.5 * 等级 的线性成长：
        // 等级 5 的真实箭数是 7（5 + 5 / 2），若套线性 helper 会显示成 "7.5(5 + 0.5 * 技能等级)"，
        // 与真实箭数不符，所以用「自定义公式文本」的重载把真实箭数与真实公式一起交给 tooltip。
        components.add(Te.s("向前方射出",
                SkillV2.getLevelDescription(getArrowCount(level), "5 + 技能等级 / 2，向下取整",
                        level, CustomStyle.styleOfFlexible), "支", "箭矢"));
        components.add(Te.s("这些箭矢具有",
                String.format("%.0f%%", getRate(level) * 100), CustomStyle.styleOfFlexible, "伤害"));
        // 分段区间表必须与 getRate 的分段同源：起点 [0, 3, 5, 8, 11] 分别对应
        // getRate 里的 <3 / <5 / <8 / <11 / 其余 五段；数值直接由 getRate(区间起点) 取得，
        // 以后调整 getRate 时只需同步这里的起点数组，避免 tooltip 与实际倍率对不上。
        int[] bracketStarts = {0, 3, 5, 8, 11};
        String[] bracketValues = new String[bracketStarts.length];
        for (int i = 0; i < bracketStarts.length; i++) {
            bracketValues[i] = String.format("%.0f%%", getRate(bracketStarts[i]) * 100);
        }
        components.addAll(SkillV2.levelBracketLines("伤害 ", bracketStarts, bracketValues));
        return components;
    }

    @Override
    protected int getEachLevelExManaCost() {
        return 10;
    }
}
