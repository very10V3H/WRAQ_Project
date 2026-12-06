package fun.wraq.series.instance.series.warden;

import fun.wraq.common.equip.WraqOffHandItem;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class WardenOffhandItem extends WraqOffHandItem {

    public WardenOffhandItem(Properties properties, Component type) {
        super(properties, type);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfWarden;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        return new ArrayList<>();
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfAncient();
    }
}
