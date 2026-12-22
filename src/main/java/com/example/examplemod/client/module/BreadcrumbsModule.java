package com.example.examplemod.client.module;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.Mth;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.world.phys.AABB;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Draws a thin path behind the player so the route can be followed back. */
public final class BreadcrumbsModule extends Module {
    private static final int MAX_POINTS = 2800;
    private static final double SAMPLE_DISTANCE_SQUARED = 0.0025; // 5 cm between saved points

    private final List<Vec3> trail = new ArrayList<>();
    private final ArrayDeque<Trace> cosmetic = new ArrayDeque<>();
    private final VisualOptions.Option look = VisualOptions.Option.choice("breadcrumbs_look", "Trail", 0,
        "ROUTE", "RIBBON", "GLOWING DOTS");
    private final VisualOptions.Option lifetime = VisualOptions.Option.slider("breadcrumbs_life", "Fade seconds", 2, 10, 1, 5);
    private Object cosmeticLevel;
    private int color = readInt("breadcrumbs_color", 0xFF73DDF2);
    private float thickness = readThickness();
    private boolean saveTrail = readBool("breadcrumbs_save_trail", false);
    private String trailWorld = "";

    public BreadcrumbsModule() {
        super("BREAD CRUMBS", -1, Category.VISUAL);
        if (this.saveTrail) {
            this.loadTrail();
        }
    }

    @Override
    public void toggle() {
        boolean wasEnabled = this.isEnabled();
        super.toggle();
        this.onEnabledChanged(wasEnabled, this.isEnabled());
    }

    @Override
    public void setEnabled(boolean enabled) {
        boolean wasEnabled = this.isEnabled();
        super.setEnabled(enabled);
        this.onEnabledChanged(wasEnabled, enabled);
    }

    public int getColor() {
        return this.color;
    }

    public void setColor(int color) {
        this.color = 0xFF000000 | (color & 0x00FFFFFF);
        saveSetting("breadcrumbs_color", Integer.toHexString(this.color));
    }

    public float getThickness() {
        return this.thickness;
    }

    public void setThickness(float thickness) {
        this.thickness = Mth.clamp(thickness, 0.5F, 6.0F);
        saveSetting("breadcrumbs_thickness", Float.toString(this.thickness));
    }

    public boolean savesTrail() {
        return this.saveTrail;
    }

    public void toggleSaveTrail() {
        this.saveTrail = !this.saveTrail;
        saveSetting("breadcrumbs_save_trail", Boolean.toString(this.saveTrail));
        if (this.saveTrail) {
            this.persistTrail();
        } else {
            saveSetting("breadcrumbs_trail", "");
            saveSetting("breadcrumbs_trail_world", "");
        }
    }

    public int pointCount() {
        return this.trail.size();
    }

    public String lookName() { return this.look.caption(); }
    public String fadeName() { return this.lifetime.caption(); }
    public boolean cosmeticTrail() { return this.look.index() != 0; }
    public void nextLook() { this.look.step(1); this.cosmetic.clear(); }
    public void nextLifetime() {
        if (this.lifetime.index() == 10) this.lifetime.setFraction(0);
        else this.lifetime.setFraction(this.lifetime.fraction() + 0.125F);
        this.lifetime.save();
    }

    public void clearTrail() {
        this.trail.clear();
        this.cosmetic.clear();
        this.trailWorld = "";
        if (this.saveTrail) {
            saveSetting("breadcrumbs_trail", "");
            saveSetting("breadcrumbs_trail_world", "");
        }
    }

    public void clearCurrentTrail() {
        if (this.cosmeticTrail()) this.cosmetic.clear();
        else this.clearTrail();
    }

