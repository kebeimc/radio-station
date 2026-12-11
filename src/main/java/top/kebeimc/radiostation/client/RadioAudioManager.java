package top.kebeimc.radiostation.client;

import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.loading.FMLPaths;
import top.kebeimc.radiostation.RadioStationMod;
import top.kebeimc.radiostation.block.RadioBlock;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 客户端音频：内置电台用可控的循环声音实例；本地 MP3 / 网络流用 JLayer 逐帧解码写 SourceDataLine。
 * 支持递归扫描、m3u 歌单、网络电台 URL，全部可暂停、按距离衰减、自动停止。
 */
public final class RadioAudioManager {

    public static final double NEAR_DIST = 4.0D;
    /** 超过这个距离自动暂停，走回来再继续 */
    public static final double PAUSE_DIST = 24.0D;
    /** 回到这个距离以内自动恢复 */
    public static final double RESUME_DIST = 16.0D;
    /** 超过这个距离彻底停止 */
    public static final double STOP_DIST = 48.0D;

    private static boolean autoPaused;

    private static Thread playbackThread;
    private static SourceDataLine line;
    private static volatile boolean running;
    private static volatile boolean paused;
    private static volatile float volume = 1.0F;

    private static RadioStationSound stationSound;
    private static Level stationLevel;
    private static BlockPos stationPos;

    private static volatile String nowPlaying;
    private static volatile String nowPlayingKey;
    private static volatile Level boundLevel;
    private static volatile BlockPos boundPos;

    private static float masterVolume = -1.0F;

    private RadioAudioManager() {
    }

