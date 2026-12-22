package com.example.examplemod.client.module;

import com.example.examplemod.client.Notice;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * Optional bridge into Litematica when the jar is present in the run/mods folder.
 * Lon does not shade Litematica; it opens the real GUI through reflection.
 */
public final class LitematicaModule extends ToolModule {

    private static final String[] MAIN_MENU_CLASSES = {
        "fi.dy.masa.litematica.gui.GuiMainMenu",
        "fi.dy.masa.litematica.gui.GuiConfigs"
    };

    public LitematicaModule() {
        super("LITEMATICA", -1, Category.MISC);
    }

    @Override
    public String panelNote() {
        return available()
            ? "Opens Litematica's own menu. Schematics stay in Litematica."
            : "Drop litematica + malilib into run/mods, then reopen this.";
    }

    @Override
    public String openButtonLabel() {
        return available() ? "OPEN LITEMATICA" : "NOT INSTALLED";
    }

    public static boolean available() {
        return FabricLoader.getInstance().isModLoaded("litematica");
    }

    @Override
    public Screen createScreen(Screen parent) {
        Screen opened = openLitematica(parent);
        return opened == null ? parent : opened;
    }

    @Override
    public void openFromGui(Screen parent) {
        Screen opened = openLitematica(parent);
        if (opened == null) {
            Notice.show(available()
                ? "Could not open Litematica menu"
                : "Litematica is not installed in run/mods");
            return;
        }
        Minecraft.getInstance().gui.setScreen(opened);
    }

    @Override
    public void runKeyAction() {
        this.openFromGui(null);
    }

    private static Screen openLitematica(Screen parent) {
        if (!available()) {
            return null;
        }
        for (String className : MAIN_MENU_CLASSES) {
            Screen screen = tryConstruct(className);
            if (screen != null) {
                return screen;
            }
        }
        Screen fromModMenu = tryModMenuFactory(parent);
        if (fromModMenu != null) {
            return fromModMenu;
        }
        return tryMalilibOpenConfig();
    }

    private static Screen tryConstruct(String className) {
        try {
            Class<?> type = Class.forName(className);
            if (!Screen.class.isAssignableFrom(type)) {
                return null;
            }
            Constructor<?> empty = type.getDeclaredConstructor();
            empty.setAccessible(true);
            Object instance = empty.newInstance();
            return (Screen) instance;
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }

    private static Screen tryModMenuFactory(Screen parent) {
        String[] factories = {
            "fi.dy.masa.litematica.compat.modmenu.ModMenuImpl",
            "fi.dy.masa.litematica.gui.GuiConfigs"
        };
        for (String className : factories) {
            try {
                Class<?> type = Class.forName(className);
                for (Method method : type.getMethods()) {
                    if (method.getParameterCount() == 1
                        && Screen.class.isAssignableFrom(method.getParameterTypes()[0])
                        && Screen.class.isAssignableFrom(method.getReturnType())) {
                        Object owner = java.lang.reflect.Modifier.isStatic(method.getModifiers())
                            ? null
                            : type.getDeclaredConstructor().newInstance();
                        Object screen = method.invoke(owner, parent);
                        if (screen instanceof Screen opened) {
                            return opened;
                        }
                    }
                }
            } catch (ReflectiveOperationException ignored) {
            }
        }
        return null;
    }

    private static Screen tryMalilibOpenConfig() {
        try {
            Class<?> guiBase = Class.forName("fi.dy.masa.malilib.gui.GuiBase");
            Class<?> configs = Class.forName("fi.dy.masa.litematica.gui.GuiConfigs");
            Object screen = configs.getDeclaredConstructor().newInstance();
            Method open = guiBase.getMethod("openGui", Object.class);
            open.invoke(null, screen);
            Minecraft client = Minecraft.getInstance();
            return client.gui.screen();
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }
}
