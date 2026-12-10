package com.example.examplemod.client.friends;

import java.util.Locale;

/** Minecraft player names, including offline-mode names. A DEV- id is not a name. */
public final class PlayerNames {

    private PlayerNames() {
    }

    public static boolean accept(String name) {
        if (name == null) {
            return false;
        }
        String trimmed = name.trim();
        if (trimmed.length() < 1 || trimmed.length() > 16) {
            return false;
        }
        if (trimmed.regionMatches(true, 0, "DEV-", 0, 4)) {
            return false;
        }
        for (int index = 0; index < trimmed.length(); index++) {
            char character = trimmed.charAt(index);
            boolean ok = (character >= 'a' && character <= 'z')
                || (character >= 'A' && character <= 'Z')
                || (character >= '0' && character <= '9')
                || character == '_';
            if (!ok) {
                return false;
            }
        }
        return true;
    }

    public static String key(String name) {
        return name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean same(String left, String right) {
        return key(left).equals(key(right));
    }
}
