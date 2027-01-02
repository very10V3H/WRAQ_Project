package fun.wraq.series.moontain.equip.curios;

import fun.wraq.blocks.entity.Decomposable;
import fun.wraq.common.equip.WraqCurios;
import fun.wraq.common.equip.impl.RandomCurios;
import fun.wraq.common.fast.Te;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.instance.series.castle.RandomCuriosAttributesUtil;
import fun.wraq.series.moontain.MoontainItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.SlotContext;
import org.apache.commons.lang3.RandomUtils;

import java.util.ArrayList;
import java.util.List;

public class MoontainCurios extends WraqCurios implements RandomCurios, Decomposable {
    public static final double MIN_ROLL_RATE = 0.8;
    public static final double INITIAL_LIMIT = 1.5;
    public static final double MAX_RATE = 3.0;

    public MoontainCurios(Properties properties) {
        super(properties);
        Utils.levelRequire.put(this, 100);
    }

    @Override
    public List<Component> additionHoverText(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        CompoundTag tag = stack.getOrCreateTagElement(Utils.MOD_ID);
        int enhanceRateTimes = tag.getInt(ENHANCE_RATE_TIMES_KEY);
        int enhanceFullRateTimes = tag.getInt(ENHANCE_FULL_RATE_TIMES_KEY);
        ComponentUtils.descriptionPassive(components, Te.s("筑造", hoverMainStyle()));
        components.add(Te.s(" 属性锻造次数: ", CustomStyle.styleOfMoontain, String.valueOf(enhanceRateTimes)));
        components.add(Te.s(" 上限锻造次数: ", CustomStyle.styleOfMoontain, String.valueOf(enhanceFullRateTimes)));
        return components;
    }

    @Override
    public Style hoverMainStyle() {
        return CustomStyle.styleOfMoontain;
    }

    @Override
    public Component suffix() {
        return ComponentUtils.getSuffixOfMoontain();
    }

    @Override
    public void setAttribute(ItemStack stack) {
        String type = switch (RandomUtils.nextInt(0, 3)) {
            case 0 -> Type.ATTACK;
            case 1 -> Type.DEFENCE;
            default -> Type.FUNCTION;
        };
        List<String> pool = switch (type) {
            case Type.ATTACK -> RandomCuriosAttributesUtil.ATTACK_POOL;
            case Type.DEFENCE -> RandomCuriosAttributesUtil.DEFENCE_POOL;
            default -> RandomCuriosAttributesUtil.FUNCTION_POOL;
        };
        RandomCuriosAttributesUtil.provideRandomAttributeFromList(3, MIN_ROLL_RATE, INITIAL_LIMIT, true,
                stack.getOrCreateTagElement(Utils.MOD_ID), pool);
        RandomCurios.setTypeDescriptionByTag(stack, type);
        RandomCurios.setFullRateByTag(stack, INITIAL_LIMIT);
    }

    private static void capLegacyRates(ItemStack stack) {
        if (RandomCurios.getFullRateByTag(stack) <= MAX_RATE) return;
        CompoundTag data = stack.getOrCreateTagElement(Utils.MOD_ID);
        for (String key : RandomCuriosAttributesUtil.attributeValueMap.keySet()) {
            if (data.getDouble(key) > MAX_RATE) data.putDouble(key, MAX_RATE);
        }
        RandomCurios.setFullRateByTag(stack, MAX_RATE);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (!level.isClientSide) capLegacyRates(stack);
    }

    @Override
    public void curioTick(SlotContext context, ItemStack stack) {
        if (!context.entity().level().isClientSide) capLegacyRates(stack);
        super.curioTick(context, stack);
    }

    // 将使用Tag来存储类型与百分比的数值

    @Override
    public double fullRate() {
        return 0;
    }

    @Override
    public Component getTypeDescription() {
        return null;
    }

    public static String ENHANCE_RATE_TIMES_KEY = "EnhanceRateTimesKey";

    public static void enhanceAttributesRate(ItemStack stack, double enhanceRate) {
        CompoundTag tag = stack.getOrCreateTagElement(Utils.MOD_ID);
        RandomCuriosAttributesUtil.attributeValueMap.keySet().forEach(key -> {
            if (stack.getOrCreateTagElement(Utils.MOD_ID).contains(key)) {
                double rate = tag.getDouble(key);
                double fullRate = RandomCurios.getFullRateByTag(stack);
                tag.putDouble(key, Math.min(fullRate, rate + enhanceRate));
            }
        });
        tag.putInt(ENHANCE_RATE_TIMES_KEY, tag.getInt(ENHANCE_RATE_TIMES_KEY) + 1);
    }

    public static String ENHANCE_FULL_RATE_TIMES_KEY = "EnhanceFullRateTimesKey";

    public static void enhanceAttributesFullRate(ItemStack stack, double enhanceRate) {
        double fullRate = RandomCurios.getFullRateByTag(stack);
        if (fullRate != 0) {
            double next = Math.round((fullRate + enhanceRate) * 10) / 10.0;
            RandomCurios.setFullRateByTag(stack, Math.min(MAX_RATE, next));
            CompoundTag tag = stack.getOrCreateTagElement(Utils.MOD_ID);
            tag.putInt(ENHANCE_FULL_RATE_TIMES_KEY, tag.getInt(ENHANCE_FULL_RATE_TIMES_KEY) + 1);
        }
    }

    @Override
    public ItemStack getProduct() {
        return new ItemStack(MoontainItems.HEART.get(), 4);
    }
}
