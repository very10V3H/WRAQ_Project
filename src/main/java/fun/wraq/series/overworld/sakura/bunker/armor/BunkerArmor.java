package fun.wraq.series.overworld.sakura.bunker.armor;

import fun.wraq.blocks.entity.Decomposable;
import fun.wraq.common.Compute;
import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.fast.Te;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.system.cold.ColdSystem;
import fun.wraq.process.system.element.Element;
import fun.wraq.process.system.equipbag.EquipBagStorage;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.comsumable.active.HeatDevice;
import fun.wraq.series.crystal.CrystalItems;
import fun.wraq.series.instance.series.harbinger.HarbingerItems;
import fun.wraq.series.overworld.sakura.bunker.BunkerItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class BunkerArmor extends WraqArmor implements Decomposable, ForgeItem {

    public final int tier;
    public final int heatTier;
    public BunkerArmor(ArmorMaterial armorMaterial, Type type, Properties properties, int tier, int heatTier) {
        super(armorMaterial, type, properties);
        this.tier = tier;
        this.heatTier = heatTier;
        if (type.equals(Type.HELMET)) {
            Utils.percentHealthRecover.put(this, new double[]{0.012, 0.018, 0.025}[tier]);
            Utils.healthRecover.put(this, new double[]{140, 220, 300}[tier]);
            Utils.defence.put(this, new double[]{60, 80, 100}[tier]);
            Utils.manaDefence.put(this, new double[]{30, 40, 55}[tier]);
        }
        if (type.equals(Type.CHESTPLATE)) {
            Utils.defence.put(this, new double[]{100, 150, 200}[tier]);
            Utils.manaDefence.put(this, new double[]{50, 80, 110}[tier]);
            Utils.maxHealth.put(this, new double[]{21000, 30000, 40000}[tier]);
        }
        if (type.equals(Type.LEGGINGS)) {
            Utils.maxHealth.put(this, new double[]{42000, 65000, 80000}[tier]);
            Utils.defence.put(this, new double[]{60, 80, 100}[tier]);
            Utils.manaDefence.put(this, new double[]{30, 45, 60}[tier]);
        }
        if (type.equals(Type.BOOTS)) {
            Utils.movementSpeedCommon.put(this, 0.16);
            Utils.maxHealth.put(this, new double[]{21000, 30000, 40000}[tier]);
        }
        Element.fireElementValue.put(this, new double[]{0.25, 0.35, 0.5}[tier]);
        Utils.levelRequire.put(this, 225);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.BUNKER_STYLE;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionPassive(components, Te.s("聚变能量", getMainStyle()));
        components.add(Te.s(" 产热 + ", heatTier, getMainStyle()));
        ComponentUtils.descriptionPassive(components, Te.s("枯竭", getMainStyle()));
        components.add(Te.s(" 在极寒地区死亡，此装备将会消失.", ChatFormatting.RED));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfBunker();
    }

    public static void onPlayerDead(Player player) {
        if (ColdSystem.getPlayerColdLevel(player) > 1) {
            List<ItemStack> list = new ArrayList<>();
            MutableComponent mutableComponent = Component.literal("");
            // AI-Generated, 2026-11-29: 八槽装备（含新增 3 槽）参与枯竭判定
            for (ItemStack stack : PlayerAttributes.getEquipBagSlotItems(player)) {
                if (stack.getItem() instanceof WraqArmor && stack.getItem() instanceof BunkerArmor) {
                    list.add(stack);
                    mutableComponent.append(Te.s(stack));
                    if (!HeatDevice.isInEffect(player)) {
                        stack.shrink(1);
                    }
                }
            }
            // AI-Generated, 2026-11-29: 新增 3 槽不在玩家库存中，需主动保存数量变化
            if (!player.level().isClientSide) {
                EquipBagStorage.save(player, EquipBagStorage.getContainer(player));
            }
            if (!list.isEmpty()) {
                if (!HeatDevice.isInEffect(player)) {
                    Compute.sendFormatMSG(player, Te.s("枯竭", CustomStyle.BUNKER_STYLE),
                            Te.s("在极寒地区死亡，你失去了", mutableComponent));
                } else {
                    Compute.sendFormatMSG(player, Te.s("枯竭", CustomStyle.BUNKER_STYLE),
                            Te.s("产热装置防止了热能装备的枯竭."));
                }
            }
        }
    }

    @Override
    public ItemStack getProduct() {
        if (tier == 0) {
            return new ItemStack(BunkerItems.BUNKER_ARMOR_PIECE.get());
        } else if (tier == 1) {
            return new ItemStack(BunkerItems.BUNKER_ARMOR_PIECE.get(), 4);
        }
        return null;
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        if (tier < 2) {
            return List.of();
        }
        return List.of(
                new ItemStack(BunkerItems.BUNKER_ARMOR_PIECE.get(), 16),
                new ItemStack(CrystalItems.RED_CRYSTAL_C.get()),
                new ItemStack(CrystalItems.YELLOW_CRYSTAL_C.get()),
                new ItemStack(BunkerItems.BUNKER_BOSS_SOUL.get(), 16),
                new ItemStack(HarbingerItems.RAW_IRON_NUGGET.get(), 256),
                new ItemStack(HarbingerItems.RAW_IRON_INGOT.get(), 64)
        );
    }
}
