package fun.wraq.process.system.skill.skillv2;

import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.process.func.DelayOperationWithAnimation;
import fun.wraq.process.func.effect.SpecialEffectOnPlayer;
import fun.wraq.process.system.skill.skillv2.network.IaijutsuS2CPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber
public final class SkillCharge {
    public static final int RELEASE = -1, CANCEL = -2;
    public static final int HOLD_TICKS = 5;
    public static double scale(int ticks) {
        return 1 + Math.min(25, Math.max(0, ticks - 5)) / 25.0;
    }

    public static Component baseCooldownLine(int ticks) {
        return Te.s("基础冷却时间 ", ticks / Tick.s(1) + "s",
                ChatFormatting.AQUA);
    }

    public interface Chargeable {
        default double manaScale(int ticks) { return 1; }
        boolean accepts(ItemStack stack);
        void releaseCharged(Player player, int ticks);
    }

    private record Hold(SkillV2 skill, int slot, ItemStack weapon, Level level, int start, boolean posing) {
        boolean valid(ServerPlayer p) {
            return p.isAlive() && !p.isSpectator() && p.level() == level && p.getMainHandItem() == weapon
                    && ((Chargeable) skill).accepts(weapon)
                    && SkillV2.getSkillMapBySkillType(slot).get(p.getName().getString()) == skill
                    && !SpecialEffectOnPlayer.inSilent(p) && !SpecialEffectOnPlayer.inVertigo(p);
        }
    }
    private static final Map<Player, Hold> holds = new HashMap<>();

    public static boolean active(Player p) { return holds.containsKey(p); }

    static int heldTicks(Player player, SkillV2 skill) {
        Hold hold = holds.get(player);
        if (hold == null) return 0;
        if (hold.skill != skill) return -1;
        return hold.start < 0 ? 0 : Math.max(0, Tick.get() - hold.start);
    }

    public static boolean begin(ServerPlayer p, int slot) {
        if (fun.wraq.process.system.skill.skillv2.sword.SwordNewSkillFinal1.locksActions(p)) return true;
        String name = p.getName().getString();
        SkillV2 skill = SkillV2.getSkillMapBySkillType(slot).get(name);
        if (!(skill instanceof Chargeable)) return false;
        Hold hold = new Hold(skill, slot, p.getMainHandItem(), p.level(), Tick.get(), false);
        if (active(p) || !hold.valid(p) || SkillV2.playerSkillV2AllowReleaseTickMap
                .getOrDefault(name, Map.of()).getOrDefault(skill, 0) > Tick.get()) return true;
        if (skill instanceof SkillV2AllowInterruptNormalAttack) DelayOperationWithAnimation.beforeReleaseSkill(p);
        SkillV2.clearPendingCast(p);
        if (DelayOperationWithAnimation.hasActiveOperation(p)) {
            // 在上一招后摇中按住，动画槽空闲才开始计时。提前松键仍走原有点按预输入。
            holds.put(p, new Hold(skill, slot, hold.weapon, hold.level, -1, false));
        } else {
            holds.put(p, hold);
        }
        return true;
    }

    public static void end(ServerPlayer p, boolean release) {
        Hold hold = holds.remove(p);
        if (hold == null) return;
        if (hold.posing) IaijutsuS2CPacket.pose(p, false, hold.skill.professionType);
        if (release && hold.valid(p)) {
            int duration = hold.start < 0 ? 0 : Math.max(0, Tick.get() - hold.start);
            hold.skill.onPlayerTryToRelease(p, p.getYRot(), duration);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        Hold hold = holds.get(p);
        if (hold == null) return;
        if (!hold.valid(p)) {
            end(p, false);
        } else if (hold.start < 0 && !DelayOperationWithAnimation.hasActiveOperation(p)) {
            holds.put(p, new Hold(hold.skill, hold.slot, hold.weapon, hold.level, Tick.get(), false));
        } else if (!hold.posing && hold.start >= 0 && Tick.get() - hold.start >= HOLD_TICKS) {
            // 点按不进入循环姿态，也不发送清空动画的 STOP。
            holds.put(p, new Hold(hold.skill, hold.slot, hold.weapon, hold.level, hold.start, true));
            IaijutsuS2CPacket.pose(p, true, hold.skill.professionType);
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        holds.remove(e.getEntity());
    }

    @SubscribeEvent
    public static void stop(ServerStoppedEvent e) { holds.clear(); }
}
