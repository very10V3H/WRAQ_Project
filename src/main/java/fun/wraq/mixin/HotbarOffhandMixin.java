package fun.wraq.mixin;

import fun.wraq.common.util.ItemNbt;
import net.minecraft.client.gui.Gui;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Gui.class)
public abstract class HotbarOffhandMixin {
    // 快捷栏用同一个副手栈判断是否绘制槽框和物品，仅替换渲染用的局部变量。
    @ModifyVariable(method = "renderHotbar", at = @At(value = "STORE", ordinal = 0), ordinal = 0)
    private ItemStack vmd$hideOffhandEquipment(ItemStack stack) {
        return ItemNbt.isEquipment(stack) ? ItemStack.EMPTY : stack;
    }
}