    @Override
    public void render(LevelRenderContext context) {
        if (!this.isEnabled()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        Player player = client.player;
        if (client.level == null || player == null || player.isSpectator()) {
            this.cosmetic.clear();
            this.cosmeticLevel = null;
            return;
        }
        if (this.cosmeticTrail()) {
            this.drawCosmetic(client, player);
            return;
        }

        String world = worldKey(client, player);
        if (!this.trailWorld.isEmpty() && !this.trailWorld.equals(world)) {
            this.trail.clear();
        }
        this.trailWorld = world;

        Vec3 position = player.position().add(0.0, 0.08, 0.0);
        if (this.trail.isEmpty()) {
            this.trail.add(position);
        } else if (this.trail.get(this.trail.size() - 1).distanceToSqr(position) >= SAMPLE_DISTANCE_SQUARED) {
            this.trail.add(position);
            if (this.trail.size() > MAX_POINTS) {
                // Keep the full route length while reducing density by half.
                for (int i = this.trail.size() - 2; i > 0; i -= 2) {
                    this.trail.remove(i);
                }
            }
        }

        // Full detail close to the player; farther away the 5 cm samples are merged into longer
        // segments so a long route does not submit thousands of line gizmos every frame.
        int size = this.trail.size();
        Vec3 from = this.trail.get(0);
        int i = 1;
        while (i < size) {
            double distance = this.trail.get(i).distanceToSqr(position);
            int stride = distance < 256.0 ? 1 : distance < 2304.0 ? 4 : 8;
            int last = Math.min(size - 1, i + stride - 1);
            Vec3 to = this.trail.get(last);
            Gizmos.line(from, to, this.color, this.thickness).setAlwaysOnTop();
            from = to;
            i = last + 1;
        }
    }

    private void drawCosmetic(Minecraft client, Player player) {
        if (this.cosmeticLevel != client.level) {
            this.cosmetic.clear();
            this.cosmeticLevel = client.level;
        }
        long now = System.nanoTime();
        double life = this.lifetime.value() * 1_000_000_000.0;
        while (!this.cosmetic.isEmpty() && now - this.cosmetic.getFirst().born() >= life) {
            this.cosmetic.removeFirst();
        }
        float partial = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 position = player.getPosition(partial).add(0, 0.12, 0);
        Trace last = this.cosmetic.peekLast();
        double gap = last == null ? 0 : last.pos().distanceToSqr(position);
        if (gap > 36) {
            this.cosmetic.clear();
            last = null;
        }
        if (last == null || gap >= 0.0324) {
            this.cosmetic.addLast(new Trace(position, now));
            if (this.cosmetic.size() > 144) this.cosmetic.removeFirst();
        }
        if (client.options.getCameraType().isFirstPerson()) return;

        Trace previous = null;
        int index = 0;
        for (Trace point : this.cosmetic) {
            float left = (float) Math.max(0, 1 - (now - point.born()) / life);
            float fade = left * left;
            int rgb = this.color & 0xFFFFFF;
            if (this.look.index() == 1 && previous != null) {
                Gizmos.line(previous.pos(), point.pos(), (Math.round(68 * fade) << 24) | rgb,
                    2.0F + this.thickness * fade * 2.2F);
                Gizmos.line(previous.pos(), point.pos(), (Math.round(240 * fade) << 24) | rgb,
                    Math.max(0.7F, this.thickness * fade));
            } else if (this.look.index() == 2 && index % 2 == 0) {
                Vec3 p = point.pos();
                double size = (0.025 + this.thickness * 0.015) * Math.max(0.25, fade);
                Gizmos.cuboid(new AABB(p.x - size, p.y - size, p.z - size, p.x + size, p.y + size, p.z + size),
                    GizmoStyle.fill((Math.round(232 * fade) << 24) | rgb));
            }
            previous = point;
            index++;
        }
        if (previous != null && this.look.index() == 1 && previous.pos().distanceToSqr(position) > 0.0001) {
            float fade = (float) Math.max(0, 1 - (now - previous.born()) / life);
            Gizmos.line(previous.pos(), position, (Math.round(240 * fade) << 24) | (this.color & 0xFFFFFF), this.thickness);
        }
    }

    private void onEnabledChanged(boolean wasEnabled, boolean enabled) {
        if (wasEnabled == enabled) {
            return;
        }
        this.cosmetic.clear();
        this.cosmeticLevel = null;
        if (enabled) {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null && !this.trailWorld.isEmpty()
                && !this.trailWorld.equals(worldKey(client, client.player))) {
                this.trail.clear();
                this.trailWorld = "";
            }
        } else if (this.saveTrail) {
            this.persistTrail();
        } else {
            this.clearTrail();
        }
    }

    private void persistTrail() {
        if (!this.saveTrail) {
            return;
        }
        StringBuilder serialized = new StringBuilder(this.trail.size() * 32);
        for (Vec3 point : this.trail) {
            if (!serialized.isEmpty()) {
                serialized.append(';');
            }
            serialized.append(String.format(Locale.ROOT, "%.3f,%.3f,%.3f", point.x, point.y, point.z));
        }
        saveSetting("breadcrumbs_trail", serialized.toString());
        saveSetting("breadcrumbs_trail_world", this.trailWorld);
    }

    private void loadTrail() {
        String encoded = getSavedSetting("breadcrumbs_trail");
        String savedWorld = getSavedSetting("breadcrumbs_trail_world");
        if (encoded == null || encoded.isBlank() || savedWorld == null || savedWorld.isBlank()) {
            return;
        }
        this.trailWorld = savedWorld;
        String[] points = encoded.split(";");
        int start = Math.max(0, points.length - MAX_POINTS);
        for (int i = start; i < points.length; i++) {
            String[] coordinates = points[i].split(",");
            if (coordinates.length != 3) {
                continue;
            }
            try {
                this.trail.add(new Vec3(Double.parseDouble(coordinates[0]),
                    Double.parseDouble(coordinates[1]), Double.parseDouble(coordinates[2])));
            } catch (NumberFormatException ignored) {
                // Skip corrupt saved points and keep the rest of the route.
            }
        }
    }

    private static String worldKey(Minecraft client, Player player) {
        String server;
        if (client.getCurrentServer() != null) {
            server = client.getCurrentServer().ip;
        } else if (client.getSingleplayerServer() != null) {
            server = "singleplayer:" + client.getSingleplayerServer().getWorldData().getLevelName();
        } else {
            server = "local";
        }
        return server + "|" + player.level().dimension().identifier();
    }

    private static boolean readBool(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }

    private static int readInt(String key, int fallback) {
        String value = getSavedSetting(key);
        if (value == null) {
            return fallback;
        }
        try {
            return (int) Long.parseLong(value, 16);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static float readThickness() {
        String value = getSavedSetting("breadcrumbs_thickness");
        if (value == null) {
            return 2.0F;
        }
        try {
            return Mth.clamp(Float.parseFloat(value), 0.5F, 6.0F);
        } catch (NumberFormatException ignored) {
            return 2.0F;
        }
    }

    private record Trace(Vec3 pos, long born) {}
}
