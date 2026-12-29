package fun.wraq.series.overworld.chapter2.manaArmor.ObsiMana;

import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.registry.ModArmorMaterials;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.func.StableAttributesModifier;
import fun.wraq.process.system.forge.ForgeEquipUtils;
import fun.wraq.process.system.skill.skillv2.SkillV2;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public class ObsiManaArmor extends WraqArmor implements ForgeItem {

    private static final Map<Player, Integer> LAST_ULTIMATE_ALLOW_TICK = new WeakHashMap<>();

    public ObsiManaArmor(ModArmorMaterials material, Type type) {
        super(material, type, new Properties().rarity(CustomStyle.EvokerItalic));
        if (type.equals(Type.HELMET)) {
            Utils.adaptivePower.put(this, 15d);
            Utils.coolDownDecrease.put(this, 0.2d);
        }
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfMana;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        if (type.equals(Type.HELMET)) {
            ComponentUtils.descriptionPassive(components,
                    Component.literal("黑曜蓄势").withStyle(CustomStyle.styleOfMana));
            components.add(Component.literal(" 每第三次攻击必定暴击").withStyle(ChatFormatting.WHITE));
        }
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfChapterII();
    }

    @Override
    public void tick(Player player) {
        SkillV2 ultimateSkill = SkillV2.getPlayerCurrentSkillByType(player, 4);
        if (ultimateSkill == null) {
            return;
        }
        Map<SkillV2, Integer> allowReleaseTickMap =
                SkillV2.playerSkillV2AllowReleaseTickMap.get(player.getName().getString());
        if (allowReleaseTickMap == null) {
            return;
        }
        int allowReleaseTick = allowReleaseTickMap.getOrDefault(ultimateSkill, 0);
        Integer lastAllowReleaseTick = LAST_ULTIMATE_ALLOW_TICK.put(player, allowReleaseTick);
        if (lastAllowReleaseTick != null && allowReleaseTick > lastAllowReleaseTick) {
            StableAttributesModifier.addM(player, StableAttributesModifier.playerCooldownModifier,
                    "lakeArmorLiquidCooling", 0.2, Tick.get() + 200);
        }
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        if (!type.equals(Type.HELMET)) {
            return List.of();
        }
        return List.of(
                new ItemStack(ModItems.LAKE_HELMET.get()),
                new ItemStack(ModItems.VOLCANO_HELMET.get()),
                new ItemStack(ModItems.EVOKER_SOUL.get(), 20));
    }

    @Override
    public List<Zone> forgeZones() {
        return List.of(ForgeEquipUtils.ALCHEMIST);
    }

    private static final Map<Player, Integer> attackCounts = new WeakHashMap<>();
    private static final Map<Player, Integer> guaranteedCritTicks = new WeakHashMap<>();

    /** 记录一次普通攻击；第三次攻击当 tick 内所有暴击判定必定成功。 */
    public static void onAttack(Player player) {
        if (!(player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof ObsiManaArmor)) {
            attackCounts.remove(player);
            guaranteedCritTicks.remove(player);
            return;
        }
        int count = attackCounts.getOrDefault(player, 0) + 1;
        if (count >= 3) {
            attackCounts.put(player, 0);
            guaranteedCritTicks.put(player, player.tickCount);
        } else {
            attackCounts.put(player, count);
        }
    }

    public static boolean isGuaranteedCrit(Player player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof ObsiManaArmor
                && guaranteedCritTicks.getOrDefault(player, -1) == player.tickCount;
    }
}
