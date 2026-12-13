package fun.wraq.events.server;

import fun.wraq.common.equip.WraqCurios;
import fun.wraq.common.util.ItemNbt;
import fun.wraq.common.util.Utils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * AI-Generated, 2026-12-13
 * 登录时清理存量物品上的冗余 NBT，修复“材料因 NBT 差异无法堆叠”的历史数据。
 *
 * <p>历史版本删掉 {@code vmd} 子标签后未清空根 tag，物品会留下空 {@code {}}，
 * 导致与干净物品 {@code ItemStack.matches} 不一致而无法堆叠。本类在玩家登录后
 * 延迟 1 tick（避开登录同步）扫描常用容器，对每个非空物品执行：
 * <ul>
 *     <li>{@link ItemNbt#normalize(ItemStack)}：空的 {@code vmd} 删除；根 tag 为空时 {@code setTag(null)}；</li>
 *     <li>{@link ItemNbt#stripMaterialHideFlags(ItemStack)}：非装备去掉 {@code HideFlags}。</li>
 * </ul>
 *
 * <p>清理只改动上述三类冗余数据，不触碰其它 NBT；操作幂等，重复登录不会出错。
 */
@Mod.EventBusSubscriber(modid = Utils.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class InventoryTagCleanup {

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.level().isClientSide) {
            return;
        }
        // 投递到服务端主线程任务队列：排在当前登录处理之后执行（通常落在下一 tick），
        // 避免与登录时的背包/饰品同步冲突并被随后覆盖。
        player.server.execute(() -> {
            if (player.hasDisconnected()) {
                return;
            }
            cleanPlayerInventory(player);
        });
    }

    /**
     * 扫描玩家常用容器并清理冗余 NBT。只处理服务端。
     */
    private static void cleanPlayerInventory(ServerPlayer player) {
        // 主背包 + 快捷栏
        for (ItemStack stack : player.getInventory().items) {
            cleanStack(stack);
        }
        // 盔甲 + 副手
        for (ItemStack stack : player.getInventory().armor) {
            cleanStack(stack);
        }
        for (ItemStack stack : player.getInventory().offhand) {
            cleanStack(stack);
        }
        // 饰品（Curios）：沿用项目现有的去重饰品列表接口
        for (ItemStack stack : WraqCurios.CuriosAttribute.getDistinctCuriosList(player)) {
            cleanStack(stack);
        }
        // 末影箱（登录时已在服务端加载，登录后修改只会影响之后打开的同步内容）
        for (int i = 0; i < player.getEnderChestInventory().getContainerSize(); i++) {
            cleanStack(player.getEnderChestInventory().getItem(i));
        }
        // 主背包/盔甲/副手走 inventoryMenu（未打开其它 GUI 时即 containerMenu）的逐 tick 同步，
        // 这里主动广播一次，保证登录首 tick 就刷新到客户端。
        player.inventoryMenu.broadcastChanges();
    }

    private static void cleanStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        // 没有任何根 tag 的物品无需处理（空根 {} 的 getTag() 仍非 null，会被正常清理）。
        if (stack.getTag() == null) {
            return;
        }
        ItemNbt.normalize(stack);
        ItemNbt.stripMaterialHideFlags(stack);
    }
}
