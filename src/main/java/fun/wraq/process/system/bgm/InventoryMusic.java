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
import java.util.*;
import java.util.concurrent.*;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.client.resources.sounds.Sound;

public final class InventoryMusic {
    private static final List<MusicLibrary.Track> TRACKS = MusicLibrary.load();
    private static final Path SETTINGS = FMLPaths.CONFIGDIR.get().resolve("vmd-music.properties");
    private static int index;
    private static final int DEFAULT_VOLUME = 50;
    private static int volume = DEFAULT_VOLUME;
    private static boolean enabled = true;
    private static boolean paused;
    private static boolean resumeRequested;
    private static boolean suspended;
    private static Song sound;
    private static long elapsed, lastTick;
    private static String error = "";

    private static int mode;

    static {
        if (Files.isRegularFile(SETTINGS)) {
            try (var in = Files.newInputStream(SETTINGS)) {
                var p = new Properties();
                p.load(in);
                enabled = Boolean.parseBoolean(p.getProperty("enabled", "true"));
                mode = Math.floorMod(Integer.parseInt(p.getProperty("mode", "0")), 4);
                volume = Math.max(0, Math.min(100, Integer.parseInt(p.getProperty("volume", Integer.toString(DEFAULT_VOLUME)))));
            } catch (IOException | IllegalArgumentException e) {
                LogUtils.getLogger().warn("Cannot read music settings", e);
            }
        }
    }

    static void save() {
        var p = new Properties();
        p.setProperty("enabled", Boolean.toString(enabled));
        p.setProperty("mode", Integer.toString(mode));
        p.setProperty("volume", Integer.toString(volume));
        try (var out = Files.newOutputStream(SETTINGS)) {
            p.store(out, "Wraq music");
        } catch (IOException e) {
            LogUtils.getLogger().warn("Cannot save music settings", e);
        }
    }

    static MusicLibrary.Track track() { return TRACKS.isEmpty() ? null : TRACKS.get(index); }
    static boolean playing() { return sound != null && !paused && !suspended && !muted(); }
    static boolean enabled() { return enabled; }
    static int volume() { return volume; }
    static long elapsed() { return elapsed; }
    static String position() { return TRACKS.isEmpty() ? "" : (index + 1) + " / " + TRACKS.size(); }

    private static boolean muted() {
        var options = Minecraft.getInstance().options;
        return volume == 0 || options.getSoundSourceVolume(SoundSource.RECORDS) <= 0
                || options.getSoundSourceVolume(SoundSource.MASTER) <= 0;
    }

    static String status() {
        if (!enabled) return "音乐已关闭";
        if (track() == null) return "曲库为空";
        if (muted()) return "音乐已静音";
        if (!error.isEmpty()) return error;
        return playing() ? "正在播放" : paused ? "已暂停" : nextSong > clock ? "间奏" : "待播放";
    }

    static String stripTitle() {
        return enabled && track() != null && error.isEmpty() && !muted() ? track().title() : status();
    }

    static void setVolume(int value) {
        volume = Math.max(0, Math.min(100, value));
    }

    private static final MusicRules RULES = MusicRules.load();
    private static final List<Integer> recent = new ArrayList<>();
    private static final String[] MODES = {"自动播放", "随机播放", "顺序播放", "单曲循环"};
    private static MusicScene scene;
    private static long clock, nextSample, nextSong;
    private static boolean login, manual, fighting, milestone;
    private static boolean battleTrack;
    private static boolean awaitingRespawn;
    private static String lastArea = "";
    private static Song fading;
    private static int resumeIndex = -1;
    private static long resumeAt;

    private static final class Song extends AbstractTickableSoundInstance {
        final long offset;
        final long fadeMs;
        float gain;
        volatile boolean loaded;

        Song(ResourceLocation id, long offset, long fadeMs) {
            super(SoundEvent.createVariableRangeEvent(id), SoundSource.RECORDS, SoundInstance.createUnseededRandom());
            this.offset = offset;
            this.fadeMs = fadeMs;
            relative = true;
            attenuation = Attenuation.NONE;
            tick();
        }

