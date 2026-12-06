package fun.wraq.series.overworld.chapter1.mine;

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
        return List.of();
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
