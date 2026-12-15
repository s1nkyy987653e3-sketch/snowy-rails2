package com.snowyrails.client.tv;

import com.snowyrails.SnowyRailsMod;
import org.jcodec.api.FrameGrab;
import org.jcodec.common.model.Picture;
import org.jcodec.api.PictureWithMetadata;
import java.util.function.Consumer;
import org.jcodec.common.io.FileChannelWrapper;
import org.jcodec.common.io.NIOUtils;
import org.jetbrains.annotations.Nullable;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageInputStream;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * One TV channel: a loop of already-scaled frames plus their durations.
 *
 * <p>Supported files in {@code config/snowyrails/tv/}:</p>
 * <ul>
 *   <li><b>.gif</b> — every frame with its own GIF delay, composited the way a browser does;</li>
 *   <li><b>.png / .jpg</b> — a single still picture that stays on screen;</li>
 *   <li><b>.mp4</b> — H.264 through the bundled JCodec, sampled slowly (see
 *       {@link #VIDEO_FPS}) because a pure-Java H.264 decoder is an order of
 *       magnitude slower than a native one.</li>
 * </ul>
 *
 * <p>Every frame is stored as {@code int[]} ARGB at the tube's own resolution
 * ({@link TvEffectMath#SCREEN_W} x {@link TvEffectMath#SCREEN_H}), so decoding happens
 * once on a worker thread and the render thread only swaps buffers.</p>
 */
public final class TvChannelAsset {
    public enum Kind { GIF, STILL, VIDEO }

    /** Hard cap on a decoded animation, so a 20-minute GIF cannot eat the heap. */
    public static final int MAX_FRAMES = 480;
    /** Video is sampled at this rate: pure-Java H.264 cannot keep up with 24/30 fps. */
    public static final double VIDEO_FPS = 6.0;
    /** Only the first minute of a clip is decoded (360 frames at {@link #VIDEO_FPS}). */
    public static final int MAX_VIDEO_SECONDS = 60;
    public static final int MAX_VIDEO_SOURCE_FRAMES = MAX_VIDEO_SECONDS * 240;

    private final Path file;
    private final Kind kind;
    private final List<int[]> frames = new ArrayList<>();
    private final List<Integer> delaysMs = new ArrayList<>();
    private final String error;

    private TvChannelAsset(Path file, Kind kind, @Nullable String error) {
        this.file = file;
        this.kind = kind;
        this.error = error;
    }

    public Path file() {
        return file;
    }

    public Kind kind() {
        return kind;
    }

    /** Non-null when the file could not be decoded; the tube then plays snow. */
    @Nullable
    public synchronized String error() {
        return error;
    }

    public synchronized int frameCount() {
        return frames.size();
    }

    public synchronized boolean isReady() {
        return !frames.isEmpty();
    }

    public synchronized long totalDurationMs() {
        long total = 0;
        for (int d : delaysMs) {
            total += Math.max(1, d);
        }
        return Math.max(1, total);
    }

    /** Frame index for a wall-clock position, wrapping the loop. */
    public synchronized int frameAt(long elapsedMs) {
        int n = frames.size();
        if (n == 0) {
            return -1;
        }
        if (n == 1) {
            return 0;
        }
        long pos = Math.floorMod(elapsedMs, totalDurationMs());
        for (int i = 0; i < n; i++) {
            pos -= Math.max(1, delaysMs.get(i));
            if (pos < 0) {
                return i;
            }
        }
        return n - 1;
    }

    /** The frame itself; the renderer only reads it. */
    @Nullable
    public synchronized int[] frame(int index) {
        if (index < 0 || index >= frames.size()) {
            return null;
        }
        return frames.get(index);
    }

    private synchronized void addFrame(int[] frame, int delayMs) {
        if (frames.size() >= MAX_FRAMES) {
            return;
        }
        frames.add(frame);
        delaysMs.add(Math.max(20, delayMs));
    }

    /** Pixel payload only; excludes decoder working memory and active screens. */
    public synchronized long decodedBytes() {
        long bytes=0;for(int[] frame:frames)bytes+=(long)frame.length*Integer.BYTES;
        return bytes;
    }
    public static final int MAX_IMAGE_SIDE=4096;
    public static final long MAX_IMAGE_PIXELS=8L*1024*1024;
    public static final long MAX_FILE_BYTES=256L*1024*1024;
    private static void checkDimensions(int width,int height) throws IOException {
        if(width<1||height<1||width>MAX_IMAGE_SIDE||height>MAX_IMAGE_SIDE||(long)width*height>MAX_IMAGE_PIXELS)
            throw new IOException("Media dimensions exceed4096side/8Mpixel limit: "+width+"x"+height);
    }
    private static void checkCancelled() throws java.io.InterruptedIOException {
        if(Thread.currentThread().isInterrupted())throw new java.io.InterruptedIOException("TV decode cancelled");
    }

    public String displayName() {
        return TvChannelList.prettyName(file.getFileName().toString());
    }

    // ------------------------------------------------------------------ loading

    /** Decodes the channel on the calling (worker) thread. Never throws. */
    public static TvChannelAsset load(Path file) {
        return load(file, asset -> { });
    }

    public static TvChannelAsset load(Path file, Consumer<TvChannelAsset> preview) {
        String lower = file.getFileName().toString().toLowerCase(Locale.ROOT);
        try {
            checkCancelled();
            if(java.nio.file.Files.size(file)>MAX_FILE_BYTES)throw new IOException("TV media file exceeds256MiB");
            if (lower.endsWith(".gif")) {
                return loadGif(file);
            }
            if (lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
                return loadStill(file);
            }
            if (lower.endsWith(".mp4")) {
                return loadVideo(file, preview);
            }
            return new TvChannelAsset(file, Kind.STILL, "unsupported file type");
        } catch (java.io.InterruptedIOException cancelled) {
            throw new java.util.concurrent.CancellationException(cancelled.getMessage());
        } catch (Throwable t) {
            SnowyRailsMod.LOGGER.warn("TV channel {} could not be decoded: {}", file.getFileName(), t.toString());
            return new TvChannelAsset(file, Kind.STILL, t.getMessage() == null ? t.toString() : t.getMessage());
        }
    }

    private static TvChannelAsset loadStill(Path file) throws IOException {
        try(ImageInputStream in=ImageIO.createImageInputStream(file.toFile())) {
            if(in==null)throw new IOException("Unreadable image");
            Iterator<ImageReader> readers=ImageIO.getImageReaders(in);
            if(!readers.hasNext())throw new IOException("not a readable PNG/JPEG");
            ImageReader reader=readers.next();
            try {
                reader.setInput(in,true,true);
                checkDimensions(reader.getWidth(0),reader.getHeight(0));
                checkCancelled();
                BufferedImage image=reader.read(0);
                checkCancelled();
                TvChannelAsset asset=new TvChannelAsset(file,Kind.STILL,null);
                asset.addFrame(toScreen(image),1000);return asset;
            } finally {reader.dispose();}
        }
    }

    private static TvChannelAsset loadGif(Path file) throws IOException {
        TvChannelAsset asset = new TvChannelAsset(file, Kind.GIF, null);
        try (ImageInputStream in = ImageIO.createImageInputStream(file.toFile())) {
            Iterator<ImageReader> readers = ImageIO.getImageReadersByFormatName("gif");
            if (in == null || !readers.hasNext()) {
                throw new IOException("no GIF decoder available");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, false, false);
                int canvasW = Math.max(1, reader.getWidth(0));
                int canvasH = Math.max(1, reader.getHeight(0));
                IIOMetadata streamMeta=reader.getStreamMetadata();
                if(streamMeta!=null) {
                    var root=(IIOMetadataNode)streamMeta.getAsTree("javax_imageio_gif_stream_1.0");
                    var logical=child(root,"LogicalScreenDescriptor");
                    if(logical!=null){canvasW=intAttr(logical,"logicalScreenWidth");canvasH=intAttr(logical,"logicalScreenHeight");}
                }
                checkDimensions(canvasW,canvasH);
                BufferedImage canvas = new BufferedImage(canvasW, canvasH, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = canvas.createGraphics();
                try {
                for (int i = 0; i < MAX_FRAMES; i++) {
                    checkCancelled();
                    BufferedImage frame;
                    try {
                        checkDimensions(reader.getWidth(i),reader.getHeight(i));
                        frame=reader.read(i);
                    } catch(IndexOutOfBoundsException end) {break;}
                    int delay = gifDelayMs(reader, i);
                    int offX = 0, offY = 0, disposal = 0;
                    IIOMetadataNode root = gifRoot(reader, i);
                    if (root != null) {
                        IIOMetadataNode desc = child(root, "ImageDescriptor");
                        if (desc != null) {
                            offX = intAttr(desc, "imageLeftPosition");
                            offY = intAttr(desc, "imageTopPosition");
                        }
                        IIOMetadataNode gce = child(root, "GraphicControlExtension");
                        if (gce != null) {
                            String d = gce.getAttribute("disposalMethod");
                            disposal = d.equals("restoreToBackgroundColor") ? 2
                                    : d.equals("restoreToPrevious") ? 3 : 0;
                        }
                    }
                    BufferedImage previous = disposal == 3 ? copyOf(canvas) : null;
                    g.drawImage(frame, offX, offY, null);
                    asset.addFrame(toScreen(canvas), delay);
                    if (disposal == 2) {
                        g.setComposite(java.awt.AlphaComposite.Clear);
                        g.fillRect(offX, offY, frame.getWidth(), frame.getHeight());
                        g.setComposite(java.awt.AlphaComposite.SrcOver);
                    } else if (disposal == 3 && previous != null) {
                        g.dispose();
                        canvas = previous;
                        g = canvas.createGraphics();
                    }
                }
                } finally {g.dispose();}
            } finally {
                reader.dispose();
            }
        }
        if (!asset.isReady()) {
            throw new IOException("GIF has no frames");
        }
        return asset;
    }

    @Nullable
    private static IIOMetadataNode gifRoot(ImageReader reader, int frame) {
        try {
            IIOMetadata meta = reader.getImageMetadata(frame);
            return meta == null ? null : (IIOMetadataNode) meta.getAsTree("javax_imageio_gif_image_1.0");
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static int gifDelayMs(ImageReader reader, int frame) {
        IIOMetadataNode root = gifRoot(reader, frame);
        IIOMetadataNode gce = child(root, "GraphicControlExtension");
        if (gce != null) {
            try {
                int hundredths = Integer.parseInt(gce.getAttribute("delayTime"));
                // Browsers treat 0-1 as "as fast as possible"; anything else is 1/100 s.
                return hundredths <= 1 ? 100 : hundredths * 10;
            } catch (NumberFormatException ignored) {
                // fall through
            }
        }
        return 100;
    }

    @Nullable
    private static IIOMetadataNode child(@Nullable IIOMetadataNode parent, String name) {
        if (parent == null) {
            return null;
        }
        for (int i = 0; i < parent.getLength(); i++) {
            if (parent.item(i) instanceof IIOMetadataNode n && n.getNodeName().equalsIgnoreCase(name)) {
                return n;
            }
        }
        return null;
    }

    private static int intAttr(IIOMetadataNode node, String name) {
        try {
            String v = node.getAttribute(name);
            return v == null || v.isEmpty() ? 0 : Integer.parseInt(v);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private static BufferedImage copyOf(BufferedImage src) {
        BufferedImage copy = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = copy.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return copy;
    }

    /** Scales/crops a Java2D image into the tube resolution. */
    static int[] toScreen(BufferedImage img) {
        if (img == null) {
            return new int[TvEffectMath.SCREEN_W * TvEffectMath.SCREEN_H];
        }
        int w = img.getWidth(), h = img.getHeight();
        int[] src = img.getRGB(0, 0, w, h, null, 0, w);
        return TvEffectMath.fitToScreen(src, w, h, TvEffectMath.SCREEN_W, TvEffectMath.SCREEN_H);
    }

    // --------------------------------------------------------------------- MP4

    /**
     * Decodes an H.264 MP4 through the embedded JCodec. Sound is deliberately not
     * taken from the clip: the TV mixes the sidecar {@code .ogg}/{@code .wav} file
     * that sits next to the video, because JCodec cannot decode AAC.
     */
    private static TvChannelAsset loadVideo(Path file, Consumer<TvChannelAsset> preview) throws IOException {
        TvChannelAsset asset = new TvChannelAsset(file, Kind.VIDEO, null);
        FileChannelWrapper channel = null;
        try {
            channel = NIOUtils.readableChannel(file.toFile());
            FrameGrab grab = FrameGrab.createFrameGrab(channel);
            int maxFrames = Math.min(MAX_FRAMES, (int) Math.round(MAX_VIDEO_SECONDS * VIDEO_FPS));
            int delayMs = (int) Math.round(1000.0 / VIDEO_FPS);
            int good = 0;
            double nextSample = 0.0;
            double firstTimestamp = Double.NaN;
            // Decode in a single forward pass. Re-seeking each sample re-decodes
            // the entire GOP and may throw at EOF, discarding the whole clip.
            for(int sourceFrames=0;good<maxFrames&&sourceFrames<MAX_VIDEO_SOURCE_FRAMES;sourceFrames++) {
                checkCancelled();
                long workStart = System.nanoTime();
                PictureWithMetadata decoded;
                try {
                    decoded = grab.getNativeFrameWithMetadata();
                } catch (IOException | RuntimeException ex) {
                    if (good == 0) {
                        throw ex;
                    }
                    SnowyRailsMod.LOGGER.warn("TV {}: keeping {} frames after decode error: {}",
                            file.getFileName(), good, ex.toString());
                    break;
                }
                if (decoded == null) {
                    break;
                }
                if(!Double.isFinite(decoded.getTimestamp()))throw new IOException("Nonfinite MP4 timestamp");
                if (Double.isNaN(firstTimestamp)) {
                    firstTimestamp = decoded.getTimestamp();
                }
                double time = decoded.getTimestamp() - firstTimestamp;
                if (time >= MAX_VIDEO_SECONDS) {
                    break;
                }
                if (time + 0.0001 >= nextSample) {
                    checkDimensions(decoded.getPicture().getWidth(),decoded.getPicture().getHeight());
                    asset.addFrame(videoToScreen(decoded.getPicture().cropped()), delayMs);
                    good++;
                    nextSample = time + 1.0 / VIDEO_FPS;
                    if (good == 1) {
                        preview.accept(asset);
                    }
                }
                // Leave CPU headroom for Minecraft, even on a two-core machine.
                long pauseMs = Math.min(50L, Math.max(2L,
                        (System.nanoTime() - workStart) / 1_000_000L));
                try {
                    Thread.sleep(pauseMs);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new java.io.InterruptedIOException("TV decode cancelled");
                }
            }
            if (good == 0) {
                throw new IOException("MP4 contains no decodable H.264 frames");
            }
            SnowyRailsMod.LOGGER.info("TV channel {}: decoded {} MP4 frames at {} fps",
                    file.getFileName(), good, VIDEO_FPS);
            return asset;
        } catch (IOException ex) {
            throw ex;
        } catch (Throwable t) {
            throw new IOException("MP4 decode failed: " + t, t);
        } finally {
            if (channel != null) {
                try {
                    channel.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    /** JCodec stores planar samples as signed bytes offset by -128. */
    private static int[] videoToScreen(Picture picture) {
        int w = picture.getWidth();
        int h = picture.getHeight();
        int[] pixels = TvYuvConverter.toArgb(w, h,
                picture.getPlaneData(0), picture.getPlaneData(1), picture.getPlaneData(2),
                picture.getPlaneWidth(1), picture.getPlaneHeight(1),
                picture.getPlaneWidth(2), picture.getPlaneHeight(2));
        return TvEffectMath.fitToScreen(pixels, w, h, TvEffectMath.SCREEN_W, TvEffectMath.SCREEN_H);
    }

    /** MP4 audio is never played, so the TV only accepts a sidecar track. */
    public static boolean isVideo(Path p) {
        return p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".mp4");
    }
}
