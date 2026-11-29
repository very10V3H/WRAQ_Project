package fun.wraq.process.system.equipbag;

import fun.wraq.common.util.Utils;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * AI-Generated, 2026-11-29
 * 八槽装备相关事件处理：
 * 1. 玩家死亡重生（Clone）前：新增 3 槽中的装备与死亡处理保持一致——
 *    非 keepInventory 时掉落并清空，保证不会在 Clone 合并数据时被复制；
 *    keepInventory 时保留（由 Clone 的持久化数据合并自动保留）。
 * 2. 玩家登出时清理容器缓存，避免复用旧玩家实体。
 */
@Mod.EventBusSubscriber(modid = Utils.MOD_ID)
public class EquipBagEvents {

    /**
     * 在 VariousEvents#Clone 合并持久化数据（persistentData.merge）之前调用。
     * 必须在出生点传送之前调用，使掉落物出现在死亡位置。
     */
    public static void beforeCloneMerge(PlayerEvent.Clone event) {
        if (event.getEntity().level().isClientSide || !event.isWasDeath()) {
            return;
        }
        Player oldPlayer = event.getOriginal();
        if (oldPlayer.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            return;
        }
        for (ItemStack stack : EquipBagStorage.getStacks(oldPlayer)) {
            if (stack.isEmpty()) {
                continue;
            }
            oldPlayer.drop(stack.copy(), false, false);
        }
        EquipBagStorage.clear(oldPlayer);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        EquipBagStorage.invalidate(event.getEntity().getUUID());
    }
}
