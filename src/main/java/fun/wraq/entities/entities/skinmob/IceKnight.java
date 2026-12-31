package fun.wraq.entities.entities.skinmob;

import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.registry.ModEntityType;
import fun.wraq.common.registry.ModItems;
import fun.wraq.events.mob.instance.instances.element.IceInstance;
import fun.wraq.render.toolTip.CustomStyle;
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
    private static final double SKILL_RANGE = 50.0;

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
        goalSelector.addGoal(3, new PlainieMeleeGoal(this, () -> MobAttributes.attackDamage(this)));
        goalSelector.addGoal(4, new PlainieManaGoal(this, () -> MobAttributes.attackDamage(this), CustomStyle.styleOfIce));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** AI-Generated, 2026-12-18 */
    private final class FrostCastGoal extends Goal {
        private long nextCast;
        private Vec3 spawnPosition;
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
            spawnPosition = server.players().stream()
                    .filter(player -> player.isAlive() && !player.isCreative() && !player.isSpectator())
                    .filter(player -> distanceToSqr(player) <= SKILL_RANGE * SKILL_RANGE)
                    .min(Comparator.comparingDouble(IceKnight.this::distanceToSqr))
                    .map(player -> player.position().add(0, 6, 0)).orElse(null);
            return spawnPosition != null;
        }

        @Override
        public void start() {
            nextCast = level().getGameTime() + Tick.s(3);
            getNavigation().stop();
            cancelDelayedAction();
            icicle = ModEntityType.FROST_ICICLE.get().create(level());
            if (icicle != null) {
                icicle.prepare(IceKnight.this, spawnPosition);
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
            Vec3 aim = icicle.position().subtract(getX(), getY() + 1.4, getZ());
            float yaw = (float) (Mth.atan2(aim.z, aim.x) * Mth.RAD_TO_DEG) - 90.0F;
            float pitch = (float) (-Mth.atan2(aim.y, aim.horizontalDistance()) * Mth.RAD_TO_DEG);
            setYRot(yaw);
            setYBodyRot(yaw);
            setYHeadRot(yaw);
            setXRot(pitch);
            getLookControl().setLookAt(icicle.getX(), icicle.getY(), icicle.getZ(), 180, 180);
            server.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.35, getZ(),
                    9, 0.38, 0.22, 0.38, 0.035);
        }

        @Override
        public void stop() {
            if (icicle != null && icicle.isGrowing()) {
                icicle.discard();
            }
            icicle = null;
            clearAction();
        }
    }
}
