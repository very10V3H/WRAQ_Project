package fun.wraq.blocks.blocks.brew;

import fun.wraq.events.core.InventoryCheck;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BrewingNote extends Item {

    public static String brewingLevel = "BrewingLevel";

    public static class ExpName {
        public static String volcano = "VolcanoBrewingExp";
        public static String forest = "ForestBrewingExp";
        public static String snow = "SnowBrewingExp";
        public static String evoker = "EvokerBrewingExp";
        public static String plain = "PlainBrewingExp";
        public static String lake = "LakeBrewingExp";
        public static String nether = "NetherBrewingExp";
        public static String sky = "SkyBrewingExp";
        public static String pear1 = "pear1BrewingExp";
        public static String pear2 = "pear2BrewingExp";
        public static String pear3 = "pear3BrewingExp";
        public static String pear4 = "pear4BrewingExp";
        public static String pear5 = "pear5BrewingExp";
        public static String pear6 = "pear6BrewingExp";
        public static String boss2Piece = "boss2PieceBrewingExp";
    }

    private static Map<Item, String> createTypeMap() {
        Map<Item, String> typeMap = new LinkedHashMap<>();
        typeMap.put(ModItems.VOLCANO_SOLIDIFIED_SOUL.get(), ExpName.volcano);
        typeMap.put(ModItems.FOREST_SOLIDIFIED_SOUL.get(), ExpName.forest);
        typeMap.put(ModItems.SNOW_SOLIDIFIED_SOUL.get(), ExpName.snow);
        typeMap.put(ModItems.EVOKER_SOLIDIFIED_SOUL.get(), ExpName.evoker);
        typeMap.put(ModItems.PLAIN_SOLIDIFIED_SOUL.get(), ExpName.plain);
        typeMap.put(ModItems.LAKE_SOLIDIFIED_SOUL.get(), ExpName.lake);
        typeMap.put(ModItems.NETHER_SOLIDIFIED_SOUL.get(), ExpName.nether);
        typeMap.put(ModItems.SKY_SOLIDIFIED_SOUL.get(), ExpName.sky);
        typeMap.put(ModItems.PEARL_1.get(), ExpName.pear1);
        typeMap.put(ModItems.PEARL_2.get(), ExpName.pear2);
        typeMap.put(ModItems.PEARL_3.get(), ExpName.pear3);
        typeMap.put(ModItems.PEARL_4.get(), ExpName.pear4);
        typeMap.put(ModItems.PEARL_5.get(), ExpName.pear5);
        typeMap.put(ModItems.PEARL_6.get(), ExpName.pear6);
        typeMap.put(ModItems.Boss2Piece.get(), ExpName.boss2Piece);
        return typeMap;
    }

    public static final String DATA = "BrewingExperience";
    public static final int[] REQUIRED_TYPES = {0, 4, 5, 5, 6, 8, 8};
    public static final int[] REQUIRED_EXP = {0, 50, 100, 200, 400, 801, 1501};

    public static int rank(CompoundTag data) {
        for (int rank = 6; rank > 0; --rank) {
            int types = 0;
            for (String key : Keys.ALL.subList(0, 8)) {
                if (data.getInt(key) >= REQUIRED_EXP[rank]) types++;
            }
            if (types >= REQUIRED_TYPES[rank]) return rank;
        }
        return 0;
    }

    // Keep the eight basic materials first. The remaining entries only track advanced experience.
    public static class Keys {
        private static final Map<Item, String> typeMap = createTypeMap();
        public static final List<String> ALL = List.copyOf(typeMap.values());
        public static final List<Item> ITEMS = List.copyOf(typeMap.keySet());
    }

    public static int level(Player player) {
        return Math.max(0, Math.min(6, player.getPersistentData().getInt(brewingLevel)));
    }

    private static void save(Player player, CompoundTag data) {
        player.getPersistentData().put(DATA, data);
        player.getPersistentData().putInt(brewingLevel, Math.max(level(player), rank(data)));
    }

    public static void importNotes(Player player) {
        CompoundTag data = player.getPersistentData().getCompound(DATA);
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.is(ModItems.BREWING_NOTE.get())) continue;
            CompoundTag old = stack.getTagElement(Utils.MOD_ID);
            if (old == null) continue;
            String owner = old.getString(InventoryCheck.owner);
            if (!owner.isEmpty() && !player.getName().getString().equalsIgnoreCase(owner)) continue;
            if (owner.isEmpty()) InventoryCheck.addOwnerTagToItemStack(player, stack);
            for (String key : Keys.ALL) {
                data.putInt(key, Math.max(data.getInt(key), old.getInt(key)));
            }
        }
        save(player, data);
    }

    public static void award(Player player, BrewingRecipe recipe, int amount) {
        CompoundTag data = player.getPersistentData().getCompound(DATA);
        for (ItemStack material : List.of(recipe.material1, recipe.material2)) {
            String key = Keys.typeMap.get(material.getItem());
            if (key != null) data.putInt(key, data.getInt(key) + amount);
        }
        save(player, data);
    }

    public BrewingNote(Properties p_41383_) {
        super(p_41383_);
    }

    @Override
    public void appendHoverText(ItemStack itemStack, @Nullable Level level, List<Component> components, TooltipFlag flag) {
        components.add(Component.literal("·材料-酿造").withStyle(CustomStyle.styleOfBrew));
        components.add(Component.literal("旧版酿造笔记 · 酿造已无需携带"));
        components.add(Component.literal("携带笔记打开酿造台，或右键使用，导入旧经验。"));
        super.appendHoverText(itemStack, level, components, flag);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand interactionHand) {
        if (!level.isClientSide && interactionHand.equals(InteractionHand.MAIN_HAND)) {
            importNotes(player);
            player.displayClientMessage(Component.literal("当前等阶 ").append(Utils.BrewingLevelName[level(player)]), true);
        }
        return super.use(level, player, interactionHand);
    }
}
