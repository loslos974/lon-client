package com.example.examplemod.client.friends;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * One UDP socket. STUN learns its public address. Peers punch that address, then chat stays on this socket.
 * A packet counts only when its source IP is the IP on the card. A different source port replaces the STUN port.
 */
public final class P2PConnectionManager {

    private static final long HEARTBEAT_MS = 15_000L;
    private static final int QUEUE_LIMIT = 20;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Map<String, Session> SESSIONS = new ConcurrentHashMap<>();
    private static final java.util.Set<String> PUNCHING = ConcurrentHashMap.newKeySet();
    private static DatagramSocket socket;
    private static volatile boolean started;
    private static volatile String mode = "idle";

    private P2PConnectionManager() {
    }

    public static void stop() {
        started = false;
        DatagramSocket current = socket;
        socket = null;
        if (current != null && !current.isClosed()) {
            current.close();
        }
    }

    public static void start() {
        if (started) {
            return;
        }
        started = true;
        loadPeers();
        Thread listen = new Thread(P2PConnectionManager::listen, "p2p-udp");
        listen.setDaemon(true);
        listen.start();
        Thread heartbeats = new Thread(P2PConnectionManager::heartbeats, "p2p-heartbeat");
        heartbeats.setDaemon(true);
        heartbeats.start();
        Thread stun = new Thread(() -> {
            for (int wait = 0; wait < 50 && socket == null; wait++) {
                try {
                    Thread.sleep(50L);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
            DatagramSocket bound = socket;
            if (bound != null) {
                StunDiscovery.discover(bound);
                for (Session session : SESSIONS.values()) {
                    if (session.cardIp != null && session.cardPort > 0) {
                        punch(session);
                    }
                }
            }
        }, "p2p-stun");
        stun.setDaemon(true);
        stun.start();
    }

    public static void connect(String name, String ip, int port) {
        if (!PlayerNames.accept(name) || ip == null || ip.isBlank() || port <= 0 || port > 65535) {
            Friends.say("That endpoint is not usable.");
            return;
        }
        if (ip.regionMatches(true, 0, "DEV-", 0, 4) || name.regionMatches(true, 0, "DEV-", 0, 4)) {
            Friends.say("A DEV- id is not a player name.");
            return;
        }
        Session session = session(name);
        session.cardIp = ip;
        session.cardPort = port;
        session.livePort = port;
        session.direct = false;
        savePeer(name, ip, session.livePort);
        punch(session);
        mode = "punching";
        Friends.say("Punching " + name + " at " + ip + ":" + port);
    }

    public static void connectCard(String card) {
        try {
            JsonObject json = JsonParser.parseString(card).getAsJsonObject();
            if (!json.has("name") || !json.has("ip") || !json.has("port")) {
                Friends.say("Card needs name, ip, and port.");
                return;
            }
            String name = json.get("name").getAsString().trim();
            if (json.has("deviceId")) {
                String deviceId = json.get("deviceId").getAsString().trim();
                if (deviceId.regionMatches(true, 0, "DEV-", 0, 4) || !PlayerNames.same(deviceId, name)) {
                    Friends.say("deviceId must be the player name. DEV- ids are rejected.");
                    return;
                }
            }
            connect(name, json.get("ip").getAsString().trim(), json.get("port").getAsInt());
        } catch (RuntimeException ignored) {
            Friends.say("Could not read that card.");
        }
    }

    public static boolean sendMessage(String name, String text) {
        if (!FriendStore.contains(name) || text == null || text.isBlank()) {
            return false;
        }
        Session session = SESSIONS.get(PlayerNames.key(name));
        if (session != null && session.direct && session.cardIp != null) {
            send(new InetSocketAddress(session.cardIp, session.livePort), body("msg", name, text.trim()).getBytes(StandardCharsets.UTF_8));
            mode = "direct";
            return true;
        }
        if (LanPresence.fresh(name)) {
            LanPresence.message(name, text.trim(), LanPresence.address(name));
            mode = "direct";
            return true;
        }
        Session queued = session(name);
        while (queued.queue.size() >= QUEUE_LIMIT) {
            queued.queue.poll();
        }
        queued.queue.add(text.trim());
        mode = "queued";
        if (queued.cardIp != null) {
            punch(queued);
        }
        return false;
    }

    public static void ping(String name) {
        if (LanPresence.fresh(name)) {
            LanPresence.ping(name);
            Friends.say("LAN ping sent to " + name);
            return;
        }
        Session session = SESSIONS.get(PlayerNames.key(name));
        if (session != null && session.direct && session.cardIp != null) {
            send(new InetSocketAddress(session.cardIp, session.livePort), body("ping", name, "").getBytes(StandardCharsets.UTF_8));
            Friends.say("Direct ping sent to " + name);
            return;
        }
        Friends.say(name + " has no direct or LAN path.");
    }

    public static boolean direct(String name) {
        Session session = SESSIONS.get(PlayerNames.key(name));
        return session != null && session.direct;
    }

    public static String mode(String name) {
        if (direct(name) || LanPresence.fresh(name)) {
            return "direct";
        }
        Session session = SESSIONS.get(PlayerNames.key(name));
        if (session != null && session.punching) {
            return "punching";
        }
        if (session != null && !session.queue.isEmpty()) {
            return "queued";
        }
        return "idle";
    }

    public static String status() {
        StunDiscovery.Endpoint endpoint = StunDiscovery.cached();
        StringBuilder report = new StringBuilder("P2P ");
        if (endpoint == null) {
            report.append("STUN pending");
        } else {
            report.append(endpoint.ip()).append(':').append(endpoint.port());
        }
        report.append(" mode=").append(mode);
        if (SESSIONS.isEmpty()) {
            report.append(" no punches");
            return report.toString();
        }
        for (Session session : SESSIONS.values()) {
            String state = session.direct ? "direct" : (session.punching ? "punching" : "queued / fallback");
            report.append(" | ").append(session.name).append('=').append(state);
            if (!session.queue.isEmpty()) {
                report.append(" queue=").append(session.queue.size());
            }
        }
        return report.toString();
    }

    public static String share() {
        StunDiscovery.Endpoint endpoint = StunDiscovery.cached();
        if (endpoint == null) {
            return "";
        }
        String name = Friends.selfName();
        return "{\"name\":\"" + name + "\",\"deviceId\":\"" + name + "\",\"ip\":\"" + endpoint.ip()
            + "\",\"port\":" + endpoint.port() + "}";
    }

    public static void shareToClipboard() {
        String card = share();
        if (card.isEmpty()) {
            Friends.say("STUN has not reported a public endpoint yet.");
            return;
        }
        try {
            Path file = FabricLoader.getInstance().getConfigDir().resolve("friends").resolve("p2p-card.txt");
            Files.createDirectories(file.getParent());
            Files.writeString(file, card, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            Friends.say("Could not write p2p-card.txt");
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.getWindow() != null) {
            GLFW.glfwSetClipboardString(client.getWindow().handle(), card);
        }
        StunDiscovery.Endpoint endpoint = StunDiscovery.cached();
        if (endpoint != null) {
            LanPresence.announce(endpoint.ip(), endpoint.port());
        }
        Friends.say("Card copied. " + card);
    }

    private static void punch(Session session) {
        String flight = session.name + "@" + session.cardIp + ":" + session.cardPort;
        if (session.cardIp == null || !PUNCHING.add(flight)) {
            return;
        }
        session.punching = true;
        mode = "punching";
        Thread thread = new Thread(() -> {
            byte[] packet = body("punch", session.name, "").getBytes(StandardCharsets.UTF_8);
            try {
                long end = System.currentTimeMillis() + 8_000L;
                while (System.currentTimeMillis() < end && !session.direct) {
                    send(new InetSocketAddress(session.cardIp, session.cardPort), packet);
                    Thread.sleep(100L);
                }
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            } finally {
                session.punching = false;
                PUNCHING.remove(flight);
                if (!session.direct) {
                    mode = session.queue.isEmpty() ? "punching" : "queued";
                }
            }
        }, "p2p-punch-" + session.name);
        thread.setDaemon(true);
        thread.start();
    }

    private static void listen() {
        try (DatagramSocket opened = new DatagramSocket()) {
            opened.setReuseAddress(true);
            opened.setBroadcast(true);
            socket = opened;
            byte[] buffer = new byte[1024];
            while (!opened.isClosed()) {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                opened.receive(packet);
                int length = packet.getLength();
                byte[] copy = new byte[length];
                System.arraycopy(packet.getData(), packet.getOffset(), copy, 0, length);
                if (StunDiscovery.accept(copy, length)) {
                    continue;
                }
                if (length == 0) {
                    continue;
                }
                String body = new String(copy, StandardCharsets.UTF_8);
                String sourceIp = packet.getAddress().getHostAddress();
                int sourcePort = packet.getPort();
                if (body.contains("\"ip\"") && body.contains("\"name\"")) {
                    connectCard(body);
                    continue;
                }
                DevicePacket decoded = decode(body);
                if (decoded == null) {
                    continue;
                }
                Session session = SESSIONS.get(PlayerNames.key(decoded.name));
                if (session == null || session.cardIp == null || !session.cardIp.equals(sourceIp)) {
                    continue;
                }
                if (sourcePort != session.livePort) {
                    session.livePort = sourcePort;
                    savePeer(session.name, session.cardIp, sourcePort);
                }
                session.direct = true;
                session.punching = false;
                mode = "direct";
                flush(session);
                if ("msg".equals(decoded.op) && PlayerNames.same(decoded.to, Friends.selfName())) {
                    Friends.say(FriendStore.nickname(decoded.name) + ": " + decoded.text);
                } else if ("ping".equals(decoded.op)) {
                    Friends.say("Direct ping from " + decoded.name);
                }
            }
        } catch (Exception ignored) {
            DatagramSocket current = socket;
            if (current != null && current.isClosed()) {
                socket = null;
            }
        }
    }

    private static void heartbeats() {
        while (started) {
            try {
                Thread.sleep(HEARTBEAT_MS);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
                return;
            }
            for (Session session : SESSIONS.values()) {
                if (!session.direct || session.cardIp == null) {
                    continue;
                }
                send(new InetSocketAddress(session.cardIp, session.livePort), new byte[0]);
            }
        }
    }

    private static void flush(Session session) {
        String text;
        while ((text = session.queue.poll()) != null) {
            send(new InetSocketAddress(session.cardIp, session.livePort), body("msg", session.name, text).getBytes(StandardCharsets.UTF_8));
        }
    }

    private static void send(InetSocketAddress address, byte[] packet) {
        DatagramSocket current = socket;
        if (current == null || address == null || packet == null) {
            return;
        }
        try {
            current.send(new DatagramPacket(packet, packet.length, address.getAddress(), address.getPort()));
        } catch (Exception ignored) {
            // The next punch or heartbeat tries again.
        }
    }

    private static void savePeer(String name, String ip, int port) {
        SESSIONS.computeIfAbsent(PlayerNames.key(name), key -> new Session(name));
        try {
            Path file = FabricLoader.getInstance().getConfigDir().resolve("friends").resolve("p2p-peers.json");
            JsonObject root = Files.isRegularFile(file)
                ? JsonParser.parseString(Files.readString(file)).getAsJsonObject()
                : new JsonObject();
            if (!root.has("peers") || !root.get("peers").isJsonArray()) {
                root.add("peers", new com.google.gson.JsonArray());
            }
            com.google.gson.JsonArray peers = root.getAsJsonArray("peers");
            com.google.gson.JsonArray next = new com.google.gson.JsonArray();
            for (var element : peers) {
                if (!element.isJsonObject()) {
                    continue;
                }
                JsonObject peer = element.getAsJsonObject();
                if (peer.has("name") && PlayerNames.same(peer.get("name").getAsString(), name)) {
                    continue;
                }
                next.add(peer);
            }
            JsonObject saved = new JsonObject();
            saved.addProperty("name", name);
            saved.addProperty("ip", ip);
            saved.addProperty("port", port);
            next.add(saved);
            root.add("peers", next);
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(root), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
            // The live session still has the endpoint.
        }
    }

    private static void loadPeers() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("friends").resolve("p2p-peers.json");
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            if (!root.has("peers")) {
                return;
            }
            for (var element : root.getAsJsonArray("peers")) {
                JsonObject peer = element.getAsJsonObject();
                String name = peer.get("name").getAsString();
                if (!PlayerNames.accept(name)) {
                    continue;
                }
                Session session = session(name);
                session.cardIp = peer.get("ip").getAsString();
                session.cardPort = peer.get("port").getAsInt();
                session.livePort = session.cardPort;
            }
        } catch (Exception ignored) {
            // A bad peer file does not block a new card.
        }
    }

    private static Session session(String name) {
        return SESSIONS.computeIfAbsent(PlayerNames.key(name), key -> new Session(name));
    }

    private static String body(String op, String to, String text) {
        JsonObject json = new JsonObject();
        json.addProperty("v", 1);
        json.addProperty("op", op);
        json.addProperty("name", Friends.selfName());
        json.addProperty("from", Friends.selfName());
        json.addProperty("to", to);
        if (text != null && !text.isBlank()) {
            json.addProperty("text", text);
        }
        return json.toString();
    }

    private static DevicePacket decode(String body) {
        try {
            JsonObject json = JsonParser.parseString(body).getAsJsonObject();
            if (!json.has("op") || !json.has("name")) {
                return null;
            }
            String name = json.get("name").getAsString().trim();
            if (!PlayerNames.accept(name)) {
                return null;
            }
            String to = json.has("to") ? json.get("to").getAsString() : "";
            String text = json.has("text") ? json.get("text").getAsString() : "";
            return new DevicePacket(json.get("op").getAsString(), name, to, text);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private static void sayUnused(String text) {
        Friends.say(text);
    }

    private record DevicePacket(String op, String name, String to, String text) {
    }

    private static final class Session {
        private final String name;
        private final java.util.Queue<String> queue = new ConcurrentLinkedQueue<>();
        private String cardIp;
        private int cardPort;
        private int livePort;
        private volatile boolean punching;
        private volatile boolean direct;

        private Session(String name) {
            this.name = name;
        }
    }

    static {
        // Gson is used by savePeer. This reference keeps the formatter available if the file is empty.
        if (GSON == null) {
            throw new IllegalStateException();
        }
    }
}
