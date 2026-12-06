package fun.wraq.series.instance.series.devil;

import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.impl.inslot.InCuriosOrEquipSlotAttributesModify;
import fun.wraq.common.registry.ModArmorMaterials;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.fast.Te;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.system.buff.BuffSystem;
import fun.wraq.process.system.ore.OreItems;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public class DevilAttackArmor extends WraqArmor implements ForgeItem, InCuriosOrEquipSlotAttributesModify {

    private static final Map<Player, Integer> RAGE_END_TICK_MAP = new WeakHashMap<>();
    private static final int RAGE_DURATION = 200;
    private static final double ADAPTIVE_POWER_MAX = 50;

    public DevilAttackArmor(ModArmorMaterials Material, Type Slots, Properties itemProperties) {
        super(Material, Slots, itemProperties);
        Utils.levelRequire.put(this, 150);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfMana;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        Style style = getMainStyle();
        ComponentUtils.descriptionPassive(components, Te.s("封魔者之怒", style));
        components.add(Component.literal(" 受到魔法伤害时，获得10s的").withStyle(ChatFormatting.WHITE).
                append(Component.literal("封魔者之怒").withStyle(style)));
        components.add(Component.literal(" 每2%已损失生命值提供").withStyle(ChatFormatting.WHITE).
                append(ComponentUtils.AttributeDescription.adaptivePower("1%", false)));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getDemonAndElementStorySuffix1Sakura();
    }

    @Override
    public boolean isFoil(ItemStack p_41453_) {
        return true;
    }

    @Override
    public List<Attribute> getAttributes(Player player, ItemStack stack) {
        if (stack.getItem() != this) {
            return List.of();
        }
        if (Tick.get() >= RAGE_END_TICK_MAP.getOrDefault(player, 0)) {
            return List.of();
        }
        double missingHealthRate = 1 - player.getHealth() / player.getMaxHealth();
        if (missingHealthRate <= 0) {
            return List.of();
        }
        return List.of(new Attribute(Utils.adaptivePower, missingHealthRate * ADAPTIVE_POWER_MAX));
    }

    /**
     * 受到魔法伤害时触发封魔者之怒（由魔法伤害结算路径调用）。
     */
    public static void onMagicDamageTaken(Player player) {
        if (player.level().isClientSide) {
            return;
        }
        if (!player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.DEVIL_ATTACK_CHEST.get())) {
            return;
        }
        RAGE_END_TICK_MAP.put(player, Tick.get() + RAGE_DURATION);
        BuffSystem.sendEffectLastTime(player,
                ModItems.DEVIL_ATTACK_CHEST.get().getDefaultInstance(), RAGE_DURATION);
    }

    /**
     * 兼容旧调用点：旧的“怪物攻击力50%转攻击力”被动已移除。
     */
    public static void DevilAttackArmorPassive(Player player, Mob mob) {
    }

    public static double DevilAttackArmorPassiveExDamage(Player player) {
        return 0;
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        return List.of(
                new ItemStack(ModItems.DEVIL_ATTACK_SOUL.get(), 48),
                new ItemStack(OreItems.WRAQ_ORE_3_ITEM.get(), 32)
        );
    }
}
