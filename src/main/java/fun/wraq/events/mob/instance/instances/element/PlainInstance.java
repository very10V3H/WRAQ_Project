package fun.wraq.events.mob.instance.instances.element;

import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.ModEntityType;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.Utils;
import fun.wraq.common.util.items.ItemAndRate;
import fun.wraq.entities.entities.skinmob.PlainieFollower;
import fun.wraq.entities.entities.skinmob.PlainieMob;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.events.mob.instance.NoTeamInstance;
import fun.wraq.process.func.guide.Guide;
import fun.wraq.process.system.element.Element;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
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

public class PlainInstance extends NoTeamInstance {

    private static PlainInstance instance;

    public static final String mobName = "普莱尼";

    public static final Vec3 POS = new Vec3(612, 70, 440);

    /** 普莱尼出生点 Z-20 的传送路径点。 */
    public static final Vec3 WAYPOINT_POS = POS.add(0, 0, -20);

    private static final int BOSS_LEVEL = 20;
    private static final double MAX_HEALTH = 3000;
    private static final double FOLLOWER_MAX_HEALTH = 1000;
    private static final float HEAL_PER_FOLLOWER = 25;

    public static PlainInstance getInstance() {
        if (instance == null) {
            instance = new PlainInstance(POS, 60, 60, POS,
                    Te.s("普莱尼", ChatFormatting.GREEN));
        }
        return instance;
    }

    public PlainInstance(Vec3 pos, double range, int delayTick, Vec3 armorStandPos, MutableComponent name) {
        super(pos, range, delayTick, armorStandPos, name, BOSS_LEVEL);
    }

    @Override
    public void tickModule() {
        if (mobList.isEmpty()) return;
        Mob mob = this.mobList.get(0);
        if (mob == null || !mob.isAlive()) return;
        // 攻击已完全交给 PlainieMob 自己的 Goal（≤4 格 PlainieMeleeGoal / 4~30 格 PlainieManaGoal），
        // 它们按距离选招、按动作帧出手。这里不再插脚本技能：
        // ① 旧实现用 shootManaProjectile 的带前摇重载，内部会 setNoAi(true) 冻结实体，
        //    而新实体的攻击/走位都跑在 goalSelector 上，NoAI 期间整段冻结，两套逻辑会直接打架；
        // ② 新实体自己就会按距离发动法术球与近战，脚本技能只会重复出手。
        // 每有一名存活信徒，普莱尼每秒回复 25 点生命值（这是副本机制，与新 AI 不冲突，保留）。
        if (mob.tickCount % 20 == 0) {
            long aliveFollowers = mobList.stream()
                    .skip(1)
                    .filter(follower -> follower != null && follower.isAlive())
                    .count();
            if (aliveFollowers > 0) {
                mob.heal(aliveFollowers * HEAL_PER_FOLLOWER);
            }
        }
    }

    @Override
    public MobAttributes getMainMobAttributes() {
        return getMainMobAttributes(Math.max(1, players.size()));
    }

    /**
     * AI-Generated, 2026-12-13
     * 按指定玩家数计算基础属性。普莱尼的生命值不随人数缩放（与副本原行为一致），
     * 参数只是为了与其它领主保持同一套签名；本源回廊固定传 1。
     */
    public MobAttributes getMainMobAttributes(int playerCount) {
        return new MobAttributes(400, 40, 40, 0.2, 1, 0, 0, 0, MAX_HEALTH, 0.2);
    }

    @Override
    public Element.Unit getElementUnit() {
        return new Element.Unit(Element.life, 2);
    }

    @Override
    public List<Component> getIntroduction() {
        Style style = CustomStyle.styleOfPlain;
        return List.of(
                Te.s("1.召唤:", style, "战斗开始时召唤4名", "「普莱尼信徒」", ChatFormatting.GRAY, "协助作战"),
                Te.s("2.元素:", style, "拥有", "2级生命元素", ChatFormatting.GREEN, "加成"),
                Te.s("3.攻击方式:", style, "距离≤4格时挥杖近战；4~30格时施放生机法球，出手前有动作前摇。"),
                Te.s("4.信徒增益:", style, "每有一名存活的普莱尼信徒，普莱尼每秒回复", "25", ChatFormatting.GREEN, "生命值。")
        );
    }

