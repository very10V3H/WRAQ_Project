package fun.wraq.series.gems;

import fun.wraq.common.equip.WraqMainHandEquip;
import fun.wraq.common.equip.impl.ExBaseAttributeValueEquip;
import fun.wraq.common.impl.forge.IgnoreForgeQuality;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.moontain.MoontainItems;
import fun.wraq.series.moontain.equip.MoontainEquip;
import fun.wraq.series.moontain.equip.weapon.MoontainUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class MoontainGem extends WraqGem implements IgnoreForgeQuality {
    public MoontainGem() {
        super(new Properties().stacksTo(1).rarity(CustomStyle.MOONTAIN_ITALIC), List.of(),
                CustomStyle.styleOfMoontain, Component.literal("继承望山装备基础数值与筑造加成的50%"),
                ComponentUtils.getSuffixOfMoontain());
    }

    // Only the original equipment ID and construction tier survive conversion.
    public static ItemStack create(ItemStack source) {
        if (!(source.getItem() instanceof MoontainEquip)) return ItemStack.EMPTY;
        ItemStack gem = new ItemStack(MoontainItems.GEM.get());
        CompoundTag tag = gem.getOrCreateTagElement(Utils.MOD_ID);
        tag.putString("moontainSource", ForgeRegistries.ITEMS.getKey(source.getItem()).toString());
        tag.putInt("moontainTier", ExBaseAttributeValueEquip.getForgeTier(source.copy(),
                MoontainUtils.getTraditionalAttributeMap(source)));
        return gem;
    }

    public record Stats(Item source, int tier, List<AttributeMapValue> bonuses) {
        public boolean accepts(ItemStack target) {
            return source instanceof WraqMainHandEquip ? target.getItem() instanceof WraqMainHandEquip
                    : Utils.armorTag.containsKey(target.getItem());
        }

        public double value(Map<Item, Double> attribute) {
            for (AttributeMapValue bonus : bonuses) {
                if (bonus.attributeMap() == attribute) return bonus.value();
            }
            return 0;
        }

        public Component origin() {
            return Component.empty().append(source.getDescription()).append(" · 筑造 " + tier + " 阶")
                    .withStyle(CustomStyle.styleOfMoontain);
        }
    }

    public static Stats read(ItemStack gem) {
        if (!(gem.getItem() instanceof MoontainGem)) return null;
        CompoundTag data = gem.getTagElement(Utils.MOD_ID);
        if (data == null || !data.contains("moontainTier", CompoundTag.TAG_INT)) return null;
        ResourceLocation key = ResourceLocation.tryParse(data.getString("moontainSource"));
        Item source = key == null ? null : ForgeRegistries.ITEMS.getValue(key);
        int tier = data.getInt("moontainTier");
        if (!(source instanceof MoontainEquip && source instanceof ExBaseAttributeValueEquip equip)
                || tier < 0 || tier > 20) return null;
        var growth = equip.getTagAndRateMap();
        List<AttributeMapValue> bonuses = new ArrayList<>();
        for (var map : List.of(Utils.attackDamage, Utils.manaDamage, Utils.critRate, Utils.healthRecover,
                Utils.defence, Utils.manaDefence, Utils.maxHealth, Utils.movementSpeedCommon)) {
            if (!map.containsKey(source)) continue;
            var step = growth.get(map);
            double value = map.get(source) + (step == null ? 0 : tier * step.eachTierValue());
            bonuses.add(new AttributeMapValue(map, value * 0.5));
        }
        return new Stats(source, tier, List.copyOf(bonuses));
    }

    public static boolean canSocket(ItemStack gem, ItemStack target) {
        Stats stats = read(gem);
        return stats != null && stats.accepts(target);
    }

    public static Stats socket(ItemStack target) {
        CompoundTag tag = target.getTagElement(Utils.MOD_ID);
        if (tag == null) return null;
        var socket = EquipmentAmplifier.SocketCache.resolve(tag.getString("newGems1"));
        if (socket == null || socket.moontain() == null || !socket.moontain().accepts(target)) return null;
        return socket.moontain();
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        Stats stats = read(stack);
        if (stats == null) {
            lines.add(getOneLineDescription());
            lines.add(Component.literal("望山据点 · 水晶 ×16 + 任一望山武器或防具"));
            lines.add(Component.literal("武器与防具分别镶嵌于同类装备"));
        } else {
            lines.add(stats.origin());
            lines.add(Component.literal(stats.source() instanceof WraqMainHandEquip ? "仅可镶嵌于武器" : "仅可镶嵌于防具"));
            ComponentUtils.descriptionDash(lines, net.minecraft.ChatFormatting.WHITE, getHoverStyle(), net.minecraft.ChatFormatting.WHITE);
            ComponentUtils.descriptionOfBasic(lines);
        }
        lines.add(getSuffix());
    }
}
