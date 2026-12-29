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
import net.minecraft.world.item.ItemStack;
import fun.wraq.process.system.skill.skillv2.SkillCharge;
import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.customized.uniform.attack.normal.AttackCurios3;
import fun.wraq.common.Compute;

import java.util.ArrayList;
import java.util.List;

public class SwordNewSkillBase1_0 extends SkillV2BaseSkill implements SkillV2AllowInterruptNormalAttack, SkillCharge.Chargeable {

    public SwordNewSkillBase1_0(Component name, int cooldownTick, int manaCost, int professionType, int skillType, int serial) {
        super(name, cooldownTick, manaCost, professionType, skillType, serial);
    }

    @Override
    public boolean accepts(ItemStack stack) {
        return stack.getItem() instanceof SwordAttribute;
    }

    @Override
    protected void releaseOperation(Player player) {
        releaseCharged(player, 0);
    }

    @Override
    public void releaseCharged(Player player, int heldTicks) {
        int ticks = Math.min(30, heldTicks);
        int skillLevel = SkillV2.getPlayerSkillLevelBySkillV2(player, this);
        boolean charged = ticks >= 5;
        DelayOperationWithAnimation.addToQueue(new DelayOperationWithAnimation(
                charged ? "iaijutsu_draw" : DelayOperationWithAnimation.Animation.samurai,
                charged ? 0 : 8, charged ? 5 : 8, player, 1, 0) {
            @Override
            public void trig() {
                if (!player.isAlive() || !accepts(player.getMainHandItem())) return;
                SwordNewSkillFinal0.onPlayerNormalAttack(player);
                MySound.soundToNearPlayer(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK);
                double scale = 1 + Math.max(0, ticks - 5) / 10.0;
                scale = Math.min(2, scale);
                double enhance = 1 + getEnhanceRate(player);
                List<Mob> mobs;
                if (charged) {
                    double reach = (1 + AttackCurios3.getAttackRangeEnhanceRate(player)) * scale;
                    double radius = 1.25 * reach;
                    double distance = (4 + PlayerAttributes.attackRangeUp(player)) * reach * 1.5;
                    // 射线工具用 AABB.ofSize，接收完整边长，圆环与判定共用半径。
                    mobs = Compute.getPlayerRayMobList(player, 0.25, 2 * radius, distance).stream()
                            .filter(m -> m.isAlive() && Compute.isWraqMob(m)).toList();
                    IaijutsuWave.launch(player, ticks, distance, radius, enhance);
                } else {
                    mobs = AttackEvent.getPlayerNormalAttackRangeMobList(player, 0.5);
                }
                double rate = (1.5 + skillLevel * 0.10) * enhance * scale * (mobs.size() == 1 ? 2 : 1);
                mobs.forEach(m -> AttackEvent.attackToMonster(m, player, rate, true, true));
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
        components.add(Te.s("按住蓄力，松开拔刀。蓄力时移速降至40%，翻滚或换武器取消。"));
        components.add(Te.s("0.25～0.75秒", CustomStyle.styleOfPower, "：伤害、距离与半径线性提升至2倍。"));
        components.add(Te.s("0.75～1.5秒", CustomStyle.styleOfPower, "：额外发射穿透剑气，宽4～10格，射程16～28格。"));
        components.add(Te.s("剑气独立造成", "100%～175%物理攻击", CustomStyle.styleOfPower, "的伤害，每个目标一次。"));
        components.add(Te.s("施法前摇与后摇收益于",
                ComponentUtils.AttributeDescription.getAttackSpeed("")));
        return components;
    }

    @Override
    protected int getEachLevelExManaCost() {
        return 5;
    }
}