    @Override
    public void summonModule(Level level) {
        Mob boss = spawnBossAt(level, pos);
        level.addFreshEntity(boss);
        // Boss 必须固定是 mobList[0]：NoTeamInstance 用 mobList.get(0) 判死，bossInfoList 也按同一下标取血量。
        mobList.add(boss);
        ServerBossEvent serverBossEvent = (ServerBossEvent) (new ServerBossEvent(boss.getDisplayName(), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.PROGRESS)).setDarkenScreen(true);
        getNearPlayers(level).forEach(player -> {
            serverBossEvent.addPlayer((ServerPlayer) player);
        });
        bossInfoList.add(serverBossEvent);

        List<Vec3> offset = List.of(
                new Vec3(1, 0, 0),
                new Vec3(-1, 0, 0),
                new Vec3(0, 0, 1),
                new Vec3(0, 0, -1)
        );
        for (int i = 0 ; i < 4 ; i ++) {
            spawnFollower(level, pos.add(offset.get(i)));
        }
    }

    /**
     * AI-Generated, 2026-12-13
     * 创建一只「普莱尼」，完成「创建 + 设名 + 设属性 + 装备」，供副本与本源回廊等外部系统共用，
     * 避免在别处复制一份 Boss 数值。
     * <p>
     * <b>属性档案与副本完全一致</b>：走 {@link #applyBossAttributes(Mob, String, MobAttributes)}
     * （角色 {@code "main"}），最终 profile 为 {@code PlainInstance.main}，
     * 因此 {@code /vmd bossattr} 对它的调整同样生效。
     * <p>
     * <b>只构建怪物，不负责入场</b>：调用方负责 {@code level.addFreshEntity(boss)} 与收集。
     * <b>血量按副本当前人数</b>；本源回廊走 {@link #spawnBossAt(Level, Vec3, int)} 固定传 1。
     * <b>不</b>负责 BossBar、{@link #mobList}、信徒与奖励：这些属于副本流程，由 {@link #summonModule(Level)}
     * 自行处理。
     *
     * @param level    生成维度
     * @param spawnPos 生成位置；副本传固定 {@link #POS}，本源回廊传对应波次的刷新点
     * @return 已设置好名称 / 属性 / 装备，尚未加入世界、也未加入 {@link #mobList} 的普莱尼
     */
    public Mob spawnBossAt(Level level, Vec3 spawnPos) {
        return spawnBossAt(level, spawnPos, Math.max(1, players.size()));
    }

    /**
     * AI-Generated, 2026-12-13
     * 按指定玩家数构建普莱尼：副本按实际人数，本源回廊固定传 1（固定 1 人血量，不读 {@code players}）。
     *
     * @param playerCount 参与人数，内部按 {@code Math.max(1, playerCount)} 处理
     */
    public Mob spawnBossAt(Level level, Vec3 spawnPos, int playerCount) {
        PlainieMob boss = new PlainieMob(ModEntityType.PLAINIE.get(), level);
        // ⚠ 顺序不能变：必须「先设置显示名，再登记属性」。
        // PlainieMob 继承的 VmdSkinMonster#ensureMobAttributes() 会在首个 tick() 兜底登记一套属性，
        // 它先判 MobSpawn.MobBaseAttributes.isRegisteredMob(this)；而 setMobBaseAttributes 是用
        // 「当前显示名」（Lv.20 普莱尼）作 key 写表的，只要 applyBossAttributes 已经登记过，
        // 兜底就会跳过，不会用 PlainieMob 自带的 300 血覆盖副本的 3000 血。
        // 顺序写反的后果：Boss 只有 300 血，既不报错也不崩溃，极难排查。
        MobSpawn.setMobCustomName(boss, Component.literal("普莱尼").withStyle(CustomStyle.styleOfPlain), BOSS_LEVEL);
        MobSpawn.MobBaseAttributes.xpLevel.put(MobSpawn.getMobOriginName(boss), BOSS_LEVEL);
        applyBossAttributes(boss, "main", getMainMobAttributes(playerCount));
        // 主手「生机权杖-X」由 PlainieMob 构造器自己带，副本不覆盖（皮肤怪的手持物就是它的外观与动作语义）。
        boss.moveTo(spawnPos);
        MobSpawn.setCanNotAddSlowDownOrImprison(boss);
        return boss;
    }

