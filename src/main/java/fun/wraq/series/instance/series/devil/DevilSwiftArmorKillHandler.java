/**
 * AI-Generated, 2026-12-05
 */
package fun.wraq.series.instance.series.devil;

import fun.wraq.common.registry.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 猎魔者足具「猎魔追命」层数获取处理器。
 *
 * <p>足具属于盔甲，不在 {@link fun.wraq.common.impl.onkill.OnKillEffectEquip} 的主手遍历范围内，
 * 因此通过击杀事件为装备了猎魔者足具的玩家叠加层数。</p>
 */
@Mod.EventBusSubscriber
public class DevilSwiftArmorKillHandler {

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide) {
            return;
        }
        if (!(event.getEntity() instanceof Mob)) {
            return;
        }
        if (event.getSource().getEntity() instanceof Player player
                && player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.DEVIL_SWIFT_BOOTS.get())) {
            DevilSwiftArmor.addLayer(player);
        }
    }
}
