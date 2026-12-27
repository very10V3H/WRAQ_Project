package fun.wraq.blocks.blocks.forge;

import fun.wraq.common.registry.ModItems;
import fun.wraq.process.system.ore.PickaxeItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ForgeRecipe {
    public static Map<Item, List<ItemStack>> recipes = new HashMap<>();

    public static List<ItemStack> netherArmor(net.minecraft.world.item.ArmorItem.Type type) {
        Item material = switch (type) {
            case HELMET -> ModItems.WITHER_SKELETON_SOUL.get();
            case CHESTPLATE -> ModItems.NETHER_SKELETON_SOUL.get();
            case LEGGINGS -> ModItems.MAGMA_SOUL.get();
            case BOOTS -> ModItems.PIGLIN_SOUL.get();
        };
        return List.of(new ItemStack(ModItems.RUBY.get(), 30), new ItemStack(material, 30),
                new ItemStack(ModItems.GOLD_COIN.get(), 10));
    }

    public static void forgeDrawRecipeInit() {
        recipes.put(ModItems.MANA_SWORD.get(), List.of(
                new ItemStack(ModItems.RUBY.get(), 60),
                new ItemStack(ModItems.NETHER_QUARTZ.get(), 60),
                new ItemStack(ModItems.EVOKER_SOUL.get(), 30),
                new ItemStack(ModItems.GOLD_COIN.get(), 30)));
        recipes.put(ModItems.WITHER_BOOK.get(), List.of(
                new ItemStack(ModItems.NETHER_QUARTZ.get(), 60),
                new ItemStack(ModItems.WITHER_SKELETON_SOUL.get(), 60),
                new ItemStack(ModItems.HUSK_SOUL.get(), 30),
                new ItemStack(ModItems.GOLD_COIN.get(), 30)));
        recipes.put(ModItems.NETHER_POWER.get(), List.of(
                new ItemStack(ModItems.RUBY.get(), 44),
                new ItemStack(ModItems.NETHER_QUARTZ.get(), 44),
                new ItemStack(ModItems.WITHER_SKELETON_SOUL.get(), 44),
                new ItemStack(ModItems.NETHER_SKELETON_SOUL.get(), 44),
                new ItemStack(ModItems.MAGMA_SOUL.get(), 44),
                new ItemStack(ModItems.PIGLIN_SOUL.get(), 44)));
        recipes.put(ModItems.NETHER_BOW.get(), List.of(
                new ItemStack(ModItems.NETHER_QUARTZ.get(), 120),
                new ItemStack(ModItems.RUBY.get(), 120),
                new ItemStack(ModItems.GOLD_COIN.get(), 60)));
        recipes.put(ModItems.QUARTZ_SWORD.get(), List.of(
                new ItemStack(ModItems.NETHER_QUARTZ.get(), 120),
                new ItemStack(ModItems.RUBY.get(), 120),
                new ItemStack(ModItems.GOLD_COIN.get(), 60)));
        recipes.put(ModItems.QUARTZ_SABRE.get(), List.of(
                new ItemStack(ModItems.NETHER_QUARTZ.get(), 120),
                new ItemStack(ModItems.RUBY.get(), 120),
                new ItemStack(ModItems.GOLD_COIN.get(), 60)));

        recipes.put(ModItems.PLAIN_BOOTS.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.PLAIN_SOUL.get(), 20));
        }});

        recipes.put(ModItems.BLAZING_HEART.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.VOLCANO_SWORD_0.get(), 1));
            add(new ItemStack(ModItems.FADING_EMBER.get(), 8));
            add(new ItemStack(ModItems.GOLD_COIN.get(), 32));
        }});

        recipes.put(ModItems.PLAIN_SWORD_0.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.PLAIN_SOUL.get(), 20));
        }});

        recipes.put(ModItems.FOREST_CHEST.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.FOREST_SOUL.get(), 20));
        }});

        recipes.put(ModItems.FOREST_LEGGINGS.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.FOREST_SOUL.get(), 20));
        }});

        recipes.put(ModItems.FOREST_SWORD_0.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.FOREST_SOUL.get(), 20));
        }});

        recipes.put(ModItems.LIFE_SCEPTRE_X.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.FOREST_SOUL.get(), 20));
        }});

        recipes.put(ModItems.LAKE_HELMET.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.LAKE_SOUL.get(), 20));
        }});

        recipes.put(ModItems.LAKE_SWORD_0.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.LAKE_SOUL.get(), 20));
        }});

        recipes.put(ModItems.VOLCANO_HELMET.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.VOLCANO_SOUL.get(), 20));
            add(new ItemStack(ModItems.GOLD_COIN.get(), 3));
        }});

        recipes.put(ModItems.VOLCANO_SWORD_0.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.VOLCANO_SOUL.get(), 20));
            add(new ItemStack(ModItems.GOLD_COIN.get(), 3));
        }});

        recipes.put(ModItems.MINE_SWORD_0.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.MINE_SOUL.get(), 20));
            add(new ItemStack(ModItems.GOLD_COIN.get(), 5));
        }});

        recipes.put(ModItems.MINE_BOW_0.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.MINE_SOUL.get(), 20));
            add(new ItemStack(ModItems.GOLD_COIN.get(), 5));
        }});

        recipes.put(ModItems.MINE_SHIELD.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.MINE_SOUL.get(), 20));
            add(new ItemStack(ModItems.GOLD_COIN.get(), 5));
        }});

        recipes.put(ModItems.IRON_HELMET.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.MINE_SOUL.get(), 20));
            add(new ItemStack(ModItems.GOLD_COIN.get(), 5));
        }});

        recipes.put(ModItems.SNOW_HELMET.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.SNOW_RUNE.get(), 3));
            add(new ItemStack(ModItems.ICE_ELEMENT_PIECE_0.get(), 14));
            add(new ItemStack(Items.DIAMOND, 4));
        }});

        recipes.put(ModItems.SNOW_CHEST.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.SNOW_RUNE.get(), 3));
            add(new ItemStack(ModItems.ICE_ELEMENT_PIECE_0.get(), 14));
            add(new ItemStack(Items.DIAMOND, 4));
        }});

        recipes.put(ModItems.SNOW_LEGGINGS.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.SNOW_RUNE.get(), 3));
            add(new ItemStack(ModItems.ICE_ELEMENT_PIECE_0.get(), 14));
            add(new ItemStack(Items.DIAMOND, 4));
        }});

        recipes.put(ModItems.SNOW_BOOTS.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.SNOW_RUNE.get(), 3));
            add(new ItemStack(ModItems.ICE_ELEMENT_PIECE_0.get(), 14));
            add(new ItemStack(Items.DIAMOND, 4));
        }});

        recipes.put(ModItems.SNOW_SWORD_0.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.SNOW_RUNE.get(), 3));
            add(new ItemStack(ModItems.ICE_ELEMENT_PIECE_0.get(), 14));
            add(new ItemStack(Items.DIAMOND, 10));
        }});

        recipes.put(ModItems.SKY_BOW.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.SKY_RUNE.get(), 8));
            add(new ItemStack(ModItems.WIND_ELEMENT_PIECE_0.get(), 14));
            add(new ItemStack(Items.DIAMOND, 10));
        }});

        recipes.put(ModItems.SKY_SWORD.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.SKY_RUNE.get(), 8));
            add(new ItemStack(ModItems.WIND_ELEMENT_PIECE_0.get(), 14));
            add(new ItemStack(Items.DIAMOND, 10));
        }});

        recipes.put(ModItems.SAKURA_SWORD.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.SAKURA_PETAL.get(), 576));
            add(new ItemStack(ModItems.GOLD_COIN.get(), 192));
            add(new ItemStack(PickaxeItems.TINKER_GOLD.get(), 4));
            add(new ItemStack(ModItems.WORLD_SOUL_3.get(), 1));
        }});

        recipes.put(ModItems.SEA_SWORD_0.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.LAKE_SOUL.get(), 40));
            add(new ItemStack(ModItems.GOLD_COIN.get(), 20));
        }});

        recipes.put(ModItems.HUSK_SWORD_0.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.HUSK_SOUL.get(), 40));
            add(new ItemStack(ModItems.GOLD_COIN.get(), 20));
        }});

        recipes.put(ModItems.SAKURA_BOW.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.SAKURA_PETAL.get(), 576));
            add(new ItemStack(ModItems.GOLD_COIN.get(), 192));
            add(new ItemStack(PickaxeItems.TINKER_GOLD.get(), 4));
            add(new ItemStack(ModItems.WORLD_SOUL_3.get(), 1));
        }});

        recipes.put(ModItems.MINE_PANTS.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.WHEAT.get(), 64));
            add(new ItemStack(ModItems.GOLD_COIN.get(), 256));
            add(new ItemStack(ModItems.COMPLETE_GEM.get(), 12));
            add(new ItemStack(ModItems.REPUTATION_MEDAL.get(), 48));
            add(new ItemStack(PickaxeItems.TINKER_IRON.get(), 12));
            add(new ItemStack(PickaxeItems.TINKER_COPPER.get(), 12));
            add(new ItemStack(ModItems.WORLD_SOUL_3.get(), 1));
        }});

        recipes.put(ModItems.SEA_BOW.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.LAKE_SOUL.get(), 20));
            add(new ItemStack(ModItems.HUSK_SOUL.get(), 20));
            add(new ItemStack(ModItems.GOLD_COIN.get(), 20));
        }});

        recipes.put(ModItems.MOON_SHIELD.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.MOON_COMPLETE_GEM.get(), 6));
            add(new ItemStack(ModItems.GOLD_COIN.get(), 288));
            add(new ItemStack(ModItems.COMPLETE_GEM.get(), 12));
            add(new ItemStack(ModItems.REPUTATION_MEDAL.get(), 48));
            add(new ItemStack(PickaxeItems.TINKER_IRON.get(), 12));
            add(new ItemStack(PickaxeItems.TINKER_COPPER.get(), 12));
            add(new ItemStack(ModItems.WORLD_SOUL_3.get(), 4));
        }});

        recipes.put(ModItems.MOON_KNIFE.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.MANA_KNIFE.get(), 1));
            add(new ItemStack(ModItems.MOON_COMPLETE_GEM.get(), 6));
            add(new ItemStack(ModItems.GOLD_COIN.get(), 288));
            add(new ItemStack(ModItems.COMPLETE_GEM.get(), 12));
            add(new ItemStack(ModItems.REPUTATION_MEDAL.get(), 48));
            add(new ItemStack(PickaxeItems.TINKER_IRON.get(), 12));
            add(new ItemStack(PickaxeItems.TINKER_COPPER.get(), 12));
            add(new ItemStack(ModItems.WORLD_SOUL_3.get(), 4));
        }});

        recipes.put(ModItems.MOON_BOOK.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.EARTH_BOOK.get(), 1));
            add(new ItemStack(ModItems.MOON_COMPLETE_GEM.get(), 6));
            add(new ItemStack(ModItems.GOLD_COIN.get(), 288));
            add(new ItemStack(ModItems.COMPLETE_GEM.get(), 12));
            add(new ItemStack(ModItems.REPUTATION_MEDAL.get(), 48));
            add(new ItemStack(PickaxeItems.TINKER_IRON.get(), 12));
            add(new ItemStack(PickaxeItems.TINKER_COPPER.get(), 12));
            add(new ItemStack(ModItems.WORLD_SOUL_3.get(), 4));
        }});

        recipes.put(ModItems.MOON_BELT.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.MOON_COMPLETE_GEM.get(), 12));
            add(new ItemStack(ModItems.GOLD_COIN.get(), 384));
            add(new ItemStack(ModItems.COMPLETE_GEM.get(), 20));
            add(new ItemStack(ModItems.REPUTATION_MEDAL.get(), 80));
            add(new ItemStack(PickaxeItems.TINKER_IRON.get(), 16));
            add(new ItemStack(PickaxeItems.TINKER_COPPER.get(), 16));
            add(new ItemStack(ModItems.WORLD_SOUL_3.get(), 8));
        }});

        recipes.put(ModItems.STAR_BOTTLE.get(), new ArrayList<>() {{
            add(new ItemStack(ModItems.STAR_STAR.get(), 24));
            add(new ItemStack(ModItems.GOLD_COIN.get(), 384));
            add(new ItemStack(ModItems.COMPLETE_GEM.get(), 16));
            add(new ItemStack(ModItems.REPUTATION_MEDAL.get(), 64));
            add(new ItemStack(PickaxeItems.TINKER_GOLD.get(), 12));
            add(new ItemStack(ModItems.WORLD_SOUL_3.get(), 3));
        }});
    }
}
