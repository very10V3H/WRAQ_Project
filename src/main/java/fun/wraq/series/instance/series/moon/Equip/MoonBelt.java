package fun.wraq.series.instance.series.moon.Equip;

import fun.wraq.common.equip.WraqCurios;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

public class MoonBelt extends WraqCurios {

    public MoonBelt(Properties p_41383_) {
        super(p_41383_);
        Utils.attackDamage.put(this, 40d);
        Utils.manaDamage.put(this, 40d);
        Utils.defencePenetration.put(this, 0.10);
        Utils.manaPenetration.put(this, 0.10);
        Utils.coolDownDecrease.put(this, 0.10);
        Utils.levelRequire.put(this, 120);
    }

    @Override
    public Component getTypeDescription() {
        return ComponentUtils.getAttackTypeDescriptionOfCurios();
    }

    @Override
    public Style hoverMainStyle() {
        return CustomStyle.styleOfMoon;
    }

    @Override
    public Component suffix() {
        return ComponentUtils.getSuffixOfMoon();
    }
}
