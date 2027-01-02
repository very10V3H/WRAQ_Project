package fun.wraq.events.mob;

import fun.wraq.series.dragon.SilverDragonBloodWeapon;
import fun.wraq.series.overworld.cold.sc2.stone.StoneSpiderSpawnController;
import fun.wraq.series.overworld.cold.sc4.SuperColdIronGolemSpawnController;
import net.minecraft.world.entity.Mob;

public class MobDeadModule {
    public static void deadModule(Mob mob) {
        SilverDragonBloodWeapon.onMobDead(mob);
        StoneSpiderSpawnController.onMobDead(mob);
        SuperColdIronGolemSpawnController.onDead(mob);
    }
}
