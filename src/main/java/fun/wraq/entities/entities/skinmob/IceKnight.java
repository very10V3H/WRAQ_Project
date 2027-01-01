package fun.wraq.entities.entities.skinmob;

import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.registry.ModEntityType;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.struct.MobShield;
import fun.wraq.events.mob.instance.instances.element.IceInstance;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.render.mobEffects.ModEffects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.EnumSet;

/** AI-Generated, 2026-12-18 */
public final class IceKnight extends VmdSkinMonster {
    public static final String FROST_CAST = "ice_knight_frost_cast";
    public static final double SKILL_RANGE = 50.0;
    public static final int CHANNEL = 60, WAVE_INTERVAL = 12, WAVES = 5, CHILL = 100;
    public static final int STORM_END = CHANNEL + WAVE_INTERVAL * WAVES;
    private static final EntityDataAccessor<Long> STORM_START =
            SynchedEntityData.defineId(IceKnight.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> CHALLENGER =
            SynchedEntityData.defineId(IceKnight.class, EntityDataSerializers.INT);
    private boolean stormUsed;
    private Vec3 stormOrigin;

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(STORM_START, -1L);
        entityData.define(CHALLENGER, -1);
    }

    public void setChallenger(Player player) {
        entityData.set(CHALLENGER, player.getId());
    }

    public boolean canAffect(Player player) {
        int challenger = entityData.get(CHALLENGER);
        return challenger == -1 || challenger == player.getId();
    }

    public int stormAge() {
        long start = entityData.get(STORM_START);
        return start < 0 || !isAlive() ? -1 : (int) Math.max(0, level().getGameTime() - start);
    }

    private void beginStorm() {
        stormUsed = true;
        stormOrigin = position();
        entityData.set(STORM_START, level().getGameTime());
        // Immediately run stop() on the growing icicle and any pending staff cast.
        for (Goal.Flag flag : Goal.Flag.values()) goalSelector.disableControlFlag(flag);
        goalSelector.getRunningGoals().forEach(goal -> goal.stop());
        cancelDelayedAction();
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        setXRot(0);
        playAction("ice_knight_storm");
    }

    @Override
    public void travel(Vec3 direction) {
        if (stormOrigin == null) {
            super.travel(direction);
            if (hasRestriction() && !level().isClientSide) {
                // 冰面上即使导航已结束也会滑行。只消除向外的惯性，保留切向走位和竖直速度。
                var center = getRestrictCenter();
                double x = getX() - center.getX(), z = getZ() - center.getZ();
                double distanceSq = x * x + z * z;
                double edge = getRestrictRadius() + 2;
                Vec3 velocity = getDeltaMovement();
                double outward = velocity.x * x + velocity.z * z;
                if (distanceSq >= edge * edge && outward > 0) {
                    setDeltaMovement(velocity.subtract(x * outward / distanceSq, 0, z * outward / distanceSq));
                }
            }
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        setPos(stormOrigin.x, stormOrigin.y, stormOrigin.z);
    }

    @Override
    public void tick() {
        int age = stormAge();
        if (stormOrigin != null && level() instanceof ServerLevel server) {
            if (age < 0 || age >= STORM_END) {
                stormOrigin = null;
                entityData.set(STORM_START, -1L);
                for (Goal.Flag flag : Goal.Flag.values()) goalSelector.enableControlFlag(flag);
                clearAction();
            } else if (age < CHANNEL) {
                if (age % 10 == 0) {
                    server.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                            SoundSource.HOSTILE, 3.2F, 0.7F + age * 0.02F);
                }
                if (age == 50) server.playSound(null, blockPosition(), SoundEvents.ELYTRA_FLYING,
                        SoundSource.HOSTILE, 3.2F, 1.5F);
            } else if ((age - CHANNEL) % WAVE_INTERVAL == 0) {
                wave(server, age == CHANNEL);
            }
        }
        super.tick();
    }

