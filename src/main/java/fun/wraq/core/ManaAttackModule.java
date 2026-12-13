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
import fun.wraq.common.impl.onhit.OnHitEffectCurios;
import fun.wraq.common.impl.onhit.OnHitEffectEquip;
import fun.wraq.common.impl.onhit.OnHitEffectPassiveEquip;
import fun.wraq.common.registry.ModEntityType;
import fun.wraq.common.util.ItemNbt;
import fun.wraq.common.util.StringUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.customized.uniform.mana.normal.ManaCurios1;
import fun.wraq.events.mob.instance.instances.element.IceInstance;
import fun.wraq.process.func.EnhanceNormalAttackModifier;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.func.effect.SpecialEffectOnPlayer;
import fun.wraq.process.system.element.Element;
import fun.wraq.process.system.skill.skillv2.mana.ManaNewSkillPassive0;
import fun.wraq.projectiles.mana.ManaArrow;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.comsumable.passive.mixture.Mixture;
import fun.wraq.series.overworld.chapter1.volcano.VolcanoArmor;
import fun.wraq.series.overworld.chapter2.manaArmor.ObsiMana.ObsiManaArmor;
import fun.wraq.series.overworld.extraordinary.equip.KanupusSword;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.Random;

public class ManaAttackModule {

    public static void causeBaseAttack(Player player, Mob mob, double rate, boolean mainShoot) {
        ManaArrow manaArrow = new ManaArrow(ModEntityType.NEW_ARROW.get(), player, rate);
        causeBaseAttack(player, mob, PlayerAttributes.manaPenetration(player),
                PlayerAttributes.manaPenetration0(player), player.level(), manaArrow, mainShoot);
    }

