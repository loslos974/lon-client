package com.example.examplemod.client.module;

import com.example.examplemod.client.Notice;
import com.example.examplemod.client.WaypointCreateScreen;
import com.example.examplemod.client.WaypointScreen;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Xaero-style waypoints: a marker at your feet, a list, colors, sets,
 * local or global draw distance, and an automatic death point.
 */
public final class WaypointModule extends Module {
    public static final int LOCAL_DISTANCE = 256;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int[] COLORS = {
        0xFFFF5A6A, 0xFFFF9B55, 0xFFFFE08A, 0xFF7DFF8A, 0xFF7EE0FF, 0xFF8B7DFF, 0xFFFF7AD1, 0xFFF4F7FB
    };
    private static final List<Marker> MARKERS = new ArrayList<>();
    private static String currentSet = "Default";
    private static boolean loaded;
    private static boolean addWasDown;
    private static long lastDeathAt;
    private int addKey = readAddKey();

    public WaypointModule() {
        super("WAYPOINTS", GLFW.GLFW_KEY_U, Category.MISC);
        this.setEnabled(true);
    }

    @Override
    public boolean isActionBind() {
        return true;
    }

    @Override
    public void runKeyAction() {
        Minecraft client = Minecraft.getInstance();
        if (client.gui.screen() == null) {
            client.gui.setScreen(new WaypointScreen(null));
        }
    }

