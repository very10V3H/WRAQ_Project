package fun.wraq.process.system.skill.skillv2.bow;

import fun.wraq.common.Compute;
import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.registry.ModSounds;
import fun.wraq.common.registry.MySound;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.process.func.StableAttributesModifier;
import fun.wraq.process.system.buff.BuffSystem;
import fun.wraq.process.system.skill.skillv2.SkillV2;
import fun.wraq.process.system.skill.skillv2.SkillV2BaseSkill;
import fun.wraq.process.system.skill.skillv2.SkillV2AllowInterruptNormalAttack;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public class BowNewSkillBase3_0 extends SkillV2BaseSkill implements SkillV2AllowInterruptNormalAttack {

    public BowNewSkillBase3_0(Component name, int cooldownTick, int manaCost, int professionType, int skillType, int serial) {
        super(name, cooldownTick, manaCost, professionType, skillType, serial);
    }

    @Override
    protected void releaseOperation(Player player) {
        releaseOperation(player, player.getYRot());
    }

    @Override
    protected void releaseOperation(Player player, float movementYaw) {
        MySound.soundToNearPlayer(player, ModSounds.Rolling.get());
        Vec3 direction = Vec3.directionFromRotation(0, movementYaw);
        Compute.sendMotionPacketToPlayer(player, direction.scale(1 + PlayerAttributes.movementSpeedCurrent(player)));
        int skillLevel = getPlayerSkillLevel(player);
        int lastTick = Tick.s(5) + 10 * skillLevel;
        effectExpiredTickMap.put(player, Tick.get() + lastTick);
        BuffSystem.sendEffectLastTime(player, getTexture1Url(), lastTick, 0, false);
        StableAttributesModifier.addM(player, StableAttributesModifier.playerExAttackSpeed,
                "BowNewSkillBase3_0ExAttackSpeedEffect", 0.3, Tick.get() + lastTick);
    }

    public static Map<Player, Integer> effectExpiredTickMap = new WeakHashMap<>();

    @Override
    protected List<Component> getSkillDescription(int level) {
        List<Component> components = new ArrayList<>();
        // 持续时间是 5 + 0.5 * 等级 的线性成长，改用统一的等级公式 helper：
        // 前半段是结果秒数（整数等级不显示 .0），括号内补上成长公式，避免 tooltip 只给一个孤立的秒数。
        // 单位 "s" 留在括号外，与破绽（BowNewSkillPassive0）的 "…层" 写法一致。
        // 样式（styleOfFlexible）必须由 helper 施加：Te.s 对 Component 参数是原样 append，
        // 写在 helper 调用后面的 Style 不会被任何人消费、会被静默丢弃。
        components.add(Te.s("沿移动方向突进，并获得持续",
                SkillV2.getLevelDescription(5, 0.5, level, CustomStyle.styleOfFlexible), "s", "的:"));
        components.add(Te.s(ComponentUtils.AttributeDescription.getAttackSpeed("30%"),
                "与", "箭矢穿透效果", CustomStyle.styleOfEnd));
        components.add(Te.s("箭矢", CustomStyle.styleOfFlexible,
                "每穿过一个敌人，会提升", "33%伤害", CustomStyle.styleOfPower));
        components.add(Te.s("箭矢", CustomStyle.styleOfFlexible, "造成",
                "暴击", CustomStyle.styleOfPower, "将减少", "1s剩余冷却时间", CustomStyle.styleOfWorld));
        components.add(Te.s("支持八向突进，未按方向键时向前突进", ChatFormatting.ITALIC, ChatFormatting.GRAY));
        components.add(Te.s("突进距离随当前移动速度提升", ChatFormatting.ITALIC, ChatFormatting.GRAY));
        return components;
    }

    public static void onCritHit(Player player) {
        SkillV2 skillV2 = getPlayerCurrentSkillByType(player, 3);
        if (skillV2 instanceof BowNewSkillBase3_0) {
            SkillV2.decreaseSkillCooldownTick(player, skillV2, Tick.s(1));
        }
    }

    @Override
    protected int getEachLevelExManaCost() {
        return 5;
    }
}
