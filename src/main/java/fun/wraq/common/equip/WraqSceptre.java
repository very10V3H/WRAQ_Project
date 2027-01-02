package fun.wraq.common.equip;

import fun.wraq.common.Compute;
import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.impl.onshoot.OnShootManaArrowCurios;
import fun.wraq.common.impl.onshoot.OnShootManaArrowEquip;
import fun.wraq.common.impl.onshoot.OnShootManaArrowPassiveEquip;
import fun.wraq.common.registry.ModEntityType;
import fun.wraq.common.registry.MySound;
import fun.wraq.common.util.StringUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.customized.uniform.mana.normal.ManaCurios4;
import fun.wraq.events.mob.loot.RandomLootEquip;
import fun.wraq.items.dev.equip.ManageEquip;
import fun.wraq.process.func.DelayOperationWithAnimation;
import fun.wraq.process.system.skill.skillv2.mana.ManaNewSkillBase3_0;
import fun.wraq.projectiles.mana.ManaArrow;
import fun.wraq.projectiles.mana.ManaArrowHitEntity;
import fun.wraq.render.gui.illustrate.Display;
import fun.wraq.render.hud.Mana;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.Set;

public abstract class WraqSceptre extends WraqMainHandEquip implements SceptreAttribute {

    public WraqSceptre(Properties properties) {
        super(properties);
        if (!(this instanceof ManageEquip) && !(this instanceof RandomLootEquip)) {
            Display.sceptreList.add(this);
        }
    }

    @Override
    public Component getType() {
        return Component.literal("法杖").withStyle(CustomStyle.styleOfMana);
    }

    public void shootManaArrow(Player player, double rate, boolean mainShoot, boolean computeManaCost,
                               ManaArrowHitEntity manaArrowHitEntity) {
        shootManaArrow(player, rate, mainShoot, computeManaCost, manaArrowHitEntity, false);
    }

    public void shootSkillArrow(Player player, double rate, ManaArrowHitEntity onHit) {
        shootManaArrow(player, rate, true, false, onHit, true);
    }

    private void shootManaArrow(Player player, double rate, boolean mainShoot, boolean computeManaCost,
                                ManaArrowHitEntity manaArrowHitEntity, boolean skillShot) {
        if (!computeManaCost || Mana.playerManaCost(player,
                Utils.manaCost.getOrDefault(player.getMainHandItem().getItem(), 0d))) {
            ManaArrow manaArrow = summonManaArrow(player, rate);
            if (manaArrow == null) return;
            manaArrow.mainShoot = mainShoot;
            manaArrow.skillShot = skillShot;
            if (manaArrowHitEntity != null) {
                manaArrow.manaArrowHitEntity = manaArrowHitEntity;
            }
            if (mainShoot) {
                OnShootManaArrowEquip.shoot(player);
                OnShootManaArrowCurios.shoot(player);
                OnShootManaArrowPassiveEquip.shoot(player);
                ManaNewSkillBase3_0.onShoot(player);
                ManaCurios4.onShoot(player);
            }
            MySound.soundToNearPlayer(player, SoundEvents.PARROT_IMITATE_EVOKER);
        }
    }

    public void shootManaArrow(Player player, double rate, boolean mainShoot) {
        shootManaArrow(player, rate, mainShoot, true, null);
    }

    protected EntityType<ManaArrow> getArrowType() {
        return ModEntityType.NEW_ARROW.get();
    }

    /** 返回法球的粒子类型字符串（用于旧版兼容/动画效果） */
    protected String getParticleType() {
        return StringUtils.ParticleTypes.EVOKER;
    }

    /** 返回法球渲染颜色（ARGB），默认根据 getParticleType() 转换 */
    public int getStyle() {
        String type = getParticleType();
        if (type.equals(StringUtils.ParticleTypes.Lava)) return 0xFFFF6600;
        if (type.equals(StringUtils.ParticleTypes.FireElement1TickParticle)) return 0xFFFF8800;
        if (type.equals(StringUtils.ParticleTypes.WaterElement1TickParticle)) return 0xFF5555FF;
        if (type.equals(StringUtils.ParticleTypes.LifeElement1TickParticle)) return 0xFFFF5555;
        if (type.equals(StringUtils.ParticleTypes.Plain)) return 0xFF88CC88;
        if (type.equals(StringUtils.ParticleTypes.Sky)) return 0xFF88CCFF;
        if (type.equals(StringUtils.ParticleTypes.Snow)) return 0xFFEEEEFF;
        if (type.equals(StringUtils.ParticleTypes.Sea)) return 0xFF4488CC;
        return 0xFFAA88FF; // 默认紫色
    }

