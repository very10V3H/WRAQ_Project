package fun.wraq.events.modules;

import fun.wraq.common.Compute;
import fun.wraq.networking.ModNetworking;
import fun.wraq.networking.misc.ParticlePackets.SlowDownParticleS2CPacket;
import fun.wraq.series.overworld.chapter1.mine.MineSword;
import fun.wraq.series.overworld.chapter1.snow.SnowSword;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;

public class AttackEventModule {
    public static void MineSwordAndSnowSwordSlowDownForce(Item item, Mob monster) {
        if (item instanceof MineSword || item instanceof SnowSword) {
            if ((item instanceof MineSword mineSword && mineSword.getWraqTier() == 3) || item instanceof SnowSword) {
                Compute.addSlowDownEffect(monster, 40, 1);
            }
            else {
                Compute.addSlowDownEffect(monster, 40, 2);
            }
            monster.getServer().getPlayerList().getPlayers().forEach(serverPlayer ->
                    ModNetworking.sendToClient(new SlowDownParticleS2CPacket(monster.getId(), 40), serverPlayer));
        }
    }
}
