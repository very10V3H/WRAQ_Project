package fun.wraq.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import fun.wraq.common.equip.WraqMainHandEquip;
import fun.wraq.render.entity.EquipRotateAnimation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** AI-Generated, 2026-12-18 */
@Mixin(ItemInHandRenderer.class)
public class ItemInHandRendererMixin {
    @Inject(method = "renderItem", at = @At("HEAD"))
    private void vmd$applyEquipRotate(LivingEntity entity, ItemStack stack, ItemDisplayContext context,
                                     boolean leftHand, PoseStack poseStack, MultiBufferSource buffers,
                                     int light, CallbackInfo ci) {
        if (!(entity instanceof AbstractClientPlayer player) || !(stack.getItem() instanceof WraqMainHandEquip)) {
            return;
        }
        ItemDisplayContext mainHand = player.getMainArm() == HumanoidArm.LEFT
                ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        if (context == mainHand) {
            // 原版和 Mo' Bends 都在调用前压栈并设置握持位置，绘制后恢复矩阵。
            if (!fun.wraq.render.entity.IaijutsuRenderer.captureGrip(player, poseStack)) {
                EquipRotateAnimation.apply(player, poseStack, Minecraft.getInstance().getFrameTime());
            }
        }
    }
}
