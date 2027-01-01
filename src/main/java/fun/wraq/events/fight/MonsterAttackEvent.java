package fun.wraq.events.fight;

import fun.wraq.common.Compute;
import fun.wraq.common.attribute.DamageInfluence;
import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.damage.OnWithStandDamageCurios;
import fun.wraq.common.impl.damage.OnWithStandDamageEquip;
import fun.wraq.common.registry.ModItems;
import fun.wraq.series.instance.series.castle.CastleManaArmor;
import fun.wraq.common.registry.MySound;
import fun.wraq.common.util.StringUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.common.util.struct.Shield;
import fun.wraq.entities.entities.Civil.Civil;
import fun.wraq.events.mob.chapter2.SkySkeletonSpawnController;
import fun.wraq.events.mob.instance.instances.dimension.CitadelGuardianInstance;
import fun.wraq.networking.ModNetworking;
import fun.wraq.networking.misc.SoundsPackets.SoundsS2CPacket;
import fun.wraq.process.func.DelayOperationWithAnimation;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.system.buff.BuffSystem;
import fun.wraq.process.system.teamInstance.instances.spring.SpringSnakeInstance;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.gems.passive.impl.GemOnWithstandDamage;
import fun.wraq.series.instance.series.devil.DevilAttackArmor;
import fun.wraq.series.newrunes.chapter1.ForestNewRune;
import fun.wraq.series.overworld.chapter7.star.StarBottle;
import fun.wraq.series.overworld.divine.DivineUtils;
import fun.wraq.series.overworld.sakura.Slime.SlimeBoots;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Random;

@Mod.EventBusSubscriber
public class MonsterAttackEvent {

    public static void mobAttack(Mob mob, Player player, double damage) {
        mobAttack(mob, player, damage, false);
    }

    public static void mobAttack(Mob mob, Player player, double damage, boolean magic) {
        if (fun.wraq.process.system.skill.skillv2.sword.SwordNewSkillFinal1.active(player)) return;
        if (damage > 0 && fun.wraq.process.system.skill.skillv2.sword.SwordNewSkillBase2_0.blockMob(player, mob)) return;
        CompoundTag data = player.getPersistentData();
        damage *= DamageInfluence.modifyPlayerWithstandDamageRate(player, mob, damage);
        damage *= SkySkeletonSpawnController.getDamageRate(mob);
        if (data.contains(StringUtils.SakuraDemonSword)
                && data.getInt(StringUtils.SakuraDemonSword) > Tick.get()) {
            damage = 0;
        }

        // 闪避几率（来源后续由精通系统提供）
        Random random = new Random();
        if (random.nextDouble() < PlayerAttributes.dodgeRate(player)) {
            damage = 0;
            ClientboundSoundPacket clientboundSoundPacket = new ClientboundSoundPacket(Holder.direct(SoundEvents.SLIME_JUMP_SMALL), SoundSource.PLAYERS, player.getX(), player.getY(), player.getZ(), 0.4f, 0.4f, 0);
            ((ServerPlayer) player).connection.send(clientboundSoundPacket);
            ClientboundSetActionBarTextPacket clientboundSetActionBarTextPacket =
                    new ClientboundSetActionBarTextPacket(Component.literal("闪避！").withStyle(CustomStyle.styleOfFlexible));
            ((ServerPlayer) player).connection.send(clientboundSetActionBarTextPacket);
        }

        String name = player.getName().getString();
        if (Utils.rollingTickMap.containsKey(name) && Tick.get() < Utils.rollingTickMap.get(name)) {
            damage = 0;
        }
        if (ForestNewRune.protectPlayerFromDamage(player, damage)) {
            damage = 0;
        }

        // 史莱姆鞋子 伤害削减
        if (SlimeBoots.IsOn(player) && damage > 0) {
            damage -= player.getMaxHealth() * 0.025;
            ClientboundSoundPacket clientboundSoundPacket =
                    new ClientboundSoundPacket(Holder.direct(SoundEvents.SLIME_HURT), SoundSource.PLAYERS, player.getX(), player.getY(), player.getZ(), 0.4f, 0.4f, 0);
            ((ServerPlayer) player).connection.send(clientboundSoundPacket);
        }

        // 手盾坚盾：未处于攻击动画引导状态时，减少 20% 受到的伤害
        if (Utils.shieldTag.containsKey(player.getOffhandItem().getItem())
                && !DelayOperationWithAnimation.playerCurrentOperationMap.containsKey(player.getName().getString())) {
            damage *= 0.8;
            MySound.soundToPlayer(player, SoundEvents.SHIELD_BLOCK);
        }

        if (damage > 0) {
            double finalDamage = Shield.decreasePlayerShield(player, damage);

            // 伤害削减属性
            finalDamage -= PlayerAttributes.damageDirectDecrease(player);

            if (player.isCreative()) {
                player.sendSystemMessage(Component.literal("" + finalDamage));
            } else {
                if (finalDamage > 0 && player.isAlive()) {
                    float healthBefore = player.getHealth();
                    Damage.causeDirectDamageToPlayer(mob, player, finalDamage);
                    if (magic && player.isAlive() && player.getHealth() < healthBefore) {
                        CastleManaArmor.onMagicDamage(player);
                    }
                    // 精通：受到伤害后触发反伤/战斗状态
                    fun.wraq.process.system.mastery.MasteryCombat.onPlayerHurt(player, mob, finalDamage);
                    player.hurtTime = 10;
                    mob.heal((float) (finalDamage * MobAttributes.healthSteal(mob)));
                    OnWithStandDamageCurios.withStandDamage(player, mob, finalDamage);
                    OnWithStandDamageEquip.withStandDamage(player, mob, finalDamage);
                }
                ModNetworking.sendToClient(new SoundsS2CPacket(2), (ServerPlayer) player);
            }

            mineShield(player);
            DevilAttackArmor.DevilAttackArmorPassive(player, mob); // 封魔者圣铠
            StarBottle.playerBattleTickMapRefresh(player);
            GemOnWithstandDamage.withStandDamage(player, mob, finalDamage);
            SpringSnakeInstance.onPlayerWithstandDamage(player, mob);
            DivineUtils.onPlayerWithstandDamage(mob, player);
        }
        CitadelGuardianInstance.playerWithstandDamage(player, mob);

    }

