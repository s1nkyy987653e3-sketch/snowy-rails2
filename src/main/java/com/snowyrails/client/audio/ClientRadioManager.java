package com.snowyrails.client.audio;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.network.ModNetwork;
import com.snowyrails.network.RadioActionC2SPacket;
import com.snowyrails.network.RadioCommandS2CPacket;
import com.snowyrails.network.RadioStateS2CPacket;
import com.snowyrails.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.sounds.SoundEvent;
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
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Client-side controller for the cozy vintage Soviet tube radio ("ВЭФ").
 * <ul>
 *   <li>Auto-creates {@code config/snowyrails/radio/} with a friendly bilingual guide.</li>
 *   <li>Automatically discovers any {@code .ogg} or {@code .wav} tracks without restarting the game.</li>
 *   <li>Plays user tracks FIRST on click, followed by 3 original cozy Soviet-winter radio loops.</li>
 *   <li>Gently hints when unsupported {@code .mp3}/{@code .flac}/{@code .m4a} files are spotted.</li>
 *   <li>Supports smooth mouse-wheel volume adjustment (10%..100%).</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = SnowyRailsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientRadioManager {
    private static final String[] BUILTIN_KEYS = {
            "radio.snowyrails.station.waltz",
            "radio.snowyrails.station.estrada",
            "radio.snowyrails.station.express"
    };

    private static final String README_NAME = "ПРОЧТИ_КАК_ДОБАВИТЬ_МУЗЫКУ.txt";
    private static final String README_TEXT = """
            ================================================================
              Snowy Rails — Своя музыка в ламповом радио «ВЭФ»
            ================================================================

            Как добавить любую свою песню (например, Алла Пугачёва — Арлекино):

            1. Положите файл в формате .ogg (Ogg Vorbis) или .wav прямо в эту папку!
               Например:
                 arlekino.ogg
                 или
                 Alla Pugacheva - Arlekino.ogg

               (Если у вас .mp3, просто переконвертируйте его в .ogg или .wav —
                подойдёт Audacity или любой онлайн-конвертер MP3 -> OGG.)

            2. Перезапускать Minecraft НЕ нужно!
               Просто подойдите к любому радио «ВЭФ» в поезде и нажмите ПКМ —
               ваши треки включатся самыми первыми!

            Управление радио «ВЭФ»:
              • ПКМ              — включить / переключить волну / выключить
              • Shift + ПКМ      — сразу выключить
              • Колёсико мыши    — громкость (10%..100%, навести прицел на радио)

            Команды в чате:
              • /snowyrails radio folder — показать ссылку на эту папку
              • /snowyrails radio list   — список всех волн и ваших треков
              • /snowyrails radio reload — пересканировать папку вручную
              • /snowyrails radio stop   — выключить все радиоприёмники

            Для игры с друзьями (кооп):
              Положите файл с одинаковым именем (например, arlekino.ogg) в эту папку
              у каждого игрока — радио будет синхронизироваться автоматически!

            ----------------------------------------------------------------
              English: Drop .ogg (Ogg Vorbis) or .wav files into this folder.
              No restart needed — right-click any VEF radio in the train!
              RMB = play/next | Shift+RMB = off | Scroll = volume.
            ----------------------------------------------------------------
            """;

    private record ActiveRadio(TrainRadioSoundInstance instance, int builtinIndex, String customFile) {
    }

    private static final Map<BlockPos, ActiveRadio> ACTIVE = new HashMap<>();
    private static final java.util.Set<BlockPos> LOCAL_TUNERS=new java.util.HashSet<>();
    private static final Map<BlockPos,Integer> RECOVERIES=new HashMap<>();
    private static final Map<BlockPos,Integer> STARTED_AT=new HashMap<>();
    private static int playbackTick;
    private static List<Path> cachedCustomTracks = new ArrayList<>();
    private static List<String> cachedUnsupportedFiles = new ArrayList<>();
    private static long lastFolderMtime = Long.MIN_VALUE;
    private static boolean folderBootstrapped = false;
    private static boolean warnedUnsupportedOnce = false;

    private static float radioVolume = 0.70F;

    private ClientRadioManager() {
    }

    public static Path getRadioFolder() {
        return FMLPaths.CONFIGDIR.get().resolve(SnowyRailsMod.MOD_ID).resolve("radio");
    }

    public static void ensureFolderExists() {
        if (folderBootstrapped) {
            return;
        }
        folderBootstrapped = true;
        Path dir = getRadioFolder();
        try {
            Files.createDirectories(dir);
            Path readme = dir.resolve(README_NAME);
            if (!Files.exists(readme)) {
                Files.writeString(readme, README_TEXT, StandardCharsets.UTF_8);
            }
            scanFolder(true);
        } catch (IOException ex) {
            SnowyRailsMod.LOGGER.warn("Could not initialize radio folder {}: {}", dir, ex.getMessage());
        }
    }

    public static synchronized void scanFolder(boolean force) {
        Path dir = getRadioFolder();
        try {
            if (!Files.exists(dir)) {
                Files.createDirectories(dir);
            }
            long mtime = Files.getLastModifiedTime(dir).toMillis();
            if (!force && mtime == lastFolderMtime) {
                return;
            }
            lastFolderMtime = mtime;

            List<Path> found = new ArrayList<>();
            List<String> unsupported = new ArrayList<>();
            try (Stream<Path> stream = Files.list(dir)) {
                stream.filter(Files::isRegularFile)
                        .filter(p -> RadioActionC2SPacket.sanitizeFileName(p.getFileName().toString()).equals(p.getFileName().toString()))
                        .forEach(p -> {
                    String name = p.getFileName().toString();
                    String lower = name.toLowerCase(Locale.ROOT);
                    if (lower.endsWith(".ogg") || lower.endsWith(".oga") || lower.endsWith(".wav")) {
                        found.add(p);
                    } else if (lower.endsWith(".mp3") || lower.endsWith(".flac")
                            || lower.endsWith(".m4a") || lower.endsWith(".aac") || lower.endsWith(".opus")) {
                        unsupported.add(name);
                    }
                });
            }
            found.sort(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)));
            unsupported.sort(String.CASE_INSENSITIVE_ORDER);
            cachedCustomTracks = found;
            if (!unsupported.equals(cachedUnsupportedFiles)) {
                warnedUnsupportedOnce = false;
            }
            cachedUnsupportedFiles = unsupported;
        } catch (IOException ex) {
            SnowyRailsMod.LOGGER.warn("Failed to scan radio folder {}: {}", dir, ex.getMessage());
        }
    }

    public static float getVolume() {
        return radioVolume;
    }

    public static int getVolumePercent() {
        return Math.round(radioVolume * 100.0F);
    }

    public static void adjustVolume(int deltaSteps) {
        int pct = getVolumePercent() + deltaSteps * 10;
        pct = Math.max(10, Math.min(100, pct));
        radioVolume = pct / 100.0F;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(
                    Component.translatable("message.snowyrails.radio.volume", pct)
                            .withStyle(ChatFormatting.GOLD),
                    true
            );
        }
    }

    public static boolean isPlayingAt(BlockPos pos) {
        ActiveRadio ar = ACTIVE.get(pos);
        return ar != null && !ar.instance().isStopped();
    }

    @Nullable
    public static Component getStationLabelAt(BlockPos pos) {
        ActiveRadio ar = ACTIVE.get(pos);
        if (ar == null || ar.instance().isStopped()) {
            return null;
        }
        if (!ar.customFile().isEmpty()) {
            return Component.literal(prettyTrackName(ar.customFile()));
        }
        int idx = Math.max(0, Math.min(BUILTIN_KEYS.length - 1, ar.builtinIndex()));
        return Component.translatable(BUILTIN_KEYS[idx]);
    }

    public static void onRadioInteract(BlockPos rawPos, boolean forceOff) {
        ensureFolderExists();
        scanFolder(false);

        Minecraft mc = Minecraft.getInstance();
        BlockPos pos = rawPos.immutable();
        LOCAL_TUNERS.add(pos);
        RECOVERIES.remove(pos);
        ActiveRadio cur = ACTIVE.get(pos);
        boolean currentlyPlaying = cur != null && !cur.instance().isStopped();

        if (forceOff) {
            if (currentlyPlaying) {
                stopLocal(pos);
                ModNetwork.sendToServer(new RadioActionC2SPacket(pos, false, (byte) 0, ""));
                if (mc.player != null) {
                    mc.player.displayClientMessage(
                            Component.translatable("message.snowyrails.radio.off").withStyle(ChatFormatting.GRAY),
                            true
                    );
                }
            } else {
                // Ensure server LIT state also stays false if desynced
                ModNetwork.sendToServer(new RadioActionC2SPacket(pos, false, (byte) 0, ""));
            }
            return;
        }

        // Notify once if the user placed an .mp3/.flac file so they know to convert to .ogg/.wav
        if (!warnedUnsupportedOnce && !cachedUnsupportedFiles.isEmpty() && mc.player != null) {
            warnedUnsupportedOnce = true;
            mc.player.displayClientMessage(
                    Component.translatable("message.snowyrails.radio.mp3_hint", cachedUnsupportedFiles.get(0))
                            .withStyle(ChatFormatting.YELLOW),
                    false
            );
        }

        int customCount = cachedCustomTracks.size();
        int totalStations = customCount + BUILTIN_KEYS.length;

        int nextSlot;
        if (!currentlyPlaying) {
            nextSlot = 0; // Custom tracks come FIRST, otherwise 96.2 FM Waltz!
        } else {
            int curSlot = resolveSlotIndex(cur, customCount);
            nextSlot = curSlot + 1;
        }

        if (nextSlot >= totalStations) {
            // Cycled past the last station -> cozy turn OFF
            stopLocal(pos);
            ModNetwork.sendToServer(new RadioActionC2SPacket(pos, false, (byte) 0, ""));
            if (mc.player != null) {
                mc.player.displayClientMessage(
                        Component.translatable("message.snowyrails.radio.off").withStyle(ChatFormatting.GRAY),
                        true
                );
            }
            return;
        }

        if (nextSlot < customCount) {
            Path file = cachedCustomTracks.get(nextSlot);
            String fileName = file.getFileName().toString();
            startLocal(pos, 0, fileName, file);
            ModNetwork.sendToServer(new RadioActionC2SPacket(pos, true, (byte) 0, fileName));
            if (mc.player != null) {
                mc.player.displayClientMessage(
                        Component.translatable("message.snowyrails.radio.playing_custom", prettyTrackName(fileName))
                                .withStyle(ChatFormatting.GOLD),
                        true
                );
            }
        } else {
            int builtinIdx = nextSlot - customCount;
            startLocal(pos, builtinIdx, "", null);
            ModNetwork.sendToServer(new RadioActionC2SPacket(pos, true, (byte) builtinIdx, ""));
            if (mc.player != null) {
                mc.player.displayClientMessage(
                        Component.translatable("message.snowyrails.radio.playing",
                                        Component.translatable(BUILTIN_KEYS[builtinIdx]))
                                .withStyle(ChatFormatting.GOLD),
                        true
                );
            }
        }
    }

    private static int resolveSlotIndex(ActiveRadio cur, int customCount) {
        if (!cur.customFile().isEmpty()) {
            for (int i = 0; i < customCount; i++) {
                if (cachedCustomTracks.get(i).getFileName().toString().equalsIgnoreCase(cur.customFile())) {
                    return i;
                }
            }
            return -1; // File was removed; jump cleanly to slot 0
        }
        return customCount + Math.max(0, Math.min(BUILTIN_KEYS.length - 1, cur.builtinIndex()));
    }

    public static void handleRemoteState(RadioStateS2CPacket msg) {
        ensureFolderExists();
        BlockPos pos = msg.pos().immutable();
        LOCAL_TUNERS.remove(pos);
        RECOVERIES.remove(pos);
        if (!msg.playing()) {
            stopLocal(pos);
            return;
        }

        String customName = RadioActionC2SPacket.sanitizeFileName(msg.customFile());
        int builtinIdx = Math.max(0, Math.min(BUILTIN_KEYS.length - 1, msg.builtinIndex()));

        if (!customName.isEmpty()) {
            scanFolder(false);
            Path localMatch = findCustomByName(customName);
            if (localMatch != null) {
                startLocal(pos, builtinIdx, localMatch.getFileName().toString(), localMatch);
                return;
            }
            // Friend has a custom file we don't have locally -> fall back smoothly to a cozy built-in station
            Minecraft mc = Minecraft.getInstance();
            if (!msg.silent() && mc.player != null) {
                mc.player.displayClientMessage(
                        Component.translatable("message.snowyrails.radio.missing_coop", customName)
                                .withStyle(ChatFormatting.YELLOW),
                        false
                );
            }
        }

        startLocal(pos, builtinIdx, "", null);
    }

    @Nullable
    private static Path findCustomByName(String fileName) {
        for (Path p : cachedCustomTracks) {
            if (p.getFileName().toString().equalsIgnoreCase(fileName)) {
                return p;
            }
        }
        return null;
    }

    private static void startLocal(BlockPos pos, int builtinIdx, String customName, @Nullable Path customPath) {
        ActiveRadio existing = ACTIVE.get(pos);
        if (existing != null && !existing.instance().isStopped()
                && existing.builtinIndex() == builtinIdx && existing.customFile().equals(customName)) return;
        stopLocal(pos);
        Minecraft mc = Minecraft.getInstance();
        SoundEvent event = customPath != null ? ModSounds.RADIO_CUSTOM.get() : builtinSound(builtinIdx);
        TrainRadioSoundInstance inst = new TrainRadioSoundInstance(pos, event, customPath);
        ACTIVE.put(pos.immutable(), new ActiveRadio(inst, builtinIdx, customName));
        STARTED_AT.put(pos.immutable(),playbackTick);
        mc.getSoundManager().play(inst);
    }

    public static void stopLocal(BlockPos pos) {
        ActiveRadio prev = ACTIVE.remove(pos);
        STARTED_AT.remove(pos);
        if (prev != null) {
            prev.instance().stopNow();
            Minecraft.getInstance().getSoundManager().stop(prev.instance());
        }
    }

    public static void pruneStopped() {
        var mc=Minecraft.getInstance();
        if(mc.level==null||mc.player==null||mc.isPaused())return;
        playbackTick++;
        for(BlockPos pos:new ArrayList<>(ACTIVE.keySet())){
            var current=ACTIVE.get(pos);var sound=current.instance();
            if(sound.disposed()){stopLocal(pos);LOCAL_TUNERS.remove(pos);RECOVERIES.remove(pos);continue;}
            // isStopped alone never notices natural streaming EOF: SoundEngine removes its source.
            int age=playbackTick-STARTED_AT.getOrDefault(pos,playbackTick);
            if(mc.getSoundManager().isActive(sound)){
                if(age>=600)RECOVERIES.remove(pos); // independent later stalls get their own bounded recovery
                continue;
            }
            if(age<100)continue;
            if(!mc.level.isLoaded(pos))continue; // chunk gaps are not user stop commands
            if(sound.completed()){
                scanFolder(false);
                int total=cachedCustomTracks.size()+BUILTIN_KEYS.length;
                int next=Math.floorMod(resolveSlotIndex(current,cachedCustomTracks.size())+1,total);
                boolean custom=next<cachedCustomTracks.size();
                Path file=custom?cachedCustomTracks.get(next):null;
                String name=custom?file.getFileName().toString():"";
                int builtin=custom?0:next-cachedCustomTracks.size();
                startLocal(pos,builtin,name,file);
                RECOVERIES.remove(pos);
                // Only the person who tuned this radio publishes automatic changes in co-op.
                if(LOCAL_TUNERS.contains(pos))ModNetwork.sendToServer(new RadioActionC2SPacket(pos,true,(byte)builtin,name));
            }else{
                int attempts=RECOVERIES.getOrDefault(pos,0);
                if(attempts>=3){stopLocal(pos);LOCAL_TUNERS.remove(pos);continue;}
                RECOVERIES.put(pos,attempts+1);
                stopLocal(pos); // force a fresh OpenAL source, not the duplicate-state fast path
                startLocal(pos,current.builtinIndex(),current.customFile(),findCustomByName(current.customFile()));
            }
        }
    }

    public static void stopAllLocal() {
        Minecraft mc = Minecraft.getInstance();
        for (ActiveRadio ar : ACTIVE.values()) {
            ar.instance().stopNow();
            mc.getSoundManager().stop(ar.instance());
        }
        ACTIVE.clear();
        LOCAL_TUNERS.clear();RECOVERIES.clear();STARTED_AT.clear();playbackTick=0;
    }

    private static SoundEvent builtinSound(int idx) {
        return switch (idx) {
            case 1 -> ModSounds.RADIO_ESTRADA.get();
            case 2 -> ModSounds.RADIO_EXPRESS.get();
            default -> ModSounds.RADIO_WALTZ.get();
        };
    }

    public static void handleCommand(byte action) {
        ensureFolderExists();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        Path dir = getRadioFolder().toAbsolutePath().normalize();

        switch (action) {
            case RadioCommandS2CPacket.ACTION_FOLDER -> {
                Component openBtn = Component.literal("[" + dir + "]")
                        .withStyle(style -> style
                                .withColor(ChatFormatting.GOLD)
                                .withUnderlined(true)
                                .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE, dir.toString()))
                                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                        Component.translatable("command.snowyrails.radio.folder_hover"))));
                mc.player.displayClientMessage(
                        Component.translatable("command.snowyrails.radio.folder", openBtn)
                                .withStyle(ChatFormatting.YELLOW),
                        false
                );
            }
            case RadioCommandS2CPacket.ACTION_RELOAD -> {
                scanFolder(true);
                mc.player.displayClientMessage(
                        Component.translatable("command.snowyrails.radio.reloaded", cachedCustomTracks.size())
                                .withStyle(ChatFormatting.GREEN),
                        false
                );
                if (!cachedUnsupportedFiles.isEmpty()) {
                    mc.player.displayClientMessage(
                            Component.translatable("message.snowyrails.radio.mp3_hint", cachedUnsupportedFiles.get(0))
                                    .withStyle(ChatFormatting.YELLOW),
                            false
                    );
                }
            }
            case RadioCommandS2CPacket.ACTION_LIST -> {
                scanFolder(true);
                mc.player.displayClientMessage(
                        Component.translatable("command.snowyrails.radio.list_header")
                                .withStyle(ChatFormatting.GOLD),
                        false
                );
                for (int i = 0; i < cachedCustomTracks.size(); i++) {
                    String fn = cachedCustomTracks.get(i).getFileName().toString();
                    mc.player.displayClientMessage(
                            Component.literal("  ♫ " + prettyTrackName(fn) + " ")
                                    .withStyle(ChatFormatting.GREEN)
                                    .append(Component.literal("(" + fn + ")").withStyle(ChatFormatting.DARK_GRAY)),
                            false
                    );
                }
                if (cachedCustomTracks.isEmpty()) {
                    mc.player.displayClientMessage(
                            Component.translatable("command.snowyrails.radio.list_empty")
                                    .withStyle(ChatFormatting.GRAY),
                            false
                    );
                }
                for (String key : BUILTIN_KEYS) {
                    mc.player.displayClientMessage(
                            Component.literal("  ♫ ").withStyle(ChatFormatting.GOLD)
                                    .append(Component.translatable(key).withStyle(ChatFormatting.WHITE)),
                            false
                    );
                }
            }
            case RadioCommandS2CPacket.ACTION_STOP_ALL -> stopAllLocal();
            default -> {
            }
        }
    }

    public static String prettyTrackName(String fileName) {
        int dot = fileName.lastIndexOf('.');
        String base = dot > 0 ? fileName.substring(0, dot) : fileName;
        return base.replace('_', ' ').trim();
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stopAllLocal();
    }
}
