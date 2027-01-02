package fun.wraq.process.system.skill.skillv2.mana;

import fun.wraq.common.util.EntityQueryUtil;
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
        boolean charged = ticks >= SkillCharge.HOLD_TICKS;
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
                var ray = EntityQueryUtil.tracePlayerMobs(player, 1, range, maxDistance);
                Vec3 pickLocation = ray.origin().add(ray.direction().scale(ray.distance()));
                // 腰前细束只表示方向。裂纹使用命中检测的视线、最后一个采样点和判定框全宽。
                Vec3 waist = player.position().add(0, player.getBbHeight() * .52, 0)
                        .add(Vec3.directionFromRotation(0, player.getYRot()).scale(player.getBbWidth() * .55));
                double charge = scale - 1;
                new SkillVisualS2CPacket(SkillVisualS2CPacket.Kind.BEAM, 0, waist, pickLocation,
                        charge, 9 + (int) Math.round(3 * charge)).send(player);
                if (ray.distance() >= 1) {
                    Vec3 last = ray.origin().add(ray.direction().scale(Math.floor(ray.distance())));
                    new SkillVisualS2CPacket(SkillVisualS2CPacket.Kind.FRACTURE, 0, ray.origin(), last,
                            range, 7).send(player);
                }
                Set<Mob> mobs = ray.mobs();
                mobs.forEach(mob -> {
                    Damage.causeRateApDamageWithElement(player, mob,
                            damage * scale * (1 + ManaCurios5.getExBaseDamageRate(player, mob))
                                    * (mobs.size() == 1 ? 2 : 1), true);
                    if (charged) ManaNewSkillPassive0.onManaPowerHit(player, mob);
                    ManaNewSkillPassive0.addCount(player, mob, charged ? 3 : 2);
                });
                Element.giveResonanceElement(player);
            }
        });
    }

    @Override
    protected List<Component> getSkillDescription(int level) {
        List<Component> components = new ArrayList<>();
        components.add(Te.s("点按", CustomStyle.styleOfPower));
        components.add(Te.s("对前方矩形范围的敌人造成",
                getRateDescription(1.5, 0.10, level, CustomStyle.styleOfMana), "伤害"));
        components.add(Te.s("并额外施加2层", " 渗", CustomStyle.styleOfMana));
        components.add(Te.s("若范围内仅有一名敌人，则造成",
                getRateDescription(3.0, 0.20, level, CustomStyle.styleOfMana), "伤害"));
        components.add(SkillCharge.baseCooldownLine(getBaseCooldownTicks(0)));
        components.add(Te.s("蓄力", CustomStyle.styleOfPower));
        components.add(Te.s("0.25 - 1.5s", CustomStyle.styleOfMoon, "：松开时释放贯穿光束。"));
        components.add(Te.s("伤害、距离、范围和法力消耗", "至多提升100%", CustomStyle.styleOfPower));
        components.add(Te.s("命中时额外引爆1层", " 渗", CustomStyle.styleOfMana,
                "，随后施加3层", " 渗", CustomStyle.styleOfMana));
        components.add(SkillCharge.baseCooldownLine(getBaseCooldownTicks(SkillCharge.HOLD_TICKS)));
        return components;
    }

    @Override
    protected int getEachLevelExManaCost() {
        return 5;
    }
}
