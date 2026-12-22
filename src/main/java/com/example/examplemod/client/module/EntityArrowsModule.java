package com.example.examplemod.client.module;

import com.example.examplemod.client.HudLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/** Compact off-screen direction arrows for nearby living entities. */
public final class EntityArrowsModule extends Module {
    private static final Identifier ARROW_TEXTURE = Identifier.fromNamespaceAndPath("examplemod", "textures/gui/entity_arrow.png");
    private boolean players = true;
    private boolean mobs = true;
    private int range = 48;

    public EntityArrowsModule() {
        super("ENTITY ARROWS", GLFW.GLFW_KEY_UNKNOWN, Category.VISUAL);
        this.players = readBoolean("entity_arrows_players", true);
        this.mobs = readBoolean("entity_arrows_mobs", true);
        this.range = readInt("entity_arrows_range", 48);
    }

    public boolean showsPlayers() { return this.players; }
    public boolean showsMobs() { return this.mobs; }
    public int getRange() { return this.range; }
    public void togglePlayers() { this.players = !this.players; saveSetting("entity_arrows_players", Boolean.toString(this.players)); }
    public void toggleMobs() { this.mobs = !this.mobs; saveSetting("entity_arrows_mobs", Boolean.toString(this.mobs)); }
    public void setRange(int range) { this.range = Math.max(8, Math.min(128, range)); saveSetting("entity_arrows_range", Integer.toString(this.range)); }

    public void render(GuiGraphicsExtractor graphics) {
        Minecraft client = Minecraft.getInstance();
        if (!this.isEnabled() || client.player == null || client.level == null || client.gameRenderer == null) return;
        var camera = client.gameRenderer.mainCamera();
        if (camera == null || !camera.isInitialized()) return;
        Vec3 origin = camera.position();
        var forward = camera.forwardVector();
        var left = camera.leftVector();
        int centerX = client.getWindow().getGuiScaledWidth() / 2;
        int centerY = client.getWindow().getGuiScaledHeight() / 2;
        double radiusSq = (double) this.range * this.range;
        for (Entity entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity living) || living == client.player || !living.isAlive()) continue;
            boolean player = living instanceof Player;
            if (player ? !this.players : !this.mobs) continue;
            double distanceSq = living.distanceToSqr(client.player);
            if (distanceSq > radiusSq) continue;
            double distanceBlocks = Math.sqrt(distanceSq);
            float fade = (float) Math.max(0.0, Math.min(1.0, (distanceBlocks - 2.0) / 10.0));
            if (fade <= 0.01F) continue;

            Vec3 target = living.position().add(0.0, living.getBbHeight() * 0.5, 0.0);
            double dx = target.x - origin.x, dy = target.y - origin.y, dz = target.z - origin.z;
            double depth = dx * forward.x() + dy * forward.y() + dz * forward.z();
            double side = -(dx * left.x() + dy * left.y() + dz * left.z());
            double angle = Math.atan2(side, depth);
            int x = centerX + (int) Math.round(Math.sin(angle) * 42.0);
            int y = centerY - (int) Math.round(Math.cos(angle) * 42.0);
            drawArrow(graphics, x, y, angle, Math.round(fade * 255.0F));
            String distance = Math.round(Math.sqrt(distanceSq)) + "m";
            graphics.centeredText(client.font, distance, x, y + 8, HudLayout.textColor());
        }
    }

    private static void drawArrow(GuiGraphicsExtractor graphics, int x, int y, double angle, int alpha) {
        int size = 18;
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().rotate((float) angle);
        graphics.blit(RenderPipelines.GUI_TEXTURED, ARROW_TEXTURE, -size / 2, -size / 2,
            0.0F, 0.0F, size, size, 271, 310, (alpha << 24) | 0x00FFFFFF);
        graphics.pose().popMatrix();
    }

    private static boolean readBoolean(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }

    private static int readInt(String key, int fallback) {
        try {
            String value = getSavedSetting(key);
            return value == null ? fallback : Math.max(8, Math.min(128, Integer.parseInt(value)));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
