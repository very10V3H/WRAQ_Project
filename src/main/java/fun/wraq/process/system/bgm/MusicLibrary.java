package fun.wraq.process.system.bgm;

import com.google.gson.Gson;
import com.mojang.logging.LogUtils;
import fun.wraq.common.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.ModList;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

@Mod.EventBusSubscriber(modid = Utils.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MusicLibrary {
    record Track(String id, String title, String artist, String group, int durationMs,
                 List<String> scenes, int battleStartMs) {}

    static List<Track> load() {
        try (var reader = new InputStreamReader(MusicLibrary.class.getResourceAsStream(
                "/assets/vmd/music/playlist.json"), StandardCharsets.UTF_8)) {
            return List.of(new Gson().fromJson(reader, Track[].class));
        } catch (Exception e) {
            LogUtils.getLogger().warn("Cannot load music playlist", e);
            return List.of();
        }
    }

    @SubscribeEvent
    public static void addMusicPack(AddPackFindersEvent event) {
        String root = System.getProperty("wraq.musicPack", "");
        if (event.getPackType() != PackType.CLIENT_RESOURCES || root.isBlank()
                || ModList.get().isLoaded("wraq_sound")) return;
        event.addRepositorySource(output -> {
            Pack pack = Pack.readMetaAndCreate("wraq_music", Component.literal("Wraq 音乐"),
                    true, id -> new PathPackResources(id, Path.of(root), true),
                    PackType.CLIENT_RESOURCES, Pack.Position.BOTTOM, PackSource.BUILT_IN);
            if (pack != null) output.accept(pack);
        });
    }
}
