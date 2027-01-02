package fun.wraq.events.mob.instance.instances.element;

import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.ModEntityType;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.items.ItemAndRate;
import fun.wraq.entities.entities.skinmob.IceKnight;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class IceInstance extends NoTeamInstance {

    private static IceInstance instance;

    public static String mobName = "冰霜骑士";

    private static final int xpLevel = 60;

    public static IceInstance getInstance() {
        if (instance == null) {
            instance = new IceInstance(new Vec3(1577, 63, -2139), 50, 60, new Vec3(1577, 63, -2139),
                    Component.literal(mobName).withStyle(CustomStyle.styleOfIce));
        }
        return instance;
    }

    public IceInstance(Vec3 pos, double range, int delayTick, Vec3 armorStandPos, MutableComponent name) {
        super(pos, range, delayTick, armorStandPos, name, xpLevel);
    }

    @Override
    public void tickModule() {
        if (!mobList.isEmpty() && mobList.get(0).isAlive()) {
            Element.provideElement(mobList.get(0), Element.ice, 4);
        }
    }

    @Override
    public MobAttributes getMainMobAttributes() {
        return IceKnight.bossAttributes(players.size());
    }

    public IceKnight createKnight(Level level, Vec3 spawnPos, int participants, int movementRadius) {
        IceKnight knight = new IceKnight(ModEntityType.ICE_KNIGHT.get(), level);
        MobSpawn.setMobCustomName(knight, Component.literal(mobName).withStyle(CustomStyle.styleOfIce), xpLevel);
        MobSpawn.MobBaseAttributes.xpLevel.put(MobSpawn.getMobOriginName(knight), xpLevel);
        applyBossAttributes(knight, "main", IceKnight.bossAttributes(participants));
        knight.setHealth(knight.getMaxHealth());
        knight.moveTo(spawnPos);
        // 给绕障和冰面滑行预留空间，避免主动走位触发副本的越界回传。
        knight.restrictTo(knight.blockPosition(), movementRadius);
        MobSpawn.setCanNotAddSlowDownOrImprison(knight);
        return knight;
    }

    @Override
    public void summonModule(Level level) {
        IceKnight knight = createKnight(level, pos, players.size(), (int) range - 5);
        level.addFreshEntity(knight);
        mobList.add(knight);

        ServerBossEvent bossBar = new ServerBossEvent(knight.getDisplayName(),
                BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
        bossBar.setDarkenScreen(true);
        getNearPlayers(level).stream().filter(ServerPlayer.class::isInstance)
                .map(ServerPlayer.class::cast).forEach(bossBar::addPlayer);
        bossInfoList.add(bossBar);
    }

    @Override
    public void exReward(Player player) {
        Guide.trigV2(player, Guide.StageV2.ICE_KNIGHT);
    }

    @Override
    public int getRewardNeedCount() {
        return 4;
    }

    @Override
    public boolean allowReward(Player player) {
        return true;
    }

    @Override
    public Component allowRewardCondition() {
        return Te.s("");
    }

    public List<ItemAndRate> getRewardList() {
        return List.of(
                new ItemAndRate(ModItems.ICE_LOOT.get(), 2),
                new ItemAndRate(ModItems.WORLD_SOUL_2.get(), 0.25),
                new ItemAndRate(ModItems.GOLD_COIN_BAG.get(), 0.1),
                new ItemAndRate(ModItems.ICE_BELT.get(), 0.16),
                ItemAndRate.ofExp(100));
    }

    @Override
    public String getKillCountDataKey() {
        return "IceKnight";
    }

    @Override
    public java.util.List<ItemAndRate> getFirstClearRewards() {
        return java.util.List.of();
    }
}
