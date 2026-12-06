/**
 * AI-Generated, 2026-12-05
 */
package fun.wraq.series.instance.series.taboo;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 困缚禁法头盔「禁忌秘法-狩猎」近战普攻处理器。
 *
 * <p>头盔属于盔甲，无法通过物品自身的命中接口感知近战普攻，因此在原版攻击事件中
 * 以最高优先级触发，保证本次普攻的伤害计算能吃到刚施加的普攻伤害提升。</p>
 */
@Mod.EventBusSubscriber
public class TabooSwiftArmorHandler {

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttackEntity(AttackEntityEvent event) {
        if (event.getEntity().level().isClientSide) {
            return;
        }
        if (!(event.getTarget() instanceof Mob)) {
            return;
        }
        Player player = event.getEntity();
        TabooSwiftArmor.onNormalAttack(player);
    }
}
