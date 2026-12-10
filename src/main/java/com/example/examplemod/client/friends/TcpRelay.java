package com.example.examplemod.client.friends;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Optional TCP forwarder on port 47332. It only repeats presence and friend requests.
 * Chat does not go through it.
 */
public final class TcpRelay {

    public static final int PORT = 47332;
    private static volatile boolean started;
    private static volatile Socket live;

    private TcpRelay() {
    }

    public static void start() {
        if (started) {
            return;
        }
        String host = configuredHost();
        if (host == null || host.isBlank()) {
            return;
        }
        started = true;
        Thread thread = new Thread(() -> run(host), "friends-relay");
        thread.setDaemon(true);
        thread.start();
    }

    public static void stop() {
        started = false;
        Socket current = live;
        live = null;
        writer = null;
        if (current != null && !current.isClosed()) {
            try {
                current.close();
            } catch (IOException ignored) {
            }
        }
    }

    private static volatile BufferedWriter writer;

    public static void forward(String line) {
        if (line == null || line.contains("\"op\":\"msg\"") || writer == null) {
            return;
        }
        try {
            writer.write(line);
            writer.newLine();
            writer.flush();
        } catch (IOException ignored) {
            writer = null;
        }
    }

    private static void run(String host) {
        while (started) {
            try (Socket socket = new Socket()) {
                live = socket;
                socket.connect(new InetSocketAddress(host, PORT), 4000);
                socket.setKeepAlive(true);
                writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
                BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                writer.write(presence("hello", ""));
                writer.newLine();
                writer.flush();
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.contains("\"op\":\"msg\"")) {
                        continue;
                    }
                    JsonObject json = JsonParser.parseString(line).getAsJsonObject();
                    if (json.has("v") && json.get("v").getAsInt() == 2) {
                        LanPresence.accept(line, new InetSocketAddress(socket.getInetAddress(), socket.getPort()));
                    }
                }
            } catch (Exception ignored) {
                try {
                    Thread.sleep(5000L);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    static String presence(String op, String to) {
        String self = Friends.selfName();
        JsonObject json = new JsonObject();
        json.addProperty("v", 2);
        json.addProperty("op", op);
        json.addProperty("name", self);
        json.addProperty("from", self);
        json.addProperty("to", to == null ? "" : to);
        return json.toString();
    }

    private static String configuredHost() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("friends").resolve("relay.txt");
        if (!Files.isRegularFile(file)) {
            return "";
        }
        try {
            String line = Files.readString(file).trim();
            int space = line.indexOf('\n');
            return space < 0 ? line.trim() : line.substring(0, space).trim();
        } catch (IOException ignored) {
            return "";
        }
    }
}
