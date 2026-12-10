package com.example.examplemod.client.media;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.example.examplemod.client.Notice;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import org.joml.Vector4f;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Iterator;

/** Records the gameplay framebuffer into a video file, one frame at a time. */
public final class GameRecorder {
    private static final int FPS = 15;
    private static final int CAPTURE_WIDTH = 640;
    private static final int CAPTURE_HEIGHT = 360;
    private static final java.util.concurrent.ArrayBlockingQueue<PackedFrame> FRAME_QUEUE = new java.util.concurrent.ArrayBlockingQueue<>(4);
    private static final Object LOCK = new Object();
    private static final long FRAME_NANOS = 1_000_000_000L / FPS;
    private static MjpegAvi video;
    private static long lastFrame;
    private static int width;
    private static int height;
    private static volatile boolean busy;
    private static volatile long busyAt;
    private static volatile int epoch;
    private static int failures;
    private static boolean paused;
    private static volatile boolean running;
    private static TextureTarget scaled;

    static {
        Thread worker = new Thread(GameRecorder::writeQueuedFrames, "triple-t-record");
        worker.setDaemon(true);
        worker.start();
    }

    private GameRecorder() {
    }

    public static boolean isRecording() {
        return video != null;
    }

    public static boolean isActive() {
        return pendingPath != null;
    }

    public static boolean isPaused() {
        return paused;
    }

    public static void togglePause() {
        if (pendingPath == null) {
            say("Start a recording first");
            return;
        }
        paused = !paused;
        say(paused ? "Recording paused" : "Recording resumed");
    }

    public static void start() {
        synchronized (LOCK) {
            if (pendingPath != null) {
                return;
            }
            try {
                Files.createDirectories(MediaLibrary.recordings());
                String name = "clip-" + DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss").format(LocalDateTime.now()) + ".avi";
                video = null;
                width = 0;
                height = 0;
                lastFrame = 0L;
                paused = false;
                running = true;
                epoch++;
                busy = false;
                FRAME_QUEUE.clear();
                pendingPath = MediaLibrary.recordings().resolve(name);
            } catch (IOException ignored) {
                say("Couldn't start the recording");
                return;
            }
        }
        say("Recording");
    }

    private static java.nio.file.Path pendingPath;

    public static void stop() {
        synchronized (LOCK) {
            if (pendingPath == null) {
                say("Start a recording first");
                return;
            }
            paused = false;
            running = false;
        }
        say("Finishing the recording");
    }