        @Override public void tick() { volume = 2f * InventoryMusic.volume / 100f * gain; }
        @Override public boolean canStartSilent() { return true; }

        // Decode on the sound loader's worker. Keep the original OGG intact for manual playback.
        @Override
        public CompletableFuture<AudioStream> getStream(SoundBufferLibrary library, Sound file, boolean loop) {
            return library.getStream(file.getPath(), false).thenApplyAsync(stream -> {
                try {
                    var format = stream.getFormat();
                    long bytes = Math.round(offset * (double) format.getFrameRate() / 1000) * format.getFrameSize();
                    while (bytes > 0) {
                        int read = stream.read((int) Math.min(bytes, 262144)).remaining();
                        if (read == 0) throw new IOException("Unexpected end of music stream");
                        bytes -= read;
                    }
                    loaded = true;
                    return stream;
                } catch (IOException e) {
                    try { stream.close(); } catch (IOException ignored) {}
                    throw new CompletionException(e);
                }
            }, Util.backgroundExecutor());
        }
    }

    static String modeName() { return MODES[mode]; }
    static List<MusicLibrary.Track> tracks() { return TRACKS; }
    static int selected() { return index; }

    static void cycleMode() {
        mode = (mode + 1) % MODES.length;
        if (mode == 0 && RULES != null) {
            scene = new MusicScene(RULES);
            lastArea = "";
        }
        manual = fighting = milestone = login = false;
        resumeIndex = -1;
        nextSong = clock;
        save();
    }

    private static int fade(String key) {
        return RULES == null ? 500 : RULES.fadeMs().get(key);
    }

    private static long fadeOutMs;
    private static void retire(int ms) {
        var manager = Minecraft.getInstance().getSoundManager();
        if (fading != null) manager.stop(fading);
        fading = null;
        if (sound != null) {
            if (paused || suspended || ms <= 0) manager.stop(sound);
            else {
                fading = sound;
                fadeOutMs = ms;
            }
        }
        sound = null;
        battleTrack = false;
        elapsed = 0;
        paused = resumeRequested = suspended = false;
        error = "";
    }

    static void toggleEnabled() {
        enabled = !enabled;
        if (!enabled) {
            if (RULES != null) scene = new MusicScene(RULES);
            retire(fade("off"));
            manual = fighting = milestone = login = false;
            resumeIndex = -1;
        }
        nextSong = clock;
        save();
    }

    static void toggle() {
        if (!enabled) toggleEnabled();
        if (muted()) return;
        if (sound == null) {
            paused = false;
            if (mode == 0 && RULES != null && scene != null) {
                login = false;
                nextSong = clock;
                automatic();
            } else play(0);
        } else {
            paused = !paused;
            resumeRequested = !paused;
            if (paused && fading != null) {
                Minecraft.getInstance().getSoundManager().stop(fading);
                fading = null;
            }
        }
    }

    private static boolean available(int i) {
        var mc = Minecraft.getInstance();
        var id = new ResourceLocation(TRACKS.get(i).id());
        return mc.getSoundManager().getSoundEvent(id) != null && mc.getResourceManager().getResource(
                new ResourceLocation(id.getNamespace(), "sounds/" + id.getPath() + ".ogg")).isPresent();
    }

    private static void start(int i, long offset, String transition) {
        if (awaitingRespawn) return;
        int ms = fade(transition);
        retire(ms);
        index = i;
        battleTrack = transition.equals("battle");
        elapsed = offset;
        sound = new Song(new ResourceLocation(track().id()), offset, ms);
        suspended = muted();
        if (!suspended) Minecraft.getInstance().getSoundManager().play(sound);
        recent.add(0, index);
        if (recent.size() > 10) recent.remove(10);
        nextSong = clock;
    }

    static void select(int i) {
        if (i < 0 || i >= TRACKS.size() || !available(i)) return;
        if (!enabled) toggleEnabled();
        manual = true;
        login = milestone = fighting = false;
        resumeIndex = -1;
        start(i, 0, "manual");
    }

