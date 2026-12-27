package fun.wraq.process.system.compute;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.math.BigDecimal;
import java.util.function.Consumer;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

@Mod.EventBusSubscriber
public final class ComputeCommand {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(literal("origincompute").requires(source -> source.hasPermission(2))
                .then(argument("player", EntityArgument.player())
                        .executes(c -> apply(c.getSource(), EntityArgument.getPlayer(c, "player"), ledger -> {}))
                        .then(literal("quota").then(argument("percent", DoubleArgumentType.doubleArg(0, 125))
                                .executes(c -> apply(c.getSource(), EntityArgument.getPlayer(c, "player"),
                                        ledger -> ledger.quota = (int) Math.round(DoubleArgumentType.getDouble(c, "percent") * 1000)))))
                        .then(literal("efficiency")
                                .then(literal("auto").executes(c -> apply(c.getSource(), EntityArgument.getPlayer(c, "player"),
                                        ledger -> ledger.efficiencyOverride = -1)))
                                .then(argument("percent", IntegerArgumentType.integer(0, 99))
                                        .executes(c -> apply(c.getSource(), EntityArgument.getPlayer(c, "player"),
                                                ledger -> ledger.efficiencyOverride = IntegerArgumentType.getInteger(c, "percent")))))));
    }

    private static int apply(CommandSourceStack source, ServerPlayer player, Consumer<QuotaLedger> change) {
        var ledger = OriginCompute.configure(player, change);
        String quota = BigDecimal.valueOf(ledger.quota, 3).stripTrailingZeros().toPlainString();
        source.sendSuccess(() -> Component.literal(player.getScoreboardName() + " · 剩余算力配额 " + quota
                + "% · 利用率加成 " + ledger.efficiency() + "%"
                + (ledger.efficiencyOverride < 0 ? "（回廊自动）" : "（管理员指定）")), false);
        return 1;
    }
}
