package fun.wraq.common.impl.attackeffect;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * AI-Generated, 2026-12-05
 * 攻击特效接口：物品实现本接口后，由 {@link AttackEffectHelper} 在命中目标时统一触发。
 *
 * <p>攻击特效分为两类：
 * <ul>
 *   <li>{@link #attackEffectDamage(Player, LivingEntity)}：数值型额外伤害，会按本次效能 rate 缩放；</li>
 *   <li>{@link #onAttackEffect(Player, LivingEntity, double)}：非数值效果（回复生命值、降低冷却时间等），
 *       rate 为本次施加的效能百分比（如 0.25 / 1.0）。</li>
 * </ul>
 *
 * <p>触发规则：
 * <ul>
 *   <li>普通攻击命中：{@link AttackEffectHelper#triggerNormalAttack(Player, LivingEntity)} 默认 1.0 效能，
 *       所有已装备槽中实现本接口的物品都会触发；</li>
 *   <li>“25% 效能”类效果：由物品在自身命中回调中调用
 *       {@link AttackEffectHelper#triggerNormalAttack(Player, LivingEntity, double)}；</li>
 *   <li>技能命中：默认<b>不</b>触发。需要被技能命中触发的物品把 {@link #triggerableBySkillHit()} 覆盖为
 *       true，并按需覆盖 {@link #onSkillHitEffect(Player, LivingEntity, double)}
 *       （默认转发到 {@link #onAttackEffect}）。技能命中入口为
 *       {@link AttackEffectHelper#triggerSkillHit(Player, LivingEntity, double)}。</li>
 * </ul>
 *
 * <p>注意：不要在本接口的实现内部再调用 {@link AttackEffectHelper} 的触发方法，
 * 否则会被 helper 的防递归开关拦截（本次嵌套触发会被丢弃），且容易造成重复结算。
 */
public interface AttackEffectEquip {

    /**
     * 本次攻击特效附加的基础额外伤害（未乘效能 rate）。返回 0 表示该物品没有数值型攻击特效。
     * 最终伤害 = 返回值和 × rate，由 helper 作为一次独立的直接伤害统一结算。
     */
    default double attackEffectDamage(Player player, LivingEntity target) {
        return 0;
    }

    /**
     * 该物品在自身普通攻击命中时的默认攻击特效效能。
     *
     * <p>例如文档写“普攻命中施加 25% 效能的攻击特效”，则实现为 0.25；
     * 未特别声明的物品保持 1.0。外部强制指定效能（如“附带 100% 攻击特效”的溅射）
     * 会覆盖本值。
     */
    default double normalAttackEffectRate() {
        return 1.0;
    }

    /**
     * 该物品被技能命中触发时的攻击特效效能，0 表示技能命中不结算数值型伤害。
     * 仅当 {@link #triggerableBySkillHit()} 为 true 时生效。
     */
    default double skillHitEffectRate() {
        return 0.0;
    }

    /**
     * 非数值型攻击特效（回复生命值、降低冷却时间、施加标记等）。
     *
     * @param rate 本次施加的效能百分比，普通攻击默认取 {@link #normalAttackEffectRate()}
     */
    default void onAttackEffect(Player player, LivingEntity target, double rate) {
    }

    /**
     * 是否允许被技能命中触发（默认 false，即只有普通攻击命中才会触发本攻击特效）。
     * 返回 true 时，技能命中会调用 {@link #onSkillHitEffect}。
     */
    default boolean triggerableBySkillHit() {
        return false;
    }

    /**
     * 技能命中时触发的非数值效果，默认转发到 {@link #onAttackEffect}。
     * 若技能命中也需要结算额外伤害，请在本方法内自行结算，技能入口不会调用
     * {@link #attackEffectDamage}。
     */
    default void onSkillHitEffect(Player player, LivingEntity target, double rate) {
        onAttackEffect(player, target, rate);
    }
}
