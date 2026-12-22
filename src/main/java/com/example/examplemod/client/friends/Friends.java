package com.example.examplemod.client.friends;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Player-name friends. Chat is direct UDP after one card swap. */
public final class Friends {

    private static final long HERE_MS = 8_000L;
    private static final Map<String, Long> HERE = new ConcurrentHashMap<>();
    private static volatile boolean started;

    private Friends() {
    }

    public static void apply() {
        if (com.example.examplemod.client.ClientPreferences.friendsEnabled()) {
            start();
        } else {
            stop();
        }
    }

    public static void start() {
        if (!com.example.examplemod.client.ClientPreferences.friendsEnabled() || started) {
            return;
        }
        started = true;
        selfName();
        FriendStore.friends();
        LanPresence.start();
        TcpRelay.start();
        P2PConnectionManager.start();
    }

    public static void stop() {
        if (!started) {
            return;
        }
        started = false;
        LanPresence.stop();
        TcpRelay.stop();
        P2PConnectionManager.stop();
        HERE.clear();
    }

    public static boolean enabled() {
        return com.example.examplemod.client.ClientPreferences.friendsEnabled() && started;
    }

    public static void tick(Minecraft client) {
        if (!enabled() || client.player == null || client.level == null || client.getConnection() == null) {
            return;
        }
        int ticks = client.player.tickCount;
        // Presence is kept for HERE_MS (8s), so scanning the tab list twice a second is plenty.
        if (ticks % 10 != 0) {
            return;
        }
        String self = selfName();
        long now = System.currentTimeMillis();
        for (PlayerInfo info : client.getConnection().getOnlinePlayers()) {
            String name = info.getProfile().name();
            if (PlayerNames.accept(name) && FriendStore.contains(name) && !PlayerNames.same(name, self)) {
                HERE.put(PlayerNames.key(name), now);
            }
        }
        if (ticks % 40 == 0) {
            LanPresence.hello();
        }
    }

    public static String selfName() {
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.player != null && client.player.getGameProfile() != null) {
            return client.player.getGameProfile().name();
        }
        if (client != null && client.getUser() != null && client.getUser().getName() != null) {
            return client.getUser().getName();
        }
        return "";
    }

    public static boolean here(String name) {
        Long seen = HERE.get(PlayerNames.key(name));
        return seen != null && System.currentTimeMillis() - seen < HERE_MS;
    }

    public static boolean sendMessage(String name, String text) {
        return P2PConnectionManager.sendMessage(name, text);
    }

    public static boolean direct(String name) {
        return P2PConnectionManager.direct(name) || LanPresence.fresh(name);
    }

    public static String link(String name) {
        if (P2PConnectionManager.direct(name) || LanPresence.fresh(name)) {
            return "direct";
        }
        return P2PConnectionManager.mode(name);
    }

    public static boolean handleCommand(String message) {
        if (!enabled() || message == null) {
            return false;
        }
        String trimmed = message.trim();
        if (trimmed.equalsIgnoreCase(".p2p status")) {
            say(P2PConnectionManager.status());
            return true;
        }
        if (trimmed.equalsIgnoreCase(".p2p share")) {
            P2PConnectionManager.shareToClipboard();
            return true;
        }
        if (trimmed.regionMatches(true, 0, ".p2p connect ", 0, 13)) {
            String rest = trimmed.substring(13).trim();
            if (rest.startsWith("{")) {
                P2PConnectionManager.connectCard(rest);
                return true;
            }
            String[] parts = rest.split("\\s+");
            if (parts.length == 3) {
                try {
                    P2PConnectionManager.connect(parts[0], parts[1], Integer.parseInt(parts[2]));
                } catch (NumberFormatException ignored) {
                    say("Use .p2p connect Steve ip port");
                }
            } else {
                say("Use .p2p connect <card> or .p2p connect Steve ip port");
            }
            return true;
        }
        if (trimmed.regionMatches(true, 0, ".p2p ping ", 0, 11)) {
            String name = trimmed.substring(11).trim();
            P2PConnectionManager.ping(name);
            return true;
        }
        if (trimmed.regionMatches(true, 0, ".friend request ", 0, 16)) {
            LanPresence.request(trimmed.substring(16).trim());
            TcpRelay.forward(TcpRelay.presence("request", trimmed.substring(16).trim()));
            say("Request sent on the LAN path.");
            return true;
        }
        if (trimmed.regionMatches(true, 0, ".friend accept ", 0, 15)) {
            String name = trimmed.substring(15).trim();
            FriendStore.add(name, name);
            LanPresence.accept(name);
            TcpRelay.forward(TcpRelay.presence("accept", name));
            say("Accepted " + name);
            return true;
        }
        if (trimmed.regionMatches(true, 0, ".friend deny ", 0, 13)) {
            String name = trimmed.substring(13).trim();
            LanPresence.deny(name);
            TcpRelay.forward(TcpRelay.presence("deny", name));
            say("Denied " + name);
            return true;
        }
        if (trimmed.regionMatches(true, 0, ".friend msg ", 0, 12)) {
            String rest = trimmed.substring(12).trim();
            int space = rest.indexOf(' ');
            if (space <= 0) {
                say("Use .friend msg <name> <text>");
                return true;
            }
            String name = rest.substring(0, space);
            String text = rest.substring(space + 1).trim();
            boolean sent = sendMessage(name, text);
            say(sent ? "Sent to " + name : "Queued for " + name + " until the hole opens.");
            return true;
        }
        return false;
    }

    public static void say(String text) {
        Minecraft client = Minecraft.getInstance();
        if (client == null) {
            return;
        }
        client.execute(() -> {
            if (client.gui != null && client.gui.hud != null) {
                client.gui.hud.getChat().addClientSystemMessage(Component.literal(text));
            }
        });
    }
}
