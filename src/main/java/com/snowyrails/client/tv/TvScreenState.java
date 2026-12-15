package com.snowyrails.client.tv;

import com.snowyrails.SnowyRailsMod;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import com.snowyrails.audio.MediaGeneration;

/**
 * Per-TV runtime state on the client: the current channel asset, when it was switched
 * on, the channel-switch static timer, the rare "bad antenna" glitch and the screen
 * texture. Channel files are decoded on a single background worker so the first click
 * never stalls the game.
 */
public final class TvScreenState {
    private static final ExecutorService DECODER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "SnowyRails-TV-decoder");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });

    /** Decoded channels shared by all TVs in the session (file -> asset). */
    private static final com.snowyrails.audio.WeightedMediaCache<String,TvChannelAsset> CACHE =
            new com.snowyrails.audio.WeightedMediaCache<>(12,64L*1024*1024,TvChannelAsset::decodedBytes);

    private final TvScreenTexture texture = new TvScreenTexture();
    private final MediaGeneration generation = new MediaGeneration();
    private Future<?> decodeTask;

    private Path channelFile;
    private String channelKey = "";
    @Nullable
    private volatile TvChannelAsset asset;
    private long channelStartedMs;

    private long switchedOnAtMs = Long.MIN_VALUE;
    private long channelSwitchUntilMs = Long.MIN_VALUE;
    private final TvGlitchScheduler glitch = new TvGlitchScheduler();
    private int seed;

    private int[] lastGifFrame;
    private int lastGifIndex = -1;

    public TvScreenTexture texture() {
        return texture;
    }

    public Path channelFile() {
        return channelFile;
    }

    public String channelKey() {
        return channelKey;
    }

    @Nullable
    public TvChannelAsset asset() {
        return asset;
    }


    public int seed() {
        return seed;
    }

    public void setSeed(int seed) {
        this.seed = seed;
    }

    /** Switches the channel: the old picture is replaced as soon as the new one decodes. */
    public void tune(@Nullable Path file, long nowMs) {
        Path normalized = file == null ? null : file.toAbsolutePath().normalize();
        boolean same = normalized != null && normalized.equals(channelFile);
        channelFile = normalized;
        channelSwitchUntilMs = nowMs + TvEffectMath.CHANNEL_SWITCH_TICKS * 50L;
        lastGifFrame = null;
        lastGifIndex = -1;
        if (same) return;
        long ticket = generation.next();
        if (decodeTask != null) decodeTask.cancel(true);
        asset = null;
        channelKey = "";
        if (normalized == null || ticket < 0) return;
        channelKey = TvChannelList.cacheKey(normalized);
        channelStartedMs = nowMs;
        asset = cached(channelKey);
        if (asset == null) {
            queueDecode(normalized, channelKey, ticket);
        }
    }

    @Nullable
    private static TvChannelAsset cached(String key) {
        synchronized (CACHE) {
            return CACHE.get(key);
        }
    }

    private void queueDecode(Path file, String key, long ticket) {
        decodeTask = DECODER.submit(() -> {
            if (!generation.isCurrent(ticket)) return;
            try {
                TvChannelAsset loaded = TvChannelAsset.load(file, preview ->
                        publish(file, key, ticket, preview, false));
                publish(file, key, ticket, loaded, true);
            } catch (Throwable t) {
                if (generation.isCurrent(ticket))
                    SnowyRailsMod.LOGGER.warn("TV channel {} failed: {}", file.getFileName(), t.toString());
            }
        });
    }

    private void publish(Path file, String key, long ticket, TvChannelAsset loaded, boolean complete) {
        if (!generation.isCurrent(ticket)) return;
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        mc.execute(() -> {
            // Check again on the client thread: tuning/unloading may happen while queued.
            if (!generation.isCurrent(ticket)) return;
            asset = loaded;
            if (complete) {
                synchronized (CACHE) {
                    CACHE.put(key, loaded);
                }
                if (!loaded.isReady() && mc.player != null) {
                    mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                            "[TV] " + file.getFileName() + ": " + loaded.error())
                            .withStyle(net.minecraft.ChatFormatting.YELLOW), false);
                }
            }
        });
    }

    /** Called on client thread when switched off, replaced or its world is unloaded. */
    public void close() {
        generation.close();
        if (decodeTask != null) decodeTask.cancel(true);
        decodeTask = null;
        asset = null;
        channelFile = null;
        channelKey = "";
        lastGifFrame = null;
        lastGifIndex = -1;
        texture.close();
    }

    public static void clearSessionCache() {
        synchronized (CACHE) { CACHE.clear(); }
    }

    public void powerOn(long nowMs) {
        switchedOnAtMs = nowMs;
        channelStartedMs = nowMs;
    }

    /** Ticks since the TV was switched on; negative while the tube is still cold. */
    public long ticksSincePowerOn(long nowMs) {
        return (nowMs - switchedOnAtMs) / 50L;
    }

    public long switchedOnAtMs() {
        return switchedOnAtMs;
    }

    public int glitchLengthTicks() {
        return glitch.lengthTicks();
    }

    public float channelStatic(long nowMs) {
        if (nowMs >= channelSwitchUntilMs) {
            return 0.0F;
        }
        long ticks = (channelSwitchUntilMs - nowMs) / 50L;
        int into = TvEffectMath.CHANNEL_SWITCH_TICKS - (int) ticks;
        return TvEffectMath.channelStatic(into);
    }

    public TvGlitchScheduler glitch() {
        return glitch;
    }

    /** Index of the frame that should be on screen right now. */
    public int currentFrameIndex(long nowMs) {
        TvChannelAsset a = asset;
        if (a == null || !a.isReady()) {
            return -1;
        }
        if (a.kind() == TvChannelAsset.Kind.STILL) {
            return 0;
        }
        return a.frameAt(nowMs - channelStartedMs);
    }

    /** Produces the ARGB frame to upload: picture + static + glitch + snow. */
    @Nullable
    public int[] renderFrame(long nowMs, int tick) {
        int index = currentFrameIndex(nowMs);
        TvChannelAsset a = asset;
        float stat = channelStatic(nowMs);
        float tear = glitch.strength(nowMs);
        if (index < 0) {
            // No usable channel: the classic "no signal" snow.
            return TvEffectMath.snow(TvEffectMath.SCREEN_W, TvEffectMath.SCREEN_H, tick / 2);
        }
        if (index != lastGifIndex || lastGifFrame == null) {
            int[] src = a.frame(index);
            if (src == null) {
                return TvEffectMath.snow(TvEffectMath.SCREEN_W, TvEffectMath.SCREEN_H, tick / 2);
            }
            lastGifFrame = src.clone();
            lastGifIndex = index;
        }
        int[] frame = lastGifFrame.clone();
        if (stat > 0.0F) {
            TvEffectMath.blendSnow(frame, TvEffectMath.snow(TvEffectMath.SCREEN_W, TvEffectMath.SCREEN_H, tick), stat);
        }
        if (tear > 0.0F) {
            TvEffectMath.applyTear(frame, TvEffectMath.SCREEN_W, TvEffectMath.SCREEN_H,
                    tear, TvEffectMath.tearOffset(tick, seed), tick);
        }
        return frame;
    }

    /** Picture size of the tube, fixed for every channel. */
    public static int screenWidth() {
        return TvEffectMath.SCREEN_W;
    }

    public static int screenHeight() {
        return TvEffectMath.SCREEN_H;
    }
}
