package com.example.examplemod.client.macro;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Remembers recent chat and game messages so a macro can wait for one. */
public final class MacroChat {
    private static final List<Integer> IDS = new ArrayList<>();
    private static final List<String> LINES = new ArrayList<>();
    private static int nextId;
    private static boolean registered;

    private MacroChat() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, type, time) -> push(message));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) {
                push(message);
            }
        });
    }

    public static int cursor() {
        return nextId;
    }

    public static boolean seenSince(int cursor, String needle) {
        String expected = needle == null ? "" : needle.toLowerCase(Locale.ROOT);
        for (int index = 0; index < LINES.size(); index++) {
            if (IDS.get(index) < cursor) {
                continue;
            }
            if (expected.isEmpty() || LINES.get(index).toLowerCase(Locale.ROOT).contains(expected)) {
                return true;
            }
        }
        return false;
    }

    private static void push(Component message) {
        if (message == null) {
            return;
        }
        IDS.add(nextId++);
        LINES.add(message.getString());
        if (LINES.size() > 40) {
            IDS.remove(0);
            LINES.remove(0);
        }
    }
}
