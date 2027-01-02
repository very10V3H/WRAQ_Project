package fun.wraq.series.overworld.chapter1.mine;

import fun.wraq.common.equip.WraqOffHandItem;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.damage.OnWithStandDamageEquip;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.system.buff.BuffSystem;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.gems.EquipmentAmplifier;
import fun.wraq.series.gems.EquipmentAmplifier.Source;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class MineShield extends WraqOffHandItem implements OnWithStandDamageEquip {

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
        List<Component> lines = new java.util.ArrayList<>();
        ComponentUtils.descriptionPassive(lines, Te.s("钢铁守护", getMainStyle()));
        lines.add(Te.s(" 受击后获得", ComponentUtils.AttributeDescription.defence("30"),
                EquipmentAmplifier.suffix(stack, Utils.defence, Source.PASSIVE, 1, false), "，持续5s。"));
        return lines;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfChapterI();
    }

    @Override
    public boolean isFoil(ItemStack p_41453_) {
        return true;
    }

    @Override
    public void onWithStandDamage(Player player, Mob mob, double damage) {
        fun.wraq.process.func.StableAttributesModifier.addEquipmentModifier(player, player.getOffhandItem(),
                fun.wraq.process.func.StableAttributesModifier.playerDefenceModifier,
                "mineShield", 30, Tick.get() + 100);
        BuffSystem.sendEffectLastTime(player, ModItems.ORE_RUNE.get().getDefaultInstance(), 100);
    }
}
