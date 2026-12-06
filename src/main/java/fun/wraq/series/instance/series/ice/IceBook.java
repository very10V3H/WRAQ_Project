package fun.wraq.series.instance.series.ice;

import fun.wraq.common.equip.WraqOffHandItem;
import fun.wraq.common.fast.Te;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class IceBook extends WraqOffHandItem {

    public IceBook(Properties properties) {
        super(properties, Te.s("魔导书", CustomStyle.styleOfMana));
        Utils.maxMana.put(this, 250d);
        Utils.manaRecover.put(this, 10d);
        Utils.coolDownDecrease.put(this, 0.2);
        Utils.levelRequire.put(this, 135);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfIce;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        return List.of();
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfIce();
    }
}
