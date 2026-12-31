package fun.wraq.series.gems;

import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

import java.util.List;
import java.util.Map;

interface SkyHeart extends EquipmentAmplifier {
    @Override
    default double rate(Map<Item, Double> attribute, Source source) {
        return attribute == Utils.adaptivePower || attribute == Utils.movementSpeedCommon ? 0.15 : 0;
    }

    final class Gem extends WraqGem implements SkyHeart {
        Gem() {
            super(new Item.Properties().rarity(CustomStyle.SkyBold), List.of(), CustomStyle.styleOfSky,
                    Component.literal("使镶嵌装备提供的适应之力和移动速度提升15%。").withStyle(CustomStyle.styleOfSky),
                    ComponentUtils.getSuffixOfChapterII());
        }
    }

    final class Infused extends WraqGem.WraqGemD implements SkyHeart {
        Infused(WraqGem gem) { super(gem); }
    }

    final class Ore extends WraqGem.WraqGemO implements SkyHeart {
        Ore(WraqGem gem) { super(gem, 2); }
    }
}
