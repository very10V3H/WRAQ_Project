package fun.wraq.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import fun.wraq.common.util.Utils;
import fun.wraq.process.func.DelayOperationWithAnimation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/** AI-Generated, 2026-12-18 */
@Mod.EventBusSubscriber(modid = Utils.MOD_ID, value = Dist.CLIENT)
public final class EquipRotateAnimation {
    private static final Map<AbstractClientPlayer, KeyframeAnimationPlayer> ACTIVE = new HashMap<>();

    private EquipRotateAnimation() {}

    public static void play(AbstractClientPlayer player) {
        if (PlayerActionAnimation.isPlaying(player)) {
            return;
        }
        var animation = PlayerAnimationRegistry.getAnimation(
                new ResourceLocation(Utils.MOD_ID, DelayOperationWithAnimation.Animation.equipRotate));
        if (animation != null) {
            // 独立求值，避免将纯物品动作注册到人物动画栈。
            ACTIVE.put(player, new KeyframeAnimationPlayer(animation));
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ACTIVE.entrySet().removeIf(entry -> {
            AbstractClientPlayer player = entry.getKey();
            if (player.level() != minecraft.level || !player.isAlive() || PlayerActionAnimation.isPlaying(player)) {
                return true;
            }
            KeyframeAnimationPlayer animation = entry.getValue();
            if (!minecraft.isPaused()) {
                animation.tick();
            }
            return !animation.isActive();
        });
    }

    public static void apply(AbstractClientPlayer player, PoseStack poseStack, float partialTick) {
        KeyframeAnimationPlayer animation = ACTIVE.get(player);
        if (animation == null) {
            return;
        }
        if (PlayerActionAnimation.isPlaying(player)) {
            ACTIVE.remove(player);
            return;
        }
        animation.setupAnim(partialTick);
        // 资源使用右手轨道制作。左惯用手使用镜像后的主手变换。
        Vec3f position = animation.get3DTransform("rightItem", TransformType.POSITION, partialTick, Vec3f.ZERO);
        Vec3f rotation = animation.get3DTransform("rightItem", TransformType.ROTATION, partialTick, Vec3f.ZERO);
        float mirror = player.getMainArm() == HumanoidArm.LEFT ? -1.0F : 1.0F;
        poseStack.translate(mirror * position.getX() / 16, position.getY() / 16, position.getZ() / 16);
        poseStack.mulPose(Axis.ZP.rotation(mirror * rotation.getZ()));
        poseStack.mulPose(Axis.YP.rotation(mirror * rotation.getY()));
        poseStack.mulPose(Axis.XP.rotation(rotation.getX()));
    }
}
