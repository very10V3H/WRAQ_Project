package fun.wraq.series.nether.equip.attack.bow;

import fun.wraq.common.Compute;
import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.equip.BowAttribute;
import fun.wraq.common.equip.SwordAttribute;
import fun.wraq.common.equip.WraqOffHandItem;
import fun.wraq.common.equip.impl.ActiveItem;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.EntityQueryUtil;
import fun.wraq.common.util.Utils;
import fun.wraq.common.util.struct.MobShield;
import fun.wraq.process.func.PersistentRangeEffect;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.func.particle.ParticleProvider;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class NetherKnife extends WraqOffHandItem implements ActiveItem, ForgeItem {
    private static final int RADIUS = 6, COOLDOWN = 20;
    private static final int BURN_SECONDS = 3;

    public NetherKnife(Properties properties) {
        super(properties, Te.m("利刃短匕", CustomStyle.styleOfNether));
        Utils.adaptivePower.put(this, 20d);
        Utils.expUp.put(this, 0.2);
        Utils.levelRequire.put(this, 40);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfNether;
    }

    @Override
    public String equipActiveName() {
        return "朱雀吐息";
    }

    @Override
    public double manaCost(Player player) {
        return 0;
    }

    @Override
    public void active(Player player) {
        if (!(player.level() instanceof ServerLevel level)
                || PlayerAttributes.getEquipBagSlotItems(player).stream().noneMatch(stack -> stack.is(this))) return;
        Compute.equipmentActiveCooldown(player, this, COOLDOWN);
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1f, 0.8f);
        for (int r = 1; r <= RADIUS; r++) {
            ParticleProvider.EntityEffectVerticleCircleParticle(player, 0.6, r, r * 10, ParticleTypes.FLAME, 0);
        }
        List<Mob> burning = new ArrayList<>();
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(RADIUS))) {
            if (!mob.isAlive() || player.isAlliedTo(mob) || mob.distanceToSqr(player) > RADIUS * RADIUS) continue;
            if (mob.getTarget() != player && !(mob instanceof Enemy) && !EntityQueryUtil.isWraqMob(mob)) continue;
            double shield = MobShield.getShield(mob);
            if (shield > 0) {
                MobShield.absorbDamage(mob, shield * 0.5);
            } else {
                burning.add(mob);
            }
            level.sendParticles(ParticleTypes.FLAME, mob.getX(), mob.getY(0.5), mob.getZ(),
                    16, 0.35, 0.45, 0.35, 0.04);
        }
        if (burning.isEmpty()) return;

        // 释放时锁定目标和伤害类型，换武器或离开范围不会改变已施加的灼烧。
        var weapon = player.getMainHandItem().getItem();
        boolean physical = weapon instanceof SwordAttribute || weapon instanceof BowAttribute;
        double perSecond = (800 + Damage.getAutoAdaptionDamageValue(player, 2.0)) / BURN_SECONDS;
        PersistentRangeEffect.addEffect(player, player.position(), RADIUS, effect -> {
            int elapsed = Tick.get() - effect.startTick;
            if (elapsed <= 0 || elapsed % Tick.s(1) != 0) return;
            if (!player.isAlive() || player.level() != level || player.isSpectator()) {
                burning.clear();
                return;
            }
            burning.removeIf(mob -> !mob.isAlive() || mob.level() != level || player.isAlliedTo(mob));
            for (Mob mob : burning) {
                level.sendParticles(ParticleTypes.FLAME, mob.getX(), mob.getY(0.5), mob.getZ(),
                        8, 0.25, 0.35, 0.25, 0.025);
                if (physical) Damage.causeAttackDamageToMonster(player, mob, perSecond);
                else Damage.causeManaDamageToMonster(player, mob, perSecond);
            }
        }, 1, Tick.s(BURN_SECONDS));
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> lines = new ArrayList<>();
        ComponentUtils.descriptionActive(lines, Te.m(equipActiveName(), getMainStyle()));
        lines.add(Te.s(" 向周围" + RADIUS + "格释放火焰，破坏敌人当前护盾的", "50%", CustomStyle.styleOfPower));
        lines.add(Te.s(" 对无护盾的敌人，在", BURN_SECONDS + "s", CustomStyle.styleOfWorld, "内累计造成"));
        lines.add(Te.s(" ", ComponentUtils.getAutoAdaptDamageDescription("800 + 200%")));
        ComponentUtils.coolDownTimeDescription(lines, COOLDOWN);
        return lines;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfNether();
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        return List.of(new ItemStack(ModItems.FADING_EMBER.get(), 8),
                new ItemStack(ModItems.RUBY.get(), 32),
                new ItemStack(ModItems.NETHER_QUARTZ.get(), 32));
    }
}
