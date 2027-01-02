package fun.wraq.common.equip;

import fun.wraq.common.equip.impl.RandomCurios;
import fun.wraq.common.util.AttributeIcons;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Style;
import fun.wraq.series.events.qingMing.QingMingAttackRing;
import fun.wraq.series.events.qingMing.QingMingDefenceRing;
import fun.wraq.events.mob.instance.item.NetherHand;
import fun.wraq.events.mob.instance.item.PlainNecklace;
import fun.wraq.process.system.teamInstance.instances.blackCastle.CastleNecklace;
import fun.wraq.series.instance.series.harbinger.curio.HarbingerCurio;
import fun.wraq.series.instance.series.ice.IceBelt;
import fun.wraq.series.moontain.equip.curios.MoontainCurios;
import fun.wraq.series.overworld.chapter2.lavender.LavenderBracelet;
import fun.wraq.series.overworld.cold.sc5.dragon.curio.SuperColdDragonCurio;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

import static fun.wraq.common.util.StringUtils.RandomAttributes.*;
import static fun.wraq.series.instance.series.castle.RandomCuriosAttributesUtil.*;

/** 只展示未生成词条的饰品，不创建或改写物品 NBT。 */
final class RandomCuriosPreview {
    private record Stat(String icon, String name, boolean percent, Style style) {}

    private static final Map<String, Stat> STATS = Map.ofEntries(
            Map.entry(attackDamage, new Stat(AttributeIcons.ATTACK, "物理攻击", false, Style.EMPTY.withColor(ChatFormatting.AQUA))),
            Map.entry(manaDamage, new Stat(AttributeIcons.MANADAMAGE, "魔法攻击", false, CustomStyle.styleOfMana)),
            Map.entry(defencePenetration0, new Stat(AttributeIcons.BREAKDEFENCE, "护甲穿透", false, Style.EMPTY.withColor(ChatFormatting.GRAY))),
            Map.entry(manaPenetration0, new Stat(AttributeIcons.BREAKDEFENCE_MANA, "法术穿透", false, Style.EMPTY.withColor(ChatFormatting.BLUE))),
            Map.entry(critRate, new Stat(AttributeIcons.CRITRATE, "暴击几率", true, Style.EMPTY.withColor(ChatFormatting.LIGHT_PURPLE))),
            Map.entry(critDamage, new Stat(AttributeIcons.CRITDAMAGE, "暴击伤害", true, Style.EMPTY.withColor(ChatFormatting.BLUE))),
            Map.entry(healthSteal, new Stat(AttributeIcons.HEALSTEAL, "生命偷取", true, Style.EMPTY.withColor(ChatFormatting.RED))),
            Map.entry(manaHealthSteal, new Stat(AttributeIcons.MANA_HEALSTEAL, "法术吸血", true, CustomStyle.styleOfBloodMana)),
            Map.entry(defencePenetration, new Stat(AttributeIcons.BREAKDEFENCE, "护甲穿透", true, Style.EMPTY.withColor(ChatFormatting.GRAY))),
            Map.entry(manaPenetration, new Stat(AttributeIcons.BREAKDEFENCE_MANA, "法术穿透", true, Style.EMPTY.withColor(ChatFormatting.BLUE))),
            Map.entry(maxHealth, new Stat(AttributeIcons.MAXHEALTH, "最大生命值", false, Style.EMPTY.withColor(ChatFormatting.GREEN))),
            Map.entry(defence, new Stat(AttributeIcons.DEFENCE, "护甲", false, Style.EMPTY.withColor(ChatFormatting.GRAY))),
            Map.entry(manaDefence, new Stat(AttributeIcons.MANADEFENCE, "魔抗", false, Style.EMPTY.withColor(ChatFormatting.BLUE))),
            Map.entry(healthRecover, new Stat(AttributeIcons.HEALTHRECOVER, "生命回复", false, Style.EMPTY.withColor(ChatFormatting.GREEN))),
            Map.entry(healEffectUp, new Stat(AttributeIcons.HEALPOWER, "治疗强度", true, CustomStyle.styleOfHealth)),
            Map.entry(coolDown, new Stat(AttributeIcons.COOLDOWN, "技能急速", false, Style.EMPTY.withColor(ChatFormatting.AQUA))),
            Map.entry(manaRecover, new Stat(AttributeIcons.MANAREPLY, "法力回复", false, Style.EMPTY.withColor(ChatFormatting.LIGHT_PURPLE))),
            Map.entry(maxMana, new Stat(AttributeIcons.MAXMANA, "最大法力值", false, Style.EMPTY.withColor(ChatFormatting.LIGHT_PURPLE))),
            Map.entry(swiftnessUp, new Stat(AttributeIcons.SWIFT, "迅捷加成", false, CustomStyle.styleOfFlexible)),
            Map.entry(expUp, new Stat(AttributeIcons.EXPUP, "经验加成", true, Style.EMPTY.withColor(ChatFormatting.LIGHT_PURPLE))),
            Map.entry(movementSpeed, new Stat(AttributeIcons.SPEED, "脱战移动速度", true, Style.EMPTY.withColor(ChatFormatting.GREEN))),
            Map.entry(commonMovementSpeed, new Stat(AttributeIcons.SPEED, "移动速度", true, Style.EMPTY.withColor(ChatFormatting.GREEN))),
            Map.entry(percentHealthRecover, new Stat(AttributeIcons.HEALTHRECOVER, "生命回复", true, Style.EMPTY.withColor(ChatFormatting.GREEN))),
            Map.entry(percentAttackDamage, new Stat(AttributeIcons.ATTACK, "物理攻击", true, Style.EMPTY.withColor(ChatFormatting.AQUA))),
            Map.entry(percentManaDamageEnhance, new Stat(AttributeIcons.MANADAMAGE, "魔法攻击", true, CustomStyle.styleOfMana)),
            Map.entry(percentDefenceEnhance, new Stat(AttributeIcons.DEFENCE, "护甲", true, Style.EMPTY.withColor(ChatFormatting.GRAY))),
            Map.entry(percentManaDefenceEnhance, new Stat(AttributeIcons.MANADEFENCE, "魔抗", true, Style.EMPTY.withColor(ChatFormatting.BLUE))),
            Map.entry(percentMaxHealthEnhance, new Stat(AttributeIcons.MAXHEALTH, "最大生命值", true, Style.EMPTY.withColor(ChatFormatting.GREEN))),
            Map.entry(attackSpeedEnhance, new Stat(AttributeIcons.ATTACKSPEED, "攻击速度", true, CustomStyle.styleOfFlexible)),
            Map.entry(attackDamageEnhance, new Stat(AttributeIcons.ATTACK, "物理伤害", true, CustomStyle.styleOfPower)),
            Map.entry(manaDamageEnhance, new Stat(AttributeIcons.MANADAMAGE, "魔法伤害", true, CustomStyle.styleOfMana)),
            Map.entry(finalDamageEnhance, new Stat(AttributeIcons.ATTACK, "最终伤害", true, CustomStyle.styleOfDemon)));

