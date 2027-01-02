package fun.wraq.events.server;

import com.mojang.datafixers.util.Pair;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import fun.wraq.common.Compute;
import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.equip.WraqCurios;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.StringUtils;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.func.effect.SpecialEffectOnPlayer;
import fun.wraq.process.system.cold.ColdSystem;
import fun.wraq.render.hud.Mana;
import fun.wraq.render.hud.SwiftData;
import fun.wraq.series.events.midautumn.MidAutumnLetterCurio;
import fun.wraq.series.newrunes.chapter1.LakeNewRune;
import fun.wraq.series.overworld.cold.sc4.ColdIronArmor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber
public class AttributeSet {
    @SuppressWarnings("ConstantConditions")
    @SubscribeEvent
    public static void setSpeed(TickEvent.PlayerTickEvent event) {
        if (event.side.isServer() && event.phase.equals(TickEvent.Phase.START)) {
            ServerPlayer serverPlayer = (ServerPlayer) event.player;
            Player player = event.player;
            String name = player.getName().getString();
            CompoundTag data = player.getPersistentData();
            // 移动速度
            double speedUp = PlayerAttributes.movementSpeedCurrent(player);
            // 手动调整
            if (data.contains(StringUtils.MovementSpeedRate)) {
                speedUp *= data.getInt(StringUtils.MovementSpeedRate) * 0.01;
            }
            double finalMovementSpeed = (0.1 + 0.1 * (float) speedUp);
            boolean canDefendSlowdown = player.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof ColdIronArmor;
            if (!canDefendSlowdown) {
                double slowValue = SpecialEffectOnPlayer.slowdownEffectValue(player);
                double slowResist = fun.wraq.process.system.mastery.MasteryCombat.slowResist(player);
                // 精通：减速免疫只削弱减速幅度，不直接取消
                finalMovementSpeed *= 1 - (1 - slowValue) * (1 - slowResist);
            } else {
                player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            }
            boolean canDefendImprison = player.getItemBySlot(EquipmentSlot.LEGS)
                    .getItem() instanceof ColdIronArmor armor && armor.tier >= 2;
            if (SpecialEffectOnPlayer.inImprison(player) && !canDefendImprison) {
                finalMovementSpeed = 0;
                Vec3 pos = SpecialEffectOnPlayer.imprisonPosMap.get(name);
                if (SpecialEffectOnPlayer.inVertigo(player)) {
                    Pair<Float, Float> rot = SpecialEffectOnPlayer.imprisonRotMap.get(name);
                    serverPlayer.teleportTo(serverPlayer.serverLevel(), pos.x, pos.y, pos.z, rot.getSecond(), rot.getFirst());
                } else {
                    serverPlayer.teleportTo(pos.x, pos.y, pos.z);
                }
            }
            if (!canDefendSlowdown) {
                finalMovementSpeed *= (1 + ColdSystem.getMovementSpeedAndDamageEffectRate(player));
            }
            player.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(finalMovementSpeed);

            // 游泳速度
            double exSwimSpeed = 0;
            exSwimSpeed += LakeNewRune.exSwimSpeed(player);
            exSwimSpeed += 2;
            // 精通：水下亲和额外游泳速度
            exSwimSpeed += fun.wraq.process.system.mastery.MasteryBonusCache.stats(player)
                    .value(fun.wraq.process.system.mastery.MasteryStat.WATER_MOVE);
            player.getAttribute(ForgeMod.SWIM_SPEED.get()).setBaseValue(1 + exSwimSpeed);

            // 最大生命值、攻击距离修改。
            double MaxHealth = PlayerAttributes.maxHealth(player);
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.max(1, MaxHealth));

            if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());

            // 攻击距离 过时
            double RangeUp = PlayerAttributes.attackRangeUp(player);
            player.getAttribute(ForgeMod.ENTITY_REACH.get()).setBaseValue(3 + RangeUp);

            // 敏捷
            if (data.contains(StringUtils.Swift) && data.contains(StringUtils.MaxSwift)) {
                double recovery = fun.wraq.process.system.mastery.MasteryBonusCache.stats(player)
                        .value(fun.wraq.process.system.mastery.MasteryStat.SWIFT_RECOVERY);
                SwiftData.changePlayerSwift(player, (5 + Math.min(5, PlayerAttributes.extraSwiftness(player)))
                        * (1 + recovery) / 20);
            }

            // 重力调整 - 天空城/尘月之梦
            // 借问天上宫阙
            if (Compute.inLowGravityEnvironment(player) && player.level().dimension().equals(Level.OVERWORLD)) {
                player.getAttribute(ForgeMod.ENTITY_GRAVITY.get()).setBaseValue(0.013);
            } else {
                if (WraqCurios.CuriosAttribute.getDistinctCuriosSet(player).stream().anyMatch(item -> {
                    return MidAutumnLetterCurio.items.contains(item);
                }) && Damage.playerIsInBattle(player)) {
                    player.getAttribute(ForgeMod.ENTITY_GRAVITY.get()).setBaseValue(0.013);
                } else {
                    player.getAttribute(ForgeMod.ENTITY_GRAVITY.get()).setBaseValue(0.08);
                }
            }

            if (WraqCurios.CuriosAttribute.getDistinctCuriosSet(player).contains(ModItems.PLAIN_RING.get())) {
                if (!Compute.getNearEntity(player, CarriageContraptionEntity.class, 16).isEmpty()) {
                    player.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get()).setBaseValue(0);
                } else {
                    player.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get()).setBaseValue(0.5);
                }
            }

            // 生命回复与最大法力值
            if (!player.isDeadOrDying()) {
                double HealthRecover = PlayerAttributes.healthRecover(player);
                Compute.playerHeal(player, HealthRecover / 20);

                double ManaUp = PlayerAttributes.maxMana(player);
                data.putDouble("MAXMANA", ManaUp);
            }

            // 最大法力值 与 法力回
            if (data.contains("MANA") && data.contains("MAXMANA")) {
                double manaRecover = 10 + PlayerAttributes.manaRecover(player);
                Mana.addOrCostPlayerMana(player, manaRecover / 20);
            }
        }
    }
}
