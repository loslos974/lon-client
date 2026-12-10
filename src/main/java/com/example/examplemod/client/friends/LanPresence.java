package com.example.examplemod.client.friends;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.DatagramPacket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.MulticastSocket;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Version 2 LAN presence. name, from, and to are player names. Port 47331, group 239.255.43.31. */
public final class LanPresence {

    public static final int PORT = 47331;
    public static final String GROUP = "239.255.43.31";
    private static final long FRESH_MS = 8_000L;
    private static final Map<String, Sighting> SEEN = new ConcurrentHashMap<>();
    private static MulticastSocket socket;
    private static volatile boolean started;

    private LanPresence() {
    }

    public record Sighting(String name, InetSocketAddress address, long seenAt) {
    }

    public static void stop() {
        started = false;
        MulticastSocket current = socket;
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
        Thread thread = new Thread(LanPresence::listen, "friends-lan");
        thread.setDaemon(true);
        thread.start();
    }

    public static void hello() {
        if (!started) {
            return;
        }
        send(packet("hello", ""));
    }

    public static void request(String to) {
        send(packet("request", to));
    }

    public static void accept(String to) {
        send(packet("accept", to));
    }

    public static void deny(String to) {
        send(packet("deny", to));
    }

    public static void ping(String to) {
        send(packet("ping", to));
    }

    public static void message(String to, String text, InetSocketAddress direct) {
        byte[] body = packet("msg", to, text);
        if (direct != null) {
            sendTo(body, direct);
        } else {
            send(body);
        }
    }

    public static void announce(String ip, int port) {
        String self = Friends.selfName();
        JsonObject json = new JsonObject();
        json.addProperty("v", 2);
        json.addProperty("op", "card");
        json.addProperty("name", self);
        json.addProperty("from", self);
        json.addProperty("to", "");
        json.addProperty("ip", ip);
        json.addProperty("port", port);
        send(json.toString().getBytes(StandardCharsets.UTF_8));
    }

    public static boolean fresh(String name) {
        Sighting sighting = SEEN.get(PlayerNames.key(name));
        return sighting != null && System.currentTimeMillis() - sighting.seenAt < FRESH_MS;
    }

    public static InetSocketAddress address(String name) {
        Sighting sighting = SEEN.get(PlayerNames.key(name));
        if (sighting == null || System.currentTimeMillis() - sighting.seenAt >= FRESH_MS) {
            return null;
        }
        return sighting.address;
    }

    private static byte[] packet(String op, String to) {
        return packet(op, to, "");
    }

    private static byte[] packet(String op, String to, String text) {
        String self = Friends.selfName();
        JsonObject json = new JsonObject();
        json.addProperty("v", 2);
        json.addProperty("op", op);
        json.addProperty("name", self);
        json.addProperty("from", self);
        json.addProperty("to", to == null ? "" : to);
        if (text != null && !text.isBlank()) {
            json.addProperty("text", text);
        }
        return json.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static void send(byte[] body) {
        if (body.length == 0 || socket == null) {
            return;
        }
        try {
            InetAddress group = InetAddress.getByName(GROUP);
            socket.send(new DatagramPacket(body, body.length, group, PORT));
        } catch (Exception ignored) {
            // LAN discovery is optional when a direct hole is already open.
        }
    }

    private static void sendTo(byte[] body, InetSocketAddress address) {
        if (socket == null || address == null) {
            return;
        }
        try {
            socket.send(new DatagramPacket(body, body.length, address.getAddress(), address.getPort()));
        } catch (Exception ignored) {
            send(body);
        }
    }

    private static void listen() {
        try (MulticastSocket opened = new MulticastSocket(PORT)) {
            opened.setReuseAddress(true);
            InetAddress group = InetAddress.getByName(GROUP);
            NetworkInterface nic = NetworkInterface.getByInetAddress(InetAddress.getLocalHost());
            if (nic != null) {
                opened.joinGroup(new InetSocketAddress(group, PORT), nic);
            }
            socket = opened;
            byte[] buffer = new byte[1024];
            while (!opened.isClosed()) {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                opened.receive(packet);
                String body = new String(packet.getData(), packet.getOffset(), packet.getLength(), StandardCharsets.UTF_8);
                accept(body, new InetSocketAddress(packet.getAddress(), packet.getPort()));
            }
        } catch (Exception ignored) {
            MulticastSocket current = socket;
            if (current != null && current.isClosed()) {
                socket = null;
            }
        }
    }

    static void accept(String body, InetSocketAddress from) {
        try {
            JsonObject json = JsonParser.parseString(body).getAsJsonObject();
            if (!json.has("v") || json.get("v").getAsInt() != 2 || !json.has("op") || !json.has("name")) {
                return;
            }
            String name = json.get("name").getAsString().trim();
            String fromName = json.has("from") ? json.get("from").getAsString().trim() : name;
            String to = json.has("to") ? json.get("to").getAsString().trim() : "";
            if (!PlayerNames.accept(name) || !PlayerNames.same(name, fromName)) {
                return;
            }
            if (PlayerNames.same(name, Friends.selfName())) {
                return;
            }
            SEEN.put(PlayerNames.key(name), new Sighting(name, from, System.currentTimeMillis()));
            String op = json.get("op").getAsString();
            if (!to.isEmpty() && !PlayerNames.same(to, Friends.selfName())) {
                return;
            }
            if ("request".equals(op)) {
                Friends.say(name + " wants to be friends. .friend accept " + name);
            } else if ("accept".equals(op)) {
                FriendStore.add(name, name);
                Friends.say(name + " accepted.");
            } else if ("deny".equals(op)) {
                Friends.say(name + " denied the request.");
            } else if ("msg".equals(op) && json.has("text") && FriendStore.contains(name)) {
                Friends.say(FriendStore.nickname(name) + ": " + json.get("text").getAsString());
            } else if ("ping".equals(op)) {
                Friends.say("LAN ping from " + name);
            } else if ("card".equals(op) && json.has("ip") && json.has("port") && FriendStore.contains(name)) {
                P2PConnectionManager.connect(name, json.get("ip").getAsString(), json.get("port").getAsInt());
            }
        } catch (RuntimeException ignored) {
            // Not a version 2 presence packet.
        }
    }
}
