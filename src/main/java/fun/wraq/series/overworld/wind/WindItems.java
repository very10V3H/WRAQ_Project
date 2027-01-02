package fun.wraq.series.overworld.wind;

import fun.wraq.series.moontain.equip.weapon.*;
import fun.wraq.series.instance.series.moon.Equip.MoonSword;
import fun.wraq.series.instance.series.moon.Equip.MoonBow;

import fun.wraq.common.registry.ModArmorMaterials;
import fun.wraq.series.instance.series.castle.CastleBow;
import fun.wraq.series.instance.series.castle.CastleSceptre;
import fun.wraq.series.instance.series.castle.CastleSword;
import fun.wraq.series.instance.series.ice.IceBook;
import fun.wraq.series.overworld.castle.BeaconBow;
import fun.wraq.series.overworld.castle.BlazeSword;
import fun.wraq.series.overworld.castle.TreeSceptre;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.WraqItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class WindItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, Utils.MOD_ID);

    public static final RegistryObject<Item> WIND_SOUL = ITEMS.register("kazesoul",
            () -> new WraqItem(new Item.Properties().rarity(CustomStyle.Wind)));
    public static final RegistryObject<Item> WIND_RUNE = ITEMS.register("kazerune",
            () -> new WraqItem(new Item.Properties().rarity(CustomStyle.KazeBold)));

    public static final RegistryObject<Item> WIND_CRYSTAL_0 = ITEMS.register("wind_crystal_0",
            () -> new WraqItem(new Item.Properties().rarity(CustomStyle.WindBold)));
    public static final RegistryObject<Item> WIND_CRYSTAL_1 = ITEMS.register("wind_crystal_1",
            () -> new WraqItem(new Item.Properties().rarity(CustomStyle.WindBold)));
    public static final RegistryObject<Item> WIND_CRYSTAL_2 = ITEMS.register("wind_crystal_2",
            () -> new WraqItem(new Item.Properties().rarity(CustomStyle.WindBold)));

    public static final RegistryObject<Item> WIND_BOOTS_0 = ITEMS.register("wind_boots_0",
            () -> new WindBoots(ModArmorMaterials.ArmorKaze, ArmorItem.Type.BOOTS, 0));
    public static final RegistryObject<Item> WIND_BOOTS_1 = ITEMS.register("wind_boots_1",
            () -> new WindBoots(ModArmorMaterials.ArmorKaze, ArmorItem.Type.BOOTS, 1));
    public static final RegistryObject<Item> WIND_BOOTS_2 = ITEMS.register("wind_boots_2",
            () -> new WindBoots(ModArmorMaterials.ArmorKaze, ArmorItem.Type.BOOTS, 2));
    public static final RegistryObject<Item> WIND_BOOTS_3 = ITEMS.register("wind_boots_3",
            () -> new WindBoots(ModArmorMaterials.ArmorKaze, ArmorItem.Type.BOOTS, 3));

    public static final RegistryObject<Item> ICE_BOOK = ITEMS.register("ice_book",
            () -> new IceBook(new Item.Properties().rarity(CustomStyle.IceItalic)));

    public static final RegistryObject<Item> WIND_SWORD_0 = ITEMS.register("wind_sword_0",
            () -> new WindSword(new Item.Properties().rarity(CustomStyle.KazeItalic), 0));
    public static final RegistryObject<Item> WIND_SWORD_1 = ITEMS.register("wind_sword_1",
            () -> new WindSword(new Item.Properties().rarity(CustomStyle.KazeItalic), 1));
    public static final RegistryObject<Item> WIND_SWORD_2 = ITEMS.register("wind_sword_2",
            () -> new WindSword(new Item.Properties().rarity(CustomStyle.KazeItalic), 2));
    public static final RegistryObject<Item> WIND_SWORD_3 = ITEMS.register("wind_sword_3",
            () -> new WindSword(new Item.Properties().rarity(CustomStyle.KazeItalic), 3));

    public static final RegistryObject<Item> CASTLE_SWORD = ITEMS.register("castle_sword",
            () -> new CastleSword(new Item.Properties().stacksTo(1).rarity(CustomStyle.CastleItalic), 0));
    public static final RegistryObject<Item> CASTLE_SOUL_SWORD = ITEMS.register("castle_soul_sword",
            () -> new CastleSword(new Item.Properties().stacksTo(1).rarity(CustomStyle.CastleItalic), 0));
    public static final RegistryObject<Item> CASTLE_BOW = ITEMS.register("castle_bow",
            () -> new CastleBow(new Item.Properties().stacksTo(1).rarity(CustomStyle.CastleItalic), 0));
    public static final RegistryObject<Item> CASTLE_SOUL_BOW = ITEMS.register("castle_soul_bow",
            () -> new CastleBow(new Item.Properties().stacksTo(1).rarity(CustomStyle.CastleItalic), 0));
    public static final RegistryObject<Item> CASTLE_SCEPTRE = ITEMS.register("castle_sceptre",
            () -> new CastleSceptre(new Item.Properties().rarity(CustomStyle.CastleItalic), 0));
    public static final RegistryObject<Item> CASTLE_SOUL_SCEPTRE = ITEMS.register("castle_soul_sceptre",
            () -> new CastleSceptre(new Item.Properties().rarity(CustomStyle.CastleItalic), 0));

    public static final RegistryObject<Item> MOONTAIN_SWORD = ITEMS.register("moontain_sword",
            () -> new MoontainSword(new Item.Properties().rarity(CustomStyle.MOONTAIN_ITALIC)));
    public static final RegistryObject<Item> MOONTAIN_BOW = ITEMS.register("moontain_bow",
            () -> new MoontainBow(new Item.Properties().rarity(CustomStyle.MOONTAIN_ITALIC)));
    public static final RegistryObject<Item> MOONTAIN_SCEPTRE = ITEMS.register("moontain_sceptre",
            () -> new MoontainSceptre(new Item.Properties().rarity(CustomStyle.MOONTAIN_ITALIC)));

    public static final RegistryObject<Item> MOON_SWORD = ITEMS.register("moon_sword",
            () -> new MoonSword(new Item.Properties().rarity(CustomStyle.Moon1Italic), 0.1, 0));
    public static final RegistryObject<Item> MOON_SWORD_BELL = ITEMS.register("moon_sword_bell",
            () -> new MoonSword(new Item.Properties().rarity(CustomStyle.Moon1Italic), 0.1, 0));
    public static final RegistryObject<Item> MOON_BOW = ITEMS.register("moon_bow",
            () -> new MoonBow(new Item.Properties().stacksTo(1).rarity(CustomStyle.Moon1Italic), 0.1, 0));
    public static final RegistryObject<Item> MOON_BOW_BELL = ITEMS.register("moon_bow_bell",
            () -> new MoonBow(new Item.Properties().stacksTo(1).rarity(CustomStyle.Moon1Italic), 0.1, 0));

    public static final RegistryObject<Item> BLAZE_SWORD = ITEMS.register("blaze_sword",
            () -> new BlazeSword(new Item.Properties().rarity(CustomStyle.MagmaItalic)));
    public static final RegistryObject<Item> BEACON_BOW = ITEMS.register("beacon_bow",
            () -> new BeaconBow(new Item.Properties().rarity(CustomStyle.MagmaItalic)));
    public static final RegistryObject<Item> TREE_SCEPTRE = ITEMS.register("tree_sceptre",
            () -> new TreeSceptre(new Item.Properties().rarity(CustomStyle.LifeItalic)));
}