    public static void causeBaseAttack(Player player, Entity entity, double defencePenetration,
                                       double defencePenetration0, Level level, ManaArrow manaArrow, boolean mainShoot) {
        if (!(entity instanceof Mob mob)) {
            return;
        }
        if (entity instanceof Villager) {
            return;
        }
        if (player == null) {
            return;
        }
        if (SpecialEffectOnPlayer.inBlind(player)) {
            Compute.summonValue(player, mob,
                    Te.s("未命中", CustomStyle.styleOfEnd), 1);
            return;
        }
        CompoundTag data = player.getPersistentData();
        Utils.PlayerFireWorkFightCoolDown.put(player, Tick.get() + 200);

        double rate = manaArrow.rate;
        rate += DamageInfluence.getPlayerNormalAttackBaseDamageEnhance(player, 2);
        double damage = PlayerAttributes.manaDamage(player) * rate;
        double defence = MobAttributes.manaDefence(mob);
        double exDamage = 0;
        double trueDamage = 0;

        exDamage += BlackForestCore(player, mob); // 收割魔核

        trueDamage += SeaCore(player, mob); // 救赎魔核
        trueDamage += SakuraCoreExIgnoreDefenceDamage(player); // 樱妖魔核

        double damageEnhance = 0; // 乘区0
        damageEnhance += SakuraCoreDecreaseDamage(player); // 樱妖魔核
        damageEnhance += DamageInfluence.getPlayerCommonDamageUpOrDown(player, mob);
        damageEnhance += IceInstance.IceKnightHealthManaDamageFix(mob); // 冰霜骑士伤害修正
        damageEnhance += DamageInfluence.getPlayerManaDamageEnhance(player); // 魔法伤害提升

        double NormalAttackDamageEnhance = 0;
        NormalAttackDamageEnhance += DamageInfluence.getPlayerNormalManaAttackDamageEnhance(player); // 普通法球攻击伤害提升
        if (mainShoot) {
            VolcanoArmor.onAttack(player);
            ObsiManaArmor.onAttack(player);
        }
        Random random = new Random();
        boolean isCrit = random.nextDouble(1) < PlayerAttributes.critRate(player);
        data.putBoolean(StringUtils.DamageTypes.Crit, isCrit);

        if (DebugCommand.playerFlagMap.getOrDefault(player.getName().getString(), false)) {
            player.sendSystemMessage(Component.literal("---NormalManaAttack---"));
            player.sendSystemMessage(Component.literal("baseDamage : " + damage));
            player.sendSystemMessage(Component.literal("ExDamage : " + exDamage));
            player.sendSystemMessage(Component.literal("DamageIgnoreDefence : " + trueDamage));
        }

        if (isCrit) {
            damage *= PlayerAttributes.critDamage(player);
        }

        damage *= (1 + damageEnhance) * (1 + NormalAttackDamageEnhance);
        exDamage *= (1 + damageEnhance);
        trueDamage *= (1 + damageEnhance);
        damage += exDamage;
        // final damage enhance
        damage *= (1 + DamageInfluence.getPlayerFinalDamageEnhance(player, mob));
        trueDamage *= (1 + DamageInfluence.getPlayerFinalDamageEnhance(player, mob));
        // defence compute
        damage *= Damage.defenceDamageDecreaseRate(player, mob, defence, defencePenetration, defencePenetration0);
        // total damage
        damage *= DamageInfluence.getPlayerTotalDamageRate(player);
        trueDamage *= DamageInfluence.getPlayerTotalDamageRate(player);
        // livingEntity control
        damage *= DamageInfluence.getMonsterControlDamageEffect(player, mob);
        trueDamage *= DamageInfluence.getMonsterControlDamageEffect(player, mob);
        // 元素
        double ElementDamageEnhance = 0;
        double ElementDamageEffect = 1;
        String elementType = "";
        Element.Unit playerUnit = Element.entityElementUnit.getOrDefault(player, new Element.Unit(Element.life, 0));
        elementType = playerUnit.type();
        if (playerUnit.value() > 0) {
            ElementDamageEffect = Element.ElementEffectAddToEntity(player, mob, playerUnit.type(), playerUnit.value(), false, damage + trueDamage);
        }

        double elementDamage = (damage + trueDamage) * ((1 + ElementDamageEnhance) * ElementDamageEffect - 1);

        damage *= (1 + ElementDamageEnhance) * ElementDamageEffect;
        trueDamage *= (1 + ElementDamageEnhance) * ElementDamageEffect;
        // final damage
        Damage.beforeCauseDamage(player, mob, damage + trueDamage);
        Damage.causeDirectDamageToMob(player, mob, damage + trueDamage);
        // health steal
        Compute.healByHealthSteal(player, mob, damage);

        // display
        if (isCrit)
            Compute.summonValue(player, mob, damage + trueDamage, CustomStyle.styleOfEntropy, 1);
        else
            Compute.summonValue(player, mob, damage + trueDamage, CustomStyle.styleOfMana, 1);

        if (elementDamage != 0 && !elementType.isEmpty())
            fun.wraq.common.util.HudUtil.damageActionBarPacketSend(player, damage, trueDamage, true, isCrit, elementType, elementDamage);
        else fun.wraq.common.util.HudUtil.damageActionBarPacketSend(player, damage, trueDamage, true, isCrit);

        // effect
        SakuraCore(player); // 樱妖魔核

        Compute.getNearMob(mob, 2).forEach(eachMob -> {
            if (eachMob != mob) {
                Damage.causeRateApDamageToMonster(player, eachMob, 0.5f, true);
            }
        });

        Compute.manaDamageExEffect(player, mob, damage);
        SameTypeModule.onNormalAttackHitMob(player, mob, 1, damage + trueDamage);

        ManaCurios1.getManaDamageExTrueDamage(player, mob, damage);

        if (mainShoot) {
            OnHitEffectEquip.hit(player, mob);
            // AI-Generated, 2026-12-05: 攻击特效（额外伤害/非数值效果），内部独立结算，不会再次触发普通攻击或 OnHitEffectEquip
            AttackEffectHelper.triggerNormalAttack(player, mob);
            OnHitEffectCurios.hit(player, mob);
            OnHitEffectPassiveEquip.hit(player, mob);
            EnhanceNormalAttackModifier.onHitEffect(player, mob, 2);
            if (manaArrow.manaArrowHitEntity != null) {
                manaArrow.manaArrowHitEntity.onHit(manaArrow, entity);
            }
            Mixture.onReleaseNormalAttackOrHit(player);
            Compute.additionEffects(player, mob, damage + trueDamage, 1);
        }

        ManaNewSkillPassive0.onManaArrowHit(player, mob);

        if (DebugCommand.playerFlagMap.getOrDefault(player.getName().getString(), false)) {
            player.sendSystemMessage(Component.literal("NormalAttackDamageEnhance : " + NormalAttackDamageEnhance));
            player.sendSystemMessage(Component.literal("DamageEnhance : " + damageEnhance));
            player.sendSystemMessage(Component.literal("DamageEnhances.PlayerFinalDamageEnhance(player,mob) : "
                    + DamageInfluence.getPlayerFinalDamageEnhance(player, mob)));
            player.sendSystemMessage(Component.literal("Damage.defenceDamageDecreaseRate(Defence, DefencePenetration, DefencePenetration0) : "
                    + Damage.defenceDamageDecreaseRate(player, mob, defence, defencePenetration, defencePenetration0)));
            player.sendSystemMessage(Component.literal("ElementDamageEffect : " + ElementDamageEffect));
            player.sendSystemMessage(Component.literal("ElementDamageEnhance : " + ElementDamageEnhance));
            player.sendSystemMessage(Component.literal("Damage + DamageIgnoreDefence : " + (damage + trueDamage)));
            player.sendSystemMessage(Component.literal("——————————————————————————————————————————"));
        }

        if (player.getMainHandItem().getItem() instanceof KanupusSword) {
            AttackEvent.attackToMonster(mob, player, 0.5, true, false);
        }
    }

