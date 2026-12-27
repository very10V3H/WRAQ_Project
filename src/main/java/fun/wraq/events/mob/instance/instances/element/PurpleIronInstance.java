package fun.wraq.events.mob.instance.instances.element;

import com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.Amethyst_Crab_Entity;
import com.github.L_Ender.cataclysm.init.ModEntities;
import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.Utils;
import fun.wraq.common.util.items.ItemAndRate;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.events.mob.instance.NoTeamInstance;
import fun.wraq.process.func.guide.Guide;
import fun.wraq.process.system.element.Element;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.gems.GemItems;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Endermite;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class PurpleIronInstance extends NoTeamInstance {

    private static PurpleIronInstance instance;

    public static String mobName = "紫水晶巨蟹";
    public static final Vec3 POS = new Vec3(1171, -36, -172);
    private static final int XP_LEVEL = 30;

    public static PurpleIronInstance getInstance() {
        if (instance == null) {
            instance = new PurpleIronInstance(POS, 50, 60, POS,
                    Component.literal("紫水晶巨蟹").withStyle(CustomStyle.styleOfPurpleIron));
        }
        return instance;
    }

    public PurpleIronInstance(Vec3 pos, double range, int delayTick, Vec3 armorStandPos, MutableComponent name) {
        super(pos, range, delayTick, armorStandPos, name, XP_LEVEL);
    }

    @Override
    public void tickModule() {
        if (mobList.isEmpty()) return;
        Mob mob = this.mobList.get(0);
        if (mob == null || !mob.isAlive()) return;
        Element.provideElement(mob, Element.stone, 3);
    }

    @Override
    public MobAttributes getMainMobAttributes() {
        return getMainMobAttributes(Math.max(1, players.size()));
    }

    /**
     * AI-Generated, 2026-12-13
     * 按指定玩家数计算基础属性：生命值 6000 × (1 + 0.75 × (人数 - 1))。
     * 副本按实际人数调用；本源回廊固定传 1，即固定 6000 血。
     */
    public MobAttributes getMainMobAttributes(int playerCount) {
        double maxHealth = 6000 * (1 + 0.75 * (Math.max(1, playerCount) - 1));
        return new MobAttributes(300, 50, 50, 0, 0, 0.2, 25, 0, maxHealth, 0.3);
    }

    @Override
    public void summonModule(Level level) {
        Mob amethystCrabEntity = spawnBossAt(level, pos);
        level.addFreshEntity(amethystCrabEntity);
        mobList.add(amethystCrabEntity);
        ServerBossEvent serverBossEvent
                = (ServerBossEvent) (new ServerBossEvent(amethystCrabEntity.getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS)).setDarkenScreen(true);
        getNearPlayers(level).forEach(player -> {
            serverBossEvent.addPlayer((ServerPlayer) player);
        });
        bossInfoList.add(serverBossEvent);
        double maxHealth = 2000 * (1 + 0.75 * (Math.max(1, players.size()) - 1));
        Utils.fourPosOffset.forEach(offset -> {
            spawnEndermite(level, maxHealth * 0.25, pos.add(offset));
        });
    }

    /**
     * AI-Generated, 2026-12-13
     * 创建一只「紫水晶巨蟹」，完成「创建 + 设名 + 设属性」，供副本与本源回廊等外部系统共用，
     * 避免在别处复制一份 Boss 数值。
     * <p>
     * <b>属性档案与副本完全一致</b>：走 {@link #applyBossAttributes(Mob, String, MobAttributes)}
     * （角色 {@code "main"}），最终 profile 为 {@code PurpleIronInstance.main}，
     * 因此 {@code /vmd bossattr} 对它的调整同样生效。
     * <p>
     * <b>只构建怪物，不负责入场</b>：调用方负责 {@code level.addFreshEntity(mob)} 与收集。
     * <b>血量按副本当前人数</b>；本源回廊走 {@link #spawnBossAt(Level, Vec3, int)} 固定传 1。
     * <b>不</b>负责 BossBar、{@link #mobList}、紫晶螨与奖励：这些属于副本流程，由
     * {@link #summonModule(Level)} 自行处理。
     *
     * @param level    生成维度
     * @param spawnPos 生成位置；副本传固定 {@link #POS}，本源回廊传对应波次的刷新点
     * @return 已设置好名称 / 属性，尚未加入世界、也未加入 {@link #mobList} 的紫水晶巨蟹
     */
    public Mob spawnBossAt(Level level, Vec3 spawnPos) {
        return spawnBossAt(level, spawnPos, Math.max(1, players.size()));
    }

    /**
     * AI-Generated, 2026-12-13
     * 按指定玩家数构建紫水晶巨蟹：副本按实际人数，本源回廊固定传 1（固定 6000 血，不读 {@code players}）。
     *
     * @param playerCount 参与人数，内部按 {@code Math.max(1, playerCount)} 处理
     */
    public Mob spawnBossAt(Level level, Vec3 spawnPos, int playerCount) {
        Amethyst_Crab_Entity amethystCrabEntity = new Amethyst_Crab_Entity(ModEntities.AMETHYST_CRAB.get(), level);
        MobSpawn.setMobCustomName(amethystCrabEntity, Component.literal("紫水晶巨蟹").withStyle(CustomStyle.styleOfPurpleIron), XP_LEVEL);
        MobSpawn.MobBaseAttributes.xpLevel.put(MobSpawn.getMobOriginName(amethystCrabEntity), XP_LEVEL);
        applyBossAttributes(amethystCrabEntity, "main", getMainMobAttributes(playerCount));
        amethystCrabEntity.setHealth(amethystCrabEntity.getMaxHealth());
        amethystCrabEntity.moveTo(spawnPos);
        MobSpawn.setCanNotAddSlowDownOrImprison(amethystCrabEntity);
        return amethystCrabEntity;
    }

    private void spawnEndermite(Level level, double maxHealth, Vec3 pos) {
        Endermite endermite = new Endermite(EntityType.ENDERMITE, level);
        MobSpawn.MobBaseAttributes.setMobBaseAttributes(endermite, Te.s("紫晶螨", CustomStyle.styleOfPurpleIron),
                XP_LEVEL, 200, 20, 20, 0, 0,
                0.2, 25, 0, maxHealth, 0.3);
        endermite.moveTo(pos);
        level.addFreshEntity(endermite);
        mobList.add(endermite);
    }

    @Override
    public void exReward(Player player) {
        Guide.trigV2(player, Guide.StageV2.PURPLE_IRON_BOSS);
    }

    @Override
    public boolean allowReward(Player player) {
        return player.experienceLevel >= 20;
    }

    @Override
    public Component allowRewardCondition() {
        return Te.s("需要达到", Utils.getLevelDescription(20));
    }

    public List<ItemAndRate> getRewardList() {
        return List.of(new ItemAndRate(ModItems.PURPLE_IRON_BUD_1.get(), 2),
                new ItemAndRate(new ItemStack(ModItems.GEM_PIECE.get(), 8), 0.1),
                new ItemAndRate(ModItems.PURPLE_IRON_BUD_2.get(), 0.2),
                new ItemAndRate(ModItems.ENHANCE_PURPLE_IRON_CHEST.get(), 0.02),
                new ItemAndRate(ModItems.PURPLE_IRON_HAMMER.get(), 0.02),
                new ItemAndRate(GemItems.PURPLE_IRON_HEART.get(), 0.02),
                new ItemAndRate(ModItems.WORLD_SOUL_2.get(), 0.25),
                new ItemAndRate(ModItems.GOLD_COIN_BAG.get(), 0.1),
                new ItemAndRate(ModItems.PURPLE_IRON_PIECE.get(), 20),
                new ItemAndRate(ModItems.LAVENDER_BRACELET.get(), 0.1)
        );
    }

    @Override
    public String getKillCountDataKey() {
        return "PurpleIronBoss";
    }

    @Override
    public List<ItemAndRate> getFirstClearRewards() {
        return List.of(
                new ItemAndRate(ModItems.LAVENDER_BRACELET.get(), 1)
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
