package com.example.examplemod.client.cosmetic;

import com.mojang.blaze3d.platform.NativeImage;
import com.example.examplemod.client.module.ModuleManager;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.stream.ImageInputStream;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Loads offline cape and shield images from .minecraft/custom_cosmetics and the built-in Tung library. */
public final class CosmeticManager {

    private static final Logger LOGGER = LoggerFactory.getLogger("examplemod/cosmetics");
    private static final int MAX_DIMENSION = 1024;
    private static final int MAX_GIF_FRAMES = 200;
    private static final long MAX_GIF_DECODED_PIXELS = 16_777_216L;
    private static final ExecutorService DECODER = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "Lon-Client-cosmetic-loader");
        thread.setDaemon(true);
        return thread;
    });
    private static final Map<String, AnimatedTexture> CAPES = new HashMap<>();
    private static final List<AnimatedTexture> LIBRARY_CAPES = new ArrayList<>();
    private static final List<AnimatedTexture> LIBRARY_SHIELDS = new ArrayList<>();
    private static AnimatedTexture shield;
    private static boolean initialized;
    private static boolean loading;

    private CosmeticManager() {
    }

    /** Creates the local folders and starts image decoding without blocking game startup. */
    public static void initialize() {
        if (initialized || loading) {
            return;
        }
        loading = true;
        Path root = FabricLoader.getInstance().getGameDir().resolve("custom_cosmetics");
        CompletableFuture.supplyAsync(() -> readCosmetics(root), DECODER)
            .whenComplete((loaded, failure) -> Minecraft.getInstance().execute(() -> {
                loading = false;
                if (failure != null) {
                    LOGGER.warn("Could not load local cosmetics", failure);
                    return;
                }
                registerCosmetics(loaded);
                initialized = true;
                LOGGER.info("Loaded {} local cape(s){}, plus {} library capes and {} library shields", CAPES.size(),
                    shield == null ? "" : " and a shield texture", LIBRARY_CAPES.size(), LIBRARY_SHIELDS.size());
            }));
    }

    /** Advances GIFs only while a world is active. It is safe at the title screen and when paused. */
    public static void tick(Minecraft client) {
        if (!initialized || client.level == null || client.player == null) {
            return;
        }
        long now = System.currentTimeMillis();
        // Only advance (and re-upload) textures that can actually be drawn right now.
        boolean capesOn = ModuleManager.COSMETICS.areCapesEnabled();
        boolean shieldsOn = ModuleManager.COSMETICS.areShieldsEnabled();
        AnimatedTexture libraryCape = capesOn ? selected(LIBRARY_CAPES, ModuleManager.COSMETICS.getCapeChoice()) : null;
        if (capesOn && libraryCape == null) {
            for (AnimatedTexture texture : CAPES.values()) {
                texture.advance(now);
            }
        }
        AnimatedTexture libraryShield = shieldsOn ? selected(LIBRARY_SHIELDS, ModuleManager.COSMETICS.getShieldChoice()) : null;
        if (shieldsOn && libraryShield == null && shield != null) {
            shield.advance(now);
        }
        if (libraryCape != null) {
            libraryCape.advance(now);
        }
        if (libraryShield != null) {
            libraryShield.advance(now);
        }
    }

    /** Returns the selected library cape, or a local cape for a matching profile name, if one was loaded. */
    public static Identifier getCapeTexture(String profileName) {
        if (!initialized || !ModuleManager.COSMETICS.areCapesEnabled() || profileName == null || profileName.isBlank()) {
            return null;
        }
        AnimatedTexture libraryCape = selected(LIBRARY_CAPES, ModuleManager.COSMETICS.getCapeChoice());
        if (libraryCape != null) {
            return libraryCape.identifier;
        }
        AnimatedTexture texture = CAPES.get(profileName.toLowerCase(Locale.ROOT));
        if (texture == null) {
            texture = CAPES.get("default");
        }
        return texture == null ? null : texture.identifier;
    }

    /** Returns the selected library shield or the optional local replacement texture for shield faces. */
    public static Identifier getShieldTexture() {
        if (!initialized || !ModuleManager.COSMETICS.areShieldsEnabled()) {
            return null;
        }
        AnimatedTexture libraryShield = selected(LIBRARY_SHIELDS, ModuleManager.COSMETICS.getShieldChoice());
        if (libraryShield != null) {
            return libraryShield.identifier;
        }
        return shield != null ? shield.identifier : null;
    }

    private static AnimatedTexture selected(List<AnimatedTexture> library, int choice) {
        return choice >= 0 && choice < library.size() ? library.get(choice) : null;
    }

    private static DecodedCosmetics readCosmetics(Path root) {
        List<DecodedImage> libraryCapes = new ArrayList<>();
        for (TungCosmeticLibrary.Design design : TungCosmeticLibrary.CAPES) {
            libraryCapes.add(new DecodedImage(Arrays.asList(TungCosmeticLibrary.buildCape(design)), design.delays(),
                TungCosmeticLibrary.CAPE_WIDTH, TungCosmeticLibrary.CAPE_HEIGHT));
        }
        List<DecodedImage> libraryShields = new ArrayList<>();
        for (TungCosmeticLibrary.Design design : TungCosmeticLibrary.SHIELDS) {
            libraryShields.add(new DecodedImage(Arrays.asList(TungCosmeticLibrary.buildShield(design)), design.delays(),
                TungCosmeticLibrary.SHIELD_SIZE, TungCosmeticLibrary.SHIELD_SIZE));
        }

        Path capesDirectory = root.resolve("capes");
        Path shieldsDirectory = root.resolve("shields");
        Map<String, DecodedImage> capes = Map.of();
        DecodedImage shieldImage = null;
        try {
            Files.createDirectories(capesDirectory);
            Files.createDirectories(shieldsDirectory);
            capes = readDirectory(capesDirectory);
            Map<String, DecodedImage> shields = readDirectory(shieldsDirectory);
            shieldImage = shields.get("default");
            if (shieldImage == null && !shields.isEmpty()) {
                shieldImage = shields.values().iterator().next();
            }
        } catch (IOException exception) {
            LOGGER.warn("Could not read the custom_cosmetics folders; only library cosmetics are available", exception);
        }
        return new DecodedCosmetics(capes, shieldImage, libraryCapes, libraryShields);
    }

    private static Map<String, DecodedImage> readDirectory(Path directory) throws IOException {
        Map<String, DecodedImage> images = new LinkedHashMap<>();
        try (var files = Files.list(directory)) {
            for (Path file : files.filter(Files::isRegularFile)
                .filter(CosmeticManager::isSupportedImage)
                .sorted(Comparator.comparing(path -> path.getFileName().toString().toLowerCase(Locale.ROOT)))
                .toList()) {
                try {
                    DecodedImage image = decode(file);
                    if (image != null) {
                        images.put(stem(file).toLowerCase(Locale.ROOT), image);
                    }
                } catch (Exception exception) {
                    LOGGER.warn("Skipping unreadable cosmetic image {}", file.getFileName(), exception);
                }
            }
        }
        return images;
    }

    private static boolean isSupportedImage(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".gif");
    }

    private static String stem(Path path) {
        String name = path.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot < 0 ? name : name.substring(0, dot);
    }

    private static DecodedImage decode(Path path) throws IOException {
        if (path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".gif")) {
            return decodeGif(path);
        }
        try (ImageInputStream input = ImageIO.createImageInputStream(path.toFile())) {
            if (input == null) {
                return null;
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                return null;
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (!validSize(width, height)) {
                    return null;
                }
                BufferedImage image = reader.read(0);
                return image == null ? null : new DecodedImage(List.of(toPixels(image)), new int[]{100}, width, height);
            } finally {
                reader.dispose();
            }
        }
    }

    private static DecodedImage decodeGif(Path path) throws IOException {
        try (ImageInputStream input = ImageIO.createImageInputStream(path.toFile())) {
            if (input == null) {
                return null;
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                return null;
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, false, false);
                int frameCount = Math.min(reader.getNumImages(true), MAX_GIF_FRAMES);
                if (frameCount < 1) {
                    return null;
                }
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                IIOMetadata streamMetadata = reader.getStreamMetadata();
                if (streamMetadata != null) {
                    try {
                        var streamRoot = streamMetadata.getAsTree("javax_imageio_gif_stream_1.0");
                        for (int i = 0; i < streamRoot.getChildNodes().getLength(); i++) {
                            var node = streamRoot.getChildNodes().item(i);
                            if ("LogicalScreenDescriptor".equals(node.getNodeName())) {
                                width = intAttribute(node, "logicalScreenWidth", width);
                                height = intAttribute(node, "logicalScreenHeight", height);
                                break;
                            }
                        }
                    } catch (RuntimeException ignored) {
                    }
                }
                if (!validSize(width, height)) {
                    return null;
                }
                long pixelsPerFrame = (long) width * height;
                frameCount = (int) Math.min(frameCount, Math.max(1L, MAX_GIF_DECODED_PIXELS / pixelsPerFrame));
                BufferedImage canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
                Graphics2D graphics = canvas.createGraphics();
                List<int[]> frames = new ArrayList<>(frameCount);
                List<Integer> delays = new ArrayList<>(frameCount);
                Rectangle previousBounds = null;
                String previousDisposal = "none";
                BufferedImage restoreSnapshot = null;

                for (int index = 0; index < frameCount; index++) {
                    if ("restoreToBackgroundColor".equals(previousDisposal) && previousBounds != null) {
                        graphics.setComposite(AlphaComposite.Clear);
                        graphics.fill(previousBounds);
                        graphics.setComposite(AlphaComposite.SrcOver);
                    } else if ("restoreToPrevious".equals(previousDisposal) && restoreSnapshot != null) {
                        graphics.setComposite(AlphaComposite.Src);
                        graphics.drawImage(restoreSnapshot, 0, 0, null);
                        graphics.setComposite(AlphaComposite.SrcOver);
                    }

                    BufferedImage rawFrame = reader.read(index);
                    IIOMetadata metadata = reader.getImageMetadata(index);
                    FrameMetadata frame = frameMetadata(metadata);
                    Rectangle bounds = new Rectangle(frame.left, frame.top, rawFrame.getWidth(), rawFrame.getHeight());
                    restoreSnapshot = "restoreToPrevious".equals(frame.disposal) ? copy(canvas) : null;
                    graphics.drawImage(rawFrame, frame.left, frame.top, null);
                    frames.add(toPixels(canvas));
                    delays.add(Math.max(20, Math.min(10_000, frame.delayMillis)));
                    previousBounds = bounds;
                    previousDisposal = frame.disposal;
                }
                graphics.dispose();
                return new DecodedImage(frames, delays.stream().mapToInt(Integer::intValue).toArray(), width, height);
            } finally {
                reader.dispose();
            }
        }
    }

    private static FrameMetadata frameMetadata(IIOMetadata metadata) {
        int left = 0;
        int top = 0;
        int delay = 100;
        String disposal = "none";
        try {
            var root = metadata.getAsTree("javax_imageio_gif_image_1.0");
            for (int i = 0; i < root.getChildNodes().getLength(); i++) {
                var node = root.getChildNodes().item(i);
                if ("ImageDescriptor".equals(node.getNodeName())) {
                    left = intAttribute(node, "imageLeftPosition", 0);
                    top = intAttribute(node, "imageTopPosition", 0);
                } else if ("GraphicControlExtension".equals(node.getNodeName())) {
                    delay = Math.max(1, intAttribute(node, "delayTime", 10)) * 10;
                    var attribute = node.getAttributes().getNamedItem("disposalMethod");
                    if (attribute != null) {
                        disposal = attribute.getNodeValue();
                    }
                }
            }
        } catch (RuntimeException ignored) {
        }
        return new FrameMetadata(left, top, delay, disposal);
    }

    private static int intAttribute(org.w3c.dom.Node node, String name, int fallback) {
        var attribute = node.getAttributes().getNamedItem(name);
        if (attribute == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(attribute.getNodeValue());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static BufferedImage copy(BufferedImage source) {
        BufferedImage copy = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = copy.createGraphics();
        graphics.drawImage(source, 0, 0, null);
        graphics.dispose();
        return copy;
    }

    private static boolean validSize(int width, int height) {
        return width > 0 && height > 0 && width <= MAX_DIMENSION && height <= MAX_DIMENSION;
    }

    private static int[] toPixels(BufferedImage image) {
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }

    private static void registerCosmetics(DecodedCosmetics decoded) {
        Minecraft client = Minecraft.getInstance();
        CAPES.values().forEach(AnimatedTexture::close);
        CAPES.clear();
        if (shield != null) {
            shield.close();
            shield = null;
        }
        decoded.capes.forEach((name, image) -> {
            String path = "custom/capes/" + safePath(name);
            CAPES.put(name, register(client, path, image));
        });
        if (decoded.shield != null) {
            shield = register(client, "custom/shields/default", decoded.shield);
        }
        LIBRARY_CAPES.forEach(AnimatedTexture::close);
        LIBRARY_CAPES.clear();
        for (int index = 0; index < decoded.libraryCapes.size(); index++) {
            LIBRARY_CAPES.add(register(client, "library/capes/" + index, decoded.libraryCapes.get(index)));
        }
        LIBRARY_SHIELDS.forEach(AnimatedTexture::close);
        LIBRARY_SHIELDS.clear();
        for (int index = 0; index < decoded.libraryShields.size(); index++) {
            LIBRARY_SHIELDS.add(register(client, "library/shields/" + index, decoded.libraryShields.get(index)));
        }
    }

    private static String safePath(String name) {
        String safe = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_");
        return safe.isBlank() ? "default" : safe;
    }

    private static AnimatedTexture register(Minecraft client, String path, DecodedImage image) {
        int[] firstFrame = image.frames.get(0);
        NativeImage nativeImage = new NativeImage(NativeImage.Format.RGBA, image.width, image.height, false);
        writePixels(nativeImage, firstFrame, image.width, image.height);
        Identifier id = Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, path);
        DynamicTexture texture = new DynamicTexture(() -> "Lon local cosmetic " + path, nativeImage);
        client.getTextureManager().register(id, texture);
        texture.upload();
        return new AnimatedTexture(id, texture, image.frames, image.delaysMillis);
    }

    private static void writePixels(NativeImage image, int[] pixels, int width, int height) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                image.setPixel(x, y, pixels[y * width + x]);
            }
        }
    }

    private record DecodedCosmetics(Map<String, DecodedImage> capes, DecodedImage shield,
                                    List<DecodedImage> libraryCapes, List<DecodedImage> libraryShields) {
    }

    private record FrameMetadata(int left, int top, int delayMillis, String disposal) {
    }

    private static final class DecodedImage {
        private final List<int[]> frames;
        private final int[] delaysMillis;
        private final int width;
        private final int height;

        private DecodedImage(List<int[]> frames, int[] delaysMillis, int width, int height) {
            this.frames = frames;
            this.delaysMillis = delaysMillis;
            this.width = width;
            this.height = height;
        }
    }

    private static final class AnimatedTexture {
        private final Identifier identifier;
        private final DynamicTexture texture;
        private final List<int[]> frames;
        private final int[] delaysMillis;
        private int currentFrame;
        private long nextFrameAt;

        private AnimatedTexture(Identifier identifier, DynamicTexture texture, List<int[]> frames, int[] delaysMillis) {
            this.identifier = identifier;
            this.texture = texture;
            this.frames = frames;
            this.delaysMillis = delaysMillis;
            this.nextFrameAt = System.currentTimeMillis() + delaysMillis[0];
        }

        private void advance(long now) {
            if (this.frames.size() < 2 || now < this.nextFrameAt) {
                return;
            }
            this.currentFrame = (this.currentFrame + 1) % this.frames.size();
            NativeImage pixels = this.texture.getPixels();
            writePixels(pixels, this.frames.get(this.currentFrame), pixels.getWidth(), pixels.getHeight());
            this.texture.upload();
            this.nextFrameAt = now + this.delaysMillis[this.currentFrame];
        }

        private void close() {
            this.texture.close();
        }
    }
}
