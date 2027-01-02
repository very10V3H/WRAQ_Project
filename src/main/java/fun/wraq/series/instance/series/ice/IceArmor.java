package fun.wraq.series.instance.series.ice;

import fun.wraq.common.Compute;
import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.equip.impl.ActiveItem;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.registry.ModArmorMaterials;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.AttributeIcons;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.EntityQueryUtil;
import fun.wraq.common.util.Utils;
import fun.wraq.process.system.buff.BuffSystem;
import fun.wraq.process.system.skill.skillv2.network.SkillVisualS2CPacket;
import fun.wraq.process.system.expired.ExpiredSystem;
import fun.wraq.process.system.ore.PickaxeItems;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public class IceArmor extends WraqArmor implements ForgeItem, ActiveItem {
    public static final String CHILL_TAG = "vmd:ice_heart_chill";
    private static final int SECONDS = 5;
    private static final int COOLDOWN_SECONDS = 10;
    private static final int RADIUS = 8;
    private static final Map<Mob, Integer> chilledUntil = new WeakHashMap<>();

    public static double chillPenalty(Mob mob) {
        Integer end = chilledUntil.get(mob);
        if (end == null) return 0;
        if (mob.tickCount < end) return 0.15;
        chilledUntil.remove(mob);
        return 0;
    }

    @Override
    public String equipActiveName() {
        return "冰寒";
    }

    @Override
    public double manaCost(Player player) {
        return 0;
    }

    @Override
    public void active(Player player) {
        if (!(player.level() instanceof ServerLevel)
                || player.experienceLevel < Utils.levelRequire.get(this)) return;
        if (fun.wraq.common.attribute.PlayerAttributes.getEquipBagSlotItems(player).stream()
                .noneMatch(stack -> stack.is(this) && ExpiredSystem.isExpiredDateValid(stack))) return;
        Compute.equipmentActiveCooldown(player, this, COOLDOWN_SECONDS);
        new SkillVisualS2CPacket(SkillVisualS2CPacket.Kind.FROST_WAVE, 0, player.position(),
                player.position(), RADIUS, 16).send(player);
        int duration = Tick.s(SECONDS);
        for (Mob enemy : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(RADIUS))) {
            if (!enemy.isAlive() || player.isAlliedTo(enemy) || enemy.distanceToSqr(player) > RADIUS * RADIUS) continue;
            if (enemy.getTarget() != player && !(enemy instanceof Enemy)
                    && !EntityQueryUtil.isWraqMob(enemy)) continue;
            chilledUntil.put(enemy, enemy.tickCount + duration);
            // 缓慢 I 降低 15% 移速，同等级效果刷新持续时间。
            Compute.addSlowDownEffect(enemy, duration, 0);
            BuffSystem.sendMobEffectHudToNearPlayer(enemy, "item/diamond_chestplate", CHILL_TAG,
                    duration, 0, false, player);
        }
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> lines = new ArrayList<>();
        ComponentUtils.descriptionActive(lines, Component.literal("冰寒").withStyle(getMainStyle()));
        lines.add(Component.literal(" 释放时，降低周围" + RADIUS + "格内敌人的"));
        lines.add(ComponentUtils.AttributeDescription.movementSpeedDecrease("15%"));
        lines.add(ComponentUtils.AttributeDescription.critRate("15%"));
        lines.add(ComponentUtils.AttributeDescription.critDamage("15%"));
        lines.add(AttributeIcons.line(AttributeIcons.COMMON_DAMAGE, " 造成伤害 -15%").withStyle(getMainStyle()));
        lines.add(Component.literal(" 持续" + SECONDS + "秒，冷却" + COOLDOWN_SECONDS + "秒。"));
        return lines;
    }

    public IceArmor(ModArmorMaterials Material, Type Slots, Properties itemProperties) {
        super(Material, Slots, itemProperties);
        Utils.maxHealth.put(this, 500d);
        Utils.defence.put(this, 45d);
        Utils.manaDefence.put(this, 45d);
        Utils.levelRequire.put(this, 60);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfIce;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfIce();
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        return List.of(
                new ItemStack(ModItems.ICE_COMPLETE_GEM.get(), 4),
                new ItemStack(ModItems.GOLD_COIN.get(), 128),
                new ItemStack(PickaxeItems.TINKER_DIAMOND.get(), 4)
        );
    }
}