    public static double SeaCore(Player player, Mob mob) {
        CompoundTag data = ItemNbt.vmd(player.getItemInHand(InteractionHand.MAIN_HAND));
        if (data != null && data.contains(StringUtils.ManaCore.ManaCore)
                && data.getString(StringUtils.ManaCore.ManaCore).equals(StringUtils.ManaCore.SeaCore)) {
            double Rate = (1 - mob.getHealth() / mob.getMaxHealth());
            return PlayerAttributes.manaDamage(player) * Rate;
        }
        return 0;
    }

    public static double BlackForestCore(Player player, Mob mob) {
        CompoundTag data = ItemNbt.vmd(player.getItemInHand(InteractionHand.MAIN_HAND));
        if (data != null && data.contains(StringUtils.ManaCore.ManaCore)
                && data.getString(StringUtils.ManaCore.ManaCore).equals(StringUtils.ManaCore.BlackForestCore)) {
            double Rate = mob.getHealth() / mob.getMaxHealth();
            return PlayerAttributes.manaDamage(player) * Rate;
        }
        return 0;
    }

    public static double SakuraCoreExIgnoreDefenceDamage(Player player) {
        CompoundTag data = ItemNbt.vmd(player.getItemInHand(InteractionHand.MAIN_HAND));
        String name = player.getName().getString();
        if (data != null && data.contains(StringUtils.ManaCore.ManaCore)
                && data.getString(StringUtils.ManaCore.ManaCore).equals(StringUtils.ManaCore.SakuraCore)
                && !Utils.playerSakuraCoreMap.getOrDefault(name, false)) {
            return PlayerAttributes.manaDamage(player);
        }
        return 0;
    }

    public static double SakuraCoreDecreaseDamage(Player player) {
        CompoundTag data = ItemNbt.vmd(player.getItemInHand(InteractionHand.MAIN_HAND));
        String name = player.getName().getString();
        if (data != null && data.contains(StringUtils.ManaCore.ManaCore)
                && data.getString(StringUtils.ManaCore.ManaCore).equals(StringUtils.ManaCore.SakuraCore)
                && Utils.playerSakuraCoreMap.getOrDefault(name, false)) {
            Compute.playerHeal(player, PlayerAttributes.manaDamage(player) * 0.0125);
        }
        return 0;
    }

    public static void SakuraCore(Player player) {
        CompoundTag data = ItemNbt.vmd(player.getItemInHand(InteractionHand.MAIN_HAND));
        String name = player.getName().getString();
        if (data != null && data.contains(StringUtils.ManaCore.ManaCore)
                && data.getString(StringUtils.ManaCore.ManaCore).equals(StringUtils.ManaCore.SakuraCore)) {
            if (!Utils.playerSakuraCoreMap.containsKey(name)) Utils.playerSakuraCoreMap.put(name, true);
            else Utils.playerSakuraCoreMap.put(name, !Utils.playerSakuraCoreMap.get(name));
        }
    }

}
