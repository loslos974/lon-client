package com.example.examplemod.client;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.Minecraft;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;

/** The walking Tung cursor, swapped for the swinging one while a mouse button is held. */
public final class TungCursors {
    private static final int NORMAL = 0;
    private static final int CLICK = 1;
    private static final int TEXT = 2;
    private static long normalCursor;
    private static long clickCursor;
    private static long textCursor;
    private static boolean loaded;
    private static boolean failed;
    private static CursorType lastRequested = CursorType.DEFAULT;
    private static int showing = NORMAL;
    private static boolean hovering;

    private TungCursors() {
    }

    /** Replaces the arrow. Text and resize cursors stay as Minecraft set them until a click. */
    public static boolean replace(CursorType requested, Window window) {
        lastRequested = requested;
        int mode = modeFor(window.handle(), requested);
        if (mode < 0) {
            showing = NORMAL;
            return false;
        }
        apply(window.handle(), mode);
        return true;
    }

    public static void setHovering(boolean hovering) {
        TungCursors.hovering = hovering;
    }

    public static void tick(Minecraft client) {
        if (client == null || client.getWindow() == null) {
            return;
        }
        long handle = client.getWindow().handle();
        if (GLFW.glfwGetInputMode(handle, GLFW.GLFW_CURSOR) == GLFW.GLFW_CURSOR_DISABLED) {
            return;
        }
        int mode = modeFor(handle, lastRequested);
        if (mode < 0) {
            if (showing != NORMAL) {
                lastRequested.select(client.getWindow());
                showing = NORMAL;
            }
            return;
        }
        if (mode == showing) {
            return;
        }
        apply(handle, mode);
    }

    private static int modeFor(long window, CursorType requested) {
        boolean clicking = clicking(window);
        if (requested == CursorTypes.IBEAM && !clicking) {
            return TEXT;
        }
        boolean arrow = requested == CursorTypes.ARROW || requested == CursorType.DEFAULT
            || requested == CursorTypes.POINTING_HAND || requested == CursorTypes.IBEAM;
        boolean swing = clicking || hovering || requested == CursorTypes.POINTING_HAND;
        if (!arrow && !swing) {
            return -1;
        }
        return swing ? CLICK : NORMAL;
    }

    private static void apply(long window, int mode) {
        long cursor = cursor(mode);
        if (cursor == 0L) {
            return;
        }
        GLFW.glfwSetCursor(window, cursor);
        showing = mode;
    }

    private static long cursor(int mode) {
        if (!loaded && !failed) {
            load();
        }
        long cursor = switch (mode) {
            case CLICK -> clickCursor;
            case TEXT -> textCursor != 0L ? textCursor : normalCursor;
            default -> normalCursor;
        };
        return cursor != 0L ? cursor : normalCursor;
    }

    private static void load() {
        loaded = true;
        normalCursor = create("/assets/examplemod/textures/gui/cursor_normal.png", false, false, 72);
        clickCursor = create("/assets/examplemod/textures/gui/cursor_click.png", false, false, 72);
        textCursor = create("/assets/examplemod/textures/gui/cursor_text.png", true, true, 42);
        if (normalCursor == 0L) {
            failed = true;
        }
    }

