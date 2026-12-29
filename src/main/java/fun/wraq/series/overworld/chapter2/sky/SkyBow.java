package fun.wraq.series.overworld.chapter2.sky;

import fun.wraq.common.equip.WraqBow;
import fun.wraq.common.impl.forge.IgnoreForgeQuality;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 天空之隼：攻击速度+12%、暴击几率+12%。
 */
public class SkyBow extends WraqBow implements IgnoreForgeQuality {

    public SkyBow(Properties p_40524_) {
        super(p_40524_);
        Utils.levelRequire.put(this, 50);
        Utils.attackSpeedEnhance.put(this, 0.12);
        Utils.critRate.put(this, 0.12);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfSky;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        return new ArrayList<>();
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfChapterII();
    }
}
