package fun.wraq.core;

import fun.wraq.commands.stable.players.DebugCommand;
import fun.wraq.common.Compute;
import fun.wraq.common.attribute.DamageInfluence;
import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.attribute.SameTypeModule;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.attackeffect.AttackEffectHelper;
import fun.wraq.common.impl.onhit.OnCritHitEffectEquip;
import fun.wraq.common.impl.onhit.OnHitEffectCurios;
import fun.wraq.common.impl.onhit.OnHitEffectEquip;
import fun.wraq.common.impl.onhit.OnHitEffectPassiveEquip;
import fun.wraq.common.registry.MySound;
import fun.wraq.common.util.StringUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.core.bow.MyArrow;
import fun.wraq.customized.uniform.attack.normal.AttackCurios1;
import fun.wraq.customized.uniform.attack.normal.AttackCurios3;
import fun.wraq.customized.uniform.attack.normal.AttackCurios4;
import fun.wraq.customized.uniform.attack.normal.AttackCurios6;
import fun.wraq.events.modules.AttackEventModule;
import fun.wraq.events.modules.HurtEventModule;
import fun.wraq.networking.ModNetworking;
import fun.wraq.networking.misc.ParticlePackets.EffectParticle.CritHitParticleS2CPacket;
import fun.wraq.process.func.EnhanceNormalAttackModifier;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.func.effect.SpecialEffectOnPlayer;
import fun.wraq.process.system.element.Element;
import fun.wraq.process.system.mastery.MasteryCombat;
import fun.wraq.process.system.skill.skillv2.sword.SwordNewSkillPassive0;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.comsumable.passive.whetstone.Whetstone;
import fun.wraq.series.comsumable.passive.whetstone.WhetstoneAttack;
import fun.wraq.series.instance.blade.WraqBlade;
import fun.wraq.series.instance.series.castle.CastleSword;
import fun.wraq.series.nether.equip.attack.sword.ManaSword;
import fun.wraq.series.overworld.chapter1.volcano.VolcanoArmor;
import fun.wraq.series.overworld.chapter2.blackForest.HuskSword;
import fun.wraq.series.overworld.chapter2.manaArmor.ObsiMana.ObsiManaArmor;
import fun.wraq.series.overworld.chapter2.sea.Sword.SeaSword;
import fun.wraq.series.overworld.chapter7.BoneImpKnife;
import fun.wraq.series.overworld.extraordinary.equip.KanupusSword;
import fun.wraq.series.overworld.sakura.SakuraMob.SakuraSword;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MinecartItem;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.apache.commons.lang3.RandomUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

@Mod.EventBusSubscriber
public class AttackEvent {
    @SubscribeEvent
    public static void attack(AttackEntityEvent event) {
        if (!event.getEntity().level().isClientSide) {
            event.setCanceled(true);
            Player player = event.getEntity();
            Entity entity = event.getTarget();
            if (entity.getClass() == Villager.class ||
                    entity.getClass() == WanderingTrader.class ||
                    (entity instanceof Animal && !entity.hasCustomName())) {
                event.setCanceled(true);
            }
            CompoundTag data = player.getPersistentData();
            data.putBoolean("ARROW", false);
            if (player.getName().getString().equals("very_H") && player.getItemInHand(InteractionHand.MAIN_HAND).getItem().equals(MinecartItem.byId(765))
                    || player.getName().getString().equals("Dev") && player.getItemInHand(InteractionHand.MAIN_HAND).getItem().equals(MinecartItem.byId(765))
                    || player.isCreative() && player.getItemInHand(InteractionHand.MAIN_HAND).is(Items.STICK)) {
                entity.remove(Entity.RemovalReason.KILLED);
            }
        }
    }

    public static List<Mob> getPlayerNormalAttackRangeMobList(Player player, double exDistanceRate) {
        return getPlayerNormalAttackRangeMobList(player, exDistanceRate, 1);
    }

    public static List<Mob> getPlayerNormalAttackRangeMobList(Player player, double exDistanceRate, double scale) {
        double reach = (1 + AttackCurios3.getAttackRangeEnhanceRate(player)) * scale;
        return Compute.getPlayerRayMobList(player, 0.25, 1.25 * reach,
                        (4 + PlayerAttributes.attackRangeUp(player)) * reach * (1 + exDistanceRate))
                .stream().filter(mob -> {
                    return mob.isAlive() && Compute.isWraqMob(mob);
                }).toList();
    }

