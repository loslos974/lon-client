package com.example.examplemod.client;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Clicks and holds queued by combat modules, applied at the start of vanilla key handling. */
public final class ClickQueue {
    private static boolean attackClick;
    private static boolean useClick;
    private static boolean attackHold;
    private static boolean useHold;
    private static boolean forcedAttack;
    private static boolean forcedUse;

    private ClickQueue() {
    }

    public static void requestAttack() {
        attackClick = true;
    }

    public static void requestUse() {
        useClick = true;
    }

    public static void holdAttack(boolean held) {
        attackHold = held;
    }

    public static void holdUse(boolean held) {
        useHold = held;
    }

    public static void clear() {
        attackClick = false;
        useClick = false;
        attackHold = false;
        useHold = false;
    }

    public static void flush(Minecraft client) {
        if (client == null || client.options == null) {
            clear();
            return;
        }
        if (client.gui.screen() != null) {
            release(client);
            clear();
            return;
        }
        applyHold(client.options.keyAttack, attackHold, true);
        applyHold(client.options.keyUse, useHold, false);
        if (attackClick) {
            ModuleManager.MACE_SWAP.beforeQueuedAttack(client);
            RealInput.attack(client);
        }
        if (useClick) {
            RealInput.use(client);
        }
        attackClick = false;
        useClick = false;
    }

    private static void applyHold(KeyMapping mapping, boolean held, boolean attack) {
        if (mapping == null) {
            return;
        }
        boolean forced = attack ? forcedAttack : forcedUse;
        if (held) {
            mapping.setDown(true);
            forced = true;
        } else if (forced) {
            mapping.setDown(false);
            forced = false;
        }
        if (attack) {
            forcedAttack = forced;
        } else {
            forcedUse = forced;
        }
    }

    private static void release(Minecraft client) {
        if (forcedAttack && client.options.keyAttack != null) {
            client.options.keyAttack.setDown(false);
        }
        if (forcedUse && client.options.keyUse != null) {
            client.options.keyUse.setDown(false);
        }
        forcedAttack = false;
        forcedUse = false;
    }
}