    public static void causeCommonAttackToPlayer(Mob mob, Player player) {
        causeCommonAttackToPlayer(mob, player, 1);
    }

    public static void causeCommonAttackToPlayer(Mob mob, Player player, double rate) {
        causeCommonAttackToPlayer(mob, player, rate, false);
    }

    public static void causeRangedAttackToPlayer(Mob mob, Player player, double rate) {
        causeCommonAttackToPlayer(mob, player, rate, true);
    }

    private static void causeCommonAttackToPlayer(Mob mob, Player player, double rate, boolean ranged) {
        // 精通/剑术：踏前斩冲刺期间免疫沿途敌人的近战伤害
        if (fun.wraq.process.system.skill.skillv2.sword.SwordNewSkillBase3_0
                .isDashingNear(player, mob)) {
            return;
        }
        player.setLastHurtByMob(mob);
        double defencePenetration = MobAttributes.defencePenetration(mob);
        double defencePenetration0 = MobAttributes.defencePenetration0(mob);
        double critRate = Math.max(0, MobAttributes.critRate(mob) - PlayerAttributes.critResistance(player));
        double critDamage = Math.max(0, MobAttributes.critDamage(mob) - PlayerAttributes.critDamageDecrease(player));
        double baseDamage = MobAttributes.attackDamage(mob) * rate;
        double exDamage = 0;
        double playerDefence = PlayerAttributes.defence(player);
        double CritDamageDecrease = PlayerAttributes.decreasePlayerCritDamage(player);
        double finalDamage = ((baseDamage + exDamage) * CritDamage(critRate, critDamage, CritDamageDecrease) *
                Damage.defenceDamageDecreaseRate(playerDefence, defencePenetration, defencePenetration0));
        mobAttack(mob, player, ranged ? Damage.afterProjectileResistance(player, finalDamage) : finalDamage);
    }

    @SubscribeEvent
    public static void monsterAttackEvent(LivingAttackEvent event) {
        if (!event.getEntity().level().isClientSide) {
            if (event.getEntity() instanceof Player player && event.getSource().getEntity() instanceof Mob monster
                    && player.invulnerableTime == 0) {
                event.setCanceled(true);
                boolean ranged = event.getSource().is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE)
                        || event.getSource().getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile;
                causeCommonAttackToPlayer(monster, player, 1, ranged);
            }
            if (event.getEntity() instanceof Civil civil && event.getSource().getEntity() instanceof Mob monster) {
                event.setCanceled(true);
                double damage = 0;
                if (monster.getAttribute(Attributes.ATTACK_DAMAGE) != null)
                    damage = monster.getAttribute(Attributes.ATTACK_DAMAGE).getValue();
                double Defence = 0;
                double DefencePenetration = Utils.defencePenetration.getOrDefault(monster.getItemBySlot(EquipmentSlot.HEAD).getItem(), 0d);
                double DefencePenetration0 = Utils.defencePenetration0.getOrDefault(monster.getItemBySlot(EquipmentSlot.HEAD).getItem(), 0d);
                if (civil.owner != null) Defence = PlayerAttributes.defence(civil.owner);
                damage *= Damage.defenceDamageDecreaseRate(Defence, DefencePenetration, DefencePenetration0);
                civil.setLastHurtByMob(monster);
                civil.setHealth((float) (civil.getHealth() - damage));
                Compute.getNearPlayer(civil, 10).forEach(eachPlayer -> {
                    ModNetworking.sendToClient(new SoundsS2CPacket(2), eachPlayer);
                });
            }
        }
    }

    public static double CritDamage(double CritRate, double CritDamage, double CritDamageDecrease) {
        Random random = new Random();
        if (random.nextDouble(1) < CritRate) return 1 + Math.max(0, CritDamage * (1 - CritDamageDecrease));
        return 1;
    }

    public static void mineShield(Player player) {
        if (player.getItemInHand(InteractionHand.OFF_HAND).is(ModItems.MINE_SHIELD.get())) {
            fun.wraq.process.func.StableAttributesModifier.addEquipmentModifier(player, player.getOffhandItem(),
                    fun.wraq.process.func.StableAttributesModifier.playerDefenceModifier,
                    "mineShield", player.experienceLevel, Tick.get() + 100);
            BuffSystem.sendEffectLastTime(player, ModItems.ORE_RUNE.get().getDefaultInstance(), 100);
        }
    }
}
