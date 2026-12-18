package com.snowyrails.client.tv;

import com.snowyrails.SnowyRailsMod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

/**
 * The channel list of one {@code config/snowyrails/tv/} folder: which files are
 * channels, their sidecar sound tracks, and the simple kind the TV understands.
 *
 * <p>Channel = a {@code .gif}, {@code .png}, {@code .jpg}/{@code .jpeg} or
 * {@code .mp4} file. A {@code .ogg}/{@code .wav} file with the same base name is
 * appended as that channel's sound (the "sidecar" track). Sidecars never become a
 * channel on their own; without one the TV plays its own warm snow sound.</p>
 */
public final class TvChannelList {
    public record Channel(Path video, @org.jetbrains.annotations.Nullable Path audio, String name) {
        public String fileName() {
            return video.getFileName().toString();
        }
    }

    private static final Set<String> VIDEO_EXT = Set.of("gif", "png", "jpg", "jpeg", "mp4");
    private static final Set<String> AUDIO_EXT = Set.of("ogg", "oga", "wav");
    private static final Set<String> REJECTED_EXT = Set.of("webp", "bmp", "tif", "tiff", "avi", "mkv", "mov",
            "mp3", "flac", "m4a", "aac", "opus", "wmv", "webm");

    private final List<Channel> channels = new ArrayList<>();
    private final List<String> rejected = new ArrayList<>();

    private TvChannelList() {
    }

    public List<Channel> channels() {
        return java.util.List.copyOf(channels);
    }

    /** Files the player dropped in that the tube cannot show. */
    public List<String> rejected() {
        return java.util.List.copyOf(rejected);
    }

    public static TvChannelList scan(Path dir) {
        TvChannelList list = new TvChannelList();
        if (dir == null) {
            return list;
        }
        try {
            Files.createDirectories(dir);
        } catch (IOException ex) {
            SnowyRailsMod.LOGGER.warn("Could not create TV folder {}: {}", dir, ex.getMessage());
            return list;
        }
        List<Path> files = new ArrayList<>();
        try (Stream<Path> stream = Files.list(dir)) {
            stream.filter(Files::isRegularFile).forEach(files::add);
        } catch (IOException ex) {
            SnowyRailsMod.LOGGER.warn("Could not scan TV folder {}: {}", dir, ex.getMessage());
            return list;
        }
        files.sort(Comparator.comparing((Path p) -> p.getFileName().toString().toLowerCase(Locale.ROOT))
                .thenComparing(p -> p.getFileName().toString()));

        List<Path> videos = new ArrayList<>();
        List<Path> audios = new ArrayList<>();
        for (Path p : files) {
            String name=p.getFileName().toString();
            if(!com.snowyrails.network.RadioActionC2SPacket.sanitizeFileName(name).equals(name)) {
                list.rejected.add(name);continue;
            }
            String ext = extension(p);
            if (VIDEO_EXT.contains(ext)) {
                videos.add(p);
            } else if (AUDIO_EXT.contains(ext)) {
                audios.add(p);
            } else if (REJECTED_EXT.contains(ext)) {
                list.rejected.add(p.getFileName().toString());
            }
        }
        for (Path video : videos) {
            String base = baseName(video);
            Path sidecar = null;
            for (Path audio : audios) {
                if (baseName(audio).equalsIgnoreCase(base)) {
                    sidecar = audio;
                    break;
                }
            }
            list.channels.add(new Channel(video, sidecar, prettyName(video.getFileName().toString())));
        }
        return list;
    }

    private static String extension(Path p) {
        String name = p.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static String baseName(Path p) {
        String name = p.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot < 0 ? name : name.substring(0, dot);
    }

    /** "новости_с_фронта.gif" -> "новости с фронта". */
    public static String prettyName(String fileName) {
        int dot = fileName.lastIndexOf('.');
        String base = dot > 0 ? fileName.substring(0, dot) : fileName;
        return base.replace('_', ' ').trim();
    }

    /** Channels whose decode is already cached, keyed by file + size + mtime. */
    public static String cacheKey(Path p) {
        try {
            return p.toAbsolutePath().normalize() + "|" + Files.size(p) + "|" + Files.getLastModifiedTime(p).toMillis();
        } catch (IOException ex) {
            return p.toAbsolutePath().normalize().toString();
        }
    }

    /** Kept for tests: a plain, deterministic view of the channel list. */
    public List<String> channelNames() {
        List<String> names = new ArrayList<>();
        for (Channel c : channels) {
            names.add(c.fileName());
        }
        return names;
    }
}
