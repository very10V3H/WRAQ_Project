package fun.wraq.series.overworld.castle;

import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.overworld.chapter1.plain.LifeSceptre;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

public class TreeSceptre extends LifeSceptre {

    public TreeSceptre(Properties properties) {
        super(properties, 4);
        Utils.manaPenetration0.put(this, 15d);
        Utils.coolDownDecrease.put(this, 0.20);
        Utils.levelRequire.put(this, 80);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfHealth;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfCastle();
    }
}
