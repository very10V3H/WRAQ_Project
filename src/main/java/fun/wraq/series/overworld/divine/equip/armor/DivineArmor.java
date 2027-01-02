package fun.wraq.series.overworld.divine.equip.armor;

import fun.wraq.series.gems.CastleGem;

import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.system.ore.PickaxeItems;
import fun.wraq.series.overworld.divine.DivineIslandItems;
import fun.wraq.series.overworld.divine.equip.weapon.DivineWeaponCommon;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class DivineArmor extends WraqArmor implements DivineArmorCommon {

    private final double maxRate;
    private final int maxCount;
    private final int tier;
    public DivineArmor(ArmorMaterial armorMaterial, Type type, Properties properties, int tier) {
        super(armorMaterial, type, properties);
        this.tier = tier;
        this.maxRate = new double[]{0.3, 0.5, 0.8}[tier];
        this.maxCount = new int[]{3000, 5000, 8000}[tier];
        if (type.equals(Type.HELMET)) {
            Utils.percentHealthRecover.put(this, new double[]{0.01, 0.015, 0.015}[tier]);
        }
        if (type.equals(Type.CHESTPLATE)) {
            Utils.percentDefenceEnhance.put(this, new double[]{0.15, 0.25, 0.25}[tier]);
            Utils.percentManaDefenceEnhance.put(this, new double[]{0.15, 0.25, 0.25}[tier]);
        }
        if (type.equals(Type.LEGGINGS)) {
            Utils.percentMaxHealthEnhance.put(this, new double[]{0.15, 0.25, 0.25}[tier]);
        }
        if (type.equals(Type.BOOTS)) {
            Utils.movementSpeedCommon.put(this, new double[]{0.2, 0.3, 0.3}[tier]);
        }
        Utils.levelRequire.put(this, 230);
    }

    @Override
    public Style getMainStyle() {
        return DivineArmorCommon.style;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        return DivineArmorCommon.getDescription(stack, CastleGem.armorBonus(stack, maxRate), maxCount);
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfDivine();
    }

    @Override
    public int getType(Player player) {
        switch (this.getType()) {
            case CHESTPLATE -> {
                return 4;
            }
            case HELMET -> {
                return 1;
            }
            case LEGGINGS -> {
                return 2;
            }
            case BOOTS -> {
                return 3;
            }
        }
        return 1;
    }

    @Override
    public double getEnhanceRate(Player player) {
        ItemStack stack = null;
        // AI-Generated, 2026-11-29: 八槽装备（含新增 3 槽）参与圣光倍率统计
        for (ItemStack armorStack : PlayerAttributes.getEquipBagSlotItems(player)) {
            if (armorStack.getItem() instanceof WraqArmor && armorStack.getItem().equals(this)) {
                stack = armorStack;
            }
        }
        if (stack == null) {
            return 0;
        }
        return DivineArmorCommon.getCommonEnhanceRate(stack, CastleGem.armorBonus(stack, maxRate), maxCount);
    }

    @Override
    public void onKill(Player player, Mob mob) {
        // AI-Generated, 2026-11-29: 八槽装备（含新增 3 槽）参与圣光恩赐层数累计
        PlayerAttributes.getEquipBagSlotItems(player).forEach(stack -> {
            if (stack.getItem() instanceof WraqArmor && stack.getItem() instanceof DivineArmor) {
                DivineWeaponCommon.addDivineCount(stack);
            }
        });
        DivineWeaponCommon.onKillMob(player, mob);
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        if (tier == 0) {
            return List.of(
                    new ItemStack(DivineIslandItems.DIVINE_RUNE_ARMOR.get(), 96),
                    new ItemStack(ModItems.COMPLETE_GEM.get(), 48),
                    new ItemStack(ModItems.REPUTATION_MEDAL.get(), 160),
                    new ItemStack(PickaxeItems.TINKER_DIAMOND.get(), 20),
                    new ItemStack(ModItems.WORLD_SOUL_3.get(), 12)
            );
        } else {
            Item tier0Equip = DivineIslandItems.DIVINE_HELMET_0.get();
            switch (this.getType()) {
                case HELMET -> {
                    tier0Equip = DivineIslandItems.DIVINE_HELMET_0.get();
                }
                case CHESTPLATE -> {
                    tier0Equip = DivineIslandItems.DIVINE_CHEST_0.get();
                }
                case LEGGINGS -> {
                    tier0Equip = DivineIslandItems.DIVINE_LEGGINGS_0.get();
                }
                case BOOTS -> {
                    tier0Equip = DivineIslandItems.DIVINE_BOOTS_0.get();
                }
            }
            return List.of(
                    new ItemStack(tier0Equip, 1),
                    new ItemStack(DivineIslandItems.DIVINE_BALANCE_STAR.get(), 64),
                    new ItemStack(DivineIslandItems.DIVINE_RUNE_ARMOR.get(), 192),
                    new ItemStack(ModItems.RAINBOW_CRYSTAL.get(), 8),
                    new ItemStack(ModItems.REPUTATION_MEDAL.get(), 192),
                    new ItemStack(PickaxeItems.TINKER_DIAMOND.get(), 32)
            );
        }
    }
}
