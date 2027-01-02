package fun.wraq.process.system.teamInstance.instances.blackCastle;

import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.struct.MobShield;
import fun.wraq.entities.entities.skinmob.VmdSkinMonster;
import fun.wraq.networking.ModNetworking;
import fun.wraq.process.func.StableAttributesModifier;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.system.skill.skillv2.SkillFlight;
import fun.wraq.process.system.skill.skillv2.network.SkillVisualS2CPacket;
import fun.wraq.process.system.skill.skillv2.network.SkillVisualS2CPacket.Kind;
import fun.wraq.process.system.skill.skillv2.sword.SwordNewSkillFinal1;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

final class CastleLordFight {
    private static final String SUPPORT = "castle_lord_support";
    private static final double ARROW_RADIUS = .55;
    private final ServerBossEvent bar;
    private CastleLordStatus lastStatus;
    private final VmdSkinMonster lord;
    private final Set<Player> players;
    private final Set<Player> dashed = new HashSet<>();
    private int mages = -1, guards = -1;
    private int phase = 1, age, nextAttack, release = -1;
    private Vec3 arrow, arrowEnd;
    private int dashTicks;
    private Vec3 dash;
    private boolean dancePending, danceUsed;
    private int danceAge = -1;
    private Vec3 center;
    private Player danceTarget;

