package fun.wraq.blocks.blocks.brew;

import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.Utils;
import fun.wraq.process.system.potion.NewThrowablePotion;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record BrewPlan(Item input, Item output, Item catalyst, BrewingRecipe recipe, int requiredLevel) {
    public enum Mode {
        BREW("药水酿造"), MATERIAL("材料加工"), CONCENTRATE("浓缩"), EXTEND("稳定"), SPLASH("膨化");

        public final String title;
        Mode(String title) {
            this.title = title;
        }
    }

    private static final Map<Mode, List<BrewPlan>> PLANS = new EnumMap<>(Mode.class);

    static {
        for (Mode mode : Mode.values()) PLANS.put(mode, new ArrayList<>());
        if (BrewingRecipe.recipeList.isEmpty()) BrewingRecipe.setRecipeList();
        BrewingRecipe.setOutputNeedBrewingLevelMap();
        add(Mode.MATERIAL, ModItems.WATER_BOTTLE.get(), ModItems.PURIFIED_WATER.get(), ModItems.PURIFIER.get());
        // Identical ordering on both sides, independent of HashMap iteration order.
        Utils.BrewSoulMap.entrySet().stream().sorted(Comparator.comparing(e -> e.getKey().toString()))
                .forEach(e -> add(Mode.MATERIAL, e.getKey(), e.getValue(), ModItems.SOLIDIFIER.get()));
        for (BrewingRecipe recipe : BrewingRecipe.recipeList) {
            Item potion = recipe.output.getItem();
            PLANS.get(Mode.BREW).add(new BrewPlan(recipe.input.getItem(), potion, null, recipe,
                    BrewingRecipe.outputNeedBrewingLevelMap.getOrDefault(potion, 0)));
            variants(potion);
            Item splash = NewThrowablePotion.getSplashPotion(potion);
            if (valid(splash)) variants(splash);
        }
        for (Mode mode : Mode.values()) {
            if (mode == Mode.MATERIAL || mode == Mode.SPLASH) continue;
            for (BrewPlan plan : PLANS.get(mode)) {
                if (!(plan.output instanceof NewThrowablePotion)) {
                    add(Mode.SPLASH, plan.output, NewThrowablePotion.getSplashPotion(plan.output), ModItems.SPLASHER.get());
                }
            }
        }
        PLANS.replaceAll((mode, plans) -> List.copyOf(plans));
    }

    private static void variants(Item potion) {
        add(Mode.CONCENTRATE, potion, BrewingRecipe.getConPotionItem(potion), ModItems.CONCENTRATER.get());
        add(Mode.EXTEND, potion, BrewingRecipe.getLongPotionItem(potion), ModItems.STABILIZER.get());
    }

    private static boolean valid(Item item) {
        return item != null && item != Items.AIR;
    }

    private static void add(Mode mode, Item input, Item output, Item catalyst) {
        if (valid(output)) PLANS.get(mode).add(new BrewPlan(input, output, catalyst, null, mode == Mode.SPLASH ? 6 : 0));
    }

    public static List<BrewPlan> list(Mode mode) {
        return PLANS.get(mode);
    }

    // Only the base liquid / material scales with the number of outputs.
    public Map<Item, Integer> costs(int amount) {
        Map<Item, Integer> costs = new LinkedHashMap<>();
        costs.put(input, amount);
        if (recipe == null) costs.put(catalyst, 1);
        else {
            for (ItemStack stack : List.of(recipe.material1, recipe.material2)) {
                costs.merge(stack.getItem(), stack.getCount(), Integer::sum);
            }
        }
        return costs;
    }

    public static int count(Inventory inventory, Item item) {
        int count = 0;
        for (ItemStack stack : inventory.items) {
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }

    public boolean hasRoom(Inventory inventory, int amount) {
        ItemStack result = output.getDefaultInstance();
        int free = 0;
        int toConsume = amount;
        for (ItemStack stack : inventory.items) {
            if (stack.isEmpty()) free += result.getMaxStackSize();
            else if (ItemStack.isSameItemSameTags(stack, result)) free += stack.getMaxStackSize() - stack.getCount();
            else if (stack.is(input) && toConsume > 0) {
                // The base input is consumed even when the rank bonus saves both ingredients.
                if (stack.getCount() <= toConsume) free += result.getMaxStackSize();
                toConsume -= stack.getCount();
            }
            if (free >= amount) return true;
        }
        return false;
    }

    public boolean available(Inventory inventory, int amount) {
        return costs(amount).entrySet().stream().allMatch(e -> count(inventory, e.getKey()) >= e.getValue());
    }
}
