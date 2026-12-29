package fun.wraq.process.system.skill.skillv2.mana;

import fun.wraq.common.Compute;
import fun.wraq.common.fast.Te;
import fun.wraq.process.system.skill.skillv2.SkillCharge;
import fun.wraq.process.system.skill.skillv2.network.SkillVisualS2CPacket;
import net.minecraft.world.item.ItemStack;
import fun.wraq.common.registry.MySound;
import fun.wraq.customized.uniform.mana.normal.ManaCurios5;
import fun.wraq.process.func.DelayOperationWithAnimation;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.system.element.Element;
import fun.wraq.process.system.skill.skillv2.SkillV2AllowInterruptNormalAttack;
import fun.wraq.process.system.skill.skillv2.SkillV2BaseSkill;
import fun.wraq.process.system.skill.skillv2.SkillV2ElementEffect;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@SuppressWarnings("deprecation")
public class ManaNewSkillBase1_0 extends SkillV2BaseSkill implements SkillV2ElementEffect, SkillV2AllowInterruptNormalAttack, SkillCharge.Chargeable {

    @Override public boolean accepts(ItemStack stack) { return true; }

    public ManaNewSkillBase1_0(Component name, int cooldownTick, int manaCost, int professionType, int skillType, int serial) {
        super(name, cooldownTick, manaCost, professionType, skillType, serial);
    }

    @Override
    protected void releaseOperation(Player player) {
        releaseCharged(player, 0);
    }

    @Override public double manaScale(int ticks) { return SkillCharge.scale(ticks); }

    @Override
    public void releaseCharged(Player player, int ticks) {
        double scale = SkillCharge.scale(ticks);
        int skillLevel = getPlayerSkillLevelBySkillV2(player, this);
        double damage = ManaNewSkill.modifyDamage(player,
                1.5 + skillLevel * 0.10) * (1 + getEnhanceRate(player));
        DelayOperationWithAnimation.addToQueue(new DelayOperationWithAnimation(
                DelayOperationWithAnimation.Animation.manaNewSkillBase1_0, 8, 8, player, 0, 1
        ) {
            @Override
            public void trig() {
                MySound.soundToNearPlayer(player.level(), player.getEyePosition(), SoundEvents.EVOKER_CAST_SPELL);
                double maxDistance = 20 * scale;
                maxDistance *= (1 + ManaCurios5.getExSkillRangeRate(player));
                double range = 3 * scale;
                range *= (1 + ManaCurios5.getExSkillRangeRate(player));
                Vec3 eyePosition = player.getEyePosition();
                Vec3 lookVec = player.getViewVector(1.0f);
                // 沿视线计算有效距离——只被完整固体方块阻挡，草/树叶/花等非固体方块不阻挡
                double effectiveDistance = maxDistance;
                for (double i = 0.5; i <= maxDistance; i += 0.5) {
                    Vec3 checkPos = eyePosition.add(lookVec.scale(i));
                    if (player.level().getBlockState(net.minecraft.core.BlockPos.containing(checkPos)).isSolid()) {
                        effectiveDistance = i;
                        break;
                    }
                }
                Vec3 pickLocation = eyePosition.add(lookVec.scale(effectiveDistance));
                new SkillVisualS2CPacket(SkillVisualS2CPacket.Kind.BEAM, 0, eyePosition, pickLocation,
                        range / 2, 9).send(player);
                Set<Mob> mobs = Compute.getPlayerRayMobList(player, 1, range, maxDistance);
                mobs.forEach(mob -> {
                    Damage.causeRateApDamageWithElement(player, mob,
                            damage * scale * (1 + ManaCurios5.getExBaseDamageRate(player, mob))
                                    * (mobs.size() == 1 ? 2 : 1), true);
                    ManaNewSkillPassive0.addCount(player, mob, 2);
                });
                Element.giveResonanceElement(player);
            }
        });
    }

    @Override
    protected List<Component> getSkillDescription(int level) {
        List<Component> components = new ArrayList<>();
        components.add(Te.s("对前方矩形范围的敌人造成",
                getRateDescription(1.5, 0.10, level, CustomStyle.styleOfMana), "伤害"));
        components.add(Te.s("并额外施加2层", " 渗", CustomStyle.styleOfMana));
        components.add(Te.s("若范围内仅有一名敌人，则造成",
                getRateDescription(3.0, 0.20, level, CustomStyle.styleOfMana), "伤害"));
        components.add(Te.s("按住蓄力，松开后释放贯穿光束。"));
        components.add(Te.s("0.25～1.5秒内，伤害、距离、范围和法力消耗线性提升至2倍。"));
        return components;
    }

    @Override
    protected int getEachLevelExManaCost() {
        return 5;
    }
}
