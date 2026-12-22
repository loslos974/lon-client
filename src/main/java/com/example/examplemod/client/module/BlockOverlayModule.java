package com.example.examplemod.client.module;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import com.example.examplemod.mixin.BlockOverlayGameModeAccessor;
import java.util.Map;

/** Smooth animated selection outline and fill for the block under the crosshair. */
public final class BlockOverlayModule extends Module {
    private static final String[] STYLES = {"Both", "Outline", "Fill"};
    private static final String[] COLORS = {"Theme", "Gradient", "Solid", "Rainbow"};
    private static final int[] PALETTE = {0xFF57D9F0, 0xFFFFA657, 0xFFB68CFF, 0xFF78E6A2, 0xFFFF6B8A, 0xFFFFFFFF};

    private int style;
    private int colorMode;
    private int primaryColor = 0xFF57D9F0;
    private int secondaryColor = 0xFFFFA657;
    private int paletteIndex;
    private int secondPaletteIndex = 1;
    private int fillOpacity = 20;
    private float width = 2.0F;
    private boolean flow = true;
    private boolean glow = true;
    private boolean smooth = true;
    private int smoothSpeed = 16;
    private boolean miningProgress = true;
    private boolean faceOnly;
    private boolean seeThrough;
    private boolean pulse = true;
    private boolean animated = true;
    private int outlineOpacity = 100;
    private int glowStrength = 45;
    private float flowSpeed = 0.35F;
    private float fadeIn = 0.12F;
    private float fadeOut = 0.20F;
    private AABB box;
    private Object level;
    private long lastFrame;
    private float presence;

    public BlockOverlayModule() {
        super("BLOCK OVERLAY", -1, Category.VISUAL);
        this.style = readInt("block_overlay_style", 0, 0, 2);
        this.colorMode = readInt("block_overlay_color_mode", 0, 0, 3);
        this.primaryColor = readColor("block_overlay_primary", this.primaryColor);
        this.secondaryColor = readColor("block_overlay_secondary", this.secondaryColor);
        this.fillOpacity = readInt("block_overlay_fill_opacity", 20, 2, 60);
        this.width = readFloat("block_overlay_width", 2.0F, 1.0F, 5.0F);
        this.flow = readBoolean("block_overlay_flow", true);
        this.glow = readBoolean("block_overlay_glow", true);
        this.smooth = readBoolean("block_overlay_smooth", true);
        this.smoothSpeed = readInt("block_overlay_smooth_speed", 16, 4, 40);
        this.miningProgress = readBoolean("block_overlay_mining_progress", true);
        this.faceOnly = readBoolean("block_overlay_face_only", false);
        this.seeThrough = readBoolean("block_overlay_see_through", false);
        this.pulse = readBoolean("block_overlay_pulse", true);
        this.animated = readBoolean("block_overlay_animated", true);
        this.outlineOpacity = readInt("block_overlay_outline_opacity", 100, 10, 100);
        this.glowStrength = readInt("block_overlay_glow_strength", 45, 10, 100);
        this.flowSpeed = readFloat("block_overlay_flow_speed", 0.35F, 0.1F, 1.5F);
        this.fadeIn = readFloat("block_overlay_fade_in", 0.12F, 0.05F, 0.5F);
        this.fadeOut = readFloat("block_overlay_fade_out", 0.20F, 0.05F, 0.6F);
    }

