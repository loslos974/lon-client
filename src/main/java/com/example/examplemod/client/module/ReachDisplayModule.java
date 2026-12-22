package com.example.examplemod.client.module;

import com.example.examplemod.client.HudLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** HUD plate for the block or entity under the crosshair and how far it is from your eyes. */
public final class ReachDisplayModule {

    public static final int HEIGHT = 32;
    private static final double LOOK_DISTANCE = 64.0;

    private String title = "REACH";
    private String detail = "LOOK AHEAD";
    private int accent = 0xFF73DDEC;

    public ReachDisplayModule() {
    }

    public int width(Minecraft client) {
        int titleWidth = client.font.width(this.title);
        int detailWidth = client.font.width(this.detail);
        return Math.max(132, Math.max(titleWidth, detailWidth) + 18);
    }

    public void render(GuiGraphicsExtractor graphics) {
        this.render(graphics, false);
    }

    public void render(GuiGraphicsExtractor graphics, boolean editorPreview) {
        Minecraft client = Minecraft.getInstance();
        boolean shown = ModuleManager.HUD.isElementEnabled(HudModule.REACH);
        if (!editorPreview && (client.player == null || client.level == null || !shown)) {
            return;
        }
        if (!editorPreview) {
            this.readLook(client);
        } else if (!shown) {
            this.title = "REACH";
            this.detail = "OFF";
            this.accent = 0xFF8AA0B0;
        } else {
            this.title = "REACH";
            this.detail = "LOOK AHEAD";
            this.accent = 0xFF73DDEC;
        }
        int plateWidth = this.width(client);
        graphics.pose().pushMatrix();
        graphics.pose().translate(ModuleManager.HUD.getElementX(HudModule.REACH), ModuleManager.HUD.getElementY(HudModule.REACH));
        graphics.pose().scale(ModuleManager.HUD.getElementScale(HudModule.REACH), ModuleManager.HUD.getElementScale(HudModule.REACH));
        HudLayout.plate(graphics, 0, 0, plateWidth, HEIGHT, this.accent);
        graphics.text(client.font, this.title, HudLayout.PAD, HudLayout.SINGLE_Y, HudLayout.textColor(), true);
        graphics.text(client.font, this.detail, HudLayout.PAD, HudLayout.ROW_Y, this.accent, false);
        graphics.pose().popMatrix();
    }

    private void readLook(Minecraft client) {
        float partial = client.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        Vec3 eye = client.player.getEyePosition(partial);
        Vec3 end = eye.add(client.player.getLookAngle().scale(LOOK_DISTANCE));
        BlockHitResult blockHit = client.level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE,
            ClipContext.Fluid.NONE, client.player));
        double blockDistance = blockHit.getType() == HitResult.Type.MISS
            ? Double.MAX_VALUE : eye.distanceTo(blockHit.getLocation());

        Entity lookedAt = null;
        Vec3 entityPoint = null;
        double entityDistance = Double.MAX_VALUE;
        AABB search = new AABB(eye, end).inflate(1.0);
        for (Entity entity : client.level.getEntities(client.player, search,
            candidate -> candidate.isAlive() && !candidate.isSpectator())) {
            Optional<Vec3> hit = entity.getBoundingBox().inflate(0.15).clip(eye, end);
            if (hit.isEmpty()) {
                continue;
            }
            double distance = eye.distanceTo(hit.get());
            if (distance < entityDistance) {
                entityDistance = distance;
                lookedAt = entity;
                entityPoint = hit.get();
            }
        }

        if (lookedAt != null && entityDistance <= blockDistance) {
            this.title = trim(lookedAt.getName().getString());
            this.detail = format(entityDistance) + "   ENTITY";
            this.accent = colorFor(entityDistance);
            return;
        }
        if (blockHit.getType() != HitResult.Type.MISS) {
            String name = client.level.getBlockState(blockHit.getBlockPos()).getBlock().getName().getString();
            this.title = trim(name);
            this.detail = format(blockDistance) + "   BLOCK";
            this.accent = colorFor(blockDistance);
            return;
        }
        this.title = "NOTHING";
        this.detail = "NO TARGET";
        this.accent = 0xFF8AA0B0;
    }

    private static String format(double blocks) {
        return String.format(java.util.Locale.ROOT, "%.1f m", blocks);
    }

    private static int colorFor(double blocks) {
        if (blocks <= 3.0) {
            return 0xFF3DDC97;
        }
        if (blocks <= 4.5) {
            return 0xFFFFC96F;
        }
        return 0xFFFF7A8A;
    }

    private static String trim(String name) {
        if (name == null || name.isBlank()) {
            return "UNKNOWN";
        }
        return name.length() > 24 ? name.substring(0, 23) + "…" : name;
    }
}
