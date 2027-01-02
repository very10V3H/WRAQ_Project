package fun.wraq.series.overworld.wind.mob;

import com.Polarice3.Goety.common.entities.ModEntityType;
import com.Polarice3.Goety.common.entities.hostile.illagers.StormCaster;
import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.items.ItemAndRate;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.events.mob.instance.NoTeamInstance;
import fun.wraq.events.mob.instance.NoTeamInstanceModule;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.overworld.wind.WindItems;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class WindBossInstance extends NoTeamInstance {

    private static WindBossInstance instance;

    public static String mobName = "风暴术士";
    public Mob boss;
    public static final Style STYLE = CustomStyle.styleOfWind;
    public static final double MAX_HEALTH = 30000;
    public static final int XP_LEVEL = 75;

    public static WindBossInstance getInstance() {
        if (instance == null) {
            instance = new WindBossInstance(new Vec3(1756, 157, -1525), 60, 60,
                    new Vec3(1756, 157, -1525), Te.s(mobName, STYLE));
        }
        return instance;
    }

    public WindBossInstance(Vec3 pos, double range, int delayTick, Vec3 armorStandPos, MutableComponent name) {
        super(pos, range, delayTick, armorStandPos, name, XP_LEVEL);
    }

    @Override
    public MobAttributes getMainMobAttributes() {
        return new MobAttributes(700, 100, 100, 0, 0, 0.3, 50, 0, MAX_HEALTH, 0.3, 100, 0);
    }

    @Override
    public void summonModule(Level level) {
        StormCaster mob = new StormCaster(ModEntityType.STORM_CASTER.get(), level);
        MobSpawn.setMobCustomName(mob, Te.s(mobName, STYLE), XP_LEVEL);
        MobSpawn.MobBaseAttributes.xpLevel.put(MobSpawn.getMobOriginName(mob), XP_LEVEL);
        applyBossAttributes(mob, "main", getMainMobAttributes());
        MobSpawn.setStainArmorOnMob(mob, STYLE);
        mob.moveTo(pos);
        level.addFreshEntity(mob);
        mobList.add(mob);
        boss = mob;
        ServerBossEvent serverBossEvent = (ServerBossEvent) (new ServerBossEvent(mob.getDisplayName(),
                BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS)).setDarkenScreen(true);
        getNearPlayers(level).forEach(player -> {
            serverBossEvent.addPlayer((ServerPlayer) player);
        });
        bossInfoList.add(serverBossEvent);
        MobSpawn.setCanNotAddSlowDownOrImprison(mob);
    }

    @Override
    public boolean allowReward(Player player) {
        // 旧版锻造冰霜武器时已保存樱岛前置，沿用这份历史记录。
        return NoTeamInstanceModule.getPlayerAllowReward(player, NoTeamInstanceModule.AllowRewardKey.frostEquipment)
                || NoTeamInstanceModule.getPlayerAllowReward(player, NoTeamInstanceModule.AllowRewardKey.sakuraBoss);
    }

    @Override
    public Component allowRewardCondition() {
        return Te.s("需锻造以下任意一件装备才能领奖：", ModItems.ICE_SWORD.get().getDefaultInstance(),
                "、", ModItems.ICE_BOW.get().getDefaultInstance(), "、", ModItems.ICE_SCEPTRE.get().getDefaultInstance(),
                "、", ModItems.ICE_CHEST.get().getDefaultInstance());
    }

    @Override
    public Item getSummonNeedItem() {
        return ModItems.REASON.get();
    }

    @Override
    public int getRewardNeedCount() {
        return 3;
    }

    @Override
    public List<ItemAndRate> getRewardList() {
        return List.of(
                new ItemAndRate(WindItems.WIND_CRYSTAL_1.get(), 0.1),
                new ItemAndRate(WindItems.WIND_SOUL.get(), 2),
                new ItemAndRate(ModItems.GOLD_COIN.get(), 1),
                new ItemAndRate(ModItems.GEM_PIECE.get(), 1),
                new ItemAndRate(ModItems.WORLD_SOUL_2.get(), 0.5),
                new ItemAndRate(ModItems.GOLD_COIN_BAG.get(), 0.1)
        );
    }

    @Override
    public String getKillCountDataKey() {
        return "WindBoss";
    }

    @Override
    public java.util.List<fun.wraq.common.util.items.ItemAndRate> getFirstClearRewards() {
        return java.util.List.of();
    }
}
