package fun.wraq.series.overworld.chapter1.mine;

import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.forge.IgnoreForgeQuality;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.func.StableAttributesModifier;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber
public class IronHelmet extends WraqArmor implements IgnoreForgeQuality {
    private static final int DURATION_SECONDS = 8;
    private static final int REGEN_PERCENT = 1;

    public IronHelmet() {
        super(ArmorMaterials.IRON, Type.HELMET, new Properties().rarity(CustomStyle.StoneItalic));
        Utils.defence.put(this, 30d);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfStone;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionPassive(components, Component.literal("铁铁铁铁铁头").withStyle(getMainStyle()));
        components.add(Component.literal(" 受到伤害后，获得").withStyle(ChatFormatting.WHITE)
                .append(ComponentUtils.AttributeDescription.healthRecover(REGEN_PERCENT + "%"))
                .append("，持续" + DURATION_SECONDS + "s。"));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfChapterI();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onVanillaDamage(LivingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getAmount() > 0
                && event.getAmount() < player.getHealth()) {
            onDamage(player);
        }
    }

    public static void onDamage(Player player) {
        if (player instanceof ServerPlayer && player.isAlive()
                && player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof IronHelmet helmet) {
            StableAttributesModifier.addM(player, StableAttributesModifier.playerPercentHealthRecoverModifier,
                    "vmd:iron_helmet", REGEN_PERCENT / 100.0, Tick.get() + DURATION_SECONDS * 20, helmet);
        }
    }
}
