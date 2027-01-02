package fun.wraq.series.instance.series.moon.Equip;

import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.registry.ModArmorMaterials;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.system.ore.OreItems;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class MoonArmor extends WraqArmor implements ForgeItem, fun.wraq.common.equip.impl.ActiveItem {

    @Override public String equipActiveName() { return type == Type.HELMET ? "月引" : ""; }
    @Override public double manaCost(net.minecraft.world.entity.player.Player player) { return 0; }

    @Override
    public void active(net.minecraft.world.entity.player.Player player) {
        if (type == Type.HELMET && player instanceof net.minecraft.server.level.ServerPlayer server) {
            MoonAbilities.gravity(server, this);
        }
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        var lines = new java.util.ArrayList<Component>();
        ComponentUtils.descriptionActive(lines, Component.literal(type == Type.HELMET ? "月引" : "踏月").withStyle(getMainStyle()));
        if (type == Type.HELMET) {
            lines.add(Component.literal(" 在脚下制造半径8格的引力区域，持续牵引敌人2秒。"));
            ComponentUtils.coolDownTimeDescription(lines, 10);
        } else {
            lines.add(Component.literal(" 每移动1格积攒1层，最多50层。"));
            lines.add(Component.literal(" 满层时双击空格，消耗全部层数飞行3秒。"));
        }
        return lines;
    }

    public MoonArmor(ModArmorMaterials material, Type type, Properties properties) {
        super(material, type, properties);
        if (type.equals(Type.LEGGINGS)) {
            Utils.maxHealth.put(this, 800d);
            Utils.percentHealthRecover.put(this, 0.005);
        }
        if (type.equals(Type.HELMET)) {
            Utils.maxHealth.put(this, 800d);
            Utils.healthRecover.put(this, 50d);
        }
        Utils.levelRequire.put(this, 120);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfMoon1;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfMoon();
    }

    @Override
    public boolean isFoil(ItemStack p_41453_) {
        return true;
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        return List.of(
                new ItemStack(ModItems.MOON_COMPLETE_GEM.get(), 4),
                new ItemStack(OreItems.WRAQ_ORE_1_ITEM.get(), 32)
        );
    }
}
