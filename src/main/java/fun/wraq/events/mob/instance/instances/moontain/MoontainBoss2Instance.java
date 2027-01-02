package fun.wraq.events.mob.instance.instances.moontain;

import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.items.ItemAndRate;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.events.mob.instance.NoTeamInstance;
import fun.wraq.events.mob.instance.NoTeamInstanceModule;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.moontain.MoontainItems;
import net.mcreator.borninchaosv.entity.SirPumpkinheadEntity;
import net.mcreator.borninchaosv.init.BornInChaosV1ModEntities;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class MoontainBoss2Instance extends NoTeamInstance {

    private static MoontainBoss2Instance instance;

    public static String mobName = "望山骑士";
    public static Style style = CustomStyle.styleOfMoontain;

    public static MoontainBoss2Instance getInstance() {
        if (instance == null) {
            instance = new MoontainBoss2Instance(new Vec3(1978, 215, -881), 15, 60, new Vec3(1978, 215, -881),
                    Te.s(mobName, style));
        }
        return instance;
    }

    public MoontainBoss2Instance(Vec3 pos, double range, int delayTick, Vec3 armorStandPos, MutableComponent name) {
        super(pos, range, delayTick, armorStandPos, name, 100);
    }

    @Override
    public MobAttributes getMainMobAttributes() {
        double maxHealth = 55000 * (1 + 0.75 * (Math.max(1, players.size()) - 1));
        return new MobAttributes(1150, 160, 160, 0.2, 1, 0.3, 50, 0, maxHealth, 0.45);
    }

    @Override
    public void summonModule(Level level) {
        SirPumpkinheadEntity entity =
                new SirPumpkinheadEntity(BornInChaosV1ModEntities.SIR_PUMPKINHEAD.get(), level);
        MobSpawn.setMobCustomName(entity, Te.s(mobName, style), this.level);
        applyBossAttributes(entity, "main", this.level, getMainMobAttributes());
        entity.setHealth(entity.getMaxHealth());
        entity.moveTo(pos);
        level.addFreshEntity(entity);
        ServerBossEvent serverBossEvent = (ServerBossEvent) (new ServerBossEvent(entity.getDisplayName(),
                BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS)).setDarkenScreen(true);
        getNearPlayers(level).forEach(player -> {
            serverBossEvent.addPlayer((ServerPlayer) player);
        });
        bossInfoList.add(serverBossEvent);
        mobList.add(entity);
        MobSpawn.setCanNotAddSlowDownOrImprison(entity);
    }

    @Override
    public boolean allowReward(Player player) {
        return NoTeamInstanceModule.getPlayerAllowReward(player, NoTeamInstanceModule.AllowRewardKey.moontainBoss);
    }

    @Override
    public Component allowRewardCondition() {
        return NoTeamInstanceModule.AllowRewardCondition.BLACK_CASTLE_WEAPON;
    }

    @Override
    public int getRewardNeedCount() {
        return 3;
    }

    @Override
    public List<ItemAndRate> getRewardList() {
        return List.of(new ItemAndRate(MoontainItems.NUGGET.get(), 1),
                new ItemAndRate(MoontainItems.STONE_FRAGMENT.get(), 7),
                new ItemAndRate(ModItems.WORLD_SOUL_2.get(), 0.25),
                new ItemAndRate(ModItems.GOLD_COIN_BAG.get(), 0.1),
                ItemAndRate.ofExp(180));
    }

    @Override
    public String getKillCountDataKey() {
        return "MoontainBoss2";
    }

    @Override
    public java.util.List<fun.wraq.common.util.items.ItemAndRate> getFirstClearRewards() {
        return java.util.List.of();
    }
}