    public static void capture() {
        if (!running || paused) {
            return;
        }
        long now = System.nanoTime();
        if (busy && now - busyAt > 750_000_000L) {
            busy = false;
            failures++;
        }
        if (busy || now - lastFrame < FRAME_NANOS || FRAME_QUEUE.remainingCapacity() == 0) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.gameRenderer == null) {
            return;
        }
        lastFrame = now;
        busy = true;
        busyAt = now;
        int token = epoch;
        try {
            RenderTarget source = client.gameRenderer.mainRenderTarget();
            RenderTarget target = scaledTarget(source);
            if (target == null) {
                busy = false;
                return;
            }
            Screenshot.takeScreenshot(target, image -> encode(image, token));
        } catch (Throwable ignored) {
            busy = false;
            failures++;
        }
    }

    private static RenderTarget scaledTarget(RenderTarget source) {
        if (source.getColorTexture() == null || source.getColorTextureView() == null) {
            return null;
        }
        if (scaled == null || scaled.getColorTexture() == null || scaled.getColorTexture().isClosed()) {
            scaled = new TextureTarget("lon-record", CAPTURE_WIDTH, CAPTURE_HEIGHT, true, source.getColorTexture().getFormat());
        }
        if (scaled.getColorTextureView() == null || scaled.getDepthTextureView() == null) {
            return null;
        }
        RenderSystem.getDevice().createCommandEncoder().clearColorTexture(scaled.getColorTexture(), new Vector4f(0.0F, 0.0F, 0.0F, 1.0F));
        source.blitAndBlendToTexture(scaled.getColorTextureView(), scaled.getDepthTextureView());
        return scaled;
    }

    private static void encode(NativeImage image, int token) {
        try {
            if (token != epoch) {
                return;
            }
            int sourceWidth = image.getWidth();
            int sourceHeight = image.getHeight();
            int[] pixels = image.getPixelsABGR();
            if (sourceWidth < 16 || sourceHeight < 16 || pixels == null || pixels.length < sourceWidth * sourceHeight) {
                return;
            }
            int stride = Math.max(sourceWidth, pixels.length / Math.max(1, sourceHeight));
            int[] copy = java.util.Arrays.copyOf(pixels, Math.min(pixels.length, stride * sourceHeight));
            FRAME_QUEUE.offer(new PackedFrame(token, sourceWidth, sourceHeight, stride, copy));
        } catch (Throwable ignored) {
            failures++;
        } finally {
            image.close();
            if (token == epoch) {
                busy = false;
            }
        }
    }

    private static void writeQueuedFrames() {
        while (true) {
            try {
                PackedFrame frame = FRAME_QUEUE.poll(200, java.util.concurrent.TimeUnit.MILLISECONDS);
                if (frame == null) {
                    finishIfStopped();
                    continue;
                }
                if (frame.epoch != epoch) {
                    continue;
                }
                int[] packed = rgb(frame);
                if (packed == null) {
                    continue;
                }
                int outWidth = packed[0];
                int outHeight = packed[1];
                BufferedImage picture = new BufferedImage(outWidth, outHeight, BufferedImage.TYPE_INT_RGB);
                picture.setRGB(0, 0, outWidth, outHeight, packed, 2, outWidth);
                byte[] jpeg = jpeg(picture);
                if (jpeg == null) {
                    continue;
                }
                synchronized (LOCK) {
                    if (pendingPath == null) {
                        continue;
                    }
                    if (video == null) {
                        video = new MjpegAvi(pendingPath, outWidth, outHeight, FPS);
                        width = outWidth;
                        height = outHeight;
                    }
                    if (outWidth == width && outHeight == height) {
                        video.frame(jpeg);
                    }
                }
            } catch (InterruptedException ignored) {
                return;
            } catch (Throwable ignored) {
                failures++;
            }
        }
    }

    private static void finishIfStopped() {
        if (running) {
            return;
        }
        MjpegAvi finishing;
        synchronized (LOCK) {
            if (busy && System.nanoTime() - busyAt < 2_000_000_000L) {
                return;
            }
            if (running || pendingPath == null || !FRAME_QUEUE.isEmpty()) {
                return;
            }
            busy = false;
            finishing = video;
            video = null;
            pendingPath = null;
        }
        if (finishing == null) {
            say("Recording was empty");
            return;
        }
        try {
            int frames = finishing.frames();
            finishing.close();
            say(frames > 0 ? "Recording saved (" + frames + " frames)" : "Recording was empty");
        } catch (IOException ignored) {
            say("Couldn't finish the recording");
        }
    }

    private static byte[] jpeg(BufferedImage frame) throws IOException {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
        if (!writers.hasNext()) {
            return null;
        }
        ImageWriter writer = writers.next();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (MemoryCacheImageOutputStream output = new MemoryCacheImageOutputStream(bytes)) {
            writer.setOutput(output);
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(0.72F);
            writer.write(null, new IIOImage(frame, null, null), param);
        } finally {
            writer.dispose();
        }
        return bytes.toByteArray();
    }

    private static int[] rgb(PackedFrame frame) {
        int step = Math.max(1, Math.max(frame.width / CAPTURE_WIDTH, frame.height / CAPTURE_HEIGHT));
        int outWidth = frame.width / step & ~1;
        int outHeight = frame.height / step & ~1;
        if (outWidth < 16 || outHeight < 16 || frame.abgr.length < frame.stride * frame.height) {
            return null;
        }
        int[] packed = new int[2 + outWidth * outHeight];
        packed[0] = outWidth;
        packed[1] = outHeight;
        int cursor = 2;
        for (int y = 0; y < outHeight; y++) {
            int sourceY = y * step;
            for (int x = 0; x < outWidth; x++) {
                int abgr = frame.abgr[sourceY * frame.stride + x * step];
                packed[cursor++] = ((abgr & 0xFF) << 16) | (abgr & 0xFF00) | ((abgr >> 16) & 0xFF);
            }
        }
        return packed;
    }

    private record PackedFrame(int epoch, int width, int height, int stride, int[] abgr) {
    }

    private static void say(String text) {
        Notice.show(text);
    }
}
