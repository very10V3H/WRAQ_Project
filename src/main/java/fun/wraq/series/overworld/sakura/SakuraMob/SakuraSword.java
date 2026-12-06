package fun.wraq.series.overworld.sakura.SakuraMob;

import fun.wraq.common.Compute;
import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.onhit.OnHitEffectEquip;
import fun.wraq.common.fast.Te;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.networking.ModNetworking;
import fun.wraq.networking.misc.SkillPackets.Charging.ChargedClearS2CPacket;
import fun.wraq.networking.misc.SkillPackets.SkillImageS2CPacket;
import fun.wraq.process.func.StableAttributesModifier;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public class SakuraSword extends WraqSword implements OnHitEffectEquip {

    private static final Map<Player, Double> CHARGE_MAP = new WeakHashMap<>();
    private static final Map<Player, Integer> DEMON_END_TICK_MAP = new WeakHashMap<>();
    private static final String CHARGE_MOVEMENT_SPEED_TAG = "SakuraSword charge movement speed";
    private static final String DEMON_TAG = "SakuraSword demon";
    private static final int CHARGE_MAX = 100;
    private static final int DEMON_DURATION = 200;

    public SakuraSword(Properties properties) {
        super(properties);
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
        components.add(Component.literal(" 移动时积攒").withStyle(ChatFormatting.WHITE).
                append(Component.literal("樱灵之息").withStyle(style)).
                append(Component.literal("，至多100层").withStyle(ChatFormatting.WHITE)));
        components.add(Component.literal(" 每5层提供").withStyle(ChatFormatting.WHITE).
                append(ComponentUtils.AttributeDescription.movementSpeed("1%")));
        ComponentUtils.descriptionPassive(components, Te.s("妖化樱灵之力", style));
        components.add(Component.literal(" 樱灵之息充盈时，普通攻击命中将消耗全部层数，获得10s的").withStyle(ChatFormatting.WHITE).
                append(Component.literal("妖化樱灵之力").withStyle(style)));
        components.add(Component.literal(" 1.").withStyle(CustomStyle.styleOfDemon).
                append(ComponentUtils.AttributeDescription.movementSpeed("25%")));
        components.add(Component.literal(" 2.").withStyle(CustomStyle.styleOfDemon).
                append(ComponentUtils.AttributeDescription.commonDamage("25%")));
        components.add(Component.literal(" 3.").withStyle(CustomStyle.styleOfDemon).
                append(ComponentUtils.AttributeDescription.damageDirectDecrease("25%")));
        components.add(Component.literal(" 期间不再积攒").withStyle(ChatFormatting.WHITE).
                append(Component.literal("樱灵之息").withStyle(style)));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfSakura();
    }

    @Override
    public boolean isFoil(ItemStack p_41453_) {
        return true;
    }

    @Override
    public void tick(Player player) {
        if (player.level().isClientSide) {
            return;
        }
        int now = Tick.get();
        if (now < DEMON_END_TICK_MAP.getOrDefault(player, 0)) {
            return;
        }
        double charge = CHARGE_MAP.getOrDefault(player, 0d);
        if (charge >= CHARGE_MAX) {
            applyChargeMovementSpeed(player, charge, now);
            return;
        }
        double horizontalSpeed = Math.sqrt(Math.pow(player.getDeltaMovement().x, 2)
                + Math.pow(player.getDeltaMovement().z, 2));
        if (horizontalSpeed > 0.05) {
            charge = Math.min(CHARGE_MAX, charge + horizontalSpeed);
            CHARGE_MAP.put(player, charge);
        }
        applyChargeMovementSpeed(player, charge, now);
    }

    private static void applyChargeMovementSpeed(Player player, double charge, int now) {
        double movementSpeed = Math.floor(charge / 5) * 0.01;
        if (movementSpeed > 0) {
            StableAttributesModifier.addM(player, StableAttributesModifier.playerMovementSpeedModifier,
                    CHARGE_MOVEMENT_SPEED_TAG, movementSpeed, now + 2);
        }
    }

    @Override
    public void onHit(Player player, Mob mob) {
        if (player.level().isClientSide) {
            return;
        }
        int now = Tick.get();
        if (now < DEMON_END_TICK_MAP.getOrDefault(player, 0)) {
            return;
        }
        if (CHARGE_MAP.getOrDefault(player, 0d) < CHARGE_MAX) {
            return;
        }
        CHARGE_MAP.put(player, 0d);
        DEMON_END_TICK_MAP.put(player, now + DEMON_DURATION);
        StableAttributesModifier.addM(player, StableAttributesModifier.playerMovementSpeedModifier,
                DEMON_TAG + " movement speed", 0.25, now + DEMON_DURATION);
        StableAttributesModifier.addM(player, StableAttributesModifier.playerWithStandDamageModifier,
                DEMON_TAG + " withstand damage", -0.25, now + DEMON_DURATION);
        StableAttributesModifier.addM(player, StableAttributesModifier.playerCommonDamageEnhance,
                DEMON_TAG + " common damage enhance", 0.25, now + DEMON_DURATION);
        if (player instanceof ServerPlayer serverPlayer) {
            ModNetworking.sendToClient(new ChargedClearS2CPacket(4), serverPlayer);
            ModNetworking.sendToClient(new SkillImageS2CPacket(1, 10, 10, 0, 3), serverPlayer);
        }
        Compute.sendFormatMSG(player, Component.literal("妖刀").withStyle(CustomStyle.styleOfDemon),
                Component.literal("妖化樱灵之力已释放。").withStyle(ChatFormatting.WHITE));
    }

    public static double SakuraDemonSword(Player player, double DamageBeforeDefence) {
        return 0;
    }
}
