package com.example.examplemod.client.module;

import com.example.examplemod.client.ClickGuiScreen;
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

        int[] screen = this.project(client, new Vec3(this.target.getX(),
            this.target.getY() + this.target.getBbHeight() + 0.55, this.target.getZ()));
        if (screen == null) {
            return;
        }

        String label = "COMBO x" + this.combo;
        int width = client.font.width(label) + 12;
        int height = 15;
        int x = screen[0] - width / 2;
        int y = screen[1] - height / 2;
        float fade = age <= COMBO_WINDOW_NANOS ? 1.0F
            : 1.0F - Mth.clamp((age - COMBO_WINDOW_NANOS)
                / (float) (LABEL_LIFETIME_NANOS - COMBO_WINDOW_NANOS), 0.0F, 1.0F);
        float pulse = Math.max(0.0F, 1.0F - age / 180_000_000.0F);
        float scale = 1.0F + pulse * 0.16F;

        graphics.pose().pushMatrix();
        graphics.pose().translate(screen[0], screen[1]);
        graphics.pose().scale(scale, scale);
        graphics.pose().translate(-screen[0], -screen[1]);

        int accent = withAlpha(ClickGuiScreen.styleAccent(), Math.round(220.0F * fade));
        int background = withAlpha(0xE9101720, Math.round(225.0F * fade));
        int text = withAlpha(0xFFFFFFFF, Math.round(255.0F * fade));
        graphics.fill(x, y, x + width, y + height, background);
        graphics.fill(x, y, x + 2, y + height, accent);
        graphics.outline(x, y, width, height, withAlpha(ClickGuiScreen.styleAccent(), Math.round(180.0F * fade)));
        graphics.text(client.font, label, screen[0] - client.font.width(label) / 2,
            screen[1] - client.font.lineHeight / 2, text, true);
        graphics.pose().popMatrix();
    }

    private int[] project(Minecraft client, Vec3 world) {
        Camera camera = client.gameRenderer.mainCamera();
        if (camera == null || !camera.isInitialized()) {
            return null;
        }

        Vec3 cameraPos = camera.position();
        float dx = (float) (world.x - cameraPos.x);
        float dy = (float) (world.y - cameraPos.y);
        float dz = (float) (world.z - cameraPos.z);
        Vector3fc forward = camera.forwardVector();
        Vector3fc up = camera.upVector();
        Vector3fc left = camera.leftVector();
        float depth = dx * forward.x() + dy * forward.y() + dz * forward.z();
        if (depth < 0.2F) {
            return null;
        }

        float horizontal = -(dx * left.x() + dy * left.y() + dz * left.z());
        float vertical = dx * up.x() + dy * up.y() + dz * up.z();
        float tangent = (float) Math.tan(Math.toRadians(camera.getFov()) * 0.5);
        if (tangent < 0.01F) {
            return null;
        }

        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
        float aspect = screenWidth / (float) Math.max(1, screenHeight);
        float ndcX = horizontal / depth / (tangent * aspect);
        float ndcY = vertical / depth / tangent;
        int x = Math.round((ndcX * 0.5F + 0.5F) * screenWidth);
        int y = Math.round((1.0F - (ndcY * 0.5F + 0.5F)) * screenHeight);
        if (x < -64 || y < -32 || x > screenWidth + 64 || y > screenHeight + 32) {
            return null;
        }
        return new int[]{x, y};
    }

    private void clear() {
        this.target = null;
        this.combo = 0;
        this.lastHitAt = 0L;
    }

    private static int withAlpha(int color, int alpha) {
        return (Mth.clamp(alpha, 0, 255) << 24) | (color & 0x00FFFFFF);
    }
}
