package fun.wraq.common.attribute;

import fun.wraq.common.Compute;
import fun.wraq.common.equip.*;
import fun.wraq.common.fast.Name;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.inslot.InCuriosOrEquipSlotAttributesModify;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.StringUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.system.mastery.MasteryBonusCache;
import fun.wraq.process.system.mastery.MasteryCombat;
import fun.wraq.process.system.mastery.MasteryStat;
import fun.wraq.customized.uniform.attack.normal.AttackCurios0;
import fun.wraq.customized.uniform.attack.normal.AttackCurios1;
import fun.wraq.customized.uniform.attack.normal.AttackCurios2;
import fun.wraq.customized.uniform.attack.normal.AttackCurios5;
import fun.wraq.customized.uniform.bow.normal.BowCurios0;
import fun.wraq.customized.uniform.bow.normal.BowCurios2;
import fun.wraq.customized.uniform.bow.normal.BowCurios3;
import fun.wraq.customized.uniform.mana.normal.ManaCurios0;
import fun.wraq.customized.uniform.mana.normal.ManaCurios2;
import fun.wraq.customized.uniform.mana.normal.ManaCurios3;
import fun.wraq.customized.uniform.mana.normal.ManaCurios4;
import fun.wraq.items.dev.equip.ManageEquip;
import fun.wraq.items.dev.equip.OpsAttributes;
import fun.wraq.items.lotteries.FantasyCurio;
import fun.wraq.process.func.ChangedAttributesModifier;
import fun.wraq.process.func.StableAttributesModifier;
import fun.wraq.process.func.StableTierAttributeModifier;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.func.plan.PlanPlayer;
import fun.wraq.process.func.rank.RankData;
import fun.wraq.process.system.element.equipAndCurios.lifeElement.LifeElementBow;
import fun.wraq.process.system.element.equipAndCurios.lifeElement.LifeElementSceptre;
import fun.wraq.process.system.element.equipAndCurios.lifeElement.LifeElementSword;
import fun.wraq.process.system.endlessinstance.item.special.HoursExHarvestPotion;
import fun.wraq.process.system.equipbag.EquipBagRules;
import fun.wraq.process.system.equipbag.EquipBagStorage;
import fun.wraq.process.system.estate.EstateUtil;
import fun.wraq.process.system.expired.ExpiredSystem;
import fun.wraq.process.system.forge.ForgeEquipUtils;
import fun.wraq.process.system.profession.alchemy.AlchemyPlayerData;
import fun.wraq.process.system.spur.Items.crop.INaRiBow;
import fun.wraq.process.system.spur.Items.mine.SilverDragonAssassinPickaxe;
import fun.wraq.process.system.spur.events.MineSpur;
import fun.wraq.process.system.tower.TowerMob;
import fun.wraq.render.mobEffects.ModEffects;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.comsumable.passive.mixture.MixturePenetration;
import fun.wraq.series.comsumable.passive.mixture.MixturePenetration0;
import fun.wraq.series.comsumable.passive.quiver.QuiverPenetration;
import fun.wraq.series.comsumable.passive.quiver.QuiverPenetration0;
import fun.wraq.series.comsumable.passive.whetstone.WhetstonePenetration;
import fun.wraq.series.comsumable.passive.whetstone.WhetstonePenetration0;
import fun.wraq.series.overworld.chapter2.sky.SkyLineOffhand;
import fun.wraq.series.events.SpecialEventCommon;
import fun.wraq.series.events._7shade.SevenShadePiece;
import fun.wraq.series.events.dragonboat.DragonDiamond;
import fun.wraq.series.events.labourDay.LabourDayIronHoe;
import fun.wraq.series.events.labourDay.LabourDayIronPickaxe;
import fun.wraq.series.events.labourDay.LabourDayOldCoin;
import fun.wraq.series.events.midautumn.MidAutumnLetterCurio;
import fun.wraq.series.events.qingMing.QingMingCommonRing;
import fun.wraq.series.gems.GemAttributes;
import fun.wraq.series.holy.ice.curio.IceHolyCrest;
import fun.wraq.series.instance.series.castle.CastleAttackArmor;
import fun.wraq.series.instance.series.castle.CastleManaArmor;
import fun.wraq.series.instance.series.castle.CastleSwiftArmor;
import fun.wraq.series.instance.series.devil.DevilAttackArmor;
import fun.wraq.series.instance.series.harbinger.weapon.HarbingerMainHand;
import fun.wraq.series.instance.series.moon.Equip.MoonBook;
import fun.wraq.series.instance.series.moon.Equip.MoonKnife;
import fun.wraq.series.instance.series.moon.Equip.MoonShield;
import fun.wraq.series.instance.series.moon.MoonCurios;
import fun.wraq.series.newrunes.NewRuneItems;
import fun.wraq.series.newrunes.chapter1.ForestNewRune;
import fun.wraq.series.newrunes.chapter1.PlainNewRune;
import fun.wraq.series.newrunes.chapter2.SkyNewRune;
import fun.wraq.series.overworld.chapter1.forest.ForestArmor;
import fun.wraq.series.overworld.chapter1.mine.MineShield;
import fun.wraq.series.overworld.chapter1.plain.PlainArmor;
import fun.wraq.series.overworld.chapter1.volcano.VolcanoArmor;
import fun.wraq.series.overworld.chapter2.manaArmor.LifeMana.LifeManaArmor;
import fun.wraq.series.overworld.chapter2.manaArmor.ObsiMana.ObsiManaArmor;
import fun.wraq.series.overworld.cold.sc4.ColdIronArmor;
import fun.wraq.series.overworld.divine.DivineUtils;
import fun.wraq.series.overworld.sakura.EarthMana.EarthPower;
import fun.wraq.series.overworld.sun.TabooPaper;
import fun.wraq.series.worldsoul.SoulEquipAttribute;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public class PlayerAttributes {

    public static Map<String, Map<Map<Item, Double>, Double>> playerAttributeCache = new HashMap<>();
    public static Map<String, Map<Map<Item, Double>, Integer>> computeAttributeTick = new HashMap<>();

    public static boolean canGetFromCache(Player player, Map<Item, Double> attribute) {
        if (player.getOffhandItem().getItem() instanceof ManageEquip) return true;
        // 初始化
        int tick = Tick.get();
        String name = Name.get(player);
        if (!playerAttributeCache.containsKey(name)) {
            playerAttributeCache.put(name, new HashMap<>());
        }
        if (!computeAttributeTick.containsKey(name)) {
            computeAttributeTick.put(name, new HashMap<>());
        }
        if (!computeAttributeTick.get(name).containsKey(attribute)) {
            computeAttributeTick.get(name).put(attribute, 0);
        }

        Map<Map<Item, Double>, Integer> tickMap = computeAttributeTick.get(name);
        return tickMap.getOrDefault(attribute, 0) == tick;
    }

    public static double getFromCache(Player player, Map<Item, Double> attribute) {
        if (player.getOffhandItem().getItem() instanceof ManageEquip) {
            return OpsAttributes.getValue(attribute, player);
        }
        Map<Map<Item, Double>, Double> attributeMap = playerAttributeCache.get(Name.get(player));
        return attributeMap.get(attribute);
    }

    public static void writeToCache(Player player, Map<Item, Double> attribute, double value) {
        Map<Map<Item, Double>, Integer> tickMap = computeAttributeTick.get(Name.get(player));
        Map<Map<Item, Double>, Double> attributeMap = playerAttributeCache.get(Name.get(player));
        tickMap.put(attribute, Tick.get());
        attributeMap.put(attribute, value);
    }

    public static double getMainDamage(Player player) {
        double attackDamage = attackDamage(player);
        double manaDamage = manaDamage(player);
        return Math.max(attackDamage * 2, manaDamage);
    }

    public static double getBaseAttackDamage(Player player) {
        double baseAttackDamage = player.experienceLevel;
        baseAttackDamage += computeAllEquipSlotBaseAttributeValue(player, Utils.attackDamage, true);
        if (SwordAttribute.isHandling(player) || BowAttribute.isHandling(player)) {
            baseAttackDamage += computeAllEquipSlotBaseAttributeValue(player, Utils.adaptivePower, true);
        }
        baseAttackDamage += handleAllEquipRandomAttribute(player, StringUtils.RandomAttributes.attackDamage);
        baseAttackDamage += computeAllEquipSlotXpLevelAttributeValue(player, Utils.xpLevelAttackDamage, true);
        return baseAttackDamage;
    }

    public static double attackDamage(Player player) {
        // 校验主手是否过期
        if (!ExpiredSystem.checkMainHandValid(player)) {
            return 0;
        }
        if (canGetFromCache(player, Utils.attackDamage)) {
            return getFromCache(player, Utils.attackDamage);
        }
        int TickCount = Tick.get();
        double baseAttackDamage = player.experienceLevel;
        double exDamage = 0;
        Item leggings = player.getItemBySlot(EquipmentSlot.LEGS).getItem();
        Item mainhand = player.getItemInHand(InteractionHand.MAIN_HAND).getItem();
        CompoundTag data = player.getPersistentData();
        CompoundTag stackmainhandtag = new CompoundTag();
        if (player.getItemInHand(InteractionHand.MAIN_HAND).getTagElement(Utils.MOD_ID) != null) {
            stackmainhandtag = player.getItemInHand(InteractionHand.MAIN_HAND).getOrCreateTagElement(Utils.MOD_ID);
        }

        baseAttackDamage += computeAllEquipSlotBaseAttributeValue(player, Utils.attackDamage, true);
        if (SwordAttribute.isHandling(player) || BowAttribute.isHandling(player)) {
            baseAttackDamage += computeAllEquipSlotBaseAttributeValue(player, Utils.adaptivePower, true);
        }
        baseAttackDamage += handleAllEquipRandomAttribute(player, StringUtils.RandomAttributes.attackDamage);

        // 计算线性等级强度属性数值
        baseAttackDamage += computeAllEquipSlotXpLevelAttributeValue(player, Utils.xpLevelAttackDamage, true);

        // 额外数值
        exDamage += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.attackDamage);
        if (data.contains("ManaSwordActive") && data.getInt("ManaSwordActive") > 0)
            exDamage += data.getInt("ManaSwordActive");

        if (player.getEffect(ModEffects.ATTACKUP.get()) != null && player.getEffect(ModEffects.ATTACKUP.get()).getAmplifier() == 0)
            exDamage += baseAttackDamage * 0.25 + 25;
        if (player.getEffect(ModEffects.ATTACKUP.get()) != null && player.getEffect(ModEffects.ATTACKUP.get()).getAmplifier() == 1)
            exDamage += baseAttackDamage * 0.40 + 40;

        if (Compute.getSwordSkillLevel(data, 2) > 0 && data.contains(StringUtils.SwordSkillNum.Skill2) && data.getInt(StringUtils.SwordSkillNum.Skill2) > TickCount) {
            exDamage += baseAttackDamage * Compute.getSwordSkillLevel(data, 2) * 0.02;
        } // 战斗渴望（击杀一个单位时，提升2%攻击力，持续10s）‘

        if (Compute.getBowSkillLevel(data, 2) > 0 && data.contains(StringUtils.BowSkillNum.Skill2) && data.getInt(StringUtils.BowSkillNum.Skill2) > TickCount) {
            exDamage += baseAttackDamage * Compute.getBowSkillLevel(data, 2) * 0.02;
        } // 狩猎渴望（击杀一个单位时，提升2%攻击力，持续10s）

        if (Compute.getSwordSkillLevel(data, 5) > 0 && data.contains(StringUtils.SwordSkillNum.Skill5) && data.getInt(StringUtils.SwordSkillNum.Skill5) > TickCount) {
            exDamage += baseAttackDamage * Compute.getSwordSkillLevel(data, 5) * 0.015;
        } // 剑术-狂暴（造成暴击后，提升1%攻击力，持续3s）

        if (Compute.getBowSkillLevel(data, 5) > 0 && data.contains(StringUtils.BowSkillNum.Skill5) && data.getInt(StringUtils.BowSkillNum.Skill5) > TickCount) {
            exDamage += baseAttackDamage * Compute.getBowSkillLevel(data, 5) * 0.01;
        } // 弓术-狂暴（造成暴击后，提升1%攻击力，持续5s）

        String name = player.getName().getString();
        if (Compute.getSwordSkillLevel(data, 6) > 0 && Utils.SwordSkill6Map.containsKey(name) && Utils.SwordSkill6Map.get(name).getTime() > TickCount) {
            exDamage += baseAttackDamage * Compute.getSwordSkillLevel(data, 6) * 0.003 * Utils.SwordSkill6Map.get(name).getCount();
        } // 完美（持续造成暴击，将提供至多30%攻击力，持续10s，在十次暴击后达最大值，在未造成暴击时重置层数）

        if (Compute.getBowSkillLevel(data, 6) > 0
                && Utils.BowSkill6Map.containsKey(name) && Utils.BowSkill6Map.get(name).getTime() > Tick.get()) {
            exDamage += baseAttackDamage * Compute.getBowSkillLevel(data, 6) * 0.02 * Utils.BowSkill6Map.get(name).getCount() / 10;
        } // 完美（持续的命中目标的箭矢，将提供至多20%攻击力，持续10s，在十次命中后达最大值，在未命中时重置层数）

        if (Compute.getBowSkillLevel(data, 8) > 0 && BowAttribute.isHandling(player)) {
            exDamage += baseAttackDamage * Compute.getBowSkillLevel(data, 8) * 0.02;
        } // 锻弦-力量（手持弓时，获得2%攻击力）

        int powerAbilityPoint = data.getInt(StringUtils.Ability.Power);
        if (data.contains(StringUtils.Ability.Power) && data.getInt(StringUtils.Ability.Power) > 0) {
            exDamage += powerAbilityPoint * 2;
        } // 能力

        if (leggings.equals(ModItems.MINE_PANTS.get()) && (Utils.overworldIsNight || player.getY() < 63))
            exDamage += 50;
        // 矿工裤被动

        if (stackmainhandtag.contains(StringUtils.SoulEquipForge)
                && (SwordAttribute.isHandling(player) || BowAttribute.isHandling(player)))
            exDamage +=
                    stackmainhandtag.getInt(StringUtils.SoulEquipForge) * SoulEquipAttribute.ForgingAddition.AttackDamage;

        if (Utils.SpringScaleTime.containsKey(player) && Utils.SpringScaleTime.get(player) > TickCount) {
            int SwordSkill = data.getInt(StringUtils.SkillArray[0]);
            int BowSkill = data.getInt(StringUtils.SkillArray[1]);
            int ManaSkill = data.getInt(StringUtils.SkillArray[2]);
            if (SwordSkill > Math.max(BowSkill, ManaSkill))
                exDamage += baseAttackDamage * (Utils.SpringScaleEffect.get(player) + 1) * 0.1;
        } //年兽鳞片

        if (mainhand.equals(ModItems.SOUL_SWORD.get())) {
            if (stackmainhandtag.contains(StringUtils.SoulSwordKillCount)) {
                exDamage += Math.min(256, stackmainhandtag.getInt(StringUtils.SoulSwordKillCount) / 100);
            }
        } // 本源被动

        if (Utils.MeteoriteAttackTimeMap.containsKey(player) && Utils.MeteoriteAttackTimeMap.get(player) > TickCount) {
            exDamage += baseAttackDamage * 0.1;
        }

        if (Utils.BloodManaCurios.containsKey(player) && Utils.BloodManaCurios.get(player)) exDamage += 100;

        if (Utils.DevilBloodManaCurios.containsKey(player) && Utils.DevilBloodManaCurios.get(player)) exDamage += 400;

        exDamage += DevilAttackArmor.DevilAttackArmorPassiveExDamage(player);
        exDamage += baseAttackDamage * EarthPower.PlayerDamageEnhance(player);

        // 新版饰品属性加成
        exDamage += WraqCurios.CuriosAttribute.attributeValue(player, Utils.attackDamage, StringUtils.RandomAttributes.attackDamage);
        exDamage += WraqCurios.CuriosAttribute.attributeValue(player, Utils.xpLevelAttackDamage,
                StringUtils.RandomAttributes.xpLevelAttackDamage) * player.experienceLevel;

        // 器灵属性加成
        exDamage += WraqPassiveEquip.PassiveEquip.getAttribute(player, Utils.attackDamage);
        exDamage += WraqPassiveEquip.PassiveEquip.getAttribute(player, Utils.xpLevelAttackDamage) * player.experienceLevel;
        exDamage += CastleAttackArmor.ExAttributeValue(player, CastleAttackArmor.ExAttackDamage);
        exDamage += CastleSwiftArmor.ExAttributeValue(player, CastleSwiftArmor.ExAttackDamage);
        exDamage += LifeElementSword.ExAttackDamage(player);
        exDamage += LifeElementBow.ExAttackDamage(player);
        /*exDamage += CastleNewRune.attackDamage(player);*/
        exDamage += StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerAttackDamageModifier);
        exDamage += ChangedAttributesModifier.getModifierValue(player, ChangedAttributesModifier.exAttackDamage);
        exDamage += InCuriosOrEquipSlotAttributesModify.getAttributes(player, Utils.attackDamage);
        exDamage += StableTierAttributeModifier.getModifierValue(player, StableTierAttributeModifier.playerExAttackDamage);
        // 请在上方添加

        double totalAttackDamage = baseAttackDamage + exDamage;
        double exRate = 0;
        exRate += MoonShield.damageEnhance(player);
        exRate += MoonKnife.damageEnhance(player);
        exRate += FantasyCurio.playerFantasyAttributeEnhance(player);
        exRate += AttackCurios1.playerAttackDamageEnhance(player);
        exRate += HarbingerMainHand.getAttackDamageRate(player);
        exRate += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.percentAttackDamageEnhance)
                + WraqCurios.CuriosAttribute.attributeValue(player, Utils.percentAttackDamageEnhance,
                StringUtils.RandomAttributes.percentAttackDamage);
        exRate += WraqPassiveEquip.PassiveEquip.getAttribute(player, Utils.percentAttackDamageEnhance);
        exRate += computeAllEquipSlotBaseAttributeValue(player, Utils.percentAttackDamageEnhance, false);
        exRate += SkyLineOffhand.getDynamicBonus(player, Utils.percentAttackDamageEnhance);
        exRate += AlchemyPlayerData.getEnhanceRate(player, Utils.attackDamage);
        exRate += StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerPercentAttackDamageModifier);
        exRate += StableTierAttributeModifier.getModifierValue(player, StableTierAttributeModifier.playerAttackDamageEnhance);
        exRate += InCuriosOrEquipSlotAttributesModify.getAttributes(player, Utils.percentAttackDamageEnhance);
        exRate += AttackCurios5.getExPercentAttackDamage(player);
        exRate += SevenShadePiece.getEnhanceValue(player, Utils.percentAttackDamageEnhance);
        exRate += DragonDiamond.getAttackDamageEnhance(player);
        // 精通：百分比攻击力 + 巫术叠层 / 主宰终极后加成
        exRate += MasteryBonusCache.stats(player).value(MasteryStat.PERCENT_ATTACK);
        exRate += MasteryCombat.percentAttack(player);

        totalAttackDamage *= (1 + exRate);

        if (data.contains("NetherRecallBuff") && data.getInt("NetherRecallBuff") > 0) {
            totalAttackDamage *= 0.5;
        }

        writeToCache(player, Utils.attackDamage, totalAttackDamage);
        return totalAttackDamage;
    }

    public static double critRate(Player player) {
        if (VolcanoArmor.isGuaranteedCrit(player) || ObsiManaArmor.isGuaranteedCrit(player)) {
            return 1;
        }
        if (canGetFromCache(player, Utils.critRate)) {
            return getFromCache(player, Utils.critRate);
        }
        CompoundTag data = player.getPersistentData();
        double critRate = 0.0d;
        Item mainhand = player.getItemInHand(InteractionHand.MAIN_HAND).getItem();
        CompoundTag stackmainhandtag = new CompoundTag();
        if (player.getItemInHand(InteractionHand.MAIN_HAND).getTagElement(Utils.MOD_ID) != null) {
            stackmainhandtag = player.getItemInHand(InteractionHand.MAIN_HAND).getOrCreateTagElement(Utils.MOD_ID);
        }
        critRate += computeAllEquipSlotBaseAttributeValue(player, Utils.critRate, false);
        critRate += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.critRate);
        critRate += handleAllEquipRandomAttribute(player, StringUtils.RandomAttributes.critRate);

        // 器灵属性加成
        critRate += WraqPassiveEquip.PassiveEquip.getAttribute(player, Utils.critRate);

        if (player.getEffect(ModEffects.CRITRATEUP.get()) != null && player.getEffect(ModEffects.CRITRATEUP.get()).getAmplifier() == 0)
            critRate += 0.2;
        if (player.getEffect(ModEffects.CRITRATEUP.get()) != null && player.getEffect(ModEffects.CRITRATEUP.get()).getAmplifier() == 1)
            critRate += 0.4;
        if (Compute.getBowSkillLevel(data, 11) > 0 && BowAttribute.isHandling(player)) {
            critRate += Compute.getBowSkillLevel(data, 11) * 0.02;
        } // 锻弦-平衡（手持弓时，获得额外2%暴击几率）
        if (SceptreAttribute.isHandling(player)) {
            critRate += Compute.getManaSkillLevel(data, 10) * 0.015; // 力凝魔核
        }

        int luckyAbilityPoint = data.getInt(StringUtils.Ability.Lucky);
        if (data.contains(StringUtils.Ability.Lucky) && data.getInt(StringUtils.Ability.Lucky) > 0) {
            critRate += luckyAbilityPoint * 0.001;
        }

        if (stackmainhandtag.contains(StringUtils.SoulEquipForge)
                && (SwordAttribute.isHandling(player) || BowAttribute.isHandling(player)))
            critRate +=
                    stackmainhandtag.getInt(StringUtils.SoulEquipForge) * SoulEquipAttribute.ForgingAddition.CritRate;

        critRate += WraqCurios.CuriosAttribute.attributeValue(player, Utils.critRate, StringUtils.RandomAttributes.critRate); // 新版饰品属性加成

        critRate += AttackCurios2.playerCritRateUp(player);
        critRate += BowCurios2.playerCritRateUp(player);
        critRate += StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerCritRateModifier);
        // 精通：暴击几率
        critRate += MasteryBonusCache.stats(player).value(MasteryStat.CRIT_RATE);
        // 请在上方添加
        double exRate = 0;
        exRate += AlchemyPlayerData.getEnhanceRate(player, Utils.critRate);
        critRate *= (1 + exRate);
        writeToCache(player, Utils.critRate, critRate);
        return critRate;
    }

    public static double critDamage(Player player) {
        if (canGetFromCache(player, Utils.critDamage)) {
            return getFromCache(player, Utils.critDamage);
        }
        CompoundTag data = player.getPersistentData();
        double critDamage = 1;
        Item mainhand = player.getItemInHand(InteractionHand.MAIN_HAND).getItem();
        CompoundTag stackmainhandtag = new CompoundTag();
        if (player.getItemInHand(InteractionHand.MAIN_HAND).getTagElement(Utils.MOD_ID) != null) {
            stackmainhandtag = player.getItemInHand(InteractionHand.MAIN_HAND).getOrCreateTagElement(Utils.MOD_ID);
        }

        critDamage += computeAllEquipSlotBaseAttributeValue(player, Utils.critDamage, false);
        // 计算随机属性装备数值
        critDamage += handleAllEquipRandomAttribute(player, StringUtils.RandomAttributes.critDamage);
        // 计算线性等级强度装备数值
        critDamage += computeAllEquipSlotXpLevelAttributeValue(player, Utils.xpLevelCritDamage, false);
        critDamage += WraqCurios.CuriosAttribute.attributeValue(player, Utils.xpLevelCritDamage,
                StringUtils.RandomAttributes.xpLevelCritDamage) * player.experienceLevel;
        critDamage += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.critDamage);
        if (player.getEffect(ModEffects.CRITDAMAGEUP.get()) != null && player.getEffect(ModEffects.CRITDAMAGEUP.get()).getAmplifier() == 0)
            critDamage += 0.1;
        if (player.getEffect(ModEffects.CRITDAMAGEUP.get()) != null && player.getEffect(ModEffects.CRITDAMAGEUP.get()).getAmplifier() == 1)
            critDamage += 0.2;

        if (Compute.getBowSkillLevel(data, 7) > 0 && BowAttribute.isHandling(player)) {
            critDamage += Compute.getBowSkillLevel(data, 7) * 0.04;
        } // 锻矢-锋利（手持弓时，获得2%暴击伤害）

        if (stackmainhandtag.contains(StringUtils.SoulEquipForge)
                && (SwordAttribute.isHandling(player) || BowAttribute.isHandling(player)))
            critDamage +=
                    stackmainhandtag.getInt(StringUtils.SoulEquipForge) * SoulEquipAttribute.ForgingAddition.CritDamage;

        if (player.getItemInHand(InteractionHand.OFF_HAND).is(ModItems.MANA_SHIELD.get())) {
            if (player.getHealth() / player.getMaxHealth() > 0.5) {
                critDamage += data.getDouble("HealthStealAfterCompute");
            }
        } // 封魔者法盾

        if (player.getItemInHand(InteractionHand.OFF_HAND).is(ModItems.MANA_KNIFE.get())) {
            critDamage += data.getDouble("HealthStealAfterCompute") * 1;
        } // 猎魔者小刀

        critDamage += WraqCurios.CuriosAttribute.attributeValue(player, Utils.critDamage, StringUtils.RandomAttributes.critDamage); // 新版饰品属性加成
        // 精通：暴击伤害
        critDamage += MasteryBonusCache.stats(player).value(MasteryStat.CRIT_DAMAGE);

        critDamage += WraqPassiveEquip.PassiveEquip.getAttribute(player, Utils.critDamage); // 器灵属性加成
        critDamage += CastleAttackArmor.ExAttributeValue(player, CastleAttackArmor.ExCritDamage);
        critDamage += AttackCurios1.playerCritDamageUp(player);
        critDamage += StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerCritDamageModifier);
        critDamage += AttackCurios5.getExCritDamage(player);
        // 请在上方添加
        double exRate = 0;
        exRate += FantasyCurio.playerFantasyAttributeEnhance(player);
        exRate += AttackCurios0.getPlayerFinalCritDamageEnhanceRate(player);
        exRate += AttackCurios2.playerCritDamageEnhance(player);
        exRate += BowCurios2.playerCritDamageEnhance(player);
        exRate += SkyNewRune.critDamageInfluence(player);
        exRate += AlchemyPlayerData.getEnhanceRate(player, Utils.critDamage);
        exRate += SilverDragonAssassinPickaxe.getCritDamageEnhanceRate(player);
        exRate += INaRiBow.getCritDamageEnhanceRate(player);
        critDamage *= (1 + exRate);

        if (player.getItemInHand(InteractionHand.OFF_HAND).is(ModItems.MANA_SHIELD.get())) {
            if (player.getHealth() / player.getMaxHealth() < 0.5) {
                data.putDouble("CritDamageAfterCompute", critDamage);
                critDamage = 0;
            }
        } // 封魔者法盾
        writeToCache(player, Utils.critDamage, critDamage);
        return critDamage;
    }

    public static double decreasePlayerCritDamage(Player player) {
        double rate = 0.0d;
        rate += computeAllEquipSlotBaseAttributeValue(player, Utils.critDamageDecrease, false);
        rate += ColdIronArmor.getPlayerCritDamageReductionRate(player);
        return rate;
    }

    public static double movementSpeedCommon(Player player) {
        if (canGetFromCache(player, Utils.movementSpeedCommon)) {
            return getFromCache(player, Utils.movementSpeedCommon);
        }
        double movementSpeedUp = 0;
        if (TowerMob.playerIsChallenging2Floor(player)) return 0;
        int tick = Tick.get();
        CompoundTag data = player.getPersistentData();
        ItemStack mainHandStack = player.getMainHandItem();
        Item mainHandItem = mainHandStack.getItem();
        CompoundTag mainHandTag = mainHandStack.getTagElement(Utils.MOD_ID);

        movementSpeedUp += computeAllEquipSlotBaseAttributeValue(player, Utils.movementSpeedCommon, true);
        movementSpeedUp += StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerMovementSpeedModifier);
        movementSpeedUp += ChangedAttributesModifier.getModifierValue(player, ChangedAttributesModifier.movementSpeedUp);
        // 平原靴子 - 平原之风：每损失1%生命值提供1%移动速度
        movementSpeedUp += PlainArmor.getMissingHealthMovementSpeed(player);
        // 生机魔力靴子：每损失1%生命值提供1.5%移动速度
        movementSpeedUp += LifeManaArmor.getMissingHealthMovementSpeed(player);

        if (data.contains(StringUtils.SakuraDemonSword) && data.getInt(StringUtils.SakuraDemonSword) > tick)
            movementSpeedUp += 0.2;
        // 妖刀-樱

        if (player.getEffect(ModEffects.SPEEDUP.get()) != null && player.getEffect(ModEffects.SPEEDUP.get()).getAmplifier() == 0)
            movementSpeedUp += 0.1;
        if (player.getEffect(ModEffects.SPEEDUP.get()) != null && player.getEffect(ModEffects.SPEEDUP.get()).getAmplifier() == 1)
            movementSpeedUp += 0.2;

        // 精密已改用独立精通效果，旧 Flexibility 不再提供移速/迅捷，避免与新效果双算

        if (Compute.getSwordSkillLevel(data, 9) > 0 && SwordAttribute.isHandling(player)) {
            movementSpeedUp += Compute.getSwordSkillLevel(data, 9) * 0.02;
        } // 剑舞（手持近战武器时，获得1%额外移动速度）

        if (Compute.getBowSkillLevel(data, 1) > 0 && BowAttribute.isHandling(player)) {
            movementSpeedUp += Compute.getBowSkillLevel(data, 1) * 0.01;
        } // 原野护符（持有弓时，获得1%的额外移动速度）

        if (Compute.getBowSkillLevel(data, 9) > 0 && BowAttribute.isHandling(player)) {
            movementSpeedUp += Compute.getBowSkillLevel(data, 9) * 0.02;
        } // 猎手本能（手持弓时，获得1%额外移动速度）

        if (Compute.getManaSkillLevel(data, 9) > 0 && SceptreAttribute.isHandling(player)) {
            movementSpeedUp += Compute.getManaSkillLevel(data, 9) * 0.02;
        } // 法师（手持法杖时，获得1%额外移动速度）

        if (mainHandTag != null && mainHandTag.contains(StringUtils.ManaCore.ManaCore)
                && mainHandTag.getString(StringUtils.ManaCore.ManaCore).
                equals(StringUtils.ManaCore.KazeCore)) {
            movementSpeedUp += 0.08;
        }

        if (WraqCurios.hasCurios(player, NewRuneItems.SKY_NEW_RUNE.get())){
            movementSpeedUp += 0.2;
        }

        movementSpeedUp += WraqCurios.CuriosAttribute.attributeValue(player, Utils.movementSpeedCommon,
                StringUtils.RandomAttributes.commonMovementSpeed); // 新版饰品属性加成

        movementSpeedUp += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.movementSpeedCommon);

        // 精通：疾行 + 动态移速（技能冷却/水下/旅行者/主宰终极）
        movementSpeedUp += MasteryBonusCache.stats(player).moveSpeed();
        movementSpeedUp += MasteryCombat.moveSpeed(player);

        // 上方添加
        double exRate = 0;
        exRate += FantasyCurio.playerFantasyAttributeEnhance(player);
        exRate += AlchemyPlayerData.getEnhanceRate(player, Utils.movementSpeedCommon);
        exRate += SevenShadePiece.getEnhanceValue(player, Utils.movementSpeedCommon);
        movementSpeedUp *= (1 + exRate);

        writeToCache(player, Utils.movementSpeedCommon, movementSpeedUp);
        return movementSpeedUp;
    }

    public static double movementSpeedCurrent(Player player) {
        double movementSpeed = movementSpeedCommon(player);
        if (!Damage.playerIsInBattle(player)) movementSpeed += movementSpeedWithoutBattle(player);
        return movementSpeed;
    }

    public static double movementSpeedWithoutBattle(Player player) {
        if (TowerMob.playerIsChallenging2Floor(player)) return 0;
        if (canGetFromCache(player, Utils.movementSpeedWithoutBattle)) {
            return getFromCache(player, Utils.movementSpeedWithoutBattle);
        }
        double speedUp = 0;
        Item leggings = player.getItemBySlot(EquipmentSlot.LEGS).getItem();

        CompoundTag stackmainhandtag = new CompoundTag();

        if (player.getItemInHand(InteractionHand.MAIN_HAND).getTagElement(Utils.MOD_ID) != null) {
            stackmainhandtag = player.getItemInHand(InteractionHand.MAIN_HAND).getOrCreateTagElement(Utils.MOD_ID);
        }

        speedUp += computeAllEquipSlotBaseAttributeValue(player, Utils.movementSpeedWithoutBattle, false);

        speedUp += handleAllEquipRandomAttribute(player, StringUtils.RandomAttributes.movementSpeedWithoutBattle);

        speedUp += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.movementSpeedWithoutBattle);

        if (leggings.equals(ModItems.MINE_PANTS.get()) && (Utils.overworldIsNight || player.getY() < 63))
            speedUp += 0.4;
        // 矿工裤被动

        if (stackmainhandtag.contains(StringUtils.SoulEquipForge)) speedUp +=
                stackmainhandtag.getInt(StringUtils.SoulEquipForge) * SoulEquipAttribute.ForgingAddition.MovementSpeed;

        speedUp += WraqCurios.CuriosAttribute.attributeValue(player, Utils.movementSpeedWithoutBattle,
                StringUtils.RandomAttributes.movementSpeed); // 新版饰品属性加成
        speedUp += WraqPassiveEquip.PassiveEquip.getAttribute(player, Utils.movementSpeedWithoutBattle); // 器灵属性加成
        speedUp += StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerMovementSpeedWithoutBattleModifier);
        // 精通：脱战移速
        speedUp += MasteryCombat.outOfCombatMove(player);

        // 请在上方添加
        double exRate = 0;
        exRate += FantasyCurio.playerFantasyAttributeEnhance(player);
        speedUp *= (1 + exRate);

        writeToCache(player, Utils.movementSpeedWithoutBattle, speedUp);
        return speedUp;
    }

    public static double expUp(Player player) {
        if (canGetFromCache(player, Utils.expUp)) {
            return getFromCache(player, Utils.expUp);
        }
        CompoundTag data = player.getPersistentData();
        double expUp = 0;
        expUp += computeAllEquipSlotBaseAttributeValue(player, Utils.expUp, false);
        int luckyAbilityPoint = data.getInt(StringUtils.Ability.Lucky);
        if (data.contains(StringUtils.Ability.Lucky) && data.getInt(StringUtils.Ability.Lucky) > 0) {
            expUp += luckyAbilityPoint * 0.01;
        }
        expUp += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.expUp);
        expUp += WraqCurios.CuriosAttribute.attributeValue(player, Utils.expUp, StringUtils.RandomAttributes.expUp); // 新版饰品属性加成
        expUp += WraqPassiveEquip.PassiveEquip.getAttribute(player, Utils.expUp); // 器灵属性加成
        int tier = PlanPlayer.getPlayerTier(player);
        expUp += new double[]{0, 1, 2, 3}[tier];
        expUp += LabourDayOldCoin.getExExpUp();
        expUp += SpecialEventCommon.getExExpUp();
        // 请在上方添加
        double exRate = 0;
        exRate += FantasyCurio.playerFantasyAttributeEnhance(player);
        exRate += AlchemyPlayerData.getEnhanceRate(player, Utils.expUp);
        expUp *= (1 + exRate);
        writeToCache(player, Utils.expUp, expUp);
        return expUp;
    }

    public static double defence(Player player) {
        if (canGetFromCache(player, Utils.defence)) {
            return getFromCache(player, Utils.defence);
        }
        int TickCount = Tick.get();
        CompoundTag data = player.getPersistentData();
        double baseDefence = player.experienceLevel * 0.2;
        double exDefence = 0.0d;
        Item leggings = player.getItemBySlot(EquipmentSlot.LEGS).getItem();

        baseDefence += computeAllEquipSlotBaseAttributeValue(player, Utils.defence, true);
        baseDefence += handleAllEquipRandomAttribute(player, StringUtils.RandomAttributes.defence);
        exDefence += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.defence);

        // 计算线性等级强度装备数值
        baseDefence += computeAllEquipSlotXpLevelAttributeValue(player, Utils.xpLevelDefence, false);

        baseDefence += WraqCurios.CuriosAttribute.attributeValue(player, Utils.xpLevelDefence,
                StringUtils.RandomAttributes.xpLevelDefence) * player.experienceLevel;

        // 以下为额外护甲
        // 森林胸甲 - 森之壁垒：生命值低于50%时获得20额外护甲
        exDefence += ForestArmor.getLowHealthDefence(player);
        // 生机魔力胸甲 - 生命值低于50%时获得20额外护甲
        exDefence += LifeManaArmor.getLowHealthDefence(player);
        if (player.getEffect(ModEffects.DefenceUP.get()) != null
                && player.getEffect(ModEffects.DefenceUP.get()).getAmplifier() == 0) {
            exDefence += baseDefence * 0.25 + 5;
        }
        if (player.getEffect(ModEffects.DefenceUP.get()) != null
                && player.getEffect(ModEffects.DefenceUP.get()).getAmplifier() == 1) {
            exDefence += baseDefence * 0.40 + 10;
        }
        if (leggings.equals(ModItems.MINE_PANTS.get()) && (Utils.overworldIsNight || player.getY() < 63))
            exDefence += 1;
        // 矿工裤被动

        if (data.getInt(StringUtils.PlainSwordActive.PlainSceptre) > TickCount) exDefence += 1;

        if (Utils.MineShieldEffect.containsKey(player) && Utils.MineShieldEffect.get(player) > TickCount) {
            exDefence += player.experienceLevel;
        }

        if (Utils.MeteoriteDefenceMap.containsKey(player) && Utils.MeteoriteDefenceTimeMap.get(player) > TickCount) {
            exDefence += Utils.MeteoriteDefenceMap.get(player) * 0.01;
        }

        if (Utils.SnowShieldPlayerEffectTickMap.containsKey(player) && Utils.SnowShieldPlayerEffectTickMap.get(player) > TickCount) {
            exDefence += Utils.SnowShieldPlayerEffectMap.get(player);
        } // 玉山圆盾

        exDefence += WraqCurios.CuriosAttribute.attributeValue(player, Utils.defence, StringUtils.RandomAttributes.defence); // 新版饰品属性加成

        exDefence += WraqPassiveEquip.PassiveEquip.getAttribute(player, Utils.defence); // 器灵属性加成

        exDefence += CastleAttackArmor.ExAttributeValue(player, CastleAttackArmor.ExDefence);
        exDefence += CastleManaArmor.ExAttributeValue(player, CastleManaArmor.ExDefence);
        exDefence += CastleSwiftArmor.ExAttributeValue(player, CastleSwiftArmor.ExDefence);
        exDefence += InCuriosOrEquipSlotAttributesModify.getAttributes(player, Utils.defence);
        exDefence += StableTierAttributeModifier.getModifierValue(player, StableTierAttributeModifier.defence);
        exDefence += StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerDefenceModifier);
        exDefence += SevenShadePiece.getEnhanceValue(player, Utils.defence);
        // 精通：固定护甲
        exDefence += MasteryBonusCache.stats(player).value(MasteryStat.ARMOR);
        exDefence += SkyLineOffhand.getDynamicBonus(player, Utils.defence);

        // 请在上方添加
        double totalDefence = baseDefence + exDefence;
        double exRate = 0;
        exRate += EarthPower.PlayerDefenceEnhance(player);
        exRate += FantasyCurio.playerFantasyAttributeEnhance(player);
        exRate += MineShield.defenceEnhance(player);
        exRate += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.percentDefenceEnhance) +
                WraqCurios.CuriosAttribute.attributeValue(player, Utils.percentDefenceEnhance,
                        StringUtils.RandomAttributes.percentDefenceEnhance);
        exRate += WraqPassiveEquip.PassiveEquip.getAttribute(player, Utils.percentDefenceEnhance);
        exRate += StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerPercentDefenceModifier);
        exRate += AlchemyPlayerData.getEnhanceRate(player, Utils.defence);
        exRate += InCuriosOrEquipSlotAttributesModify.getAttributes(player, Utils.percentDefenceEnhance);
        exRate += computeAllEquipSlotBaseAttributeValue(player, Utils.percentDefenceEnhance, false);
        // 精通：百分比双抗 + 受控时双抗
        exRate += MasteryCombat.percentDefenses(player);
        totalDefence *= (1 + exRate);
        totalDefence -= StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerDefenceDecreaseModifier);
        totalDefence = Math.max(0, totalDefence);
        writeToCache(player, Utils.defence, totalDefence);
        return totalDefence;
    }

    public static double damageDirectDecrease(Player player) {
        double value = 0;
        CompoundTag data = player.getPersistentData();

        int powerAbilityPoint = data.getInt(StringUtils.Ability.Power);
        if (data.contains(StringUtils.Ability.Power) && data.getInt(StringUtils.Ability.Power) > 0) {
            value += powerAbilityPoint * 5;
        } // 能力

        return value;
    }

    public static double getHealingAmplification(Player player) {
        if (canGetFromCache(player, Utils.healingAmplification)) {
            return getFromCache(player, Utils.healingAmplification);
        }
        int tick = Tick.get();
        double healEffectUp = 1;
        CompoundTag data = player.getPersistentData();
        healEffectUp += computeAllEquipSlotBaseAttributeValue(player, Utils.healingAmplification, false);
        int vitalityAbilityPoint = data.getInt(StringUtils.Ability.Vitality);
        if (data.contains(StringUtils.Ability.Vitality) && data.getInt(StringUtils.Ability.Vitality) > 0) {
            healEffectUp += vitalityAbilityPoint * 0.01;
        }
        if (data.getInt(StringUtils.MineMonsterEffect) >= tick) healEffectUp -= 0.8;

        healEffectUp += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.healingAmplification);
        healEffectUp += WraqCurios.CuriosAttribute.attributeValue(player, Utils.healingAmplification, StringUtils.RandomAttributes.healEffectUp); // 新版饰品属性加成
        healEffectUp += StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerHealAmplifierModifier);

        writeToCache(player, Utils.healingAmplification, healEffectUp * (1 - healEffectDecrease(player)));
        return healEffectUp * (1 - healEffectDecrease(player));
    }

    public static double healEffectDecrease(Player player) {
        double rate = 0;
        rate += StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerHealAmplifierReductionModifier);
        return rate;
    }

    public static double extraSwiftness(Player player) {
        if (canGetFromCache(player, Utils.swiftnessUp)) {
            return getFromCache(player, Utils.swiftnessUp);
        }
        CompoundTag data = player.getPersistentData();
        int TickCount = Tick.get();
        double swiftnessUp = 0.0d;
        swiftnessUp += computeAllEquipSlotBaseAttributeValue(player, Utils.swiftnessUp, false);
        // 精密已改用独立精通效果，旧 Flexibility 不再提供迅捷
        if (Utils.SpringScaleTime.containsKey(player) && Utils.SpringScaleTime.get(player) > TickCount) {
            int SwordSkill = data.getInt(StringUtils.SkillArray[0]);
            int BowSkill = data.getInt(StringUtils.SkillArray[1]);
            int ManaSkill = data.getInt(StringUtils.SkillArray[2]);
            if (BowSkill > Math.max(SwordSkill, ManaSkill)) swiftnessUp += Utils.SpringScaleEffect.get(player) + 1;
        } //年兽鳞片
        swiftnessUp += WraqCurios.CuriosAttribute.attributeValue(player, Utils.swiftnessUp,
                StringUtils.RandomAttributes.swiftnessUp); // 新版饰品属性加成
        swiftnessUp += WraqPassiveEquip.PassiveEquip.getAttribute(player, Utils.swiftnessUp); // 器灵属性加成
        swiftnessUp += CastleSwiftArmor.ExAttributeValue(player, CastleSwiftArmor.ExSwiftnessUp);
        swiftnessUp += StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerSwiftnessModifier);
        // 请在上方添加
        double exRate = 0;
        exRate += FantasyCurio.playerFantasyAttributeEnhance(player);
        exRate += BowCurios0.getSwiftnessUpRate(player);
        swiftnessUp *= (1 + exRate);
        writeToCache(player, Utils.swiftnessUp, swiftnessUp);
        return swiftnessUp;
    }

    public static double attackRangeUp(Player player) {
        if (canGetFromCache(player, Utils.attackRangeUp)) {
            return getFromCache(player, Utils.attackRangeUp);
        }
        CompoundTag data = player.getPersistentData();
        double rangeUp = 0.0d;
        if (Compute.getSwordSkillLevel(data, 11) > 0 && SwordAttribute.isHandling(player)) {
            rangeUp += Compute.getSwordSkillLevel(data, 11) * 0.2;
        }

        if (Compute.isOnSky(player) && WraqCurios.CuriosAttribute.getDistinctCuriosSet(player).stream().anyMatch(item -> {
            return MidAutumnLetterCurio.items.contains(item);
        })) {
            rangeUp += 4;
        }

        // 请在上方添加
        double exRate = 0;
        exRate += FantasyCurio.playerFantasyAttributeEnhance(player);
        rangeUp *= (1 + exRate);
        writeToCache(player, Utils.attackRangeUp, rangeUp);
        return rangeUp;
    }

    public static double powerReleaseSpeed(Player player) {
        if (TowerMob.playerIsChallenging2Floor(player)) {
            return 0;
        }
        if (player.isCreative()) {
            return 100;
        }
        if (canGetFromCache(player, Utils.coolDownDecrease)) {
            return getFromCache(player, Utils.coolDownDecrease);
        }
        CompoundTag data = player.getPersistentData();
        double releaseSpeed = 0;
        Item mainhand = player.getItemInHand(InteractionHand.MAIN_HAND).getItem();
        releaseSpeed += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.coolDownDecrease);
        releaseSpeed += computeAllEquipSlotBaseAttributeValue(player, Utils.coolDownDecrease, false);
        releaseSpeed += SkyLineOffhand.getDynamicBonus(player, Utils.coolDownDecrease);

        releaseSpeed += handleAllEquipRandomAttribute(player, StringUtils.RandomAttributes.coolDown);

        if (player.getEffect(ModEffects.COOLDOWNUP.get()) != null && player.getEffect(ModEffects.COOLDOWNUP.get()).getAmplifier() == 0)
            releaseSpeed += 0.2;
        if (player.getEffect(ModEffects.COOLDOWNUP.get()) != null && player.getEffect(ModEffects.COOLDOWNUP.get()).getAmplifier() == 1)
            releaseSpeed += 0.4;
        if (Compute.getSwordSkillLevel(data, 7) > 0 && mainhand instanceof SwordAttribute)
            releaseSpeed += Compute.getSwordSkillLevel(data, 7) * 0.03; // 冷静（手持近战武器时，获得3%冷却缩减）

        if (Compute.getManaSkillLevel(data, 7) > 0 && SceptreAttribute.isHandling(player))
            releaseSpeed += Compute.getManaSkillLevel(data, 7) * 0.03; // 冷静（手持法杖时，获得3%冷却缩减）

        releaseSpeed += EarthPower.PlayerCoolDownEnhance(player); // 地蕴法术

        releaseSpeed += WraqCurios.CuriosAttribute.attributeValue(player, Utils.coolDownDecrease, StringUtils.RandomAttributes.coolDown); // 新版饰品属性加成
        releaseSpeed += CastleManaArmor.ExAttributeValue(player, CastleManaArmor.ExCoolDownDecrease);

        int luckyAbilityPoint = data.getInt(StringUtils.Ability.Lucky);
        if (data.contains(StringUtils.Ability.Lucky) && data.getInt(StringUtils.Ability.Lucky) > 0) {
            releaseSpeed += luckyAbilityPoint * 0.01;
        }

        releaseSpeed += StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerCooldownModifier);
        releaseSpeed += InCuriosOrEquipSlotAttributesModify.getAttributes(player, Utils.coolDownDecrease);
        if (SceptreAttribute.isHandling(player)) {
            releaseSpeed += Compute.getManaSkillLevel(data, 11) * 0.03; // 术法全析
        }
        releaseSpeed += SevenShadePiece.getEnhanceValue(player, Utils.coolDownDecrease);

        // 精通：超然
        releaseSpeed += MasteryBonusCache.stats(player).haste();

        // 请在上方添加
        double exRate = 0;
        exRate += FantasyCurio.playerFantasyAttributeEnhance(player);
        exRate += AlchemyPlayerData.getEnhanceRate(player, Utils.coolDownDecrease);
        releaseSpeed *= (1 + exRate);

        writeToCache(player, Utils.coolDownDecrease, releaseSpeed);
        return releaseSpeed;
    }

    public static double coolDownDecrease(Player player) {
        return 1 - (2 / (2 + (powerReleaseSpeed(player))));
    }

    public static double defencePenetration(Player player) {
        if (canGetFromCache(player, Utils.defencePenetration)) {
            return getFromCache(player, Utils.defencePenetration);
        }
        double defenceRate = 1;
        defenceRate *= (1 - computeAllEquipSlotBaseAttributeValue(player, Utils.defencePenetration, false));

        if (player.getEffect(ModEffects.BREAKDefenceUP.get()) != null && player.getEffect(ModEffects.BREAKDefenceUP.get()).getAmplifier() == 0)
            defenceRate *= (1 - 0.20);
        if (player.getEffect(ModEffects.BREAKDefenceUP.get()) != null && player.getEffect(ModEffects.BREAKDefenceUP.get()).getAmplifier() == 1)
            defenceRate *= (1 - 0.45);

        if (Utils.MeteoriteAttackTimeMap.containsKey(player) && Utils.MeteoriteAttackTimeMap.get(player) > Tick.get()) {
            defenceRate *= (1 - 0.2);
        }
        defenceRate *= (1 - StableAttributesModifier
                .getModifierValue(player, StableAttributesModifier.playerDefencePenetrationModifier));
        double decreaseRate = 0;
        decreaseRate += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.defencePenetration);
        if (decreaseRate > 0) {
            defenceRate *= (1 - decreaseRate);
        }
        defenceRate *= (1 - WraqCurios.CuriosAttribute.attributeValue(player,
                Utils.defencePenetration, StringUtils.RandomAttributes.defencePenetration)); // 新版饰品属性加成
        defenceRate *= (1 - StableTierAttributeModifier
                .getModifierValue(player, StableTierAttributeModifier.playerDefencePenetration));
        defenceRate *= (1 - WraqPassiveEquip.PassiveEquip.getAttribute(player, Utils.defencePenetration));
        defenceRate *= (1 - IceHolyCrest.getExDefencePenetration(player));
        defenceRate *= (1 - WhetstonePenetration.getExPenetration(player));
        defenceRate *= (1 - QuiverPenetration.getExPenetration(player));
        // 精通：双穿（护甲）
        defenceRate *= (1 - MasteryBonusCache.stats(player).armorPen());
        // 请在上方添加
        writeToCache(player, Utils.defencePenetration, 1 - defenceRate);
        return 1 - defenceRate;
    }

    public static double defencePenetration0(Player player) {
        if (canGetFromCache(player, Utils.defencePenetration0)) {
            return getFromCache(player, Utils.defencePenetration0);
        }
        CompoundTag data = player.getPersistentData();
        double defencePenetration0 = 0;
        Item mainhand = player.getItemInHand(InteractionHand.MAIN_HAND).getItem();
        CompoundTag stackmainhandtag = new CompoundTag();
        if (player.getItemInHand(InteractionHand.MAIN_HAND).getTagElement(Utils.MOD_ID) != null) {
            stackmainhandtag = player.getItemInHand(InteractionHand.MAIN_HAND).getOrCreateTagElement(Utils.MOD_ID);
        }
        defencePenetration0 += handleAllEquipRandomAttribute(player, StringUtils.RandomAttributes.defencePenetration0);
        defencePenetration0 += computeAllEquipSlotXpLevelAttributeValue(player, Utils.xpLevelDefencePenetration0, false);
        defencePenetration0 += WraqCurios.CuriosAttribute.attributeValue(player, Utils.xpLevelDefencePenetration0,
                StringUtils.RandomAttributes.xpLevelDefencePenetration0) * player.experienceLevel;

        // 器灵属性加成
        defencePenetration0 += WraqPassiveEquip.PassiveEquip.getAttribute(player, Utils.defencePenetration0);

        defencePenetration0 += computeAllEquipSlotBaseAttributeValue(player, Utils.defencePenetration0, false);

        if (stackmainhandtag.contains(StringUtils.SoulEquipForge)
                && (SwordAttribute.isHandling(player) || BowAttribute.isHandling(player)))
            defencePenetration0 +=
                    stackmainhandtag.getInt(StringUtils.SoulEquipForge) * SoulEquipAttribute.ForgingAddition.DefencePenetration0;

        if (mainhand.equals(ModItems.SHIP_BOW.get())) {
            Set<Player> serverPlayerList = Compute.getNearPlayer(player.level(), player.position(), 8);
            AtomicInteger Count = new AtomicInteger();
            serverPlayerList.forEach(player1 -> {
                if (player1.distanceTo(player) <= 6) Count.getAndIncrement();
            });
            defencePenetration0 += 2.5 * Math.min(Count.get(), 4);
        }

        defencePenetration0 += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.defencePenetration0);
        defencePenetration0 += WraqCurios.CuriosAttribute.attributeValue(player, Utils.defencePenetration0, StringUtils.RandomAttributes.defencePenetration0); // 新版饰品属性加成

        defencePenetration0 += StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerDefencePenetration0Modifier);
        defencePenetration0 += InCuriosOrEquipSlotAttributesModify.getAttributes(player, Utils.defencePenetration0);
        defencePenetration0 += StableTierAttributeModifier.getModifierValue(player, StableTierAttributeModifier.playerDefencePenetration0);
        defencePenetration0 += WhetstonePenetration0.getExPenetration(player);
        defencePenetration0 += QuiverPenetration0.getExPenetration(player);
        // 精通：固定护甲穿透
        defencePenetration0 += MasteryCombat.flatArmorPen(player);
        // 请在上方添加
        double exRate = 0;
        exRate += FantasyCurio.playerFantasyAttributeEnhance(player);
        exRate += AlchemyPlayerData.getEnhanceRate(player, Utils.defencePenetration0);
        defencePenetration0 *= (1 + exRate);

        writeToCache(player, Utils.defencePenetration0, defencePenetration0);
        return defencePenetration0;
    }

    public static double healthRecover(Player player) {
        if (canGetFromCache(player, Utils.healthRecover)) {
            return getFromCache(player, Utils.healthRecover);
        }
        double healthRecover = 5 + player.experienceLevel * 0.1;
        CompoundTag data = player.getPersistentData();

        // 处理随机属性装备
        healthRecover += handleAllEquipRandomAttribute(player, StringUtils.RandomAttributes.healthRecover);

        // 处理宝石属性
        healthRecover += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.healthRecover);

        // 处理基础属性
        healthRecover += computeAllEquipSlotBaseAttributeValue(player, Utils.healthRecover, true);

        // 处理主动被动等额外属性

        if (player.getEffect(ModEffects.HEALTHRECOVER.get()) != null && player.getEffect(ModEffects.HEALTHRECOVER.get()).getAmplifier() == 0)
            healthRecover += player.getMaxHealth() * 0.025;
        if (player.getEffect(ModEffects.HEALTHRECOVER.get()) != null && player.getEffect(ModEffects.HEALTHRECOVER.get()).getAmplifier() == 1)
            healthRecover += player.getMaxHealth() * 0.05;

        int vitalityAbilityPoint = data.getInt(StringUtils.Ability.Vitality);
        if (data.contains(StringUtils.Ability.Vitality) && data.getInt(StringUtils.Ability.Vitality) > 0) {
            healthRecover += vitalityAbilityPoint;
        }

        healthRecover += WraqCurios.CuriosAttribute
                .attributeValue(player, Utils.healthRecover, StringUtils.RandomAttributes.healthRecover);
        healthRecover += PlainNewRune.playerHealthRecover(player);
        healthRecover += ForestNewRune.playerHealthRecoverUp(player);
        healthRecover += StableAttributesModifier.getModifierValue(player,
                StableAttributesModifier.playerHealthRecoverModifier);
        healthRecover += SevenShadePiece.getEnhanceValue(player, Utils.healthRecover);
        // 精通：固定生命回复 + 百分比生命回复
        healthRecover += MasteryBonusCache.stats(player).value(MasteryStat.HEALTH_REGEN);
        healthRecover += MasteryBonusCache.stats(player).value(MasteryStat.PERCENT_HEALTH_REGEN)
                * player.getMaxHealth();

        // 最大生命值百分比生命回复
        healthRecover += computeAllEquipSlotBaseAttributeValue(player, Utils.percentHealthRecover, false)
                * player.getMaxHealth();
        healthRecover += SkyLineOffhand.getDynamicBonus(player, Utils.percentHealthRecover)
                * player.getMaxHealth();
        healthRecover += StableAttributesModifier.getModifierValue(player,
                StableAttributesModifier.playerPercentHealthRecoverModifier) * player.getMaxHealth();
        healthRecover += WraqCurios.CuriosAttribute
                .attributeValue(player, Utils.percentHealthRecover,
                        StringUtils.RandomAttributes.percentHealthRecover) * player.getMaxHealth();
        healthRecover += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.percentHealthRecover)
                * player.getMaxHealth();
        healthRecover += InCuriosOrEquipSlotAttributesModify.getAttributes(player, Utils.percentHealthRecover)
                * player.getMaxHealth();

        // 请在上方添加
        double exRate = 0;
        exRate += FantasyCurio.playerFantasyAttributeEnhance(player);
        exRate += AlchemyPlayerData.getEnhanceRate(player, Utils.healthRecover);
        healthRecover *= (1 + exRate);

        writeToCache(player, Utils.healthRecover, healthRecover);
        return Math.max(0, healthRecover);
    }

    public static double maxHealth(Player player) {
        if (canGetFromCache(player, Utils.maxHealth)) {
            return getFromCache(player, Utils.maxHealth);
        }
        double maxHealth = 200 + player.experienceLevel * 40;
        CompoundTag data = player.getPersistentData();
        maxHealth += computeAllEquipSlotBaseAttributeValue(player, Utils.maxHealth, true);
        maxHealth += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.maxHealth);
        maxHealth += handleAllEquipRandomAttribute(player, StringUtils.RandomAttributes.maxHealth);
        int vitalityAbilityPoint = data.getInt(StringUtils.Ability.Vitality);
        if (data.contains(StringUtils.Ability.Vitality) && data.getInt(StringUtils.Ability.Vitality) > 0) {
            maxHealth += vitalityAbilityPoint * 40;
        }
        maxHealth += WraqCurios.CuriosAttribute.attributeValue(player, Utils.maxHealth,
                StringUtils.RandomAttributes.maxHealth); // 新版饰品属性加成
        maxHealth += WraqPassiveEquip.PassiveEquip.getAttribute(player, Utils.maxHealth); // 器灵属性加成
        maxHealth += CastleAttackArmor.ExAttributeValue(player, CastleAttackArmor.ExMaxHealth);
        maxHealth += CastleManaArmor.ExAttributeValue(player, CastleManaArmor.ExMaxHealth);
        maxHealth += CastleSwiftArmor.ExAttributeValue(player, CastleSwiftArmor.ExMaxHealth);
        maxHealth += StableTierAttributeModifier.getModifierValue(player,
                StableTierAttributeModifier.playerMaxHealthExValue);
        maxHealth += StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerMaxHealth);
        // 精通：固定生命值
        maxHealth += MasteryBonusCache.stats(player).value(MasteryStat.HEALTH);
        // 请在上方添加
        double exRate = 0;
        exRate += FantasyCurio.playerFantasyAttributeEnhance(player);
        exRate += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.percentMaxHealthEnhance) +
                WraqCurios.CuriosAttribute.attributeValue(player, Utils.percentMaxHealthEnhance,
                        StringUtils.RandomAttributes.percentMaxHealthEnhance);
        exRate += WraqPassiveEquip.PassiveEquip.getAttribute(player, Utils.percentMaxHealthEnhance);
        exRate += Compute.getPlayerPotionEffectRate(player, ModEffects.GIANT.get(), 0.15, 0.25);
        exRate += AlchemyPlayerData.getEnhanceRate(player, Utils.maxHealth);
        exRate += InCuriosOrEquipSlotAttributesModify.getAttributes(player, Utils.percentMaxHealthEnhance);
        exRate += SevenShadePiece.getEnhanceValue(player, Utils.percentMaxHealthEnhance);
        exRate += StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerPercentMaxHealth);
        exRate += computeAllEquipSlotBaseAttributeValue(player, Utils.percentMaxHealthEnhance, false);
        exRate += StableTierAttributeModifier.getModifierValue(player,
                StableTierAttributeModifier.playerPercentMaxHealthExValue);
        exRate += MasteryBonusCache.stats(player).value(MasteryStat.PERCENT_HEALTH);
        maxHealth *= (1 + exRate);
        writeToCache(player, Utils.maxHealth, maxHealth);
        return maxHealth;
    }

    public static double getBaseManaDamage(Player player) {
        double baseDamage = 0;
        baseDamage += computeAllEquipSlotBaseAttributeValue(player, Utils.manaDamage, true);
        if (SceptreAttribute.isHandling(player)) {
            baseDamage += computeAllEquipSlotBaseAttributeValue(player, Utils.adaptivePower, true);
        }
        baseDamage += handleAllEquipRandomAttribute(player, StringUtils.RandomAttributes.manaDamage);
        baseDamage += computeAllEquipSlotXpLevelAttributeValue(player, Utils.xpLevelManaDamage, true);
        return baseDamage;
    }

    public static double manaDamage(Player player) {
        // 校验主手是否过期
        if (!ExpiredSystem.checkMainHandValid(player)) {
            return 0;
        }

        if (canGetFromCache(player, Utils.manaDamage)) {
            return getFromCache(player, Utils.manaDamage);
        }

        int tickCount = Tick.get();
        double baseDamage = 0;
        double exDamage = 0;
        Item leggings = player.getItemBySlot(EquipmentSlot.LEGS).getItem();
        CompoundTag data = player.getPersistentData();
        CompoundTag mainHandItemTag = new CompoundTag();
        if (player.getItemInHand(InteractionHand.MAIN_HAND).getTagElement(Utils.MOD_ID) != null) {
            mainHandItemTag = player.getItemInHand(InteractionHand.MAIN_HAND).getOrCreateTagElement(Utils.MOD_ID);
        }

        baseDamage += computeAllEquipSlotBaseAttributeValue(player, Utils.manaDamage, true);
        if (SceptreAttribute.isHandling(player)) {
            baseDamage += computeAllEquipSlotBaseAttributeValue(player, Utils.adaptivePower, true);
        }
        baseDamage += handleAllEquipRandomAttribute(player, StringUtils.RandomAttributes.manaDamage);
        baseDamage += computeAllEquipSlotXpLevelAttributeValue(player, Utils.xpLevelManaDamage, true);
        exDamage += WraqCurios.CuriosAttribute.attributeValue(player, Utils.xpLevelManaDamage,
                StringUtils.RandomAttributes.xpLevelManaDamage) * player.experienceLevel;
        exDamage += WraqPassiveEquip.PassiveEquip.getAttribute(player, Utils.xpLevelManaDamage) * player.experienceLevel;
        exDamage += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.manaDamage);
        exDamage += StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerManaDamageModifier);

        if (player.getEffect(ModEffects.MANADAMAGEUP.get()) != null && player.getEffect(ModEffects.MANADAMAGEUP.get()).getAmplifier() == 0)
            exDamage += baseDamage * 0.25 + 25;
        if (player.getEffect(ModEffects.MANADAMAGEUP.get()) != null && player.getEffect(ModEffects.MANADAMAGEUP.get()).getAmplifier() == 1)
            exDamage += baseDamage * 0.4 + 40;

        int intelligentAbilityPoint = data.getInt(StringUtils.Ability.Intelligent);
        if (data.contains(StringUtils.Ability.Intelligent) && data.getInt(StringUtils.Ability.Intelligent) > 0) {
            exDamage += intelligentAbilityPoint * 2;
        } // 能力

        if (leggings.equals(ModItems.MINE_PANTS.get()) && (Utils.overworldIsNight || player.getY() < 63))
            exDamage += 75;
        // 矿工裤被动

        if (mainHandItemTag.contains(StringUtils.SoulEquipForge) && SceptreAttribute.isHandling(player))
            exDamage +=
                    mainHandItemTag.getInt(StringUtils.SoulEquipForge) * SoulEquipAttribute.ForgingAddition.ManaAttackDamage;

        if (Utils.SpringScaleTime.containsKey(player) && Utils.SpringScaleTime.get(player) > tickCount) {
            int SwordSkill = data.getInt(StringUtils.SkillArray[0]);
            int BowSkill = data.getInt(StringUtils.SkillArray[1]);
            int ManaSkill = data.getInt(StringUtils.SkillArray[2]);
            if (ManaSkill > Math.max(SwordSkill, BowSkill))
                exDamage += (Utils.SpringScaleEffect.get(player) + 1) * 0.1 * baseDamage;
        } //年兽鳞片

        if (Utils.MeteoriteAttackTimeMap.containsKey(player) && Utils.MeteoriteAttackTimeMap.get(player) > tickCount) {
            exDamage += baseDamage * 0.1;
        }

        if (Utils.EarthManaCurios.containsKey(player) && Utils.EarthManaCurios.get(player)) exDamage += 400;

        if (Utils.DevilEarthManaCurios.containsKey(player) && Utils.DevilEarthManaCurios.get(player)) exDamage += 1600;

        exDamage += baseDamage * EarthPower.PlayerDamageEnhance(player);
        exDamage += WraqCurios.CuriosAttribute.attributeValue(player, Utils.manaDamage, StringUtils.RandomAttributes.manaDamage); // 新版饰品属性加成

        exDamage += WraqPassiveEquip.PassiveEquip.getAttribute(player, Utils.manaDamage); // 器灵属性加成
        exDamage += CastleManaArmor.ExAttributeValue(player, CastleManaArmor.ExManaDamage);
        exDamage += LifeElementSceptre.ExManaDamage(player);
        /*exDamage += CastleNewRune.manaDamage(player);*/
        exDamage += InCuriosOrEquipSlotAttributesModify.getAttributes(player, Utils.manaDamage);
        exDamage += ChangedAttributesModifier.getModifierValue(player, ChangedAttributesModifier.exManaDamage);
        exDamage += ManaCurios4.getExManaDamage(player);
        // 请在上方添加
        double totalDamage = baseDamage + exDamage;
        double exRate = 0;
        exRate += MoonBook.damageEnhance(player);
        exRate += FantasyCurio.playerFantasyAttributeEnhance(player);
        exRate += ManaCurios0.getPlayerFinalManaDamageEnhance(player);
        exRate += ManaCurios2.playerFinalManaDamageEnhance(player);
        exRate += HarbingerMainHand.getManaDamageRate(player);
        exRate += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.percentManaDamageEnhance) +
                WraqCurios.CuriosAttribute.attributeValue(player, Utils.percentManaDamageEnhance,
                        StringUtils.RandomAttributes.percentManaDamageEnhance);
        exRate += WraqPassiveEquip.PassiveEquip.getAttribute(player, Utils.percentManaDamageEnhance);
        exRate += computeAllEquipSlotBaseAttributeValue(player, Utils.percentManaDamageEnhance, false);
        exRate += SkyLineOffhand.getDynamicBonus(player, Utils.percentManaDamageEnhance);
        exRate += AlchemyPlayerData.getEnhanceRate(player, Utils.manaDamage);
        exRate += StableAttributesModifier
                .getModifierValue(player, StableAttributesModifier.playerPercentManaDamageModifier);
        exRate += InCuriosOrEquipSlotAttributesModify.getAttributes(player, Utils.percentManaDamageEnhance);
        exRate += ManaCurios4.getExManaDamageRate(player);
        exRate += SevenShadePiece.getEnhanceValue(player, Utils.percentManaDamageEnhance);
        exRate += DragonDiamond.getManaDamageEnhance(player);
        // 精通：百分比法术强度 + 巫术叠层 / 主宰终极后加成 / 法力爆发
        exRate += MasteryBonusCache.stats(player).value(MasteryStat.PERCENT_MANA);
        exRate += MasteryCombat.percentMana(player);

        totalDamage *= (1 + exRate);
        Utils.playerManaDamageBeforeTransform.put(player, totalDamage);

        if (player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.DEVIL_MANA_HELMET.get())) {
            totalDamage *= 1.25;
        }

        writeToCache(player, Utils.manaDamage, totalDamage);
        return totalDamage;
    }

    public static double manaHealthSteal(Player player) {
        if (canGetFromCache(player, Utils.manaHealthSteal)) {
            return getFromCache(player, Utils.manaHealthSteal);
        }
        double manaHealSteal = 0.0d;

        manaHealSteal += computeAllEquipSlotBaseAttributeValue(player, Utils.manaHealthSteal, false);
        if (Utils.EarthManaCurios.containsKey(player) && Utils.EarthManaCurios.get(player)) manaHealSteal += 0.05;
        manaHealSteal += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.manaHealthSteal);
        if (Utils.DevilEarthManaCurios.containsKey(player) && Utils.DevilEarthManaCurios.get(player))
            manaHealSteal += 0.05;

        manaHealSteal += WraqCurios.CuriosAttribute.attributeValue(player, Utils.manaHealthSteal, StringUtils.RandomAttributes.manaHealthSteal); // 新版饰品属性加成
        // 精通：血统
        manaHealSteal += MasteryBonusCache.stats(player).omnivamp();
        //请在上方添加
        double exRate = 0;
        exRate += FantasyCurio.playerFantasyAttributeEnhance(player);
        manaHealSteal *= (1 + exRate);

        writeToCache(player, Utils.manaHealthSteal, manaHealSteal);
        return manaHealSteal;
    }

    public static double manaRecover(Player player) {
        if (player.isCreative()) return 1000;
        if (canGetFromCache(player, Utils.manaRecover)) {
            return getFromCache(player, Utils.manaRecover);
        }
        double manaRecover = player.experienceLevel * 0.05;
        Item mainhand = player.getItemInHand(InteractionHand.MAIN_HAND).getItem();
        CompoundTag data = player.getPersistentData();
        CompoundTag stackmainhandtag = new CompoundTag();
        if (player.getItemInHand(InteractionHand.MAIN_HAND).getTagElement(Utils.MOD_ID) != null) {
            stackmainhandtag = player.getItemInHand(InteractionHand.MAIN_HAND).getOrCreateTagElement(Utils.MOD_ID);
        }
        manaRecover += computeAllEquipSlotBaseAttributeValue(player, Utils.manaRecover, false);
        manaRecover += SkyLineOffhand.getDynamicBonus(player, Utils.manaRecover);
        manaRecover += handleAllEquipRandomAttribute(player, StringUtils.RandomAttributes.manaRecover);
        manaRecover += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.manaRecover);

        if (player.getEffect(ModEffects.MANAREPLYUP.get()) != null
                && player.getEffect(ModEffects.MANAREPLYUP.get()).getAmplifier() == 0)  {
            manaRecover += 10;
        }
        if (player.getEffect(ModEffects.MANAREPLYUP.get()) != null
                && player.getEffect(ModEffects.MANAREPLYUP.get()).getAmplifier() == 1) {
            manaRecover += 25;
        }
        if (Compute.getSwordSkillLevel(data, 8) > 0 && mainhand instanceof SwordAttribute)
            manaRecover += Compute.getSwordSkillLevel(data, 8); // 洞悉（手持近战武器时，获得1额外法力回复）
        if (Compute.getManaSkillLevel(data, 1) > 0 && SceptreAttribute.isHandling(player))
            manaRecover += Compute.getManaSkillLevel(data, 1); // 仙女护符（持有法杖时，获得额外1点法力回复）
        if (Compute.getManaSkillLevel(data, 8) > 0 && SceptreAttribute.isHandling(player))
            manaRecover += Compute.getManaSkillLevel(data, 8); // 洞悉（手持法杖时，获得1额外法力回复）

        if (stackmainhandtag.contains(StringUtils.SoulEquipForge) && SceptreAttribute.isHandling(player))
            manaRecover +=
                    stackmainhandtag.getInt(StringUtils.SoulEquipForge) * SoulEquipAttribute.ForgingAddition.ManaRecover;

        manaRecover += WraqCurios.CuriosAttribute.attributeValue(player,
                Utils.manaRecover, StringUtils.RandomAttributes.manaRecover); // 新版饰品属性加成
        manaRecover += StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerManaRecoverModifier);
        manaRecover += InCuriosOrEquipSlotAttributesModify.getAttributes(player, Utils.manaRecover);
        manaRecover += TabooPaper.getExManaRecoverValue(player);
        manaRecover += SevenShadePiece.getEnhanceValue(player, Utils.manaRecover);
        manaRecover += WraqCurios.CuriosAttribute.attributeValue(player, Utils.percentManaRecover,
                StringUtils.RandomAttributes.percentManaRecoverEnhance) * maxMana(player);
        manaRecover += StableAttributesModifier
                .getModifierValue(player, StableAttributesModifier.playerPercentManaRecoverModifier) * maxMana(player);
        // 精通：固定法力回复
        manaRecover += MasteryBonusCache.stats(player).value(MasteryStat.MANA_REGEN);
        // 请在上方添加
        double exRate = 0;
        exRate += FantasyCurio.playerFantasyAttributeEnhance(player);
        exRate += AlchemyPlayerData.getEnhanceRate(player, Utils.manaRecover);
        manaRecover *= (1 + exRate);

        writeToCache(player, Utils.manaRecover, manaRecover);
        return manaRecover;
    }

    public static double manaDefence(Player player) {
        if (canGetFromCache(player, Utils.manaDefence)) {
            return getFromCache(player, Utils.manaDefence);
        }
        int tickCount = Tick.get();
        CompoundTag data = player.getPersistentData();
        double baseDefence = player.experienceLevel * 0.2;
        double exDefence = 0.0d;

        // 计算线性等级强度装备数值
        baseDefence += computeAllEquipSlotBaseAttributeValue(player, Utils.manaDefence, true);
        baseDefence += computeAllEquipSlotXpLevelAttributeValue(player, Utils.xpLevelManaDefence, false);
        baseDefence += WraqCurios.CuriosAttribute.attributeValue(player, Utils.xpLevelManaDefence,
                StringUtils.RandomAttributes.xpLevelManaDefence) * player.experienceLevel;

        // 以下为额外魔法抗性
        exDefence += LifeManaArmor.getLowHealthManaDefence(player);
        if (player.getEffect(ModEffects.MANADefenceUP.get()) != null && player.getEffect(ModEffects.MANADefenceUP.get()).getAmplifier() == 0)
            exDefence += baseDefence * 0.25 + 3;
        if (player.getEffect(ModEffects.MANADefenceUP.get()) != null && player.getEffect(ModEffects.MANADefenceUP.get()).getAmplifier() == 1)
            exDefence += baseDefence * 0.4 + 6;

        if (data.getInt(StringUtils.PlainSwordActive.PlainSceptre) > tickCount) exDefence += 4;

        exDefence += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.manaDefence);

        if (Utils.EarthManaCurios.containsKey(player) && Utils.EarthManaCurios.get(player)) exDefence += 2;
        if (Utils.BloodManaCurios.containsKey(player) && Utils.BloodManaCurios.get(player)) exDefence += 2;
        if (Utils.DevilEarthManaCurios.containsKey(player) && Utils.DevilEarthManaCurios.get(player)) exDefence += 4;
        if (Utils.DevilBloodManaCurios.containsKey(player) && Utils.DevilBloodManaCurios.get(player)) exDefence += 4;

        exDefence += WraqCurios.CuriosAttribute.attributeValue(player, Utils.manaDefence, StringUtils.RandomAttributes.manaDefence); // 新版饰品属性加成
        exDefence += CastleAttackArmor.ExAttributeValue(player, CastleAttackArmor.ExManaDefence);
        exDefence += CastleManaArmor.ExAttributeValue(player, CastleManaArmor.ExManaDefence);
        exDefence += CastleSwiftArmor.ExAttributeValue(player, CastleSwiftArmor.ExManaDefence);
        exDefence += StableTierAttributeModifier.getModifierValue(player, StableTierAttributeModifier.manaDefence);
        exDefence += StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerManaDefenceModifier);
        exDefence += SevenShadePiece.getEnhanceValue(player, Utils.manaDefence);
        // 精通：固定魔抗
        exDefence += MasteryBonusCache.stats(player).value(MasteryStat.MAGIC_RESIST);
        exDefence += SkyLineOffhand.getDynamicBonus(player, Utils.manaDefence);

        // 请在上方添加
        double totalDefence = baseDefence + exDefence;
        double exRate = 0;
        exRate += EarthPower.PlayerDefenceEnhance(player);
        exRate += FantasyCurio.playerFantasyAttributeEnhance(player);
        exRate += MineShield.defenceEnhance(player);
        exRate += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.percentManaDefenceEnhance) +
                WraqCurios.CuriosAttribute.attributeValue(player, Utils.percentManaDefenceEnhance,
                        StringUtils.RandomAttributes.percentManaDefenceEnhance);
        exRate += StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerPercentManaDefenceModifier);
        exRate += AlchemyPlayerData.getEnhanceRate(player, Utils.manaDefence);
        exRate += InCuriosOrEquipSlotAttributesModify.getAttributes(player, Utils.percentManaDefenceEnhance);
        exRate += computeAllEquipSlotBaseAttributeValue(player, Utils.percentManaDefenceEnhance, false);
        // 精通：百分比双抗 + 受控时双抗
        exRate += MasteryCombat.percentDefenses(player);

        totalDefence *= (1 + exRate);

        totalDefence -= StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerManaDefenceDecreaseModifier);
        totalDefence = Math.max(0, totalDefence);
        writeToCache(player, Utils.manaDefence, totalDefence);
        return totalDefence;
    }

    public static double healthSteal(Player player) {
        if (canGetFromCache(player, Utils.healthSteal)) {
            return getFromCache(player, Utils.healthSteal);
        }
        double healthSteal = 0.0d;
        CompoundTag data = player.getPersistentData();
        Item mainhand = player.getItemInHand(InteractionHand.MAIN_HAND).getItem();
        CompoundTag stackmainhandtag = new CompoundTag();
        if (player.getItemInHand(InteractionHand.MAIN_HAND).getTagElement(Utils.MOD_ID) != null) {
            stackmainhandtag = player.getItemInHand(InteractionHand.MAIN_HAND).getOrCreateTagElement(Utils.MOD_ID);
        }

        healthSteal += computeAllEquipSlotBaseAttributeValue(player, Utils.healthSteal, false);
        healthSteal += handleAllEquipRandomAttribute(player, StringUtils.RandomAttributes.healthSteal);

        // 器灵属性加成
        healthSteal += WraqPassiveEquip.PassiveEquip.getAttribute(player, Utils.healthSteal);

        if (player.getEffect(ModEffects.HEALSTEALUP.get()) != null && player.getEffect(ModEffects.HEALSTEALUP.get()).getAmplifier() == 0)
            healthSteal += 0.12;
        if (player.getEffect(ModEffects.HEALSTEALUP.get()) != null && player.getEffect(ModEffects.HEALSTEALUP.get()).getAmplifier() == 1)
            healthSteal += 0.25;

        if (stackmainhandtag.contains(StringUtils.SoulEquipForge) && (mainhand instanceof SwordAttribute))
            healthSteal +=
                    stackmainhandtag.getInt(StringUtils.SoulEquipForge) * SoulEquipAttribute.ForgingAddition.HealthSteal;

        if (Utils.BloodManaCurios.containsKey(player) && Utils.BloodManaCurios.get(player)) healthSteal += 0.05;

        if (player.getItemInHand(InteractionHand.OFF_HAND).is(ModItems.MANA_SHIELD.get())) {
            if (player.getHealth() / player.getMaxHealth() < 0.5) {
                healthSteal += data.getDouble("CritDamageAfterCompute");
            }
        } // 封魔者法盾

        healthSteal += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.healthSteal);

        if (Utils.DevilBloodManaCurios.containsKey(player) && Utils.DevilBloodManaCurios.get(player)) healthSteal += 0.05;

        healthSteal += WraqCurios.CuriosAttribute.attributeValue(player, Utils.healthSteal, StringUtils.RandomAttributes.healthSteal); // 新版饰品属性加成

        // 精通：血统
        healthSteal += MasteryBonusCache.stats(player).omnivamp();

        // 请在上方添加

        double exRate = 0;
        exRate += FantasyCurio.playerFantasyAttributeEnhance(player);
        healthSteal *= (1 + exRate);

        if (player.getItemInHand(InteractionHand.OFF_HAND).is(ModItems.MANA_KNIFE.get())) {
            data.putDouble("HealthStealAfterCompute", healthSteal);
            healthSteal = 0;
        } // 猎魔者小刀

        if (player.getItemInHand(InteractionHand.OFF_HAND).is(ModItems.MANA_SHIELD.get())) {
            if (player.getHealth() / player.getMaxHealth() > 0.5) {
                data.putDouble("HealthStealAfterCompute", healthSteal);
                healthSteal = 0;
            }
        } // 封魔者法盾

        if (data.contains("NetherRecallBuff") && data.getInt("NetherRecallBuff") > 0) {
            healthSteal *= 0.25;
        }

        writeToCache(player, Utils.healthSteal, healthSteal);
        return healthSteal;
    }

    public static double manaPenetration(Player player) {
        if (canGetFromCache(player, Utils.manaPenetration)) {
            return getFromCache(player, Utils.manaPenetration);
        }
        int tick = Tick.get();
        double defenceRate = 1;
        defenceRate *= (1 - computeAllEquipSlotBaseAttributeValue(player, Utils.manaPenetration, false));

        if (player.getEffect(ModEffects.BREAKMANADefenceUP.get()) != null && player.getEffect(ModEffects.BREAKMANADefenceUP.get()).getAmplifier() == 0)
            defenceRate *= (1 - 0.2);
        if (player.getEffect(ModEffects.BREAKMANADefenceUP.get()) != null && player.getEffect(ModEffects.BREAKMANADefenceUP.get()).getAmplifier() == 1)
            defenceRate *= (1 - 0.45);

        if (Utils.MeteoriteAttackTimeMap.containsKey(player) && Utils.MeteoriteAttackTimeMap.get(player) > tick) {
            defenceRate *= (1 - 0.2);
        }

        double decreaseRate = 0;
        decreaseRate += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.manaPenetration);

        if (decreaseRate > 0) defenceRate *= (1 - decreaseRate);

        defenceRate *= (1 - WraqCurios.CuriosAttribute.attributeValue(player, Utils.manaPenetration,
                StringUtils.RandomAttributes.manaPenetration)); // 新版饰品属性加成
        defenceRate *= (1 - WraqPassiveEquip.PassiveEquip.getAttribute(player, Utils.manaPenetration));
        defenceRate *= (1 - StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerManaPenetrationModifier));
        defenceRate *= (1 - ManaCurios4.getExManaPenetrationRate(player));
        defenceRate *= (1 - MixturePenetration.getManaPenetration(player));

        // 精通：双穿（法术）
        defenceRate *= (1 - MasteryBonusCache.stats(player).magicPen());
        defenceRate *= (1 - MasteryCombat.magicPenPercent(player));

        // 请在上方添加
        writeToCache(player, Utils.manaPenetration, 1 - defenceRate);
        return 1 - defenceRate;
    }

    public static double manaPenetration0(Player player) {
        if (canGetFromCache(player, Utils.manaPenetration0)) {
            return getFromCache(player, Utils.manaPenetration0);
        }
        CompoundTag data = player.getPersistentData();
        double manaPenetration0 = 0;
        Item mainhand = player.getItemInHand(InteractionHand.MAIN_HAND).getItem();
        CompoundTag stackmainhandtag = new CompoundTag();
        if (player.getItemInHand(InteractionHand.MAIN_HAND).getTagElement(Utils.MOD_ID) != null) {
            stackmainhandtag = player.getItemInHand(InteractionHand.MAIN_HAND).getOrCreateTagElement(Utils.MOD_ID);
        }

        manaPenetration0 += computeAllEquipSlotBaseAttributeValue(player, Utils.manaPenetration0, false);
        manaPenetration0 += handleAllEquipRandomAttribute(player, StringUtils.RandomAttributes.manaPenetration0);
        manaPenetration0 += computeAllEquipSlotXpLevelAttributeValue(player, Utils.xpLevelManaPenetration0, false);
        manaPenetration0 += WraqCurios.CuriosAttribute.attributeValue(player, Utils.xpLevelManaPenetration0,
                StringUtils.RandomAttributes.xpLevelManaPenetration0) * player.experienceLevel;

        if (stackmainhandtag.contains(StringUtils.SoulEquipForge) && SceptreAttribute.isHandling(player))
            manaPenetration0 +=
                    stackmainhandtag.getInt(StringUtils.SoulEquipForge) * SoulEquipAttribute.ForgingAddition.ManaPenetration0;

        if (stackmainhandtag.contains(StringUtils.ManaCore.ManaCore) && stackmainhandtag.getString(StringUtils.ManaCore.ManaCore).
                equals(StringUtils.ManaCore.KazeCore)) {
            manaPenetration0 += movementSpeedWithoutBattle(player);
        }

        manaPenetration0 += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.manaPenetration0);
        manaPenetration0 += WraqCurios.CuriosAttribute.attributeValue(player, Utils.manaPenetration0, StringUtils.RandomAttributes.manaPenetration0); // 新版饰品属性加成
        manaPenetration0 += WraqPassiveEquip.PassiveEquip.getAttribute(player, Utils.manaPenetration0); // 器灵属性加成
        manaPenetration0 += InCuriosOrEquipSlotAttributesModify.getAttributes(player, Utils.manaPenetration0);
        if (SceptreAttribute.isHandling(player)) {
            manaPenetration0 += Compute.getManaSkillLevel(data, 10) * 3; // 力凝魔核
        }

        manaPenetration0 += StableAttributesModifier.getModifierValue(player,
                StableAttributesModifier.playerManaPenetration0Modifier);
        manaPenetration0 += ManaCurios4.getExManaPenetration0(player);
        manaPenetration0 += MixturePenetration0.getManaPenetration0(player);
        // 精通：固定法术穿透
        manaPenetration0 += MasteryCombat.flatMagicPen(player);
        // 请在上方添加
        double exRate = 0;
        exRate += FantasyCurio.playerFantasyAttributeEnhance(player);
        exRate += AlchemyPlayerData.getEnhanceRate(player, Utils.manaPenetration0);
        manaPenetration0 *= (1 + exRate);

        writeToCache(player, Utils.manaPenetration0, manaPenetration0);
        return manaPenetration0;
    }

    public static double maxMana(Player player) {
        if (canGetFromCache(player, Utils.maxMana)) {
            return getFromCache(player, Utils.maxMana);
        }
        CompoundTag data = player.getPersistentData();
        double maxMana = player.experienceLevel;
        Item mainhand = player.getItemInHand(InteractionHand.MAIN_HAND).getItem();
        CompoundTag stackmainhandtag = new CompoundTag();
        if (player.getItemInHand(InteractionHand.MAIN_HAND).getTagElement(Utils.MOD_ID) != null) {
            stackmainhandtag = player.getItemInHand(InteractionHand.MAIN_HAND).getOrCreateTagElement(Utils.MOD_ID);
        }

        maxMana += computeAllEquipSlotBaseAttributeValue(player, Utils.maxMana, false);
        int intelligentAbilityPoint = data.getInt(StringUtils.Ability.Intelligent);
        if (data.contains(StringUtils.Ability.Intelligent) && data.getInt(StringUtils.Ability.Intelligent) > 0) {
            maxMana += intelligentAbilityPoint * 10;
        } // 能力

        if (stackmainhandtag.contains(StringUtils.SoulEquipForge) && SceptreAttribute.isHandling(player))
            maxMana +=
                    stackmainhandtag.getInt(StringUtils.SoulEquipForge) * SoulEquipAttribute.ForgingAddition.MaxMana;
        maxMana += WraqCurios.CuriosAttribute.attributeValue(player, Utils.maxMana, StringUtils.RandomAttributes.maxMana); // 新版饰品属性加成
        maxMana += WraqPassiveEquip.PassiveEquip.getAttribute(player, Utils.maxMana); // 器灵属性加成
        maxMana += handleAllEquipRandomAttribute(player, StringUtils.RandomAttributes.maxMana);
        maxMana += InCuriosOrEquipSlotAttributesModify.getAttributes(player, Utils.maxMana);
        // 精通：最大法力值
        maxMana += MasteryBonusCache.stats(player).value(MasteryStat.MAX_MANA);
        // 请在上方添加
        double exRate = 0;
        exRate += FantasyCurio.playerFantasyAttributeEnhance(player);
        exRate += AlchemyPlayerData.getEnhanceRate(player, Utils.maxMana);

        maxMana *= (1 + exRate);

        writeToCache(player, Utils.maxMana, 250 + maxMana);
        return 250 + maxMana;
    }

    public static double getMineSpeedEnhanceRate(Player player) {
        double rate = 0;
        if (player.getMainHandItem().getItem() instanceof WraqPickaxe) {
            rate += MineSpur.getPlayerMineLevel(player);
        }
        rate += computeAllEquipSlotBaseAttributeValue(player, WraqPickaxe.mineSpeed, false);
        rate += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, WraqPickaxe.mineSpeed);
        rate += MasteryBonusCache.stats(player).value(MasteryStat.MINING_SPEED);
        return rate;
    }

    public static double playerToughness(Player player) {
        double value = 0;
        CompoundTag data = player.getPersistentData();
        value += computeAllEquipSlotBaseAttributeValue(player, Utils.toughness, false);
        int powerAbilityPoint = data.getInt(StringUtils.Ability.Power);
        if (data.contains(StringUtils.Ability.Power) && data.getInt(StringUtils.Ability.Power) > 0) {
            value += powerAbilityPoint * 0.004;
        } // 能力
        // 精通：坚韧
        value += MasteryBonusCache.stats(player).tenacity();
        return Math.min(0.5, value);
    }

    public static double getAttackSpeedEnhanceRate(Player player) {
        double rate = 0;
        rate += computeAllEquipSlotBaseAttributeValue(player, Utils.attackSpeedEnhance, false);
        rate += StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerExAttackSpeed);
        rate += WraqCurios.CuriosAttribute.attributeValue(player, Utils.attackSpeedEnhance,
                StringUtils.RandomAttributes.attackSpeedEnhance);
        CompoundTag data = player.getPersistentData();
        if (Compute.getSwordSkillLevel(data, 10) > 0 && SwordAttribute.isHandling(player)) {
            rate += Compute.getSwordSkillLevel(data, 10) * 0.03;
        }
        if (Compute.getBowSkillLevel(data, 10) > 0 && BowAttribute.isHandling(player)) {
            rate += Compute.getBowSkillLevel(data, 10) * 0.03;
        }
        // 精通：欢欣（致命节奏的叠层在 MasteryCombat 接入后追加）
        rate += MasteryBonusCache.stats(player).attackSpeed();
        rate += MasteryCombat.attackSpeed(player);
        return rate;
    }

    /**
     * 每秒攻击次数。普通攻击基础冷却为 15 tick，攻速加成按比例缩短冷却。
     */
    public static double getAttacksPerSecond(Player player) {
        double speedRate = Math.max(0.05, 1 + getAttackSpeedEnhanceRate(player));
        return 20.0 / (15.0 / speedRate);
    }

    public static double getElementStrength(Player player) {
        double value = 0;
        value += computeAllEquipSlotBaseAttributeValue(player, Utils.elementStrength, false);
        value += InCuriosOrEquipSlotAttributesModify.getAttributes(player, Utils.elementStrength);
        value += GemAttributes.getPlayerCurrentAllEquipGemsValue(player, Utils.elementStrength);
        value += MasteryBonusCache.stats(player).value(MasteryStat.ELEMENT_STRENGTH);
        // 以下是对最终属性数值进行调整，这个元素本身就是个百分比元素！
        double rate = 0;
        rate -= DivineUtils.getPlayerElementStrengthDecreaseRate(player);
        value *= (1 + rate);
        return value;
    }

    public static float getArrowExFlySpeed(Player player) {
        float value = 0;
        value += BowCurios3.getArrowExFlySpeed(player);
        return value;
    }

    public static float getManaArrowExFlySpeed(Player player) {
        float value = 0;
        value += ManaCurios3.getManaArrowExFlySpeed(player);
        return value;
    }

    public static double handleArmorRandomAttribute(Player player, String attributeType) {
        double value = 0;
        CompoundTag helmetTag = player.getItemBySlot(EquipmentSlot.HEAD).getOrCreateTagElement(Utils.MOD_ID);
        CompoundTag chestTag = player.getItemBySlot(EquipmentSlot.CHEST).getOrCreateTagElement(Utils.MOD_ID);
        CompoundTag leggingsTag = player.getItemBySlot(EquipmentSlot.LEGS).getOrCreateTagElement(Utils.MOD_ID);
        CompoundTag bootsTag = player.getItemBySlot(EquipmentSlot.FEET).getOrCreateTagElement(Utils.MOD_ID);
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        ItemStack leggings = player.getItemBySlot(EquipmentSlot.LEGS);
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        if (helmetTag.contains(attributeType)) {
            double baseValue = ForgeEquipUtils.getRandomEquipBaseValue(player, helmet, attributeType);
            value += baseValue;
            if (helmetTag.contains("Forging"))
                value += Compute.forgingValue(helmet, baseValue);

        }
        if (chestTag.contains(attributeType)) {
            double baseValue = ForgeEquipUtils.getRandomEquipBaseValue(player, chest, attributeType);
            value += baseValue;
            if (chestTag.contains("Forging"))
                value += Compute.forgingValue(chest, baseValue);
        }
        if (leggingsTag.contains(attributeType)) {
            double baseValue = ForgeEquipUtils.getRandomEquipBaseValue(player, leggings, attributeType);
            value += baseValue;
            if (leggingsTag.contains("Forging"))
                value += Compute.forgingValue(leggings, baseValue);
        }
        if (bootsTag.contains(attributeType)) {
            double baseValue = ForgeEquipUtils.getRandomEquipBaseValue(player, boots, attributeType);
            value += baseValue;
            if (bootsTag.contains("Forging"))
                value += Compute.forgingValue(boots, baseValue);
        }
        // AI-Generated, 2026-11-29: 八槽装备新增 3 个独立装备槽，随机属性同样生效
        for (ItemStack stack : EquipBagStorage.getStacks(player)) {
            if (stack.isEmpty()) {
                continue;
            }
            CompoundTag tag = stack.getOrCreateTagElement(Utils.MOD_ID);
            if (tag.contains(attributeType)) {
                double baseValue = ForgeEquipUtils.getRandomEquipBaseValue(player, stack, attributeType);
                value += baseValue;
                if (tag.contains("Forging"))
                    value += Compute.forgingValue(stack, baseValue);
            }
        }
        // AI-Generated, 2026-11-29: 副手槽改为可放任意 Wraq 装备，其随机属性同样生效
        ItemStack offHand = player.getItemBySlot(EquipmentSlot.OFFHAND);
        if (!offHand.isEmpty() && EquipBagRules.isWraqEquipment(offHand)) {
            CompoundTag offHandTag = offHand.getOrCreateTagElement(Utils.MOD_ID);
            if (offHandTag.contains(attributeType)) {
                double baseValue = ForgeEquipUtils.getRandomEquipBaseValue(player, offHand, attributeType);
                value += baseValue;
                if (offHandTag.contains("Forging"))
                    value += Compute.forgingValue(offHand, baseValue);
            }
        }
        return value;
    }

    public static double handleMainHandRandomAttribute(Player player, String attributeType) {
        double value = 0;
        ItemStack mainHand = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (mainHand.getItem() instanceof WraqMainHandEquip && mainHand.getTagElement(Utils.MOD_ID) != null) {
            CompoundTag tag = mainHand.getOrCreateTagElement(Utils.MOD_ID);
            if (tag.contains(attributeType)) {
                double baseValue = ForgeEquipUtils.getRandomEquipBaseValue(player, mainHand, attributeType);
                value += baseValue;
                if (tag.contains("Forging"))
                    value += Compute.forgingValue(mainHand, baseValue);
            }
        }
        return value;
    }

    public static double handleAllEquipRandomAttribute(Player player, String attributeType) {
        double value = 0;
        value += handleMainHandRandomAttribute(player, attributeType);
        value += handleArmorRandomAttribute(player, attributeType);
        return value;
    }

    /**
     * 闪避几率。不再由迅捷提供，后续由精通系统提供来源。
     */
    public static double dodgeRate(Player player) {
        return MasteryCombat.dodgeRate(player);
    }

    /**
     * 八槽装备（四甲 + 副手 + 新增 3 槽）的物品列表，长度固定为 8（包含空槽）。
     * 顺序：头盔、胸甲、护腿、靴子、副手、新增槽 0-2。
     */
    public static List<ItemStack> getEquipBagSlotItems(Player player) {
        List<ItemStack> list = new ArrayList<>(List.of(player.getItemBySlot(EquipmentSlot.HEAD),
                player.getItemBySlot(EquipmentSlot.CHEST), player.getItemBySlot(EquipmentSlot.LEGS),
                player.getItemBySlot(EquipmentSlot.FEET), player.getItemBySlot(EquipmentSlot.OFFHAND)));
        list.addAll(EquipBagStorage.getStacks(player));
        return list;
    }

    /**
     * 参与属性统计的 9 件装备：四甲 + 新增 3 槽 + 主手 + 副手（主手需在 mainHandTag 中，副手非空且为 Wraq 装备即可）。
     */
    public static List<ItemStack> getAllEquipSlotItems(Player player) {
        List<ItemStack> list = new ArrayList<>(List.of(player.getItemBySlot(EquipmentSlot.HEAD),
                player.getItemBySlot(EquipmentSlot.CHEST), player.getItemBySlot(EquipmentSlot.LEGS),
                player.getItemBySlot(EquipmentSlot.FEET)));
        list.addAll(EquipBagStorage.getStacks(player));
        if (Utils.mainHandTag.containsKey(player.getMainHandItem().getItem())) list.add(player.getMainHandItem());
        // AI-Generated, 2026-11-29: 副手槽可放任意 Wraq 装备（含盔甲/武器），非空且为 Wraq 装备即计入属性
        ItemStack offHandItem = player.getOffhandItem();
        if (!offHandItem.isEmpty() && EquipBagRules.isWraqEquipment(offHandItem)) list.add(offHandItem);
        return list;
    }

    private static double computeAllEquipSlotXpLevelAttributeValue(Player player, Map<Item, Double> attributeMap,
                                                                   boolean computeForge) {
        int xpLevel = player.experienceLevel;
        double totalValue = 0;
        for (ItemStack equip : getAllEquipSlotItems(player)) {
            Item item = equip.getItem();
            if (attributeMap.containsKey(item)) {
                double value = 0;
                double baseValue = xpLevel * attributeMap.get(item);
                if (computeForge && equip.getTagElement(Utils.MOD_ID) != null) {
                    value += Compute.forgingValue(equip, baseValue);
                }
                totalValue += baseValue + value;
            }
        }
        return totalValue;
    }

    /**
     * 计算所有盔甲 + 主手 + 副手基础属性的总和
     * @param player 玩家
     * @param attributeMap 属性表
     * @param computeForge 是否计算强化等级
     * @return 得到的基础数值
     */
    public static double computeAllEquipSlotBaseAttributeValue(Player player, Map<Item, Double> attributeMap,
                                                                boolean computeForge) {
        double totalValue = 0;
        for (ItemStack equip : getAllEquipSlotItems(player)) {
            // 校验是否过期
            if (!ExpiredSystem.checkValid(equip)) {
                continue;
            }
            Item item = equip.getItem();
            double traditionalValue = ForgeEquipUtils
                    .getTraditionalEquipBaseValue(equip, attributeMap, player, computeForge);
            if ((attributeMap.containsKey(item) || traditionalValue != 0)
                    && player.experienceLevel >= Utils.levelRequire.getOrDefault(item, 0)) {
                double value = 0;
                if (computeForge && equip.getTagElement(Utils.MOD_ID) != null && traditionalValue > 0) {
                    value += Compute.forgingValue(equip, traditionalValue);
                }
                // 移动速度强化效率减半
                if (attributeMap.equals(Utils.movementSpeedCommon)) {
                    value /= 2;
                }
                totalValue += traditionalValue + value;
            }
        }
        // 精通：装备基础数值提升 + 装备被动效果提升（近似）
        totalValue *= 1 + MasteryBonusCache.stats(player).value(MasteryStat.EQUIP_STATS)
                + MasteryBonusCache.stats(player).value(MasteryStat.EQUIP_PASSIVE);
        return totalValue;
    }

    public static double playerExHarvest(Player player) {
        double rate = 0;
        rate += LabourDayIronHoe.playerExHarvest(player);
        rate += LabourDayIronPickaxe.playerExHarvest(player);
        int tier = PlanPlayer.getPlayerTier(player);
        rate += new double[]{0, 0.15, 0.3, 0.5}[tier];
        rate += Compute.getPlayerPotionEffectRate(player, ModEffects.EX_HARVEST.get(), 0.15, 0.25);
        rate += HoursExHarvestPotion.getHoursExHarvestPotionEnhanceRate(player);
        rate += StableAttributesModifier.getModifierValue(player, StableAttributesModifier.playerExHarvestModifier);
        rate += QingMingCommonRing.getExHarvest(player);
        rate += RankData.getExHarvestRate(player);
        rate += LabourDayOldCoin.getExHarvest();
        rate += EstateUtil.getExHarvestRate(player);
        rate += SpecialEventCommon.getExHarvestRate();
        return rate;
    }

    public static class AttributeNames {

        public static final String ATTACK_DAMAGE = "attackDamage";
        public static final String DEFENCE = "defence";
        public static final String DEFENCE_PENETRATION0 = "defencePenetration0";
        public static final String CRIT_RATE = "critRate";
        public static final String CRIT_DAMAGE = "critDamage";
        public static final String MANA_DAMAGE = "manaDamage";
        public static final String MANA_DEFENCE = "manaDefence";
        public static final String MANA_PENETRATION0 = "manaPenetration0";
        public static final String MANA_RECOVER = "manaRecover";
        public static final String MAX_MANA = "maxMana";
        public static final String RELEASE_SPEED = "releaseSpeed";
        public static final String MOVEMENT_SPEED_COMMON = "movementSpeedCommon";
        public static final String MAX_HEALTH = "maxHealth";
        public static final String HEALTH_RECOVER = "healthRecover";
        public static final String EXP_UP = "expUp";

        public static List<String> attributeNames = new ArrayList<>();
        public static List<String> getAttributeNameList() {
            if (attributeNames.isEmpty()) {
                attributeNames.addAll(List.of(
                        ATTACK_DAMAGE, DEFENCE, DEFENCE_PENETRATION0,
                        CRIT_RATE, CRIT_DAMAGE,
                        MANA_DAMAGE, MANA_DEFENCE, MANA_PENETRATION0,
                        MANA_RECOVER, MAX_MANA, RELEASE_SPEED, MOVEMENT_SPEED_COMMON,
                        MAX_HEALTH, HEALTH_RECOVER, EXP_UP
                ));
            }
            return attributeNames;
        }

        public static Map<String, Component> descriptionMap = new HashMap<>();
        public static Component getDescription(String attributeName) {
            if (descriptionMap.isEmpty()) {
                descriptionMap.put(ATTACK_DAMAGE, Te.s("物理攻击", ChatFormatting.YELLOW));
                descriptionMap.put(DEFENCE, Te.s("护甲", ChatFormatting.GRAY));
                descriptionMap.put(DEFENCE_PENETRATION0, Te.s("护甲穿透", ChatFormatting.GRAY));
                descriptionMap.put(CRIT_RATE, Te.s("暴击几率", ChatFormatting.LIGHT_PURPLE));
                descriptionMap.put(CRIT_DAMAGE, Te.s("暴击伤害", ChatFormatting.BLUE));
                descriptionMap.put(MANA_DAMAGE, Te.s("魔法攻击", ChatFormatting.LIGHT_PURPLE));
                descriptionMap.put(MANA_DEFENCE, Te.s("魔法抗性", ChatFormatting.BLUE));
                descriptionMap.put(MANA_PENETRATION0, Te.s("魔法穿透", ChatFormatting.BLUE));
                descriptionMap.put(MANA_RECOVER, Te.s("法力回复", ChatFormatting.LIGHT_PURPLE));
                descriptionMap.put(MAX_MANA, Te.s("最大法力值", ChatFormatting.LIGHT_PURPLE));
                descriptionMap.put(RELEASE_SPEED, Te.s("技能急速", ChatFormatting.AQUA));
                descriptionMap.put(MOVEMENT_SPEED_COMMON, Te.s("移动速度", ChatFormatting.GREEN));
                descriptionMap.put(MAX_HEALTH, Te.s("最大生命值", ChatFormatting.GREEN));
                descriptionMap.put(HEALTH_RECOVER, Te.s("生命回复", ChatFormatting.GREEN));
                descriptionMap.put(EXP_UP, Te.s("经验加成", CustomStyle.styleOfLucky));
            }
            return descriptionMap.get(attributeName);
        }

        public static Map<String, Map<Item, Double>> attributeMap = new HashMap<>();
        public static Map<Item, Double> getAttributeMapByName(String attributeName) {
            if (attributeMap.isEmpty()) {
                attributeMap.put(AttributeNames.ATTACK_DAMAGE, Utils.attackDamage);
                attributeMap.put(AttributeNames.DEFENCE, Utils.defence);
                attributeMap.put(AttributeNames.DEFENCE_PENETRATION0, Utils.defencePenetration0);
                attributeMap.put(AttributeNames.CRIT_RATE, Utils.critRate);
                attributeMap.put(AttributeNames.CRIT_DAMAGE, Utils.critDamage);
                attributeMap.put(AttributeNames.MANA_DAMAGE, Utils.manaDamage);
                attributeMap.put(AttributeNames.MANA_DEFENCE, Utils.manaDefence);
                attributeMap.put(AttributeNames.MANA_PENETRATION0, Utils.manaPenetration0);
                attributeMap.put(AttributeNames.MANA_RECOVER, Utils.manaRecover);
                attributeMap.put(AttributeNames.MAX_MANA, Utils.maxMana);
                attributeMap.put(AttributeNames.RELEASE_SPEED, Utils.coolDownDecrease);
                attributeMap.put(AttributeNames.MOVEMENT_SPEED_COMMON, Utils.movementSpeedCommon);
                attributeMap.put(AttributeNames.MAX_HEALTH, Utils.maxHealth);
                attributeMap.put(AttributeNames.HEALTH_RECOVER, Utils.healthRecover);
                attributeMap.put(AttributeNames.EXP_UP, Utils.expUp);
            }
            return attributeMap.get(attributeName);
        }
    }
}
