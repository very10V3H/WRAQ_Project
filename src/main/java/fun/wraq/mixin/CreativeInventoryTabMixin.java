package fun.wraq.mixin;

import fun.wraq.networking.ModNetworking;
import fun.wraq.render.gui.equipbag.OpenEquipBagC2SPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeInventoryTabMixin {
    @Shadow
    private void selectTab(CreativeModeTab tab) {
        throw new AssertionError();
    }

    // 只处理玩家点击，避免初始化、缩放或切换创造分页时打开服务端容器。
    @Redirect(method = "mouseReleased", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen;selectTab(Lnet/minecraft/world/item/CreativeModeTab;)V"))
    private void vmd$openEquipmentTab(CreativeModeInventoryScreen screen, CreativeModeTab tab) {
        var player = Minecraft.getInstance().player;
        // 创造光标物品不能直接交给服务端背包。Shift 点击保留原版销毁槽入口。
        if (tab.getType() != CreativeModeTab.Type.INVENTORY || player == null || !player.isCreative()
                || Minecraft.getInstance().screen != screen
                || Screen.hasShiftDown() || !player.containerMenu.getCarried().isEmpty()) {
            selectTab(tab);
            return;
        }
        player.clientSideCloseContainer();
        ModNetworking.sendToServer(new OpenEquipBagC2SPacket());
    }
}
