package fun.wraq.process.system.equipbag;

import fun.wraq.common.util.ClientUtils;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.system.tower.Tower;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraftforge.event.entity.living.LivingSwapItemsEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber
public final class EquipmentLock {
    private EquipmentLock() {}

    public static boolean active(Player player) {
        if (player.level().isClientSide) return ClientUtils.isInBattle || ClientUtils.inTower;
        return Damage.playerIsInBattle(player) || Tower.playerIsChallengingTower(player) != -1;
    }

    public static boolean blocked(Player player) {
        if (!active(player)) return false;
        player.displayClientMessage(Component.literal("战斗中或本源回廊内无法更换装备与饰品"), true);
        return true;
    }

    @SubscribeEvent
    public static void swap(LivingSwapItemsEvent.Hands event) {
        if (event.getEntity() instanceof Player player && blocked(player)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void equipFromHand(PlayerInteractEvent.RightClickItem event) {
        var item = event.getItemStack().getItem();
        if ((item instanceof ArmorItem || item instanceof ElytraItem) && blocked(event.getEntity())) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }
}
