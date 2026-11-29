package fun.wraq.process.system.cold;

import fun.wraq.common.Compute;
import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.fast.Name;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.registry.ModItems;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.func.effect.SpecialEffectOnPlayer;
import fun.wraq.process.func.item.InventoryOperation;
import fun.wraq.process.system.buff.BuffSystem;
import fun.wraq.render.hud.ColdData;
import fun.wraq.render.mobEffects.ModEffects;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.comsumable.active.HeatInjection;
import fun.wraq.series.overworld.sakura.bunker.armor.BunkerArmor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec2;
import oshi.util.tuples.Pair;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ColdSystem {

    public static List<Pair<Vec2, Vec2>> cold_0_zone = new ArrayList<>() {{
        add(new Pair<>(new Vec2(428, -1724), new Vec2(2840, 1436)));
    }};

    public static List<Pair<Vec2, Vec2>> cold_2_zone = new ArrayList<>() {{
        add(new Pair<>(new Vec2(1991, -3416), new Vec2(2358, -3126)));
    }};

    public static List<Pair<Vec2, Vec2>> cold_3_zone = new ArrayList<>() {{
        add(new Pair<>(new Vec2(2372, -3921), new Vec2(2888, -3393)));
    }};

    public static List<Pair<Vec2, Vec2>> cold_4_zone = new ArrayList<>() {{
        add(new Pair<>(new Vec2(2454, -4225), new Vec2(2838, -3923)));
    }};

    public static List<Pair<Vec2, Vec2>> cold_5_zone = new ArrayList<>() {{
        add(new Pair<>(new Vec2(1972, -4400), new Vec2(2312, -3979)));
    }};

    public static boolean isIn(Player player, List<Pair<Vec2, Vec2>> zone) {
        return zone.stream().anyMatch(pair -> {
            return player.getX() > pair.getA().x && player.getZ() > pair.getA().y
                    && player.getX() < pair.getB().x && player.getZ() < pair.getB().y;
        });
    }

    public static int getPlayerColdLevel(Player player) {
        if (isIn(player, cold_0_zone)) {
            return 0;
        }
        if (isIn(player, cold_5_zone)) {
            return 5;
        } else if (isIn(player, cold_4_zone)) {
            return 4;
        } else if (isIn(player, cold_3_zone)) {
            return 3;
        } else if (isIn(player, cold_2_zone)) {
            return 2;
        } else if ((player.level().getBiome(player.getOnPos()).get().getBaseTemperature() <= 0.1)) {
            return 1;
        }
        return 0;
    }

    public static Map<String, Integer> playerLastColdLevelMap = new HashMap<>();

    public static int getPlayerHeatTier(Player player) {
        int tier = 0;
        // AI-Generated, 2026-11-29: 八槽装备（含新增 3 槽）参与产热统计
        for (ItemStack armor : PlayerAttributes.getEquipBagSlotItems(player)) {
            if (armor.getItem() instanceof WraqArmor && armor.getItem() instanceof BunkerArmor bunkerArmor) {
                tier += bunkerArmor.heatTier + 1;
            }
        }
        if (player.getEffect(ModEffects.WARM.get()) != null) {
            ++tier;
        }
        return Math.max(HeatInjection.getTier(player), tier);
    }

    public static Map<String, Integer> player100ColdValueLastTickMap = new HashMap<>();

    public static void handleTick(Player player) {
        if (!player.isCreative()) {
            int coldLevel = getPlayerColdLevel(player);
            int heatTier = getPlayerHeatTier(player);
            player.setTicksFrozen((int) Math.min(139, 139 * ColdData.getPlayerCurrentColdValue(player) / 100));
            if (ColdData.getPlayerCurrentColdValue(player) == 100) {
                player.setTicksFrozen(200);
            }
            if (player.tickCount % 10 == 0) {
                ColdData.updatePlayerColdNumStatus(player);
            }
            if (player.tickCount % 20 == 0) {
                if (playerLastColdLevelMap.getOrDefault(Name.get(player), 0) < coldLevel) {
                    Compute.sendFormatMSG(player, Te.s("寒冷", CustomStyle.styleOfIce),
                            Te.s("你进入了", coldLevel + "阶", CustomStyle.styleOfIce, "寒冷地带."));
                    if (heatTier < coldLevel) {
                        Compute.sendFormatMSG(player, Te.s("寒冷", CustomStyle.styleOfIce),
                                Te.s("你目前无法抵御这一阶的严寒，将持续失去体温."));
                    }
                }
                playerLastColdLevelMap.put(Name.get(player), coldLevel);
                if (heatTier > 0) {
                    BuffSystem.sendEffectLastTime(player, "item/bunker_curio", heatTier, true);
                } else {
                    BuffSystem.removeEffectLastTime(player, "item/bunker_curio");
                }
                if (coldLevel > 0) {
                    BuffSystem.sendDebuffTime(player, "hud/cold", 8888, coldLevel, true);
                    if (heatTier < coldLevel) {
                        if (player.isInWater()) {
                            ColdData.addPlayerColdValue(player, 5);
                        } else {
                            ColdData.addPlayerColdValue(player, 1);
                        }
                        if (player.getEffect(ModEffects.WARM.get()) == null
                                && InventoryOperation
                                .checkItemRemoveIfHas(player, List.of(new ItemStack(ModItems.MAGMA_SOUL.get())))) {
                                player.addEffect(new MobEffectInstance(ModEffects.WARM.get(), Tick.min(3)));
                        }
                    } else {
                        ColdData.addPlayerColdValue(player, -1);
                    }
                } else {
                    BuffSystem.removeDebuffTime(player, "hud/cold");
                    ColdData.addPlayerColdValue(player, -1);
                }
            }
            double currentColdValue = ColdData.getPlayerCurrentColdValue(player);
            if (currentColdValue >= 50) {
                if (player.tickCount % 20 == 0) {
                    SpecialEffectOnPlayer.addHealingReduction(player, "coldEffect", Tick.s(2));
                    if (currentColdValue >= 75) {
                        Damage.decreasePlayerHealth(player,
                                player.getMaxHealth() * (currentColdValue == 100 ? 0.5 : 0.1),
                                Te.s("因", "失温", CustomStyle.styleOfIce, "而死."));
                    }
                }
            }
            if (currentColdValue == 100) {
                player100ColdValueLastTickMap.compute(Name.get(player), (k, v) -> v == null ? 1 : v + 1);
                if (player100ColdValueLastTickMap.get(Name.get(player)) >= Tick.s(10)) {
                    Damage.decreasePlayerHealth(player, player.getMaxHealth() * 10,
                            Te.s("因", "失温", CustomStyle.styleOfIce, "而死."));
                    player100ColdValueLastTickMap.remove(Name.get(player));
                }
            } else {
                player100ColdValueLastTickMap.remove(Name.get(player));
            }
        }
    }

    public static double getMovementSpeedAndDamageEffectRate(Player player) {
        double currentColdValue = ColdData.getPlayerCurrentColdValue(player);
        if (currentColdValue >= 50) {
            return -0.75;
        } else if (currentColdValue >= 25) {
            return -0.5;
        }
        return 0;
    }

    public static boolean hasBonfireNearBy(Player player) {
        int x = player.getBlockX() - 5, y = player.getBlockY() - 5, z = player.getBlockZ() - 5;
        Level level = player.level();
        for (int i = 0; i < 10; i++) {
            for (int j = 0; j < 10; j++) {
                for (int k = 0; k < 10; k++) {
                    BlockState blockState = level.getBlockState(new BlockPos(x + i, y + j, z + k));
                    if (blockState.is(Blocks.CAMPFIRE) || blockState.is(Blocks.SOUL_CAMPFIRE)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
