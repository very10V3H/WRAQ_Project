package fun.wraq.common.util;

import fun.wraq.common.util.struct.*;
import fun.wraq.files.MarketItemInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class ClientUtils {
    public static boolean UseOfSnowSword = false;

    public static boolean UseOfLakeSword = false;

    public static boolean MusicPlayerIdol = false;
    public static int ParticleRandom = 0;
    public static boolean ParticleFlag = false;
    public static double X;
    public static double Y;
    public static double Z;
    public static double X1;
    public static double Y1;
    public static double Z1;

    public static boolean UseOfSnowSwordParticle = false;
    public static boolean UseOfBow = false;
    public static boolean UseOfSkyBow = false;
    public static Map<UUID, Integer> QuartzSabreClientPlayerUUIDINDEX = new HashMap<>();
    public static Map<UUID, Integer> QuartzSabreClientMonsterUUIDINDEX = new HashMap<>();
    public static boolean GetQuartzSabreMonster = false;
    public static int QuartzSabreParticlePos = -1;
    public static double QuartzSabreParticleIndexX = 0;
    public static double QuartzSabreParticleIndexY = 0;
    public static double QuartzSabreParticleIndexZ = 0;
    public static int Sounds = -1;
    public static int[] DailyMission = new int[20];

    /** AI-Generated, 2026-10-17 待打开的对话页与开关：DialogOpenS2CPacket 写入，ClientPlayerTickEvent 消费。 */
    public static ClientDialogData pendingDialog = null;
    public static boolean openDialogFlag = false;
    public static boolean closeDialogFlag = false;

    public static double AttackDamageC = 0;
    public static double BreakDefenceC = 0;
    public static double CritRateC = 0;
    public static double CritDamageC = 0;
    public static double ManaDamageC = 0;
    public static double BreakManaDefenceC = 0;
    public static double BreakDefence0C = 0;
    public static double ManaReplyC = 0;
    public static double CoolDownC = 0;
    public static double equipmentSkillHaste = 0;
    public static double HealStealC = 0;
    public static double DefenceC = 0;
    public static double ManaDefenceC = 0;
    public static double SpeedC = 0;
    public static double AttackRangeUpC = 0;
    public static double BreakManaDefence0C = 0;
    public static double ExpUpC = 0;
    public static double clientHealthRecover = 0;
    public static double clientSwiftness = 0;
    public static double clientManaHealthSteal = 0;
    public static double clientDodgeRate = 0;
    public static double clientAttackSpeed = 0;

    public static int PlainRune = -1;
    public static int ForestRune = -1;
    public static int VolcanoRune = -1;
    public static int ManaRune = -1;
    public static int NetherRune = -1;
    public static int SnowRune = -1;
    public static int EndRune = -1;
    public static int LakeRune = -1;

    public static int TickCount = 0;
    public static double CritX = 0;
    public static double CritY = 0;
    public static double CritZ = 0;
    public static boolean CritHitFlag = false;
    public static double VBNUM = 0;
    public static double Security0Num = 0;
    public static double Security1Num = 0;
    public static double Security2Num = 0;
    public static double Security3Num = 0;
    public static double SecurityGet = 0;

    public static List<MarketItemInfo> marketInfo = new ArrayList<>();

    public static boolean receiveMarketInfo = false;

    public static boolean IsHandlingPower = false;
    public static boolean IsAdjustingPower = false;
    public static Queue<Integer> PowerQueue = new LinkedList<>();
    public static Map<Integer, Integer> PowerInSlot = new HashMap<>();
    public static boolean BlackForestParticle = false;
    public static boolean NetherParticle = false;
    public static double ChargedCountsSakuraDemonSword = 0;
    public static double ChargedCountsZeusSword = 0;

    public static boolean ChargedFlagSakuraDemonSword = true;
    public static boolean ChargedFlagZeusSword = true;

    public static SkillImage[] Demon_Image = new SkillImage[20];
    public static SkillImage[] Rune_Image = new SkillImage[20];

    public static ResourceLocation[] RuneResourceLocation = {
            null,
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/item/foreststone.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/item/icestone.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/item/manarune.png"),
    };

    public static ResourceLocation[] CdResourceLocation = {
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/cd0.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/cd1.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/cd2.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/cd3.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/cd4.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/cd5.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/cd6.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/cd7.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/cd8.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/cd9.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/cd10.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/cd11.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/cd12.png"),
    };

    public static ResourceLocation[] dCdResourceLocation = {
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/dcd0.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/dcd1.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/dcd2.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/dcd3.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/dcd4.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/dcd5.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/dcd6.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/dcd7.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/dcd8.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/dcd9.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/dcd10.png"),
            new ResourceLocation(fun.wraq.common.util.Utils.MOD_ID, "textures/hud/dcd11.png"),
            new ResourceLocation(Utils.MOD_ID, "textures/hud/dcd12.png"),
    };

    public static class Entropy {
        public static int Forest = 0;
        public static int Volcano = 0;
        public static int Lake = 0;
        public static int Sky = 0;
        public static int Snow = 0;
    }

    public static ArrayList<ManaAttackParticle> manaAttackParticleArrayList = new ArrayList<>();

    public static boolean SkillCacheFlag = true;

    public static HashMap<Integer, Integer> DefencePenetrationParticle = new HashMap<>();
    public static HashMap<Integer, Integer> ManaDefencePenetrationParticle = new HashMap<>();
    public static HashMap<Integer, Integer> SlowDownParticle = new HashMap<>();
    public static HashMap<Integer, Integer> DamageDecreaseParticle = new HashMap<>();

    public static int RollingTick = 0;

    public static void AnimationTickReset() {
        ClientUtils.RollingTick = 0;
    }

    public static void MissionReset() {
        RollingFlag = false;
        RollingRate = 0;
        MissionIndex = 0;
        oldMissionList = new ArrayList<>();
        MissionChange = false;
        ListIndex = 0;
        NavigateIndex = -1;
    }

    public static boolean RollingFlag = false;
    public static boolean rollingAirborne;
    public static double RollingRate = 0;
    public static float rollingYaw = Float.NaN;

    public static boolean Mission = false;
    public static int MissionIndex = 0;

    public static List<OldMission> oldMissionList = new ArrayList<>();

    public static boolean MissionChange = false;
    public static int ListIndex = 0;
    public static int NavigateIndex = -1;

    public static Map<String, ClientPlayerTeam> clientPlayerTeamMap = new HashMap<>();

    public static List<ClientPlayerTeam> clientPlayerTeamList = new ArrayList<>();

    public static void setClientPlayerTeamList() {
        clientPlayerTeamList.clear();
        clientPlayerTeamMap.keySet().forEach(s -> {
            ClientPlayerTeam clientPlayerTeam = clientPlayerTeamMap.get(s);
            if (!clientPlayerTeamList.contains(clientPlayerTeam)) clientPlayerTeamList.add(clientPlayerTeam);
        });
    }

    public static Map<String, Component> TeamPlayerRequestList = new HashMap<>();
    public static Map<String, Component> TeamInviteRequestList = new HashMap<>();

    public static Level clientLevel;

    public static int clientScreenSetFlag = -1;

    public static int clientLevelType = 0;

    public static boolean clientTeamScreenFlag = false;

    public static Map<String, Component> clientPlayerList = new HashMap<>();

    public static int currentPsValue = 0;

    public static int Boss2AnimationMode = -1;

    public static String serverTime;
    public static String lastDailyMissionFinishedTime;

    public static int serverTick;

    public static ItemStack DailyMissionItem;
    public static int DailyMissionItemCount;

    public static ItemStack reputationMissionItem;
    public static int reputationMissionItemCount;
    public static String ReputationMissionStartTime = "";
    public static String ReputationMissionAllowRequestTime = "";

    public static int ReputationNum = 0;
    public static int ScreenCoolDown = 0;

    public static String TradeScreenType = "";
    public static boolean TradeScreenOpenFlag = false;

    public static Mob mobAttribute;

    public static int mobId = 0;
    public static double mobAttack = 0;
    public static double mobDefence = 0;
    public static double mobManaDefence = 0;
    public static double mobCritRate = 0;
    public static double mobDefencePenetration = 0;
    public static double mobDefencePenetration0 = 0;
    public static double mobHealthSteal = 0;
    public static double mobCritDamage = 0;
    public static String mobElementType;
    public static double mobElementValue = 0;

    public static Player playerAttribute;
    public static int playerId;

    public static List<Double> playerAttributeList = new ArrayList<>();

    public static int DingCounts = 0;

    public static int SpringInstanceAttackCount = 0;

    public static List<HudIcon> effectTimeLasts = new ArrayList<>();
    public static List<HudIcon> coolDownTimes = new ArrayList<>();
    public static List<HudIcon> debuffTimes = new ArrayList<>();

    public record Effect(String url, String tag, int startTick, int lastTick, int level, boolean forever) {}

    public static int clientPlayerTick = 0;

    public static Map<Mob, List<Effect>> clientMobEffectMap = new HashMap<>();

    public static List<PosAndLastTime> EndRune2Pos = new ArrayList<>();

    public static int EndRune3Type = -1;

    public static boolean EarthPowerFlag = false;

    public static boolean EarthPowerCompute = false;
    public static int EarthPowerType = -1;

    public static int clientPacketLimit = 1000;

    public static Player clientPlayer = null;

    public static EffectTimeLast elementEffects = null;

    public static int missionScreenFlag = -1;

    public static int ipFlag = -1;

    public static boolean isInBattle = false;
    public static boolean inTower;

    public static long tabSwitchLastTime = 0;

    public static Map<UUID, Integer> clientPlayerLevelIdMap = new HashMap<>();
    public static Map<UUID, Vec3> clientPlayerLocationMap = new HashMap<>();

    // AFK System
    public static String afkSelectedMobTypeId = "";
    public static long afkLastHarvestTime = 0;
    public static long afkServerTick = 0;
    public static List<Map<String, String>> afkMobTypeList = new ArrayList<>();
    public static boolean afkScreenOpenFlag = false;
}