    /**
     * AI-Generated, 2026-12-12
     * 召唤一名「普莱尼信徒」（{@link PlainieFollower}，0.3 倍普莱尼模型 + 平原短匕 + 主动近战）。
     * <p>
     * <b>顺序不能变：先设显示名 → 再登记属性 → 最后 addFreshEntity。</b>
     * {@code VmdSkinMonster#ensureMobAttributes()} 会在首个 tick 兜底登记一套属性，
     * 它先判 {@code MobSpawn.MobBaseAttributes.isRegisteredMob(this)}；
     * 而新 API {@code setMobBaseAttributes(Mob, MobAttributes)} 用<b>显示全名</b>（"Lv.5 普莱尼信徒"）作 key 写表，
     * {@code isRegisteredMob} 查的也正是这个全名。顺序写反的后果：
     * 首个 tick 会按默认值再登记一次，把副本指定的生命 / 攻击覆盖掉，且不报错、极难排查。
     * <p>
     * <b>为什么必须用新 API（{@link MobSpawn.MobBaseAttributes#setMobBaseAttributes(Mob, MobAttributes)}）</b>：
     * 旧的 double 重载用 {@code getMobOriginName(mob)}（去掉 "Lv.xx " 前缀的名字）作 key 写表，
     * 而 {@code MobAttributes.attackDamage(mob)} 先按显示全名查、查不到才退回去前缀名；
     * 两者混用时 {@code isRegisteredMob} 首次就可能查不到，触发上面那次覆盖。
     * 统一用全名写、全名查，才不会出现两套 key。
     * <p>
     * <b>为什么 {@code mobList.add} 必须保留</b>：副本机制用 {@code mobList.stream().skip(1)}
     * 数存活信徒给 Boss 回血（{@code tickModule}），Boss 固定是索引 0，信徒是索引 ≥ 1；
     * 不 add 就等于「信徒不参与回血机制」。
     */
    private void spawnFollower(Level level, Vec3 pos) {
        PlainieFollower follower = new PlainieFollower(ModEntityType.PLAINIE_FOLLOWER.get(), level);
        // ① 先写显示名：属性表的 key 就是它
        MobSpawn.setMobCustomName(follower, Te.s("普莱尼信徒"), 5);
        // ② 再登记属性：攻 100 / 防 40 / 法防 40 / 暴击 0.2 / 暴伤 1 / 生命 1000 / 移速 0.2
        //    （参数顺序见 MobAttributes 构造器：…, healthSteal, maxHealth, movementSpeed）
        MobSpawn.MobBaseAttributes.setMobBaseAttributes(follower,
                new MobAttributes(100, 40, 40, 0.2, 1, 0, 0, 0, FOLLOWER_MAX_HEALTH, 0.2));
        // ③ 最后入场
        follower.moveTo(pos);
        level.addFreshEntity(follower);
        mobList.add(follower);
    }

    @Override
    public void exReward(Player player) {
        Guide.trigV2(player, Guide.StageV2.DEFEAT_PLAIN_BOSS);
    }

    @Override
    public boolean allowReward(Player player) {
        return player.experienceLevel >= 5;
    }

    @Override
    public Component allowRewardCondition() {
        return Te.s("需要达到", Utils.getLevelDescription(5), "才能获取奖励");
    }

    public List<ItemAndRate> getRewardList() {
        return List.of(new ItemAndRate(ModItems.PLAIN_BOSS_SOUL.get(), 2),
                new ItemAndRate(ModItems.PLAIN_BOSS_SCEPTRE.get(), 0.02),
                new ItemAndRate(ModItems.PLAIN_NECKLACE.get(), 0.16),
                new ItemAndRate(ModItems.PLAIN_ATTACK_RING_0.get(), 0.1),
                new ItemAndRate(ModItems.PLAIN_MANA_RING_0.get(), 0.1),
                new ItemAndRate(ModItems.PLAIN_HEALTH_RING_0.get(), 0.1),
                new ItemAndRate(ModItems.PLAIN_DEFENCE_RING_0.get(), 0.1),
                new ItemAndRate(ModItems.WORLD_SOUL_2.get(), 0.25),
                new ItemAndRate(ModItems.GOLD_COIN_BAG.get(), 0.1),
                ItemAndRate.ofExp(10, BOSS_LEVEL)
        );
    }

    @Override
    public List<ItemAndRate> getFirstClearRewards() {
        return List.of(
                new ItemAndRate(ModItems.PLAIN_ATTACK_RING_0.get(), 1),
                new ItemAndRate(ModItems.PLAIN_MANA_RING_0.get(), 1),
                new ItemAndRate(ModItems.PLAIN_HEALTH_RING_0.get(), 1),
                new ItemAndRate(ModItems.PLAIN_DEFENCE_RING_0.get(), 1)
        );
    }

    @Override
    public String getKillCountDataKey() {
        return "PlainBoss";
    }

    @Override
    public Item getSummonNeedItem() {
        return ModItems.PLAIN_SOUL.get();
    }

    @Override
    public Item getRewardNeedItem() {
        return ModItems.REASON.get();
    }

    @Override
    public int getRewardNeedItemCount() {
        return 1;
    }
}
