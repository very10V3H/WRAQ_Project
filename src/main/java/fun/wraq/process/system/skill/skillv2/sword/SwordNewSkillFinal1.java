package fun.wraq.process.system.skill.skillv2.sword;

import fun.wraq.common.Compute;
import fun.wraq.common.equip.SwordAttribute;
import fun.wraq.common.fast.Name;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.util.EntityQueryUtil;
import fun.wraq.core.AttackEvent;
import fun.wraq.process.func.DelayOperationWithAnimation;
import fun.wraq.process.system.skill.skillv2.SkillV2AllowInterruptNormalAttack;
import fun.wraq.process.system.skill.skillv2.SkillV2FinalSkill;
import fun.wraq.process.system.skill.skillv2.network.SkillVisualS2CPacket;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static fun.wraq.process.system.skill.skillv2.network.SkillVisualS2CPacket.Kind.*;

@Mod.EventBusSubscriber
public class SwordNewSkillFinal1 extends SkillV2FinalSkill implements SkillV2AllowInterruptNormalAttack {
    public static final int FIRST = 6, INTERVAL = 4, COUNT = 8;
    public static final int RETURN_START = FIRST + INTERVAL * COUNT;
    public static final int RETURNED = RETURN_START + 5, FINISH = RETURNED + 6, END = FINISH + 9;

    public static float movementFactor(int elapsed) {
        float t = Math.max(0, Math.min(1, elapsed / (float) FIRST));
        return 1 - t*t*(3 - 2*t);
    }
    private static final int REACH = 12, RADIUS = 5;
    // 回位后释放操作槽，保留独立的挥剑引爆和原有保护时间。
    private static final Map<UUID, Dance> finishing = new HashMap<>();

    public SwordNewSkillFinal1(Component name, int cooldown, int mana, int profession, int type, int serial) {
        super(name, cooldown, mana, profession, type, serial);
    }

    // 使用剑术预留的横斩图标。
    @Override public String getTexture0Url() { return "skills/v2/sword/sword1_1_0"; }
    @Override public String getTexture1Url() { return "skills/v2/sword/sword1_1"; }
    @Override protected int getEachLevelExManaCost() { return 10; }

    private static boolean visible(Player p, Mob mob) {
        return mob.isAlive() && mob.level() == p.level() && Compute.isWraqMob(mob)
                && p.distanceToSqr(mob) <= REACH * REACH && p.hasLineOfSight(mob);
    }

    private static Mob pick(Player p) {
        return EntityQueryUtil.getPlayerRayMobList(p, .25, 1.5, REACH).stream()
                .filter(m -> visible(p, m)).min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
    }

    @Override protected boolean canRelease(Player p) {
        return super.canRelease(p) && meetsPreviewConditions(p);
    }

    @Override protected boolean meetsPreviewConditions(Player p) {
        return p.isAlive() && !p.isPassenger() && !p.isFallFlying()
                && p.getMainHandItem().getItem() instanceof SwordAttribute && pick(p) != null;
    }

    @Override protected void releaseOperation(Player p) {
        Mob target = pick(p);
        if (target == null) return;
        int level = getPlayerSkillLevel(p);
        Dance dance = new Dance(p, target, (1 + .1 * level) * (1 + getEnhanceRate(p)), Tick.get());
        if (DelayOperationWithAnimation.addToQueue(dance)) {
            clearPendingCast(p);
            dance.sync(BLADE_START, 0);
            dance.sound(SoundEvents.TRIDENT_THROW, .78f);
        }
    }

    private static Dance current(Player p) {
        if (p.level().isClientSide) return null;
        var op = DelayOperationWithAnimation.playerCurrentOperationMap.get(Name.get(p));
        return op instanceof Dance d && d.owner == p ? d : null;
    }

    public static boolean active(Player p) {
        Dance d = current(p);
        if (d == null && !p.level().isClientSide) d = finishing.get(p.getUUID());
        return d != null && d.owner == p && Tick.get() - d.start < END;
    }

    public static boolean locksActions(Player p) {
        Dance d = current(p);
        return d != null && Tick.get() - d.start < RETURNED;
    }

    private static final class Dance extends DelayOperationWithAnimation {
        final Player owner;
        final Level world;
        Vec3 anchor;
        final ItemStack weapon;
        final int start;
        final double multiplier;
        Mob target;
        Vec3 center;
        int next;