    protected float getManaArrowSpeed() {
        return 3;
    }

    /** 怪物沿用手中法杖的普攻法球，伤害仍由怪物属性结算。 */
    public ManaArrow shootMobManaArrow(Mob caster, Player target) {
        return shootMobManaArrow(caster, target, 1.0F, getStyle());
    }

    public ManaArrow shootMobManaArrow(Mob caster, Player target, float speedMultiplier, int color) {
        ManaArrow arrow = new ManaArrow(getArrowType(), caster, caster.level(), 1) {
            @Override
            protected boolean canHitEntity(Entity entity) {
                return entity instanceof Player && super.canHitEntity(entity);
            }
        };
        arrow.setStyle(color);
        arrow.setMobDamage(MobAttributes.attackDamage(caster), MobAttributes.defencePenetration(caster),
                MobAttributes.defencePenetration0(caster));
        arrow.moveTo(caster.distanceToSqr(target) < 4 ? caster.getEyePosition()
                : Compute.getPlayerHandItemPos(caster, true));
        Vec3 delta = target.getBoundingBox().getCenter().subtract(arrow.position());
        if (!launchManaArrow(arrow, delta, getManaArrowSpeed() * speedMultiplier)) return null;
        caster.playSound(SoundEvents.PARROT_IMITATE_EVOKER, .5F, 1);
        return arrow;
    }

    protected ManaArrow summonManaArrow(Player player, double rate) {
        Level level = player.level();
        ManaArrow manaArrow = new ManaArrow(getArrowType(), player, level, rate,
                PlayerAttributes.manaPenetration(player), PlayerAttributes.manaPenetration0(player),
                getStyle());
        Vec3 targetPos = Compute.getPickLocationIgnoreBlock(player, 32);
        Vec3 startPos = player.getEyePosition();
        Vec3 delta = targetPos.subtract(startPos);
        Set<Mob> set = Compute.getPlayerRayMobList(player, 0.5, 1, 32);
        if (!set.isEmpty()) {
            Mob mob = set.stream().min(new Comparator<Mob>() {
                @Override
                public int compare(Mob o1, Mob o2) {
                    return (int) (o1.distanceTo(player) - o2.distanceTo(player));
                }
            }).orElse(null);
            if (mob.distanceTo(player) < 2) {
                delta = mob.getEyePosition().subtract(player.getEyePosition());
                manaArrow.moveTo(player.getEyePosition());
            } else {
                delta = mob.getEyePosition().subtract(Compute.getPlayerHandItemPos(player, true));
            }
        }
        launchManaArrow(manaArrow, delta, getManaArrowSpeed() + PlayerAttributes.getManaArrowExFlySpeed(player));
        return manaArrow;
    }

    private static boolean launchManaArrow(ManaArrow arrow, Vec3 delta, float speed) {
        arrow.setSilent(true);
        arrow.setNoGravity(true);
        arrow.shoot(delta.x, delta.y, delta.z, speed, 1);
        ProjectileUtil.rotateTowardsMovement(arrow, 0);
        return arrow.level().addFreshEntity(arrow);
    }

    public static void playShootAnimationAndHandleTrig(Player player) {
        DelayOperationWithAnimation.addToQueue(new DelayOperationWithAnimation(
                DelayOperationWithAnimation.Animation.manaAttack, 8, 10, player, 1, 0
        ) {
            @Override
            public void trig() {
                Item sceptre = player.getMainHandItem().getItem();
                if (!SceptreAttribute.isHandling(player)) {
                    return;
                }
                if (sceptre instanceof WraqSceptre wraqSceptre) {
                    wraqSceptre.shootManaArrow(player, 1, true);
                }
            }
        });
    }
}
