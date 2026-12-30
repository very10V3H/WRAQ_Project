package fun.wraq.process.system.skill.skillv2.fist;

import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.registry.MySound;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.core.AttackEvent;
import fun.wraq.process.func.DelayOperationWithAnimation;
import fun.wraq.process.system.skill.skillv2.SkillV2BaseSkill;
import fun.wraq.process.system.skill.skillv2.SkillCharge;
import fun.wraq.projectiles.fist.SpiritBullet;
import net.minecraft.world.item.ItemStack;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * AI-Generated, 2026-12-12
 * 拳术 1 技能「重击」：用近战普通攻击的判定范围（{@link AttackEvent#getPlayerNormalAttackRangeMobList}
 * 的射线/范围列表，{@code exDistanceRate = 0.5} 时约 6 格）选出**最近的一名**敌人，
 * 走 {@link AttackEvent#attackToMonster} 的普通攻击管道（因此会附带攻击特效）。
 * <p>
 * 命中后：若目标带有「灵弹标记」，本次伤害必定暴击、基础倍率提高 {@code 20% + 1% * 技能等级}，
 * 并消耗标记；叠加 1 层「缠斗」；轻击退 0.35 格。
 * <p>
 * 使用 {@link SkillV2BaseSkill} 的默认释放条件：只要还有技能/普攻动画在施放（含自身）就不施放、不结算、不入队。
 */
public class FistNewSkillBase1_0 extends SkillV2BaseSkill implements SkillCharge.Chargeable {
    private static final int BULLET_THRESHOLD = 15;
    private static final int MAX_CHARGE = 30;

    /** 攻击判定范围的额外距离倍率：近战普攻基础约 4 格 * 1.5 ≈ 6 格（与剑术「居合」一致） */
    public static final double RANGE_EX_DISTANCE_RATE = 0.5;
    /** 基础倍率（最终为 1.5 + 0.10 * 技能等级） */
    public static final double BASE_RATE = 1.5;
    /** 每级技能等级增加的倍率 */
    public static final double EACH_LEVEL_RATE = 0.10;
    /** 消耗灵弹标记提升的基础倍率 */
    public static final double MARK_ENHANCE_BASE = 0.20;
    /** 每级技能等级增加的标记增伤 */
    public static final double MARK_ENHANCE_PER_LEVEL = 0.01;

    public FistNewSkillBase1_0(Component name, int cooldownTick, int manaCost, int professionType, int skillType, int serial) {
        super(name, cooldownTick, manaCost, professionType, skillType, serial);
    }

    @Override
    protected int getBaseCooldownTicks(int heldTicks) {
        return heldTicks >= SkillCharge.HOLD_TICKS ? Tick.s(3) : super.getBaseCooldownTicks(heldTicks);
    }

    @Override
    protected void releaseOperation(Player player) {
        releaseCharged(player, 0);
    }

    @Override
    public boolean accepts(ItemStack stack) {
        // 沿用原重击的职业判定，允许空手。
        return true;
    }

    @Override
    public void releaseCharged(Player player, int heldTicks) {
        int ticks = Math.min(MAX_CHARGE, heldTicks);
        boolean charged = ticks >= SkillCharge.HOLD_TICKS;
        DelayOperationWithAnimation.addToQueue(new DelayOperationWithAnimation(
                charged ? "knuckle_heavy_release" : DelayOperationWithAnimation.Animation.fistNewSkillBase1_0,
                charged ? 4 : 10, charged ? 8 : 14, player, 1, 0) {
            @Override
            public void trig() {
                if (!player.isAlive() || !FistCombat.isFistPlayer(player)) return;
                int level = getPlayerSkillLevel(player);
                double enhance = 1 + getEnhanceRate(player);
                resolveDamage(player, level, enhance, SkillCharge.scale(ticks));
                // 即使没有近战目标，也按出拳方向发射。先消耗旧标记，再由灵弹施加新标记。
                if (ticks > BULLET_THRESHOLD) {
                    double scale = 1 + (ticks - BULLET_THRESHOLD) / (double) (MAX_CHARGE - BULLET_THRESHOLD);
                    double rate = FistNewSkillBase2_0.BASE_RATE + FistNewSkillBase2_0.EACH_LEVEL_RATE * level;
                    SpiritBullet.shootCharged(player, rate * enhance * scale, scale);
                    MySound.soundToNearPlayer(player, SoundEvents.PARROT_IMITATE_EVOKER);
                }
            }
        });
    }

    /**
     * 重击的实际结算：在近战普攻判定范围内选出**最近的一名**敌人，走普通攻击管道结算
     * （{@code mainAttack = true}，会触发攻击特效）。只由动画 {@code trig()} 调用。
     */
    private void resolveDamage(Player player, int skillLevel, double enhance, double scale) {
        MySound.soundToNearPlayer(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK);
        List<Mob> mobs = AttackEvent.getPlayerNormalAttackRangeMobList(player, RANGE_EX_DISTANCE_RATE, scale);
        Mob nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (Mob mob : mobs) {
            double distance = mob.distanceToSqr(player);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = mob;
            }
        }
        if (nearest == null) {
            return;
        }
        double rate = (BASE_RATE + EACH_LEVEL_RATE * skillLevel) * enhance * scale;
        boolean marked = FistCombat.hasMark(nearest);
        if (marked) {
            // 灵弹标记：必定暴击 + 基础倍率提高 20% + 1% * 技能等级，仍然消耗标记
            rate *= 1 + MARK_ENHANCE_BASE + MARK_ENHANCE_PER_LEVEL * skillLevel;
            FistCombat.consumeMark(nearest);
        }
        boolean crit = marked || AttackEvent.judgeCrit(player, nearest, false);
        AttackEvent.attackToMonster(nearest, player, rate, true, crit);
        // 叠被动 + 轻击退（不打断贴脸）
        FistCombat.onNormalAttackHit(player, nearest);
        FistCombat.knockBack(player, nearest, 0.35);
    }

    @Override
    protected List<Component> getSkillDescription(int level) {
        List<Component> components = new ArrayList<>();
        components.add(Te.s("点按", CustomStyle.styleOfPower));
        components.add(Te.s("对前方较大范围内最近的一名敌人造成",
                getRateDescription(BASE_RATE, EACH_LEVEL_RATE, level, CustomStyle.styleOfPower), "伤害。"));
        components.add(Te.s("附带", ComponentUtils.getAttackEffectDescription(), "。"));
        components.add(SkillCharge.baseCooldownLine(getBaseCooldownTicks(0)));
        components.add(Te.s("蓄力", CustomStyle.styleOfPower));
        components.add(Te.s("0.25 - 1.5s", CustomStyle.styleOfMoon, "：重击伤害、距离和判定宽度",
                "至多提升100%", CustomStyle.styleOfPower));
        components.add(SkillCharge.baseCooldownLine(getBaseCooldownTicks(SkillCharge.HOLD_TICKS)));
        components.add(Te.s("0.75 - 1.5s", CustomStyle.styleOfMoon, "：超过0.75s额外发射一枚可穿透的",
                "灵弹", CustomStyle.styleOfPower, "。"));
        components.add(Te.s("灵弹基础伤害为", getRateDescription(FistNewSkillBase2_0.BASE_RATE,
                FistNewSkillBase2_0.EACH_LEVEL_RATE, level, CustomStyle.styleOfPower), "，命中施加5秒灵弹标记。"));
        components.add(Te.s("继续蓄力，灵弹伤害、射程和判定宽度", "至多提升100%", CustomStyle.styleOfPower));
        components.add(Te.s("若目标带有", "灵弹标记", CustomStyle.styleOfFist, "，本次伤害",
                "必定暴击", CustomStyle.styleOfPower, "，基础倍率提高",
                getRateDescription(MARK_ENHANCE_BASE, MARK_ENHANCE_PER_LEVEL, level, CustomStyle.styleOfPower),
                "，并消耗标记。"));
        components.add(Te.s("命中时叠加", "1层", CustomStyle.styleOfFist, "缠斗", CustomStyle.styleOfFist, "。"));
        components.add(ComponentUtils.getCritDamageInfluenceDescription());
        return components;
    }

    @Override
    protected int getEachLevelExManaCost() {
        // 重击是零耗蓝的节拍器技能
        return 0;
    }
}
