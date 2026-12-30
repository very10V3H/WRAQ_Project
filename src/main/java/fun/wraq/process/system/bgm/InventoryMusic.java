package fun.wraq.process.system.bgm;

import com.mojang.blaze3d.audio.Channel;
import com.mojang.logging.LogUtils;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

public final class InventoryMusic {
    private static final List<MusicLibrary.Track> TRACKS = MusicLibrary.load();
    private static final Path SETTINGS = FMLPaths.CONFIGDIR.get().resolve("vmd-music.properties");
    private static int index;
    private static int volume = 80;
    private static boolean enabled = true;
    private static boolean paused;
    private static boolean resumeRequested;
    private static Song sound;
    private static long elapsed, lastTick;
    private static String error = "";

    static {
        if (Files.isRegularFile(SETTINGS)) {
            try (var in = Files.newInputStream(SETTINGS)) {
                var p = new Properties();
                p.load(in);
                enabled = Boolean.parseBoolean(p.getProperty("enabled", "true"));
                volume = Math.max(0, Math.min(100, Integer.parseInt(p.getProperty("volume", "80"))));
            } catch (IOException | IllegalArgumentException e) {
                LogUtils.getLogger().warn("Cannot read music settings", e);
            }
        }
    }

    static void save() {
        var p = new Properties();
        p.setProperty("enabled", Boolean.toString(enabled));
        p.setProperty("volume", Integer.toString(volume));
        try (var out = Files.newOutputStream(SETTINGS)) {
            p.store(out, "Wraq music");
        } catch (IOException e) {
            LogUtils.getLogger().warn("Cannot save music settings", e);
        }
    }

    private static class Song extends AbstractTickableSoundInstance {
        Song(ResourceLocation id) {
            super(SoundEvent.createVariableRangeEvent(id), SoundSource.RECORDS, SoundInstance.createUnseededRandom());
            relative = true;
            attenuation = Attenuation.NONE;
            tick();
        }

        // The library's sounds.json applies 0.1 gain. At 100% the resulting gain is 0.2.
        @Override public void tick() { volume = 2f * InventoryMusic.volume / 100f; }
        @Override public boolean canStartSilent() { return true; }
    }

    public static SoundInstance currentSound() { return sound; }
    static MusicLibrary.Track track() { return TRACKS.isEmpty() ? null : TRACKS.get(index); }
    static boolean playing() { return sound != null && !paused; }
    static boolean enabled() { return enabled; }
    static int volume() { return volume; }
    static long elapsed() { return elapsed; }
    static String position() { return TRACKS.isEmpty() ? "" : (index + 1) + " / " + TRACKS.size(); }

    static String status() {
        if (!enabled) return "音乐已关闭";
        if (track() == null) return "曲库为空";
        if (!error.isEmpty()) return error;
        return playing() ? "正在播放" : paused ? "已暂停" : "待播放";
    }

    static String stripTitle() {
        return enabled && track() != null && error.isEmpty() ? track().title() : status();
    }

    static void setVolume(int value) {
        volume = Math.max(0, Math.min(100, value));
    }

    static void toggleEnabled() {
        enabled = !enabled;
        if (!enabled) stop();
        save();
    }

    static void toggle() {
        if (!enabled) toggleEnabled();
        if (sound == null) play(0);
        else {
            paused = !paused;
            resumeRequested = !paused;
            lastTick = Util.getMillis();
        }
    }

    private static void stop() {
        if (sound != null) Minecraft.getInstance().getSoundManager().stop(sound);
        sound = null;
        paused = false;
        resumeRequested = false;
        elapsed = 0;
        error = "";
    }

    static void play(int step) {
        if (!enabled || TRACKS.isEmpty()) return;
        stop();
        var mc = Minecraft.getInstance();
        var manager = mc.getSoundManager();
        for (int n = 0; n < TRACKS.size(); n++) {
            index = Math.floorMod(index + (n == 0 ? step : step < 0 ? -1 : 1), TRACKS.size());
            var id = new ResourceLocation(track().id());
            if (manager.getSoundEvent(id) == null || mc.getResourceManager().getResource(
                    new ResourceLocation(id.getNamespace(), "sounds/" + id.getPath() + ".ogg")).isEmpty()) continue;
            sound = new Song(id);
            manager.play(sound);
            lastTick = Util.getMillis();
            return;
        }
        error = "未加载音乐资源";
    }

    public static void tick(ChannelAccess.ChannelHandle channel, boolean gamePaused) {
        long now = Util.getMillis();
        long delta = now - lastTick;
        lastTick = now;
        if (Minecraft.getInstance().level == null) {
            stop();
        } else if (channel == null || channel.isStopped()) {
            boolean finished = elapsed >= track().durationMs() - 1500;
            stop();
            if (finished) play(1);
            else error = "播放中断，请检查唱片音量";
        } else if (!gamePaused) {
            if (paused) channel.execute(Channel::pause);
            else {
                if (resumeRequested) {
                    channel.execute(Channel::unpause);
                    resumeRequested = false;
                }
                elapsed = Math.min(track().durationMs(), elapsed + delta);
            }
        }
    }
}
