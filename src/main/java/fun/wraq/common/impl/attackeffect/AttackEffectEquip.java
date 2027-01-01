package fun.wraq.common.impl.attackeffect;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** 提供装备攻击特效，以及一次命中可施加的全装备效能。 */
public interface AttackEffectEquip {
    /** 100% 效能下的魔法伤害。 */
    default double attackEffectDamage(Player player, LivingEntity target) {
        return 0;
    }

    /** 普攻额外施加的全装备攻击特效比例。 */
    default double normalAttackEffectBonus() {
        return 0;
    }

    /** 技能命中额外施加的全装备攻击特效比例。 */
    default double skillHitEffectRate() {
        return 0;
    }

    /** 每次命中只调用一次，数值型效果按最终效能缩放。 */
    default void onAttackEffect(Player player, LivingEntity target, double rate) {
    }

    /** 独立的技能命中被动，无需装备提供技能效能的武器。 */
    default boolean triggerableBySkillHit() {
        return false;
    }

    default void onSkillHitEffect(Player player, LivingEntity target, double rate) {
    }
}
