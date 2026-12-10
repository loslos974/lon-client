package com.example.examplemod.client;

import com.mojang.blaze3d.platform.NativeImage;
import org.lwjgl.glfw.GLFWNativeWin32;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;

/** Click-through window of the picture you see. Window capture and Medal's game hook both skip it. */
public final class CaptureOverlay {

    private static final int WS_EX_LAYERED = 0x00080000;
    private static final int WS_EX_TRANSPARENT = 0x00000020;
    private static final int WS_EX_NOACTIVATE = 0x08000000;
    private static final int WS_EX_TOOLWINDOW = 0x00000080;
    private static final int WS_POPUP = 0x80000000;
    private static final int ULW_ALPHA = 0x00000002;
    private static final int SW_HIDE = 0;
    private static final int WDA_EXCLUDEFROMCAPTURE = 0x00000011;

    private static MemorySegment hwnd = MemorySegment.NULL;
    private static MemorySegment memoryDc = MemorySegment.NULL;
    private static MemorySegment dib = MemorySegment.NULL;
    private static MemorySegment bits = MemorySegment.NULL;
    private static int imageWidth;
    private static int imageHeight;
    private static boolean excluded;
    private static User32 user32;
    private static Gdi32 gdi32;

    private CaptureOverlay() {
    }

    public static boolean ensure() {
        if (user32 == null && !bind()) {
            return false;
        }
        if (hwnd != null && !hwnd.equals(MemorySegment.NULL)) {
            return true;
        }
        long game = gameWindow();
        if (game == 0L) {
            return false;
        }
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment title = wide(arena, "Lon");
            MemorySegment klass = wide(arena, "Static");
            MemorySegment created = (MemorySegment) user32.createWindow.invoke(
                WS_EX_LAYERED | WS_EX_TRANSPARENT | WS_EX_NOACTIVATE | WS_EX_TOOLWINDOW,
                klass, title, WS_POPUP, 0, 0, 16, 16,
                MemorySegment.ofAddress(game), MemorySegment.NULL, MemorySegment.NULL, MemorySegment.NULL);
            if (created == null || created.equals(MemorySegment.NULL)) {
                return false;
            }
            hwnd = created;
            user32.setAffinity.invoke(hwnd, WDA_EXCLUDEFROMCAPTURE);
            excluded = true;
            return true;
        } catch (Throwable ignored) {
            hwnd = MemorySegment.NULL;
            return false;
        }
    }

    public static void hide() {
        if (user32 == null || hwnd == null || hwnd.equals(MemorySegment.NULL)) {
            return;
        }
        try {
            user32.showWindow.invoke(hwnd, SW_HIDE);
        } catch (Throwable ignored) {
        }
    }

    public static void show(NativeImage image) {
        int[] pixels;
        int width;
        int height;
        try {
            width = image.getWidth();
            height = image.getHeight();
            pixels = image.getPixelsABGR();
        } finally {
            image.close();
        }
        if (user32 == null || hwnd == null || hwnd.equals(MemorySegment.NULL) || width <= 0 || height <= 0) {
            return;
        }
        try {
            if (!prepareBitmap(width, height)) {
                return;
            }
            byte[] bgra = new byte[width * height * 4];
            for (int index = 0; index < pixels.length && index * 4 + 3 < bgra.length; index++) {
                int abgr = pixels[index];
                int offset = index * 4;
                bgra[offset] = (byte) ((abgr >> 16) & 0xFF);
                bgra[offset + 1] = (byte) ((abgr >> 8) & 0xFF);
                bgra[offset + 2] = (byte) (abgr & 0xFF);
                bgra[offset + 3] = (byte) 255;
            }
            bits.reinterpret(bgra.length).copyFrom(MemorySegment.ofArray(bgra));
            placeOverGame(width, height);
        } catch (Throwable ignored) {
            hide();
        }
    }

    private static void placeOverGame(int width, int height) throws Throwable {
        long game = gameWindow();
        if (game == 0L) {
            return;
        }
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment rect = arena.allocate(16);
            user32.getClientRect.invoke(MemorySegment.ofAddress(game), rect);
            MemorySegment point = arena.allocate(8);
            user32.clientToScreen.invoke(MemorySegment.ofAddress(game), point);
            int x = point.get(ValueLayout.JAVA_INT, 0);
            int y = point.get(ValueLayout.JAVA_INT, 4);
            MemorySegment dest = arena.allocate(8);
            dest.set(ValueLayout.JAVA_INT, 0, x);
            dest.set(ValueLayout.JAVA_INT, 4, y);
            MemorySegment size = arena.allocate(8);
            size.set(ValueLayout.JAVA_INT, 0, width);
            size.set(ValueLayout.JAVA_INT, 4, height);
            MemorySegment source = arena.allocate(8);
            MemorySegment blend = arena.allocate(4);
            blend.set(ValueLayout.JAVA_BYTE, 0, (byte) 0);
            blend.set(ValueLayout.JAVA_BYTE, 1, (byte) 0);
            blend.set(ValueLayout.JAVA_BYTE, 2, (byte) 255);
            blend.set(ValueLayout.JAVA_BYTE, 3, (byte) 1);
            user32.updateLayered.invoke(hwnd, MemorySegment.NULL, dest, size, memoryDc, source, 0, blend, ULW_ALPHA);
            if (!excluded) {
                user32.setAffinity.invoke(hwnd, WDA_EXCLUDEFROMCAPTURE);
                excluded = true;
            }
        }
    }

    private static boolean prepareBitmap(int width, int height) throws Throwable {
        if (dib != null && !dib.equals(MemorySegment.NULL) && width == imageWidth && height == imageHeight) {
            return bits != null && !bits.equals(MemorySegment.NULL);
        }
        releaseBitmap();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment screen = (MemorySegment) user32.getDc.invoke(MemorySegment.NULL);
            memoryDc = (MemorySegment) gdi32.createCompatibleDc.invoke(screen);
            user32.releaseDc.invoke(MemorySegment.NULL, screen);
            MemorySegment info = arena.allocate(40);
            info.set(ValueLayout.JAVA_INT, 0, 40);
            info.set(ValueLayout.JAVA_INT, 4, width);
            info.set(ValueLayout.JAVA_INT, 8, -height);
            info.set(ValueLayout.JAVA_SHORT, 12, (short) 1);
            info.set(ValueLayout.JAVA_SHORT, 14, (short) 32);
            MemorySegment bitsOut = arena.allocate(ValueLayout.ADDRESS);
            dib = (MemorySegment) gdi32.createDibSection.invoke(
                memoryDc, info, 0, bitsOut, MemorySegment.NULL, 0);
            bits = bitsOut.get(ValueLayout.ADDRESS, 0);
            if (dib == null || dib.equals(MemorySegment.NULL) || bits == null || bits.equals(MemorySegment.NULL)) {
                releaseBitmap();
                return false;
            }
            gdi32.selectObject.invoke(memoryDc, dib);
            imageWidth = width;
            imageHeight = height;
            return true;
        }
    }

    private static void releaseBitmap() {
        try {
            if (gdi32 != null && dib != null && !dib.equals(MemorySegment.NULL)) {
                gdi32.deleteObject.invoke(dib);
            }
            if (gdi32 != null && memoryDc != null && !memoryDc.equals(MemorySegment.NULL)) {
                gdi32.deleteDc.invoke(memoryDc);
            }
        } catch (Throwable ignored) {
        }
        dib = MemorySegment.NULL;
        memoryDc = MemorySegment.NULL;
        bits = MemorySegment.NULL;
        imageWidth = 0;
        imageHeight = 0;
    }

    private static long gameWindow() {
        var window = net.minecraft.client.Minecraft.getInstance().getWindow();
        if (window == null) {
            return 0L;
        }
        return GLFWNativeWin32.glfwGetWin32Window(window.handle());
    }

    private static MemorySegment wide(Arena arena, String text) {
        byte[] bytes = (text + "\0").getBytes(StandardCharsets.UTF_16LE);
        MemorySegment segment = arena.allocate(bytes.length);
        segment.copyFrom(MemorySegment.ofArray(bytes));
        return segment;
    }

    private static boolean bind() {
        try {
            Linker linker = Linker.nativeLinker();
            SymbolLookup user = SymbolLookup.libraryLookup("User32", Arena.global());
            SymbolLookup gdi = SymbolLookup.libraryLookup("Gdi32", Arena.global());
            user32 = new User32(
                linker.downcallHandle(user.find("CreateWindowExW").orElseThrow(), FunctionDescriptor.of(
                    ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS)),
                linker.downcallHandle(user.find("ShowWindow").orElseThrow(), FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT)),
                linker.downcallHandle(user.find("SetWindowDisplayAffinity").orElseThrow(), FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT)),
                linker.downcallHandle(user.find("UpdateLayeredWindow").orElseThrow(), FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS, ValueLayout.JAVA_INT)),
                linker.downcallHandle(user.find("GetDC").orElseThrow(), FunctionDescriptor.of(
                    ValueLayout.ADDRESS, ValueLayout.ADDRESS)),
                linker.downcallHandle(user.find("ReleaseDC").orElseThrow(), FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS)),
                linker.downcallHandle(user.find("GetClientRect").orElseThrow(), FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS)),
                linker.downcallHandle(user.find("ClientToScreen").orElseThrow(), FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS))
            );
            gdi32 = new Gdi32(
                linker.downcallHandle(gdi.find("CreateCompatibleDC").orElseThrow(), FunctionDescriptor.of(
                    ValueLayout.ADDRESS, ValueLayout.ADDRESS)),
                linker.downcallHandle(gdi.find("CreateDIBSection").orElseThrow(), FunctionDescriptor.of(
                    ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT)),
                linker.downcallHandle(gdi.find("SelectObject").orElseThrow(), FunctionDescriptor.of(
                    ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS)),
                linker.downcallHandle(gdi.find("DeleteObject").orElseThrow(), FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS)),
                linker.downcallHandle(gdi.find("DeleteDC").orElseThrow(), FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS))
            );
            return true;
        } catch (Throwable ignored) {
            user32 = null;
            gdi32 = null;
            return false;
        }
    }

    private record User32(java.lang.invoke.MethodHandle createWindow, java.lang.invoke.MethodHandle showWindow,
                          java.lang.invoke.MethodHandle setAffinity, java.lang.invoke.MethodHandle updateLayered,
                          java.lang.invoke.MethodHandle getDc, java.lang.invoke.MethodHandle releaseDc,
                          java.lang.invoke.MethodHandle getClientRect, java.lang.invoke.MethodHandle clientToScreen) {
    }

    private record Gdi32(java.lang.invoke.MethodHandle createCompatibleDc, java.lang.invoke.MethodHandle createDibSection,
                         java.lang.invoke.MethodHandle selectObject, java.lang.invoke.MethodHandle deleteObject,
                         java.lang.invoke.MethodHandle deleteDc) {
    }
}
