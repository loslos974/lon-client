package com.example.examplemod.client.module;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.Mth;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Outlines chosen living entities and labels each one with name, health, and both hands. */
public final class EntityEspModule extends Module {
    public static final int PLAYERS = 0;
    public static final int HOSTILES = 1;
    public static final int PASSIVE = 2;
    private static final String[] LABELS = {"PLAYERS", "HOSTILES", "PASSIVE"};
    private final int[] colors = {
        readColor(0, 0xFFFF5A6A),
        readColor(1, 0xFFFF9B55),
        readColor(2, 0xFF65D99B)
    };

    private final boolean[] shown = {
        readBool("entity_esp_players", true),
        readBool("entity_esp_hostiles", true),
        readBool("entity_esp_passive", false)
    };
    private int range = readRange();
    private boolean tracers = readBool("entity_esp_tracers", false);

    public EntityEspModule() {
        super("ENTITY ESP", -1, Category.VISUAL);
    }

    public boolean shows(int kind) {
        return kind >= 0 && kind < this.shown.length && this.shown[kind];
    }

    public void toggleKind(int kind) {
        if (kind < 0 || kind >= this.shown.length) {
            return;
        }
        this.shown[kind] = !this.shown[kind];
        saveSetting(switch (kind) {
            case PLAYERS -> "entity_esp_players";
            case HOSTILES -> "entity_esp_hostiles";
            default -> "entity_esp_passive";
        }, Boolean.toString(this.shown[kind]));
    }

    public int getRange() {
        return this.range;
    }

    public void setRange(int range) {
        this.range = Mth.clamp(range, 8, 128);
        saveSetting("entity_esp_range", Integer.toString(this.range));
    }

    public boolean showsTracers() {
        return this.tracers;
    }

    public void toggleTracers() {
        this.tracers = !this.tracers;
        saveSetting("entity_esp_tracers", Boolean.toString(this.tracers));
    }

    public int getColor(int kind) {
        if (kind < 0 || kind >= this.colors.length) {
            return 0xFFFFFFFF;
        }
        return this.colors[kind];
    }

    public void setColor(int kind, int color) {
        if (kind < 0 || kind >= this.colors.length) {
            return;
        }
        this.colors[kind] = 0xFF000000 | (color & 0x00FFFFFF);
        saveSetting("entity_esp_color_" + kind, Integer.toHexString(this.colors[kind]));
    }

    public static String label(int kind) {
        return LABELS[kind];
    }

    @Override
    public void render(LevelRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (!this.isEnabled() || client.level == null || client.player == null) {
            return;
        }
        double range = this.range;
        if (PerformanceModule.optimizationsEnabled()) {
            range = Math.min(range, 48.0);
        }
        List<LivingEntity> visible = this.collect(client, range * range, 24);
        Vec3 eyes = client.player.getEyePosition();
        int traced = 0;
        for (LivingEntity living : visible) {
            int color = this.colors[this.kindOf(living)];
            Gizmos.cuboid(living.getBoundingBox(), GizmoStyle.stroke(color, 1.25F)).setAlwaysOnTop();
            if (this.tracers && traced < 8) {
                Gizmos.line(eyes, living.position().add(0.0, living.getBbHeight() * 0.5, 0.0), color, 1.0F).setAlwaysOnTop();
                traced++;
            }
        }
    }

    /** Health bar plus the main-hand and off-hand item icons, drawn over the entity. */
    public void renderIcons(GuiGraphicsExtractor graphics) {
        Minecraft client = Minecraft.getInstance();
        if (!this.isEnabled() || client.level == null || client.player == null || client.gameRenderer == null) {
            return;
        }
        double iconRange = Math.min(this.range, 36);
        for (LivingEntity living : this.collect(client, iconRange * iconRange, 6)) {
            int[] screen = this.project(client, new Vec3(living.getX(), living.getY() + living.getBbHeight() + 0.35, living.getZ()));
            if (screen == null) {
                continue;
            }
            int x = screen[0];
            int y = screen[1];
            int color = this.colors[this.kindOf(living)];
            String meters = String.format(Locale.ROOT, "%.1fm", living.distanceTo(client.player));
            graphics.text(client.font, meters, x - client.font.width(meters) / 2, y - 12, color, true);
            float health = living.getMaxHealth() <= 0.0F ? 0.0F : living.getHealth() / living.getMaxHealth();
            graphics.fill(x - 14, y, x + 14, y + 3, 0xCC14181C);
            graphics.fill(x - 13, y + 1, x - 13 + Math.round(26 * Math.max(0.0F, Math.min(1.0F, health))), y + 2, color);
            if (!living.getMainHandItem().isEmpty()) {
                graphics.item(living.getMainHandItem(), x - 32, y - 8);
            }
            if (!living.getOffhandItem().isEmpty()) {
                graphics.item(living.getOffhandItem(), x + 16, y - 8);
            }
        }
    }

    // Reused between calls: collect() is never re-entered and callers only iterate the result right away.
    private final List<LivingEntity> scratch = new ArrayList<>();
    private final List<LivingEntity> picked = new ArrayList<>();
    private double[] scratchDistance = new double[64];

    private List<LivingEntity> collect(Minecraft client, double rangeSq, int limit) {
        this.scratch.clear();
        this.picked.clear();
        int count = 0;
        for (Entity entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity living) || living == client.player || !living.isAlive()) {
                continue;
            }
            int kind = this.kindOf(living);
            if (kind < 0 || !this.shown[kind]) {
                continue;
            }
            double distance = living.distanceToSqr(client.player);
            if (distance > rangeSq) {
                continue;
            }
            if (count == this.scratchDistance.length) {
                this.scratchDistance = java.util.Arrays.copyOf(this.scratchDistance, count * 2);
            }
            this.scratchDistance[count++] = distance;
            this.scratch.add(living);
        }
        // Partial selection sort: only the nearest `limit` entities are needed, nearest first.
        int take = Math.min(limit, count);
        for (int i = 0; i < take; i++) {
            int best = i;
            for (int j = i + 1; j < count; j++) {
                if (this.scratchDistance[j] < this.scratchDistance[best]) {
                    best = j;
                }
            }
            if (best != i) {
                double d = this.scratchDistance[i];
                this.scratchDistance[i] = this.scratchDistance[best];
                this.scratchDistance[best] = d;
                LivingEntity e = this.scratch.get(i);
                this.scratch.set(i, this.scratch.get(best));
                this.scratch.set(best, e);
            }
            this.picked.add(this.scratch.get(i));
        }
        return this.picked;
    }

    private int[] project(Minecraft client, Vec3 world) {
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
        if (sx < -48 || sy < -48 || sx > width + 48 || sy > height + 48) {
            return null;
        }
        return new int[] {sx, sy};
    }

    private int kindOf(LivingEntity entity) {
        if (entity instanceof Player) {
            return PLAYERS;
        }
        if (entity instanceof Enemy) {
            return HOSTILES;
        }
        return PASSIVE;
    }

    private static boolean readBool(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }

    private static int readColor(int kind, int fallback) {
        String value = getSavedSetting("entity_esp_color_" + kind);
        if (value == null) {
            return fallback;
        }
        try {
            return 0xFF000000 | (int) Long.parseLong(value, 16);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static int readRange() {
        try {
            String value = getSavedSetting("entity_esp_range");
            return value == null ? 64 : Mth.clamp(Integer.parseInt(value), 8, 128);
        } catch (NumberFormatException ignored) {
            return 64;
        }
    }
}
