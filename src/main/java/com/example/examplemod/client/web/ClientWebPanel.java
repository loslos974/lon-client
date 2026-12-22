package com.example.examplemod.client.web;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.client.ClickGuiScreen;
import com.example.examplemod.client.macro.MacroLibrary;
import com.example.examplemod.client.macro.MacroRunner;
import com.example.examplemod.client.macro.SavedMacro;
import com.example.examplemod.client.module.Module;
import com.example.examplemod.client.module.ModuleManager;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

/** Local click GUI at http://127.0.0.1:4070. It only listens on this machine. */
public final class ClientWebPanel {
    public static final int PORT = 4070;
    private static volatile String stateJson = "{\"ok\":false}";
    private static volatile boolean started;

    private ClientWebPanel() {
    }

    public static void start() {
        if (started) {
            return;
        }
        started = true;
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", PORT), 0);
            server.createContext("/", ClientWebPanel::handle);
            server.setExecutor(Executors.newFixedThreadPool(2));
            server.start();
            ExampleMod.LOGGER.info("Lon panel is at http://127.0.0.1:{}/", PORT);
        } catch (IOException e) {
            started = false;
            ExampleMod.LOGGER.warn("Could not open the local panel on port {}", PORT, e);
        }
    }

    /** Last time a browser asked for the panel state. The state is only built while a panel is open. */
    private static volatile long lastRequestNanos;
    private static int tickCounter;
    private static final long PANEL_IDLE_NANOS = 3_000_000_000L;

    public static void tick(Minecraft client) {
        long last = lastRequestNanos;
        if (last == 0L || System.nanoTime() - last > PANEL_IDLE_NANOS) {
            return;
        }
        if (++tickCounter < 4) {
            return;
        }
        tickCounter = 0;
        stateJson = buildState(client);
    }

    private static void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();
        try {
            if ("GET".equals(method) && ("/".equals(path) || "/index.html".equals(path))) {
                send(exchange, 200, "text/html; charset=utf-8", new String(page(), StandardCharsets.UTF_8));
                return;
            }
            if ("GET".equals(method) && "/api/state".equals(path)) {
                lastRequestNanos = System.nanoTime();
                tickCounter = 4; // rebuild on the next client tick
                send(exchange, 200, "application/json; charset=utf-8", stateJson);
                return;
            }
            if ("POST".equals(method)) {
                JsonObject body = readJson(exchange);
                onClient(() -> apply(path, body));
                send(exchange, 200, "application/json; charset=utf-8", "{\"ok\":true}");
                return;
            }
            send(exchange, 404, "text/plain; charset=utf-8", "Not found");
        } catch (RuntimeException e) {
            send(exchange, 400, "application/json; charset=utf-8", "{\"ok\":false}");
        }
    }

    private static void apply(String path, JsonObject body) {
        String name = body.has("name") ? body.get("name").getAsString() : "";
        switch (path) {
            case "/api/toggle" -> {
                Module module = find(name);
                if (module != null) {
                    module.toggle();
                }
            }
            case "/api/run" -> {
                Module module = find(name);
                if (module != null) {
                    module.runKeyAction();
                }
            }
            case "/api/bind" -> {
                Module module = find(name);
                if (module != null && body.has("keyCode")) {
                    module.setKeyCode(body.get("keyCode").getAsInt());
                }
            }
            case "/api/style" -> {
                if (body.has("style")) {
                    ClickGuiScreen.setStyleIndex(body.get("style").getAsInt());
                }
            }
            case "/api/macro" -> {
                SavedMacro macro = MacroLibrary.byName(name);
                if (macro == null || macro.system) {
                    return;
                }
                if (MacroRunner.isRunning(macro)) {
                    MacroRunner.stop(macro);
                } else {
                    MacroRunner.start(macro);
                }
            }
            default -> {
            }
        }
    }

    private static String buildState(Minecraft client) {
        JsonObject root = new JsonObject();
        root.addProperty("client", "Lon Client");
        root.addProperty("minecraft", "26.2");
        root.addProperty("style", ClickGuiScreen.styleIndex());
        root.addProperty("styleName", ClickGuiScreen.styleName());
        boolean inGame = client != null && client.player != null;
        root.addProperty("inGame", inGame);
        root.addProperty("fps", client == null ? 0 : client.getFps());
        if (inGame) {
            root.addProperty("player", client.player.getGameProfile().name());
            if (client.getSingleplayerServer() != null) {
                root.addProperty("server", "Singleplayer");
            } else if (client.getCurrentServer() != null) {
                root.addProperty("server", client.getCurrentServer().ip);
            } else {
                root.addProperty("server", "In world");
            }
        } else {
            root.addProperty("player", "");
            root.addProperty("server", "Not in a world");
        }
        var modules = new com.google.gson.JsonArray();
        for (Module module : ModuleManager.MODULES) {
            JsonObject item = new JsonObject();
            item.addProperty("name", module.getName());
            item.addProperty("category", module.getCategory().name());
            item.addProperty("enabled", module.isEnabled());
            item.addProperty("key", module.getKeyName());
            item.addProperty("keyCode", module.getKeyCode());
            item.addProperty("action", module.isActionBind());
            modules.add(item);
        }
        root.add("modules", modules);
        var macros = new com.google.gson.JsonArray();
        for (SavedMacro macro : MacroLibrary.userMacros()) {
            JsonObject item = new JsonObject();
            item.addProperty("name", macro.name);
            item.addProperty("steps", macro.steps.size());
            item.addProperty("key", MacroLibrary.keyName(macro.keyCode));
            item.addProperty("running", MacroRunner.isRunning(macro));
            macros.add(item);
        }
        root.add("macros", macros);
        return root.toString();
    }

    private static Module find(String name) {
        for (Module module : ModuleManager.MODULES) {
            if (module.getName().equalsIgnoreCase(name)) {
                return module;
            }
        }
        return null;
    }

    private static void onClient(Runnable action) {
        Minecraft client = Minecraft.getInstance();
        if (client == null) {
            return;
        }
        client.execute(action);
    }

    private static JsonObject readJson(HttpExchange exchange) throws IOException {
        byte[] bytes = exchange.getRequestBody().readAllBytes();
        if (bytes.length == 0) {
            return new JsonObject();
        }
        return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static byte[] page() throws IOException {
        try (InputStream input = ClientWebPanel.class.getResourceAsStream("/web/panel.html")) {
            if (input == null) {
                return "Missing panel page".getBytes(StandardCharsets.UTF_8);
            }
            return input.readAllBytes();
        }
    }

    private static void send(HttpExchange exchange, int status, String type, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", type);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }
}
