package fun.wraq.series.instance.series.ice.weapon;

import fun.wraq.common.Compute;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.registry.MySound;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.process.func.EffectOnMob;
import fun.wraq.process.func.StableAttributesModifier;
import fun.wraq.process.system.buff.BuffSystem;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 北洋冰系装备共用的「迸晶裂玉 - 寒冰」层数系统。
 */
public class IceWeaponHelper {

    public static final int MAX_LAYERS = 10;
    public static final int DURATION = 200;
    private static final String COLD_TAG = "Ice equip cold";
    private static final Map<Mob, int[]> COLD_LAYERS = new WeakHashMap<>();

    private static int[] getData(Mob mob) {
        int[] data = COLD_LAYERS.get(mob);
        if (data != null && data[1] <= Tick.get()) {
            COLD_LAYERS.remove(mob);
            return null;
        }
        return data;
    }

    public static int getLayers(Mob mob) {
        int[] data = getData(mob);
        return data == null ? 0 : data[0];
    }

    /**
     * 施加一层寒冰：每层降低2%移动速度、1%造成伤害，至多10层。
     */
    public static void addColdLayer(Player player, Mob mob) {
        if (player.level().isClientSide || !mob.isAlive()) return;
        int stacks = Math.min(MAX_LAYERS, getLayers(mob) + 1);
        int stopTick = Tick.get() + DURATION;
        COLD_LAYERS.put(mob, new int[]{stacks, stopTick});
        EffectOnMob.addSlowDownEffect(mob, DURATION, 0.02 * stacks);
        StableAttributesModifier.addM(mob, StableAttributesModifier.mobCauseDamageRateModifier,
                COLD_TAG + " damage reduce", -0.01 * stacks, stopTick);
        BuffSystem.sendMobEffectHudToNearPlayer(mob, "hud/ice_element", COLD_TAG, DURATION, stacks, false, player);
        Compute.createIceParticle(mob);
        MySound.soundToNearPlayer(player, SoundEvents.SNOW_BREAK);
    }

    /**
     * 对10层寒冰的目标造成伤害时获得增益，持续10s。
     */
    public static void checkTenLayersBuff(Player player, Mob mob, Item weapon, boolean spell) {
        if (player.level().isClientSide) return;
        if (getLayers(mob) < MAX_LAYERS) return;
        int stopTick = Tick.get() + DURATION;
        BuffSystem.sendEffectLastTime(player, weapon, DURATION);
        if (spell) {
            StableAttributesModifier.addM(player, StableAttributesModifier.playerManaPenetrationModifier,
                    COLD_TAG + " mana penetration", 0.25, stopTick);
            StableAttributesModifier.addM(player, StableAttributesModifier.playerPercentManaDamageModifier,
                    COLD_TAG + " mana damage enhance", 0.15, stopTick);
        } else {
            StableAttributesModifier.addM(player, StableAttributesModifier.playerDefencePenetrationModifier,
                    COLD_TAG + " defence penetration", 0.25, stopTick);
            StableAttributesModifier.addM(player, StableAttributesModifier.playerCritDamageModifier,
                    COLD_TAG + " crit damage", 0.25, stopTick);
        }
    }

    public static void description(List<Component> components, boolean spell) {
        ComponentUtils.descriptionPassive(components, Te.s("迸晶裂玉", CustomStyle.styleOfIce));
        components.add(Te.s(" 造成", spell ? "技能伤害" : "暴击", CustomStyle.styleOfIce,
                "时，对目标施加1层", "寒冰", CustomStyle.styleOfIce, "，持续10s，至多10层"));
        components.add(Te.s(" 每层使目标", ComponentUtils.AttributeDescription.movementSpeedDecrease("-2%"),
                "、造成伤害 -1%", CustomStyle.styleOfIce));
        components.add(Te.s(" 对10层", "寒冰", CustomStyle.styleOfIce, "的目标造成伤害时，获得10s ",
                spell ? ComponentUtils.AttributeDescription.manaPenetration("25%")
                        : ComponentUtils.AttributeDescription.defencePenetration("25%"),
                "、", spell ? ComponentUtils.getManaDamageEnhance("15%")
                        : ComponentUtils.AttributeDescription.critDamage("25%")));
    }
}
