package fun.wraq.events.mob.instance;

import fun.wraq.common.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** 玉泽只用于展示，交互实体负责接收点击。两者随领主刷新状态一起清理。 */
@Mod.EventBusSubscriber
public final class BossSummonMarker {
    private static final String MARKER_TAG = "vmd_boss_summon_marker";
    private final Display.ItemDisplay display;
    private final Interaction hitbox;

    BossSummonMarker(ServerLevel level, Vec3 pos) {
        display = new Display.ItemDisplay(EntityType.ITEM_DISPLAY, level);
        CompoundTag render = new CompoundTag();
        render.putString("billboard", "center");
        render.putString("item_display", "gui");
        display.load(render);
        display.getSlot(0).set(ModItems.WORLD_SOUL_4.get().getDefaultInstance());
        display.setPos(pos.add(0, 1.5, 0));
        display.addTag(MARKER_TAG);

        hitbox = new Interaction(EntityType.INTERACTION, level);
        CompoundTag bounds = new CompoundTag();
        bounds.putFloat("width", 1.2f);
        bounds.putFloat("height", 1.2f);
        hitbox.load(bounds);
        hitbox.setPos(pos.add(0, 0.9, 0));
        hitbox.addTag(MARKER_TAG);
        if (!level.addFreshEntity(display) || !level.addFreshEntity(hitbox)) {
            discard();
        }
    }

    boolean isActive() {
        return display.isAlive() && hitbox.isAlive();
    }

    boolean matches(Entity target) {
        return target == hitbox && isActive();
    }

    void dissolve(ServerLevel level) {
        Vec3 center = display.position();
        discard();
        level.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 24, 0.25, 0.25, 0.25, 0.08);
        level.sendParticles(ParticleTypes.ENCHANT, center.x, center.y, center.z, 32, 0.35, 0.35, 0.35, 0.4);
    }

    void discard() {
        display.discard();
        hitbox.discard();
    }

    // 区块重载后由刷新逻辑重建玉泽，丢弃存档中的旧展示和点击区域。
    @SubscribeEvent
    public static void onEntityLoad(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity().getTags().contains(MARKER_TAG)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (click(event.getEntity(), event.getTarget())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(AttackEntityEvent event) {
        if (click(event.getEntity(), event.getTarget())) {
            event.setCanceled(true);
        }
    }

    private static boolean click(Player player, Entity target) {
        if (!(player.level() instanceof ServerLevel level) || !target.getTags().contains(MARKER_TAG)) {
            return false;
        }
        for (NoTeamInstance instance : NoTeamInstanceModule.getMap().getOrDefault(level.dimension(), List.of())) {
            if (instance.clickMarker(level, player, target)) {
                break;
            }
        }
        return true;
    }
}
