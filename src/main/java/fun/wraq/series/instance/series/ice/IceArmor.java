package fun.wraq.series.instance.series.ice;

import fun.wraq.common.Compute;
import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.equip.impl.ActiveItem;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.registry.ModArmorMaterials;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.EntityQueryUtil;
import fun.wraq.common.util.Utils;
import fun.wraq.process.func.particle.ParticleProvider;
import fun.wraq.process.system.expired.ExpiredSystem;
import fun.wraq.process.system.ore.PickaxeItems;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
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
    private static final int SECONDS = 5;
    private static final int COOLDOWN_SECONDS = 10;
    private static final int RADIUS = 6;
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
        if (!(player.level() instanceof ServerLevel level)
                || player.experienceLevel < Utils.levelRequire.get(this)) return;
        if (fun.wraq.common.attribute.PlayerAttributes.getEquipBagSlotItems(player).stream()
                .noneMatch(stack -> stack.is(this) && ExpiredSystem.isExpiredDateValid(stack))) return;
        Compute.equipmentActiveCooldown(player, this, COOLDOWN_SECONDS);
        // 碎冰从脚下迸发，雪花环标示实际作用范围。
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()),
                player.getX(), player.getY() + 0.25, player.getZ(), 24, 0.45, 0.15, 0.45, 0.18);
        ParticleProvider.EntityEffectVerticleCircleParticle(player, 0.55, RADIUS, 64, ParticleTypes.SNOWFLAKE, 0);
        int duration = Tick.s(SECONDS);
        for (Mob enemy : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(RADIUS))) {
            if (!enemy.isAlive() || player.isAlliedTo(enemy) || enemy.distanceToSqr(player) > RADIUS * RADIUS) continue;
            if (enemy.getTarget() != player && !(enemy instanceof Enemy)
                    && !EntityQueryUtil.isWraqMob(enemy)) continue;
            chilledUntil.put(enemy, enemy.tickCount + duration);
            // 缓慢 I 降低 15% 移速，同等级效果刷新持续时间。
            Compute.addSlowDownEffect(enemy, duration, 0);
            level.sendParticles(ParticleTypes.SNOWFLAKE, enemy.getX(), enemy.getY(0.6), enemy.getZ(),
                    8, 0.35, 0.4, 0.35, 0.03);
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
