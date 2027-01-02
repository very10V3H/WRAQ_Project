package fun.wraq.events.mob.instance.instances.element;

import fun.wraq.common.Compute;
import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.registry.ModEntityType;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.items.ItemAndRate;
import fun.wraq.entities.entities.MoonMirror;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.events.mob.instance.NoTeamInstance;
import fun.wraq.events.mob.instance.NoTeamInstanceModule;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.func.guide.Guide;
import fun.wraq.process.func.particle.ParticleProvider;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.gems.GemItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import fun.wraq.projectiles.mana.ManaArrow;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.Rabbit;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class MoonInstance extends NoTeamInstance {

    private static MoonInstance instance;
    public static String mobName = "阿尔忒弥斯";
    public static MoonInstance getInstance() {
        if (instance == null) {
            instance = new MoonInstance(new Vec3(1761, 130, -463), 50, 60, new Vec3(1761, 130, -463),
                    Component.literal(mobName).withStyle(CustomStyle.styleOfMoon));
        }
        return instance;
    }

    public MoonInstance(Vec3 pos, double range, int delayTick, Vec3 armorStandPos, MutableComponent name) {
        super(pos, range, delayTick, armorStandPos, name, 120);
    }

    private int phaseStart = -1;
    private Vec3 dashDirection = Vec3.ZERO;
    private final List<Rabbit> rabbits = new ArrayList<>();
    private final List<ManaArrow> formation = new ArrayList<>();
    private final List<ManaArrow> projectiles = new ArrayList<>();
    private final ServerBossEvent channel = new ServerBossEvent(Te.s("天镜 · 月华法阵", CustomStyle.styleOfMoon),
            BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);

    private static double fraction(Mob mob) {
        return mob.isAlive() ? (double) mob.getHealth() / mob.getMaxHealth() : 0;
    }

    public static boolean isProtectedMirror(Mob mob) {
        if (!(mob instanceof MoonMirror) || instance == null || instance.mobList.size() < 2) return false;
        int index = instance.mobList.indexOf(mob);
        return (index == 0 || index == 1)
                && fraction(instance.mobList.get(1 - index)) - fraction(mob) > .40;
    }

    @Override
    protected boolean mainBossDefeated() {
        return !anyMobAlive();
    }

    @Override
    public void tickModule() {
        if (mobList.size() < 2) return;
        Mob blade = mobList.get(0);
        Mob staff = mobList.get(1);
        if (!anyMobAlive()) {
            clearSummons();
            return;
        }
        List<Player> nearby = getNearPlayers(blade.level()).stream()
                .filter(p -> p.isAlive() && !p.isSpectator() && !p.isRemoved()
                        && Compute.getHorizonDistance(p.position(), pos) < range).toList();
        if (nearby.isEmpty()) {
            cancelChannel();
            return;
        }
        int tick = Tick.get() - spawnTick;
        if (phaseStart < 0 && fraction(blade) <= .5 && fraction(staff) <= .5) {
            phaseStart = tick;
            summonRabbits(closest(blade.isAlive() ? blade : staff, nearby));
        }
        projectiles.removeIf(ManaArrow::isRemoved);
        for (int i = 0; i < 2; i++) {
            Mob mirror = mobList.get(i);
            if (!mirror.isAlive()) continue;
            ServerBossEvent bar = bossInfoList.get(i);
            boolean guarded = isProtectedMirror(mirror);
            BossEvent.BossBarColor color = guarded ? BossEvent.BossBarColor.WHITE :
                    i == 0 ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.BLUE;
            if (bar.getColor() != color) {
                bar.setColor(color);
                bar.setName(guarded ? Te.s(mirror.getDisplayName(), " · 免疫", ChatFormatting.WHITE)
                        : mirror.getDisplayName());
            }
        }
        if (blade.isAlive()) tickBlade(blade, closest(blade, nearby), nearby, tick);
        if (staff.isAlive()) tickStaff(staff, closest(staff, nearby), nearby, tick);
        else cancelChannel();
        if (phaseStart >= 0) tickRabbits(nearby, tick - phaseStart);
    }

    private static Player closest(Mob mob, List<Player> nearby) {
        return nearby.stream().min(Comparator.comparingDouble(p -> mob.distanceToSqr(p))).orElseThrow();
    }

    private static Vec3 horizontal(Vec3 direction) {
        Vec3 flat = direction.multiply(1, 0, 1);
        return flat.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : flat.normalize();
    }

    private static boolean supported(Level level, Vec3 pos) {
        var feet = net.minecraft.core.BlockPos.containing(pos);
        for (int i = 1; i <= 10; i++) {
            var state = level.getBlockState(feet.below(i));
            if (!state.isAir() && !state.is(net.minecraft.world.level.block.Blocks.BARRIER)) return true;
        }
        return false;
    }

    private Vec3 lastSupported;

    private void recoverSky(Mob mob, Vec3 anchor) {
        Level level = mob.level();
        Vec3 start = mob.position();
        if (supported(level, start)) {
            lastSupported = start;
            return;
        }
        if (lastSupported != null && supported(level, lastSupported)
                && level.noCollision(mob, mob.getBoundingBox().move(lastSupported.subtract(start)))) {
            mob.setPos(lastSupported);
            return;
        }
        // 玩家在高处开启挑战时，同时检查场地的常规高度。
        for (int i = 0; i <= 32; i++) {
            Vec3 point = start.lerp(anchor, i / 32d);
            for (Vec3 candidate : List.of(point, new Vec3(point.x, 130, point.z), new Vec3(point.x, 127.5, point.z))) {
                if (supported(level, candidate)
                        && level.noCollision(mob, mob.getBoundingBox().move(candidate.subtract(start)))) {
                    mob.setPos(candidate);
                    lastSupported = candidate;
                    return;
                }
            }
        }
    }

    private void fly(Mob mob, Player target, Vec3 destination, double speed) {
        if (mob instanceof MoonMirror sky && sky.isSky()) recoverSky(mob, target.position().add(0, 1, 0));
        Vec3 delta = destination.subtract(mob.position());
        mob.setDeltaMovement(Vec3.ZERO);
        Vec3 step = delta.normalize().scale(Math.min(speed, delta.length()));
        Vec3 from = mob.position();
        if (mob instanceof MoonMirror mirror && mirror.isSky()) {
            // Slide along the rim instead of crossing a gap.
            for (float angle : new float[]{0, .7854f, -.7854f, 1.5708f, -1.5708f}) {
                Vec3 candidate = step.yRot(angle);
                if (!supported(mob.level(), from.add(candidate))) continue;
                mob.move(MoverType.SELF, candidate);
                if (!supported(mob.level(), mob.position())) mob.setPos(from);
                break;
            }
        } else mob.move(MoverType.SELF, step);
        mob.lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
        mob.setYBodyRot(mob.getYRot());
        mob.setYHeadRot(mob.getYRot());
    }

    private void tickBlade(Mob blade, Player target, List<Player> nearby, int tick) {
        Vec3 hover = target.position().add(0, 1, 0);
        Vec3 away = horizontal(blade.position().subtract(hover));
        if (phaseStart < 0) {
            fly(blade, target, hover.add(away.scale(1.55)), .38);
            if (tick % 20 == 0) {
                for (Player p : nearby) {
                    Vec3 pull = blade.position().subtract(p.position()).multiply(1, 0, 1);
                    if (pull.lengthSqr() <= 4) continue;
                    Vec3 impulse = pull.normalize().scale(.28);
                    p.push(impulse.x, .04, impulse.z);
                    p.hurtMarked = true;
                }
                if (blade.distanceToSqr(target) < 9) {
                    ((MoonMirror) blade).attackPose();
                    blade.swing(InteractionHand.MAIN_HAND);
                    Damage.causeAttackDamageToPlayer(blade, target, MobAttributes.attackDamage(blade));
                }
            }
            return;
        }
        int cycle = (tick - phaseStart) % 80;
        if (cycle < 60) {
            fly(blade, target, hover.add(away.yRot(.045f).scale(9)), .49);
            dashDirection = hover.subtract(blade.position()).normalize();
        } else {
            Vec3 from = blade.position();
            Vec3 to = from.add(dashDirection.scale(1.12));
            fly(blade, target, to, 1.12);
            ParticleProvider.createLineEffectParticle(blade.level(), 6, from.add(0, .9, 0),
                    blade.position().add(0, .9, 0), CustomStyle.styleOfMoon);
            if (cycle == 60) {
                dashHits.clear();
                ((MoonMirror) blade).attackPose();
                blade.swing(InteractionHand.MAIN_HAND);
            }
            for (Player p : nearby) {
                if (blade.distanceToSqr(p) < 5 && dashHits.add(p.getUUID())) {
                    Damage.causeAttackDamageToPlayer(blade, p, 1650);
                }
            }
        }
    }

    private final Set<UUID> dashHits = new HashSet<>();

    private void tickStaff(Mob staff, Player target, List<Player> nearby, int tick) {
        Vec3 hover = target.position().add(0, 1, 0);
        Vec3 behind = horizontal(staff.position().subtract(hover));
        int cycle = phaseStart < 0 ? -1 : (tick - phaseStart) % 100;
        boolean charging = cycle >= 0 && cycle < 60;
        staff.setAggressive(charging);
        fly(staff, target, charging ? staff.position() : hover.add(behind.yRot(-.018f).scale(11)), .21);
        if (phaseStart < 0) {
            if (tick % 20 == 0) {
                ((MoonMirror) staff).attackPose();
                staff.swing(InteractionHand.MAIN_HAND);
                shoot(staff, staff.getEyePosition(), target, false);
            }
            return;
        }
        if (cycle == 0) {
            cancelChannel();
            Vec3 right = new Vec3(-behind.z, 0, behind.x);
            Vec3 origin = staff.getEyePosition().add(behind.scale(1.35));
            for (int i = 0; i < 6; i++) {
                double angle = Math.PI * i / 5;
                Vec3 point = origin.add(right.scale(3.6 * Math.cos(angle))).add(0, 3.2 * Math.sin(angle), 0);
                ManaArrow orb = orb(staff, point, true);
                staff.level().addFreshEntity(orb);
                formation.add(orb);
            }
        }
        if (charging && !formation.isEmpty()) {
            channel.setProgress((cycle + 1) / 60f);
            for (Player p : nearby) channel.addPlayer((ServerPlayer) p);
            for (ServerPlayer p : List.copyOf(channel.getPlayers())) {
                if (!nearby.contains(p)) channel.removePlayer(p);
            }
        } else if (cycle == 60) {
            ((MoonMirror) staff).attackPose();
            staff.swing(InteractionHand.MAIN_HAND);
            for (ManaArrow orb : formation) shoot(staff, orb.position(), target, true);
            cancelChannel();
        }
    }

    private ManaArrow orb(Mob staff, Vec3 point, boolean large) {
        ManaArrow orb = new ManaArrow(ModEntityType.NEW_ARROW.get(), staff, staff.level(), 1);
        orb.setStyle(CustomStyle.styleOfMoon.getColor().getValue());
        orb.setMobDamage(large ? 440 : 820, MobAttributes.defencePenetration(staff), MobAttributes.defencePenetration0(staff));
        orb.setNoGravity(true);
        orb.setPos(point);
        if (large) orb.setLargeMoonOrb();
        return orb;
    }

    private void shoot(Mob staff, Vec3 point, Player target, boolean large) {
        ManaArrow orb = orb(staff, point, large);
        orb.setDeltaMovement(target.getBoundingBox().getCenter().subtract(point).normalize().scale(large ? 1.08 : .85));
        staff.level().addFreshEntity(orb);
        projectiles.add(orb);
    }

    private void summonRabbits(Player target) {
        for (int i = 0; i < 4; i++) {
            Rabbit rabbit = new Rabbit(EntityType.RABBIT, target.level());
            rabbit.setVariant(Rabbit.Variant.WHITE);
            rabbit.setNoAi(true);
            rabbit.setNoGravity(true);
            rabbit.setPersistenceRequired();
            MobSpawn.setMobCustomName(rabbit, Te.s("玉兔", CustomStyle.styleOfMoon), level);
            MobSpawn.MobBaseAttributes.setMobBaseAttributes(rabbit, level,
                    new MobAttributes(240, 85, 85, 0, 0, .1, 20, 0, 4800, .3));
            rabbit.moveTo(target.position().add(new Vec3(4, .4, 0).yRot(i * 1.5707964f)));
            target.level().addFreshEntity(rabbit);
            rabbits.add(rabbit);
        }
    }

    private void tickRabbits(List<Player> nearby, int elapsed) {
        for (int i = 0; i < rabbits.size(); i++) {
            Rabbit rabbit = rabbits.get(i);
            if (!rabbit.isAlive()) continue;
            Player target = closest(rabbit, nearby);
            int hop = (elapsed + 10 * i) % 40;
            if (hop < 20) {
                fly(rabbit, target, target.position().add(0, .9 * Math.sin(hop * Math.PI / 20), 0), .33);
            } else if (hop == 20 && rabbit.distanceToSqr(target) < 4) {
                Damage.causeAttackDamageToPlayer(rabbit, target, 240);
            }
        }
    }

    private void cancelChannel() {
        channel.removeAllPlayers();
        formation.forEach(ManaArrow::discard);
        formation.clear();
    }

    private void clearSummons() {
        cancelChannel();
        projectiles.forEach(ManaArrow::discard);
        projectiles.clear();
        rabbits.forEach(Rabbit::discard);
        rabbits.clear();
        dashHits.clear();
        dashDirection = Vec3.ZERO;
        phaseStart = -1;
    }

    @Override
    public void reset(int tick, boolean removeMob) {
        clearSummons();
        super.reset(tick, removeMob);
    }

    @Override
    public Map<String, Component> getAttributeProfiles() {
        return Map.of(
                "attack", Te.s("阿尔忒弥斯 - 明镜", CustomStyle.styleOfMoon),
                "mana", Te.s("阿尔忒弥斯 - 天镜", CustomStyle.styleOfMoon)
        );
    }

    @Override
    public MobAttributes getMainMobAttributes() {
        double maxHealth = 96000 * (1 + 0.75 * (Math.max(1, players.size()) - 1));
        return new MobAttributes(1200, 190, 190, 0.2, 1, 0.30, 55, 0, maxHealth, 0.35);
    }

    @Override
    public void summonModule(Level level) {
        MoonMirror attackMob = new MoonMirror(ModEntityType.MOON_MIRROR.get(), level);
        Style style = CustomStyle.styleOfMoon;
        MobSpawn.setMobCustomName(attackMob, Component.literal("阿尔忒弥斯 - 明镜").withStyle(style), this.level);
        applyBossAttributes(attackMob, "attack", this.level, getMainMobAttributes());
        attackMob.setHealth(attackMob.getMaxHealth());
        attackMob.setItemSlot(EquipmentSlot.HEAD, ModItems.MOB_ARMOR_MOON_ATTACK.get().getDefaultInstance());
        attackMob.setItemSlot(EquipmentSlot.CHEST, ModItems.MOB_ARMOR_MOON_CHEST.get().getDefaultInstance());
        attackMob.setItemSlot(EquipmentSlot.LEGS, ModItems.MOB_ARMOR_MOON_LEGGINGS.get().getDefaultInstance());
        attackMob.setItemSlot(EquipmentSlot.FEET, ModItems.MOB_ARMOR_MOON_BOOTS.get().getDefaultInstance());
        attackMob.setItemSlot(EquipmentSlot.OFFHAND, ModItems.MOON_SHIELD.get().getDefaultInstance());
        attackMob.setItemSlot(EquipmentSlot.MAINHAND, ModItems.MOON_KNIFE.get().getDefaultInstance());
        attackMob.moveTo(1747.5, players.isEmpty() ? 127.5 : players.iterator().next().getY() + 1, -491.5);
        attackMob.setTarget(players.stream().findFirst().orElse(null));
        level.addFreshEntity(attackMob);
        mobList.add(attackMob);
        ServerBossEvent serverBossEvent = (ServerBossEvent) (new ServerBossEvent(attackMob.getDisplayName(),
                BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS)).setDarkenScreen(true);
        getNearPlayers(level).forEach(player -> {
            serverBossEvent.addPlayer((ServerPlayer) player);
        });
        bossInfoList.add(serverBossEvent);
        MoonMirror manaMob = new MoonMirror(ModEntityType.MOON_MIRROR.get(), level);
        manaMob.setSky(true);
        MobSpawn.setMobCustomName(manaMob, Component.literal("阿尔忒弥斯 - 天镜").withStyle(style), this.level);
        applyBossAttributes(manaMob, "mana", this.level, getMainMobAttributes());
        manaMob.setHealth(manaMob.getMaxHealth());
        manaMob.setItemSlot(EquipmentSlot.HEAD, ModItems.MOB_ARMOR_MOON_MANA.get().getDefaultInstance());
        manaMob.setItemSlot(EquipmentSlot.CHEST, ModItems.MOB_ARMOR_MOON_CHEST.get().getDefaultInstance());
        manaMob.setItemSlot(EquipmentSlot.LEGS, ModItems.MOB_ARMOR_MOON_LEGGINGS.get().getDefaultInstance());
        manaMob.setItemSlot(EquipmentSlot.FEET, ModItems.MOB_ARMOR_MOON_BOOTS.get().getDefaultInstance());
        manaMob.setItemSlot(EquipmentSlot.MAINHAND, ModItems.MOON_SCEPTRE.get().getDefaultInstance());
        manaMob.moveTo(1773.5, attackMob.getY(), -498.5);
        lastSupported = null;
        recoverSky(manaMob, attackMob.position());
        manaMob.setTarget(players.stream().findFirst().orElse(null));
        level.addFreshEntity(manaMob);
        mobList.add(manaMob);
        ServerBossEvent serverBossEvent1 = (ServerBossEvent) (new ServerBossEvent(manaMob.getDisplayName(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS)).setDarkenScreen(true);
        getNearPlayers(level).forEach(player -> {
            serverBossEvent1.addPlayer((ServerPlayer) player);
        });
        bossInfoList.add(serverBossEvent1);
        MobSpawn.setCanNotAddSlowDownOrImprison(attackMob);
        MobSpawn.setCanNotAddSlowDownOrImprison(manaMob);
    }

    @Override
    public void exReward(Player player) {
        Guide.trigV2(player, Guide.StageV2.MOON_BOSS);
    }

    @Override
    public boolean allowReward(Player player) {
        return NoTeamInstanceModule.getPlayerAllowReward(player, NoTeamInstanceModule.AllowRewardKey.moon);
    }

    @Override
    public Component allowRewardCondition() {
        return Component.literal("需要至少").withStyle(ChatFormatting.WHITE).
                append(Component.literal("锻造").withStyle(ChatFormatting.GRAY)).
                append(Component.literal("过").withStyle(ChatFormatting.WHITE)).
                append(Component.literal("1件").withStyle(ChatFormatting.AQUA)).
                append(Component.literal("魔王武器").withStyle(CustomStyle.styleOfDemon)).
                append(Component.literal("，方能获取奖励。").withStyle(ChatFormatting.WHITE));
    }

    public List<ItemAndRate> getRewardList() {
        return List.of(new ItemAndRate(ModItems.MOON_LOOT.get(), 2),
                new ItemAndRate(GemItems.MOON_ATTACK_GEM.get(), 0.02),
                new ItemAndRate(GemItems.MOON_MANA_GEM.get(), 0.02),
                new ItemAndRate(ModItems.WORLD_SOUL_2.get(), 0.25),
                new ItemAndRate(ModItems.GOLD_COIN_BAG.get(), 0.1));
    }

    @Override
    public String getKillCountDataKey() {
        return "MoonBoss";
    }

    @Override
    public List<Component> getIntroduction() {
        List<Component> components = new ArrayList<>();
        Style style = CustomStyle.styleOfMoon;
        components.add(Te.s("双镜", style, " 飞行作战，生命比例落后超过40个百分点的一方免疫伤害。"));
        components.add(Te.s("明镜", style, " 每秒牵引附近玩家，近身以月刀攻击。"));
        components.add(Te.s("天镜", style, " 每秒发射一枚法球，造成820魔法伤害。"));
        components.add(Te.s("月蚀", style, " 双镜生命均降至50%时召唤4只玉兔，进入第二阶段。"));
        components.add(Te.s("明镜", style, " 每4秒突袭，命中造成1650物理伤害。"));
        components.add(Te.s("天镜", style, " 每5秒引导3秒，齐射6枚法球，每枚造成440魔法伤害。"));
        return components;
    }

    @Override
    public int getRewardNeedCount() {
        return 2;
    }

    @Override
    public int getRewardNum() {
        return 2;
    }

    @Override
    public java.util.List<fun.wraq.common.util.items.ItemAndRate> getFirstClearRewards() {
        return java.util.List.of();
    }
}
