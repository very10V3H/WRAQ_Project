package fun.wraq.common.attribute;

import fun.wraq.common.Compute;
import fun.wraq.events.mob.jungle.BlazePowerSpawnController;
import fun.wraq.series.gems.passive.impl.GemOnNormalAttackHit;
import fun.wraq.series.newrunes.chapter2.KazeNewRune;
import fun.wraq.series.newrunes.chapter2.LightningNewRune;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

public class SameTypeModule {
    public static void onNormalAttackHitMob(Player player, Mob mob, int type, double damage) {
        // type : 0 - attack 1 - mana
        LightningNewRune.onHit(player, mob);
        KazeNewRune.onHit(player);
        fun.wraq.series.instance.series.purple.PurpleIronHammer.onNormalHit(player, mob);
        GemOnNormalAttackHit.hit(player, mob, damage);
        BlazePowerSpawnController.onPlayerHitMob(player, mob);
        Compute.onPlayerMainAttack(player, mob);
    }
}
