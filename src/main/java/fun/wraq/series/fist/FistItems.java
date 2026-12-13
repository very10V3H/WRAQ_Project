package fun.wraq.series.fist;

import fun.wraq.common.util.Utils;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * AI-Generated, 2026-12-12
 * 第 4 套技能组「拳术」的物品注册容器（当前只有一个占位主手「拳套」）。
 */
public class FistItems {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, Utils.MOD_ID);

    public static final RegistryObject<Item> FIST = ITEMS.register("fist",
            () -> new FistPlaceholder(new Item.Properties()));
}
