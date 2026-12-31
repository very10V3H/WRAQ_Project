package fun.wraq.entities.entities.skinmob;

import fun.wraq.common.fast.Tick;
import fun.wraq.process.func.damage.Damage;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** AI-Generated, 2026-12-18 */
public final class FrostIcicle extends Entity {
    public static final int GROWTH_TICKS = 10;
    private static final double TIP_OFFSET = 1.1;
    private static final double HIT_RADIUS = 2.5;
    private static final double IMPACT_DAMAGE = 1200;
    private static final EntityDataAccessor<Long> START =
            SynchedEntityData.defineId(FrostIcicle.class, EntityDataSerializers.LONG);
    private IceKnight caster;
    private double fallSpeed;

    public FrostIcicle(EntityType<? extends FrostIcicle> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public void prepare(IceKnight caster, Vec3 position) {
        this.caster = caster;
        setPos(position);
        entityData.set(START, level().getGameTime());
    }

    public boolean isGrowing() {
        return level().getGameTime() - entityData.get(START) < GROWTH_TICKS;
    }

    public float visualScale(float partialTick) {
        float progress = Mth.clamp((level().getGameTime() - entityData.get(START) + partialTick) / GROWTH_TICKS, 0, 1);
        return Mth.lerp(progress * progress * (3 - 2 * progress), 0.5F, 1.0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        if (caster == null || !caster.isAlive() || caster.level() != server
                || tickCount >= Tick.s(3) || getY() < server.getMinBuildHeight()) {
            discard();
            return;
        }
        float scale = visualScale(0);
        server.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(), getZ(),
                8, 0.42 * scale, 0.65 * scale, 0.42 * scale, 0.055);
        if (tickCount == 1 || fallSpeed == 0 && !isGrowing()) {
            server.playSound(null, getX(), getY(), getZ(), Blocks.ICE.defaultBlockState().getSoundType().getBreakSound(),
                    SoundSource.HOSTILE, 0.45F, 1.25F);
        }
        if (isGrowing()) {
            return;
        }
        fallSpeed = Math.min(fallSpeed + 0.32, 2.3);
        Vec3 tip = position().add(0, -TIP_OFFSET, 0);
        var ground = server.clip(new ClipContext(tip, tip.add(0, -fallSpeed, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (ground.getType() == HitResult.Type.BLOCK) {
            impact(server, ground.getLocation());
        } else {
            setPos(getX(), getY() - fallSpeed, getZ());
        }
    }

    private void impact(ServerLevel server, Vec3 position) {
        discard();
        server.sendParticles(ParticleTypes.SNOWFLAKE, position.x, position.y + 0.2, position.z,
                65, 1.15, 0.38, 1.15, 0.13);
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()),
                position.x, position.y + 0.25, position.z, 42, 1.05, 0.35, 1.05, 0.14);
        server.playSound(null, position.x, position.y, position.z, Blocks.ICE.defaultBlockState().getSoundType().getBreakSound(),
                SoundSource.HOSTILE, 1.45F, 0.8F);
        var bounds = AABB.ofSize(position.add(0, 0.75, 0), HIT_RADIUS * 2, 2.5, HIT_RADIUS * 2);
        for (Player player : server.getEntitiesOfClass(Player.class, bounds,
                p -> p.isAlive() && !p.isCreative() && !p.isSpectator())) {
            if (player.position().subtract(position).horizontalDistanceSqr() <= HIT_RADIUS * HIT_RADIUS) {
                Damage.causeManaDamageToPlayer(caster, player, Damage.afterProjectileResistance(player, IMPACT_DAMAGE));
            }
        }
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(START, 0L);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
