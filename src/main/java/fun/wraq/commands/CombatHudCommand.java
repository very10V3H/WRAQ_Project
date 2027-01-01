package fun.wraq.commands;

import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.Properties;

@Mod.EventBusSubscriber(modid = "vmd", value = Dist.CLIENT)
public final class CombatHudCommand {
    public enum Indicator { ACTIVE, SKILL, ROLLING }

    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("vmd-combat-hud.properties");
    private static final EnumSet<Indicator> hidden = EnumSet.noneOf(Indicator.class);

    public static boolean visible(Indicator indicator) {
        return !hidden.contains(indicator);
    }

    @SubscribeEvent
    public static void register(RegisterClientCommandsEvent event) {
        if (Files.isRegularFile(FILE)) {
            try (var input = Files.newInputStream(FILE)) {
                Properties settings = new Properties();
                settings.load(input);
                hidden.clear();
                for (Indicator indicator : Indicator.values()) {
                    if (Boolean.parseBoolean(settings.getProperty(indicator.name()))) hidden.add(indicator);
                }
            } catch (IOException | IllegalArgumentException ex) {
                LogUtils.getLogger().warn("无法读取准星指示设置", ex);
            }
        }
        var root = Commands.literal("combathud").executes(ctx -> {
            ctx.getSource().sendSuccess(() -> Component.literal("隐藏的准星指示 " +
                    (hidden.isEmpty() ? "无" : hidden.toString()) + "  /combathud <hide|show> <ALL|ACTIVE|SKILL|ROLLING>"), false);
            return 1;
        });
        for (boolean hide : new boolean[]{true, false}) {
            var action = Commands.literal(hide ? "hide" : "show");
            action.then(Commands.literal("ALL").executes(ctx ->
                    change(ctx.getSource(), hide, EnumSet.allOf(Indicator.class))));
            for (Indicator indicator : Indicator.values()) {
                action.then(Commands.literal(indicator.name()).executes(ctx ->
                        change(ctx.getSource(), hide, EnumSet.of(indicator))));
            }
            root.then(action);
        }
        event.getDispatcher().register(root);
    }

    private static int change(CommandSourceStack source, boolean hide, EnumSet<Indicator> targets) {
        if (hide) hidden.addAll(targets);
        else hidden.removeAll(targets);
        var settings = new Properties();
        for (Indicator indicator : hidden) settings.setProperty(indicator.name(), "true");
        try (var output = Files.newOutputStream(FILE)) {
            settings.store(output, "Hidden combat HUD indicators");
        } catch (IOException ex) {
            source.sendFailure(Component.literal("设置已生效，但无法保存到本地"));
            return 0;
        }
        source.sendSuccess(() -> Component.literal((hide ? "已隐藏 " : "已显示 ") + targets), false);
        return 1;
    }
}