    private void wave(ServerLevel server, boolean first) {
        if (first) server.playSound(null, blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 3.2F, 0.65F);
        server.playSound(null, blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 3.2F, 0.55F);
        for (Player player : java.util.List.copyOf(server.players())) {
            if (!isAlive()) break;
            if (!canAffect(player) || !player.isAlive() || player.isCreative() || player.isSpectator()
                    || player.distanceToSqr(stormOrigin) > SKILL_RANGE * SKILL_RANGE) continue;
            if (first) player.addEffect(new MobEffectInstance(ModEffects.ICE_KNIGHT_CHILL.get(),
                    CHILL, 0, false, false, false));
            Damage.causeManaDamageToPlayer(this, player, 2500.0 / WAVES);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("IceStormUsed", stormUsed);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        stormUsed = tag.getBoolean("IceStormUsed");
    }

    private boolean frostShieldUsed;

    @Override
    public void setHealth(float health) {
        float previousHealth = getHealth();
        super.setHealth(health);
        if (!stormUsed && level() instanceof ServerLevel && isAddedToWorld()
                && isAlive() && previousHealth > getMaxHealth() * 0.5F && getHealth() <= getMaxHealth() * 0.5F) {
            beginStorm();
        }
        // 在受击结算时立刻生效，同一 tick 的后续攻击也会先扣盾。
        if (!frostShieldUsed && level() instanceof ServerLevel && isAddedToWorld()
                && isAlive() && getHealth() < getMaxHealth() * 0.25F) {
            frostShieldUsed = true;
            MobShield.providePercentShield(this, Integer.MAX_VALUE, 0.4);
        }
    }

    public IceKnight(EntityType<? extends IceKnight> type, Level level) {
        super(type, level);
        setSkinFile("ice_knight_cirno");
        setItemSlot(EquipmentSlot.MAINHAND, ModItems.ICE_SCEPTRE.get().getDefaultInstance());
    }

    public static MobAttributes bossAttributes(int participants) {
        double maxHealth = 25000 * (1 + 0.75 * (Math.max(1, participants) - 1));
        return new MobAttributes(700, 100, 100, 0, 0, 0.3, 50, 0, maxHealth, 0.3, 100, 0);
    }

    @Override
    protected String defaultDisplayName() {
        return IceInstance.mobName;
    }

    @Override
    protected int defaultLevel() {
        return 60;
    }

    @Override
    protected MobAttributes defaultMobAttributes() {
        return bossAttributes(1);
    }

    public float frostAimOffset(float partialTick, float armPitch) {
        return getViewXRot(partialTick) * Mth.DEG_TO_RAD * Mth.clamp(-armPitch / Mth.HALF_PI, 0, 1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FrostCastGoal());
        goalSelector.addGoal(2, new PlainieKiteGoal(this));
        goalSelector.addGoal(4, new PlainieManaGoal(this, () -> MobAttributes.attackDamage(this), CustomStyle.styleOfIce));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true,
                entity -> entity instanceof Player player && canAffect(player)));
    }

    /** AI-Generated, 2026-12-18 */
    private final class FrostCastGoal extends Goal {
        private long nextCast;
        private Player target;
        private FrostIcicle icicle;

        private FrostCastGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
            nextCast = level().getGameTime() + Tick.s(3);
        }

        @Override
        public boolean canUse() {
            if (!(level() instanceof ServerLevel server) || server.getGameTime() < nextCast) {
                return false;
            }
            target = server.players().stream()
                    .filter(IceKnight.this::canAffect)
                    .filter(player -> player.isAlive() && !player.isCreative() && !player.isSpectator())
                    .filter(player -> distanceToSqr(player) <= SKILL_RANGE * SKILL_RANGE)
                    .min(Comparator.comparingDouble(IceKnight.this::distanceToSqr)).orElse(null);
            return target != null;
        }

        @Override
        public void start() {
            nextCast = level().getGameTime() + Tick.s(3);
            getNavigation().stop();
            cancelDelayedAction();
            icicle = ModEntityType.FROST_ICICLE.get().create(level());
            if (icicle != null) {
                icicle.prepare(IceKnight.this, target);
                if (level().addFreshEntity(icicle)) {
                    playAction(FROST_CAST);
                } else {
                    icicle = null;
                }
            }
        }

        @Override
        public boolean canContinueToUse() {
            return icicle != null && icicle.isAlive() && icicle.isGrowing();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (icicle == null || !(level() instanceof ServerLevel server)) {
                return;
            }
            Vec3 aim = target.position().subtract(position());
            aim = new Vec3(aim.x, icicle.getY() - getEyeY(), aim.z);
            float yaw = (float) (Mth.atan2(aim.z, aim.x) * Mth.RAD_TO_DEG) - 90.0F;
            float pitch = (float) (-Mth.atan2(aim.y, aim.horizontalDistance()) * Mth.RAD_TO_DEG);
            setYRot(yaw);
            setYBodyRot(yaw);
            setYHeadRot(yaw);
            setXRot(pitch);
            getLookControl().setLookAt(target.getX(), icicle.getY(), target.getZ(), 180, 180);
            server.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.35, getZ(),
                    9, 0.38, 0.22, 0.38, 0.035);
        }

        @Override
        public void stop() {
            if (icicle != null && icicle.isGrowing()) {
                icicle.discard();
            }
            icicle = null;
            target = null;
            clearAction();
        }
    }
}
