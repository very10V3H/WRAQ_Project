package fun.wraq.process.system.skill.skillv2;

import fun.wraq.common.Compute;
import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.damage.ModifySkillDamageRateCurios;
import fun.wraq.common.impl.onshoot.OnPowerReleaseCurios;
import fun.wraq.common.impl.onshoot.OnPowerReleaseEquip;
import fun.wraq.common.impl.onshoot.OnReleaseSkillCurios;
import fun.wraq.common.impl.onshoot.OnReleaseSkillEquip;
import fun.wraq.common.impl.skillv2.EnhanceSkillRateEquip;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.networking.ModNetworking;
import fun.wraq.process.func.DelayOperationWithAnimation;
import fun.wraq.process.func.effect.SpecialEffectOnPlayer;
import fun.wraq.process.func.guide.Guide;
import fun.wraq.process.func.power.PowerLogic;
import fun.wraq.process.system.data.PersistentDataUtil;
import fun.wraq.process.system.element.Element;
import fun.wraq.process.system.mastery.MasteryCombat;
import fun.wraq.process.system.skill.skillv2.bow.*;
import fun.wraq.process.system.skill.skillv2.fist.*;
import fun.wraq.process.system.skill.skillv2.mana.*;
import fun.wraq.process.system.skill.skillv2.network.SkillV2CooldownS2CPacket;
import fun.wraq.process.system.skill.skillv2.network.SkillV2InfoS2CPacket;
import fun.wraq.process.system.skill.skillv2.network.SkillV2LeftCooldownS2CPacket;
import fun.wraq.process.system.skill.skillv2.sword.*;
import fun.wraq.render.hud.Mana;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.comsumable.passive.mixture.Mixture;
import fun.wraq.series.gems.passive.impl.GemEnhanceSkillRate;
import fun.wraq.series.holy.ice.curio.IceHolySceptre;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public abstract class SkillV2 {

    public final Component name;
    public final int cooldownTick;
    protected final int manaCost;
    protected final int professionType; // -1 - 未选择 0 - 战士 1 - 弓箭手 2 - 法师
    protected final int skillType; // 0 - 被动 1 - 基础技能1 2 - 基础技能2 3 - 基础技能3 4 - 终极技能
    protected final int serial; // 该技能的序号

    protected SkillV2(Component name, int cooldownTick, int manaCost, int professionType, int skillType, int serial) {
        this.name = name;
        this.cooldownTick = cooldownTick;
        this.manaCost = manaCost;
        this.professionType = professionType;
        this.skillType = skillType;
        this.serial = serial;
    }

    public int getSkillType() {
        return skillType;
    }

    protected abstract boolean canUpgrade(Player player);

    protected abstract List<Component> getUpgradeConditionDescription(int skillLevel);

    protected abstract void upgradeOperation(Player player);

    protected abstract boolean canRelease(Player player);

    protected abstract List<Component> getReleaseConditionDescription();

    protected abstract void releaseOperation(Player player);

    protected void releaseOperation(Player player, float movementYaw) {
        releaseOperation(player);
    }

    protected abstract List<Component> getSkillDescription(int level);

    protected int getCooldownDecrease(Player player) {
        return 0;
    }

    protected int getEachLevelExManaCost() {
        return 0;
    }

    public int getManaCost() {
        return manaCost;
    }

    public int getManaCost(int level) {
        return manaCost + level * getEachLevelExManaCost();
    }

    public double getEnhanceRate(Player player) {
        double enhanceRate = 0;
        enhanceRate += EnhanceSkillRateEquip.getEnhanceRate(player, skillType);
        enhanceRate += GemEnhanceSkillRate.getEnhanceRate(player, skillType);
        enhanceRate += IceHolySceptre.getExSkillDamageRate(player);
        enhanceRate += ModifySkillDamageRateCurios.getModifiedSkillDamageRate(player);
        // 精通：巫术技能伤害/暴击转化/冥火/盈能/暗影突袭
        enhanceRate += MasteryCombat.skillDamage(player, skillType);
        return enhanceRate;
    }

    public static int clientProfessionType = 0;
    public static List<Integer> clientSwordSkillLevel = new ArrayList<>();
    public static List<Integer> clientBowSkillLevel = new ArrayList<>();
    public static List<Integer> clientManaSkillLevel = new ArrayList<>();
    public static List<Integer> clientFistSkillLevel = new ArrayList<>();
    public static List<Integer> clientCurrentSkillSerial = new ArrayList<>();
    public static Map<Integer, Integer> clientLeftCooldownTick = new HashMap<>();
    public static Map<Integer, Integer> clientOriginCooldownTick = new HashMap<>();
    public static int clientLastReleaseTick = 0;
    public static boolean screenRefreshFlag = false;

    public static List<SkillV2> swordSkillV2 = new ArrayList<>();
    public static List<SkillV2> bowSkillV2 = new ArrayList<>();
    public static List<SkillV2> manaSkillV2 = new ArrayList<>();
    public static List<SkillV2> fistSkillV2 = new ArrayList<>();

    public static List<SkillV2> getSwordSkillV2() {
        if (swordSkillV2.isEmpty()) {
            Style style = CustomStyle.styleOfPower;
            swordSkillV2.add(new SwordNewSkillPassive0(Te.s("横扫", style),
                    0, 0, 0, 0, 0));
            swordSkillV2.add(new SwordNewSkillBase1_0(Te.s("居合", style),
                    Tick.s(3), 0, 0, 1, 0));
            swordSkillV2.add(new SwordNewSkillBase2_0(Te.s("招架", style),
                    Tick.s(12), 40, 0, 2, 0));
            swordSkillV2.add(new SwordNewSkillBase2_1(Te.s("决斗", style),
                    Tick.s(12), 80, 0, 2, 1));
            swordSkillV2.add(new SwordNewSkillBase3_0(Te.s("踏前斩", style),
                    Tick.s(8), 20, 0, 3, 0));
            swordSkillV2.add(new SwordNewSkillFinal0(Te.s("注魔之刃", style),
                    Tick.s(30), 100, 0, 4, 0));
            swordSkillV2.add(new SwordNewSkillFinal1(Te.s("刀光剑影", style),
                    Tick.s(30), 100, 0, 4, 1));
        }
        return swordSkillV2;
    }

    public static List<SkillV2> getBowSkillV2() {
        if (bowSkillV2.isEmpty()) {
            Style style = CustomStyle.styleOfFlexible;
            bowSkillV2.add(new BowNewSkillPassive0(Te.s("破绽", style),
                    0, 0, 1, 0, 0));
            bowSkillV2.add(new BowNewSkillBase1_0(Te.s("重矢", style),
                    Tick.s(3), 0, 1, 1, 0));
            bowSkillV2.add(new BowNewSkillBase2_0(Te.s("烈矢", style),
                    Tick.s(10), 40, 1, 2, 0));
            bowSkillV2.add(new BowNewSkillBase2_1(Te.s("焰矢", style),
                    0, 0, 1, 2, 1));
            bowSkillV2.add(new BowNewSkillBase3_0(Te.s("附风", style),
                    Tick.s(20), 40, 1, 3, 0));
            bowSkillV2.add(new BowNewSkillFinal0(Te.s("速射", style),
                    Tick.s(30), 100, 1, 4, 0));
        }
        return bowSkillV2;
    }

    public static List<SkillV2> getManaSkillV2() {
        if (manaSkillV2.isEmpty()) {
            Style style = CustomStyle.styleOfMana;
            manaSkillV2.add(new ManaNewSkillPassive0(Te.s("解析", style),
                    0, 0, 2, 0, 0));
            manaSkillV2.add(new ManaNewSkillBase1_0(Te.s("崩碎", style),
                    Tick.s(3), 30, 2, 1, 0));
            manaSkillV2.add(new ManaNewSkillBase2_0(Te.s("撕裂", style),
                    Tick.s(8), 50, 2, 2, 0));
            manaSkillV2.add(new ManaNewSkillBase2_1(Te.s("魔箭", style),
                    Tick.s(5), 40, 2, 2, 1));
            manaSkillV2.add(new ManaNewSkillBase3_0(Te.s("激化", style),
                    Tick.s(12), 80, 2, 3, 0));
            manaSkillV2.add(new ManaNewSkillFinal0(Te.s("爆裂", style),
                    Tick.s(30), 100, 2, 4, 0));
        }
        return manaSkillV2;
    }

    /**
     * AI-Generated, 2026-12-12
     * 第 4 套技能组「拳术」：被动「缠斗」、1「重击」、2「灵弹」、3「腾空」、终极「灵环」。
     */
    public static List<SkillV2> getFistSkillV2() {
        if (fistSkillV2.isEmpty()) {
            Style style = CustomStyle.styleOfFist;
            fistSkillV2.add(new FistNewSkillPassive0(Te.s("缠斗", style),
                    0, 0, 3, 0, 0));
            fistSkillV2.add(new FistNewSkillBase1_0(Te.s("重击", style),
                    0, 0, 3, 1, 0));
            fistSkillV2.add(new FistNewSkillBase2_0(Te.s("灵弹", style),
                    Tick.s(3), 30, 3, 2, 0));
            fistSkillV2.add(new FistNewSkillBase3_0(Te.s("腾空", style),
                    Tick.s(12), 40, 3, 3, 0));
            fistSkillV2.add(new FistNewSkillFinal0(Te.s("灵环", style),
                    Tick.s(30), 100, 3, 4, 0));
        }
        return fistSkillV2;
    }

    public static List<SkillV2> getSkillV2ListByProfession(int profession) {
        switch (profession) {
            case 1 -> {
                return getBowSkillV2();
            }
            case 2 -> {
                return getManaSkillV2();
            }
            case 3 -> {
                return getFistSkillV2();
            }
            default -> {
                return getSwordSkillV2();
            }
        }
    }

    public static Map<String, Map<SkillV2, Integer>> playerSkillV2AllowReleaseTickMap = new HashMap<>();

    public static Map<String, SkillV2> playerPassiveSkillMap = new HashMap<>();
    public static Map<String, Integer> playerPassiveSkillLevelMap = new HashMap<>();
    public static Map<String, SkillV2> playerSkill1Map = new HashMap<>();
    public static Map<String, Integer> playerSkill1LevelMap = new HashMap<>();
    public static Map<String, SkillV2> playerSkill2Map = new HashMap<>();
    public static Map<String, Integer> playerSkill2LevelMap = new HashMap<>();
    public static Map<String, SkillV2> playerSkill3Map = new HashMap<>();
    public static Map<String, Integer> playerSkill3LevelMap = new HashMap<>();
    public static Map<String, SkillV2> playerFinalSkillMap = new HashMap<>();
    public static Map<String, Integer> playerFinalSkillLevelMap = new HashMap<>();

    public static Map<String, SkillV2> getSkillMapBySkillType(int type) {
        switch (type) {
            default -> {
                return playerPassiveSkillMap;
            }
            case 1 -> {
                return playerSkill1Map;
            }
            case 2 -> {
                return playerSkill2Map;
            }
            case 3 -> {
                return playerSkill3Map;
            }
            case 4 -> {
                return playerFinalSkillMap;
            }
        }
    }

    public static Map<String, Integer> getSkillLevelMapBySkillType(int type) {
        switch (type) {
            default -> {
                return playerPassiveSkillLevelMap;
            }
            case 1 -> {
                return playerSkill1LevelMap;
            }
            case 2 -> {
                return playerSkill2LevelMap;
            }
            case 3 -> {
                return playerSkill3LevelMap;
            }
            case 4 -> {
                return playerFinalSkillLevelMap;
            }
        }
    }

    private static final String SKILL_V2_DATA_KEY = "SkillV2Data";

    private static CompoundTag getSkillV2Data(Player player) {
        return PersistentDataUtil.getPlayerSpecificKeyCompoundTagData(player, SKILL_V2_DATA_KEY);
    }

    private static final String SWORD_SKILL_DATA_KEY = "SwordSkillData";
    private static final String BOW_SKILL_DATA_KEY = "BowSkillData";
    private static final String MANA_SKILL_DATA_KEY = "ManaSkillData";
    private static final String FIST_SKILL_DATA_KEY = "FistSkillData";
    private static final List<String> PROFESSION_DATA_KEYS = List.of(
            SWORD_SKILL_DATA_KEY, BOW_SKILL_DATA_KEY, MANA_SKILL_DATA_KEY, FIST_SKILL_DATA_KEY
    );

    public static CompoundTag getProfessionSkillData(Player player, int type) {
        if (type == -1) {
            return new CompoundTag();
        }

        String dataKey = PROFESSION_DATA_KEYS.get(type);
        CompoundTag data = getSkillV2Data(player);
        if (!data.contains(dataKey)) {
            data.put(dataKey, new CompoundTag());
        }
        return data.getCompound(dataKey);
    }

    public static int getProfessionSkillSerial(Player player, int profession, int skillType) {
        CompoundTag data = getProfessionSkillData(player, profession);
        return data.getInt(getAllSkillSerialDataKey().get(skillType));
    }

    public static List<Integer> getProfessionSkillSerial(Player player, int profession) {
        CompoundTag data = getProfessionSkillData(player, profession);
        List<Integer> skillSerials = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            skillSerials.add(data.getInt(getAllSkillSerialDataKey().get(i)));
        }
        return skillSerials;
    }

    public static void setProfessionSkillSerial(Player player, int profession, int skillType, int serial) {
        CompoundTag data = getProfessionSkillData(player, profession);
        data.putInt(getAllSkillSerialDataKey().get(skillType), serial);
    }

    public static int maxSkillLevel = 12;

    public static int getProfessionSkillLevel(Player player, int profession, int skillType, int serial) {
        CompoundTag data = getProfessionSkillData(player, profession);
        String dataKey = getAllSkillLevelDataKey().get(skillType) + "_" + serial;
        int dataLevel = data.getInt(dataKey);
        if (!data.contains(dataKey) && serial != 0) {
            return -1;
        }
        return dataLevel;
    }

    public static void setProfessionSkillLevel(Player player, int profession, int skillType, int serial, int skillLevel) {
        CompoundTag data = getProfessionSkillData(player, profession);
        data.putInt(getAllSkillLevelDataKey().get(skillType) + "_" + serial, skillLevel);
    }

    public static int getPlayerSkillLevelBySkillV2(Player player, SkillV2 skillV2) {
        return getProfessionSkillLevel(player, skillV2.professionType, skillV2.skillType, skillV2.serial);
    }

    public static String getProfessionSkillElementType(Player player, int professionType, int skillType, int serial) {
        CompoundTag data = getProfessionSkillData(player, professionType);
        SkillV2 skillV2 = getSkillV2(professionType, skillType, serial);
        if (skillV2 instanceof SkillV2ElementEffect) {
            String dataKey = getAllSkillLevelDataKey().get(skillType) + "_" + serial + "_element";
            if (!data.contains(dataKey)) {
                return Element.NULL;
            }
            return data.getString(dataKey);
        }
        return Element.NULL;
    }

    public static void setProfessionSkillElementType(Player player, int professionType, int skillType, int serial,
                                                     String elementType) {
        CompoundTag data = getProfessionSkillData(player, professionType);
        SkillV2 skillV2 = getSkillV2(professionType, skillType, serial);
        if (skillV2 instanceof SkillV2ElementEffect) {
            String dataKey = getAllSkillLevelDataKey().get(skillType) + "_" + serial + "_element";
            data.putString(dataKey, elementType);
        } else {
            sendMSG(player, Te.s("这个技能不能带有元素效果"));
        }
    }

    public static void onPlayerTryToSetSkillElementType(Player player, int skillType, String elementType) {
        SkillV2 skillV2 = getPlayerCurrentSkillByType(player, skillType);
        if (skillV2 instanceof SkillV2ElementEffect) {
            setProfessionSkillElementType(player,
                    skillV2.professionType, skillV2.skillType, skillV2.serial, elementType);
        } else {
            sendMSG(player, Te.s("这个技能不能带有元素效果"));
        }
    }

    private static final String UPDATE_COMPENSATE = "updateCompensate";

    public static void afterVerUpdateLogin(Player player) {
        CompoundTag data = getSkillV2Data(player);
        if (!data.contains(UPDATE_COMPENSATE)) {
            int skillLevel = Math.min(10, player.experienceLevel / 20 + 1);
            data.putBoolean(UPDATE_COMPENSATE, true);
            if (player.experienceLevel > 0) {
                for (int i = 0; i < 3; i++) {
                    for (int j = 0; j < 5; j++) {
                        setProfessionSkillLevel(player, i, j, 0, skillLevel);
                    }
                }
                sendMSG(player, Te.s("作为新增技能组的补偿，你的所有",
                        "技能等级", CustomStyle.styleOfWorld, "被设置为了",
                        " " + skillLevel + "级", CustomStyle.styleOfWorld));
                sendInfoToClient(player);
            }
        }
    }

    private static final String PROFESSION_TYPE = "ProfessionType";

    public static int getProfessionType(Player player) {
        if (!getSkillV2Data(player).contains(PROFESSION_TYPE)) {
            return -1;
        }
        return getSkillV2Data(player).getInt(PROFESSION_TYPE);
    }

    public static void setProfessionType(Player player, int type) {
        getSkillV2Data(player).putInt(PROFESSION_TYPE, type);
        syncSkillV2Data(player);
        Guide.trigV2(player, Guide.StageV2.CHOOSE_SKILL_V2);
    }

    public static final String PASSIVE_SKILL_SERIAL = "PassiveSkillSerial";
    public static final String BASE_SKILL_1_SERIAL = "BaseSkill1Serial";
    public static final String BASE_SKILL_2_SERIAL = "BaseSkill2Serial";
    public static final String BASE_SKILL_3_SERIAL = "BaseSkill3Serial";
    public static final String FINAL_SKILL_SERIAL = "FinalSkillSerial";

    public static List<String> getAllSkillSerialDataKey() {
        return List.of(
                PASSIVE_SKILL_SERIAL,
                BASE_SKILL_1_SERIAL,
                BASE_SKILL_2_SERIAL,
                BASE_SKILL_3_SERIAL,
                FINAL_SKILL_SERIAL
        );
    }

    public static final String BASE_SKILL_1_LEVEL = "BaseSkill1Level";
    public static final String BASE_SKILL_2_LEVEL = "BaseSkill2Level";
    public static final String BASE_SKILL_3_LEVEL = "BaseSkill3Level";
    public static final String FINAL_SKILL_LEVEL = "FinalSkillLevel";
    public static final String PASSIVE_SKILL_LEVEL = "PassiveSkillLevel";

    public static List<String> getAllSkillLevelDataKey() {
        return List.of(
                PASSIVE_SKILL_LEVEL,
                BASE_SKILL_1_LEVEL,
                BASE_SKILL_2_LEVEL,
                BASE_SKILL_3_LEVEL,
                FINAL_SKILL_LEVEL
        );
    }

    @Nullable
    public static SkillV2 getSkillV2(int professionType, int skillType, int serial) {
        return getSkillV2ListByProfession(professionType)
                .stream().filter(skillV2 -> skillV2.skillType == skillType && skillV2.serial == serial)
                .findFirst().orElse(null);
    }

    public static void syncSkillV2Data(Player player) {
        String name = player.getName().getString();
        int profession = getProfessionType(player);
        if (profession == -1) {
            return;
        }
        for (int i = 0; i < 5; i++) {
            int skillSerial = getProfessionSkillSerial(player, profession, i);
            int skillLevel = getProfessionSkillLevel(player, profession, i, skillSerial);
            getSkillMapBySkillType(i).put(name, getSkillV2(profession, i, skillSerial));
            getSkillLevelMapBySkillType(i).put(name, skillLevel);
        }
        sendInfoToClient(player);
    }

    public static void onPlayerTryToReleaseSkillBySkillType(Player player, int skillType) {
        onPlayerTryToReleaseSkillBySkillType(player, skillType, player.getYRot());
    }

    public static void onPlayerTryToReleaseSkillBySkillType(Player player, int skillType, float movementYaw) {
        String name = player.getName().getString();
        Map<String, SkillV2> skillV2Map = getSkillMapBySkillType(skillType);
        if (!skillV2Map.containsKey(name)) {
            return;
        }
        SkillV2 skillV2 = getSkillMapBySkillType(skillType).get(name);
        if (!SkillCharge.active(player)) skillV2.onPlayerTryToRelease(player, movementYaw, 0);
    }

    public static void onPlayerTryToEquipSkill(Player player, int professionType, int skillType, int serial) {
        List<SkillV2> skillV2List = getSkillV2ListByProfession(professionType);
        skillV2List.stream().filter(skillV2 -> {
            return skillV2.skillType == skillType && skillV2.serial == serial;
        }).findAny().ifPresent(skillV2 -> {
            skillV2.onPlayerTryToEquip(player);
        });
        sendInfoToClient(player);
    }

    public static void onPlayerTryToUpgradeSkillByTypeAndSerial(Player player,
                                                                int professionType, int skillType, int serial) {
        List<SkillV2> skillV2List = getSkillV2ListByProfession(professionType);
        skillV2List.stream().filter(skillV2 -> {
            return skillV2.skillType == skillType && skillV2.serial == serial;
        }).findAny().ifPresent(skillV2 -> {
            skillV2.onPlayerTryToUpgrade(player);
        });
        sendInfoToClient(player);
    }

    public int getPlayerSkillLevel(Player player) {
        return getProfessionSkillLevel(player, professionType, skillType, serial);
    }

    protected void onPlayerTryToEquip(Player player) {
        int professionType = getProfessionType(player);
        if (professionType == -1) {
            sendMSG(player, Te.s("请先选择职业"));
            return;
        }

        if (professionType != this.professionType) {
            sendMSG(player, Te.s("这不是当前职业所能使用的技能"));
            return;
        }

        int skillLevel = getPlayerSkillLevel(player);
        if (skillLevel < 0) {
            sendMSG(player, Te.s("暂未习得该技能"));
            return;
        }
        String name = player.getName().getString();
        Map<String, SkillV2> skillV2Map = getSkillMapBySkillType(this.skillType);
        skillV2Map.put(name, this);
        getSkillLevelMapBySkillType(this.skillType).put(name, skillLevel);
        sendMSG(player, Te.s("已装备技能"));
        setProfessionSkillSerial(player, professionType, skillType, serial);
        setProfessionSkillLevel(player, professionType, skillType, serial, skillLevel);
    }

    protected void onPlayerTryToUpgrade(Player player) {
        if (!canUpgrade(player)) {
            sendMSG(player, Te.s("未达到升级条件"));
            return;
        }

        int oldLevel = getPlayerSkillLevel(player);
        setProfessionSkillLevel(player, this.professionType, this.skillType, this.serial, oldLevel + 1);
        if (skillType == 0 && oldLevel == 3) {
            Guide.trigV2(player, Guide.StageV2.PASSIVE_4_LEVEL);
        }
        upgradeOperation(player);
        sendMSG(player, Te.s("升级成功!"));
    }

    protected int getBaseCooldownTicks(int heldTicks) {
        return cooldownTick;
    }

    protected Component getBaseCooldownDescription() {
        int tapTicks = getBaseCooldownTicks(0);
        int chargedTicks = getBaseCooldownTicks(SkillCharge.HOLD_TICKS);
        if (tapTicks != chargedTicks) {
            return Te.s(" 冷却时间:", tapTicks / Tick.s(1) + "s/" + chargedTicks / Tick.s(1) + "s",
                    ChatFormatting.AQUA);
        }
        return tapTicks == 0 ? Te.s("无冷却时间", CustomStyle.styleOfStone)
                : ComponentUtils.getCooldownTimeDescription(tapTicks / Tick.s(1));
    }

    public enum SlotState {
        EMPTY, READY, COOLING, LOW_MANA, BLOCKED;

        private static final SlotState[] STATES = values();

        public static SlotState read(int packed, int slot) {
            int code = (packed >>> (3 * (slot - 1))) & 7;
            return code < STATES.length ? STATES[code] : EMPTY;
        }
    }

    public static int clientSlotStates;

    // 每格三位，只读预览，不触发打断、预输入或精通消耗。
    public static int previewSlots(Player player) {
        if (!player.isAlive() || player.isSpectator() || getProfessionType(player) < 0) return 0;
        String name = player.getName().getString();
        var cooldowns = playerSkillV2AllowReleaseTickMap.getOrDefault(name, Map.of());
        boolean locked = SwordNewSkillFinal1.locksActions(player) || SpecialEffectOnPlayer.inSilent(player);
        boolean free = MasteryCombat.hasFreeSkill(player);
        double mana = Mana.getPlayerCurrentManaNum(player);
        int packed = 0;
        for (int slot = 1; slot <= 4; slot++) {
            SkillV2 skill = getSkillMapBySkillType(slot).get(name);
            if (skill == null || skill instanceof SkillV2PassiveSkill) continue;
            int level = skill.getPlayerSkillLevel(player);
            if (level < 0) continue;
            SlotState state;
            int held = SkillCharge.heldTicks(player, skill);
            if (cooldowns.getOrDefault(skill, 0) > Tick.get()) {
                state = SlotState.COOLING;
            } else if (locked || held < 0 || (skill instanceof SkillCharge.Chargeable charge
                    && !charge.accepts(player.getMainHandItem()))) {
                state = SlotState.BLOCKED;
            } else if (!free && mana < MasteryCombat.modifySkillManaCost(player, slot,
                    (int) skill.castManaCost(player, level, held))) {
                state = SlotState.LOW_MANA;
            } else if (!(skill instanceof SkillV2InstantCast) && DelayOperationWithAnimation.hasActiveOperation(player)
                    && !skill.canInterruptAttack(player)) {
                state = SlotState.BLOCKED;
            } else {
                state = skill instanceof SkillV2AllowReleaseAnyTime || skill.canRelease(player)
                        ? SlotState.READY : SlotState.BLOCKED;
            }
            packed |= state.ordinal() << (3 * (slot - 1));
        }
        return packed;
    }

    protected boolean canInterruptAttack(Player player) {
        return this instanceof SkillV2AllowInterruptNormalAttack && DelayOperationWithAnimation.isNormalAttack(player);
    }

    private double castManaCost(Player player, int level, int heldTicks) {
        double cost = getManaCost(level);
        if (this instanceof SkillCharge.Chargeable charge) {
            cost = Math.round(cost * charge.manaScale(heldTicks));
        }
        return professionType == 2 ? ManaNewSkill.modifyManaCost(player, cost) : cost;
    }

    protected void onPlayerTryToRelease(Player player, float movementYaw, int heldTicks) {
        if (SwordNewSkillFinal1.locksActions(player) || SpecialEffectOnPlayer.inSilent(player)) {
            return;
        }
        String name = player.getName().getString();
        if (!playerSkillV2AllowReleaseTickMap.containsKey(name)) {
            playerSkillV2AllowReleaseTickMap.put(name, new HashMap<>());
        }
        Map<SkillV2, Integer> skillV2AllowReleaseTickMap = playerSkillV2AllowReleaseTickMap.get(name);
        if (skillV2AllowReleaseTickMap.getOrDefault(this, 0) > Tick.get()) {
            return;
        }
        double manaCostValue = castManaCost(player, getPlayerSkillLevel(player), heldTicks);
        // 精通：奥术涌动免蓝、魔力燃烧增耗
        boolean freeSkill = MasteryCombat.beginSkillRelease(player, skillType);
        if (freeSkill) {
            manaCostValue = 0;
        } else {
            manaCostValue = MasteryCombat.modifySkillManaCost(player, skillType, (int) manaCostValue);
        }
        if (this instanceof SkillV2AllowInterruptNormalAttack) {
            DelayOperationWithAnimation.beforeReleaseSkill(player);
        }
        // AI-Generated, 2026-12-13: 即时技能（SkillV2InstantCast）不占动画槽，可在任何动画期间直接施放；
        // 其余技能在动画槽被占用时不施放（不扣蓝/不写冷却/不发冷却包/不提示），只登记一次预输入。
        boolean instant = this instanceof SkillV2InstantCast;
        boolean animationSlotFree = instant || !DelayOperationWithAnimation.hasActiveOperation(player);
        if (!animationSlotFree) {
            // 预输入：只差动画槽（冷却已过、蓝够）时登记最后一次按键，槽空闲后由 tryReleasePending 自动补发
            if (Mana.getPlayerCurrentManaNum(player) >= manaCostValue) {
                setPendingCast(player, skillType, movementYaw);
            }
            return;
        }
        if ((this instanceof SkillV2AllowReleaseAnyTime || canRelease(player))
                && Mana.getPlayerCurrentManaNum(player) >= manaCostValue) {
            Mana.addOrCostPlayerMana(player, -manaCostValue);
            int cooldownAfterModify = getBaseCooldownTicks(heldTicks);
            if (professionType == 2) {
                cooldownAfterModify = ManaNewSkill.modifyCooldown(player, cooldownAfterModify);
            }
            int afterDecreaseCooldownTick
                    = (int) ((cooldownAfterModify - getCooldownDecrease(player))
                    * (1 - PlayerAttributes.coolDownDecrease(player)));
            afterDecreaseCooldownTick = Math.max(0, afterDecreaseCooldownTick);
            // 精通：巫术基础技能冷却降低
            afterDecreaseCooldownTick = MasteryCombat.modifySkillCooldown(
                    player, skillType, afterDecreaseCooldownTick);
            skillV2AllowReleaseTickMap.put(this, Tick.get() + afterDecreaseCooldownTick);
            ModNetworking.sendToClient(new SkillV2CooldownS2CPacket(skillType, afterDecreaseCooldownTick,
                    afterDecreaseCooldownTick), player);
            if (this instanceof SkillCharge.Chargeable charged) charged.releaseCharged(player, heldTicks);
            else releaseOperation(player, movementYaw);
            // 精通：技能释放后的叠层/冷却/蓝耗/终极判定
            MasteryCombat.onSkillRelease(player, skillType, afterDecreaseCooldownTick, manaCostValue);
            // 引导系统：检测剑术技能释放
            if (this.professionType == 0) {
                Guide.trigV2(player, Guide.StageV2.CHOOSE_SWORD_SKILL);
            }
            if (professionType == 2) {
                PowerLogic.playerReleasePower(player);
                OnPowerReleaseEquip.release(player);
                OnPowerReleaseCurios.release(player);
                Mixture.onReleaseNormalAttackOrHit(player);
            }
            OnReleaseSkillCurios.release(player);
            OnReleaseSkillEquip.release(player);
        }
    }

    // ---------------- 服务端技能预输入（只保留最后一次按键） ----------------

    /** 预输入有效期（2s = 40 tick） */
    public static final int PENDING_CAST_TTL_TICK = 40;

    private static final Map<String, PendingCast> pendingCastMap = new HashMap<>();

    private record PendingCast(int skillType, int expireTick, float movementYaw) {
    }

    /**
     * 登记一次预输入。同一玩家重复登记会覆盖，因此只保留最后一次按键。
     */
    private static void setPendingCast(Player player, int skillType, float movementYaw) {
        pendingCastMap.put(player.getName().getString(),
                new PendingCast(skillType, Tick.get() + PENDING_CAST_TTL_TICK, movementYaw));
    }

    public static void clearPendingCast(Player player) {
        pendingCastMap.remove(player.getName().getString());
    }

    /**
     * 每 tick 由 ServerPlayerTickEvent 驱动：动画槽空闲时自动施放待发技能。
     * 超时（2s）或玩家死亡则直接丢弃。
     */
    public static void tryReleasePending(Player player) {
        String name = player.getName().getString();
        PendingCast pending = pendingCastMap.get(name);
        if (pending == null) {
            return;
        }
        boolean expired = Tick.get() > pending.expireTick() || !player.isAlive();
        if (expired) {
            pendingCastMap.remove(name);
            return;
        }
        if (DelayOperationWithAnimation.hasActiveOperation(player)) {
            return;
        }
        // 先移除，防止 onPlayerTryToRelease 内部重入
        pendingCastMap.remove(name);
        onPlayerTryToReleaseSkillBySkillType(player, pending.skillType(), pending.movementYaw());
    }

    public static void decreaseSkillCooldownTick(Player player, SkillV2 skillV2, int decreaseTick) {
        String name = player.getName().getString();
        Map<SkillV2, Integer> map = SkillV2.playerSkillV2AllowReleaseTickMap.getOrDefault(name, null);
        if (map != null) {
            int leftTick = map.getOrDefault(skillV2, 0) - Tick.get();
            leftTick = Math.max(0, leftTick - decreaseTick);
            map.put(skillV2, Tick.get() + leftTick);
            ModNetworking.sendToClient(
                    new SkillV2LeftCooldownS2CPacket(skillV2.getSkillType(), leftTick), player);
        }
    }

    public String getTexture0Url() {
        String professionWord = List.of("sword", "bow", "mana", "fist").get(professionType);
        return "skills/v2/" + professionWord + "/" + professionWord + skillType + "_" + serial + "_0";
    }

    public String getTexture1Url() {
        String professionWord = List.of("sword", "bow", "mana", "fist").get(professionType);
        return "skills/v2/" + professionWord + "/" + professionWord + skillType + "_" + serial;
    }

    public ResourceLocation getTexture0() {
        return new ResourceLocation(Utils.MOD_ID, "textures/" + getTexture0Url() + ".png");
    }

    public ResourceLocation getTexture1() {
        return new ResourceLocation(Utils.MOD_ID, "textures/" + getTexture1Url() + ".png");
    }

    @Nullable
    public static SkillV2 getPlayerCurrentSkillByType(Player player, int type) {
        return getSkillMapBySkillType(type).getOrDefault(player.getName().getString(), null);
    }

    public List<Component> getDescriptionComponents(int skillLevel) {
        List<Component> components = new ArrayList<>();
        components.add(Te.s(name, " ".repeat(8),
                skillLevel > -1 ? Te.s("等级" + skillLevel, ChatFormatting.AQUA)
                        : Te.s("暂未习得", CustomStyle.styleOfStone)));
        components.add(Te.s(getTypeName(skillType), " ".repeat(8),
                getBaseCooldownDescription(),
                " ".repeat(8), manaCost == 0 ? Te.s("无法力消耗", CustomStyle.styleOfStone)
                        : Te.s("法力消耗:", manaCost + skillLevel * getEachLevelExManaCost(),
                        ChatFormatting.LIGHT_PURPLE)));
        ComponentUtils.descriptionDash(components, CustomStyle.styleOfStone);
        components.addAll(getSkillDescription(skillLevel));
        ComponentUtils.descriptionDash(components, CustomStyle.styleOfStone);
        if (skillLevel == maxSkillLevel) {
            components.add(Te.s("技能已达最大等级"));
        } else {
            components.add(Te.s("提升至", "下一技能等级", CustomStyle.styleOfWorld, "，需要:"));
            components.addAll(getUpgradeConditionDescription(skillLevel));
        }
        return components;
    }

    public Component getTypeName() {
        return getTypeName(skillType);
    }

    public static Component getTypeName(int skillType) {
        switch (skillType) {
            case 0 -> {
                return Te.s("被动技能", ChatFormatting.GREEN);
            }
            case 1 -> {
                return Te.s("基础技能 - I", ChatFormatting.AQUA);
            }
            case 2 -> {
                return Te.s("基础技能 - II", ChatFormatting.AQUA);
            }
            case 3 -> {
                return Te.s("基础技能 - III", ChatFormatting.AQUA);
            }
            case 4 -> {
                return Te.s("终极技能", ChatFormatting.LIGHT_PURPLE);
            }
            default -> {
                return Te.s("基础技能", ChatFormatting.AQUA);
            }
        }
    }

    public static Component getProfessionName(int professionType) {
        switch (professionType) {
            case 1 -> {
                return Te.s("弓术", CustomStyle.styleOfFlexible);
            }
            case 2 -> {
                return Te.s("法术", CustomStyle.styleOfMana);
            }
            case 3 -> {
                return Te.s("拳术", CustomStyle.styleOfFist);
            }
            default -> {
                return Te.s("剑术", CustomStyle.styleOfPower);
            }
        }
    }

    /**
     * 技能倍率描述。
     * <p>
     * 前半段沿用原来的换算方式（{@code %.0f%%}，如 0.25 -> 25%），后半段是该倍率的等级成长公式，
     * 例如：{@code 250%(250% + 25% * 技能等级)}。
     * <p>
     * 为什么只有 eachLevelRate != 0 时才追加括号：拳术等技能的倍率与等级完全无关，
     * 若照常输出会得到 “180%(180% + 0% * 技能等级)” 这种误导玩家的文本。
     * <p>
     * 返回值从 String 改为 Component：括号整段需要用 {@link ChatFormatting#AQUA} 单独着色，
     * 而 String 无法承载样式。返回的 Component 可以被 {@code Te.s(...)} 直接当作参数拼接
     * （Te.s 对 Component 参数是原样 append，不再套用相邻的 Style/ChatFormatting）。
     * 倍率数字本身不主动着色，留给外层组件继承颜色，括号内的 AQUA 为显式样式。
     * <p>
     * 需要固定倍率数字的颜色时，必须用下面带 {@link Style} / {@link ChatFormatting} 的重载把样式传进来，
     * 不能像以前（本方法还返回 String 时那样）写在 {@code Te.s(...)} 的参数里：
     * {@code Te.s} 只会把紧跟在 String / Integer 段后面的 Style / ChatFormatting 套到那一段上，
     * Component 段是原样 append、不会消费后面的样式，留在外面的样式会被直接丢弃，
     * 结果就是倍率数字掉回默认白色。
     */
    public static Component getRateDescription(double baseRate, double eachLevelRate, int skillLevel) {
        return getRateDescription(baseRate, eachLevelRate, skillLevel, Style.EMPTY);
    }

    /**
     * 倍率描述，并把 {@code style} 只套在前半段的倍率数字上，括号仍保持自己的 {@link ChatFormatting#AQUA}。
     * <p>
     * 为什么样式必须搬进 helper 而不是留在 {@code Te.s(...)} 里：{@code Te.s} 对 Component 参数是原样 append，
     * 写在这个调用后面的 Style / ChatFormatting 不会被任何人消费、会被静默丢弃。
     * <p>
     * 实现上先给第一段（倍率数字）{@code withStyle}，再 append 括号：
     * {@code Component#append} 返回的是父组件，若反过来对父组件 {@code withStyle}，样式会沿父子关系向下继承，
     * 括号的 AQUA 就有被外层颜色覆盖的风险；先上色再 append 则括号保留自己显式的 AQUA。
     */
    public static Component getRateDescription(double baseRate, double eachLevelRate, int skillLevel, Style style) {
        MutableComponent rateComponent = Component.literal(getRateText(baseRate + eachLevelRate * skillLevel))
                .withStyle(style);
        if (eachLevelRate == 0) {
            return rateComponent;
        }
        // 括号内用的是基础倍率与每级成长，而不是已经乘过等级的最终值。
        return rateComponent.append(Component.literal("(" + getRateText(baseRate)
                + " + " + getRateText(eachLevelRate) + " * 技能等级)")
                .withStyle(ChatFormatting.AQUA));
    }

    /**
     * 同上，{@link ChatFormatting} 版本（如 {@link ChatFormatting#YELLOW}）。
     * 统一转换成 {@link Style} 后走同一个实现，避免两处着色逻辑各自漂移。
     */
    public static Component getRateDescription(double baseRate, double eachLevelRate, int skillLevel,
                                               ChatFormatting formatting) {
        return getRateDescription(baseRate, eachLevelRate, skillLevel, Style.EMPTY.applyFormat(formatting));
    }

    /**
     * 等级公式描述（非百分比），用于「层数 / 数量 / 秒数」这类随等级线性成长、但不是倍率的数值：
     * <pre>
     * 15(10 + 1 * 技能等级)
     * </pre>
     * 前半段是 {@code baseValue + eachLevelValue * skillLevel} 的结果值，括号内是成长公式。
     * <p>
     * 为什么不能直接复用 {@link #getRateDescription}：那套 helper 的参数与输出语义都是「倍率」，
     * 内部会乘 100 并追加 {@code %}（0.25 -> 25%）。层数这类数值一旦乘 100 就变成 "1500%" 这种
     * 没有意义的文本；即使反过来先把层数除 100 再传进去，也只能得到 "15%"（凭空多出一个百分号）。
     * 所以这里单独做一份：数值原样输出、不乘 100、不加 {@code %}，格式化规则见 {@link #getLevelValueText}。
     * <p>
     * 与 {@link #getRateDescription} 保持一致的规则：{@code eachLevelValue == 0} 时只输出结果值、不追加括号，
     * 避免出现 "10(10 + 0 * 技能等级)" 这种误导玩家的文本。
     */
    public static Component getLevelDescription(double baseValue, double eachLevelValue, int skillLevel) {
        return getLevelDescription(baseValue, eachLevelValue, skillLevel, Style.EMPTY);
    }

    /**
     * 等级公式描述，并把 {@code style} 只套在前半段的结果值上，括号仍保持自己的 {@link ChatFormatting#AQUA}。
     * <p>
     * 样式必须由 helper 自己施加、不能留给外层 {@code Te.s(...)}：{@code Te.s} 对 Component 参数是原样 append，
     * 写在这个调用后面的 Style / ChatFormatting 不会被任何人消费、会被静默丢弃。
     * <p>
     * 实现照抄 {@link #getRateDescription}：先给第一段 withStyle，再 append 括号。
     * {@code Component#append} 返回的是父组件，若反过来对父组件 {@code withStyle}，
     * 样式会沿父子关系向下继承、覆盖括号的 AQUA；先上色再 append 则括号保留自己显式的 AQUA。
     */
    public static Component getLevelDescription(double baseValue, double eachLevelValue, int skillLevel, Style style) {
        MutableComponent valueComponent = Component.literal(
                getLevelValueText(baseValue + eachLevelValue * skillLevel)).withStyle(style);
        if (eachLevelValue == 0) {
            return valueComponent;
        }
        // 括号内用的是基础值与每级成长，而不是已经乘过等级的最终值。
        return valueComponent.append(Component.literal("(" + getLevelValueText(baseValue)
                + " + " + getLevelValueText(eachLevelValue) + " * 技能等级)")
                .withStyle(ChatFormatting.AQUA));
    }

    /**
     * 等级公式描述（自定义公式文本），用于成长曲线不是 {@code baseValue + eachLevelValue * 等级}
     * 这种线性形式的技能：
     * <pre>
     * 7(5 + 技能等级 / 2，向下取整)
     * </pre>
     * 前半段是调用方算好的真实结果值，括号内是调用方给出的真实公式文本。
     * <p>
     * 为什么需要这个重载：有的成长公式不是 {@code base + each * 等级} 的线性形式（例如整数除法向下取整），
     * 必须让调用方提供真实公式文本，否则 tooltip 会算错。以速射的箭数 {@code 5 + level / 2}
     * （整数除法）为例：等级 5 的真实箭数是 7（5 + 5 / 2），而套线性 helper
     * {@code getLevelDescription(5, 0.5, level)} 会显示成 "7.5(5 + 0.5 * 技能等级)"，
     * 玩家按半个箭矢去理解就与实际效果对不上。
     * <p>
     * 结果值仍由调用方按真实逻辑算好后传入（{@code displayValue}），helper 只负责格式化与括号着色，
     * 因此不会与技能的实际数值脱节；{@code skillLevel} 保留在签名里是为了与另外几个等级描述的
     * 重载保持调用形式一致（等级对结果的影响已经体现在 displayValue 与 expression 里）。
     *
     * @param displayValue 真实结果值（如 {@code getArrowCount(level)}），格式化规则见 {@link #getLevelValueText}
     * @param expression   括号内展示的完整公式文本，须与 displayValue 同源
     */
    public static Component getLevelDescription(double displayValue, String expression, int skillLevel, Style style) {
        MutableComponent valueComponent = Component.literal(getLevelValueText(displayValue)).withStyle(style);
        // 与 eachLevelValue == 0 时省略括号的规则保持一致：没有公式就只输出结果值。
        if (expression == null || expression.isEmpty()) {
            return valueComponent;
        }
        return valueComponent.append(Component.literal("(" + expression + ")").withStyle(ChatFormatting.AQUA));
    }

    /**
     * 倍率数值转百分比文本：前半段的数值与括号内的数值共用同一处格式化，
     * 保证两边格式一致（25% 而不是 25.0%，2.5 -> 250%）。
     * <p>
     * 精度规则：整数百分比仍按 {@code %.0f} 输出（{@code 250%}），
     * 含小数时保留一位小数（{@code 2.5%} / {@code 0.5%}）。
     * 旧实现固定用 {@code %.0f}，会把 0.025（2.5%）四舍五入成 3%、0.005（0.5%）成 1%，
     * 与技能实际数值不符。这里只改显示，不改任何数值。
     */
    private static String getRateText(double rate) {
        double percent = rate * 100;
        // 浮点误差用 1e-9 的容差判断，避免 0.1 + 0.2 这类累加结果被判成非整数。
        String text = Math.abs(percent - Math.round(percent)) < 1e-9
                ? String.format("%.0f%%", percent)
                : String.format("%.1f%%", percent);
        // String.format 会把 -0.0 输出成 "-0"，统一回 "0%"
        return text.equals("-0%") ? "0%" : text;
    }

    /**
     * 等级公式的数值文本，规则：整数不显示小数（{@code 10} 而不是 {@code 10.0}），
     * 非整数保留一位小数（{@code 1.5} / {@code 0.5}）；不乘 100、不加 {@code %}。
     * <p>
     * 与 {@link #getRateText} 分开是因为两者语义不同：倍率按百分比输出（带 {@code %}），
     * 而层数/数量/秒数既不能乘 100，也不能强行取整（{@code 5 + 0.5 * 等级} 有半个的成长）。
     * 浮点误差用 1e-9 的容差判断，避免 0.1 + 0.2 这类累加结果被判成非整数。
     */
    private static String getLevelValueText(double value) {
        String text = Math.abs(value - Math.round(value)) < 1e-9
                ? String.format("%.0f", value)
                : String.format("%.1f", value);
        // String.format 会把 -0.0 输出成 "-0"，统一回 "0"
        return text.equals("-0") ? "0" : text;
    }

    /**
     * 生成「等级区间 -> 数值」的多行说明，每个区间占一行，用于倍率/时长随等级分段变化的技能：
     * <pre>
     * 等级 0-2：持续时间 5s
     * 等级 3-4：持续时间 6s
     * 等级 5-7：持续时间 7s
     * 等级 8+：持续时间 8s
     * </pre>
     * 只有数值部分（{@code 5s} / {@code 70%}）使用 {@link ChatFormatting#AQUA}，其余文字保持默认样式；
     * 最后一个区间渲染为 {@code N+}，其余区间渲染为 {@code 起点-终点}。
     * <p>
     * 之所以由调用方把区间起点与数值一起传进来：这些分段逻辑写在技能自己的
     * {@code getLastSeconds} / {@code getRate} 里，区间表必须与其同源，
     * 否则改了数值忘了改表，tooltip 就会和实际效果对不上。
     *
     * @param valueLabel    数值前的固定说明（如 "持续时间 "），没有则传 ""
     * @param bracketStarts 每个区间的起始等级（含），长度即区间数
     * @param bracketValues 与 bracketStarts 一一对应的数值文本（如 "5s" / "70%"）
     */
    public static List<Component> levelBracketLines(String valueLabel, int[] bracketStarts,
                                                    String[] bracketValues) {
        List<Component> lines = new ArrayList<>();
        if (bracketStarts.length != bracketValues.length) {
            return lines;
        }
        for (int i = 0; i < bracketStarts.length; i++) {
            String bracket = i == bracketStarts.length - 1
                    ? bracketStarts[i] + "+"
                    : bracketStarts[i] + "-" + (bracketStarts[i + 1] - 1);
            lines.add(Te.s("等级 ", bracket, "：", valueLabel,
                    Te.s(bracketValues[i], ChatFormatting.AQUA)));
        }
        return lines;
    }

    public static void sendMSG(Player player, Component content) {
        Compute.sendFormatMSG(player, Te.s("技能", CustomStyle.styleOfWorld), content);
    }

    public static void sendInfoToClient(Player player) {
        ModNetworking.sendToClient(new SkillV2InfoS2CPacket(getProfessionType(player),
                        getSwordSkillV2().stream().map(skillV2 -> getPlayerSkillLevelBySkillV2(player, skillV2)).toList(),
                        getBowSkillV2().stream().map(skillV2 -> getPlayerSkillLevelBySkillV2(player, skillV2)).toList(),
                        getManaSkillV2().stream().map(skillV2 -> getPlayerSkillLevelBySkillV2(player, skillV2)).toList(),
                        getFistSkillV2().stream().map(skillV2 -> getPlayerSkillLevelBySkillV2(player, skillV2)).toList(),
                        getProfessionSkillSerial(player, getProfessionType(player))),
                player);
    }

    public static void clientTick() {
        for (int i = 1; i <= 4; i++) {
            clientLeftCooldownTick.compute(i, (k, v) -> v == null ? 0 : Math.max(0, v - 1));
        }
    }

    public static double getReleaseDecreaseRate(Player player, double attackSpeedInfluenceRate, double cooldownInfluenceRate) {
        double decreaseRate = 1;
        // 实际每秒攻击次数相对基础 1.5 次/秒的倍率；引导动画时长按该倍率反比缩短。
        double attackSpeedMultiplier = PlayerAttributes.getAttacksPerSecond(player)
                / PlayerAttributes.BASE_ATTACKS_PER_SECOND;
        double attackSpeedDecrease = 1.0 / (1.0 + attackSpeedInfluenceRate * (attackSpeedMultiplier - 1.0));
        decreaseRate *= Math.max(0.05, attackSpeedDecrease);

        double cooldownRate = 0;
        cooldownRate = 0.5 * Math.min(3, PlayerAttributes.powerReleaseSpeed(player)) / 3;
        decreaseRate *= (1 - cooldownRate * cooldownInfluenceRate);
        return decreaseRate;
    }
}
