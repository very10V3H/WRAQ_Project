package fun.wraq.process.func.power;

import fun.wraq.events.mob.instance.instances.element.WardenInstance;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

public class PowerLogic {

    public static WeakHashMap<Player, WraqPower> playerLastTimeReleasePower = new WeakHashMap<>();

    public static Map<String, Map<Item, Integer>> playerPowerCoolDownRecord = new HashMap<>();
    public static WeakHashMap<Player, Integer> playerLastTimeReleasePowerCoolDownTime = new WeakHashMap<>();
    public static WeakHashMap<Player, Double> playerLastTimeReleasePowerManaCost = new WeakHashMap<>();

    public static void ReleaseLastTime(Player player) {
        if (playerLastTimeReleasePower.containsKey(player)) {
            playerLastTimeReleasePower.get(player).release(player);
        }
    }

    public static void PlayerReleasePowerType(Player player, int index) {

    }

    public static void PlayerPowerEffectToMob(Player player, Mob mob) {

    }

    public static void playerReleasePower(Player player) {
        WardenInstance.onPlayerNormalAttackOrReleasePower(player);
    }
}