    public static List<Mob> getPlayerNormalAttackRangeMobList(Player player) {
        return getPlayerNormalAttackRangeMobList(player, 0);
    }

    public static void module(Player player, double rate) {
        module(player, rate, 1.0);
    }

    /**
     * AI-Generated, 2026-12-12
     * 普通攻击结算：对最近的主目标结算一次伤害（攻击特效按 effectRate 缩放），
     * 范围内其余目标按溅射结算且不触发攻击特效。
     *
     * @param effectRate 攻击特效效能（1.0 = 100%，0.6 = 60%）
     * @return 本次普攻的主目标（最近目标）；范围内没有目标时返回 null
     */
    public static Mob module(Player player, double rate, double effectRate) {
        List<Mob> mobList = new ArrayList<>(getPlayerNormalAttackRangeMobList(player));
        AtomicReference<Mob> nearestMob = new AtomicReference<>();
        AtomicReference<Double> distance = new AtomicReference<>((double) 20);
        mobList.forEach(mob -> {
            if (mob.distanceTo(player) < distance.get()) {
                nearestMob.set(mob);
                distance.set((double) mob.distanceTo(player));
            }
        });
        mobList.removeIf(mob -> mob instanceof Allay || mob instanceof Animal);
        if (nearestMob.get() != null) {
            ItemStack itemStack = player.getMainHandItem();
            rate += WhetstoneAttack.getExAttackRate(player);
            if (itemStack.getItem() instanceof KanupusSword) {
                rate *= 0.5;
            }
            VolcanoArmor.onAttack(player);
            ObsiManaArmor.onAttack(player);
            boolean crit = AttackEvent.judgeCrit(player, nearestMob.get(), false);
            // 精通：普攻叠层 + 强攻（只作用于最近的主目标）
            double masteryAttackRate = MasteryCombat.onNormalAttack(player, nearestMob.get());
            attackToMonster(nearestMob.get(), player, rate *
                    (mobList.size() == 1 ? 1 + SwordNewSkillPassive0.exTargetsDamageRate(player) * 2 : 1)
                    * masteryAttackRate,
                    true, crit, effectRate);
            if (player.getMainHandItem().getItem() instanceof KanupusSword) {
                MyArrow.causeDamage(player, nearestMob.get(), 0.5, true);
            }
            double finalRate = rate;
            mobList.forEach(mob -> {
                if (mob != nearestMob.get()) {
                    AttackEvent.attackToMonster(mob, player,
                            finalRate * Math.min(1, SwordNewSkillPassive0.exTargetsDamageRate(player)),
                            false, crit);
                    if (player.getMainHandItem().getItem() instanceof KanupusSword) {
                        MyArrow.causeDamage(player, mob, 0.5, false);
                    }
                }
            });
            Whetstone.onReleaseNormalAttackAndHit(player);
        }
        return nearestMob.get();
    }

    public static boolean judgeCrit(Player player, Mob mob, boolean critSurely) {
        if (critSurely) {
            return true;
        }
        if (BoneImpKnife.passive(player, mob)) {
            return true;
        }
        if (AttackCurios6.isSurelyCrit(player, mob)) {
            return true;
        }
        return RandomUtils.nextDouble(0, 1) < PlayerAttributes.critRate(player);
    }

    public static void attackToMonsterWithCritRateJudge(Mob mob, Player player, double rate, boolean mainAttack) {
        attackToMonster(mob, player, rate, mainAttack, judgeCrit(player, mob, false), 1.0);
    }

    public static void attackToMonsterWithCritRateJudge(Mob mob, Player player, double rate,
                                                         boolean mainAttack, double effectRate) {
        attackToMonster(mob, player, rate, mainAttack, judgeCrit(player, mob, false), effectRate);
    }

    public static void attackToMonster(Mob mob, Player player, double rate, boolean mainAttack, boolean crit) {
        attackToMonster(mob, player, rate, mainAttack, crit, 1.0);
    }

