package fun.wraq.events.modules;

import fun.wraq.common.Compute;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

public class HurtEventModule {

    public static void SabreDamage(Player player, Mob monster) {
        CompoundTag data = player.getPersistentData();
        if (data.contains("QuartzSabreDamage") && data.getDouble("QuartzSabreDamage") > 0) {
            double QuartzSabreDamage = data.getDouble("QuartzSabreDamage");
            data.putDouble("QuartzSabreDamage", 0);
            monster.getPersistentData().putInt("QuartzSabrePos", -1);
            Compute.playerHeal(player, QuartzSabreDamage);
            if (!data.contains("IgnoreFight") || (!data.getBoolean("IgnoreFight")))
                Compute.sendFormatMSG(player, Component.literal("战斗").withStyle(ChatFormatting.DARK_RED),
                        Component.literal("华尔兹提供了额外伤害").append(Component.literal(String.format("%.2f", QuartzSabreDamage)).withStyle(ChatFormatting.GOLD)));
            data.putInt("QuartzSabreSpeedUp", 40);
        }
    }

}