    public static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        Path path = path();
        if (!Files.isRegularFile(path)) {
            return;
        }
        try {
            FileData data = GSON.fromJson(Files.readString(path), FileData.class);
            if (data == null) {
                return;
            }
            if (data.set != null && !data.set.isBlank()) {
                currentSet = data.set;
            }
            if (data.markers != null) {
                MARKERS.addAll(data.markers);
            }
        } catch (IOException ignored) {
        }
    }

    public static List<Marker> markers() {
        return MARKERS;
    }

    public static String currentSet() {
        return currentSet;
    }

    public static void setCurrentSet(String set) {
        currentSet = set == null || set.isBlank() ? "Default" : set;
        save();
    }

    public static int[] colors() {
        return COLORS;
    }

    public static void openCreator(net.minecraft.client.gui.screens.Screen parent) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            Notice.show("Stand in a world first");
            return;
        }
        client.gui.setScreen(new WaypointCreateScreen(parent,
            client.player.getBlockX(), client.player.getBlockY(), client.player.getBlockZ(),
            dimension(client), MARKERS.size() + 1));
    }

    public static void place(String name, int color, int size, int x, int y, int z, String dimension) {
        Marker marker = new Marker();
        String trimmed = name == null || name.isBlank() ? "Waypoint" : name.trim();
        marker.name = trimmed;
        String letters = trimmed.replace(" ", "");
        marker.initials = letters.isEmpty() ? "W" : letters.substring(0, Math.min(2, letters.length())).toUpperCase(Locale.ROOT);
        marker.x = x;
        marker.y = y;
        marker.z = z;
        marker.dimension = dimension == null ? "" : dimension;
        marker.color = color;
        marker.size = Math.max(1, Math.min(4, size));
        marker.global = true;
        marker.visible = true;
        marker.set = currentSet;
        MARKERS.add(marker);
        save();
        Notice.show("Waypoint saved");
    }

    public static void onLocalDeath(Entity player) {
        long now = System.currentTimeMillis();
        if (now - lastDeathAt < 1500L) {
            return;
        }
        lastDeathAt = now;
        load();
        Marker marker = new Marker();
        marker.name = "Death";
        marker.initials = "D";
        marker.x = player.getBlockX();
        marker.y = player.getBlockY();
        marker.z = player.getBlockZ();
        Minecraft client = Minecraft.getInstance();
        marker.dimension = client.player == null ? "" : dimension(client);
        marker.color = 0xFFFF5A6A;
        marker.global = false;
        marker.visible = true;
        marker.death = true;
        marker.set = currentSet;
        MARKERS.add(marker);
        save();
        Notice.show("Death point saved");
    }

    public static void save() {
        FileData data = new FileData();
        data.set = currentSet;
        data.markers = new ArrayList<>(MARKERS);
        try {
            Files.createDirectories(path().getParent());
            Files.writeString(path(), GSON.toJson(data));
        } catch (IOException ignored) {
        }
    }

    public static void teleport(Marker marker) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.player.connection == null || marker == null) {
            return;
        }
        client.player.connection.sendCommand("tp @s " + marker.x + " " + marker.y + " " + marker.z);
        Notice.show("Teleport requested");
    }

    public void tick(Minecraft client) {
        if (client.player == null || client.getWindow() == null) {
            return;
        }
        boolean down = this.isAddDown(client.getWindow().handle());
        if (down && !addWasDown && client.gui.screen() == null && this.isEnabled() && this.addKey != this.getKeyCode()) {
            openCreator(null);
        }
        addWasDown = down;
    }

    public int getAddKey() {
        return this.addKey;
    }

    public void setAddKey(int key) {
        this.addKey = key;
        saveSetting("waypoint_add_key", Integer.toString(key));
    }

    public String addKeyName() {
        if (this.addKey == GLFW.GLFW_KEY_UNKNOWN || this.addKey < 0) {
            return "NONE";
        }
        if (Module.isMouseBind(this.addKey)) {
            return "M" + (this.addKey - Module.MOUSE_BIND_BASE + 1);
        }
        String name = GLFW.glfwGetKeyName(this.addKey, 0);
        return name == null ? "KEY " + this.addKey : name.toUpperCase(Locale.ROOT);
    }

    private boolean isAddDown(long window) {
        if (this.addKey == GLFW.GLFW_KEY_UNKNOWN) {
            return false;
        }
        if (Module.isMouseBind(this.addKey)) {
            int button = this.addKey - Module.MOUSE_BIND_BASE;
            if (button < 0 || button > GLFW.GLFW_MOUSE_BUTTON_LAST) {
                return false;
            }
            return GLFW.glfwGetMouseButton(window, button) == GLFW.GLFW_PRESS;
        }
        if (this.addKey < 0 || this.addKey > GLFW.GLFW_KEY_LAST) {
            return false;
        }
        return GLFW.glfwGetKey(window, this.addKey) == GLFW.GLFW_PRESS;
    }

    @Override
    public void render(net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (!this.isEnabled() || client.player == null || client.level == null) {
            return;
        }
        String here = dimension(client);
        for (Marker marker : MARKERS) {
            if (!this.shows(client, marker, here)) {
                continue;
            }
            double x = marker.x + 0.5;
            double z = marker.z + 0.5;
            float scale = scaleOf(marker);
            Gizmos.line(new Vec3(x, marker.y, z), new Vec3(x, marker.y + 20.0 * scale, z), marker.color, 1.4F + scale * 0.4F).setAlwaysOnTop();
            AABB box = new AABB(marker.x, marker.y, marker.z, marker.x + 1.0, marker.y + 0.04 * scale, marker.z + 1.0);
            Gizmos.cuboid(box, GizmoStyle.fill(0x66000000 | (marker.color & 0xFFFFFF))).setAlwaysOnTop();
        }
    }

    public void renderLabels(GuiGraphicsExtractor graphics) {
        Minecraft client = Minecraft.getInstance();
        if (!this.isEnabled() || client.player == null || client.gameRenderer == null) {
            return;
        }
        String here = dimension(client);
        for (Marker marker : MARKERS) {
            if (!this.shows(client, marker, here)) {
                continue;
            }
            Vec3 point = new Vec3(marker.x + 0.5, marker.y + 1.6, marker.z + 0.5);
            int[] screen = project(client, point);
            if (screen == null) {
                continue;
            }
            double distance = Math.sqrt(client.player.distanceToSqr(point.x, point.y, point.z));
            String text = marker.initials + " " + marker.name + "  " + Math.round(distance) + "m";
            float scale = scaleOf(marker);
            int width = client.font.width(text);
            graphics.pose().pushMatrix();
            graphics.pose().translate(screen[0], screen[1]);
            graphics.pose().scale(scale, scale);
            graphics.text(client.font, text, -width / 2, 0, marker.color, true);
            graphics.pose().popMatrix();
        }
    }

    private boolean shows(Minecraft client, Marker marker, String here) {
        if (!marker.visible || marker.dimension == null || !marker.dimension.equals(here)) {
            return false;
        }
        if (marker.set != null && !marker.set.equals(currentSet)) {
            return false;
        }
        if (marker.global) {
            return true;
        }
        double distance = Math.sqrt(client.player.distanceToSqr(marker.x + 0.5, marker.y, marker.z + 0.5));
        return distance <= LOCAL_DISTANCE;
    }

    private static int[] project(Minecraft client, Vec3 world) {
        Camera camera = client.gameRenderer.mainCamera();
        if (camera == null || !camera.isInitialized()) {
            return null;
        }
        Vec3 cam = camera.position();
        float dx = (float) (world.x - cam.x);
        float dy = (float) (world.y - cam.y);
        float dz = (float) (world.z - cam.z);
        Vector3fc forward = camera.forwardVector();
        Vector3fc up = camera.upVector();
        Vector3fc left = camera.leftVector();
        float depth = dx * forward.x() + dy * forward.y() + dz * forward.z();
        if (depth < 0.2F) {
            return null;
        }
        float horiz = -(dx * left.x() + dy * left.y() + dz * left.z());
        float vert = dx * up.x() + dy * up.y() + dz * up.z();
        float tan = (float) Math.tan(Math.toRadians(camera.getFov()) * 0.5);
        if (tan < 0.01F) {
            return null;
        }
        int width = client.getWindow().getGuiScaledWidth();
        int height = client.getWindow().getGuiScaledHeight();
        float aspect = width / (float) Math.max(1, height);
        float ndcX = (horiz / depth) / (tan * aspect);
        float ndcY = (vert / depth) / tan;
        int sx = Math.round((ndcX * 0.5F + 0.5F) * width);
        int sy = Math.round((1.0F - (ndcY * 0.5F + 0.5F)) * height);
        if (sx < -80 || sy < -40 || sx > width + 80 || sy > height + 40) {
            return null;
        }
        return new int[] {sx, sy};
    }

    private static float scaleOf(Marker marker) {
        int size = marker.size <= 0 ? 1 : Math.min(4, marker.size);
        return 0.65F + size * 0.45F;
    }

    private static String dimension(Minecraft client) {
        return client.player.level().dimension().identifier().toString();
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("triple-t-waypoints.json");
    }

    private static int readAddKey() {
        String value = getSavedSetting("waypoint_add_key");
        if (value == null) {
            return GLFW.GLFW_KEY_B;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return GLFW.GLFW_KEY_B;
        }
    }

    public static final class Marker {
        public String name = "Waypoint";
        public String initials = "W";
        public int x;
        public int y;
        public int z;
        public String dimension = "";
        public int color = 0xFF7EE0FF;
        public boolean global = true;
        public boolean visible = true;
        public boolean death;
        public int size = 1;
        public String set = "Default";
    }

    private static final class FileData {
        String set = "Default";
        List<Marker> markers = new ArrayList<>();
    }
}
