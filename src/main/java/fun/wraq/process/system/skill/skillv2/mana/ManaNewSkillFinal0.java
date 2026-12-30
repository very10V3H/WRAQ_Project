package fun.wraq.process.system.skill.skillv2.mana;

import fun.wraq.common.fast.Te;
import fun.wraq.common.Compute;
import fun.wraq.process.system.skill.skillv2.SkillFlight;
import fun.wraq.process.system.skill.skillv2.network.SkillVisualS2CPacket;
import fun.wraq.process.system.skill.skillv2.sword.IaijutsuWave;
import fun.wraq.common.registry.MySound;
import fun.wraq.customized.uniform.mana.normal.ManaCurios5;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.system.element.Element;
import fun.wraq.process.system.skill.skillv2.SkillV2AllowReleaseAnyTime;
import fun.wraq.process.system.skill.skillv2.SkillV2InstantCast;
import fun.wraq.process.system.skill.skillv2.SkillV2FinalSkill;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;

public class ManaNewSkillFinal0 extends SkillV2FinalSkill implements SkillV2AllowReleaseAnyTime, SkillV2InstantCast {

    public ManaNewSkillFinal0(Component name, int cooldownTick, int manaCost, int professionType, int skillType, int serial) {
        super(name, cooldownTick, manaCost, professionType, skillType, serial);
    }

    @Override
    protected void releaseOperation(Player player) {
        double rate = ManaNewSkill.modifyDamage(player,
                2.0 + getPlayerSkillLevel(player) * .10) * (1 + getEnhanceRate(player));
        double reach = 15;
        Mob lock = Compute.getDefaultTarget(player, reach);
        // 未锁定生物时也按法球的碰撞形状选落点，忽略高草等只有选取框的植物。
        Vec3 eye = player.getEyePosition();
        Vec3 target = lock != null ? lock.getBoundingBox().getCenter()
                : player.level().clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(reach)),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
        Vec3 side = IaijutsuWave.side(player.getLookAngle());
        double diameter = 10 * (1 + ManaCurios5.getExSkillRangeRate(player));
        for (int i = 0; i < 3; i++) {
            Vec3 origin = player.getEyePosition().add(0, i == 1 ? 2.5 : 1.6, 0).add(side.scale((i - 1) * 1.65));
            SkillFlight.orb(player, origin, target, lock, 10 + i * 5, pos -> {
                MySound.soundToNearPlayer(player.level(), pos, SoundEvents.DRAGON_FIREBALL_EXPLODE);
                new SkillVisualS2CPacket(SkillVisualS2CPacket.Kind.IMPACT, 0, pos, pos, diameter / 2, 11).send(player);
                for (Mob mob : player.level().getEntitiesOfClass(Mob.class, AABB.ofSize(pos, diameter, diameter, diameter))) {
                    if (!mob.isAlive() || !Compute.isWraqMob(mob)) continue;
                    Damage.causeRateApDamageWithElement(player, mob,
                            rate * (1 + ManaCurios5.getExBaseDamageRate(player, mob)), true);
                    ManaNewSkillPassive0.onManaPowerHit(player, mob);
                }
                Element.giveResonanceElement(player);
            });
        }
    }

    @Override
    protected List<Component> getSkillDescription(int level) {
        List<Component> components = new ArrayList<>();
        components.add(Te.s("在头顶凝聚三颗法球，分别于0.5、0.75、1秒后砸向施法时锁定的目标或位置。"));
        components.add(Te.s("命中敌人或地形时爆裂，造成范围魔法伤害。"));
        components.add(Te.s("爆炸会对其范围内的所有目标造成",
                getRateDescription(2.0, 0.10, level, CustomStyle.styleOfMana), "伤害"));
        components.add(Te.s("并额外引爆一层", " 渗", CustomStyle.styleOfMana));
        components.add(Te.s("每触发一次", " 渗", CustomStyle.styleOfMana,
                "，将减少该技能", "0.5s冷却时间", ChatFormatting.AQUA));
        return components;
    }

    @Override
    protected int getEachLevelExManaCost() {
        return 10;
    }
}