    @Override
    public void render(LevelRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (!isEnabled() || client.player == null || client.level == null) {
            reset();
            return;
        }
        if (this.level != client.level) {
            reset();
            this.level = client.level;
        }
        long now = System.nanoTime();
        float dt = this.lastFrame == 0L ? 0.0F : Math.min((now - this.lastFrame) / 1_000_000_000.0F, 0.1F);
        this.lastFrame = now;
        AABB target = null;
        BlockPos targetPos = null;
        if (client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
            && !hit.isInside()) {
            BlockPos pos = hit.getBlockPos();
            targetPos = pos;
            var state = client.level.getBlockState(pos);
            if (state.isAir()) {
                targetPos = null;
            } else {
            var shape = state.getShape(client.level, pos, net.minecraft.world.phys.shapes.CollisionContext.of(client.player));
            if (shape.isEmpty()) {
                target = new AABB(pos);
            } else {
                target = shape.bounds().move(pos);
            }
            if (this.faceOnly) {
                target = faceBox(target, hit);
            } else {
                target = target.inflate(0.0025);
            }
            }
        }
        if (target == null) {
            this.presence = Math.max(0.0F, this.presence - dt / (this.animated ? this.fadeOut : 0.01F));
            if (this.presence <= 0.0F) {
                this.box = null;
                return;
            }
        } else {
            this.presence = Math.min(1.0F, this.presence + dt / (this.animated ? this.fadeIn : 0.01F));
            if (this.box == null || !this.smooth || this.box.getCenter().distanceTo(target.getCenter()) > 6.0) {
                this.box = target;
            } else {
                double amount = 1.0 - Math.exp(-this.smoothSpeed * dt);
                this.box = lerp(this.box, target, amount);
            }
        }
        if (this.box == null) return;
        float fade = this.presence * this.presence * (3.0F - 2.0F * this.presence);
        double timeSeconds = now / 1_000_000_000.0;
        int color = currentColor(timeSeconds);
        float pulseAmount = this.pulse && this.animated ? 0.88F + 0.12F * (float) Math.sin(timeSeconds * 4.5) : 1.0F;
        boolean drawOutline = this.style != 2;
        boolean drawFill = this.style != 1;
        AABB renderBox = this.box;
        float breaking = 0.0F;
        if (this.miningProgress && targetPos != null && client.gameMode instanceof BlockOverlayGameModeAccessor access
            && targetPos.equals(access.lonClient$destroyBlockPos())) {
            breaking = Math.max(0.0F, Math.min(1.0F, access.lonClient$destroyProgress()));
        }
        if (drawFill && this.fillOpacity > 0) {
            int alpha = Math.max(1, Math.round(Math.min(65.0F, this.fillOpacity + breaking * 45.0F) * 2.55F * fade));
            GizmoStyle fillStyle = GizmoStyle.fill((alpha << 24) | (color & 0x00FFFFFF));
            var fill = Gizmos.cuboid(renderBox, fillStyle);
            if (this.seeThrough) fill.setAlwaysOnTop();
        }
        if (drawOutline) {
            if (this.glow) {
                int alpha = Math.max(1, Math.round(this.glowStrength * 1.1F * fade));
                var glowShape = Gizmos.cuboid(renderBox, GizmoStyle.stroke((alpha << 24) | (color & 0x00FFFFFF), this.width + 2.5F));
                if (this.seeThrough) glowShape.setAlwaysOnTop();
            }
            int alpha = Math.max(1, Math.round(this.outlineOpacity * 2.55F * fade * pulseAmount));
            var outline = Gizmos.cuboid(renderBox, GizmoStyle.stroke((alpha << 24) | (color & 0x00FFFFFF), this.width));
            if (this.seeThrough) outline.setAlwaysOnTop();
        }
    }

    private int currentColor(double seconds) {
        return switch (this.colorMode) {
            case 1 -> blend(this.primaryColor, this.secondaryColor,
                this.flow ? (float) ((Math.sin(seconds * this.flowSpeed) + 1.0) * 0.5) : 0.5F);
            case 2 -> this.primaryColor;
            case 3 -> java.awt.Color.HSBtoRGB((float) ((seconds * (this.flow ? this.flowSpeed * 0.23 : 0.0)) % 1.0), 0.78F, 1.0F) | 0xFF000000;
            default -> blend(0xFFBDEEFF, this.primaryColor, 0.55F);
        };
    }

