package fun.wraq.process.system.skill.skillv2.sword;

import fun.wraq.common.equip.SwordAttribute;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.registry.MySound;
import fun.wraq.common.util.ClientUtils;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SwordNewSkillBase1_0 extends SkillV2BaseSkill implements SkillV2AllowInterruptNormalAttack, SkillCharge.Chargeable {

    private static final int FULL_SLASH_TICKS = 15;
    private static final int MAX_HOLD_TICKS = 30;
    private static final int CHARGED_COOLDOWN = Tick.s(6);
    private static final double BASE_DAMAGE = 1.5;
    private static final double DAMAGE_PER_LEVEL = 0.10;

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
    protected int getBaseCooldownTicks(int heldTicks) {
        return heldTicks >= SkillCharge.HOLD_TICKS ? CHARGED_COOLDOWN : super.getBaseCooldownTicks(heldTicks);
    }

    @Override
    protected Component getBaseCooldownDescription() {
        return Te.s(" 冷却时间:", getBaseCooldownTicks(0) / Tick.s(1) + "s/"
                + CHARGED_COOLDOWN / Tick.s(1) + "s", ChatFormatting.AQUA);
    }

    @Override
    public void releaseCharged(Player player, int heldTicks) {
        int ticks = Math.min(MAX_HOLD_TICKS, heldTicks);
        int skillLevel = SkillV2.getPlayerSkillLevelBySkillV2(player, this);
        boolean charged = ticks >= SkillCharge.HOLD_TICKS;
        DelayOperationWithAnimation.addToQueue(new DelayOperationWithAnimation(
                charged ? "iaijutsu_draw" : DelayOperationWithAnimation.Animation.samurai,
                charged ? 0 : 8, charged ? 5 : 8, player, 1, 0) {
            @Override
            public void trig() {
                if (!player.isAlive() || !accepts(player.getMainHandItem())) return;
                SwordNewSkillFinal0.onPlayerNormalAttack(player);
                MySound.soundToNearPlayer(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK);
                int chargeTicks = Math.max(0, Math.min(ticks, FULL_SLASH_TICKS) - SkillCharge.HOLD_TICKS);
                double scale = 1 + chargeTicks / (double) (FULL_SLASH_TICKS - SkillCharge.HOLD_TICKS);
                double baseDamage = BASE_DAMAGE + skillLevel * DAMAGE_PER_LEVEL;
                double enhance = 1 + getEnhanceRate(player);
                List<Mob> mobs = AttackEvent.getPlayerNormalAttackRangeMobList(player, 0.5, scale);
                if (charged) {
                    double reach = (1 + AttackCurios3.getAttackRangeEnhanceRate(player)) * scale;
                    double distance = (4 + PlayerAttributes.attackRangeUp(player)) * reach * 1.5;
                    IaijutsuWave.launch(player, ticks, distance, 0.625 * reach, baseDamage, enhance);
                }
                double rate = baseDamage * enhance * scale;
                mobs.forEach(m -> AttackEvent.attackToMonster(m, player, rate, true, true));
            }
        });
    }

    @Override
    protected List<Component> getSkillDescription(int level) {
        List<Component> components = new ArrayList<>();
        components.add(Te.s("点按", CustomStyle.styleOfPower));
        components.add(Te.s("对前方较大范围敌人造成",
                getRateDescription(BASE_DAMAGE, DAMAGE_PER_LEVEL, level, CustomStyle.styleOfPower), "伤害。"));
        components.add(Te.s("必定暴击", CustomStyle.styleOfPower,
                "且", ComponentUtils.getAttackEffectDescription()));
        components.add(SkillCharge.baseCooldownLine(getBaseCooldownTicks(0)));
        components.add(Te.s("蓄力", CustomStyle.styleOfPower));
        components.add(Te.s("0.25 - 0.75s", CustomStyle.styleOfMoon, "：基于蓄力时长"));
        components.add(Te.s("至多使范围提升100%", CustomStyle.styleOfPower));
        components.add(Te.s("伤害提升至",
                getRateDescription(BASE_DAMAGE * 2, DAMAGE_PER_LEVEL * 2, level, CustomStyle.styleOfPower)));
        components.add(Te.s("在蓄力达0.75s时达到最大值。"));
        components.add(SkillCharge.baseCooldownLine(CHARGED_COOLDOWN));
        if (ClientUtils.CoolDownC > 0) {
            double reduction = PlayerAttributes.cooldownReductionFromHaste(ClientUtils.CoolDownC);
            int adjustedTicks = (int) (CHARGED_COOLDOWN * (1 - reduction));
            components.add(Te.s("计入技能急速后 ", String.format(Locale.ROOT, "%.2fs",
                    adjustedTicks / (double) Tick.s(1)), ChatFormatting.AQUA));
        }
        components.add(Te.s("0.75 - 1.5s", CustomStyle.styleOfMoon, "：额外释放一道",
                "剑气", CustomStyle.styleOfPower));
        components.add(Te.s("对沿途所有敌人造成至多",
                getRateDescription(BASE_DAMAGE * 2, DAMAGE_PER_LEVEL * 2, level, CustomStyle.styleOfPower), "物理伤害。"));
        components.add(Te.s("基于蓄力时长，提升剑气伤害、宽度、射程。"));
        components.add(Te.s("蓄力时移速降至40%，翻滚或换武器取消。"));
        components.add(Te.s("施法前摇与后摇收益于",
                ComponentUtils.AttributeDescription.getAttackSpeed("")));
        return components;
    }

    @Override
    protected int getEachLevelExManaCost() {
        return 5;
    }
}
