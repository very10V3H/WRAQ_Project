package fun.wraq.common.impl.attackeffect;

import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.func.item.InventoryOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * AI-Generated, 2026-12-05
 * 攻击特效统一入口（框架层，物品只需实现 {@link AttackEffectEquip}）。
 *
 * <p>职责：
 * <ul>
 *   <li>遍历玩家所有已装备槽（四甲 + 副手 + 八槽新增 3 槽 + 主手，由
 *       {@link InventoryOperation#getDistinctAllEquipSlotItems(Player)} 提供），而非只看主手；</li>
 *   <li>汇总所有物品的 {@link AttackEffectEquip#attackEffectDamage} 后乘效能 rate，
 *       通过 {@link Damage#causeDirectDamageToMob(Player, net.minecraft.world.entity.Entity, double)}
 *       作为一次独立的“直接伤害”结算；</li>
 *   <li>逐个调用 {@link AttackEffectEquip#onAttackEffect} 处理回复生命值、降低冷却等非数值效果；</li>
 *   <li>技能命中只触发声明了 {@link AttackEffectEquip#triggerableBySkillHit()} 的非数值效果。</li>
 * </ul>
 *
 * <p>防递归：{@link Damage#causeDirectDamageToMob} 不会调用 OnHitEffectEquip 或本 helper，
 * 因此数值型额外伤害不会再次触发普通攻击/攻击特效；此外本类另设线程内的重入开关，
 * 防止物品在自身效果里误调用 trigger 方法造成无限递归。
 *
 * <p>效能：暂不新增玩家全局“攻击特效倍率”属性，效能只由每次调用的 rate 参数决定，
 * 默认 {@link #triggerNormalAttack(Player, LivingEntity)} 为 1.0。
 */
public final class AttackEffectHelper {

    /** 普攻命中的默认效能 */
    private static final double DEFAULT_RATE = 1.0;

    /** 线程内重入开关，防止攻击特效内部再次触发攻击特效造成递归 */
    private static final ThreadLocal<Boolean> TRIGGERING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private AttackEffectHelper() {
    }

    /**
     * 普通攻击命中目标：以 1.0 效能触发全部已装备物品的攻击特效。
     */
    public static void triggerNormalAttack(Player player, LivingEntity target) {
        if (player == null || target == null || player.level().isClientSide) {
            return;
        }
        if (Boolean.TRUE.equals(TRIGGERING.get())) {
            return;
        }
        List<AttackEffectEquip> effects = getAttackEffects(player);
        if (effects.isEmpty()) {
            return;
        }
        TRIGGERING.set(Boolean.TRUE);
        try {
            double damage = 0;
            for (AttackEffectEquip effect : effects) {
                double rate = effect.normalAttackEffectRate();
                if (rate <= 0) {
                    continue;
                }
                damage += effect.attackEffectDamage(player, target) * rate;
                effect.onAttackEffect(player, target, rate);
            }
            causeAttackEffectDamage(player, target, damage);
        } finally {
            TRIGGERING.set(Boolean.FALSE);
        }
    }

    /**
     * 普通攻击命中目标：以指定效能触发全部已装备物品的攻击特效。
     * 数值型伤害会乘以 rate；非数值效果把 rate 原样传给物品。
     *
     * @param rate 本次效能百分比（如 0.25 表示 25% 效能），小于等于 0 时直接忽略
     */
    public static void triggerNormalAttack(Player player, LivingEntity target, double rate) {
        if (player == null || target == null || player.level().isClientSide || rate <= 0) {
            return;
        }
        if (Boolean.TRUE.equals(TRIGGERING.get())) {
            return;
        }
        List<AttackEffectEquip> effects = getAttackEffects(player);
        if (effects.isEmpty()) {
            return;
        }
        TRIGGERING.set(Boolean.TRUE);
        try {
            // 1. 汇总数值型额外伤害（基础值），再按本次强制效能缩放
            double damage = 0;
            for (AttackEffectEquip effect : effects) {
                damage += effect.attackEffectDamage(player, target);
            }
            damage *= rate;

            // 2. 非数值效果（回复生命值、降低冷却时间等）
            for (AttackEffectEquip effect : effects) {
                effect.onAttackEffect(player, target, rate);
            }

            // 3. 数值型额外伤害：一次独立的额外伤害结算
            causeAttackEffectDamage(player, target, damage);
        } finally {
            TRIGGERING.set(Boolean.FALSE);
        }
    }

    /**
     * 技能命中目标：以 1.0 效能触发所有声明了
     * {@link AttackEffectEquip#triggerableBySkillHit()} 的非数值效果。
     */
    public static void triggerSkillHit(Player player, LivingEntity target) {
        triggerSkillHit(player, target, DEFAULT_RATE);
    }

    /**
     * 技能命中目标：只触发声明了 {@link AttackEffectEquip#triggerableBySkillHit()} 的非数值效果。
     * 数值型额外伤害不在此结算（物品若需要，可覆盖
     * {@link AttackEffectEquip#onSkillHitEffect} 自行结算）。
     *
     * @param rate 本次效能百分比，小于等于 0 时直接忽略
     */
    public static void triggerSkillHit(Player player, LivingEntity target, double rate) {
        if (player == null || target == null || player.level().isClientSide || rate <= 0) {
            return;
        }
        if (Boolean.TRUE.equals(TRIGGERING.get())) {
            return;
        }
        List<AttackEffectEquip> effects = getAttackEffects(player);
        if (effects.isEmpty()) {
            return;
        }
        TRIGGERING.set(Boolean.TRUE);
        try {
            double damage = 0;
            for (AttackEffectEquip effect : effects) {
                if (!effect.triggerableBySkillHit()) {
                    continue;
                }
                damage += effect.attackEffectDamage(player, target) * effect.skillHitEffectRate() * rate;
                effect.onSkillHitEffect(player, target, rate);
            }
            causeAttackEffectDamage(player, target, damage);
        } finally {
            TRIGGERING.set(Boolean.FALSE);
        }
    }

    /**
     * 查询玩家已装备物品中是否存在攻击特效，供 tooltip/调试使用。
     */
    public static boolean hasAttackEffect(Player player) {
        return !getAttackEffects(player).isEmpty();
    }

    /**
     * 获取玩家所有已装备槽中实现了 {@link AttackEffectEquip} 的物品效果实例。
     * 使用 {@link InventoryOperation#getDistinctAllEquipSlotItems(Player)}，
     * 同一实现类只保留一个（与八槽装备“同类至多一件”的规则一致）。
     */
    public static List<AttackEffectEquip> getAttackEffects(Player player) {
        List<AttackEffectEquip> effects = new ArrayList<>();
        if (player == null) {
            return effects;
        }
        for (ItemStack stack : InventoryOperation.getDistinctAllEquipSlotItems(player)) {
            if (!stack.isEmpty() && stack.getItem() instanceof AttackEffectEquip attackEffectEquip) {
                effects.add(attackEffectEquip);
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
