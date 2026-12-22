package com.example.examplemod.client.module;

import com.example.examplemod.client.ClientPreferences;
import com.example.examplemod.client.GuiMotion;
import com.example.examplemod.client.HudLayout;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;

/** Shows a short combo label over the living entity receiving consecutive attacks. */
public final class ComboCounterModule extends Module {
    private static final long COMBO_WINDOW_NANOS = 1_800_000_000L;
    private static final long LABEL_LIFETIME_NANOS = 2_200_000_000L;

    private LivingEntity target;
    private int combo;
    private long lastHitAt;
    private int projX;
    private int projY;
    private String label;
    private int labelCombo = -1;
    private int labelWidth;

    public ComboCounterModule() {
        super("COMBO COUNTER", -1, Category.COMBAT);
    }

    /** Called by the local attack hook when the player attacks a living target. */
    public static void noteAttack(LivingEntity entity) {
        ComboCounterModule module = ModuleManager.COMBO_COUNTER;
        Minecraft client = Minecraft.getInstance();
        if (module == null || !module.isEnabled() || entity == null || entity == client.player || !entity.isAlive()) {
            return;
        }

        long now = System.nanoTime();
        if (module.target == entity && now - module.lastHitAt <= COMBO_WINDOW_NANOS) {
            module.combo++;
        } else {
            module.target = entity;
            module.combo = 1;
        }
        module.lastHitAt = now;
    }

    public void render(GuiGraphicsExtractor graphics) {
        Minecraft client = Minecraft.getInstance();
        if (!this.isEnabled() || this.target == null || client.player == null || client.level == null
            || client.gameRenderer == null || !this.target.isAlive()) {
            this.clear();
            return;
        }

        long now = System.nanoTime();
        long age = now - this.lastHitAt;
        if (age > LABEL_LIFETIME_NANOS) {
            this.clear();
            return;
        }

        if (!this.project(client, this.target.getX(),
            this.target.getY() + this.target.getBbHeight() + 0.55, this.target.getZ())) {
            return;
        }

        if (this.labelCombo != this.combo || this.label == null) {
            this.labelCombo = this.combo;
            this.label = "COMBO x" + this.combo;
            this.labelWidth = client.font.width(this.label);
        }
        int width = HudLayout.panelWidth(this.labelWidth);
        int height = HudLayout.singleHeight(client.font);
        float fade = age <= COMBO_WINDOW_NANOS ? 1.0F
            : 1.0F - Mth.clamp((age - COMBO_WINDOW_NANOS)
                / (float) (LABEL_LIFETIME_NANOS - COMBO_WINDOW_NANOS), 0.0F, 1.0F);
        if (fade <= 0.04F) {
            return;
        }
        boolean motion = ClientPreferences.anim("pulse");
        float pulse = motion ? Math.max(0.0F, 1.0F - age / 180_000_000.0F) : 0.0F;
        // The plate cannot be made translucent, so the label shrinks away while it fades.
        float fadeEase = GuiMotion.clamp01(fade * 1.6F);
        float remaining = 1.0F - fadeEase;
        float scale = (1.0F + pulse * 0.16F)
            * (motion ? 0.8F + 0.2F * (1.0F - remaining * remaining * remaining) : 1.0F);

        int centerX = Math.max(width / 2, Math.min(this.projX, graphics.guiWidth() - width / 2));
        int centerY = Math.max(height / 2, Math.min(this.projY, graphics.guiHeight() - height / 2));
        graphics.pose().pushMatrix();
        graphics.pose().translate(centerX, centerY);
        graphics.pose().scale(scale, scale);
        int x = -width / 2;
        int y = -height / 2;
        HudLayout.plate(graphics, x, y, width, height, HudLayout.accentColor());
        graphics.text(client.font, this.label, x + HudLayout.PAD, y + HudLayout.SINGLE_Y, HudLayout.textColor(), true);
        graphics.pose().popMatrix();
    }

    /** Projects a world point to GUI coordinates into {@link #projX}/{@link #projY}. */
    private boolean project(Minecraft client, double worldX, double worldY, double worldZ) {
        Camera camera = client.gameRenderer.mainCamera();
        if (camera == null || !camera.isInitialized()) {
            return false;
        }

        Vec3 cameraPos = camera.position();
        float dx = (float) (worldX - cameraPos.x);
        float dy = (float) (worldY - cameraPos.y);
        float dz = (float) (worldZ - cameraPos.z);
        Vector3fc forward = camera.forwardVector();
        Vector3fc up = camera.upVector();
        Vector3fc left = camera.leftVector();
        float depth = dx * forward.x() + dy * forward.y() + dz * forward.z();
        if (depth < 0.2F) {
            return false;
        }

        float horizontal = -(dx * left.x() + dy * left.y() + dz * left.z());
        float vertical = dx * up.x() + dy * up.y() + dz * up.z();
        float tangent = (float) Math.tan(Math.toRadians(camera.getFov()) * 0.5);
        if (tangent < 0.01F) {
            return false;
        }

        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
        float aspect = screenWidth / (float) Math.max(1, screenHeight);
        float ndcX = horizontal / depth / (tangent * aspect);
        float ndcY = vertical / depth / tangent;
        int x = Math.round((ndcX * 0.5F + 0.5F) * screenWidth);
        int y = Math.round((1.0F - (ndcY * 0.5F + 0.5F)) * screenHeight);
        if (x < -64 || y < -32 || x > screenWidth + 64 || y > screenHeight + 32) {
            return false;
        }
        this.projX = x;
        this.projY = y;
        return true;
    }

    private void clear() {
        this.target = null;
        this.combo = 0;
        this.lastHitAt = 0L;
        this.labelCombo = -1;
    }
}
