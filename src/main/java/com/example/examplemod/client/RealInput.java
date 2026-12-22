package com.example.examplemod.client;

import com.example.examplemod.mixin.KeyMappingAccessor;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Presses the player's real hotbar and use bindings, the same path a physical click takes. */
public final class RealInput {
    private RealInput() {
    }

    public static void hotbar(Minecraft client, int slot) {
        if (client == null || slot < 0 || slot >= client.options.keyHotbarSlots.length) {
            return;
        }
        press(client.options.keyHotbarSlots[slot]);
    }

    public static void use(Minecraft client) {
        if (client == null) {
            return;
        }
        press(client.options.keyUse);
    }

    public static void attack(Minecraft client) {
        if (client == null) {
            return;
        }
        press(client.options.keyAttack);
    }

    private static void press(KeyMapping mapping) {
        if (mapping == null || mapping.isUnbound()) {
            return;
        }
        KeyMapping.click(((KeyMappingAccessor) mapping).lonClient$boundKey());
    }
}
