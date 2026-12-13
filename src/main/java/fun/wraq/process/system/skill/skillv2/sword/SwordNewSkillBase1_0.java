package fun.wraq.process.system.skill.skillv2.sword;

import fun.wraq.common.equip.SwordAttribute;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.MySound;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.core.AttackEvent;
import fun.wraq.process.func.DelayOperationWithAnimation;
import fun.wraq.process.system.skill.skillv2.SkillV2;
import fun.wraq.process.system.skill.skillv2.SkillV2AllowInterruptNormalAttack;
import fun.wraq.process.system.skill.skillv2.SkillV2BaseSkill;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;

public class SwordNewSkillBase1_0 extends SkillV2BaseSkill implements SkillV2AllowInterruptNormalAttack {

    public SwordNewSkillBase1_0(Component name, int cooldownTick, int manaCost, int professionType, int skillType, int serial) {
        super(name, cooldownTick, manaCost, professionType, skillType, serial);
    }

    @Override
    protected void releaseOperation(Player player) {
        int skillLevel = SkillV2.getPlayerSkillLevelBySkillV2(player, this);
        Item mainHandItem = player.getMainHandItem().getItem();
        DelayOperationWithAnimation.addToQueue(new DelayOperationWithAnimation(
                DelayOperationWithAnimation.Animation.samurai, 8, 8, player, 1, 0) {
            @Override
            public void trig() {
                if (mainHandItem instanceof SwordAttribute) {
                    SwordNewSkillFinal0.onPlayerNormalAttack(player);
                    MySound.soundToNearPlayer(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK);
                    List<Mob> mobs = AttackEvent.getPlayerNormalAttackRangeMobList(player, 0.5);
                    mobs.forEach(mob -> {
                        AttackEvent.attackToMonster(mob, player, (1.5 + skillLevel * 0.10)
                                * (1 + getEnhanceRate(player)) * (mobs.size() == 1 ? 2 : 1), true, true);
                    });
                }
            }
        });
    }

    @Override
    protected List<Component> getSkillDescription(int level) {
        List<Component> components = new ArrayList<>();
        components.add(Te.s("对前方较大范围敌人造成",
                getRateDescription(1.5, 0.10, level, CustomStyle.styleOfPower), "伤害。"));
        components.add(Te.s("必定暴击", CustomStyle.styleOfPower,
                "且", ComponentUtils.getAttackEffectDescription()));
        components.add(Te.s("若范围内", "仅有一名敌人", ChatFormatting.RED, "则造成",
                getRateDescription(3.0, 0.20, level, CustomStyle.styleOfPower), "伤害。"));
        components.add(Te.s("施法前摇与后摇收益于",
                ComponentUtils.AttributeDescription.getAttackSpeed("")));
        return components;
    }

    @Override
    protected int getEachLevelExManaCost() {
        return 5;
    }
}
