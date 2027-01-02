package fun.wraq.series.overworld.chapter2.manaArmor.LifeMana;

import fun.wraq.series.gems.CastleGem;

import fun.wraq.series.gems.EquipmentAmplifier;
import fun.wraq.series.gems.EquipmentAmplifier.Source;
import fun.wraq.common.Compute;
import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.registry.ModArmorMaterials;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.system.forge.ForgeEquipUtils;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class LifeManaArmor extends WraqArmor implements ForgeItem {

    public LifeManaArmor(ModArmorMaterials material, Type type, Properties properties) {
        super(material, type, properties);
        if (type.equals(Type.CHESTPLATE)) {
            Utils.defence.put(this, 25d);
            Utils.manaDefence.put(this, 25d);
            Utils.maxHealth.put(this, 400d);
        }
        if (type.equals(Type.LEGGINGS)) {
            Utils.defence.put(this, 15d);
            Utils.manaDefence.put(this, 15d);
            Utils.maxHealth.put(this, 600d);
        }
        if (type.equals(Type.BOOTS)) {
            Utils.healthRecover.put(this, 10d);
            Utils.movementSpeedCommon.put(this, 0.1d);
        }
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfLife;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        if (type.equals(Type.CHESTPLATE)) {
            ComponentUtils.descriptionPassive(components,
                    Component.literal("生机庇护").withStyle(CustomStyle.styleOfLife));
            components.add(Component.literal(" 生命值低于50%时，获得").withStyle(ChatFormatting.WHITE)
                    .append(ComponentUtils.AttributeDescription.defence("20")).append(EquipmentAmplifier.suffix(stack, Utils.defence, Source.PASSIVE, 20, false))
                    .append(Component.literal("和").withStyle(ChatFormatting.WHITE))
                    .append(ComponentUtils.AttributeDescription.manaDefence("20")).append(EquipmentAmplifier.suffix(stack, Utils.manaDefence, Source.PASSIVE, 20, false)));
        }
        if (type.equals(Type.LEGGINGS)) {
            ComponentUtils.descriptionPassive(components,
                    Component.literal("生机复苏").withStyle(CustomStyle.styleOfLife));
            components.add(Component.literal(" 每秒回复").withStyle(ChatFormatting.WHITE)
                    .append(ComponentUtils.AttributeDescription.lossHealth(CastleGem.percent(stack, 0.008))));
        }
        if (type.equals(Type.BOOTS)) {
            ComponentUtils.descriptionPassive(components,
                    Component.literal("生机疾行").withStyle(CustomStyle.styleOfLife));
            components.add(Component.literal(" 每损失1%生命值提供")
                    .withStyle(ChatFormatting.WHITE)
                    .append(ComponentUtils.AttributeDescription.movementSpeed(CastleGem.percent(stack, 0.015))));
        }
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfChapterII();
    }

    @Override
    public void tick(Player player) {
        if (type.equals(Type.LEGGINGS) && player.tickCount % 20 == 0
                && player.getHealth() < player.getMaxHealth()) {
            Compute.playerHeal(player, (player.getMaxHealth() - player.getHealth()) * CastleGem.armorBonus(player.getItemBySlot(EquipmentSlot.LEGS), 0.008));
        }
        super.tick(player);
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        return switch (type) {
            case CHESTPLATE -> List.of(
                    new ItemStack(ModItems.FOREST_CHEST.get()),
                    new ItemStack(ModItems.EVOKER_SOUL.get(), 10),
                    new ItemStack(ModItems.GOLD_COIN.get(), 5));
            case LEGGINGS -> List.of(
                    new ItemStack(ModItems.FOREST_LEGGINGS.get()),
                    new ItemStack(ModItems.EVOKER_SOUL.get(), 10),
                    new ItemStack(ModItems.GOLD_COIN.get(), 5));
            case BOOTS -> List.of(
                    new ItemStack(ModItems.PLAIN_BOOTS.get()),
                    new ItemStack(ModItems.EVOKER_SOUL.get(), 10),
                    new ItemStack(ModItems.GOLD_COIN.get(), 5));
            default -> List.of();
        };
    }

    @Override
    public List<Zone> forgeZones() {
        return List.of(ForgeEquipUtils.ALCHEMIST);
    }

    public static double getLowHealthDefence(Player player) {
        if (!(player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof LifeManaArmor)) {
            return 0;
        }
        return player.getHealth() / player.getMaxHealth() < 0.5
                ? EquipmentAmplifier.passive(player, player.getItemBySlot(EquipmentSlot.CHEST), Utils.defence, 20) : 0;
    }

    public static double getLowHealthManaDefence(Player player) {
        if (!(player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof LifeManaArmor)) {
            return 0;
        }
        return player.getHealth() / player.getMaxHealth() < 0.5
                ? EquipmentAmplifier.passive(player, player.getItemBySlot(EquipmentSlot.CHEST), Utils.manaDefence, 20) : 0;
    }

    public static double getMissingHealthMovementSpeed(Player player) {
        if (!(player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof LifeManaArmor)) {
            return 0;
        }
        return (1 - Math.min(1, player.getHealth() / player.getMaxHealth())) * CastleGem.armorBonus(player.getItemBySlot(EquipmentSlot.FEET), 1.5);
    }
}
