package fun.wraq.series.end.citadel;

import fun.wraq.series.gems.CastleGem;

import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.fast.Te;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.impl.inslot.InCuriosOrEquipSlotAttributesModify;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.system.buff.BuffSystem;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class CitadelArmor extends WraqArmor implements InCuriosOrEquipSlotAttributesModify, ForgeItem {

    public CitadelArmor(ArmorMaterial armorMaterial, Type type, Properties properties) {
        super(armorMaterial, type, properties);
        Utils.maxHealth.put(this, 1000d);
        Utils.defence.put(this, 75d);
        Utils.manaDefence.put(this, 75d);
        Utils.levelRequire.put(this, 215);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfEnd;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.solePassiveDescription(components, Te.s("影遁", getMainStyle()));
        components.add(Te.s(" 按住shift时", CustomStyle.styleOfStone, "为你提供:"));
        components.add(Te.s(" ", ComponentUtils.AttributeDescription.toughness(CastleGem.percent(stack, 0.3))));
        components.add(Te.s(" ", ComponentUtils.AttributeDescription.healAmplification(CastleGem.percent(stack, 0.25))));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfEnd();
    }

    @Override
    public List<Attribute> getAttributes(Player player, ItemStack stack) {
        if (!player.isShiftKeyDown()) {
            return List.of();
        }
        return List.of(
                new Attribute(Utils.toughness, CastleGem.armorBonus(stack, 0.3)),
                new Attribute(Utils.healingAmplification, CastleGem.armorBonus(stack, 0.25))
        );
    }

    @Override
    public void tick(Player player) {
        if (player.isShiftKeyDown()) {
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 10));
            if (player.tickCount % 10 == 0) {
                BuffSystem.sendEffectLastTime(player, "item/citadel_armor_enhancer", 20, 0, false);
            }
        }
        super.tick(player);
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        return List.of(
                new ItemStack(ModItems.COLLEGE_SENIOR_EQUIP_TICKET.get())
        );
    }
}