    private static int blend(int a, int b, float t) {
        t = Math.max(0.0F, Math.min(1.0F, t));
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private static AABB lerp(AABB a, AABB b, double t) {
        return new AABB(mix(a.minX, b.minX, t), mix(a.minY, b.minY, t), mix(a.minZ, b.minZ, t),
            mix(a.maxX, b.maxX, t), mix(a.maxY, b.maxY, t), mix(a.maxZ, b.maxZ, t));
    }

    private static double mix(double a, double b, double t) { return a + (b - a) * t; }

    private static AABB faceBox(AABB box, BlockHitResult hit) {
        double e = 0.003;
        return switch (hit.getDirection()) {
            case DOWN -> new AABB(box.minX, box.minY - e, box.minZ, box.maxX, box.minY + e, box.maxZ);
            case UP -> new AABB(box.minX, box.maxY - e, box.minZ, box.maxX, box.maxY + e, box.maxZ);
            case NORTH -> new AABB(box.minX, box.minY, box.minZ - e, box.maxX, box.maxY, box.minZ + e);
            case SOUTH -> new AABB(box.minX, box.minY, box.maxZ - e, box.maxX, box.maxY, box.maxZ + e);
            case WEST -> new AABB(box.minX - e, box.minY, box.minZ, box.minX + e, box.maxY, box.maxZ);
            case EAST -> new AABB(box.maxX - e, box.minY, box.minZ, box.maxX + e, box.maxY, box.maxZ);
        };
    }

    private void reset() { this.box = null; this.presence = 0.0F; this.lastFrame = 0L; this.level = null; }

    public int style() { return this.style; }
    public int colorMode() { return this.colorMode; }
    public int primaryColor() { return this.primaryColor; }
    public int secondaryColor() { return this.secondaryColor; }
    public int fillOpacity() { return this.fillOpacity; }
    public float width() { return this.width; }
    public boolean flow() { return this.flow; }
    public boolean glow() { return this.glow; }
    public boolean smooth() { return this.smooth; }
    public int smoothSpeed() { return this.smoothSpeed; }
    public boolean miningProgress() { return this.miningProgress; }
    public boolean faceOnly() { return this.faceOnly; }
    public boolean seeThrough() { return this.seeThrough; }
    public boolean pulse() { return this.pulse; }
    public boolean animated() { return this.animated; }
    public int outlineOpacity() { return this.outlineOpacity; }
    public int glowStrength() { return this.glowStrength; }
    public float flowSpeed() { return this.flowSpeed; }
    public float fadeIn() { return this.fadeIn; }
    public float fadeOut() { return this.fadeOut; }
    public String styleName() { return STYLES[this.style]; }
    public String colorModeName() { return COLORS[this.colorMode]; }

    public void applyPreset(int preset) {
        this.style = preset == 0 ? 1 : 0;
        this.colorMode = preset == 2 ? 1 : 2;
        this.primaryColor = preset == 0 ? 0xFFEDF6FF : 0xFF65E6EE;
        this.secondaryColor = 0xFFBB94FF;
        this.fillOpacity = preset == 1 ? 18 : 12;
        this.width = preset == 0 ? 1.15F : 1.9F;
        this.outlineOpacity = preset == 1 ? 72 : 98;
        this.glow = preset == 2;
        this.flow = preset == 2;
        this.pulse = preset == 2;
        this.smooth = true;
        this.animated = true;
        this.faceOnly = false;
        this.seeThrough = false;
        this.saveSettings();
    }

    public boolean replacesVanillaOutline(Minecraft client) {
        return this.isEnabled() && client.level != null && client.player != null
            && client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
            && !hit.isInside() && !client.level.getBlockState(hit.getBlockPos()).isAir();
    }
    public void cycleStyle() { this.style = (this.style + 1) % STYLES.length; save("style", Integer.toString(this.style)); }
    public void cycleColorMode() { this.colorMode = (this.colorMode + 1) % COLORS.length; save("color_mode", Integer.toString(this.colorMode)); }
    public void cyclePrimaryColor() { this.paletteIndex = (this.paletteIndex + 1) % PALETTE.length; this.primaryColor = PALETTE[this.paletteIndex]; save("primary", Integer.toString(this.primaryColor)); }
    public void cycleSecondaryColor() { this.secondPaletteIndex = (this.secondPaletteIndex + 1) % PALETTE.length; this.secondaryColor = PALETTE[this.secondPaletteIndex]; save("secondary", Integer.toString(this.secondaryColor)); }
    public void toggleFlow() { this.flow = !this.flow; save("flow", Boolean.toString(this.flow)); }
    public void changeFillOpacity(int delta) { setFillOpacity(this.fillOpacity + delta); }
    public void setFillOpacity(int value) { this.fillOpacity = Math.max(2, Math.min(60, value)); save("fill_opacity", Integer.toString(this.fillOpacity)); }
    public void changeWidth(float delta) { setWidth(this.width + delta); }
    public void setWidth(float value) { this.width = Math.max(1.0F, Math.min(5.0F, value)); save("width", Float.toString(this.width)); }
    public void toggleGlow() { this.glow = !this.glow; save("glow", Boolean.toString(this.glow)); }
    public void toggleSmooth() { this.smooth = !this.smooth; save("smooth", Boolean.toString(this.smooth)); }
    public void changeSmoothSpeed(int delta) { setSmoothSpeed(this.smoothSpeed + delta); }
    public void setSmoothSpeed(int value) { this.smoothSpeed = Math.max(4, Math.min(40, value)); save("smooth_speed", Integer.toString(this.smoothSpeed)); }
    public void toggleMiningProgress() { this.miningProgress = !this.miningProgress; save("mining_progress", Boolean.toString(this.miningProgress)); }
    public void toggleFaceOnly() { this.faceOnly = !this.faceOnly; save("face_only", Boolean.toString(this.faceOnly)); }
    public void toggleSeeThrough() { this.seeThrough = !this.seeThrough; save("see_through", Boolean.toString(this.seeThrough)); }
    public void togglePulse() { this.pulse = !this.pulse; save("pulse", Boolean.toString(this.pulse)); }
    public void toggleAnimated() { this.animated = !this.animated; save("animated", Boolean.toString(this.animated)); }
    public void changeOutlineOpacity(int delta) { setOutlineOpacity(this.outlineOpacity + delta); }
    public void setOutlineOpacity(int value) { this.outlineOpacity = Math.max(10, Math.min(100, value)); save("outline_opacity", Integer.toString(this.outlineOpacity)); }
    public void changeGlowStrength(int delta) { setGlowStrength(this.glowStrength + delta); }
    public void setGlowStrength(int value) { this.glowStrength = Math.max(10, Math.min(100, value)); save("glow_strength", Integer.toString(this.glowStrength)); }
    public void changeFlowSpeed(float delta) { setFlowSpeed(this.flowSpeed + delta); }
    public void setFlowSpeed(float value) { this.flowSpeed = Math.max(0.1F, Math.min(1.5F, value)); save("flow_speed", Float.toString(this.flowSpeed)); }
    public void changeFadeIn(float delta) { setFadeIn(this.fadeIn + delta); }
    public void setFadeIn(float value) { this.fadeIn = Math.max(0.05F, Math.min(0.5F, value)); save("fade_in", Float.toString(this.fadeIn)); }
    public void changeFadeOut(float delta) { setFadeOut(this.fadeOut + delta); }
    public void setFadeOut(float value) { this.fadeOut = Math.max(0.05F, Math.min(0.6F, value)); save("fade_out", Float.toString(this.fadeOut)); }
    public void setPrimaryColor(int color) { this.primaryColor = 0xFF000000 | (color & 0x00FFFFFF); save("primary", Integer.toString(this.primaryColor)); }
    public void setSecondaryColor(int color) { this.secondaryColor = 0xFF000000 | (color & 0x00FFFFFF); save("secondary", Integer.toString(this.secondaryColor)); }

    public void previewPrimaryColor(int color) { this.primaryColor = 0xFF000000 | (color & 0x00FFFFFF); }
    public void previewSecondaryColor(int color) { this.secondaryColor = 0xFF000000 | (color & 0x00FFFFFF); }
    public void previewFillOpacity(int value) { this.fillOpacity = Math.max(2, Math.min(60, value)); }
    public void previewWidth(float value) { this.width = Math.max(1.0F, Math.min(5.0F, value)); }
    public void previewOutlineOpacity(int value) { this.outlineOpacity = Math.max(10, Math.min(100, value)); }
    public void previewGlowStrength(int value) { this.glowStrength = Math.max(10, Math.min(100, value)); }
    public void previewSmoothSpeed(int value) { this.smoothSpeed = Math.max(4, Math.min(40, value)); }
    public void previewFlowSpeed(float value) { this.flowSpeed = Math.max(0.1F, Math.min(1.5F, value)); }
    public void previewFadeIn(float value) { this.fadeIn = Math.max(0.05F, Math.min(0.5F, value)); }
    public void previewFadeOut(float value) { this.fadeOut = Math.max(0.05F, Math.min(0.6F, value)); }

    public void saveSettings() {
        Module.saveSettings(Map.ofEntries(
            Map.entry("block_overlay_style", Integer.toString(this.style)),
            Map.entry("block_overlay_color_mode", Integer.toString(this.colorMode)),
            Map.entry("block_overlay_primary", Integer.toString(this.primaryColor)),
            Map.entry("block_overlay_secondary", Integer.toString(this.secondaryColor)),
            Map.entry("block_overlay_fill_opacity", Integer.toString(this.fillOpacity)),
            Map.entry("block_overlay_width", Float.toString(this.width)),
            Map.entry("block_overlay_flow", Boolean.toString(this.flow)),
            Map.entry("block_overlay_glow", Boolean.toString(this.glow)),
            Map.entry("block_overlay_smooth", Boolean.toString(this.smooth)),
            Map.entry("block_overlay_smooth_speed", Integer.toString(this.smoothSpeed)),
            Map.entry("block_overlay_mining_progress", Boolean.toString(this.miningProgress)),
            Map.entry("block_overlay_face_only", Boolean.toString(this.faceOnly)),
            Map.entry("block_overlay_see_through", Boolean.toString(this.seeThrough)),
            Map.entry("block_overlay_pulse", Boolean.toString(this.pulse)),
            Map.entry("block_overlay_animated", Boolean.toString(this.animated)),
            Map.entry("block_overlay_outline_opacity", Integer.toString(this.outlineOpacity)),
            Map.entry("block_overlay_glow_strength", Integer.toString(this.glowStrength)),
            Map.entry("block_overlay_flow_speed", Float.toString(this.flowSpeed)),
            Map.entry("block_overlay_fade_in", Float.toString(this.fadeIn)),
            Map.entry("block_overlay_fade_out", Float.toString(this.fadeOut))
        ));
    }

    private void save(String key, String value) { saveSetting("block_overlay_" + key, value); }
    private static int readInt(String key, int fallback, int min, int max) {
        try { return Math.max(min, Math.min(max, Integer.parseInt(getSavedSetting(key)))); }
        catch (RuntimeException ignored) { return fallback; }
    }
    private static boolean readBoolean(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }
    private static int readColor(String key, int fallback) {
        try { return 0xFF000000 | ((int) Long.parseLong(getSavedSetting(key)) & 0xFFFFFF); }
        catch (NumberFormatException ignored) { return fallback; }
    }
    private static float readFloat(String key, float fallback, float min, float max) {
        try {
            float value = Float.parseFloat(getSavedSetting(key));
            return Float.isFinite(value) ? Math.max(min, Math.min(max, value)) : fallback;
        }
        catch (RuntimeException ignored) { return fallback; }
    }
}
