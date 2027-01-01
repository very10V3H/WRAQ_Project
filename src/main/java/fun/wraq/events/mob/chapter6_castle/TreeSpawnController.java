package fun.wraq.events.mob.chapter6_castle;

import com.Polarice3.Goety.common.entities.ModEntityType;
import com.Polarice3.Goety.common.entities.ally.Whisperer;
import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.items.ItemAndRate;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.events.mob.MobSkillUtil;
import fun.wraq.events.mob.MobSpawnController;
import fun.wraq.events.mob.attribute.MobSpawnControllerAttributeOverrides;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.func.effect.SpecialEffectOnPlayer;
import fun.wraq.process.system.element.Element;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

@Mod.EventBusSubscriber
public class TreeSpawnController extends MobSpawnController {
    private static final String SPAWN_HEALTH = "vmd:tree_spawn_max_health";

    public static String mobName = "古树藤蔓";
    private static TreeSpawnController instance;

    public static TreeSpawnController getInstance(Level world) {
        if (instance == null) {
            List<Vec3> spawnPos = List.of(
                    new Vec3(2385, 154, -1452),
                    new Vec3(2396, 154, -1446),
                    new Vec3(2397, 154, -1431),
                    new Vec3(2388, 155, -1420),
                    new Vec3(2378, 155, -1415),
                    new Vec3(2370, 155, -1423),
                    new Vec3(2360, 155, -1433),
                    new Vec3(2362, 154, -1446),
                    new Vec3(2373, 154, -1453)
            );
            instance = new TreeSpawnController(spawnPos, 2413, -1409, 2351, -1474, world, 80);
        }
        return instance;
    }

    public TreeSpawnController(List<Vec3> canSpawnPos, int boundaryUpX, int boundaryUpZ,
                               int boundaryDownX, int boundaryDownZ, Level level, int averageLevel) {
        super(Te.s(mobName, CustomStyle.styleOfMana), canSpawnPos, boundaryUpX, boundaryUpZ,
                boundaryDownX, boundaryDownZ, level, averageLevel);
        singleMobPerPoint = true;
    }

    private static MobAttributes baseAttributes() {
        return new MobAttributes(800, 60, 120, 0.2, 1, 0, 20, 1, 6000, 0.35);
    }

    @Override
    public MobAttributes getMobAttributes() {
        return baseAttributes();
    }

