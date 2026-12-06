package fun.wraq.series.overworld.chapter2.evoker;

import fun.wraq.common.equip.WraqSceptre;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * 魔源之杖：法术攻击+40、法术穿透+15%、固定法术穿透+15。
 */
public class EvokerSceptre extends WraqSceptre {

    public EvokerSceptre(Properties p_42964_, int tier) {
        super(p_42964_);
        Utils.manaDamage.put(this, 40d);
        Utils.manaPenetration.put(this, 0.15);
        Utils.manaPenetration0.put(this, 15d);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfMana;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        return List.of();
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfChapterII();
    }
}