    private static long create(String resource, boolean knockOutBlack, boolean centerHotspot, int maxHeight) {
        try (InputStream input = TungCursors.class.getResourceAsStream(resource)) {
            if (input == null) {
                return 0L;
            }
            BufferedImage image = ImageIO.read(input);
            if (image == null) {
                return 0L;
            }
            if (knockOutBlack) {
                image = knockOutBlack(image);
            }
            image = fillHoles(image);
            image = scaleDown(image, maxHeight);
            int width = image.getWidth();
            int height = image.getHeight();
            ByteBuffer pixels = BufferUtils.createByteBuffer(width * height * 4);
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int argb = image.getRGB(x, y);
                    pixels.put((byte) ((argb >> 16) & 0xFF));
                    pixels.put((byte) ((argb >> 8) & 0xFF));
                    pixels.put((byte) (argb & 0xFF));
                    pixels.put((byte) ((argb >> 24) & 0xFF));
                }
            }
            pixels.flip();
            try (GLFWImage glfwImage = GLFWImage.malloc()) {
                glfwImage.set(width, height, pixels);
                int hotspotX = width / 2;
                int hotspotY = centerHotspot ? height / 2 : Math.min(4, height - 1);
                return GLFW.glfwCreateCursor(glfwImage, hotspotX, hotspotY);
            }
        } catch (Exception ignored) {
            return 0L;
        }
    }

    /** Turns the solid black backdrop into transparency, leaving the outlined character. */
    private static BufferedImage knockOutBlack(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        image.getGraphics().drawImage(source, 0, 0, null);
        boolean[] outside = new boolean[width * height];
        int[] queue = new int[width * height];
        int head = 0;
        int tail = 0;
        for (int x = 0; x < width; x++) {
            tail = markBlack(image, outside, queue, tail, x, 0);
            tail = markBlack(image, outside, queue, tail, x, height - 1);
        }
        for (int y = 0; y < height; y++) {
            tail = markBlack(image, outside, queue, tail, 0, y);
            tail = markBlack(image, outside, queue, tail, width - 1, y);
        }
        while (head < tail) {
            int index = queue[head++];
            int x = index % width;
            int y = index / width;
            tail = markBlack(image, outside, queue, tail, x + 1, y);
            tail = markBlack(image, outside, queue, tail, x - 1, y);
            tail = markBlack(image, outside, queue, tail, x, y + 1);
            tail = markBlack(image, outside, queue, tail, x, y - 1);
        }
        for (int i = 0; i < outside.length; i++) {
            if (outside[i]) {
                image.setRGB(i % width, i / width, 0);
            }
        }
        return image;
    }

    private static int markBlack(BufferedImage image, boolean[] outside, int[] queue, int tail, int x, int y) {
        int width = image.getWidth();
        int height = image.getHeight();
        if (x < 0 || y < 0 || x >= width || y >= height) {
            return tail;
        }
        int index = y * width + x;
        if (outside[index]) {
            return tail;
        }
        int argb = image.getRGB(x, y);
        int red = (argb >> 16) & 0xFF;
        int green = (argb >> 8) & 0xFF;
        int blue = argb & 0xFF;
        if (red > 28 || green > 28 || blue > 28) {
            return tail;
        }
        outside[index] = true;
        queue[tail] = index;
        return tail + 1;
    }

    private static BufferedImage scaleDown(BufferedImage source, int maxHeight) {
        if (source.getHeight() <= maxHeight) {
            return source;
        }
        int width = Math.max(1, source.getWidth() * maxHeight / source.getHeight());
        BufferedImage scaled = new BufferedImage(width, maxHeight, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < maxHeight; y++) {
            int sy = Math.min(source.getHeight() - 1, y * source.getHeight() / maxHeight);
            for (int x = 0; x < width; x++) {
                int sx = Math.min(source.getWidth() - 1, x * source.getWidth() / width);
                scaled.setRGB(x, y, source.getRGB(sx, sy));
            }
        }
        return scaled;
    }

    /** Fills transparent pixels trapped inside the character so the body is solid. */
    private static BufferedImage fillHoles(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        image.getGraphics().drawImage(source, 0, 0, null);
        boolean[] outside = new boolean[width * height];
        int[] queue = new int[width * height];
        int head = 0;
        int tail = 0;
        for (int x = 0; x < width; x++) {
            tail = markOutside(image, outside, queue, tail, x, 0);
            tail = markOutside(image, outside, queue, tail, x, height - 1);
        }
        for (int y = 0; y < height; y++) {
            tail = markOutside(image, outside, queue, tail, 0, y);
            tail = markOutside(image, outside, queue, tail, width - 1, y);
        }
        while (head < tail) {
            int index = queue[head++];
            int x = index % width;
            int y = index / width;
            tail = markOutside(image, outside, queue, tail, x + 1, y);
            tail = markOutside(image, outside, queue, tail, x - 1, y);
            tail = markOutside(image, outside, queue, tail, x, y + 1);
            tail = markOutside(image, outside, queue, tail, x, y - 1);
        }
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (((image.getRGB(x, y) >>> 24) & 0xFF) > 20 || outside[y * width + x]) {
                    continue;
                }
                image.setRGB(x, y, 0xFFB8F4FF);
            }
        }
        return image;
    }

    private static int markOutside(BufferedImage image, boolean[] outside, int[] queue, int tail, int x, int y) {
        int width = image.getWidth();
        int height = image.getHeight();
        if (x < 0 || y < 0 || x >= width || y >= height) {
            return tail;
        }
        int index = y * width + x;
        if (outside[index] || ((image.getRGB(x, y) >>> 24) & 0xFF) > 20) {
            return tail;
        }
        outside[index] = true;
        queue[tail] = index;
        return tail + 1;
    }

    private static boolean clicking(long window) {
        return GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS
            || GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
    }
}
