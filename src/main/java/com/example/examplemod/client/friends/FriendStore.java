package com.example.examplemod.client.friends;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** config/friends/friends.json — name, optional nickname, addedAt. */
public final class FriendStore {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<Friend> FRIENDS = new ArrayList<>();
    private static boolean loaded;

    private FriendStore() {
    }

    public static synchronized List<Friend> friends() {
        load();
        return List.copyOf(FRIENDS);
    }

    public static synchronized boolean add(String name, String nickname) {
        load();
        String cleaned = name == null ? "" : name.trim();
        if (!PlayerNames.accept(cleaned) || PlayerNames.same(cleaned, selfName())) {
            return false;
        }
        FRIENDS.removeIf(friend -> PlayerNames.same(friend.name, cleaned));
        FRIENDS.add(new Friend(cleaned, cleanNickname(nickname, cleaned), System.currentTimeMillis() / 1000L));
        return save();
    }

    public static synchronized boolean remove(String name) {
        load();
        boolean removed = FRIENDS.removeIf(friend -> PlayerNames.same(friend.name, name));
        return removed && save();
    }

    public static synchronized boolean contains(String name) {
        load();
        for (Friend friend : FRIENDS) {
            if (PlayerNames.same(friend.name, name)) {
                return true;
            }
        }
        return false;
    }

    public static synchronized String nickname(String name) {
        load();
        for (Friend friend : FRIENDS) {
            if (PlayerNames.same(friend.name, name)) {
                return friend.nickname;
            }
        }
        return name;
    }

    public static synchronized Friend find(String name) {
        load();
        for (Friend friend : FRIENDS) {
            if (PlayerNames.same(friend.name, name)) {
                return friend;
            }
        }
        return null;
    }

    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        FRIENDS.clear();
        if (!Files.isRegularFile(file())) {
            save();
            return;
        }
        try {
            JsonObject json = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
            if (!json.has("friends") || !json.get("friends").isJsonArray()) {
                return;
            }
            for (JsonElement element : json.getAsJsonArray("friends")) {
                if (!element.isJsonObject()) {
                    continue;
                }
                JsonObject friend = element.getAsJsonObject();
                String stored = friend.has("name") ? friend.get("name").getAsString().trim() : "";
                if (!PlayerNames.accept(stored)) {
                    continue;
                }
                String nickname = friend.has("nickname") ? friend.get("nickname").getAsString() : stored;
                long addedAt = friend.has("addedAt") ? friend.get("addedAt").getAsLong() : 0L;
                FRIENDS.add(new Friend(stored, cleanNickname(nickname, stored), addedAt));
            }
        } catch (RuntimeException | IOException ignored) {
            FRIENDS.clear();
        }
    }

    private static boolean save() {
        JsonObject root = new JsonObject();
        JsonArray friends = new JsonArray();
        for (Friend friend : FRIENDS) {
            JsonObject json = new JsonObject();
            json.addProperty("name", friend.name);
            if (friend.nickname != null && !friend.nickname.isBlank() && !friend.nickname.equals(friend.name)) {
                json.addProperty("nickname", friend.nickname);
            }
            json.addProperty("addedAt", friend.addedAt);
            friends.add(json);
        }
        root.add("friends", friends);
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(root), StandardCharsets.UTF_8);
            return true;
        } catch (IOException ignored) {
            return false;
        }
    }

    private static String selfName() {
        return Friends.selfName();
    }

    private static String cleanNickname(String nickname, String fallback) {
        if (nickname == null) {
            return fallback;
        }
        String clean = nickname.replace('\n', ' ').replace('\r', ' ').trim();
        if (clean.isEmpty()) {
            return fallback;
        }
        return clean.length() <= 32 ? clean : clean.substring(0, 32);
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("friends").resolve("friends.json");
    }

    public record Friend(String name, String nickname, long addedAt) {
    }
}
