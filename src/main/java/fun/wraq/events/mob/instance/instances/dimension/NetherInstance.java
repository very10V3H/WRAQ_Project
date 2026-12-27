package fun.wraq.events.mob.instance.instances.dimension;

import com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.Ignited_Revenant_Entity;
import com.github.L_Ender.cataclysm.entity.projectile.Blazing_Bone_Entity;
import com.github.L_Ender.cataclysm.init.ModEntities;
import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.Utils;
import fun.wraq.common.util.items.ItemAndRate;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.events.mob.instance.NoTeamInstance;
import fun.wraq.process.func.guide.Guide;
import fun.wraq.process.system.element.Element;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class NetherInstance extends NoTeamInstance {

    private static NetherInstance instance;

    public static String mobName = "燃魂";

    private static final int xpLevel = 45;

    public static NetherInstance getInstance() {
        if (instance == null) {
            instance = new NetherInstance(new Vec3(444, 141, -488), 50, 60, new Vec3(444, 141, -488),
                    Component.literal("燃魂").withStyle(CustomStyle.styleOfPower));
        }
        return instance;
    }

    public NetherInstance(Vec3 pos, double range, int delayTick, Vec3 armorStandPos, MutableComponent name) {
        super(pos, range, delayTick, armorStandPos, name, xpLevel);
    }

    @Override
    public MobAttributes getMainMobAttributes() {
        return attributesFor(players.size());
    }

    private MobAttributes attributesFor(int playerCount) {
        double maxHealth = 12000 * (1 + 0.75 * (Math.max(1, playerCount) - 1));
        return new MobAttributes(500, 70, 70, 0, 0, 0.2, 30, 0, maxHealth, 0.3);
    }

    @Override
    public Element.Unit getElementUnit() {
        return new Element.Unit(Element.fire, 3);
    }

    public Ignited_Revenant_Entity spawnBossAt(Level level, Vec3 position, int playerCount) {
        Ignited_Revenant_Entity entity = new Ignited_Revenant_Entity(ModEntities.IGNITED_REVENANT.get(), level);
        entity.setBaby(true);
        MobSpawn.setMobCustomName(entity, Component.literal("燃魂").withStyle(CustomStyle.styleOfPower), xpLevel);
        MobSpawn.MobBaseAttributes.xpLevel.put(MobSpawn.getMobOriginName(entity), xpLevel);
        applyBossAttributes(entity, "main", attributesFor(playerCount));
        entity.setHealth(entity.getMaxHealth());
        entity.moveTo(position);
        MobSpawn.setCanNotAddSlowDownOrImprison(entity);
        return entity;
    }

    @Override
    public void summonModule(Level level) {
        Ignited_Revenant_Entity entity = spawnBossAt(level, pos, players.size());
        level.addFreshEntity(entity);
        ServerBossEvent serverBossEvent = (ServerBossEvent) (new ServerBossEvent(entity.getDisplayName(),
                BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS)).setDarkenScreen(true);
        getNearPlayers(level).forEach(player -> {
            serverBossEvent.addPlayer((ServerPlayer) player);
        });
        bossInfoList.add(serverBossEvent);
        mobList.add(entity);
    }

    @Override
    public void tickModule() {
        if (mobList.isEmpty() || !(mobList.get(0) instanceof Ignited_Revenant_Entity boss)
                || !boss.isAlive() || boss.level().isClientSide || (Tick.get() - spawnTick) % 20 != 0) return;

        fireBones(boss, players);
    }

    public static void fireBones(Ignited_Revenant_Entity boss, Iterable<Player> targets) {
        for (Player player : targets) {
            if (!(player instanceof ServerPlayer) || player.level() != boss.level() || !player.isAlive()
                    || player.isSpectator() || player.isCreative() || boss.distanceToSqr(player) <= 36) continue;
            Blazing_Bone_Entity bone = new Blazing_Bone_Entity(boss.level(), boss);
            bone.setNoGravity(true);
            Vec3 direction = player.getBoundingBox().getCenter().subtract(bone.position());
            bone.shoot(direction.x, direction.y, direction.z, 1.5F, 0);
            boss.level().addFreshEntity(bone);
        }
    }

    @Override
    public void exReward(Player player) {
        Guide.trigV2(player, Guide.StageV2.NETHER_BOSS);
    }

    @Override
    public boolean allowReward(Player player) {
        return player.experienceLevel >= 35;
    }

    @Override
    public Component allowRewardCondition() {
        return Te.s("需要达到", Utils.getLevelDescription(35));
    }

    public List<ItemAndRate> getRewardList() {
        return List.of(
                new ItemAndRate(ModItems.NETHER_QUARTZ.get(), 2),
                new ItemAndRate(ModItems.NETHER_IMPRINT.get(), 0.25),
                new ItemAndRate(ModItems.RUBY.get(), 2),
                new ItemAndRate(ModItems.FADING_EMBER.get(), 0.10),
                new ItemAndRate(ModItems.REVENANT_GOLDEN_HELMET.get(), 0.02),
                new ItemAndRate(ModItems.NETHER_HAND.get(), 0.16),
                new ItemAndRate(ModItems.WORLD_SOUL_2.get(), 0.25),
                new ItemAndRate(ModItems.GOLD_COIN_BAG.get(), 0.1));
    }

    @Override
    public String getKillCountDataKey() {
        return "Revenant";
    }

    @Override
    public List<ItemAndRate> getFirstClearRewards() {
        return List.of(
                new ItemAndRate(ModItems.NETHER_HAND.get(), 1),
                new ItemAndRate(ModItems.NETHER_QUARTZ.get(), 10),
                new ItemAndRate(ModItems.RUBY.get(), 10),
                new ItemAndRate(ModItems.NETHER_IMPRINT.get(), 1)
        );
    }

    @Override
    public Item getRewardNeedItem() {
        return ModItems.REASON.get();
    }

    @Override
    public int getRewardNeedItemCount() {
        return 2;
    }
}
