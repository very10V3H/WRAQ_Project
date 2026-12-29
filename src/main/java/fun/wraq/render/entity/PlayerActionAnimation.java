package fun.wraq.render.entity;

import fun.wraq.process.func.RollDirection;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.api.layered.modifier.MirrorModifier;
import dev.kosmx.playerAnim.api.layered.modifier.SpeedModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Ease;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import fun.wraq.common.util.Utils;
import fun.wraq.process.func.DelayOperationWithAnimation;
import goblinbob.mobends.compat.ModCompatManager;
import goblinbob.mobends.core.util.BenderHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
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
    private static final int NORMAL_ATTACK_BLEND_TICKS = 2;
    private static final ResourceLocation ACTION_LAYER = new ResourceLocation(Utils.MOD_ID, "animation");
    private static final Map<AbstractClientPlayer, ModifierLayer<IAnimation>> MOBENDS_ACTIONS = new HashMap<>();

    private PlayerActionAnimation() {}

    public static boolean play(AbstractClientPlayer player, String animationId, float speed) {
        return play(player, animationId, speed, Float.NaN);
    }

    public static boolean play(AbstractClientPlayer player, String animationId, float speed, float yaw) {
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
        IAnimation outgoing = useMoBends ? MOBENDS_ACTIONS.get(player) : fallback.getAnimation();
        boolean rapidBow = DelayOperationWithAnimation.Animation.bursts.equals(animationId);
        if (rapidBow && outgoing instanceof ModifierLayer<?> layer
                && layer.getAnimation() instanceof RapidBowAnimation rapid && rapid.refreshShot()) {
            return true;
        }
        IAnimation action;
        RollDirection roll = RollDirection.forAnimation(animationId);
        if (rapidBow) {
            action = new RapidBowAnimation(data, player, useMoBends);
        } else if (roll != null) {
            action = new RollingAnimation(data, Float.isFinite(yaw) ? yaw : player.getYRot(), roll);
        } else {
            action = new LocomotionActionAnimation(data, player, useMoBends, true);
        }
        var incoming = new ModifierLayer<IAnimation>(action);
        incoming.addModifierLast(new SpeedModifier(speed));
        if ((rapidBow || animationId.startsWith("heavy_arrow_") || animationId.equals("mana_channel_hold")
                || animationId.equals("sword_guard")) && player.getMainArm() == HumanoidArm.LEFT) {
            incoming.addModifierBefore(new MirrorModifier(true));
        }
        if (isNormalAttackTransition(outgoing, animationId, data)
                || rapidBow && isBowAnimation(outgoing)) {
            // 淡化位于攻速修饰器外层，两招按各自的攻速继续推进。
            var fade = AbstractFadeModifier.standardFadeIn(NORMAL_ATTACK_BLEND_TICKS, Ease.INOUTQUAD);
            fade.setBeginAnimation(outgoing);
            incoming.addModifierBefore(fade);
        }

        MOBENDS_ACTIONS.remove(player);
        if (useMoBends) {
            if (fallback != null) {
                fallback.setAnimation(null);
            }
            MOBENDS_ACTIONS.put(player, incoming);
        } else {
            while (fallback.size() > 0) {
                fallback.removeModifier(0);
            }
            fallback.setAnimation(incoming);
        }
        return true;
    }

    private static boolean isBowAnimation(IAnimation animation) {
        return animation instanceof ModifierLayer<?> layer
                && layer.getAnimation() instanceof LocomotionActionAnimation action && action.isActive()
                && (action instanceof RapidBowAnimation
                || matchesAnimation(action, DelayOperationWithAnimation.Animation.bowAttack));
    }

    public static void applyRollingRoot(AbstractClientPlayer player, PoseStack pose, float bodyYaw, float partialTick) {
        IAnimation layer = moBendsAction(player);
        if (layer == null) {
            var fallback = playerAnimatorLayer(player);
            layer = fallback == null ? null : fallback.getAnimation();
        }
        if (layer instanceof ModifierLayer<?> modifiers
                && modifiers.getAnimation() instanceof RollingAnimation roll && roll.isActive()) {
            modifiers.setupAnim(partialTick);
            roll.applyRootTransform(pose, bodyYaw);
        }
    }

    private static boolean isNormalAttackTransition(IAnimation outgoing, String animationId, KeyframeAnimation incoming) {
        if (!(outgoing instanceof ModifierLayer<?> layer)
                || !(layer.getAnimation() instanceof LocomotionActionAnimation previous) || !previous.isActive()) {
            return false;
        }
        if (DelayOperationWithAnimation.Animation.bowAttack.equals(animationId)) {
            return isBowAnimation(outgoing);
        }
        if (DelayOperationWithAnimation.Animation.manaAttack.equals(animationId)) {
            return previous.getData() == incoming;
        }
        String fistFirst = DelayOperationWithAnimation.Animation.fistAttack1;
        String fistSecond = DelayOperationWithAnimation.Animation.fistAttack2;
        String fistIdle = DelayOperationWithAnimation.Animation.fistIdle;
        boolean fistAttack = fistFirst.equals(animationId) || fistSecond.equals(animationId);
        if (fistAttack || fistIdle.equals(animationId)) {
            return matchesAnimation(previous, fistFirst) || matchesAnimation(previous, fistSecond)
                    || (fistAttack && matchesAnimation(previous, fistIdle));
        }
        String otherAttack;
        if (DelayOperationWithAnimation.Animation.swordAttack1.equals(animationId)) {
            otherAttack = DelayOperationWithAnimation.Animation.swordAttack2;
        } else if (DelayOperationWithAnimation.Animation.swordAttack2.equals(animationId)) {
            otherAttack = DelayOperationWithAnimation.Animation.swordAttack1;
        } else {
            return false;
        }
        return previous.getData() == incoming || matchesAnimation(previous, otherAttack);
    }

    private static boolean matchesAnimation(LocomotionActionAnimation action, String animationId) {
        return action.getData() == PlayerAnimationRegistry.getAnimation(new ResourceLocation(Utils.MOD_ID, animationId));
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
