package fun.wraq.series.overworld.chapter1.mine;

import fun.wraq.series.gems.EquipmentAmplifier;
import fun.wraq.series.gems.EquipmentAmplifier.Source;
import fun.wraq.common.equip.WraqOffHandItem;
import fun.wraq.common.fast.Te;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class MineShield extends WraqOffHandItem {

    public MineShield() {
        super(new Properties().rarity(CustomStyle.VolcanoItalic), Te.s("手盾", CustomStyle.styleOfMine));
        Utils.expUp.put(this, 0.1);
        Utils.defence.put(this, 10d);
        Utils.manaDefence.put(this, 10d);
        Utils.shieldTag.put(this, 1d);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfMine;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> lines = new java.util.ArrayList<>();
        ComponentUtils.descriptionPassive(lines, Te.s("钢铁守护", getMainStyle()));
        lines.add(Te.s(" 副手持有时，受击后获得", ComponentUtils.AttributeDescription.defence("每级1"),
                EquipmentAmplifier.suffix(stack, Utils.defence, Source.PASSIVE, 1, false), "，持续5s。"));
        return lines;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfChapterI();
    }

    @Override
    public boolean isFoil(ItemStack p_41453_) {
        return true;
    }

}
