package fun.wraq.render.entity;

import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.SpeedModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import fun.wraq.common.util.Utils;
import fun.wraq.process.func.DelayOperationWithAnimation;
import goblinbob.mobends.compat.ModCompatManager;
import goblinbob.mobends.core.util.BenderHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/** AI-Generated, 2026-12-18 */
@Mod.EventBusSubscriber(modid = Utils.MOD_ID, value = Dist.CLIENT)
public final class PlayerActionAnimation {
    private static final ResourceLocation ACTION_LAYER = new ResourceLocation(Utils.MOD_ID, "animation");
    private static final Map<AbstractClientPlayer, ModifierLayer<IAnimation>> MOBENDS_ACTIONS = new HashMap<>();

    private PlayerActionAnimation() {}

    public static boolean play(AbstractClientPlayer player, String animationId, float speed) {
        if (DelayOperationWithAnimation.Animation.equipRotate.equals(animationId)) {
            EquipRotateAnimation.play(player);
            return true;
        }

        ModifierLayer<IAnimation> fallback = playerAnimatorLayer(player);
        if (DelayOperationWithAnimation.ANIMATION_NONE.equals(animationId)) {
            MOBENDS_ACTIONS.remove(player);
            if (fallback != null) {
                fallback.setAnimation(null);
            }
            return true;
        }
        KeyframeAnimation data = PlayerAnimationRegistry.getAnimation(new ResourceLocation(Utils.MOD_ID, animationId));
        if (data == null) {
            return false;
        }

        boolean useMoBends = ModList.get().isLoaded("mobends") && BenderHelper.isEntityAnimated(player)
                && !ModCompatManager.shouldDeferAnimation(player) && !ModCompatManager.isExternallyPosed(player);
        if (!useMoBends && fallback == null) {
            return false;
        }
        // 翻滚的躯干旋转和收腿是同一套全身动作。
        boolean blendLocomotion = !DelayOperationWithAnimation.Animation.rolling.equals(animationId);
        var action = new LocomotionActionAnimation(data, player, useMoBends, blendLocomotion);
        MOBENDS_ACTIONS.remove(player);
        ModifierLayer<IAnimation> layer = fallback;
        if (useMoBends) {
            if (fallback != null) {
                fallback.setAnimation(null);
            }
            layer = new ModifierLayer<>();
            MOBENDS_ACTIONS.put(player, layer);
        }
        while (layer.size() > 0) {
            layer.removeModifier(0);
        }
        layer.addModifierLast(new SpeedModifier(speed));
        layer.setAnimation(action);
        return true;
    }

    public static boolean isPlaying(LivingEntity entity) {
        return entity instanceof AbstractClientPlayer player
                && (moBendsAction(player) != null || isPlayerAnimatorActionActive(player));
    }

    @SuppressWarnings("unchecked")
    private static ModifierLayer<IAnimation> playerAnimatorLayer(AbstractClientPlayer player) {
        return (ModifierLayer<IAnimation>) PlayerAnimationAccess.getPlayerAssociatedData(player).get(ACTION_LAYER);
    }

    private static boolean isPlayerAnimatorActionActive(AbstractClientPlayer player) {
        IAnimation layer = playerAnimatorLayer(player);
        return layer != null && layer.isActive();
    }

    public static IAnimation moBendsAction(LivingEntity entity) {
        IAnimation layer = MOBENDS_ACTIONS.get(entity);
        return layer != null && layer.isActive() ? layer : null;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || MOBENDS_ACTIONS.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        MOBENDS_ACTIONS.entrySet().removeIf(entry -> {
            AbstractClientPlayer player = entry.getKey();
            if (player.level() != minecraft.level || !player.isAlive()
                    || isPlayerAnimatorActionActive(player)) {
                return true;
            }
            var action = entry.getValue();
            if (!minecraft.isPaused()) {
                action.tick();
            }
            return !action.isActive();
        });
    }
}
