package fun.wraq.series.overworld.chapter2.sky.Armor;

import fun.wraq.common.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/**
 * AI-Generated, 2026-12-05
 * 天空之迹（skyarmorboots）被动「登天」：穿戴时增加 0.5 攀爬高度。
 *
 * <p>使用瞬态属性修饰符而非直接改写 baseValue，避免与平原之戒等其它
 * STEP_HEIGHT_ADDITION 的 baseValue 控制互相覆盖。
 */
@Mod.EventBusSubscriber
public class SkyStepHeightHandler {

    private static final UUID SKY_BOOTS_STEP_HEIGHT_UUID =
            UUID.fromString("6f4b2f4c-9f8e-4b6f-9b3a-1d2c3e4f5a60");
    private static final String SKY_BOOTS_STEP_HEIGHT_NAME = "vmd_sky_boots_step_height";

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (!event.side.isServer() || !event.phase.equals(TickEvent.Phase.END)) {
            return;
        }
        if (!(event.player instanceof ServerPlayer player)) {
            return;
        }
        AttributeInstance stepHeight = player.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());
        if (stepHeight == null) {
            return;
        }
        boolean wearing = player.getItemBySlot(EquipmentSlot.FEET).getItem() == ModItems.SKY_BOOTS.get();
        boolean hasModifier = stepHeight.getModifier(SKY_BOOTS_STEP_HEIGHT_UUID) != null;
        if (wearing && !hasModifier) {
            stepHeight.addTransientModifier(new AttributeModifier(SKY_BOOTS_STEP_HEIGHT_UUID,
                    SKY_BOOTS_STEP_HEIGHT_NAME, 0.5, AttributeModifier.Operation.ADDITION));
        } else if (!wearing && hasModifier) {
            stepHeight.removeModifier(SKY_BOOTS_STEP_HEIGHT_UUID);
        }
    }
}
