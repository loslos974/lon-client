package com.example.examplemod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** UI sounds for the click GUI, loaded from assets/examplemod/sounds. */
final class GuiSounds {

    private static final SoundEvent OPEN =
        SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "ui_open"));
    private static final SoundEvent CLOSE =
        SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "ui_close"));
    private static final SoundEvent CLICK =
        SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "ui_click"));
    private static final SoundEvent ERROR =
        SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "ui_error"));
    private static final SoundEvent SUCCESS =
        SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "ui_success"));
    private static final SoundEvent POP =
        SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "ui_pop"));
    private static final SoundEvent SNAP =
        SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "ui_snap"));
    private static final SoundEvent DING =
        SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "ui_ding"));

    private static long lastClickNanos;
    private static SimpleSoundInstance openSound;
    private static SimpleSoundInstance closeSound;
    private static SimpleSoundInstance clickSound;
    private static SimpleSoundInstance errorSound;
    private static SimpleSoundInstance successSound;
    private static SimpleSoundInstance popSound;
    private static SimpleSoundInstance snapSound;
    private static SimpleSoundInstance dingSound;

    private GuiSounds() {
    }

    static boolean open() {
        if (!ClientPreferences.sound("open")) {
            return true;
        }
        stop(closeSound);
        closeSound = null;
        SimpleSoundInstance next = start(OPEN, 1.0F, 0.72F, openSound);
        if (next == null) {
            return false;
        }
        openSound = next;
        return true;
    }

    static void close() {
        if (!ClientPreferences.sound("close")) {
            return;
        }
        stop(openSound);
        openSound = null;
        closeSound = start(CLOSE, 0.98F, 0.8F, closeSound);
    }

    /** Drops a lingering open sting when the menu is replaced by another screen. */
    static void stopOpen() {
        stop(openSound);
        openSound = null;
    }

    static void click() {
        if (!ClientPreferences.sound("click")) {
            return;
        }
        long now = System.nanoTime();
        if (now - lastClickNanos < 40_000_000L) {
            return;
        }
        lastClickNanos = now;
        clickSound = start(CLICK, 0.94F, 1.0F, clickSound);
    }

    static void error() {
        if (ClientPreferences.sound("error")) {
            errorSound = start(ERROR, 1.0F, 0.78F, errorSound);
        }
    }

    static void success() {
        if (ClientPreferences.sound("success")) {
            successSound = start(SUCCESS, 1.0F, 0.84F, successSound);
        }
    }

    static void pop() {
        if (ClientPreferences.sound("pop")) {
            popSound = start(POP, 1.0F, 0.8F, popSound);
        }
    }

    static void snap() {
        if (ClientPreferences.sound("snap")) {
            snapSound = start(SNAP, 1.02F, 0.82F, snapSound);
        }
    }

    static void ding() {
        if (ClientPreferences.sound("ding")) {
            dingSound = start(DING, 1.0F, 0.88F, dingSound);
        }
    }

    private static SimpleSoundInstance start(SoundEvent sound, float pitch, float volume, SimpleSoundInstance previous) {
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getSoundManager() == null) {
            return null;
        }
        stop(previous);
        SimpleSoundInstance next = SimpleSoundInstance.forUI(sound, pitch, volume);
        client.getSoundManager().play(next);
        return next;
    }

    private static void stop(SimpleSoundInstance sound) {
        if (sound == null) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.getSoundManager() != null) {
            client.getSoundManager().stop(sound);
        }
    }
}
