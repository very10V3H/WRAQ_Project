package fun.wraq.core.bow;

import fun.wraq.commands.stable.players.DebugCommand;
import fun.wraq.common.Compute;
import fun.wraq.common.attribute.DamageInfluence;
import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.attribute.SameTypeModule;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.onhit.*;
import fun.wraq.common.util.StringUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.customized.uniform.bow.normal.BowCurios0;
import fun.wraq.customized.uniform.bow.normal.BowCurios5;
import fun.wraq.customized.uniform.bow.normal.BowCurios6;
import fun.wraq.events.modules.AttackEventModule;
import fun.wraq.process.func.EnhanceNormalAttackModifier;
import fun.wraq.process.func.StableTierAttributeModifier;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.system.mastery.MasteryCombat;
import fun.wraq.process.func.effect.SpecialEffectOnPlayer;
import fun.wraq.process.system.element.Element;
import fun.wraq.process.system.skill.BowSkillTree;
import fun.wraq.process.system.skill.skillv2.bow.BowNewSkillBase2_1;
import fun.wraq.process.system.skill.skillv2.bow.BowNewSkillBase3_0;
import fun.wraq.process.system.skill.skillv2.bow.BowNewSkillPassive0;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.comsumable.passive.quiver.Quiver;
import fun.wraq.series.comsumable.passive.quiver.QuiverAttack;
import fun.wraq.series.instance.series.castle.CastleBow;
import fun.wraq.series.instance.series.taboo.TabooSwiftArmor;
import fun.wraq.series.overworld.chapter1.volcano.VolcanoArmor;
import fun.wraq.series.overworld.chapter2.manaArmor.ObsiMana.ObsiManaArmor;
import fun.wraq.series.overworld.chapter2.blackForest.HuskSword;
import fun.wraq.series.overworld.chapter2.sea.Sword.SeaSword;
import fun.wraq.series.overworld.chapter7.BoneImpKnife;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.apache.commons.lang3.RandomUtils;
import org.jetbrains.annotations.NotNull;

public class MyArrow extends AbstractArrow {

    public Player player;
    public double BaseDamage;
    private final boolean whetherShootByPlayer;
    public boolean mainShoot = true;
    public boolean certainlyCritical = false;
    public MyArrowHitBlock myArrowHitBlock;
    public MyArrowHitBlock myArrowHitBlockEntity;

    public MyArrow(EntityType<? extends AbstractArrow> p_36717_, Level level, Player player,
                   boolean whetherShootByPlayer) {
        super(p_36717_, player, level);
        this.player = player;
        this.BaseDamage = PlayerAttributes.attackDamage(player);
        this.whetherShootByPlayer = whetherShootByPlayer;
    }

    public MyArrow(EntityType<? extends AbstractArrow> entityType, Level level, Player player,
                   boolean whetherShootByPlayer, double rate) {
        super(entityType, Compute.getPlayerHandItemPos(player, true).x,
                Compute.getPlayerHandItemPos(player, true).y,
                Compute.getPlayerHandItemPos(player, true).z, level);
        this.setOwner(player);
        this.player = player;
        this.BaseDamage = PlayerAttributes.attackDamage(player) * rate;
        this.whetherShootByPlayer = whetherShootByPlayer;
    }

    public MyArrow(Player player, boolean whetherShootByPlayer, double rate, boolean certainlyCritical) {
        this(EntityType.ARROW, player.level(), player, whetherShootByPlayer, rate);
        this.certainlyCritical = certainlyCritical;
    }

    public MyArrow(Player player, boolean whetherShootByPlayer, double rate, boolean certainlyCritical,
                   MyArrowHitBlock myArrowHitBlock, MyArrowHitBlock myArrowHitBlockEntity) {
        this(player, whetherShootByPlayer, rate, certainlyCritical);
        this.myArrowHitBlock = myArrowHitBlock;
        this.myArrowHitBlockEntity = myArrowHitBlockEntity;
    }

    @Override
    protected @NotNull ItemStack getPickupItem() {
        return MinecartItem.byId(0).getDefaultInstance();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        this.playSound(this.getDefaultHitGroundSoundEvent(), 1.0F, 1.2F / (this.random.nextFloat() * 0.2F + 0.9F));
        this.discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult p_36755_) {
        if (!this.level().isClientSide && player != null) {
            CompoundTag data = player.getPersistentData();
            if (whetherShootByPlayer) {
                AttackEventModule.BowSkill6Attack(data, player, false);
            }
            if (myArrowHitBlock != null) {
                myArrowHitBlock.onHit(this);
            }
        }
        this.remove(RemovalReason.KILLED);
        super.onHitBlock(p_36755_);
    }

