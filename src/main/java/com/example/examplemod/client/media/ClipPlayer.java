package com.example.examplemod.client.media;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.client.Notice;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Plays a saved recording inside the library screen. */
public final class ClipPlayer {
    public static final Identifier FRAME = Identifier.fromNamespaceAndPath(ExampleMod.MOD_ID, "library/clip");
    private static final Object LOCK = new Object();
    private static List<byte[]> frames = List.of();
    private static Path path;
    private static int fps = 15;
    private static int shown = -1;
    private static int width;
    private static int height;
    private static long startedAt;
    private static boolean playing;
    private static boolean ready;
    private static boolean failed;
    private static boolean registered;
    private static int generation;

    private ClipPlayer() {
    }

    public static void open(Path file) {
        int token;
        synchronized (LOCK) {
            generation++;
            token = generation;
            path = file;
            frames = List.of();
            ready = false;
            failed = false;
            playing = false;
            shown = -1;
        }
        Thread loader = new Thread(() -> {
            Loaded loaded = read(file);
            synchronized (LOCK) {
                if (token != generation) {
                    return;
                }
                frames = loaded.frames;
                fps = loaded.fps;
                ready = true;
                failed = loaded.frames.isEmpty();
                if (!failed) {
                    playing = true;
                    startedAt = System.nanoTime();
                }
            }
            if (loaded.frames.isEmpty()) {
                Notice.show("Couldn't read that clip");
            }
        }, "lon-clip");
        loader.setDaemon(true);
        loader.start();
    }

    public static void close() {
        synchronized (LOCK) {
            generation++;
            path = null;
            frames = List.of();
            ready = false;
            failed = false;
            playing = false;
            shown = -1;
        }
    }

    public static boolean isOpen(Path file) {
        return file != null && file.equals(path);
    }

    public static boolean ready() {
        return ready;
    }

    public static boolean failed() {
        return failed;
    }

    public static boolean playing() {
        return playing;
    }

    public static boolean hasFrame() {
        return shown >= 0 && width > 0 && height > 0;
    }

    public static int width() {
        return width;
    }

    public static int height() {
        return height;
    }

    /** Uploads the frame that should be on screen right now. Call from the render thread. */
    public static void pump() {
        byte[] jpeg;
        synchronized (LOCK) {
            if (!ready || frames.isEmpty() || path == null) {
                return;
            }
            int index = 0;
            if (playing) {
                long elapsed = System.nanoTime() - startedAt;
                index = (int) ((elapsed * fps) / 1_000_000_000L);
                if (index >= frames.size()) {
                    index = frames.size() - 1;
                    playing = false;
                }
            }
            if (index == shown) {
                return;
            }
            shown = index;
            jpeg = frames.get(index);
        }
        upload(jpeg);
    }

    private static void upload(byte[] jpeg) {
        Minecraft client = Minecraft.getInstance();
        if (client.getTextureManager() == null) {
            return;
        }
        try (ByteArrayInputStream input = new ByteArrayInputStream(jpeg)) {
            BufferedImage picture = ImageIO.read(input);
            if (picture == null) {
                return;
            }
            int imageWidth = picture.getWidth();
            int imageHeight = picture.getHeight();
            NativeImage image = new NativeImage(imageWidth, imageHeight, false);
            int[] pixels = image.getPixelsABGR();
            int stride = pixels == null || imageHeight == 0 ? imageWidth : Math.max(imageWidth, pixels.length / imageHeight);
            boolean direct = pixels != null && pixels.length >= stride * imageHeight;
            for (int y = 0; y < imageHeight; y++) {
                for (int x = 0; x < imageWidth; x++) {
                    int argb = picture.getRGB(x, y);
                    int abgr = (argb & 0xFF00FF00) | ((argb & 0xFF) << 16) | ((argb >>> 16) & 0xFF);
                    if (direct) {
                        pixels[y * stride + x] = abgr;
                    } else {
                        image.setPixelABGR(x, y, abgr);
                    }
                }
            }
            DynamicTexture texture = new DynamicTexture(() -> "Lon clip", image);
            if (registered) {
                client.getTextureManager().release(FRAME);
            }
            client.getTextureManager().register(FRAME, texture);
            registered = true;
            texture.upload();
            width = imageWidth;
            height = imageHeight;
        } catch (Exception ignored) {
            failed = true;
        }
    }

    private static Loaded read(Path file) {
        Loaded loaded = new Loaded();
        loaded.fps = 15;
        try {
            byte[] data = Files.readAllBytes(file);
            int avih = indexOf(data, "avih");
            if (avih >= 0 && avih + 12 <= data.length) {
                int micros = readInt(data, avih + 8);
                if (micros > 0) {
                    loaded.fps = Math.max(1, Math.min(60, 1_000_000 / micros));
                }
            }
            int movi = indexOf(data, "movi");
            if (movi < 0) {
                return loaded;
            }
            int cursor = movi + 4;
            while (cursor + 8 <= data.length) {
                String id = new String(data, cursor, 4, java.nio.charset.StandardCharsets.US_ASCII);
                int size = readInt(data, cursor + 4);
                if (size < 0 || cursor + 8 + size > data.length) {
                    break;
                }
                if ("idx1".equals(id) || "JUNK".equals(id)) {
                    break;
                }
                if ("00dc".equals(id) || "01dc".equals(id)) {
                    byte[] jpeg = new byte[size];
                    System.arraycopy(data, cursor + 8, jpeg, 0, size);
                    loaded.frames.add(jpeg);
                }
                cursor += 8 + size + (size & 1);
            }
        } catch (Exception ignored) {
        }
        return loaded;
    }

    private static int indexOf(byte[] data, String text) {
        byte[] needle = text.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        for (int index = 0; index <= data.length - needle.length; index++) {
            boolean match = true;
            for (int offset = 0; offset < needle.length; offset++) {
                if (data[index + offset] != needle[offset]) {
                    match = false;
                    break;
                }
            }
            if (match) {
                return index;
            }
        }
        return -1;
    }

    private static int readInt(byte[] data, int offset) {
        return (data[offset] & 0xFF)
            | ((data[offset + 1] & 0xFF) << 8)
            | ((data[offset + 2] & 0xFF) << 16)
            | ((data[offset + 3] & 0xFF) << 24);
    }

    private static final class Loaded {
        private final List<byte[]> frames = new ArrayList<>();
        private int fps = 15;
    }
}
