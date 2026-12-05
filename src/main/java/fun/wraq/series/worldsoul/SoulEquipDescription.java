package fun.wraq.series.worldsoul;

import fun.wraq.common.fast.Te;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * AI-Generated, 2026-12-05
 * 隙石系列主手装备的通用说明文本。
 */
public class SoulEquipDescription {

    /**
     * 物品自身的首行描述 + 通用说明。
     */
    public static List<Component> of(String description) {
        List<Component> components = new ArrayList<>();
        components.add(Te.m(description));
        components.addAll(common());
        return components;
    }

    /**
     * 三件隙石装备通用的说明文本。
     */
    public static List<Component> common() {
        List<Component> components = new ArrayList<>();
        components.add(Te.m("注：在散花中，主手手持带有\"可作主手\"的物品，会改变玩家普通攻击方式。", ChatFormatting.GRAY));
        components.add(Te.m("剑术", CustomStyle.styleOfPower).
                append(Te.m(" 对应 ")).
                append(Te.m("剑术普攻", CustomStyle.styleOfPower)).
                append(Te.m(" ")).
                append(Te.m("剑术技能组", CustomStyle.styleOfPower)));
        components.add(Te.m("弓术", CustomStyle.styleOfFlexible).
                append(Te.m(" 对应 ")).
                append(Te.m("箭矢普攻", CustomStyle.styleOfFlexible)).
                append(Te.m(" ")).
                append(Te.m("弓术技能组", CustomStyle.styleOfFlexible)));
        components.add(Te.m("法术", CustomStyle.styleOfMana).
                append(Te.m(" 对应 ")).
                append(Te.m("法球普通", CustomStyle.styleOfMana)).
                append(Te.m(" ")).
                append(Te.m("法术技能组", CustomStyle.styleOfMana)));
        components.add(Te.m("主手物品与八个装备格可共同提供属性、被动效果增益"));
        components.add(Te.m("后续希望改变物品模型，可以通过时装工坊自行更改~"));
        return components;
    }
}