    public static File radioDir() {
        File dir = FMLPaths.CONFIGDIR.get().resolve("radio").toFile();
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    public static File mp3Directory() {
        File dir = new File(radioDir(), "mp3");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    // ------------------------------------------------------------------ 扫描

    /** 汇总所有可播放条目：递归 mp3、m3u 歌单、stations.txt 网络电台。 */
    public static List<MusicEntry> scanEntries() {
        List<MusicEntry> out = new ArrayList<>();

        File mp3Dir = mp3Directory();
        List<File> files = new ArrayList<>();
        collectMp3(mp3Dir, files);
        files.sort((a, b) -> a.getPath().compareToIgnoreCase(b.getPath()));
        for (File f : files) {
            String rel = mp3Dir.toPath().relativize(f.toPath()).toString().replace('\\', '/');
            int slash = rel.lastIndexOf('/');
            String group = slash > 0 ? rel.substring(0, slash) : "本地音乐";
            String name = f.getName();
            if (name.toLowerCase().endsWith(".mp3")) {
                name = name.substring(0, name.length() - 4);
            }
            out.add(new MusicEntry(group, name, f, null));
        }

        File root = radioDir();
        File[] lists = root.listFiles((d, n) -> {
            String l = n.toLowerCase();
            return l.endsWith(".m3u") || l.endsWith(".m3u8");
        });
        if (lists != null) {
            Arrays.sort(lists);
            for (File m3u : lists) {
                out.addAll(parsePlaylist(m3u));
            }
        }

        File stations = new File(root, "stations.txt");
        if (!stations.exists()) {
            try {
                Files.writeString(stations.toPath(),
                        "# 网络电台：每行一个 " + "\n"
                                + "# 名称=http://example.com/stream.mp3" + "\n"
                                + "# 也可以只写 URL，名称自动用序号" + "\n",
                        StandardCharsets.UTF_8);
            } catch (Exception ignored) {
            }
        } else {
            out.addAll(parseStations(stations));
        }
        return out;
    }

    private static void collectMp3(File dir, List<File> out) {
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File f : files) {
            if (f.isDirectory()) {
                collectMp3(f, out);
            } else if (f.getName().toLowerCase().endsWith(".mp3")) {
                out.add(f);
            }
        }
    }

    private static List<MusicEntry> parsePlaylist(File m3u) {
        List<MusicEntry> out = new ArrayList<>();
        String group = "歌单 · " + stripExt(m3u.getName());
        try {
            for (String raw : Files.readAllLines(m3u.toPath(), StandardCharsets.UTF_8)) {
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                if (line.startsWith("http://") || line.startsWith("https://")) {
                    out.add(new MusicEntry(group, shorten(line), null, line));
                } else {
                    File f = new File(line);
                    if (!f.isAbsolute()) {
                        f = new File(m3u.getParentFile(), line);
                    }
                    if (f.isFile()) {
                        out.add(new MusicEntry(group, stripExt(f.getName()), f, null));
                    }
                }
            }
        } catch (Exception e) {
            RadioStationMod.LOGGER.warn("[电台] 歌单读取失败：{}", m3u.getName());
        }
        return out;
    }

    private static List<MusicEntry> parseStations(File file) {
        List<MusicEntry> out = new ArrayList<>();
        try {
            int index = 0;
            for (String raw : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8)) {
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                index++;
                String name = "网络电台 " + index;
                String url = line;
                int eq = line.indexOf('=');
                if (eq > 0) {
                    name = line.substring(0, eq).trim();
                    url = line.substring(eq + 1).trim();
                }
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    out.add(new MusicEntry("网络电台", name, null, url));
                }
            }
        } catch (Exception e) {
            RadioStationMod.LOGGER.warn("[电台] stations.txt 读取失败");
        }
        return out;
    }

    private static String stripExt(String name) {
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    private static String shorten(String url) {
        return url.length() > 48 ? url.substring(0, 45) + "..." : url;
    }

    // ------------------------------------------------------------------ 音量

    private static File volumeFile() {
        return new File(radioDir(), "volume.txt");
    }

    public static float masterVolume() {
        if (masterVolume < 0.0F) {
            masterVolume = 0.8F;
            try {
                File f = volumeFile();
                if (f.exists()) {
                    masterVolume = Mth.clamp(Float.parseFloat(Files.readString(f.toPath()).trim()), 0.0F, 1.0F);
                }
            } catch (Exception ignored) {
            }
        }
        return masterVolume;
    }

    public static synchronized void setMasterVolume(float value) {
        masterVolume = Mth.clamp(value, 0.0F, 1.0F);
        try {
            Files.writeString(volumeFile().toPath(), String.valueOf(masterVolume));
        } catch (Exception ignored) {
        }
        if (stationSound != null) {
            stationSound.setBaseVolume(masterVolume);
        }
    }

    public static void addVolume(float delta) {
        setMasterVolume(masterVolume() + delta);
    }

    // ------------------------------------------------------------------ 状态

    public static String nowPlaying() {
        return nowPlaying;
    }

    public static String nowPlayingKey() {
        return nowPlayingKey;
    }

    public static boolean isPlaying() {
        return running || (stationSound != null && !stationSound.isStopped());
    }

    public static boolean isPaused() {
        if (running) {
            return paused;
        }
        return stationSound != null && stationSound.isPaused();
    }

    // ------------------------------------------------------------------ 内置电台

    public static synchronized void playStation(SoundEvent event, Level level, BlockPos pos, String label) {
        stopAll();
        if (level == null || event == null) {
            return;
        }
        stationLevel = level;
        stationPos = pos;
        nowPlaying = label;
        nowPlayingKey = "station:" + label;
        RadioStationSound sound;
        if (pos != null) {
            sound = new RadioStationSound(event, pos);
        } else {
            net.minecraft.world.entity.player.Player player = Minecraft.getInstance().player;
            sound = player == null ? null
                    : new RadioStationSound(event, player.getX(), player.getY(), player.getZ());
        }
        if (sound == null) {
            return;
        }
        sound.setBaseVolume(masterVolume());
        stationSound = sound;
        Minecraft.getInstance().getSoundManager().play(sound);
    }

    public static synchronized void stopStation() {
        RadioStationSound sound = stationSound;
        stationSound = null;
        stationLevel = null;
        stationPos = null;
        if (sound != null) {
            sound.markStopped();
            try {
                Minecraft.getInstance().getSoundManager().stop(sound);
            } catch (Exception ignored) {
            }
        }
        if (!running) {
            nowPlaying = null;
        }
    }

    // ------------------------------------------------------------------ 播放

    public static synchronized void play(MusicEntry entry, Level level, BlockPos pos) {
        stopAll();
        if (entry == null) {
            return;
        }
        nowPlaying = entry.title();
        nowPlayingKey = entry.key();
        boundLevel = level;
        boundPos = pos;
        RadioStationMod.LOGGER.info("[电台] 开始播放：{}（绑定：{}）", entry.title(),
                pos == null ? "手持" : pos.toShortString());
        paused = false;
        volume = masterVolume();
        running = true;
        final InputStream[] holder = new InputStream[1];
        playbackThread = new Thread(() -> decodeLoop(entry, holder), "radio-mp3-playback");
        playbackThread.setDaemon(true);
        playbackThread.start();
    }

    private static InputStream openStream(MusicEntry entry) throws Exception {
        if (!entry.isUrl()) {
            return new BufferedInputStream(new FileInputStream(entry.file()), 128 * 1024);
        }
        URLConnection conn = new URL(entry.url()).openConnection();
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(10000);
        conn.setRequestProperty("User-Agent", "Mozilla/5.0");
        conn.setRequestProperty("Icy-MetaData", "0");
        return new BufferedInputStream(conn.getInputStream(), 128 * 1024);
    }

    private static void decodeLoop(MusicEntry entry, InputStream[] holder) {
        Bitstream bitstream = null;
        try (InputStream in = openStream(entry)) {
            holder[0] = in;
            bitstream = new Bitstream(in);
            Decoder decoder = new Decoder();
            boolean lineOpened = false;

            while (running) {
                if (paused) {
                    Thread.sleep(50L);
                    continue;
                }
                Header header = bitstream.readFrame();
                if (header == null) {
                    break;
                }
                SampleBuffer samples = (SampleBuffer) decoder.decodeFrame(header, bitstream);
                if (!lineOpened) {
                    openLine(decoder.getOutputFrequency(), decoder.getOutputChannels());
                    lineOpened = true;
                }
                short[] pcm = samples.getBuffer();
                int count = samples.getBufferLength();
                byte[] bytes = new byte[count * 2];
                float vol = volume;
                for (int i = 0; i < count; i++) {
                    int v = (int) (pcm[i] * vol);
                    if (v > 32767) {
                        v = 32767;
                    } else if (v < -32768) {
                        v = -32768;
                    }
                    bytes[i * 2] = (byte) (v & 0xFF);
                    bytes[i * 2 + 1] = (byte) ((v >> 8) & 0xFF);
                }
                if (line != null) {
                    line.write(bytes, 0, bytes.length);
                }
                bitstream.closeFrame();
            }
        } catch (Throwable e) {
            if (e instanceof InterruptedException) {
                RadioStationMod.LOGGER.info("[电台] 播放被中断");
            } else if (running) {
                RadioStationMod.LOGGER.error("[电台] 播放失败：" + entry.title()
                        + "（网络流或非 MP3 文件都会失败，先确认源是真的 MP3）", e);
            }
        } finally {
            if (bitstream != null) {
                try {
                    bitstream.close();
                } catch (Exception ignored) {
                }
            }
            stopMp3();
        }
    }

    private static void openLine(int sampleRate, int channels) throws Exception {
        AudioFormat format = new AudioFormat(sampleRate, 16, channels, true, false);
        DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);
        SourceDataLine l = (SourceDataLine) AudioSystem.getLine(info);
        l.open(format, 16384 * 4);
        l.start();
        line = l;
    }

    public static synchronized void stopMp3() {
        running = false;
        paused = false;
        autoPaused = false;
        if (line != null) {
            try {
                line.stop();
                line.flush();
                line.close();
            } catch (Exception ignored) {
            }
            line = null;
        }
        if (playbackThread != null) {
            playbackThread.interrupt();
            playbackThread = null;
        }
        boundLevel = null;
        boundPos = null;
        nowPlaying = null;
    }

    public static synchronized void togglePause() {
        if (running) {
            paused = !paused;
            return;
        }
        if (stationSound != null && !stationSound.isStopped()) {
            stationSound.setPaused(!stationSound.isPaused());
        }
    }

    public static synchronized void stopStation(String reason) {
        RadioStationMod.LOGGER.info("[电台] 停止电台：{}", reason);
        stopStation();
    }

    public static synchronized void stopAll() {
        stopMp3();
        stopStation();
    }

    public static void stop() {
        stopAll();
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();

        if (stationSound != null) {
            if (mc.player == null || mc.level == null || stationLevel != mc.level) {
                stopStation();
            } else if (stationPos == null) {
                if (!hasRadio(mc.player)) {
                    stopStation("收音机已不在背包");
                } else {
                    stationSound.setPos(mc.player.getX(), mc.player.getY() + 1.2D, mc.player.getZ());
                }
            } else {
                if (!(mc.level.getBlockState(stationPos).getBlock() instanceof RadioBlock)) {
                    stopStation("收音机方块已不存在");
                } else if (hasHeadphones(mc.player)) {
                    stationSound.setPaused(false);
                } else {
                    double d = mc.player.position().distanceTo(Vec3.atCenterOf(stationPos));
                    if (d >= STOP_DIST) {
                        stopStation("离收音机太远");
                    } else if (d >= PAUSE_DIST) {
                        stationSound.setPaused(true);
                    } else if (d <= RESUME_DIST) {
                        stationSound.setPaused(false);
                    }
                }
            }
        }

        if (!running) {
            return;
        }
        if (mc.level == null || mc.player == null || boundLevel == null || boundLevel != mc.level) {
            stopMp3("已离开世界");
            return;
        }
        if (boundPos == null) {
            // 手持：跟随玩家，只受主音量影响
            if (!hasRadio(mc.player)) {
                stopMp3("收音机已不在背包");
                return;
            }
            volume = masterVolume();
            return;
        }
        BlockState state = mc.level.getBlockState(boundPos);
        if (!(state.getBlock() instanceof RadioBlock)) {
            stopMp3("收音机方块已不存在");
            return;
        }
        if (hasHeadphones(mc.player)) {
            // 戴耳机：声音只走自己这边，不吃距离衰减、也不会被自动暂停
            if (autoPaused) {
                autoPaused = false;
                paused = false;
            }
            volume = masterVolume();
            return;
        }
        double dist = mc.player.position().distanceTo(Vec3.atCenterOf(boundPos));
        if (dist >= STOP_DIST) {
            stopMp3("离收音机太远");
            return;
        }
        if (dist >= PAUSE_DIST) {
            autoPaused = true;
            paused = true;
            volume = 0.0F;
            return;
        }
        if (autoPaused && dist <= RESUME_DIST) {
            autoPaused = false;
            paused = false;
        }
        volume = (float) (Mth.clamp((PAUSE_DIST - dist) / (PAUSE_DIST - NEAR_DIST), 0.0D, 1.0D) * masterVolume());
    }

    /** 带原因的停止，方便排查。 */
    private static void stopMp3(String reason) {
        RadioStationMod.LOGGER.info("[电台] 停止播放：{}", reason);
        stopMp3();
    }

    /** 背包里是否有耳机。有耳机时声音只由本客户端播放，旁人听不到，也不受方块距离影响。 */
    public static boolean headphonesConnected() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && hasHeadphones(mc.player);
    }

    private static boolean hasHeadphones(net.minecraft.world.entity.player.Player player) {
        net.minecraft.world.entity.player.Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(top.kebeimc.radiostation.registry.ModItems.HEADPHONES.get())) {
                return true;
            }
        }
        return false;
    }

    /** 背包里（含快捷栏、副手）是否还带着手持收音机。切物品不算丢掉，只有整包丢了才停。 */
    private static boolean hasRadio(net.minecraft.world.entity.player.Player player) {
        net.minecraft.world.entity.player.Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(top.kebeimc.radiostation.registry.ModItems.PORTABLE_RADIO.get())) {
                return true;
            }
        }
        return false;
    }
}
