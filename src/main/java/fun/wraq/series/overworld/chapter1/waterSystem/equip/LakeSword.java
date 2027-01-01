package fun.wraq.series.overworld.chapter1.waterSystem.equip;

import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.equip.impl.ActiveItem;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.networking.ModNetworking;
import fun.wraq.networking.misc.USE.UtilsLakeSwordS2CPacket;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 蛟龙：不再提供基础属性，仅保留主动「出水」。
 */
public class LakeSword extends WraqSword implements ActiveItem {

    private final int tier;

    public LakeSword(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
    }

    private final int[] coolDownSeconds = new int[]{12, 11, 10, 8};

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfLake;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionActive(components, Component.literal("出水").withStyle(ChatFormatting.BLUE));
        components.add(Component.literal(" 右键向前冲刺"));
        components.add(Te.s(" 主动效果在鞘翅飞行状态的冷却时间将固定为12s", ChatFormatting.GRAY, ChatFormatting.ITALIC));
        ComponentUtils.coolDownTimeDescription(components, coolDownSeconds[tier]);
        ComponentUtils.manaCostDescription(components, 80);
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfChapterI();
    }

    @Override
    public String equipActiveName() {
        return "出水";
    }

    @Override
    public void active(Player player) {
        ModNetworking.sendToClient(new UtilsLakeSwordS2CPacket(true), (ServerPlayer) player);
        List.of(ModItems.LAKE_SWORD_0.get())
                .forEach(item -> {
                    if (player.isFallFlying()) {
                        player.getCooldowns().addCooldown(item, Tick.s(12));
                    } else {
                        player.getCooldowns().addCooldown(item,
                                PlayerAttributes.equipmentCooldownTicks(player, coolDownSeconds[tier] * 20));
                    }
                });
    }

    @Override
    public double manaCost(Player player) {
        return 80;
    }
}
