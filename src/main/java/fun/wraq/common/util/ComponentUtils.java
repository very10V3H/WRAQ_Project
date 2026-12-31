package fun.wraq.common.util;

import fun.wraq.common.Compute;
import fun.wraq.common.attribute.BasicAttributeDescription;
import fun.wraq.common.fast.Te;
import fun.wraq.process.system.element.render.Color;
import fun.wraq.process.system.element.RainbowCrystal;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class ComponentUtils {
    public static class AttributeDescription {

        public static Component expUp(String content) {
            return AttributeIcons.line(AttributeIcons.EXPUP, " ", content, "经验加成")
                    .withStyle(ChatFormatting.LIGHT_PURPLE);
        }

        public static Component maxHealth(String content) {
            return AttributeIcons.line(AttributeIcons.MAXHEALTH, " ", content, "最大生命值")
                    .withStyle(ChatFormatting.GREEN);
        }

        /**
         * 与 {@link #maxHealth(String)} 等价，但内容本身就是带样式的 Component 片段
         * （例如技能描述里的倍率片段，括号需要单独着色）。
         * 整体套 GREEN，片段内部显式指定的颜色（如 AQUA 的公式括号）会覆盖外层的绿色。
         */
        public static Component maxHealth(Component content) {
            return AttributeIcons.line(AttributeIcons.MAXHEALTH, " ", content, "最大生命值")
                    .withStyle(ChatFormatting.GREEN);
        }

        public static Component healValue(String content) {
            return AttributeIcons.line(AttributeIcons.HEALPOWER, " ", content, "治疗量")
                    .withStyle(ChatFormatting.GREEN);
        }

        public static Component lossHealth(String content) {
            return AttributeIcons.line(AttributeIcons.MAXHEALTH, " ", content, "已损失生命值")
                    .withStyle(ChatFormatting.DARK_GREEN);
        }

        public static Component swiftness(String content) {
            return AttributeIcons.line(AttributeIcons.SWIFT, " ", content, "迅捷")
                    .withStyle(ChatFormatting.GREEN);
        }

        public static Component movementSpeed(String content) {
            return AttributeIcons.line(AttributeIcons.SPEED, " ", content, "移动速度")
                    .withStyle(ChatFormatting.GREEN);
        }

        public static Component toughness(String content) {
            return AttributeIcons.line(AttributeIcons.TOUGHNESS, " ", content, "韧性")
                    .withStyle(CustomStyle.styleOfEnd);
        }

        public static Component movementSpeedWithoutBattle(String content) {
            return AttributeIcons.line(AttributeIcons.SPEED, " ", content, "脱战移动速度")
                    .withStyle(ChatFormatting.GREEN);
        }

        public static Component exMovementSpeed(String content) {
            return AttributeIcons.line(AttributeIcons.SPEED, " ", content, "额外移动速度")
                    .withStyle(ChatFormatting.GREEN);
        }

        public static Component movementSpeedDecrease(String content) {
            return AttributeIcons.line(AttributeIcons.SPEED, " ", content, "移动速度")
                    .withStyle(ChatFormatting.RED);
        }

        public static Component manaDamage(String content) {
            return AttributeIcons.line(AttributeIcons.MANADAMAGE, " ", content, "魔法攻击")
                    .withStyle(ChatFormatting.LIGHT_PURPLE);
        }

        public static Component manaCost(String content) {
            return AttributeIcons.line(AttributeIcons.MANACOST, " ", content, "法力消耗")
                    .withStyle(ChatFormatting.LIGHT_PURPLE);
        }

        public static Component exManaDamage(String content) {
            return AttributeIcons.line(AttributeIcons.MANADAMAGE, " ", content, "额外魔法攻击")
                    .withStyle(ChatFormatting.LIGHT_PURPLE);
        }

        public static Component manaRecover(String content) {
            return AttributeIcons.line(AttributeIcons.MANAREPLY, " ", content, "法力回复")
                    .withStyle(ChatFormatting.LIGHT_PURPLE);
        }

        public static Component health(String content) {
            return AttributeIcons.line(AttributeIcons.MAXHEALTH, " ", content, "生命值")
                    .withStyle(ChatFormatting.GREEN);
        }

        public static Component defence(String content) {
            return AttributeIcons.line(AttributeIcons.DEFENCE, " ", content, "护甲")
                    .withStyle(ChatFormatting.GRAY);
        }

        public static Component damageDirectDecrease(String content) {
            return AttributeIcons.line(AttributeIcons.DAMAGE_REDUCTION, " ", content, "伤害减免")
                    .withStyle(CustomStyle.styleOfStone);
        }

        public static Component healAmplification(String content) {
            return AttributeIcons.line(AttributeIcons.HEALPOWER, " ", content, "治疗强度")
                    .withStyle(CustomStyle.styleOfHealth);
        }

        public static Component healthRecover(String content) {
            return AttributeIcons.line(AttributeIcons.HEALTHRECOVER, " ", content, "生命回复")
                    .withStyle(CustomStyle.styleOfHealth);
        }

        public static Component manaDefence(String content) {
            return AttributeIcons.line(AttributeIcons.MANADEFENCE, " ", content, "魔法抗性")
                    .withStyle(ChatFormatting.BLUE);
        }

        public static Component exAttackDamage(String content) {
            return AttributeIcons.line(AttributeIcons.ATTACK, " ", content, "额外攻击力")
                    .withStyle(ChatFormatting.YELLOW);
        }

        public static Component defencePenetration(String content) {
            return AttributeIcons.line(AttributeIcons.BREAKDEFENCE, " ", content, "护甲穿透")
                    .withStyle(ChatFormatting.GRAY);
        }

        public static Component critDamage(String content) {
            return AttributeIcons.line(AttributeIcons.CRITDAMAGE, " ", content, "暴击伤害")
                    .withStyle(ChatFormatting.BLUE);
        }

        public static Component projectileResistance(String content) {
            return AttributeIcons.line(AttributeIcons.PROJECTILE_RESISTANCE, " ", content, "投射物抵抗")
                    .withStyle(ChatFormatting.AQUA);
        }

        public static Component critDamageDecrease(String content) {
            return AttributeIcons.line(AttributeIcons.CRIT_DAMAGE_DECREASE, " ", content, "暴伤减免")
                    .withStyle(ChatFormatting.AQUA);
        }

        public static Component critResistance(String content) {
            return AttributeIcons.line(AttributeIcons.CRIT_RESISTANCE, " ", content, "暴击抵抗")
                    .withStyle(ChatFormatting.AQUA);
        }

        public static Component critRate(String content) {
            return AttributeIcons.line(AttributeIcons.CRITRATE, " ", content, "暴击几率")
                    .withStyle(ChatFormatting.LIGHT_PURPLE);
        }

        /** 普通伤害（精通等通用伤害加成） */
        public static Component commonDamage(String content) {
            return AttributeIcons.line(AttributeIcons.COMMON_DAMAGE, " ", content, "普通伤害")
                    .withStyle(CustomStyle.styleOfPower);
        }

        /** 受到伤害提升（如双刃剑的负面部分） */
        public static Component damageTaken(String content) {
            return AttributeIcons.line(AttributeIcons.DEFENCE, " ", content, "受到伤害")
                    .withStyle(ChatFormatting.RED);
        }

        /** 击杀回复等非面板直接属性 */
        public static Component killHeal(String content) {
            return AttributeIcons.line(AttributeIcons.HEALSTEAL, " ", content)
                    .withStyle(CustomStyle.styleOfHealth);
        }

        public static Component finalDamage(String content) {
            return AttributeIcons.line(AttributeIcons.FINAL_DAMAGE, " ", content, "最终伤害")
                    .withStyle(CustomStyle.styleOfPower);
        }

        public static Component skillDamage(String content) {
            return AttributeIcons.line(AttributeIcons.MANADAMAGE, " ", content, "技能伤害")
                    .withStyle(CustomStyle.styleOfMana);
        }

        public static Component shieldPower(String content) {
            return AttributeIcons.line(AttributeIcons.DEFENCE, " ", content, "护盾强度")
                    .withStyle(ChatFormatting.AQUA);
        }

        public static Component dodgeRate(String content) {
            return AttributeIcons.line(AttributeIcons.DODGE, " ", content, "闪避几率")
                    .withStyle(CustomStyle.styleOfFlexible);
        }

        public static Component experienceBonus(String content) {
            return AttributeIcons.line(AttributeIcons.EXPUP, " ", content, "经验加成")
                    .withStyle(ChatFormatting.GREEN);
        }

        public static Component extraProduce(String content) {
            return AttributeIcons.line(AttributeIcons.LUCK, " ", content, "额外产出")
                    .withStyle(ChatFormatting.GREEN);
        }

        public static Component miningSpeed(String content) {
            return AttributeIcons.line(AttributeIcons.EQUIP, " ", content, "挖掘速度")
                    .withStyle(ChatFormatting.GOLD);
        }

        public static Component equipmentPower(String content) {
            return AttributeIcons.line(AttributeIcons.EQUIP, " ", content, "装备效果")
                    .withStyle(ChatFormatting.AQUA);
        }

        public static Component slowResist(String content) {
            return AttributeIcons.line(AttributeIcons.SWIFT, " ", content, "减速免疫")
                    .withStyle(CustomStyle.styleOfFlexible);
        }

        public static Component firstStrike(String content) {
            return AttributeIcons.line(AttributeIcons.ATTACK, " ", content, "先手伤害")
                    .withStyle(CustomStyle.styleOfPower);
        }

        public static Component thorns(String content) {
            return AttributeIcons.line(AttributeIcons.DEFENCE, " ", content, "反伤")
                    .withStyle(ChatFormatting.RED);
        }

        public static Component attackDamage(String content) {
            return AttributeIcons.line(AttributeIcons.ATTACK, " ", content, "攻击力")
                    .withStyle(ChatFormatting.YELLOW);
        }

        /** 适应之力：物理形态使用 styleOfPower，法术形态使用 styleOfMana。 */
        public static Component adaptivePower(String content, boolean spell) {
            return AttributeIcons.line(spell ? AttributeIcons.MANADAMAGE : AttributeIcons.ATTACK,
                            " ", content, "适应之力")
                    .withStyle(spell ? CustomStyle.styleOfMana : CustomStyle.styleOfPower);
        }

        public static Component manaPenetration(String content) {
            return AttributeIcons.line(AttributeIcons.BREAKDEFENCE_MANA, " ", content, "法术穿透")
                    .withStyle(ChatFormatting.BLUE);
        }

        public static Component releaseSpeed(String content) {
            return AttributeIcons.line(AttributeIcons.COOLDOWN, " ", content, "技能急速")
                    .withStyle(ChatFormatting.AQUA);
        }

        public static Component coolDown(String content) {
            return AttributeIcons.line(AttributeIcons.COOLDOWN, " ", content, "技能急速")
                    .withStyle(ChatFormatting.AQUA);
        }

        public static Component healthSteal(String content) {
            return AttributeIcons.line(AttributeIcons.HEALSTEAL, " ", content, "生命偷取")
                    .withStyle(ChatFormatting.RED);
        }

        public static Component skillHealthSteal(String content) {
            return AttributeIcons.line(AttributeIcons.HEALSTEAL, " ", content, "全能吸血")
                    .withStyle(CustomStyle.styleOfField);
        }

        public static Component manaHealSteal(String content) {
            return AttributeIcons.line(AttributeIcons.MANA_HEALSTEAL, " ", content, "法术吸血")
                    .withStyle(CustomStyle.styleOfMana);
        }

        public static Component maxMana(String content) {
            return AttributeIcons.line(AttributeIcons.MAXMANA, " ", content, "最大法力值")
                    .withStyle(CustomStyle.styleOfMana);
        }

        public static Component manaValue(String content) {
            return AttributeIcons.line(AttributeIcons.MAXMANA, " ", content, "法力值")
                    .withStyle(CustomStyle.styleOfMana);
        }

        public static Component exHealth(String content) {
            return AttributeIcons.line(AttributeIcons.MAXHEALTH, " ", content, "额外生命值")
                    .withStyle(ChatFormatting.GREEN);
        }

        public static Component attackRange(String content) {
            return AttributeIcons.line(AttributeIcons.ATTACKRANGE, " ", content, "攻击距离")
                    .withStyle(CustomStyle.styleOfSea);
        }

        public static Component attackDamageValue(String content) {
            return AttributeIcons.line(AttributeIcons.ATTACK, " ", content, "物理伤害")
                    .withStyle(ChatFormatting.YELLOW);
        }

        public static Component manaDamageValue(String content) {
            return AttributeIcons.line(AttributeIcons.MANADAMAGE, " ", content, "魔法伤害")
                    .withStyle(ChatFormatting.LIGHT_PURPLE);
        }

        public static Component getAttackSpeed(String content) {
            return AttributeIcons.line(AttributeIcons.ATTACKSPEED, " ", content, "攻击速度")
                    .withStyle(CustomStyle.styleOfFlexible);
        }

        /**
         * 与 {@link #getAttackSpeed(String)} 等价，但内容本身就是带样式的 Component 片段
         * （例如技能描述里的倍率片段，括号需要单独着色）。
         */
        public static Component getAttackSpeed(Component content) {
            return AttributeIcons.line(AttributeIcons.ATTACKSPEED, " ", content, "攻击速度")
                    .withStyle(CustomStyle.styleOfFlexible);
        }

        public static Component getElementStrength(String content) {
            return AttributeIcons.line(AttributeIcons.ELEMENT, " ", content, "元素强度")
                    .withStyle(CustomStyle.styleOfWorld);
        }
    }

    public static void suffixOfChapterI(List<Component> components) {
        components.add(getSuffixOfChapterI());
    }

    public static Component getSuffixOfChapterI() {
        return Component.literal("德朗斯蒂克之作").withStyle(ChatFormatting.AQUA).withStyle(ChatFormatting.ITALIC);
    }

    public static void suffixOfChapterII(List<Component> components) {
        components.add(getSuffixOfChapterII());
    }

    public static Component getSuffixOfChapterII() {
        return Component.literal("艾里蒙特大陆杰作").withStyle(ChatFormatting.LIGHT_PURPLE).withStyle(ChatFormatting.ITALIC);
    }

    public static void suffixOfNether(List<Component> components) {
        components.add(getSuffixOfNether());
    }

    public static Component getSuffixOfNether() {
        return Component.literal("凶险下界之物").withStyle(CustomStyle.styleOfNether).withStyle(ChatFormatting.ITALIC);
    }

    public static Component getSuffixOfIgniteRevenant() {
        return Component.literal("燃魂残烬").withStyle(CustomStyle.styleOfPower).withStyle(ChatFormatting.ITALIC);
    }

    public static void suffixOfEnd(List<Component> components) {
        components.add(getSuffixOfEnd());
    }

    public static Component getSuffixOfEnd() {
        return Component.literal("终界遗响").withStyle(CustomStyle.styleOfEnd).withStyle(ChatFormatting.ITALIC);
    }

    public static void suffixOfSakura(List<Component> components) {
        components.add(getSuffixOfSakura());
    }

    public static Component getSuffixOfSakura() {
        return Component.literal("绯樱散华").withStyle(CustomStyle.styleOfSakura).withStyle(ChatFormatting.ITALIC);
    }

    public static void suffixOfMoon(List<Component> components) {
        components.add(getSuffixOfMoon());
    }

    public static Component getSuffixOfMoon() {
        return Component.literal("沐尘圣礼").withStyle(CustomStyle.styleOfMoon).withStyle(ChatFormatting.ITALIC);
    }

    public static void suffixOfCastle(List<Component> components) {
        components.add(getSuffixOfCastle());
    }

    public static Component getSuffixOfCastle() {
        return Component.literal("暗黑渊屑").withStyle(CustomStyle.styleOfCastle).withStyle(ChatFormatting.ITALIC);
    }

    public static void suffixOfPurpleIronKnight(List<Component> components) {
        components.add(getSuffixOfPurpleIron());
    }

    public static Component getSuffixOfPurpleIron() {
        return Component.literal("紫晶耀光").withStyle(CustomStyle.styleOfPurpleIron).withStyle(ChatFormatting.ITALIC);
    }

    public static Component getSuffixOfPlainBoss() {
        return Component.literal("普莱尼生机之作").withStyle(CustomStyle.styleOfPlain).withStyle(ChatFormatting.ITALIC);
    }

    public static void suffixOfIce(List<Component> components) {
        components.add(Component.literal("凛冰之作").withStyle(CustomStyle.styleOfIce).withStyle(ChatFormatting.ITALIC));
    }

    public static Component getSuffixOfIce() {
        return Component.literal("凛冰之作").withStyle(CustomStyle.styleOfIce).withStyle(ChatFormatting.ITALIC);
    }

    public static void suffixOfWorldSoul(List<Component> components) {
        components.add(Component.literal("新维地-本源名作").withStyle(CustomStyle.styleOfWorld).withStyle(ChatFormatting.ITALIC));
    }

    public static Component getSuffixOfWorldSoul() {
        return Component.literal("新维地-本源名作").withStyle(CustomStyle.styleOfWorld).withStyle(ChatFormatting.ITALIC);
    }

    public static Component getSuffixOfSunIsland() {
        return Component.literal("旭升岛-超凡秘藏").withStyle(CustomStyle.styleOfSunIsland).withStyle(ChatFormatting.ITALIC);
    }

    public static Component getSuffixOfDemon() {
        return Component.literal("妖魔邪力").withStyle(CustomStyle.styleOfDemon).withStyle(ChatFormatting.ITALIC);
    }

    public static void suffixOfMainStoryStar(List<Component> components) {
        components.add(Component.literal("尘月之梦").withStyle(CustomStyle.styleOfMoon1).withStyle(ChatFormatting.ITALIC));
    }

    public static Component getSuffixOfChapterStar() {
        return Component.literal("尘月之梦").withStyle(CustomStyle.styleOfMoon1).withStyle(ChatFormatting.ITALIC);
    }

    public static Component getSuffixOfBoneImp() {
        return Component.literal("炽热逸魂").withStyle(CustomStyle.styleOfWither).withStyle(ChatFormatting.ITALIC);
    }

    public static Component getSuffixOfMoontain() {
        return Component.literal("望山楼阁").withStyle(CustomStyle.styleOfMoontain).withStyle(ChatFormatting.ITALIC);
    }

    public static Component getSuffixOfAncient() {
        return Component.literal("远古沉都").withStyle(CustomStyle.styleOfWarden).withStyle(ChatFormatting.ITALIC);
    }

    public static Component getSuffixOfHarbinger() {
        return Component.literal("鹰眼工业杰作").withStyle(CustomStyle.styleOfHarbinger).withStyle(ChatFormatting.ITALIC);
    }

    public static Component getSuffixOfSakuraIslandIndustry() {
        return Component.literal("樱岛隐秘工业").withStyle(CustomStyle.styleOfSakura).withStyle(ChatFormatting.ITALIC);
    }

    public static Component getSuffixOfMushroom() {
        return Component.literal("分生之种").withStyle(CustomStyle.MUSHROOM_STYLE).withStyle(ChatFormatting.ITALIC);
    }

    public static Component getSuffixOfSmith() {
        return Component.literal("匠人").withStyle(CustomStyle.styleOfGold).withStyle(ChatFormatting.ITALIC);
    }

    public static Component getSuffixOfAlchemy() {
        return Component.literal("炼金").withStyle(CustomStyle.styleOfGold).withStyle(ChatFormatting.ITALIC);
    }

    public static Component getSuffixOfSpring2024() {
        return Component.literal("2024 - 甲辰春节")
                .withStyle(ChatFormatting.ITALIC).withStyle(CustomStyle.styleOfSpring);
    }

    public static Component getSuffixOfSpring2025() {
        return Component.literal("2025 - 乙巳春节")
                .withStyle(ChatFormatting.ITALIC).withStyle(CustomStyle.styleOfSpring);
    }

    public static Component getSuffixOfDivine() {
        return Component.literal("圣光岛")
                .withStyle(ChatFormatting.ITALIC).withStyle(CustomStyle.DIVINE_STYLE);
    }

    public static Component getSuffixOfGhastly() {
        return Component.literal("瑕光")
                .withStyle(ChatFormatting.ITALIC).withStyle(CustomStyle.GHASTLY_STYLE);
    }

    public static Component getSuffixOfBunker() {
        return Component.literal("熔心")
                .withStyle(ChatFormatting.ITALIC).withStyle(CustomStyle.BUNKER_STYLE);
    }

    public static Component getSuffixOfStoneSpider() {
        return Te.s("石岸", ChatFormatting.ITALIC, CustomStyle.styleOfStone);
    }

    public static Component getSuffixOfManaTower() {
        return Te.s("原界", ChatFormatting.ITALIC, CustomStyle.MANA_TOWER_STYLE);
    }

    public static void runeAttributeDescription(List<Component> components) {
        components.add(Component.literal(" - ").withStyle(ChatFormatting.GRAY).
                append("符石属性:").withStyle(ChatFormatting.WHITE));
    }

    public static void descriptionPassive(List<Component> components, Component name) {
        components.add(Component.literal(" - ").withStyle(ChatFormatting.GRAY).
                append(Component.literal("被动 ").withStyle(ChatFormatting.GREEN)).
                append(name));
    }

    public static void solePassiveDescription(List<Component> components, Component name) {
        components.add(Component.literal(" - ").withStyle(ChatFormatting.GRAY).
                append(Component.literal("唯一被动 ").withStyle(CustomStyle.styleOfMoontain)).
                append(name));
    }

    public static void descriptionActive(List<Component> components, Component name) {
        components.add(Component.literal(" - ").withStyle(ChatFormatting.GRAY).
                append(Component.literal("主动 ").withStyle(ChatFormatting.AQUA)).
                append(name));
    }

    public static void suffixOfElement(List<Component> components) {
        components.add(getSuffixOfElement());
    }
    public static Component getSuffixOfElement() {
        for (int i = 0; i < Compute.colorList.size(); i++) {
            Color color = Compute.colorList.get(i);
            if (color.Add()) {
                Compute.colorList.set(i, new Color(color.targetRGB, Compute.colorMap.get(color.targetRGB), 100));
            }
        }
        return Component.literal("E").withStyle(Style.EMPTY.withColor(TextColor.parseColor(Compute.colorList.get(0).getRGB()))).withStyle(ChatFormatting.ITALIC).
                append(Component.literal("l").withStyle(Style.EMPTY.withColor(TextColor.parseColor(Compute.colorList.get(1).getRGB()))).withStyle(ChatFormatting.ITALIC)).
                append(Component.literal("e").withStyle(Style.EMPTY.withColor(TextColor.parseColor(Compute.colorList.get(2).getRGB()))).withStyle(ChatFormatting.ITALIC)).
                append(Component.literal("m").withStyle(Style.EMPTY.withColor(TextColor.parseColor(Compute.colorList.get(3).getRGB()))).withStyle(ChatFormatting.ITALIC)).
                append(Component.literal("e").withStyle(Style.EMPTY.withColor(TextColor.parseColor(Compute.colorList.get(4).getRGB()))).withStyle(ChatFormatting.ITALIC)).
                append(Component.literal("n").withStyle(Style.EMPTY.withColor(TextColor.parseColor(Compute.colorList.get(5).getRGB()))).withStyle(ChatFormatting.ITALIC)).
                append(Component.literal("t").withStyle(Style.EMPTY.withColor(TextColor.parseColor(Compute.colorList.get(6).getRGB()))).withStyle(ChatFormatting.ITALIC));
    }

    public static void coolDownTimeDescription(List<Component> components, int seconds) {
        components.add(Component.literal(" 冷却时间:").withStyle(ChatFormatting.WHITE).
                append(Component.literal(seconds + "s").withStyle(ChatFormatting.AQUA)));
    }

    public static void getStableCoolDownTimeDescription(List<Component> components, int seconds) {
        components.add(Component.literal(" 固定冷却时间:").withStyle(ChatFormatting.WHITE).
                append(Component.literal(seconds + "s").withStyle(ChatFormatting.AQUA)));
    }

    public static Component getCooldownTimeDescription(int seconds) {
        return Component.literal(" 冷却时间:").withStyle(ChatFormatting.WHITE).
                append(Component.literal(seconds + "s").withStyle(ChatFormatting.AQUA));
    }

    public static void coolDownTimeDescription(List<Component> components, double seconds) {
        components.add(Component.literal(" 冷却时间:").withStyle(ChatFormatting.WHITE).
                append(Component.literal(String.format("%.1f", seconds) + "s").withStyle(ChatFormatting.AQUA)));
    }

    public static void manaCostDescription(List<Component> components, int num) {
        components.add(Component.literal(" 法力消耗:").withStyle(ChatFormatting.WHITE).
                append(Component.literal(num + "").withStyle(ChatFormatting.LIGHT_PURPLE)));
    }

    public static Component getDefenceTypeDescriptionOfCurios() {
        return Component.literal(" 防御型饰品").withStyle(CustomStyle.styleOfPlain);
    }

    public static Component getAttackTypeDescriptionOfCurios() {
        return Component.literal(" 进攻型饰品").withStyle(CustomStyle.styleOfPower);
    }

    public static Component getFuncTypeDescriptionOfCurios() {
        return Component.literal(" 功能型饰品").withStyle(CustomStyle.styleOfWorld);
    }

    public static Component getComprehensiveTypeDescriptionOfCurios() {
        return Component.literal(" 综合型饰品").withStyle(CustomStyle.styleOfIce);
    }

    public static Component getAllTypeDescriptionOfCurios() {
        return Component.literal(" 全能型饰品").withStyle(CustomStyle.styleOfSakura);
    }

    public static Component getUniformSuffix() {
        /*return Component.literal("uniform - e").withStyle(ChatFormatting.AQUA);*/
        return Component.literal("联合研院").withStyle(CustomStyle.styleOfWorld).
                append(Component.literal(" - ").withStyle(ChatFormatting.YELLOW)).
                append(Component.literal("研制").withStyle(ChatFormatting.AQUA));
    }

    public static Component getDemonAndElementStorySuffix1Wraq() {
        return Component.literal("迪艾往事 - 新维地阵营").withStyle(CustomStyle.styleOfWorld).withStyle(ChatFormatting.ITALIC);
    }

    public static Component getDemonAndElementStorySuffix1Sakura() {
        return Component.literal("迪艾往事 - 新樱岛阵营").withStyle(CustomStyle.styleOfSakura).withStyle(ChatFormatting.ITALIC);
    }

    public static Component getDemonAndElementStorySuffix2Wraq() {
        return Component.literal("迪艾二战 - 天空城阵营").withStyle(CustomStyle.styleOfSky).withStyle(ChatFormatting.ITALIC);
    }

    public static Component getDemonAndElementStorySuffix2Sakura() {
        return Component.literal("迪艾二战 - 新樱岛阵营").withStyle(CustomStyle.styleOfDemon).withStyle(ChatFormatting.ITALIC);
    }

    public static Component getIntensifiedSuffix() {
        return Component.literal("激化-非稳定之物").withStyle(CustomStyle.styleOfPower).withStyle(ChatFormatting.ITALIC);
    }

    public static Component getSpurSuffix() {
        return Component.literal("支线-生产劳动所获").withStyle(ChatFormatting.AQUA);
    }

    public static Component getNormalPickaxeSuffix() {
        return Component.literal("史蒂夫圣剑").withStyle(ChatFormatting.AQUA);
    }

    public static Component getSuffixOfSouvenirs() {
        return Te.s(rainBowNameFiveChar("✧纪念品✧"));
    }

    public static Component rainBowNameFiveChar(String s) {
        for (int i = 0; i < RainbowCrystal.colorList.size(); i++) {
            Color color = RainbowCrystal.colorList.get(i);
            if (color.Add()) {
                RainbowCrystal.colorList.set(i, new Color(color.targetRGB, RainbowCrystal.colorMap.get(color.targetRGB), 100));
            }
        }
        return Component.literal(s.substring(0, 1)).withStyle(Style.EMPTY.withColor(TextColor.parseColor(RainbowCrystal.colorList.get(0).getRGB()))).withStyle(ChatFormatting.BOLD)
                .append(Component.literal(s.substring(1, 2)).withStyle(Style.EMPTY.withColor(TextColor.parseColor(RainbowCrystal.colorList.get(1).getRGB()))).withStyle(ChatFormatting.BOLD))
                .append(Component.literal(s.substring(2, 3)).withStyle(Style.EMPTY.withColor(TextColor.parseColor(RainbowCrystal.colorList.get(2).getRGB()))).withStyle(ChatFormatting.BOLD))
                .append(Component.literal(s.substring(3, 4)).withStyle(Style.EMPTY.withColor(TextColor.parseColor(RainbowCrystal.colorList.get(3).getRGB()))).withStyle(ChatFormatting.BOLD))
                .append(Component.literal(s.substring(4, 5)).withStyle(Style.EMPTY.withColor(TextColor.parseColor(RainbowCrystal.colorList.get(0).getRGB()))).withStyle(ChatFormatting.BOLD));
    }

    public static Component getAttackDamageDotDescription(int lastSeconds, int times, String rate) {
        return Component.literal("在").withStyle(ChatFormatting.WHITE).
                append(Component.literal(lastSeconds + "s").withStyle(ChatFormatting.AQUA)).
                append(Component.literal("内造成").withStyle(ChatFormatting.WHITE)).
                append(Component.literal(times + "次").withStyle(ChatFormatting.YELLOW)).
                append(AttributeDescription.attackDamageValue(rate));
    }

    public static Component getCritDamageInfluenceDescription() {
        return Component.literal(" 这个伤害受").withStyle(ChatFormatting.WHITE).
                append(AttributeDescription.critRate("")).
                append(Component.literal("及").withStyle(ChatFormatting.WHITE)).
                append(AttributeDescription.critDamage("")).
                append(Component.literal("影响").withStyle(ChatFormatting.WHITE));
    }

    public static Component getAttackEffectDescription() {
        return Te.s("附带", "攻击特效", CustomStyle.styleOfSea);
    }

    public static Component getSuffixOfSummer2024() {
        return Te.s(" 2024暑期活动", ChatFormatting.BOLD, CustomStyle.styleOfPower);
    }

    public static Component getSuffixOfSummer2025() {
        return Te.s(" 2025暑期活动", ChatFormatting.BOLD, CustomStyle.styleOfPower);
    }

    public static Component getCommonDamageEnhance(String value) {
        return AttributeIcons.line(AttributeIcons.COMMON_DAMAGE, " ", value, "普通伤害提升").withStyle(CustomStyle.styleOfMoon);
    }

    public static Component getAttackDamageEnhance(String value) {
        return AttributeIcons.line(AttributeIcons.ATTACK_DAMAGE_ENHANCE, " ", value, "物理伤害提升").withStyle(CustomStyle.styleOfPower);
    }

    public static Component getManaDamageEnhance(String value) {
        return AttributeIcons.line(AttributeIcons.MANA_DAMAGE_ENHANCE, " ", value, "魔法伤害提升").withStyle(CustomStyle.styleOfMana);
    }

    public static Component getNormalAttackDamageEnhance(String value) {
        return Te.m(value + "近战攻击增幅", ChatFormatting.YELLOW);
    }

    public static Component getBowAttackDamageEnhance(String value) {
        return Te.m(value + "箭矢攻击增幅", CustomStyle.styleOfFlexible);
    }

    public static Component getManaAttackDamageEnhance(String value) {
        return Te.m(value + "法球攻击增幅", CustomStyle.styleOfMana);
    }

    public static Component getResistance(String value) {
        return Te.m(value + "抗性提升", CustomStyle.styleOfStone);
    }

    public static void emojiDescriptionBaseAttackDamage(List<Component> components, double BaseDamage) {
        components.add(AttributeIcons.line(AttributeIcons.ATTACK, " 基础攻击").withStyle(ChatFormatting.AQUA).
                append(Component.literal(" " + String.format("%.0f", BaseDamage)).withStyle(ChatFormatting.WHITE)));
    }


    public static void emojiDescriptionAttackSpeed(List<Component> components, double AttackSpeed) {
        components.add(AttributeIcons.line(AttributeIcons.ATTACKSPEED, " 攻击速度").withStyle(CustomStyle.styleOfSky).
                append(Component.literal(" " + String.format("%.1f", (4 + AttackSpeed))).withStyle(ChatFormatting.WHITE)));
    }

    public static void emojiDescriptionDefencePenetration(List<Component> components, double DefencePenetration) {
        components.add(AttributeIcons.line(AttributeIcons.BREAKDEFENCE, " 护甲穿透").withStyle(ChatFormatting.GRAY).
                append(Component.literal("+" + String.format("%.0f%%", DefencePenetration * 100)).withStyle(ChatFormatting.WHITE)));
    }


    public static void emojiDescriptionDefencePenetration0(List<Component> components, double DefencePenetration) {
        components.add(AttributeIcons.line(AttributeIcons.BREAKDEFENCE, " 护甲穿透").withStyle(ChatFormatting.GRAY).
                append(Component.literal("+" + String.format("%.0f", DefencePenetration)).withStyle(ChatFormatting.WHITE)));
    }


    public static void emojiDescriptionCritRate(List<Component> components, double criticalHitRate) {
        components.add(AttributeIcons.line(AttributeIcons.CRITRATE, " 暴击几率").withStyle(ChatFormatting.LIGHT_PURPLE).
                append(Component.literal("+" + String.format(criticalHitRate == 0 ? "%.0f%%" : "%.1f%%", criticalHitRate * 100)).withStyle(ChatFormatting.WHITE)));
    }


    public static void emojiDescriptionCritDamage(List<Component> components, double CriticalHitDamage) {
        components.add(AttributeIcons.line(AttributeIcons.CRITDAMAGE, " 暴击伤害").withStyle(ChatFormatting.BLUE).
                append(Component.literal("+" + String.format("%.0f%%", CriticalHitDamage * 100)).withStyle(ChatFormatting.WHITE)));
    }


    public static void emojiDescriptionHealSteal(List<Component> components, double HealSteal) {
        components.add(AttributeIcons.line(AttributeIcons.HEALSTEAL, " 生命偷取").withStyle(ChatFormatting.RED).
                append(Component.literal("+" + String.format("%.0f‱", HealSteal * 100)).withStyle(ChatFormatting.WHITE)));
    }

    public static void emojiDescriptionManaHealSteal(List<Component> components, double HealSteal) {
        components.add(AttributeIcons.line(AttributeIcons.MANA_HEALSTEAL, " 法术吸血").withStyle(CustomStyle.styleOfMana).
                append(Component.literal("+" + String.format("%.0f‱", HealSteal * 100)).withStyle(ChatFormatting.WHITE)));
    }


    public static void emojiDescriptionCommonMovementSpeed(List<Component> components, double movementSpeed) {
        if (movementSpeed >= 0) {
            components.add(AttributeIcons.line(AttributeIcons.SPEED, " 移动速度").withStyle(ChatFormatting.GREEN).
                    append(Component.literal("+" + String.format(movementSpeed == 0 ? "%.0f%%" : "%.1f%%", movementSpeed * 100)).withStyle(ChatFormatting.WHITE)));
        } else {
            components.add(AttributeIcons.line(AttributeIcons.SPEED, " 移动速度").withStyle(ChatFormatting.RED).
                    append(Component.literal("-" + String.format(movementSpeed == 0 ? "%.0f%%" : "%.1f%%", -movementSpeed * 100)).withStyle(ChatFormatting.WHITE)));

        }
    }


    public static void emojiDescriptionAttackRange(List<Component> components, double attackRangeUp) {
        components.add(AttributeIcons.line(AttributeIcons.ATTACKRANGE, " 攻击距离").withStyle(CustomStyle.styleOfSea).
                append(Component.literal("+" + String.format(attackRangeUp == 0 ? "%.0f" : "%.2f", attackRangeUp)).withStyle(ChatFormatting.WHITE)));
    }

    public static void emojiDescriptionManaAttackDamage(List<Component> components, double ManaDamage) {
        components.add(AttributeIcons.line(AttributeIcons.MANADAMAGE, " 魔法攻击").withStyle(ChatFormatting.LIGHT_PURPLE).
                append(Component.literal(" " + String.format("%.0f", ManaDamage)).withStyle(ChatFormatting.WHITE)));
    }


    public static void manaCostDescription(List<Component> components, double ManaCost) {
        components.add(AttributeIcons.line(AttributeIcons.MANACOST, " 法力消耗").withStyle(ChatFormatting.DARK_PURPLE).
                append(Component.literal(" " + String.format("%.0f", ManaCost)).withStyle(ChatFormatting.WHITE)));
    }


    public static void emojiDescriptionManaPenetration(List<Component> components, double ManaPenetration) {
        components.add(AttributeIcons.line(AttributeIcons.BREAKDEFENCE_MANA, " 魔法穿透").withStyle(ChatFormatting.BLUE).
                append(Component.literal("+" + String.format("%.0f%%", ManaPenetration * 100)).withStyle(ChatFormatting.WHITE)));
    }


    public static void emojiDescriptionManaPenetration0(List<Component> components, double ManaPenetration0) {
        components.add(AttributeIcons.line(AttributeIcons.BREAKDEFENCE_MANA, " 魔法穿透").withStyle(ChatFormatting.BLUE).
                append(Component.literal("+" + String.format("%.0f", ManaPenetration0)).withStyle(ChatFormatting.WHITE)));
    }


    public static void emojiDescriptionManaRecover(List<Component> components, double manaRecover) {
        components.add(AttributeIcons.line(AttributeIcons.MANAREPLY, " 法力回复").withStyle(ChatFormatting.LIGHT_PURPLE).
                append(Component.literal("+" + String.format(manaRecover == 0 ? "%.0f" : "%.1f", manaRecover)).withStyle(ChatFormatting.WHITE)));
    }


    public static void emojiDescriptionMaxHealth(List<Component> components, double MaxHealth) {
        if (MaxHealth < 0) {
            components.add(AttributeIcons.line(AttributeIcons.MAXHEALTH, " 最大生命值").withStyle(ChatFormatting.GREEN).
                    append(Component.literal("-" + String.format("%.0f", -MaxHealth)).withStyle(ChatFormatting.RED)));

        } else {
            components.add(AttributeIcons.line(AttributeIcons.MAXHEALTH, " 最大生命值").withStyle(ChatFormatting.GREEN).
                    append(Component.literal("+" + String.format("%.0f", MaxHealth)).withStyle(ChatFormatting.WHITE)));
        }
    }


    public static void emojiDescriptionHealAmplification(List<Component> components, double HealEffect) {
        components.add(AttributeIcons.line(AttributeIcons.HEALPOWER, " 治疗强度").withStyle(CustomStyle.styleOfHealth).
                append(Component.literal("+" + String.format("%.0f%%", HealEffect * 100)).withStyle(ChatFormatting.WHITE)));
    }

    public static void emojiDescriptionExpUp(List<Component> components, double ExpUp) {
        components.add(AttributeIcons.line(AttributeIcons.EXPUP, " 经验加成").withStyle(ChatFormatting.LIGHT_PURPLE).
                append(Component.literal("+" + String.format("%.0f%%", ExpUp * 100)).withStyle(ChatFormatting.WHITE)));
    }

    public static void emojiDescriptionLuckyUp(List<Component> components, double Lucky) {
        components.add(AttributeIcons.line(AttributeIcons.LUCK, " 幸运加成").withStyle(ChatFormatting.LIGHT_PURPLE).
                append(Component.literal("+" + String.format("%.0f%%", Lucky * 100)).withStyle(ChatFormatting.WHITE)));
    }

    public static void emojiDescriptionDefenceRate(List<Component> components, double Defence) {
        components.add(AttributeIcons.line(AttributeIcons.DEFENCE, " 护甲加成").withStyle(ChatFormatting.GRAY).
                append(Component.literal("+" + String.format("%.0f%%", Defence * 100)).withStyle(ChatFormatting.WHITE)));
    }

    public static void emojiDescriptionExAttackDamageRate(List<Component> components, double ExDamageRate) {
        components.add(AttributeIcons.line(AttributeIcons.ATTACK, " 额外攻击").withStyle(ChatFormatting.YELLOW).
                append(Component.literal(" " + String.format("%.0f%%", ExDamageRate * 100)).withStyle(ChatFormatting.WHITE)));
    }

    public static void emojiDescriptionCoolDown(List<Component> components, double CoolDown) {
        components.add(AttributeIcons.line(AttributeIcons.COOLDOWN, " 技能急速").withStyle(ChatFormatting.AQUA).
                append(Component.literal(" " + String.format("%.0f", CoolDown * 100)).withStyle(ChatFormatting.WHITE)));
    }

    public static void emojiDescriptionDefence(List<Component> components, double Defence) {
        components.add(AttributeIcons.line(AttributeIcons.DEFENCE, " 基础护甲").withStyle(ChatFormatting.GRAY).
                append(Component.literal("+" + String.format("%.0f", Defence)).withStyle(ChatFormatting.WHITE)));
    }

    public static void emojiDescriptionDamageDirectDecrease(List<Component> components, double value) {
        components.add(AttributeIcons.line(AttributeIcons.DAMAGE_REDUCTION, " 伤害削减").withStyle(CustomStyle.styleOfStone).
                append(Component.literal("+" + String.format("%.0f", value)).withStyle(ChatFormatting.WHITE)));
    }

    public static void emojiDescriptionHealthRecover(List<Component> components, double healthReplay) {
        components.add(AttributeIcons.line(AttributeIcons.HEALTHRECOVER, " 生命回复").withStyle(ChatFormatting.GREEN).
                append(Component.literal("+" + String.format(healthReplay == 0 ? "%.0f" : "%.1f", healthReplay)).withStyle(ChatFormatting.WHITE)));
    }

    public static void emojiDescriptionExAttackDamage(List<Component> components, double ExDamage) {
        components.add(AttributeIcons.line(AttributeIcons.ATTACK, " 额外攻击").withStyle(ChatFormatting.YELLOW).
                append(Component.literal(" " + String.format("%.0f", ExDamage)).withStyle(ChatFormatting.WHITE)));
    }

    public static void emojiDescriptionManaDefence(List<Component> components, double Defence) {
        components.add(AttributeIcons.line(AttributeIcons.MANADEFENCE, " 魔法抗性").withStyle(ChatFormatting.BLUE).
                append(Component.literal("+" + String.format("%.0f", Defence)).withStyle(ChatFormatting.WHITE)));
    }

    public static void emojiDescriptionMaxMana(List<Component> components, double MaxMana) {
        components.add(AttributeIcons.line(AttributeIcons.MAXMANA, " 最大法力值").withStyle(ChatFormatting.LIGHT_PURPLE).
                append(Component.literal("+" + String.format("%.0f", MaxMana)).withStyle(ChatFormatting.WHITE)));
    }


    public static void emojiDescriptionSwiftness(List<Component> components, double swiftness) {
        components.add(AttributeIcons.line(AttributeIcons.SWIFT, " 迅捷").withStyle(ChatFormatting.GREEN).
                append(Component.literal("+" + String.format(swiftness == 0 ? "%.0f" : "%.2f", swiftness)).withStyle(ChatFormatting.WHITE)));
    }

    public static void emojiDescriptionToughness(List<Component> components, double toughness) {
        components.add(AttributeIcons.line(AttributeIcons.TOUGHNESS, " 韧性").withStyle(CustomStyle.styleOfEnd)
                .append(Te.s("+", BasicAttributeDescription.getDecimal(toughness, 1))));
    }

    public static void descriptionDash(List<Component> components, ChatFormatting chatFormatting0, ChatFormatting chatFormatting1, ChatFormatting chatFormatting2) {
        components.add(Component.literal("─").withStyle(chatFormatting0).
                append(Component.literal("───────────────────").withStyle(chatFormatting1).
                        append(Component.literal("─").withStyle(chatFormatting2))));
    }

    public static void descriptionDash(List<Component> components, ChatFormatting chatFormatting0, Style chatFormatting1, ChatFormatting chatFormatting2) {
        components.add(Component.literal("─").withStyle(chatFormatting0).
                append(Component.literal("───────────────────").withStyle(chatFormatting1).
                        append(Component.literal("─").withStyle(chatFormatting2))));
    }

    public static void descriptionDash(List<Component> components, Style style) {
        components.add(Te.s("─", "─".repeat(19), style, "─"));
    }

    public static void descriptionOfBasic(List<Component> components) {
        components.add(Component.literal("β-基础属性:").withStyle(CustomStyle.styleOfPlain));
    }


    public static void descriptionOfOnly(List<Component> components) {
        components.add(Component.literal("-唯一:").withStyle(ChatFormatting.WHITE).withStyle(ChatFormatting.GREEN));
    }

    public static void descriptionOfAddition(List<Component> components) {
        components.add(Component.literal("α-额外属性:").withStyle(CustomStyle.styleOfPower));
    }

    public static void descriptionNum(List<Component> components, String string, Component component, String string1) {
        components.add(Component.literal(string).withStyle(ChatFormatting.WHITE).
                append(component).append(string1).withStyle(ChatFormatting.WHITE));
    }

    public static Component getAutoAdaptDamageDescription(String value) {
        return Te.m(value + "自适应伤害", ChatFormatting.LIGHT_PURPLE);
    }

    public static Component getAutoAdaptTrueDamageDescription(String value) {
        return Te.m(value + "自适应真实伤害", CustomStyle.styleOfSea);
    }

    public static Component exAttackDamage(String content) {
        return Component.literal(content + "额外物理伤害").withStyle(CustomStyle.styleOfPower);
    }

    public static Component exManaDamage(String content) {
        return Component.literal(content + "额外魔法伤害").withStyle(CustomStyle.styleOfMana);
    }

    public static Component exTrueDamage(String content) {
        return Component.literal(content + "额外真实伤害").withStyle(CustomStyle.styleOfSea);
    }

    public static List<Component> getItemStackDescriptionList(List<ItemStack> list) {
        List<Component> components = new ArrayList<>();
        for (ItemStack stack : list) {
            components.add(Te.s(stack, " * " + stack.getCount(), CustomStyle.styleOfWorld));
        }
        return components;
    }

    public static Component getRightAngleQuote(String content, Style style) {
        return Te.s("「" + content + "」", style);
    }

    public static Component getProgressBar(int length, double count, double maxCount, Style style) {
        int num = (int) (Math.min(count, maxCount) / maxCount * length);
        return Te.s("|".repeat(num), style, "|".repeat(length - num), ChatFormatting.GRAY);
    }

    public static Component getSuffixOfCooking() {
        return Te.s("维瑞乐事", ChatFormatting.ITALIC, CustomStyle.MUSHROOM_STYLE);
    }

    public static Component getSuffixOfShiro() {
        return Te.s("Childish White", ChatFormatting.ITALIC, CustomStyle.SHIRO_STYLE);
    }

    public static Component getSuffixOfSilverDragon() {
        return Te.s("银龙传说", ChatFormatting.ITALIC, CustomStyle.SILVER_DRAGON_STYLE);
    }

    public static Component getSuffixOfINaRI() {
        return Te.s("稻荷神", ChatFormatting.ITALIC, CustomStyle.styleOfField);
    }

    public static Component getSuffixOfDeepSea() {
        return Te.s("深海神话", ChatFormatting.ITALIC, CustomStyle.styleOfSea);
    }

    public static Component getSuffixOfSuperCold() {
        return Te.s("极寒之地", ChatFormatting.ITALIC, CustomStyle.styleOfIce);
    }

    public static Component getSuffixOfWind() {
        return Te.s("风之高地", ChatFormatting.ITALIC, CustomStyle.styleOfWind);
    }
}
