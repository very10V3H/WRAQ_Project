package fun.wraq.process.system.skill.skillv2.fist;

import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.MySound;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.process.func.DelayOperationWithAnimation;
import fun.wraq.process.system.skill.skillv2.SkillV2BaseSkill;
import fun.wraq.projectiles.fist.SpiritBullet;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * AI-Generated, 2026-12-12
 * 拳术 2 技能「灵弹」：严格沿准星方向直线发射一枚物理灵弹（{@code 1.0 + 0.10 * 技能等级}），
 * 不做任何目标修正，可穿透沿途所有敌人；命中后施加 5 秒「灵弹标记」，供「重击」消耗增伤。
 */
public class FistNewSkillBase2_0 extends SkillV2BaseSkill {

    /** 基础倍率（最终为 1.0 + 0.10 * 技能等级） */
    public static final double BASE_RATE = 1.0;
    /** 每级技能等级增加的倍率 */
    public static final double EACH_LEVEL_RATE = 0.10;

    public FistNewSkillBase2_0(Component name, int cooldownTick, int manaCost, int professionType, int skillType, int serial) {
        super(name, cooldownTick, manaCost, professionType, skillType, serial);
    }

    @Override
    protected void releaseOperation(Player player) {
        DelayOperationWithAnimation.addToQueue(new DelayOperationWithAnimation(
                DelayOperationWithAnimation.Animation.fistNewSkillBase2_0, 8, 10, player, 1, 0) {
            @Override
            public void trig() {
                // 严格沿准星方向直线发射，不做任何目标修正
                SpiritBullet bullet = SpiritBullet.shootAlongLook(player,
                        (BASE_RATE + EACH_LEVEL_RATE * getPlayerSkillLevel(player))
                                * (1 + getEnhanceRate(player)));
                bullet.setApplyMark(true);
                // 与普通法球发射音效一致
                MySound.soundToNearPlayer(player, SoundEvents.PARROT_IMITATE_EVOKER);
            }
        });
    }

    @Override
    protected List<Component> getSkillDescription(int level) {
        List<Component> components = new ArrayList<>();
        components.add(Te.s("朝准星方向发射一枚", "灵弹", CustomStyle.styleOfFist, "，造成",
                getRateDescription(BASE_RATE, EACH_LEVEL_RATE, level, CustomStyle.styleOfPower), "物理伤害。"));
        components.add(Te.s("灵弹可以", "穿透敌人", CustomStyle.styleOfFist,
                "，对沿途每名敌人各结算一次伤害。"));
        components.add(Te.s("命中的目标获得", "5秒", CustomStyle.styleOfFist, "的", "灵弹标记",
                CustomStyle.styleOfFist, "；"));
        components.add(Te.s("下一次", "重击", CustomStyle.styleOfPower, "会消耗标记，使该次伤害",
                "必定暴击", CustomStyle.styleOfPower, "，基础倍率提高",
                getRateDescription(FistNewSkillBase1_0.MARK_ENHANCE_BASE,
                        FistNewSkillBase1_0.MARK_ENHANCE_PER_LEVEL, level, CustomStyle.styleOfPower), "。"));
        components.add(Te.s("重复命中只刷新标记时间，不叠加。", ChatFormatting.GRAY,
                ChatFormatting.ITALIC));
        components.add(ComponentUtils.getCritDamageInfluenceDescription());
        return components;
    }

    @Override
    protected int getEachLevelExManaCost() {
        return 5;
    }
}
