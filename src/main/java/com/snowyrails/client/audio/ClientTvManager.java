package com.snowyrails.client.audio;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.network.ModNetwork;
import com.snowyrails.network.TvActionC2SPacket;
import com.snowyrails.network.TvCommandS2CPacket;
import com.snowyrails.network.TvStateS2CPacket;
import com.snowyrails.client.tv.TvChannelList;
import com.snowyrails.client.tv.TvScreenState;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Client controller of the dining-car TV "ЭЛЕКТРОНИКА 402".
 * <ul>
 *   <li>Owns {@code config/snowyrails/tv/} and its bilingual "read me" guide;</li>
 *   <li>rescanning happens automatically, without restarting the game;</li>
 *   <li>a click walks through the channels (own files first, then the test card,
 *       then off), exactly like the radio's station list;</li>
 *   <li>keeps one {@link TvScreenState} (picture + texture) and one
 *       {@link TvSoundInstance} per TV;</li>
 *   <li>shares the volume control with the radio definition of "10%..100%".</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = SnowyRailsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientTvManager {
    private static final String README_NAME = "ПРОЧТИ_КАК_ДОБАВИТЬ_КАНАЛЫ.txt";
    private static final String README_TEXT = """
            ================================================================
              Snowy Rails — Свои каналы в вагонном телевизоре «ЭЛЕКТРОНИКА 402»
            ================================================================

            Положите файл прямо в эту папку — он станет каналом ТВ.
            Перезапускать Minecraft НЕ нужно: подойдите к телевизору
            в вагоне-ресторане и нажмите по нему ПКМ.

            Какие файлы понимает телевизор:
              • .gif          — анимированная картинка (мем, гифка, диафильм);
              • .png / .jpg   — обычная фотография или рисунок;
              • .mp4          — короткое видео H.264 (первые ~60 секунд,
                                плавность ~6 кадров/сек — декодер чистый Java).

            Звук:
              Положите рядом файл с ТОЧНО ТАКИМ ЖЕ именем, но в .ogg или .wav,
              например:
                новости.gif
                новости.ogg      <- звук именно к «новостям»

              Звук из .mp4 не играет (Java не декодирует AAC),
              поэтому для видео звук кладётся отдельным .ogg/.wav.
              Если звука нет — телевизор тихо шипит, как настоящий.

            Управление:
              • ПКМ              — включить / следующий канал / выключить
              • Shift + ПКМ      — сразу выключить
              • Колёсико мыши    — громкость (10%..100%, навести прицел на ТВ)

            Команды в чате:
              • /snowyrails tv folder — открыть эту папку
              • /snowyrails tv list   — список каналов
              • /snowyrails tv reload — пересканировать папку
              • /snowyrails tv stop   — выключить все телевизоры

            Для кооп-игры:
              Файлы каналов должны лежать у каждого игрока. Друзья без файла
              увидят снег и услышат шипение вместо вашего канала.

            ----------------------------------------------------------------
              English: drop .gif / .png / .jpg / .mp4 files here to add channels.
              Add a .ogg or .wav file with the same name for the sound.
              RMB = on/next/off, Shift+RMB = off, scroll = volume.
            ----------------------------------------------------------------
            """;

    private record ActiveTv(TvScreenState screen, @Nullable TvSoundInstance sound, @Nullable Path sidecar) {
    }

    private static final Map<BlockPos, ActiveTv> ACTIVE = new HashMap<>();
    private static TvChannelList channelList = TvChannelList.scan(null);
    private static List<String> cachedRejected = new ArrayList<>();
    private static long lastFolderMtime = Long.MIN_VALUE;
    private static boolean folderBootstrapped = false;
    private static boolean warnedUnsupportedOnce = false;
    private static final java.util.Random RANDOM = new java.util.Random();

    private static float tvVolume = 0.70F;

    private ClientTvManager() {
    }

    public static Path getTvFolder() {
        return FMLPaths.CONFIGDIR.get().resolve(SnowyRailsMod.MOD_ID).resolve("tv");
    }

    public static void ensureFolderExists() {
        if (folderBootstrapped) {
            return;
        }
        folderBootstrapped = true;
        Path dir = getTvFolder();
        try {
            Files.createDirectories(dir);
            Path readme = dir.resolve(README_NAME);
            if (!Files.exists(readme)) {
                Files.writeString(readme, README_TEXT, StandardCharsets.UTF_8);
            }
            scanFolder(true);
        } catch (IOException ex) {
            SnowyRailsMod.LOGGER.warn("Could not initialize TV folder {}: {}", dir, ex.getMessage());
        }
    }

    public static synchronized void scanFolder(boolean force) {
        Path dir = getTvFolder();
        try {
            if (!Files.exists(dir)) {
                Files.createDirectories(dir);
            }
            long mtime = Files.getLastModifiedTime(dir).toMillis();
            if (!force && mtime == lastFolderMtime) {
                return;
            }
            lastFolderMtime = mtime;
            TvChannelList list = TvChannelList.scan(dir);
            channelList = list;
            if (!list.rejected().equals(cachedRejected)) {
                warnedUnsupportedOnce = false;
            }
            cachedRejected = new ArrayList<>(list.rejected());
        } catch (IOException ex) {
            SnowyRailsMod.LOGGER.warn("Failed to scan TV folder {}: {}", dir, ex.getMessage());
        }
    }

    public static List<TvChannelList.Channel> channels() {
        return channelList.channels();
    }

    public static float getVolume() {
        return tvVolume;
    }

    public static int getVolumePercent() {
        return Math.round(tvVolume * 100.0F);
    }

    public static void adjustVolume(int deltaSteps) {
        int pct = getVolumePercent() + deltaSteps * 10;
        pct = Math.max(10, Math.min(100, pct));
        tvVolume = pct / 100.0F;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(
                    Component.translatable("message.snowyrails.tv.volume", pct).withStyle(ChatFormatting.GOLD),
                    true
            );
        }
    }

    /** Label for the crosshair HUD: the channel name, or null when the TV is off. */
    @Nullable
    public static Component getChannelLabelAt(BlockPos pos) {
        ActiveTv tv = ACTIVE.get(pos);
        if (tv == null) {
            return null;
        }
        TvChannelList.Channel ch = channelOf(tv.screen().channelFile());
        return ch != null ? Component.literal(ch.name()) : null;
    }

    public static boolean isPlayingAt(BlockPos pos) {
        return ACTIVE.containsKey(pos);
    }

    @Nullable
    public static TvScreenState getScreen(BlockPos pos) {
        ActiveTv tv = ACTIVE.get(pos);
        return tv == null ? null : tv.screen();
    }

    @Nullable
    private static TvChannelList.Channel channelOf(@Nullable Path file) {
        if (file == null) {
            return null;
        }
        String name = file.getFileName().toString();
        for (TvChannelList.Channel ch : channelList.channels()) {
            if (ch.fileName().equalsIgnoreCase(name)) {
                return ch;
            }
        }
        return null;
    }

    /** RMB / Shift+RMB on a TV. */
    public static void onTvInteract(BlockPos rawPos, boolean forceOff) {
        ensureFolderExists();
        scanFolder(false);
        Minecraft mc = Minecraft.getInstance();
        BlockPos pos = rawPos.immutable();
        ActiveTv cur = ACTIVE.get(pos);

        if (forceOff) {
            if (cur != null) {
                turnOffLocal(pos, true);
            } else {
                ModNetwork.sendToServer(new TvActionC2SPacket(pos, false, true, ""));
            }
            return;
        }

        // One friendly hint if the player dropped an unsupported file next to the channels.
        if (!warnedUnsupportedOnce && !cachedRejected.isEmpty() && mc.player != null) {
            warnedUnsupportedOnce = true;
            mc.player.displayClientMessage(
                    Component.translatable("message.snowyrails.tv.unsupported", cachedRejected.get(0))
                            .withStyle(ChatFormatting.YELLOW),
                    false
            );
        }

        List<TvChannelList.Channel> list = channelList.channels();
        int nextIndex;
        if (cur == null) {
            nextIndex = 0;
        } else {
            int current = indexOf(cur.screen().channelFile(), list);
            nextIndex = current + 1;
        }
        if (nextIndex >= list.size()) {
            // Walked past the last channel -> power off, exactly like the last radio station.
            turnOffLocal(pos, true);
            return;
        }

        TvChannelList.Channel ch = list.get(nextIndex);
        startLocal(pos, ch);
        ModNetwork.sendToServer(new TvActionC2SPacket(pos, true, false, ch.fileName()));
        if (mc.player != null) {
            mc.player.displayClientMessage(
                    Component.translatable("message.snowyrails.tv.playing", ch.name())
                            .withStyle(ChatFormatting.GOLD),
                    true
            );
        }
    }

    private static int indexOf(@Nullable Path file, List<TvChannelList.Channel> list) {
        if (file == null) {
            return -1;
        }
        String name = file.getFileName().toString();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).fileName().equalsIgnoreCase(name)) {
                return i;
            }
        }
        return -1;
    }

    private static void startLocal(BlockPos pos, TvChannelList.Channel ch) {
        stopLocal(pos);
        long now = System.currentTimeMillis();
        TvScreenState screen = new TvScreenState();
        screen.setSeed(RANDOM.nextInt(1000));
        screen.powerOn(now);
        TvSoundInstance sound = null;
        if (ch.audio() != null) {
            sound = new TvSoundInstance(pos, ch.audio());
            Minecraft.getInstance().getSoundManager().play(sound);
        }
        // The picture follows the local file; the server only needs its name for sync.
        screen.tune(ch.video(), now);
        ACTIVE.put(pos, new ActiveTv(screen, sound, ch.audio()));
    }

    /** Plays the "no signal" snow for a channel this client does not have. */
    public static void startSnow(BlockPos pos, long now) {
        stopLocal(pos);
        TvScreenState screen = new TvScreenState();
        screen.setSeed(RANDOM.nextInt(1000));
        screen.powerOn(now);
        screen.tune(null, now);
        TvSoundInstance sound = new TvSoundInstance(pos, null);
        Minecraft.getInstance().getSoundManager().play(sound);
        ACTIVE.put(pos.immutable(), new ActiveTv(screen, sound, null));
    }

    private static void turnOffLocal(BlockPos pos, boolean notifyServer) {
        ActiveTv prev = ACTIVE.remove(pos);
        if (prev != null) {
            if (prev.sound() != null) {
                prev.sound().stopNow();
                Minecraft.getInstance().getSoundManager().stop(prev.sound());
            }
            prev.screen().close();
        }
        if (notifyServer) {
            ModNetwork.sendToServer(new TvActionC2SPacket(pos, false, true, ""));
        }
    }

    public static void stopLocal(BlockPos pos) {
        turnOffLocal(pos, false);
    }

    public static void pruneRemoved() {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        for (BlockPos pos : new ArrayList<>(ACTIVE.keySet())) {
            if (level.isLoaded(pos) && !(level.getBlockState(pos).getBlock()
                    instanceof com.snowyrails.block.TrainTvBlock)) stopLocal(pos);
        }
    }

    public static void stopAllLocal() {
        for (BlockPos pos : new ArrayList<>(ACTIVE.keySet())) {
            stopLocal(pos);
        }
        ACTIVE.clear();
    }

    /** The block entity calls this every client tick so the tube animates. */
    public static void clientTick(BlockPos pos, BlockState state) {
        ActiveTv tv = ACTIVE.get(pos);
        if (tv == null) {
            return;
        }
        long now = System.currentTimeMillis();
        tv.screen().glitch().tick(now);
        // The block state is authoritative: if the server says off, the picture dies too.
        boolean lit = state.hasProperty(com.snowyrails.block.TrainTvBlock.LIT)
                && state.getValue(com.snowyrails.block.TrainTvBlock.LIT);
        if (!lit) {
            turnOffLocal(pos, false);
        }
    }

    /** Server -> client broadcast (co-op). */
    public static void handleRemoteState(TvStateS2CPacket msg) {
        ensureFolderExists();
        BlockPos pos = msg.pos().immutable();
        if (!msg.playing()) {
            stopLocal(pos);
            return;
        }
        String fileName = msg.channelFile();
        TvChannelList.Channel local = channelByName(fileName);
        long now = System.currentTimeMillis();
        if (local != null) {
            // Re-use the already playing channel if it is the same one.
            ActiveTv cur = ACTIVE.get(pos);
            if (cur != null && cur.screen().channelKey().equals(com.snowyrails.client.tv.TvChannelList
                    .cacheKey(local.video()))) {
                return;
            }
            startLocal(pos, local);
            return;
        }
        ActiveTv existing = ACTIVE.get(pos);
        if (existing != null && existing.screen().channelFile() == null
                && (existing.sound() == null || !existing.sound().isStopped())) return;
        startSnow(pos, now);
        Minecraft mc = Minecraft.getInstance();
        if (!msg.silent() && mc.player != null) {
            mc.player.displayClientMessage(
                    Component.translatable("message.snowyrails.tv.missing_coop",
                                    fileName.isEmpty() ? "?" : TvChannelList.prettyName(fileName))
                            .withStyle(ChatFormatting.YELLOW),
                    false
            );
        }
    }

    @Nullable
    private static TvChannelList.Channel channelByName(String fileName) {
        if (fileName == null || fileName.isEmpty()) {
            return null;
        }
        for (TvChannelList.Channel ch : channelList.channels()) {
            if (ch.fileName().equalsIgnoreCase(fileName)) {
                return ch;
            }
        }
        return null;
    }

    /** /snowyrails tv ... */
    public static void handleCommand(byte action) {
        ensureFolderExists();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        Path dir = getTvFolder().toAbsolutePath().normalize();
        switch (action) {
            case TvCommandS2CPacket.ACTION_FOLDER -> {
                Component openBtn = Component.literal("[" + dir + "]")
                        .withStyle(style -> style
                                .withColor(ChatFormatting.GOLD)
                                .withUnderlined(true)
                                .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE, dir.toString()))
                                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                        Component.translatable("command.snowyrails.tv.folder_hover"))));
                mc.player.displayClientMessage(
                        Component.translatable("command.snowyrails.tv.folder", openBtn)
                                .withStyle(ChatFormatting.YELLOW),
                        false
                );
            }
            case TvCommandS2CPacket.ACTION_RELOAD -> {
                scanFolder(true);
                mc.player.displayClientMessage(
                        Component.translatable("command.snowyrails.tv.reloaded", channelList.channels().size())
                                .withStyle(ChatFormatting.GREEN),
                        false
                );
                if (!cachedRejected.isEmpty()) {
                    mc.player.displayClientMessage(
                            Component.translatable("message.snowyrails.tv.unsupported", cachedRejected.get(0))
                                    .withStyle(ChatFormatting.YELLOW),
                            false
                    );
                }
            }
            case TvCommandS2CPacket.ACTION_LIST -> {
                scanFolder(true);
                mc.player.displayClientMessage(
                        Component.translatable("command.snowyrails.tv.list_header").withStyle(ChatFormatting.GOLD),
                        false
                );
                for (TvChannelList.Channel ch : channelList.channels()) {
                    String kind = switch (ch.fileName().toLowerCase(Locale.ROOT).substring(
                            ch.fileName().lastIndexOf('.') + 1)) {
                        case "gif" -> "GIF";
                        case "mp4" -> "MP4";
                        default -> "IMG";
                    };
                    String audio = ch.audio() == null ? "" : " ♪";
                    mc.player.displayClientMessage(
                            Component.literal("  " + kind + "  " + ch.name() + audio + " ")
                                    .withStyle(ChatFormatting.GREEN)
                                    .append(Component.literal("(" + ch.fileName() + ")")
                                            .withStyle(ChatFormatting.DARK_GRAY)),
                            false
                    );
                }
                if (channelList.channels().isEmpty()) {
                    mc.player.displayClientMessage(
                            Component.translatable("command.snowyrails.tv.list_empty")
                                    .withStyle(ChatFormatting.GRAY),
                            false
                    );
                }
            }
            case TvCommandS2CPacket.ACTION_STOP_ALL -> stopAllLocal();
            default -> {
            }
        }
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stopAllLocal();
    }
}