    static void append(ItemStack stack, RandomCurios item, List<Component> lines) {
        var data = stack.getTagElement(Utils.MOD_ID);
        if (data != null && attributeValueMap.keySet().stream().anyMatch(data::contains)) return;

        double rate = item.fullRate();
        List<String> keys;
        String rule;
        if (item instanceof PlainNecklace) {
            keys = FUNCTION_POOL;
            rule = "随机 3 次，同名叠加";
        } else if (item instanceof LavenderBracelet) {
            keys = DEFENCE_POOL;
            rule = "随机 3 次，同名叠加";
        } else if (item instanceof NetherHand) {
            keys = ATTACK_POOL;
            rule = "随机 3 次，同名叠加";
        } else if (item instanceof CastleNecklace) {
            keys = STATS.keySet().stream().filter(k -> !specialAttributes.contains(k)).sorted().toList();
            rule = "随机 6 次，同名叠加";
        } else if (item instanceof IceBelt || item instanceof MoontainCurios) {
            boolean belt = item instanceof IceBelt;
            rate = belt ? rate : MoontainCurios.INITIAL_LIMIT;
            rule = belt ? "攻、防、功能各 2 次，同名叠加" : "随机一种类型，抽取 3 个不同属性";
            keys = java.util.stream.Stream.of(ATTACK_POOL, DEFENCE_POOL, FUNCTION_POOL)
                    .flatMap(List::stream).toList();
        } else if (item instanceof QingMingAttackRing) {
            keys = List.of(percentAttackDamage, percentManaDamageEnhance);
            rule = "随机 1 条";
        } else if (item instanceof QingMingDefenceRing) {
            keys = List.of(percentDefenceEnhance, percentManaDefenceEnhance);
            rule = "随机 1 条";
        } else if (item instanceof HarbingerCurio) {
            keys = new java.util.ArrayList<>(ATTACK_POOL);
            keys.add(finalDamageEnhance);
            rule = "随机 2 条不同攻击属性，或 1 条最终伤害";
        } else if (item instanceof SuperColdDragonCurio) {
            keys = SuperColdDragonCurio.attributeList.stream().sorted().toList();
            rule = "随机 1 条，数值固定";
        } else {
            return;
        }

        lines.add(Component.literal(" " + rule + " · 单条数值").withStyle(ChatFormatting.GOLD));
        for (String key : keys) {
            Stat stat = STATS.get(key);
            if (stat == null) continue;
            boolean fixed = item instanceof SuperColdDragonCurio;
            double max = fixed ? SuperColdDragonCurio.attributeValueMap.get(key) : attributeValueMap.get(key) * rate;
            // 技能急速按点数显示，1 点对应原始值 0.01。
            if (stat.percent || key.equals(coolDown)) max *= 100;
            double min = max * (item instanceof MoontainCurios ? MoontainCurios.MIN_ROLL_RATE / rate
                    : key.equals(finalDamageEnhance) ? 0.5 : MIN_ROLL);
            String suffix = key.equals(healthSteal) || key.equals(manaHealthSteal) ? "‰" : stat.percent ? "%" : "";
            String range = fixed ? format(max) + suffix : format(min) + suffix + " ~ " + format(max) + suffix;
            lines.add(AttributeIcons.line(stat.icon, " " + stat.name + " ",
                    Component.literal("+" + range).withStyle(ChatFormatting.WHITE)).withStyle(stat.style));
        }
    }

    private static String format(double value) {
        return BigDecimal.valueOf(value).setScale(4, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
