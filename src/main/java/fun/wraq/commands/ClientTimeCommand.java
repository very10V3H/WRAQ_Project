package fun.wraq.commands;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "vmd", value = Dist.CLIENT)
public final class ClientTimeCommand {
    private static final int FOLLOW_SERVER = -1;
    private static final int DAY_LENGTH = 24000;
    private static int fixedTime = FOLLOW_SERVER;

    private ClientTimeCommand() {
    }

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        fixedTime = FOLLOW_SERVER;
    }

    @SubscribeEvent
    public static void register(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("clienttime")
                .executes(context -> showStatus(context.getSource()))
                .then(Commands.literal("day")
                        .executes(context -> setTime(context.getSource(), 6000)))
                .then(Commands.literal("set")
                        .then(Commands.argument("time", IntegerArgumentType.integer(0, DAY_LENGTH - 1))
                                .executes(context -> setTime(context.getSource(),
                                        IntegerArgumentType.getInteger(context, "time")))))
                .then(Commands.literal("reset")
                        .executes(context -> setTime(context.getSource(), FOLLOW_SERVER))));
    }

    private static int setTime(CommandSourceStack source, int time) {
        fixedTime = time;
        return showStatus(source);
    }

    private static int showStatus(CommandSourceStack source) {
        ClientLevel level = Minecraft.getInstance().level;
        String status = fixedTime == FOLLOW_SERVER ? "跟随服务器" : "固定为 " + fixedTime + " 刻";
        if (level != null && level.dimension().equals(Level.OVERWORLD)) {
            status += "（服务器当前时间 " + Math.floorMod(level.getDayTime(), DAY_LENGTH) + " 刻）";
        }
        String message = "主世界显示时间已设为" + status;
        source.sendSuccess(() -> Component.literal(message), false);
        return 1;
    }

    public static boolean isFixed() { return fixedTime != FOLLOW_SERVER; }

    public static void setDisplayMinutes(int minutes) {
        fixedTime = minutes < 0 ? FOLLOW_SERVER : Math.floorMod((minutes * 1000 + 59) / 60 - 6000, DAY_LENGTH);
    }

    public static long displayTime(ClientLevel level) {
        return fixedTime != FOLLOW_SERVER && level.dimension().equals(Level.OVERWORLD)
                ? fixedTime : level.getDayTime();
    }
}