    @Override
    public void tick() {
        if (this.tickCount >= 100 || this.getDeltaMovement().length() <= 0.05) {
            this.remove(RemovalReason.KILLED);
            if (!this.level().isClientSide && player != null) {
                CompoundTag data = player.getPersistentData();
                if (whetherShootByPlayer) AttackEventModule.BowSkill6Attack(data, player, false);
            }
        }
        if (!this.level().isClientSide && player != null && this.distanceTo(player) > 60) {
            this.remove(RemovalReason.KILLED);
        }
        super.tick();
    }

    public static void causeDamage(Player player, Mob mob, double rate) {
        MyArrow myArrow = new MyArrow(player, true, rate, false);
        causeDamage(myArrow, mob, rate);
    }

    public static void causeDamage(Player player, Mob mob, double rate, boolean isMainShoot) {
        MyArrow myArrow = new MyArrow(player, isMainShoot, rate, false);
        causeDamage(myArrow, mob, rate);
    }

    public static void causeDamage(MyArrow myArrow, Entity entity, double rate) {
        if (!(entity instanceof Mob mob)) {
            return;
        }
        if (myArrow.player == null) {
            return;
        }
        Player player = myArrow.player;
        Level level = player.level();
        if (level.isClientSide) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        if (myArrow.myArrowHitBlockEntity != null) {
            myArrow.myArrowHitBlockEntity.onHit(myArrow);
        }
        boolean shootByPlayer = myArrow.whetherShootByPlayer;
        double defencePenetration = PlayerAttributes.defencePenetration(player);
        double defencePenetration0 = PlayerAttributes.defencePenetration0(player);
        if (shootByPlayer && myArrow.mainShoot) {
            VolcanoArmor.onAttack(player);
            ObsiManaArmor.onAttack(player);
        }
        double critRate = PlayerAttributes.critRate(player);
        double critDamage = PlayerAttributes.critDamage(player);
        if (SpecialEffectOnPlayer.inBlind(player)) {
            Compute.summonValue(player, mob,
                    Te.s("未命中", CustomStyle.styleOfEnd), 0);
            return;
        }
        Utils.PlayerFireWorkFightCoolDown.put(player, Tick.get() + 200);
        double defence = MobAttributes.defence(mob);

        if (shootByPlayer) {
            rate += DamageInfluence.getPlayerNormalAttackBaseDamageEnhance(player, 1);
            rate += BowCurios0.getArrowBaseDamageEnhanceRate(player);
            rate += BowCurios5.getExArrowDamageRate(player, mob);
            rate += QuiverAttack.getExAttackRate(player);
            if (myArrow.mainShoot) {
                // 精通：普攻叠层 + 强攻（弓的普通射击）
                rate *= MasteryCombat.onNormalAttack(player, mob);
            }
        }

        rate += StableTierAttributeModifier
                .getModifierValue(player, StableTierAttributeModifier.baseArrowDamageEnhanceRate);

        double baseDamage = myArrow.BaseDamage * rate;
        double damage;
        double exDamage = 0;
        double trueDamage = 0;
        double damageEnhance = 0;

        AttackEventModule.BowSkill6Attack(data, player, true); // 连续命中目标的箭矢，将会提供至多30%攻击力加成

        exDamage += AttackEventModule.BowSkill12(data, player, baseDamage); // 热能注入（移动、攻击以及受到攻击将会获得充能，当充能满时，下一次攻击将造成额外200%伤害，并在以目标为中心范围内造成100%伤害）
        exDamage += HuskSword.getHuskSwordExDamage(player, mob); // 灵魂收割者主动
        exDamage += TabooSwiftArmor.ExDamage(player);

        trueDamage += AttackEventModule.BowSkill0(data, baseDamage); // 弓术热诚（你的箭矢额外造成攻击力1%的真实伤害）
        trueDamage += SeaSword.getSeaSwordExDamage(player, mob); //灵魂救赎者主动

        damageEnhance += BowSkillTree.getSkillIndex3DamageEnhanceRate(player, mob); // 习惯获取（对一名目标的持续攻击，可以使你对该目标的伤害至多提升至2%，在10次攻击后达到最大值）
        damageEnhance += AttackEventModule.NetherBow(player, mob); // 夸塔兹长弓
        damageEnhance += DamageInfluence.getPlayerCommonDamageUpOrDown(player, mob);
        damageEnhance += DamageInfluence.getPlayerAttackDamageEnhance(player, mob);

        if (myArrow.certainlyCritical || BoneImpKnife.passive(player, mob)) {
            critRate = 1;
        }
        if (BowCurios6.isSurelyCrit(player, mob)) {
            critRate = 1;
        }
        boolean critFlag = false;
        if (RandomUtils.nextDouble(0, 1) < critRate) {
            critFlag = true;
            AttackEventModule.BowSkill5(data, player); // 狂暴（造成暴击后，提升1%攻击力，持续5s）
            damage = baseDamage * (1 + critDamage);
            data.putBoolean(StringUtils.DamageTypes.Crit, true);
            OnCritHitEffectMainHandWeapon.critHit(player, mob);
            BowNewSkillBase3_0.onCritHit(player);
        } else damage = baseDamage;

        if (DebugCommand.playerFlagMap.getOrDefault(player.getName().getString(), false)) {
            player.sendSystemMessage(Component.literal("---NormalBowAttack---"));
            player.sendSystemMessage(Component.literal("baseDamage : " + baseDamage));
            player.sendSystemMessage(Component.literal("ExDamage : " + exDamage));
            player.sendSystemMessage(Component.literal("DamageIgnoreDefence : " + trueDamage));
        }

        //
        exDamage *= (1 + damageEnhance);
        trueDamage *= (1 + damageEnhance);
        damage *= (1 + damageEnhance);
        damage += exDamage;
        //
        damage *= (1 + DamageInfluence.getPlayerFinalDamageEnhance(player, mob));
        trueDamage *= (1 + DamageInfluence.getPlayerFinalDamageEnhance(player, mob));
        //
        damage *= Damage.defenceDamageDecreaseRate(player, mob, defence, defencePenetration, defencePenetration0);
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
        if (shootByPlayer) {
            Element.Unit playerUnit = Element.entityElementUnit.getOrDefault(player, new Element.Unit(Element.life, 0));
            elementType = playerUnit.type();
            if (playerUnit.value() > 0) {
                ElementDamageEffect = Element.ElementEffectAddToEntity(player, mob, playerUnit.type(), playerUnit.value(), false, damage + trueDamage);
            }
            EnhanceNormalAttackModifier.onHitEffect(player, mob, 1);
        }
        double elementDamage = (damage + trueDamage) * ((1 + ElementDamageEnhance) * ElementDamageEffect - 1);
        damage *= (1 + ElementDamageEnhance) * ElementDamageEffect;
        trueDamage *= (1 + ElementDamageEnhance) * ElementDamageEffect;
        Damage.beforeCauseDamage(player, mob, damage + trueDamage);
        Damage.causeDirectDamageToMob(player, entity, damage + trueDamage);
        // 精通：主宰 10 次/每 3 次普攻的范围伤害
        MasteryCombat.onNormalAttackAoE(player, mob, damage + trueDamage);
        if (critFlag)
            Compute.summonValue(player, mob, damage + trueDamage, CustomStyle.styleOfPower, 0);
        else
            Compute.summonValue(player, mob, damage + trueDamage, Style.EMPTY.applyFormat(ChatFormatting.YELLOW), 0);
        if (elementDamage != 0 && !elementType.isEmpty())
            fun.wraq.common.util.HudUtil.damageActionBarPacketSend(player, damage, trueDamage, false, critFlag, elementType, elementDamage);
        else fun.wraq.common.util.HudUtil.damageActionBarPacketSend(player, damage, trueDamage, false, critFlag);
        // Health steal
        Compute.healByHealthSteal(player, mob, damage);
        BowSkillTree.skillIndex3Hit(player, mob); // 习惯获取（对一名目标的持续攻击，可以使你对该目标的伤害至多提升至2% * c，在10次攻击后达到最大值）
        AttackEventModule.BowSkill12Attack(data, player); // 盈能攻击（移动、攻击以及受到攻击将会获得充能，当充能满时，下一次攻击将造成额外200%伤害，并在以目标为中心范围内造成100%伤害）
        AttackEventModule.ManaKnifeHealthRecover(player); // 猎魔者小刀
        Compute.ChargingModule(data, player);
        SeaSword.checkSeaSwordEffect(player, mob);
        HuskSword.checkHuskSwordEffect(player, mob);
        if (shootByPlayer) {
            CastleBow.onNormalAttack(player, mob, damage);
            Compute.additionEffects(player, mob, damage + trueDamage, 0);
            OnHitEffectEquip.hit(player, mob);
            OnHitEffectCurios.hit(player, mob);
            OnArrowHitEffectCurios.hit(player, mob);
            SameTypeModule.onNormalAttackHitMob(player, mob, 0, damage + trueDamage);
            BowSkillTree.skillIndex13(player);
            BowNewSkillPassive0.onArrowHit(player, mob);
            Quiver.onArrowHit(player);
            BowNewSkillBase2_1.onArrowHit(player, mob);
        }
        if (myArrow.mainShoot) {
            OnHitEffectPassiveEquip.hit(player, mob);
        }
        if (DebugCommand.playerFlagMap.getOrDefault(player.getName().getString(), false)) {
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
    }
}

