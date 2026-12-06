package fun.wraq.series.overworld.wind;

import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class WindSword extends WraqSword implements ForgeItem {

    private final int tier;

    public WindSword(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
        Utils.toughness.put(this, 0.2);
        Utils.attackSpeedEnhance.put(this, 0.1);
        Utils.movementSpeedCommon.put(this, 0.1);
        Utils.levelRequire.put(this, 180);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfKaze;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        return List.of();
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfWind();
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        if (tier == 0) {
            return List.of(
                    new ItemStack(WindItems.WIND_CRYSTAL_0.get(), 10),
                    new ItemStack(WindItems.WIND_RUNE.get(), 10)
            );
        }
        if (tier == 3) {
            return List.of(
                    new ItemStack(ModItems.COLLEGE_SENIOR_EQUIP_TICKET.get())
            );
        }
        return List.of();
    }
}