    CastleLordFight(VmdSkinMonster lord, Set<Player> players) {
        this.lord = lord;
        this.players = players;
        bar = new ServerBossEvent(lord.getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    }

    void syncBar() {
        bar.setProgress(lord.getHealth() / lord.getMaxHealth());
        long castEnd = release < 0 ? 0 : lord.level().getGameTime() + release - age;
        CastleLordStatus status = new CastleLordStatus(bar.getId(), mages, guards, phase, castEnd);
        for (ServerPlayer viewer : Set.copyOf(bar.getPlayers())) {
            if (!players.contains(viewer) || !viewer.isAlive() || viewer.level() != lord.level())
                bar.removePlayer(viewer);
        }
        for (Player player : players) {
            if (!(player instanceof ServerPlayer viewer) || !viewer.isAlive() || viewer.level() != lord.level()) continue;
            boolean joined = !bar.getPlayers().contains(viewer);
            if (joined) bar.addPlayer(viewer);
            if (joined || !status.equals(lastStatus)) ModNetworking.sendToClient(status, viewer);
        }
        lastStatus = status;
    }

    boolean controls(Mob mob) {
        return mob == lord;
    }

    // 普通护盾已在伤害主流程中结算。跨阶段的一击只有越过阈值的部分能消耗新盾。
    double phaseDamage(double damage) {
        double health = lord.getHealth();
        double remaining = damage;
        while (phase < 3) {
            double threshold = lord.getMaxHealth() * (phase == 1 ? .66 : .33);
            if (health - remaining > threshold) break;
            double toBoundary = Math.max(0, health - threshold);
            health -= toBoundary;
            phase++;
            release = -1;
            lord.clearAction();
            lord.setItemSlot(EquipmentSlot.MAINHAND, (phase == 2 ? ModItems.CASTLE_BOW
                    : ModItems.CASTLE_SWORD).get().getDefaultInstance());
            lord.playSound(SoundEvents.SHIELD_BLOCK, 1, .7f);
            MobShield.providePercentShield(lord, Integer.MAX_VALUE, .5);
            remaining = MobShield.absorbDamage(lord, remaining - toBoundary);
            nextAttack = age;
        }
        if (!danceUsed && health - remaining <= lord.getMaxHealth() * .10) dancePending = true;
        return lord.getHealth() - health + remaining;
    }

    void support(int mageCount, int guardCount) {
        if (mages != mageCount) {
            mages = mageCount;
            StableAttributesModifier.addM(lord, StableAttributesModifier.mobHealthRecoverModifier,
                    SUPPORT, CastleLordStatus.HEAL_PER_MAGE * mages, Integer.MAX_VALUE);
        }
        if (guards != guardCount) {
            guards = guardCount;
            StableAttributesModifier.addM(lord, StableAttributesModifier.mobDefenceModifier,
                    SUPPORT, CastleLordStatus.RESIST_PER_GUARD * guards, Integer.MAX_VALUE);
            StableAttributesModifier.addM(lord, StableAttributesModifier.mobManaDefenceModifier,
                    SUPPORT, CastleLordStatus.RESIST_PER_GUARD * guards, Integer.MAX_VALUE);
        }
    }

    private boolean valid(Player player) {
        return player != null && player.level() == lord.level() && player.isAlive()
                && !player.isCreative() && !player.isSpectator() && players.contains(player);
    }

    void tick(int mageCount, int guardCount) {
        if (!lord.isAlive()) return;
        age++;
        support(mageCount, guardCount);
        phaseDamage(0); // 兼容直接修改生命值的效果
        if (arrow != null) flyArrow();
        Player target = lord.getTarget() instanceof Player p && valid(p) ? p : null;
        if (danceAge >= 0) {
            dance();
            return;
        }
        if (dancePending && target != null && lord.hasLineOfSight(target)) {
            dancePending = false;
            danceUsed = true;
            release = -1;
            dashTicks = 0;
            lord.getNavigation().stop();
            lord.setDeltaMovement(Vec3.ZERO);
            danceTarget = target;
            center = target.getBoundingBox().getCenter();
            danceAge = 0;
            lord.playAction("blade_dance");
            visual(Kind.BLADE_START, lord.getId(), lord.position(), center, 5, 0);
            lord.playSound(SoundEvents.TRIDENT_THROW, 1, .78f);
            return;
        }
        if (dashTicks > 0) {
            moveDash();
            return;
        }
        if (target == null) {
            lord.getNavigation().stop();
            if (release >= 0) lord.clearAction();
            release = -1;
            return;
        }
        lord.getLookControl().setLookAt(target, 45, 45);
        if (release >= 0) {
            if (age >= release) {
                release = -1;
                if (phase == 3) {
                    dashTicks = 8;
                    dashed.clear();
                    lord.playAction("sword_new_skill_base3_0");
                    moveDash();
                } else {
                    lord.playAction(phase == 1 ? "mana_new_skill_base1_0" : "heavy_arrow_release");
                    if (phase == 1) fracture(target);
                    else shoot(target);
                }
            }
            return;
        }
        double distance = lord.distanceToSqr(target);
        boolean visible = lord.hasLineOfSight(target);
        int range = phase == 1 ? 20 : phase == 2 ? 32 : 12;
        if (age >= nextAttack && visible && distance <= range * range) {
            lord.getNavigation().stop();
            nextAttack = age + (phase == 2 ? 40 : 60);
            release = age + CastleLordStatus.channelTicks(phase);
            if (phase == 3) {
                // 起手锁定方向，预警期间玩家可侧移躲避。
                dash = target.position().subtract(lord.position()).multiply(1, 0, 1).normalize().scale(1.2);
                lord.playAction("iaijutsu_hold");
                lord.playSound(SoundEvents.TRIDENT_THROW, 1, .65f);
            } else {
                lord.playAction(phase == 1 ? "mana_channel_hold" : "heavy_arrow_hold");
                lord.playSound(phase == 1 ? SoundEvents.EVOKER_PREPARE_ATTACK : SoundEvents.CROSSBOW_LOADING_START, 1, 1);
            }
        } else if (distance > 4 || !visible) {
            if (age % 10 == 0) lord.getNavigation().moveTo(target, 1);
        } else lord.getNavigation().stop();
    }

    private Vec3 endpoint(Vec3 start, Player target, double range) {
        Vec3 direction = target.getBoundingBox().getCenter().subtract(start).normalize();
        return lord.level().clip(new ClipContext(start, start.add(direction.scale(range)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, lord)).getLocation();
    }

    private void fracture(Player target) {
        Vec3 from = lord.getEyePosition();
        Vec3 end = endpoint(from, target, 20);
        lord.playSound(SoundEvents.EVOKER_CAST_SPELL, 1, 1);
        visual(Kind.CASTLE_BEAM, 0, from, end, 0, 9);
        visual(Kind.CASTLE_FRACTURE, 0, from, end, 3, 7);
        for (Player p : Set.copyOf(players)) {
            if (!valid(p) || !lord.hasLineOfSight(p)) continue;
            AABB box = p.getBoundingBox().inflate(1.5);
            if (box.contains(from) || box.clip(from, end).isPresent())
                Damage.causeManaDamageToPlayer(lord, p, 1500);
        }
    }

    private void shoot(Player target) {
        arrow = lord.getEyePosition();
        arrowEnd = endpoint(arrow, target, 36);
        lord.playSound(SoundEvents.ARROW_SHOOT, 1, 1);
        int duration = (int) Math.ceil(arrow.distanceTo(arrowEnd) / SkillFlight.arrowSpeed(ARROW_RADIUS));
        visual(Kind.ARROW, -lord.getId(), arrow, arrowEnd, ARROW_RADIUS, Math.max(1, duration));
    }

    private void flyArrow() {
        Vec3 delta = arrowEnd.subtract(arrow);
        double speed = SkillFlight.arrowSpeed(ARROW_RADIUS);
        Vec3 end = delta.length() <= speed ? arrowEnd : arrow.add(delta.normalize().scale(speed));
        Player hit = null;
        double nearest = Double.MAX_VALUE;
        for (Player p : players) {
            if (!valid(p)) continue;
            AABB box = p.getBoundingBox().inflate(ARROW_RADIUS);
            Vec3 contact = box.contains(arrow) ? arrow : box.clip(arrow, end).orElse(null);
            if (contact != null && arrow.distanceToSqr(contact) < nearest) {
                nearest = arrow.distanceToSqr(contact);
                hit = p;
            }
        }
        arrow = end;
        if (hit != null || arrow.equals(arrowEnd)) stopArrow();
        if (hit != null)
            Damage.causeAttackDamageToPlayer(lord, hit, Damage.afterProjectileResistance(hit, 1500));
    }

    private void stopArrow() {
        if (arrow != null) visual(Kind.STOP, -lord.getId(), arrow, arrow, 0, 0);
        arrow = null;
    }

    private void moveDash() {
        lord.setDeltaMovement(dash.x, lord.getDeltaMovement().y, dash.z);
        AABB path = lord.getBoundingBox().expandTowards(dash).inflate(1);
        for (Player p : Set.copyOf(players)) {
            if (valid(p) && lord.hasLineOfSight(p) && path.intersects(p.getBoundingBox()) && dashed.add(p))
                mixed(p, 700);
        }
        if (--dashTicks == 0) {
            lord.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1);
            for (Player p : Set.copyOf(players)) {
                if (valid(p) && lord.distanceToSqr(p) <= 36 && lord.hasLineOfSight(p) && dashed.add(p))
                    mixed(p, 700);
            }
        }
    }

    private void mixed(Player p, double amount) {
        Damage.causeAttackDamageToPlayer(lord, p, amount);
        if (valid(p)) Damage.causeManaDamageToPlayer(lord, p, amount);
    }

    private void dance() {
        int elapsed = ++danceAge;
        if (elapsed >= SwordNewSkillFinal1.END) {
            visual(Kind.BLADE_END, lord.getId(), lord.position(), center, 5, 0);
            danceAge = -1;
            lord.clearAction();
            nextAttack = age + 10;
            return;
        }
        int offset = elapsed - SwordNewSkillFinal1.FIRST;
        boolean finish = elapsed == SwordNewSkillFinal1.FINISH;
        if (!finish && (offset < 0 || offset % SwordNewSkillFinal1.INTERVAL != 0
                || offset / SwordNewSkillFinal1.INTERVAL >= SwordNewSkillFinal1.COUNT)) return;
        if (valid(danceTarget) && lord.hasLineOfSight(danceTarget) && lord.distanceToSqr(danceTarget) <= 144)
            center = danceTarget.getBoundingBox().getCenter();
        int index = finish ? SwordNewSkillFinal1.COUNT : offset / SwordNewSkillFinal1.INTERVAL;
        visual(Kind.BLADE_HIT, lord.getId(), lord.position(), center, 5, index);
        lord.playSound(finish ? SoundEvents.ANVIL_LAND : SoundEvents.PLAYER_ATTACK_SWEEP, 1, .82f + .1f * index);
        // 八次连斩各 80 + 收尾 360，每种伤害合计 1000。
        for (Player p : Set.copyOf(players)) {
            if (valid(p) && p.getBoundingBox().getCenter().distanceToSqr(center) <= 25 && lord.hasLineOfSight(p))
                mixed(p, finish ? 360 : 80);
        }
    }

    private void visual(Kind kind, int id, Vec3 start, Vec3 end, double size, int duration) {
        ModNetworking.sendToClientsTrackingEntity(new SkillVisualS2CPacket(kind, id, start, end, size, duration), lord);
    }

    void clear() {
        lord.clearAction();
        bar.removeAllPlayers();
        stopArrow();
        if (danceAge >= 0) visual(Kind.BLADE_END, lord.getId(), lord.position(), center, 5, 0);
        MobShield.clearMobShield(lord);
        for (var modifiers : java.util.List.of(StableAttributesModifier.mobHealthRecoverModifier,
                StableAttributesModifier.mobDefenceModifier, StableAttributesModifier.mobManaDefenceModifier)) {
            modifiers.remove(lord);
        }
    }
}