    /**
     * AI-Generated, 2026-12-12
     * @param effectRate 本次命中触发攻击特效的效能（0.6 表示 60% 效能，见 AttackEffectHelper#triggerNormalAttack）
     */
    private static void attackToMonster(Mob mob, Player player, double rate, boolean mainAttack, boolean crit,
                                       double effectRate) {
        if (!Compute.isWraqMob(mob)) {
            return;
        }
        if (SpecialEffectOnPlayer.inBlind(player)) {
            Compute.summonValue(player, mob,
                    Te.s("未命中", CustomStyle.styleOfEnd), 0);
            return;
        }
        Item equip = player.getMainHandItem().getItem();
        CompoundTag data = player.getPersistentData();
        Utils.PlayerFireWorkFightCoolDown.put(player, Tick.get() + 200);

        double defence = MobAttributes.defence(mob);

        if (mainAttack) {
            rate += DamageInfluence.getPlayerNormalAttackBaseDamageEnhance(player, 0);
            rate += AttackCurios4.getAttackDamageRate(player, mob);
        }

        double baseDamage = PlayerAttributes.attackDamage(player) * rate;
        double defencePenetration = PlayerAttributes.defencePenetration(player);
        double defencePenetration0 = PlayerAttributes.defencePenetration0(player);

        double critDamage = PlayerAttributes.critDamage(player);

        if (mob instanceof Evoker && player.getItemInHand(InteractionHand.MAIN_HAND).getItem() instanceof ManaSword)
            defencePenetration = 1.0d;

        if (defence == 0) defence = (mob.getAttribute(Attributes.ARMOR).getValue());

        double damage;
        double exDamage = 0;
        double trueDamage = 0;
        double damageEnhance = 0;
        double damageBeforeDefence;

        // 变量定义与部分效果附加

        AttackEventModule.MineSwordAndSnowSwordSlowDownForce(equip, mob);

        if (mainAttack) {
            trueDamage += SeaSword.consumeNextAttackTrueDamage(player); // 灵魂救赎者被动：海葬（释放技能后的下一次普通攻击附带50%攻击力真实伤害）
            trueDamage += HuskSword.consumeNextAttackTrueDamage(player); // 灵魂收割者被动：土葬（释放技能后的下一次普通攻击附带50%法术攻击真实伤害）
        }
        damageEnhance += DamageInfluence.getPlayerCommonDamageUpOrDown(player, mob);
        damageEnhance += DamageInfluence.getPlayerAttackDamageEnhance(player, mob);

        double NormalAttackDamageEnhance = 0;
        NormalAttackDamageEnhance += DamageInfluence.getPlayerNormalSwordAttackDamageEnhance(player); // 普通近战攻击伤害加成

        if (crit) {
            damageBeforeDefence = baseDamage * (1 + critDamage);
            data.putBoolean(StringUtils.DamageTypes.Crit, true);
            if (mainAttack) {
                HurtEventModule.SabreDamage(player, mob);
                AttackCurios1.playerCritEffect(player);
                OnCritHitEffectEquip.critHit(player, mob);
                MySound.soundToPlayer(player, SoundEvents.PLAYER_ATTACK_CRIT);
            }
            ModNetworking.sendToClient(new CritHitParticleS2CPacket(mob.getX(), mob.getY(), mob.getZ()), (ServerPlayer) player);
        } else {
            damageBeforeDefence = baseDamage;
            data.putBoolean(StringUtils.DamageTypes.Crit, false);
            if (mainAttack) {
                HurtEventModule.SabreDamage(player, mob);
                MySound.soundToPlayer(player, SoundEvents.PLAYER_ATTACK_STRONG);
            }
        }

        if (DebugCommand.playerFlagMap.getOrDefault(player.getName().getString(), false)) {
            player.sendSystemMessage(Component.literal("---NormalAttack---"));
            player.sendSystemMessage(Component.literal("DamageBeforeDefence : " + damageBeforeDefence));
            player.sendSystemMessage(Component.literal("ExDamage : " + exDamage));
            player.sendSystemMessage(Component.literal("DamageIgnoreDefence : " + trueDamage));
        }

        // Normal attack enhance
        damageBeforeDefence *= (1 + damageEnhance) * (1 + NormalAttackDamageEnhance);
        // Damage enhance
        exDamage *= (1 + damageEnhance);
        trueDamage *= (1 + damageEnhance);
        // ExDamage
        damageBeforeDefence += exDamage;
        // 妖刀伤害影响
        trueDamage += SakuraSword.SakuraDemonSword(player, damageBeforeDefence);
        // Final damage decrease
        damageBeforeDefence *= (1 + DamageInfluence.getPlayerFinalDamageEnhance(player, mob));
        trueDamage *= (1 + DamageInfluence.getPlayerFinalDamageEnhance(player, mob));
        // Defence compute
        damage = damageBeforeDefence * Damage.defenceDamageDecreaseRate(player, mob,
                defence, defencePenetration, defencePenetration0);
        // total damage
        damage *= DamageInfluence.getPlayerTotalDamageRate(player);
        trueDamage *= DamageInfluence.getPlayerTotalDamageRate(player);
        // livingEntity control
        damage *= DamageInfluence.getMonsterControlDamageEffect(player, mob);
        trueDamage *= DamageInfluence.getMonsterControlDamageEffect(player, mob);
        // 至此 关于基本的计算已结束 下方是最终乘区的计算
        trueDamage += BoneImpKnife.exTrueDamage(player, mob) * damage;

        // 元素
        double ElementDamageEnhance = 0;
        double ElementDamageEffect = 1;
        String elementType = "";

        Element.Unit playerUnit = Element.entityElementUnit.getOrDefault(player, new Element.Unit(Element.life, 0));
        elementType = playerUnit.type();
        if (playerUnit.value() > 0) {
            ElementDamageEffect = Element.ElementEffectAddToEntity(player, mob, playerUnit.type(),
                    playerUnit.value(), true, damage + trueDamage);
        }

        double elementDamage = (damage + trueDamage) * ((1 + ElementDamageEnhance) * ElementDamageEffect - 1);

        damage *= ((1 + ElementDamageEnhance) * ElementDamageEffect);
        trueDamage *= ((1 + ElementDamageEnhance) * ElementDamageEffect);
        // Final damage cause
        Damage.beforeCauseDamage(player, mob, damage + trueDamage);
        Damage.causeDirectDamageToMob(player, mob, damage + trueDamage);
        // 精通：主宰 10 次/每 3 次普攻的范围伤害
        MasteryCombat.onNormalAttackAoE(player, mob, damage + trueDamage);
        // Health steal
        Compute.healByHealthSteal(player, mob, damage);
        // Display
        if (crit) {
            Compute.summonValue(player, mob, damage + trueDamage, CustomStyle.styleOfPower, 0);
        }
        else {
            Compute.summonValue(player, mob, damage + trueDamage, Style.EMPTY.applyFormat(ChatFormatting.YELLOW), 0);
        }
        if (mainAttack) {
            if (elementDamage != 0 && !elementType.isEmpty())
                fun.wraq.common.util.HudUtil.damageActionBarPacketSend(player, damage, trueDamage, false, crit, elementType, elementDamage);
            else fun.wraq.common.util.HudUtil.damageActionBarPacketSend(player, damage, trueDamage, false, crit);
            SameTypeModule.onNormalAttackHitMob(player, mob, 0, damage + trueDamage);
            OnHitEffectEquip.hit(player, mob);
            // AI-Generated, 2026-12-05: 攻击特效（额外伤害/非数值效果），内部独立结算，不会再次触发普通攻击或 OnHitEffectEquip
            AttackEffectHelper.triggerNormalAttack(player, mob, effectRate);
            OnHitEffectCurios.hit(player, mob);
            OnHitEffectPassiveEquip.hit(player, mob);
            EnhanceNormalAttackModifier.onHitEffect(player, mob, 0);
            Compute.additionEffects(player, mob, damage + trueDamage, 0);
        }
        // effect
        CastleSword.onNormalAttack(player, mob, damage);
        WraqBlade.onAttackHitEachTarget(player);

        if (DebugCommand.playerFlagMap.getOrDefault(player.getName().getString(), false)) {
            player.sendSystemMessage(Component.literal("NormalAttackDamageEnhance : " + NormalAttackDamageEnhance));
            player.sendSystemMessage(Component.literal("DamageEnhance : " + damageEnhance));
            player.sendSystemMessage(Component.literal("DamageEnhances.PlayerFinalDamageEnhance(player,monster) : "
                    + DamageInfluence.getPlayerFinalDamageEnhance(player, mob)));
            player.sendSystemMessage(Component.literal("Damage.defenceDamageDecreaseRate(Defence, DefencePenetration, DefencePenetration0) : "
                    + Damage.defenceDamageDecreaseRate(player, mob, defence, defencePenetration, defencePenetration0)));
            player.sendSystemMessage(Component.literal("ElementDamageEffect : " + ElementDamageEffect));
            player.sendSystemMessage(Component.literal("ElementDamageEnhance : " + ElementDamageEnhance));
            player.sendSystemMessage(Component.literal("MonsterControl : " + DamageInfluence.getMonsterControlDamageEffect(player, mob)));
            player.sendSystemMessage(Component.literal("Damage + DamageIgnoreDefence : " + (damage + trueDamage)));
            player.sendSystemMessage(Component.literal("——————————————————————————————————————————"));
        }
    }
}
