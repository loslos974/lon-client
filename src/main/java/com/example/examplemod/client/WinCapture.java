package com.example.examplemod.client;

import org.lwjgl.glfw.GLFWNativeWin32;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Sees whether Medal's capture hook is inside this game, and can keep a window out of capture. */
public final class WinCapture {

    private static final int WDA_NONE = 0;
    private static final int WDA_EXCLUDEFROMCAPTURE = 0x00000011;

    private static final Linker LINKER = Linker.nativeLinker();
    private static MethodSet methods;
    private static boolean unavailable;
    private static boolean excluded;
    private static java.lang.invoke.MethodHandle moduleHandle;

    private WinCapture() {
    }

    /** True when a Medal capture library is loaded in this process, so Medal can record the game. */
    public static boolean medalInjected() {
        if (hookLoaded("medal-hook64-v2.dll") || hookLoaded("medal-hook64.dll") || hookLoaded("medal-hook32.dll")) {
            return true;
        }
        MethodSet set = methods();
        if (set == null) {
            return false;
        }
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment process = (MemorySegment) set.currentProcess.invoke();
            int addressSize = (int) ValueLayout.ADDRESS.byteSize();
            int capacity = 512;
            MemorySegment modules = arena.allocate(ValueLayout.ADDRESS, capacity);
            MemorySegment needed = arena.allocate(ValueLayout.JAVA_INT);
            int ok = (int) set.enumModules.invoke(process, modules, capacity * addressSize, needed);
            if (ok == 0) {
                return false;
            }
            int count = Math.min(capacity, needed.get(ValueLayout.JAVA_INT, 0) / addressSize);
            MemorySegment name = arena.allocate(1024);
            for (int index = 0; index < count; index++) {
                MemorySegment module = modules.getAtIndex(ValueLayout.ADDRESS, index);
                int length = (int) set.moduleFileName.invoke(module, name, 512);
                if (length <= 0) {
                    continue;
                }
                String path = name.getString(0, StandardCharsets.UTF_16LE).toLowerCase(Locale.ROOT);
                if (path.contains("\\medal\\") || path.contains("/medal/")) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
            return false;
        }
        return false;
    }

    public static void setExcluded(long glfwWindow, boolean exclude) {
        if (exclude == excluded) {
            return;
        }
        MethodSet set = methods();
        if (set == null || glfwWindow == 0L) {
            return;
        }
        long hwnd = GLFWNativeWin32.glfwGetWin32Window(glfwWindow);
        if (hwnd == 0L) {
            return;
        }
        try {
            set.setAffinity.invoke(MemorySegment.ofAddress(hwnd), exclude ? WDA_EXCLUDEFROMCAPTURE : WDA_NONE);
            excluded = exclude;
        } catch (Throwable ignored) {
            excluded = false;
        }
    }

    private static boolean hookLoaded(String fileName) {
        try (Arena arena = Arena.ofConfined()) {
            // Building a native downcall handle is expensive, so it is created once and reused.
            java.lang.invoke.MethodHandle handle = moduleHandle;
            if (handle == null) {
                SymbolLookup kernel = SymbolLookup.libraryLookup("Kernel32", Arena.global());
                handle = LINKER.downcallHandle(kernel.find("GetModuleHandleW").orElseThrow(),
                    FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS));
                moduleHandle = handle;
            }
            MemorySegment name = wide(arena, fileName);
            MemorySegment module = (MemorySegment) handle.invoke(name);
            return module != null && !module.equals(MemorySegment.NULL);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static MemorySegment wide(Arena arena, String text) {
        byte[] bytes = (text + "\0").getBytes(StandardCharsets.UTF_16LE);
        MemorySegment segment = arena.allocate(bytes.length);
        segment.copyFrom(MemorySegment.ofArray(bytes));
        return segment;
    }

    private static MethodSet methods() {
        if (unavailable) {
            return null;
        }
        if (methods != null) {
            return methods;
        }
        try {
            SymbolLookup kernel = SymbolLookup.libraryLookup("Kernel32", Arena.global());
            SymbolLookup user32 = SymbolLookup.libraryLookup("User32", Arena.global());
            SymbolLookup psapi;
            try {
                psapi = SymbolLookup.libraryLookup("Psapi", Arena.global());
            } catch (IllegalArgumentException ignored) {
                psapi = kernel;
            }
            MemorySegment enumSymbol = psapi.find("EnumProcessModules")
                .or(() -> kernel.find("K32EnumProcessModules"))
                .orElseThrow();
            methods = new MethodSet(
                LINKER.downcallHandle(kernel.find("GetCurrentProcess").orElseThrow(),
                    FunctionDescriptor.of(ValueLayout.ADDRESS)),
                LINKER.downcallHandle(enumSymbol, FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS)),
                LINKER.downcallHandle(kernel.find("GetModuleFileNameW").orElseThrow(), FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT)),
                LINKER.downcallHandle(user32.find("SetWindowDisplayAffinity").orElseThrow(),
                    FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT))
            );
            return methods;
        } catch (Throwable ignored) {
            unavailable = true;
            return null;
        }
    }

    private record MethodSet(java.lang.invoke.MethodHandle currentProcess, java.lang.invoke.MethodHandle enumModules,
                             java.lang.invoke.MethodHandle moduleFileName, java.lang.invoke.MethodHandle setAffinity) {
    }
}
