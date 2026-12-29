package fun.wraq.projectiles.fist;

import fun.wraq.common.Compute;
import fun.wraq.common.registry.ModEntityType;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.system.skill.skillv2.fist.FistCombat;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * AI-Generated, 2026-12-12
 * 拳术「灵弹」投射物：走物理管道（{@code attackDamage × rate}），不是法术伤害。
 * <p>
 * 无重力、静音、寿命 3 秒（60 tick）；<b>可穿透</b>：穿透不依赖原版碰撞，
 * 而是在 {@link #tick()} 中沿弹道方向做线段扫描（20 步 × 0.25 格，每步 0.75³ 的判定盒），
 * 用 {@link #hitTargets} 去重，因此一颗灵弹会依次穿过沿途所有怪物，每只只结算一次伤害。
 * 原版实体碰撞被完全跳过（{@link #onHit(HitResult)} 对 ENTITY 直接 return），
 * 避免箭矢被移除或速度被清零。
 * <p>
 * 客户端由 {@code SpiritBulletRenderer} 绘制成与「灵环」同色系的青白发光球体，
 * 飞行途中每 2 tick 生成少量电火花拖尾。
 */
public class SpiritBullet extends AbstractArrow {

    /** 弹道速度（格/tick） */
    public static final double SPEED = 1.1;
    /** 寿命（3s = 60 tick） */
    public static final int LIFE_TICK = 60;
    /** 弹道扫描：步数 */
    public static final int SWEEP_STEPS = 20;
    /** 弹道扫描：每步长度（格） */
    public static final double SWEEP_STEP_LENGTH = 0.25;
    /** 弹道扫描：判定盒边长（格） */
    public static final double SWEEP_BOX = 0.75;

    // 0 表示原有的灵弹与灵环，保留原扫描逻辑。
    private static final EntityDataAccessor<Float> CHARGE_SCALE =
            SynchedEntityData.defineId(SpiritBullet.class, EntityDataSerializers.FLOAT);
    private double remainingRange;
    private double rate = 1.0;
    private Player owner;
    /** 命中后是否施加「灵弹标记」（大招灵环的灵弹不施加） */
    private boolean applyMark = false;
    /** 已经结算过的目标，保证穿透时每只怪物只吃一次伤害 */
    private final Set<UUID> hitTargets = new HashSet<>();

    public SpiritBullet(EntityType<? extends AbstractArrow> entityType, Level level) {
        super(entityType, level);
        init();
    }

    public SpiritBullet(EntityType<? extends AbstractArrow> entityType, Player owner, double rate) {
        super(entityType, owner.getX(), owner.getEyeY() - 0.1, owner.getZ(), owner.level());
        this.setOwner(owner);
        this.owner = owner;
        this.rate = rate;
        init();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(CHARGE_SCALE, 0f);
    }

    public float visualScale() {
        return Math.max(1f, entityData.get(CHARGE_SCALE));
    }

    public static void shootCharged(Player owner, double rate, double scale) {
        SpiritBullet bullet = new SpiritBullet(ModEntityType.SPIRIT_BULLET.get(), owner, rate);
        bullet.entityData.set(CHARGE_SCALE, (float) scale);
        bullet.remainingRange = 16 * scale;
        bullet.setApplyMark(true);
        Vec3 dir = owner.getLookAngle();
        bullet.shoot(dir.x, dir.y, dir.z, (float) SPEED, 0);
        owner.level().addFreshEntity(bullet);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        // 蓄力弹自行扫过整段弹道，避免通用投射物碰撞处理在首个目标处销毁灵弹。
        return entityData.get(CHARGE_SCALE) == 0 && super.canHitEntity(entity);
    }

    private void init() {
        this.setNoGravity(true);
        this.setSilent(true);
        this.pickup = Pickup.DISALLOWED;
    }

    public void setApplyMark(boolean applyMark) {
        this.applyMark = applyMark;
    }

    public double getRate() {
        return rate;
    }

    public Player getOwnerPlayer() {
        return owner;
    }

    public static SpiritBullet shoot(Player owner, LivingEntity target, double rate) {
        return shootFrom(owner, owner.getEyePosition(), target, rate);
    }

    /**
     * 沿玩家准星方向直线发射，不做任何目标修正（无自瞄/微自瞄）。
     */
    public static SpiritBullet shootAlongLook(Player owner, double rate) {
        return shootFrom(owner, owner.getEyePosition(), null, rate);
    }

    /**
     * 从指定起点（例如「灵环」的环绕位）朝目标发射。
     */
    public static SpiritBullet shootFrom(Player owner, Vec3 origin, LivingEntity target, double rate) {
        SpiritBullet bullet = new SpiritBullet(ModEntityType.SPIRIT_BULLET.get(), owner, rate);
        Vec3 direction = target != null
                ? target.getEyePosition().subtract(origin)
                : owner.getLookAngle();
        if (direction.lengthSqr() < 1.0E-4) {
            direction = owner.getLookAngle();
        }
        direction = direction.normalize();
        bullet.setPos(origin.x, origin.y - 0.1, origin.z);
        bullet.shoot(direction.x, direction.y, direction.z, (float) SPEED, 0);
        owner.level().addFreshEntity(bullet);
        return bullet;
    }

    @Override
    protected ItemStack getPickupItem() {
        return ItemStack.EMPTY;
    }

    @Override
    public void tick() {
        boolean charged = entityData.get(CHARGE_SCALE) > 0;
        if (charged && !level().isClientSide && !advanceCharge()) {
            discard();
            return;
        }
        super.tick();
        if (level().isClientSide || isRemoved()) {
            return;
        }
        if (tickCount >= LIFE_TICK) {
            discard();
            return;
        }
        if (!charged) sweepHitEntities();
        // 青白拖尾：每 2 tick 在弹体位置撒 2 颗电火花，客户端看到的效果与灵环同色系
        if (tickCount > 1 && tickCount % 2 == 0) {
            for (int i = 0; i < 2; i++) {
                level().addParticle(ParticleTypes.ELECTRIC_SPARK,
                        getX() + (random.nextDouble() - 0.5) * 0.14,
                        getY() + (random.nextDouble() - 0.5) * 0.14,
                        getZ() + (random.nextDouble() - 0.5) * 0.14,
                        0, 0, 0);
            }
        }
    }

    /**
     * 沿弹道方向做线段扫描：从当前位置起，每 0.25 格取一个 0.75³ 的判定盒，
     * 命中未结算过的存活怪物就立即结算伤害（可选挂标记）。参照 BowEvent 的「附风」写法。
     */
    private void sweepHitEntities() {
        Player player = getOwnerPlayer();
        if (player == null) {
            return;
        }
        Vec3 motion = getDeltaMovement();
        if (motion.lengthSqr() < 1.0E-6) {
            return;
        }
        Vec3 direction = motion.normalize();
        for (int i = 1; i <= SWEEP_STEPS; i++) {
            Vec3 pos = position().add(direction.scale(SWEEP_STEP_LENGTH * i));
            List<Mob> mobs = level().getEntitiesOfClass(Mob.class,
                    AABB.ofSize(pos, SWEEP_BOX, SWEEP_BOX, SWEEP_BOX));
            for (Mob mob : mobs) {
                if (!mob.isAlive() || !Compute.isWraqMob(mob)) {
                    continue;
                }
                if (!hitTargets.add(mob.getUUID())) {
                    continue;
                }
                Damage.causeRateAdDamageToMonsterWithCritJudge(player, mob, rate);
                if (applyMark) {
                    FistCombat.markTarget(player, mob, FistCombat.MARK_DURATION_TICK);
                }
            }
        }
    }

    private boolean advanceCharge() {
        if (owner == null || !owner.isAlive() || owner.isRemoved() || owner.level() != level()) return false;
        Vec3 from = position();
        Vec3 delta = getDeltaMovement();
        double speed = delta.length();
        if (speed < 1e-6) return false;
        double step = Math.min(remainingRange, speed);
        Vec3 to = from.add(delta.scale(step / speed));
        HitResult wall = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this));
        Vec3 end = wall.getLocation();
        double radius = SWEEP_BOX * .5 * visualScale();
        for (Mob mob : level().getEntitiesOfClass(Mob.class, new AABB(from, end).inflate(radius))) {
            if (!mob.isAlive() || !Compute.isWraqMob(mob) || hitTargets.contains(mob.getUUID())) continue;
            AABB box = mob.getBoundingBox().inflate(radius);
            Vec3 hit = box.contains(from) ? from : box.clip(from, end).orElse(null);
            if (hit == null || level().clip(new ClipContext(hit, mob.getBoundingBox().getCenter(),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) continue;
            hitTargets.add(mob.getUUID());
            Damage.causeRateAdDamageToMonsterWithCritJudge(owner, mob, rate);
            if (mob.isAlive()) FistCombat.markTarget(owner, mob, FistCombat.MARK_DURATION_TICK);
        }
        remainingRange -= step;
        return remainingRange > 0 && wall.getType() == HitResult.Type.MISS;
    }

    @Override
    protected void onHit(HitResult result) {
        // 穿透：实体碰撞完全交给 tick 中的弹道扫描处理，
        // 不走原版 Projectile.onHit，避免箭矢被移除或速度被清零
        if (result.getType() == HitResult.Type.ENTITY) {
            return;
        }
        super.onHit(result);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        // 穿透：保持空实现（正常流程下已被 onHit 拦截，这里只是双保险）
    }

    @Override
    protected void onHitBlock(BlockHitResult hitResult) {
        discard();
    }
}