    static void play(int step) {
        if (!enabled || TRACKS.isEmpty()) return;
        if (mode == 1 && step > 0) {
            var pool = new ArrayList<Integer>();
            for (int i = 0; i < TRACKS.size(); i++) {
                int age = recent.indexOf(i);
                if ((age < 0 || age >= (RULES == null ? 5 : RULES.excludeRecent())) && available(i)) pool.add(i);
            }
            if (!pool.isEmpty()) {
                select(pool.get(ThreadLocalRandom.current().nextInt(pool.size())));
                return;
            }
            error = "暂无可播放的新曲目";
            nextSong = clock + 5000;
            return;
        }
        for (int n = 0; n < TRACKS.size(); n++) {
            int i = Math.floorMod(index + step + (step < 0 ? -n : n), TRACKS.size());
            if (available(i)) {
                select(i);
                return;
            }
        }
        error = "未加载音乐资源";
        nextSong = clock + 5000;
    }

    private static int choose(Map<String,Integer> weights) {
        return RULES.choose(TRACKS, recent, weights, InventoryMusic::available);
    }

    public static void onCombatAfterArrival() {
        if (scene != null && RULES != null && enabled && mode == 0) {
            scene.resumeCombat(clock);
            nextSample = clock;
        }
    }

    public static void onDeath(boolean serverInBattle) {
        if (scene == null || !enabled || awaitingRespawn) return;
        if (!serverInBattle && !fun.wraq.common.util.ClientUtils.isInBattle && !scene.battle && !fighting && !battleTrack) return;
        awaitingRespawn = true;
        stopForRelocation();
    }

    public static void onRespawn() {
        if (!awaitingRespawn) return;
        awaitingRespawn = false;
        if (scene != null && RULES != null) scene.respawn(clock);
        nextSong = nextSample = clock;
    }

    private static void stopForRelocation() {
        boolean keepPaused = paused;
        retire(0);
        paused = keepPaused;
        login = manual = milestone = fighting = false;
        resumeIndex = -1;
        lastArea = "";
    }

    public static void onMapArrival(boolean changedRegion, boolean wasFighting) {
        if (awaitingRespawn || mode != 0 || !enabled || RULES == null || scene == null) return;
        boolean active = fun.wraq.common.util.ClientUtils.isInBattle;
        if (!changedRegion && !wasFighting && !active && !scene.battle && !fighting) return;
        stopForRelocation();
        scene.arrive(clock, active || wasFighting);
        nextSong = clock + RULES.arrivalMs();
        nextSample = clock;
    }

    private static void automatic() {
        if (scene.waiting(clock) && !scene.battle) return;
        if (manual || milestone) return;
        if (login && !scene.battle && clock < nextSong) return;
        if (scene.event.equals("milestone")) {
            scene.event = "";
            int i = choose(Map.of("milestone", 1));
            if (i >= 0) {
                milestone = true;
                login = false;
                start(i, 0, "environment");
                return;
            }
        }
        if (scene.battle != fighting) {
            fighting = scene.battle;
            nextSong = clock;
            login = false;
            if (fighting) {
                if (sound != null) {
                    resumeIndex = index;
                    resumeAt = elapsed;
                }
            } else {
                int restore = resumeIndex;
                resumeIndex = -1;
                if (restore >= 0 && available(restore)) {
                    start(restore, resumeAt, "environment");
                    return;
                }
                retire(fade("environment"));
            }
        }
        if (fighting) {
            scene.event = "";
            if (sound != null && battleTrack) return;
            if (clock < nextSong) return;
            int i = choose(scene.weights());
            if (i >= 0) start(i, TRACKS.get(i).battleStartMs(), "battle");
            else nextSong = clock + 5000;
            return;
        }
        if (login && clock >= nextSong) {
            login = false;
            int i = choose(Map.of("login", 1));
            if (i >= 0) {
                start(i, 0, "login");
                return;
            }
        }
        if (scene.event.equals("fireworks")) {
            scene.event = "";
            int i = choose(Map.of("fireworks", 1));
            if (i >= 0) {
                start(i, 0, "environment");
                return;
            }
        }
        if (sound != null && track().scenes().contains("login")) return;
        if (!lastArea.equals(scene.area)) {
            lastArea = scene.area;
            if (!lastArea.isEmpty() && scene.visited.add(lastArea)) {
                int i = choose(Map.of(lastArea, 1));
                if (i >= 0) {
                    start(i, 0, "environment");
                    return;
                }
            }
        }
        if (sound != null || clock < nextSong) return;
        int i = choose(scene.weights());
        if (i >= 0) start(i, 0, "environment");
        else {
            if (java.util.stream.IntStream.range(0, TRACKS.size()).noneMatch(InventoryMusic::available)) error = "未加载音乐资源";
            nextSong = clock + 5000;
        }
    }

