package fun.wraq.entities.entities;

import fun.wraq.common.impl.entity.ActionSource;
import fun.wraq.common.impl.entity.SkinSource;
import fun.wraq.common.registry.ModEntityType;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.Stray;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.joml.Vector3f;

/** 双镜由 MoonInstance 统一控制飞行和攻击。 */
public final class MoonMirror extends Stray implements SkinSource, ActionSource {
    private static final EntityDataAccessor<Integer> ATTACK =
            SynchedEntityData.defineId(MoonMirror.class, EntityDataSerializers.INT);
    private int poseEnd;
    private static final EntityDataAccessor<Boolean> SKY =
            SynchedEntityData.defineId(MoonMirror.class, EntityDataSerializers.BOOLEAN);
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1f, .8f, .42f), .65f);
    private static final DustParticleOptions BLUE = new DustParticleOptions(new Vector3f(.46f, .54f, 1f), .65f);

    public MoonMirror(EntityType<? extends MoonMirror> type, Level level) {
        super(type, level);
        setNoAi(true);
        if (!isPreview()) setNoGravity(true);
    }

    public boolean isPreview() {
        return getType() == ModEntityType.DREAD_QUEEN_PREVIEW.get();
    }

    @Override
    protected boolean isSunBurnTick() {
        return false;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SKY, false);
        entityData.define(ATTACK, 0);
    }

    public boolean isSky() {
        return entityData.get(SKY);
    }

    @Override public String getSkinFile() { return isSky() ? "artemis_sky" : "artemis_light"; }
    @Override public boolean isSlim() { return true; }
    @Override public String getSkinName() { return ""; }
    @Override public String getSkinProperty() { return ""; }
    @Override public String getSkinSignature() { return ""; }
    public void attackPose() {
        entityData.set(ATTACK, getActionSeq() + 1);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ATTACK.equals(key)) poseEnd = tickCount + 20;
    }

    @Override public String getActionId() {
        if (tickCount >= poseEnd || getActionSeq() == 0) return "";
        if (isSky()) return fun.wraq.process.func.DelayOperationWithAnimation.Animation.manaAttack;
        return (getActionSeq() & 1) == 1 ? "sword_attack_1" : "sword_attack_2";
    }
    @Override public int getActionSeq() { return entityData.get(ATTACK); }

    public void setSky(boolean sky) {
        entityData.set(SKY, sky);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Sky", isSky());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setSky(tag.getBoolean("Sky"));
        setNoAi(true);
        if (!isPreview()) setNoGravity(true);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, SpawnGroupData data, CompoundTag tag) {
        // 预览武器只在客户端显示，避免生成可掉落的装备。
        if (isPreview()) return data;
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && isAlive() && !isInvisible() && tickCount % 4 == 0) {
            double angle = tickCount * .09 + getId();
            level().addParticle(isSky() ? BLUE : GOLD, getX() + .52 * Math.cos(angle),
                    getY() + .12 + random.nextDouble() * 1.6, getZ() + .52 * Math.sin(angle),
                    0, .025, 0);
        }
    }
}
