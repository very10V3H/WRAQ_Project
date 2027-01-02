package fun.wraq.process.system.skill.skillv2.fist;

import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.registry.MySound;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.process.system.skill.skillv2.SkillV2;
import fun.wraq.process.system.skill.skillv2.SkillV2AllowReleaseAnyTime;
import fun.wraq.process.system.skill.skillv2.SkillV2FinalSkill;
import fun.wraq.process.system.skill.skillv2.SkillV2InstantCast;
import fun.wraq.projectiles.fist.SpiritBullet;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * AI-Generated, 2026-12-12
 * 拳术终极技能「灵环」：召唤 4 颗灵弹环绕自身 10/11/12/13 秒（按技能等级分段）；
 * 持续期间每次普攻按轮转顺序发射 1 颗（{@code 1.0 + 0.10 * 技能等级}，追踪目标）。
 * 灵弹不叠加「缠斗」层数，但会施加「灵弹标记」供「重击」消耗。
 */
public class FistNewSkillFinal0 extends SkillV2FinalSkill
        implements SkillV2AllowReleaseAnyTime, SkillV2InstantCast {

    /** 单发基础倍率（最终为 1.0 + 0.10 * 技能等级） */
    public static final double ORB_BASE_RATE = 1.0;
    /** 单发每级技能等级增加的倍率 */
    public static final double ORB_EACH_LEVEL_RATE = 0.10;
    /** 环绕半径（格） */
    public static final double ORB_RADIUS = 0.9;
    /** 灵弹索敌距离（格） */
    public static final double SEEK_RANGE = 24;
    /** 灵弹索敌半角（度） */
    public static final double SEEK_HALF_ANGLE = 60;

    private static final java.util.Map<Player, Double> castEnhance = new java.util.WeakHashMap<>();

    public FistNewSkillFinal0(Component name, int cooldownTick, int manaCost, int professionType, int skillType, int serial) {
        super(name, cooldownTick, manaCost, professionType, skillType, serial);
    }

    /**
     * 持续时间（秒）：技能等级 &lt;3 → 10s，&lt;5 → 11s，&lt;8 → 12s，其余 13s。
     * tooltip 的分段区间表与这里同源（起点 [0, 3, 5, 8]），避免改数值忘改表。
     */
    public int getDurationSeconds(int skillLevel) {
        if (skillLevel < 3) {
            return 10;
        } else if (skillLevel < 5) {
            return 11;
        } else if (skillLevel < 8) {
            return 12;
        } else {
            return 13;
        }
    }

    @Override
    protected void releaseOperation(Player player) {
        // AI-Generated, 2026-12-13: 即时技能，不播动画、不占动画槽
        castEnhance.put(player, getEnhanceRate(player));
        FistCombat.startFinal(player, Tick.s(getDurationSeconds(getPlayerSkillLevel(player))));
        MySound.soundToNearPlayer(player, SoundEvents.EVOKER_CAST_SPELL);
    }

    /**
     * 普攻命中节拍处调用：灵环生效时按轮转顺序从环绕位发射 1 颗灵弹。
     */
    public static void onPlayerNormalAttack(Player player) {
        if (!FistCombat.isFinalActive(player)) {
            return;
        }
        SkillV2 skillV2 = getPlayerCurrentSkillByType(player, 4);
        if (!(skillV2 instanceof FistNewSkillFinal0)) {
            return;
        }
        int orbIndex = FistCombat.getNextOrbIndex(player);
        Mob target = FistCombat.getNearestMobInFront(player, SEEK_RANGE, SEEK_HALF_ANGLE);
        Vec3 origin = getOrbPosition(player, orbIndex);
        SpiritBullet bullet = SpiritBullet.shootFrom(player, origin, target,
                (ORB_BASE_RATE + ORB_EACH_LEVEL_RATE * skillV2.getPlayerSkillLevel(player))
                        * (1 + castEnhance.getOrDefault(player, 0.0)));
        // 灵环发射的灵弹同样施加「灵弹标记」，供「重击」消耗增伤/必暴
        bullet.setApplyMark(true);
        // 轮转发射的灵弹：与普通法球发射音效一致
        MySound.soundToNearPlayer(player, SoundEvents.PARROT_IMITATE_EVOKER);
    }

    /** 4 颗环绕灵弹的排布角度（度，屏幕平面） */
    public static final double[] ORB_ANGLES = {30, 70, 110, 150};

    /**
     * 第 index 颗环绕灵弹的世界坐标（tick 对齐版本）：以眼睛位置为圆心，用视线构建 right/up 基向量，
     * 半径 0.9 格，4 颗按 30° / 70° / 110° / 150° 排布。
     * <p>
     * 服务端发射点用这个版本，保证「打出的」与 tick 边界上的渲染位置一致；
     * 客户端逐帧渲染请用 {@link #getOrbPosition(Player, int, float)}，避免每 tick 跳一次造成抽搐。
     */
    public static Vec3 getOrbPosition(Player player, int index) {
        return getOrbPosition(player, index, 1.0F);
    }

    /**
     * 第 index 颗环绕灵弹的世界坐标（逐帧插值版本）：眼睛位置与视线都按 {@code partialTick} 插值，
     * 渲染时每帧连续变化，不会因为锚点只有 20Hz 而抖动。
     */
    public static Vec3 getOrbPosition(Player player, int index, float partialTick) {
        Vec3 eye = player.getEyePosition(partialTick);
        Vec3 look = player.getViewVector(partialTick);
        if (look.lengthSqr() < 1.0E-4) {
            look = new Vec3(0, 0, 1);
        }
        look = look.normalize();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1.0E-4) {
            right = new Vec3(1, 0, 0);
        }
        right = right.normalize();
        Vec3 up = right.cross(look).normalize();
        double angle = Math.toRadians(ORB_ANGLES[Math.floorMod(index, FistCombat.FINAL_ORB_COUNT)]);
        return eye.add(right.scale(Math.cos(angle) * ORB_RADIUS))
                .add(up.scale(Math.sin(angle) * ORB_RADIUS));
    }

    @Override
    protected List<Component> getSkillDescription(int level) {
        List<Component> components = new ArrayList<>();
        components.add(Te.s("召唤", "4颗灵弹", CustomStyle.styleOfFist, "环绕自身，持续",
                getDurationSeconds(level) + "秒", CustomStyle.styleOfFist, "。"));
        components.add(Te.s("持续期间每次", "普攻", CustomStyle.styleOfPower, "会依次发射",
                "1颗", CustomStyle.styleOfFist, "灵弹，对目标造成",
                getRateDescription(ORB_BASE_RATE, ORB_EACH_LEVEL_RATE, level, CustomStyle.styleOfPower),
                "物理伤害。"));
        components.add(Te.s("灵弹", CustomStyle.styleOfFist, "不叠加缠斗层数，但会施加", "灵弹标记",
                CustomStyle.styleOfFist, "，供", "重击", CustomStyle.styleOfPower, "消耗。"));
        components.add(ComponentUtils.getCritDamageInfluenceDescription());
        // 分段区间表必须与 getDurationSeconds 的分段同源：起点 [0, 3, 5, 8] 分别对应
        // <3 / <5 / <8 / 其余 四段；数值直接由 getDurationSeconds(区间起点) 取得。
        int[] bracketStarts = {0, 3, 5, 8};
        String[] bracketValues = new String[bracketStarts.length];
        for (int i = 0; i < bracketStarts.length; i++) {
            bracketValues[i] = getDurationSeconds(bracketStarts[i]) + "s";
        }
        components.addAll(SkillV2.levelBracketLines("持续时间 ", bracketStarts, bracketValues));
        return components;
    }

    @Override
    protected int getEachLevelExManaCost() {
        return 10;
    }
}