    private static void finish(boolean natural) {
        retire(0);
        manual = milestone = false;
        if (!natural) {
            error = "播放中断，检查唱片音量";
            nextSong = clock + 5000;
        } else if (mode == 0 && RULES != null) {
            nextSong = clock + RULES.gap(fighting, scene.area);
        } else nextSong = clock;
    }

    public static void tick(Map<SoundInstance, ChannelAccess.ChannelHandle> channels, boolean gamePaused) {
        var mc = Minecraft.getInstance();
        long now = Util.getMillis();
        long delta = Math.max(0, now - lastTick);
        lastTick = now;
        if (mc.level == null || mc.player == null) {
            awaitingRespawn = false;
            if (scene != null) {
                retire(0);
                scene = null;
                recent.clear();
            }
            return;
        }
        if (scene == null) {
            scene = new MusicScene(RULES);
            clock = nextSample = 0;
            lastArea = "";
            manual = fighting = milestone = false;
            resumeIndex = -1;
            login = mode == 0 && RULES != null && enabled;
            nextSong = login ? RULES.loginMs() : 3000;
            delta = 0;
        }
        if (mc.player.isDeadOrDying()) onDeath(false);
        // 原版会在唱片音量归零时释放声道。保留曲目与进度，避免按异常结束反复选曲。
        if (muted()) {
            if (fading != null) {
                mc.getSoundManager().stop(fading);
                fading = null;
            }
            if (sound != null && !suspended) {
                mc.getSoundManager().stop(sound);
                suspended = true;
                resumeRequested = false;
            }
            return;
        }
        if (awaitingRespawn || gamePaused) return;
        clock += delta;
        if (fading != null) {
            fading.gain = Math.max(0, fading.gain - (float) delta / fadeOutMs);
            if (fading.gain == 0) {
                mc.getSoundManager().stop(fading);
                fading = null;
            }
        }
        if (sound != null) {
            if (suspended) {
                if (paused) return;
                sound = new Song(new ResourceLocation(track().id()), elapsed, sound.fadeMs);
                suspended = resumeRequested = false;
                mc.getSoundManager().play(sound);
                nextSample = clock;
                return;
            }
            var channel = channels.get(sound);
            if (channel == null || channel.isStopped()) finish(elapsed >= track().durationMs() - 1500);
            else if (paused) channel.execute(Channel::pause);
            else if (sound.loaded) {
                if (resumeRequested) {
                    channel.execute(Channel::unpause);
                    resumeRequested = false;
                }
                elapsed = Math.min(track().durationMs(), elapsed + delta);
                sound.gain = Math.min(1, sound.gain + (float) delta / Math.max(1, sound.fadeMs));
            }
        }
        boolean auto = RULES != null && mode == 0 && enabled;
        if (TRACKS.isEmpty() || (clock < nextSample && !(auto && scene.needsSample(clock)))) return;
        nextSample = clock + 200;
        if (auto) {
            boolean arrived = scene.arrived(clock);
            scene.sample(clock);
            if (arrived) {
                scene.visited.remove(scene.area);
                scene.event = "";
            }
        }
        if (!enabled || paused || manual || mode != 0 || login) scene.event = "";
        if (!enabled || paused) return;
        if (mode == 0 && RULES != null) automatic();
        else if (sound == null && clock >= nextSong) play(mode == 3 || recent.isEmpty() ? 0 : 1);
    }
}
