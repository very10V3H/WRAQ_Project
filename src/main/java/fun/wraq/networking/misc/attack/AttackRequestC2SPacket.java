package fun.wraq.networking.misc.attack;

import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.equip.impl.AxeWeapon;
import fun.wraq.common.equip.impl.FistWeapon;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.registry.MySound;
import fun.wraq.core.AttackEvent;
import fun.wraq.process.func.DelayOperationWithAnimation;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.func.effect.SpecialEffectOnPlayer;
import fun.wraq.process.system.skill.skillv2.fist.FistCombat;
import fun.wraq.process.system.skill.skillv2.fist.FistNewSkillBase3_0;
import fun.wraq.process.system.skill.skillv2.fist.FistNewSkillFinal0;
import fun.wraq.process.system.skill.skillv2.sword.SwordNewSkillFinal0;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public class AttackRequestC2SPacket {

    public AttackRequestC2SPacket() {}

    public AttackRequestC2SPacket(FriendlyByteBuf buf) {}

    public void toBytes(FriendlyByteBuf buf) {}

    public static Map<String, Integer> countExpiredTickMap = new HashMap<>();

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || fun.wraq.process.system.skill.skillv2.SkillCharge.active(player)) return;
            // 拳术「腾空」窗口内的左键：改为位移/落地结算，本次不进行普攻
            if (FistCombat.isInLeapWindow(player)) {
                FistNewSkillBase3_0.handleLeapAttack(player);
                FistCombat.endLeap(player);
                return;
            }
            String name = player.getName().getString();
            boolean firstAttack = countExpiredTickMap.getOrDefault(name, 0) < Tick.get();
            boolean isAxe = player.getMainHandItem().getItem() instanceof AxeWeapon;
            boolean isFist = player.getMainHandItem().getItem() instanceof FistWeapon
                    && FistCombat.isFistPlayer(player);
            double rate = firstAttack ? 0.8 : 1.2;
            String animation;
            int trigTickDelta;
            int endTickDelta;
            if (isAxe) {
                // 斧类武器使用独立的劈砍动画，前后摇更长，攻击节奏更慢
                animation = firstAttack
                        ? DelayOperationWithAnimation.Animation.axeAttack1
                        : DelayOperationWithAnimation.Animation.axeAttack2;
                trigTickDelta = 10;
                endTickDelta = 14;
            } else if (isFist) {
                // 拳术普攻：第一段在 FIRST_HIT_TRIG_TICK（按攻速缩放）结算，
                // 第二段由 FistCombat 按同一缩放系数再延迟一次后结算
                animation = firstAttack
                        ? DelayOperationWithAnimation.Animation.fistAttack1
                        : DelayOperationWithAnimation.Animation.fistAttack2;
                trigTickDelta = FistCombat.FIRST_HIT_TRIG_TICK;
                endTickDelta = 10;
            } else {
                animation = firstAttack
                        ? DelayOperationWithAnimation.Animation.swordAttack1
                        : DelayOperationWithAnimation.Animation.swordAttack2;
                trigTickDelta = 8;
                endTickDelta = 10;
            }
            // AI-Generated, 2026-12-13 拳术第二段延迟与第一段 trigTick 使用同一缩放系数：
            // 第一段 trigTick 的偏移就是 DelayOperationWithAnimation 构造器里的
            // getScaledDeltaTick(player, FIRST_HIT_TRIG_TICK, 1, 0)（系数 attackSpeedInfluenceRate=1、
            // cooldownInfluenceRate=0，double → int 截断），这里用同一个方法与同一组系数折算第二段间隔，
            // 两段之间的间隔才会和起手一起按相同比例缩短。
            // 下限 1 tick：攻速极高时避免截断成 0 而让两段判定挤在同一 tick（会被去重/覆盖，音效也会叠在一起）。
            final int secondHitDelayTick = Math.max(1,
                    DelayOperationWithAnimation.getScaledDeltaTick(
                            player, FistCombat.SECOND_HIT_DELAY_TICK, 1, 0));
            boolean success = DelayOperationWithAnimation.addToQueue(new DelayOperationWithAnimation(
                    animation, trigTickDelta, endTickDelta, player, 1, 0
            ) {
                @Override
                public void trig() {
                    Damage.onPlayerReleaseNormalAttack(player);
                    if (isFist) {
                        // AI-Generated, 2026-12-12 拳术普攻：两段 0.5 倍率伤害，
                        // 攻击特效只在第一段（module）里以 60% 效能触发一次
                        Mob target = AttackEvent.module(player, 0.5, 0.6);
                        // 致盲时第一段已在 attackToMonster 内判定「未命中」；
                        // 第二段与缠斗叠层是独立调用，必须同样跳过，否则会隔着致盲白嫖伤害与层数
                        if (target != null && !SpecialEffectOnPlayer.inBlind(player)) {
                            // 第二段延迟 secondHitDelayTick 个 tick 结算：与第一段 trigTick 使用同一缩放系数，
                            // 攻速 1.0 时为 4 tick（与改动前的固定值一致），攻速越高间隔越短（下限 1 tick）
                            // 第二段的挥击音效与第一段保持同一音源（下方普攻音效的同一表达式），
                            // 由 FistCombat 在第二段判定同 tick 播放
                            FistCombat.startPendingSecondHit(player, target, 0.5,
                                    secondHitDelayTick,
                                    rate == 0.8 ? SoundEvents.PLAYER_ATTACK_WEAK
                                            : SoundEvents.PLAYER_ATTACK_STRONG);
                            // 缠斗叠层：空手职业没有 OnHitEffectEquip，这里显式叠一次（第二段不叠）
                            FistCombat.onNormalAttackHit(player, target);
                        }
                    } else {
                        AttackEvent.module(player, rate + fun.wraq.process.system.skill.skillv2.sword.SwordNewSkillBase2_0.takeCounter(player));
                    }
                    MySound.soundToNearPlayer(player,
                            rate == 0.8 ? SoundEvents.PLAYER_ATTACK_WEAK : SoundEvents.PLAYER_ATTACK_STRONG);
                    SwordNewSkillFinal0.onPlayerNormalAttack(player, firstAttack);
                    // 拳术终极「灵环」：每次普攻轮转发射 1 颗环绕灵弹
                    FistNewSkillFinal0.onPlayerNormalAttack(player);
                }
            });
            if (success) {
                if (rate == 0.8) {
                    // 由实际每秒攻击次数换算下一次允许攻击的 tick：20 tick / (1.5 × (1 + 攻速加成))
                    double attacksPerSecond = PlayerAttributes.getAttacksPerSecond(player);
                    // 拳术被动「缠斗」：只对当前目标叠加的攻速加成，其他武器保持原值
                    if (isFist) {
                        attacksPerSecond *= (1 + FistCombat.getAttackSpeedBonus(player));
                    }
                    int attackCooldownTick = Math.max(1, (int) (20.0 / attacksPerSecond));
                    countExpiredTickMap.put(name, Tick.get() + attackCooldownTick);
                } else {
                    countExpiredTickMap.put(name, 0);
                }
            }
        });
        return true;
    }
}
