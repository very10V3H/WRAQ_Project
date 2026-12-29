package fun.wraq.series.nether.equip.common;

import fun.wraq.common.Compute;
import fun.wraq.common.equip.ExclusiveEquipment;
import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.fast.Te;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.impl.inslot.InCuriosOrEquipSlotAttributesModify;
import fun.wraq.common.registry.ModArmorMaterials;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public class PiglinHelmet extends WraqArmor implements ForgeItem, InCuriosOrEquipSlotAttributesModify, ExclusiveEquipment {

    private static final int RANGE = 8;
    private static final int DEFENCE_PER_MONSTER = 5;
    private static final int MAX_DEFENCE = 50;

    public final int tier;
    public PiglinHelmet(ModArmorMaterials Material, Type Slots, int tier) {
        super(Material, Slots, new Properties().rarity(CustomStyle.PiglinItalic));
        this.tier = tier;
        Utils.healthRecover.put(this, 5d);
        Utils.levelRequire.put(this, 40);
    }

    @Override
    public String exclusiveTag() {
        return "猪灵信物";
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfGold;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        Style style = getMainStyle();
        ComponentUtils.descriptionPassive(components, Te.s("群攻", style));
        components.add(Te.s(" 周围", RANGE + "格", style, "内每只存活的怪物为你提供",
                ComponentUtils.AttributeDescription.defence(String.valueOf(DEFENCE_PER_MONSTER))));
        components.add(Te.s(" 至多提供", ComponentUtils.AttributeDescription.defence(String.valueOf(MAX_DEFENCE))));
        components.add(Component.literal("明明是金头盔，为什么不防猪灵呢？").withStyle(ChatFormatting.ITALIC).
                withStyle(ChatFormatting.GRAY).withStyle(ChatFormatting.STRIKETHROUGH));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfNether();
    }

    @Override
    public boolean isFoil(ItemStack p_41453_) {
        return true;
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        return new ArrayList<>() {{
            add(new ItemStack(ModItems.WITHER_RUNE.get(), 4));
            add(new ItemStack(ModItems.RUBY.get(), 128));
            add(new ItemStack(ModItems.NETHER_QUARTZ.get(), 32));
            add(new ItemStack(Items.RAW_GOLD, 6));
            add(new ItemStack(ModItems.GOLD_COIN.get(), 64));
        }};
    }

    @Override
    public List<Attribute> getAttributes(Player player, ItemStack stack) {
        long monsters = Compute.getNearEntity(player, Mob.class, RANGE).stream()
                .filter(entity -> entity instanceof Mob mob && mob.isAlive()
                        && (mob instanceof Enemy || Compute.isWraqMob(mob)))
                .limit(MAX_DEFENCE / DEFENCE_PER_MONSTER)
                .count();
        return List.of(new Attribute(Utils.defence, monsters * DEFENCE_PER_MONSTER));
    }
}