    @SubscribeEvent
    public static void onResearcherJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof Whisperer caster)) return;
        var data = caster.getPersistentData();
        boolean known = data.contains(SPAWN_HEALTH);
        if (!known && (!caster.hasCustomName() || !caster.getName().getString().startsWith("Lv.")
                || !mobName.equals(MobSpawn.getMobOriginName(caster)))) return;
        var health = caster.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return;
        if (!event.loadedFromDisk() && !known) {
            // 入场时已应用刷怪点倍率与管理员配置，记录实际值。
            data.putDouble(SPAWN_HEALTH, health.getBaseValue());
            return;
        }
        // Goety 的 Owned.readAdditionalSaveData 在读取原版属性后再次写入仆从默认值。
        double expected = known ? data.getDouble(SPAWN_HEALTH)
                : MobSpawnControllerAttributeOverrides.resolve(TreeSpawnController.class.getSimpleName(),
                        baseAttributes(), 1).maxHealth;
        data.putDouble(SPAWN_HEALTH, expected);
        health.setBaseValue(expected);
        // 只恢复上限，不因区块重载给受伤的怪物补血。
        configureResearcher(caster);
    }

    @Override
    public Mob setMobItem() {
        Whisperer caster = new Whisperer(ModEntityType.WHISPERER.get(), level);
        int xpLevel = Math.max(1, averageLevel + 5 - caster.getRandom().nextInt(11));
        MobSpawn.setMobCustomName(caster, Te.s(mobName, CustomStyle.styleOfMana), xpLevel);
        configureResearcher(caster);
        return caster;
    }

    private static void configureResearcher(Whisperer caster) {
        // 只替换本控制器生成的唤藤者的仆从 AI，避免额外生成毒物和藤蔓实体。
        caster.goalSelector.removeAllGoals(goal -> true);
        caster.targetSelector.removeAllGoals(goal -> true);
        caster.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(caster, Player.class, true));
        caster.goalSelector.addGoal(0, new FloatGoal(caster));
        caster.goalSelector.addGoal(1, new ResearcherGoal(caster));
    }

    private static final class ResearcherGoal extends Goal {
        private static final int WINDUP = 20;
        private static final double ROOT_RADIUS = 1.5;
        private final Whisperer caster;
        private int nextShot;
        private int nextRoot;
        private Vec3 rootPos;
        private Player rootTarget;

        ResearcherGoal(Whisperer caster) {
            this.caster = caster;
            nextRoot = 60 + caster.getRandom().nextInt(100);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return caster.getTarget() instanceof Player player && player.isAlive()
                    && !player.isCreative() && !player.isSpectator() && player.level() == caster.level()
                    && caster.distanceToSqr(player) <= 32 * 32;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (!(caster.getTarget() instanceof Player player)) return;
            caster.getLookControl().setLookAt(player, 30, 30);
            if (rootPos != null) {
                tickRoots((ServerLevel) caster.level());
                return;
            }
            if (caster.distanceToSqr(player) > 14 * 14 || !caster.hasLineOfSight(player)) {
                if (caster.tickCount % 10 == 0) caster.getNavigation().moveTo(player, 1);
                return;
            }
            caster.getNavigation().stop();
            if (caster.isMeleeAttacking()) return;
            if (caster.tickCount >= nextRoot) {
                rootTarget = player;
                rootPos = player.position();
                nextRoot = caster.tickCount + 200;
                caster.summonTick = 0;
                caster.setSummoning(true);
                caster.setAnimationState(Whisperer.SUMMON);
            } else if (caster.tickCount >= nextShot) {
                nextShot = caster.tickCount + 50;
                caster.setMeleeAttacking(true);
                caster.setAnimationState(Whisperer.ATTACK);
                MobSkillUtil.shootManaProjectile(caster, player, false, 1.1F,
                        MobAttributes.attackDamage(caster), CustomStyle.styleOfLife,
                        MobAttributes.defencePenetration(caster), MobAttributes.defencePenetration0(caster));
            }
        }

        private void tickRoots(ServerLevel level) {
            if (caster.summonTick < WINDUP) {
                if (caster.summonTick % 4 == 0) {
                    for (int i = 0; i < 12; i++) {
                        double angle = Math.PI * i / 6;
                        level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                                rootPos.x + ROOT_RADIUS * Math.cos(angle), rootPos.y + 0.1,
                                rootPos.z + ROOT_RADIUS * Math.sin(angle), 1, 0, 0, 0, 0);
                    }
                }
                return;
            }
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.VINE.defaultBlockState()),
                    rootPos.x, rootPos.y + 0.8, rootPos.z, 40, 0.55, 0.7, 0.55, 0.06);
            if (rootTarget == caster.getTarget() && canUse() && caster.hasLineOfSight(rootTarget)
                    && rootTarget.distanceToSqr(rootPos) <= ROOT_RADIUS * ROOT_RADIUS) {
                float health = rootTarget.getHealth();
                Damage.causeManaDamageToPlayer(caster, rootTarget, MobAttributes.attackDamage(caster) * 0.5);
                if (rootTarget.isAlive() && rootTarget.getHealth() < health
                        && !SpecialEffectOnPlayer.inImprison(rootTarget)) {
                    SpecialEffectOnPlayer.addImprisonEffect(rootTarget, 20);
                }
            }
            nextShot = caster.tickCount + 20;
            endRoots();
        }

        private void endRoots() {
            rootPos = null;
            rootTarget = null;
            caster.setSummoning(false);
            caster.summonTick = 0;
        }

        @Override
        public void stop() {
            caster.getNavigation().stop();
            endRoots();
        }
    }

    @Override
    public Element.Unit getElement() {
        return new Element.Unit(Element.life, 4);
    }

    @Override
    public List<ItemAndRate> getDropList() {
        return new ArrayList<>() {{
            add(new ItemAndRate(ModItems.TREE_SOUL.get(), 0.1));
            add(new ItemAndRate(ModItems.SILVER_COIN.get(), 0.7));
            add(new ItemAndRate(ModItems.GEM_PIECE.get(), 0.03));
            add(ItemAndRate.ofExp(9, averageLevel));
        }};
    }

    @Override
    public String getKillCountDataKey() {
        return "Tree";
    }
}
