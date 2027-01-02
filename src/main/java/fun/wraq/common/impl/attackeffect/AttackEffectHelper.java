package fun.wraq.common.impl.attackeffect;

import fun.wraq.process.func.damage.Damage;
import fun.wraq.series.gems.CastleGem;
import fun.wraq.process.func.item.InventoryOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** 同一次命中先汇总效能，再结算全部装备，避免额外扣蓝、消耗充能或递归。 */
public final class AttackEffectHelper {
    private enum Hit { NORMAL, SKILL_ARROW, SKILL, FIXED }
    private static final ThreadLocal<Boolean> TRIGGERING = ThreadLocal.withInitial(() -> false);

    private AttackEffectHelper() {
    }

    // 技能箭仍按普攻结算装备特效，精通按技能命中计一次。
    public static void triggerArrow(Player player, Mob target, boolean skillShot) {
        trigger(player, target, skillShot ? Hit.SKILL_ARROW : Hit.NORMAL, 1);
    }

    public static void triggerNormalAttack(Player player, LivingEntity target) {
        triggerNormalAttack(player, target, 1.0);
    }

    public static void triggerNormalAttack(Player player, LivingEntity target, double rate) {
        trigger(player, target, Hit.NORMAL, rate);
    }

    /** 固定效能的溅射等派生攻击不再获得普攻加成。 */
    public static void triggerFixed(Player player, LivingEntity target, double rate) {
        if (rate > 0) trigger(player, target, Hit.FIXED, rate);
    }

    public static void triggerSkillHit(Player player, LivingEntity target) {
        triggerSkillHit(player, target, 0);
    }

    /** intrinsicRate 为技能自身附带的攻击特效效能，未附带时为零。 */
    public static void triggerSkillHit(Player player, LivingEntity target, double intrinsicRate) {
        trigger(player, target, Hit.SKILL, intrinsicRate);
    }

    private static void trigger(Player player, LivingEntity target, Hit hit, double baseRate) {
        if (player == null || target == null || player.level().isClientSide || TRIGGERING.get()) return;
        if ((hit == Hit.NORMAL || hit == Hit.SKILL_ARROW) && baseRate > 0 && target instanceof Mob mob) {
            fun.wraq.series.instance.series.moon.Equip.MoonSword.onNormalHit(player, mob);
        }
        List<EquippedEffect> effects = getAttackEffects(player);
        TRIGGERING.set(true);
        try {
            if (hit != Hit.FIXED && target instanceof Mob mob) {
                fun.wraq.process.system.mastery.MasteryCombat.onHit(player, mob, hit == Hit.SKILL || hit == Hit.SKILL_ARROW);
            }
            if (effects.isEmpty() || (hit == Hit.NORMAL && baseRate <= 0)) return;
            double rate = baseRate;
            for (EquippedEffect entry : effects) {
                if (hit == Hit.NORMAL || hit == Hit.SKILL_ARROW) rate += baseRate * entry.effect().normalAttackEffectBonus();
                if (hit == Hit.SKILL) rate += entry.effect().skillHitEffectRate();
            }
            double damage = 0;
            if (rate > 0) {
                // 先读取所有依赖当前法力值等状态的伤害，再执行资源消耗。
                for (EquippedEffect entry : effects) {
                    damage += entry.effect().attackEffectDamage(player, target) * entry.multiplier();
                }
                for (EquippedEffect entry : effects) {
                    entry.effect().onAttackEffect(player, target, rate * entry.multiplier());
                }
            }
            if (hit == Hit.SKILL) {
                for (EquippedEffect entry : effects) {
                    if (entry.effect().triggerableBySkillHit()) entry.effect().onSkillHitEffect(player, target, 1.0);
                }
            }
            causeAttackEffectDamage(player, target, fun.wraq.series.gems.EquipmentAmplifier.passive(player, damage) * rate);
        } finally {
            TRIGGERING.remove();
        }
    }

    public static boolean hasAttackEffect(Player player) {
        return !getAttackEffects(player).isEmpty();
    }

    private record EquippedEffect(AttackEffectEquip effect, double multiplier) {}

    private static List<EquippedEffect> getAttackEffects(Player player) {
        List<EquippedEffect> effects = new ArrayList<>();
        if (player == null) {
            return effects;
        }
        for (ItemStack stack : InventoryOperation.getDistinctAllEquipSlotItems(player)) {
            if (!stack.isEmpty() && stack.getItem() instanceof AttackEffectEquip attackEffectEquip) {
                effects.add(new EquippedEffect(attackEffectEquip, CastleGem.attackEffect(stack, 1)));
            }
        }
        return effects;
    }

    /**
     * 结算攻击特效的数值型额外伤害。
     * 按文档“附带 100 魔法伤害”的口径，使用
     * {@link Damage#causeManaDamageToMonster_ApDamage_Direct(Player, Mob, double, boolean)}，
     * 吃目标魔抗、法穿与玩家的魔法伤害提升，但不触发 OnHitEffectEquip / AttackEvent，
     * 因此不会递归触发普通攻击或攻击特效。
     */
    private static void causeAttackEffectDamage(Player player, LivingEntity target, double damage) {
        if (damage <= 0 || !(target instanceof Mob mob) || mob.isDeadOrDying()) {
            return;
        }
        Damage.causeManaDamageToMonster_ApDamage_Direct(player, mob, damage, true);
    }
}
