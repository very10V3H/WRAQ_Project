package fun.wraq.process.system.skill.skillv2.sword;

import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.util.StringUtils;
import fun.wraq.common.util.struct.Shield;
import fun.wraq.process.func.DelayOperationWithAnimation;
import fun.wraq.process.func.StableAttributesModifier;
import fun.wraq.process.system.skill.skillv2.SkillV2AllowInterruptNormalAttack;
import fun.wraq.process.system.skill.skillv2.SkillV2BaseSkill;
import fun.wraq.render.hud.SwiftData;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public class SwordNewSkillBase2_0 extends SkillV2BaseSkill implements SkillV2AllowInterruptNormalAttack {
    private static final double RANGED_BLOCK_SWIFT_RESTORE = 0.33;
    private static final Map<Player, Double> counters = new WeakHashMap<>();

    public SwordNewSkillBase2_0(Component name, int cooldownTick, int manaCost, int professionType, int skillType, int serial) {
        super(name, cooldownTick, manaCost, professionType, skillType, serial);
    }

    private static final class Guard extends DelayOperationWithAnimation {
        final int until, level, cooldown;
        final SwordNewSkillBase2_0 skill;
        Guard(Player player, SwordNewSkillBase2_0 skill, int until) {
            super("sword_guard", until, until, player);
            this.until = until;
            this.skill = skill;
            level = getPlayerSkillLevelBySkillV2(player, skill);
            cooldown = playerSkillV2AllowReleaseTickMap.get(player.getName().getString()).get(skill) - Tick.get();
        }
        @Override public void trig() {}
    }

    @Override
    protected void releaseOperation(Player player) {
        DelayOperationWithAnimation.addToQueue(new Guard(player, this, Tick.get() + 15));
    }

    public static boolean block(Player player, Vec3 incoming, boolean ranged) {
        if (!(DelayOperationWithAnimation.playerCurrentOperationMap.get(player.getName().getString()) instanceof Guard g)
                || Tick.get() >= g.until || !player.isAlive()
                || player.getLookAngle().multiply(1, 0, 1).dot(incoming) <= 0) return false;
        player.level().playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1, 1);
        if (ranged) {
            DelayOperationWithAnimation.remove(player);
            DelayOperationWithAnimation.animationList.remove(g);
            DelayOperationWithAnimation.sendAnimation(player, DelayOperationWithAnimation.ANIMATION_NONE, 0, 1);
            StableAttributesModifier.addM(player, StableAttributesModifier.playerMovementSpeedModifier,
                    "swordGuard", .20 + .01 * g.level, Tick.get() + 40, g.skill.getTexture1Url());
            counters.put(player, 2 + .2 * g.level);
            decreaseSkillCooldownTick(player, g.skill, g.cooldown * 3 / 4);
            SwiftData.changePlayerSwift(player, player.getPersistentData().getDouble(StringUtils.MaxSwift)
                    * RANGED_BLOCK_SWIFT_RESTORE);
            SwordNewSkillBase3_0.refreshCooldown(player);
        } else {
            Shield.providePlayerShield(player, 100, player.getMaxHealth() * (.05 + .005 * g.level));
        }
        return true;
    }

    public static boolean blockMob(Player player, Mob mob) {
        if (mob == null) return false;
        Vec3 offset = mob.position().subtract(player.position());
        // 没有投射物实体的脚本伤害，按攻击者是否在近战距离内区分。
        return block(player, offset, offset.horizontalDistanceSqr() > 16);
    }

    public static double takeCounter(Player player) {
        Double bonus = counters.remove(player);
        return bonus == null ? 0 : bonus;
    }

    @Override
    protected List<Component> getSkillDescription(int level) {
        return List.of(Te.s("举剑格挡正面攻击，持续0.75秒。"),
                Te.s("格挡远程攻击：立即收剑，冷却时间缩减75%，获得2秒",
                        getRateDescription(.2, .01, level, CustomStyle.styleOfFlexible), "移动速度加成。"),
                Te.s("立即回复", Math.round(RANGED_BLOCK_SWIFT_RESTORE * 100) + "%最大敏捷值",
                        CustomStyle.styleOfFlexible, "，并", "刷新踏前斩", ChatFormatting.AQUA, "。"),
                Te.s("下一次普攻基础倍率提升", getRateDescription(2, .2, level, CustomStyle.styleOfPower), "。"),
                Te.s("每格挡一次近战攻击，获得相当于",
                        getRateDescription(.05, .005, level, CustomStyle.styleOfLife), "最大生命值的护盾，持续5秒，可叠加。"));
    }

    @Override protected int getEachLevelExManaCost() { return 8; }
}