        Dance(Player p, Mob mob, double multiplier, int start) {
            super("blade_dance", start + RETURNED, start + RETURNED, p);
            owner = p;
            anchor = p.position();
            weapon = p.getMainHandItem();
            world = p.level();
            target = mob;
            center = mob.getBoundingBox().getCenter();
            this.start = start;
            this.multiplier = multiplier;
        }

        @Override public void trig() {
            finishing.put(owner.getUUID(), this);
        }

        void sync(SkillVisualS2CPacket.Kind kind, int index) {
            new SkillVisualS2CPacket(kind, owner.getId(), anchor, center, RADIUS, index).send(owner);
        }

        void sound(net.minecraft.sounds.SoundEvent sound, float pitch) {
            world.playSound(null, center.x, center.y, center.z, sound, SoundSource.PLAYERS, 1, pitch);
        }

        void update(ServerPlayer p) {
            int age = Tick.get() - start;
            boolean returning = age < RETURNED;
            if (!p.isAlive() || world != p.level() || p.getMainHandItem() != weapon || p.isPassenger()
                    || returning && p.position().distanceToSqr(anchor) > 4) {
                finishing.remove(p.getUUID(), this);
                if (playerCurrentOperationMap.remove(Name.get(p), this)) {
                    animationList.remove(this);
                    sendAnimation(p, ANIMATION_NONE, 0, 1);
                }
                sync(BLADE_END, 0);
                return;
            }
            // 起势时跟随玩家实际移动，第一刀才锁定回位点，避免每 tick 传送拉回。
            if (next == 0) anchor = p.position();
            if (age < FIRST) {
                float factor = movementFactor(age);
                p.setDeltaMovement(p.getDeltaMovement().multiply(factor, 1, factor));
                return;
            }
            if (returning) {
                p.setDeltaMovement(Vec3.ZERO);
                if (p.position().distanceToSqr(anchor) > .0025)
                    p.connection.teleport(anchor.x, anchor.y, anchor.z, p.getYRot(), p.getXRot());
            }
            if (next > COUNT || age < (next == COUNT ? FINISH : FIRST + next * INTERVAL)) return;

            if (target != null && visible(p, target)) center = target.getBoundingBox().getCenter();
            else if (next < COUNT) {
                target = victims().stream().filter(m -> visible(p, m))
                        .min(Comparator.comparingDouble(m -> m.distanceToSqr(center))).orElse(null);
                if (target != null) center = target.getBoundingBox().getCenter();
            }
            boolean last = next == COUNT;
            sync(BLADE_HIT, next);
            sound(last ? SoundEvents.ANVIL_LAND : SoundEvents.PLAYER_ATTACK_SWEEP, last ? 1.6f : .82f + .11f * next);
            next++;
            for (Mob mob : victims()) {
                AttackEvent.skillAttack(mob, p, (last ? 3.6 : .8) * multiplier,
                        AttackEvent.judgeCrit(p, mob, false), last ? 1 : .25);
            }
        }

        List<Mob> victims() {
            return world.getEntitiesOfClass(Mob.class, new AABB(center, center).inflate(RADIUS),
                    m -> m.isAlive() && Compute.isWraqMob(m) && owner.hasLineOfSight(m)
                            && m.getBoundingBox().getCenter().distanceToSqr(center) <= RADIUS * RADIUS);
        }
    }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        Dance d = current(p);
        if (d == null) d = finishing.get(p.getUUID());
        if (d != null && (d.owner != p || Tick.get() - d.start >= END)) {
            finishing.remove(p.getUUID(), d);
            return;
        }
        if (d != null) d.update(p);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void protect(LivingAttackEvent e) {
        if (e.getEntity() instanceof Player p && active(p) && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY))
            e.setCanceled(true);
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        finishing.remove(event.getEntity().getUUID());
        if (current(event.getEntity()) != null) DelayOperationWithAnimation.remove(event.getEntity());
    }

    @Override protected List<Component> getSkillDescription(int level) {
        return List.of(Te.s("锁定前方12格内的敌人，对其周围5格内的敌人连续斩击8次。"),
                Te.s("每段造成", getRateDescription(.8, .08, level, CustomStyle.styleOfPower),
                        "伤害，附带25%效能的攻击特效。"),
                Te.s("回位后向右挥剑引爆剑痕，造成", getRateDescription(3.6, .36, level, CustomStyle.styleOfPower),
                        "伤害，附带完整攻击特效。"),
                Te.s("每段独立判定暴击。目标死亡时优先转向附近的敌人。"),
                Te.s("施法期间无敌，起势时逐渐停下，回位后即可移动、普攻或释放其他技能。"));
    }
}
