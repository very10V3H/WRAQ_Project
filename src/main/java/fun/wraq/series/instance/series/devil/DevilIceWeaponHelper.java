/**
 * AI-Generated, 2026-12-05
 */
package fun.wraq.series.instance.series.devil;

import fun.wraq.common.Compute;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.registry.MySound;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.process.func.EffectOnMob;
import fun.wraq.process.func.StableAttributesModifier;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 魔锥 / 魔光共用的「魔化迸晶裂玉 - 魔冰」层数系统。
 *
 * <p>与冰系装备的寒冰层数互相独立，因此单独维护层数与减速、减伤、减疗效果。</p>
 */
public class DevilIceWeaponHelper {

    public static final int MAX_LAYERS = 10;
    public static final int DURATION = 200;
    private static final String FREEZE_TAG = "Devil equip freeze";
    private static final Map<Mob, int[]> FREEZE_LAYERS = new WeakHashMap<>();

    private static int[] getData(Mob mob) {
        int[] data = FREEZE_LAYERS.get(mob);
        if (data != null && data[1] <= Tick.get()) {
            FREEZE_LAYERS.remove(mob);
            return null;
        }
        return data;
    }

    public static int getLayers(Mob mob) {
        int[] data = getData(mob);
        return data == null ? 0 : data[0];
    }

    /**
     * 施加一层魔冰：每层降低2%移动速度、1%造成伤害、1%治疗效果，持续10s，至多10层。
     */
    public static void addLayer(Player player, Mob mob) {
        if (player.level().isClientSide || !mob.isAlive()) return;
        int stacks = Math.min(MAX_LAYERS, getLayers(mob) + 1);
        int stopTick = Tick.get() + DURATION;
        FREEZE_LAYERS.put(mob, new int[]{stacks, stopTick});
        EffectOnMob.addSlowDownEffect(mob, DURATION, 0.02 * stacks);
        StableAttributesModifier.addM(mob, StableAttributesModifier.mobCauseDamageRateModifier,
                FREEZE_TAG + " damage reduce", -0.01 * stacks, stopTick);
        StableAttributesModifier.addM(mob, StableAttributesModifier.mobHealAmplifierModifier,
                FREEZE_TAG + " heal reduce", -0.01 * stacks, stopTick);
        Compute.createIceParticle(mob);
        MySound.soundToNearPlayer(player, SoundEvents.SNOW_BREAK);
    }

    /**
     * 对10层魔冰的目标造成伤害时获得增益，持续10s。
     */
    public static void checkTenLayersBuff(Player player, Mob mob, boolean spell) {
        if (player.level().isClientSide) return;
        if (getLayers(mob) < MAX_LAYERS) return;
        int stopTick = Tick.get() + DURATION;
        if (spell) {
            StableAttributesModifier.addM(player, StableAttributesModifier.playerManaPenetrationModifier,
                    FREEZE_TAG + " mana penetration", 0.30, stopTick);
            StableAttributesModifier.addM(player, StableAttributesModifier.playerPercentManaDamageModifier,
                    FREEZE_TAG + " mana damage enhance", 0.20, stopTick);
        } else {
            StableAttributesModifier.addM(player, StableAttributesModifier.playerDefencePenetrationModifier,
                    FREEZE_TAG + " defence penetration", 0.30, stopTick);
            StableAttributesModifier.addM(player, StableAttributesModifier.playerCritDamageModifier,
                    FREEZE_TAG + " crit damage", 0.30, stopTick);
        }
    }

    public static void description(List<Component> components, boolean spell) {
        ComponentUtils.descriptionPassive(components, Te.s("魔化迸晶裂玉", CustomStyle.styleOfBloodMana));
        components.add(Component.literal(" 造成").withStyle(ChatFormatting.WHITE).
                append(Component.literal(spell ? "技能伤害" : "暴击").withStyle(CustomStyle.styleOfBloodMana)).
                append(Component.literal("时，对目标施加1层").withStyle(ChatFormatting.WHITE)).
                append(Component.literal("魔冰").withStyle(CustomStyle.styleOfBloodMana)).
                append(Component.literal("，持续10s，至多10层").withStyle(ChatFormatting.WHITE)));
        components.add(Component.literal(" 每层使目标").withStyle(ChatFormatting.WHITE).
                append(ComponentUtils.AttributeDescription.movementSpeedDecrease("2%")).
                append(Component.literal("、").withStyle(ChatFormatting.WHITE)).
                append(Component.literal("造成伤害 -1%").withStyle(CustomStyle.styleOfBloodMana)).
                append(Component.literal("、").withStyle(ChatFormatting.WHITE)).
                append(Component.literal("治疗效果 -1%").withStyle(CustomStyle.styleOfBloodMana)));
        components.add(Component.literal(" 对10层").withStyle(ChatFormatting.WHITE).
                append(Component.literal("魔冰").withStyle(CustomStyle.styleOfBloodMana)).
                append(Component.literal("的目标造成伤害时，获得10s ").withStyle(ChatFormatting.WHITE)).
                append(spell ? ComponentUtils.AttributeDescription.manaPenetration("30%")
                        : ComponentUtils.AttributeDescription.defencePenetration("30%")).
                append(Component.literal("、").withStyle(ChatFormatting.WHITE)).
                append(spell ? Component.literal("20%法术伤害增幅").withStyle(CustomStyle.styleOfBloodMana)
                        : ComponentUtils.AttributeDescription.critDamage("30%")));
    }
}
