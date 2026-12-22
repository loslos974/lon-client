package com.example.examplemod.client;

import com.example.examplemod.client.module.Module;

/** Per-effect switches for click-GUI motion and UI sounds. */
public final class ClientPreferences {

    public static final String[] ANIMATIONS = {
        "Open and close", "Hover lift", "Category slide", "Tile cascade",
        "Page fade", "Scroll glide", "Toggle blend", "Header sheen", "Outline pulse"
    };
    public static final String[] ANIM_KEYS = {
        "open", "hover", "category", "cascade", "fade", "scroll", "blend", "sheen", "pulse"
    };
    public static final String[] SOUNDS = {
        "Open", "Close", "Click", "Pop", "Snap", "Success", "Ding", "Error"
    };
    public static final String[] SOUND_KEYS = {
        "open", "close", "click", "pop", "snap", "success", "ding", "error"
    };

    private static final java.util.Map<String, Integer> ANIM_INDEX = indexOf(ANIM_KEYS);
    private static final java.util.Map<String, Integer> SOUND_INDEX = indexOf(SOUND_KEYS);

    private static boolean animations = read("pref_animations", true);
    private static boolean sounds = read("pref_sounds", true);
    private static boolean friends = read("pref_friends", false);
    private static boolean lonTextures = read("pref_lon_textures", true);
    private static boolean lonLoading = read("pref_lon_loading", true);
    private static final boolean[] animation = new boolean[ANIM_KEYS.length];
    private static final boolean[] sound = new boolean[SOUND_KEYS.length];

    static {
        for (int index = 0; index < ANIM_KEYS.length; index++) {
            animation[index] = read("pref_anim_" + ANIM_KEYS[index], true);
        }
        for (int index = 0; index < SOUND_KEYS.length; index++) {
            sound[index] = read("pref_sound_" + SOUND_KEYS[index], true);
        }
    }

    private ClientPreferences() {
    }

    public static boolean animationsEnabled() {
        return animations;
    }

    public static boolean soundsEnabled() {
        return sounds;
    }

    /** Friends, LAN presence, and the hole punch stay stopped until this is on. */
    public static boolean friendsEnabled() {
        return friends;
    }

    public static boolean lonTexturesEnabled() {
        return lonTextures;
    }

    public static boolean lonLoadingEnabled() {
        return lonLoading;
    }

    public static boolean anim(String key) {
        if (!animations) {
            return false;
        }
        Integer index = ANIM_INDEX.get(key);
        return index == null || animation[index];
    }

    public static boolean sound(String key) {
        if (!sounds) {
            return false;
        }
        Integer index = SOUND_INDEX.get(key);
        return index == null || sound[index];
    }

    private static java.util.Map<String, Integer> indexOf(String[] keys) {
        java.util.HashMap<String, Integer> map = new java.util.HashMap<>();
        for (int index = 0; index < keys.length; index++) {
            map.put(keys[index], index);
        }
        return map;
    }

    public static boolean animationFlag(int index) {
        return animation[index];
    }

    public static boolean soundFlag(int index) {
        return sound[index];
    }

    public static void toggleAnimations() {
        animations = !animations;
        Module.saveSetting("pref_animations", Boolean.toString(animations));
    }

    public static void toggleSounds() {
        sounds = !sounds;
        Module.saveSetting("pref_sounds", Boolean.toString(sounds));
    }

    public static void toggleFriends() {
        friends = !friends;
        Module.saveSetting("pref_friends", Boolean.toString(friends));
        com.example.examplemod.client.friends.Friends.apply();
    }

    public static void toggleLonTextures() {
        lonTextures = !lonTextures;
        Module.saveSetting("pref_lon_textures", Boolean.toString(lonTextures));
        DefaultTexturePacks.setTextures(lonTextures);
    }

    public static void toggleLonLoading() {
        lonLoading = !lonLoading;
        Module.saveSetting("pref_lon_loading", Boolean.toString(lonLoading));
        DefaultTexturePacks.setLoading(lonLoading);
    }

    public static void toggleAnimation(int index) {
        animation[index] = !animation[index];
        Module.saveSetting("pref_anim_" + ANIM_KEYS[index], Boolean.toString(animation[index]));
    }

    public static void toggleSound(int index) {
        sound[index] = !sound[index];
        Module.saveSetting("pref_sound_" + SOUND_KEYS[index], Boolean.toString(sound[index]));
    }

    public static void reload() {
        animations = read("pref_animations", true);
        sounds = read("pref_sounds", true);
        friends = read("pref_friends", false);
        lonTextures = read("pref_lon_textures", true);
        lonLoading = read("pref_lon_loading", true);
        com.example.examplemod.client.friends.Friends.apply();
        for (int index = 0; index < ANIM_KEYS.length; index++) {
            animation[index] = read("pref_anim_" + ANIM_KEYS[index], true);
        }
        for (int index = 0; index < SOUND_KEYS.length; index++) {
            sound[index] = read("pref_sound_" + SOUND_KEYS[index], true);
        }
    }

    private static boolean read(String key, boolean fallback) {
        String value = Module.getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }
}
