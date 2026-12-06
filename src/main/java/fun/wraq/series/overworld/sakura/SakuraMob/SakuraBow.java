package fun.wraq.series.overworld.sakura.SakuraMob;

import fun.wraq.common.Compute;
import fun.wraq.common.equip.WraqBow;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.oncostmana.OnCostManaEquip;
import fun.wraq.common.impl.onhit.OnHitEffectEquip;
import fun.wraq.common.fast.Te;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.func.StableAttributesModifier;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public class SakuraBow extends WraqBow implements OnHitEffectEquip, OnCostManaEquip {

    private static final Map<Player, Integer> CHARGE_MAP = new WeakHashMap<>();
    private static final Map<Player, Integer> BLESS_END_TICK_MAP = new WeakHashMap<>();
    private static final String CHARGE_MOVEMENT_SPEED_TAG = "SakuraBow charge movement speed";
    private static final String BLESS_TAG = "SakuraBow bless";
    private static final int CHARGE_MAX = 100;
    private static final int CHARGE_PER_HIT = 10;
    private static final int BLESS_DURATION = 200;

    public SakuraBow(Properties p_40524_) {
        super(p_40524_);
        Utils.levelRequire.put(this, 132);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfSakura;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        Style style = getMainStyle();
        ComponentUtils.descriptionPassive(components, Te.s("樱灵之息", style));
        components.add(Component.literal(" 普通攻击命中时积攒").withStyle(ChatFormatting.WHITE).
                append(Component.literal("樱灵之息").withStyle(style)).
                append(Component.literal("，至多100层").withStyle(ChatFormatting.WHITE)));
        components.add(Component.literal(" 每5层提供").withStyle(ChatFormatting.WHITE).
                append(ComponentUtils.AttributeDescription.movementSpeed("1%")));
        ComponentUtils.descriptionPassive(components, Te.s("妖化樱灵祝福", style));
        components.add(Component.literal(" 樱灵之息充盈时，释放技能将消耗全部层数，获得10s的").withStyle(ChatFormatting.WHITE).
                append(Component.literal("妖化樱灵祝福").withStyle(style)));
        components.add(Component.literal(" 1.").withStyle(CustomStyle.styleOfDemon).
                append(ComponentUtils.AttributeDescription.movementSpeed("25%")));
        components.add(Component.literal(" 2.").withStyle(CustomStyle.styleOfDemon).
                append(ComponentUtils.AttributeDescription.releaseSpeed("25%")));
        components.add(Component.literal(" 3.").withStyle(CustomStyle.styleOfDemon).
                append(ComponentUtils.AttributeDescription.healAmplification("25%")));
        components.add(Component.literal(" 期间不再积攒").withStyle(ChatFormatting.WHITE).
                append(Component.literal("樱灵之息").withStyle(style)));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfSakura();
    }

    @Override
    public void tick(Player player) {
        if (player.level().isClientSide) {
            return;
        }
        int now = Tick.get();
        if (now < BLESS_END_TICK_MAP.getOrDefault(player, 0)) {
            return;
        }
        int charge = CHARGE_MAP.getOrDefault(player, 0);
        if (charge <= 0) {
            return;
        }
        double movementSpeed = Math.floor(charge / 5) * 0.01;
        StableAttributesModifier.addM(player, StableAttributesModifier.playerMovementSpeedModifier,
                CHARGE_MOVEMENT_SPEED_TAG, movementSpeed, now + 2);
    }

    @Override
    public void onHit(Player player, Mob mob) {
        if (player.level().isClientSide) {
            return;
        }
        int now = Tick.get();
        if (now < BLESS_END_TICK_MAP.getOrDefault(player, 0)) {
            return;
        }
        CHARGE_MAP.put(player, Math.min(CHARGE_MAX,
                CHARGE_MAP.getOrDefault(player, 0) + CHARGE_PER_HIT));
    }

    @Override
    public void onCostMana(Player player, double costManaValue) {
        if (player.level().isClientSide) {
            return;
        }
        int now = Tick.get();
        if (now < BLESS_END_TICK_MAP.getOrDefault(player, 0)) {
            return;
        }
        if (CHARGE_MAP.getOrDefault(player, 0) < CHARGE_MAX) {
            return;
        }
        CHARGE_MAP.put(player, 0);
        BLESS_END_TICK_MAP.put(player, now + BLESS_DURATION);
        StableAttributesModifier.addM(player, StableAttributesModifier.playerMovementSpeedModifier,
                BLESS_TAG + " movement speed", 0.25, now + BLESS_DURATION);
        StableAttributesModifier.addM(player, StableAttributesModifier.playerCooldownModifier,
                BLESS_TAG + " release speed", 0.25, now + BLESS_DURATION);
        StableAttributesModifier.addM(player, StableAttributesModifier.playerHealAmplifierModifier,
                BLESS_TAG + " heal amplification", 0.25, now + BLESS_DURATION);
        Compute.sendFormatMSG(player, Component.literal("妖弓").withStyle(CustomStyle.styleOfDemon),
                Component.literal("妖化樱灵祝福已释放。").withStyle(ChatFormatting.WHITE));
    }
}
