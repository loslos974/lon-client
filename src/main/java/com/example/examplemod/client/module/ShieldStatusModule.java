package com.example.examplemod.client.module;

import com.example.examplemod.client.HudLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;

/** HUD readout for the shield you hold (ready, raising, blocking or disabled) and the target's shield. */
public final class ShieldStatusModule extends Module {
    public static final int WIDTH = 108;
    public static final int HEIGHT = 24;
    private ItemStack placeholder;

    public enum State {
        NONE("NO SHIELD", 0xFF8998A6),
        READY("READY", 0xFF65D99B),
        RAISING("RAISING", 0xFFFFC65E),
        BLOCKING("BLOCKING", 0xFF79D7F2),
        DISABLED("DISABLED", 0xFFFF6574);

        private final String label;
        private final int color;

        State(String label, int color) {
            this.label = label;
            this.color = color;
        }

        public String getLabel() { return this.label; }
        public int getColor() { return this.color; }
    }

    private int x = readInt("shield_status_x", -1);
    private int y = readInt("shield_status_y", -1);
    private float scale = readFloat("shield_status_scale", 1.0F);
    private boolean showTarget = readBoolean("shield_status_target", true);
    private boolean hideWithoutShield = readBoolean("shield_status_hide_empty", false);
    private boolean glow = readBoolean("shield_status_shine", false);

    public ShieldStatusModule() {
        super("SHIELD STATUS", -1, Category.VISUAL);
    }

    public boolean showsTarget() { return this.showTarget; }
    public boolean hidesWithoutShield() { return this.hideWithoutShield; }
    public boolean isGlowEnabled() { return this.glow; }
    public float getScale() { return this.scale; }

    public int getX(Minecraft client) {
        this.ensureLayout(client);
        if (this.atDefault()) {
            return Math.max(0, client.getWindow().getGuiScaledWidth() / 2 - this.getScaledWidth() / 2);
        }
        return this.x;
    }

    public int getY(Minecraft client) {
        this.ensureLayout(client);
        if (this.atDefault()) {
            return Math.max(0, client.getWindow().getGuiScaledHeight() - BOTTOM_CENTER_BASE - this.getScaledHeight());
        }
        return this.y;
    }

    private static final int BOTTOM_CENTER_BASE = 64;

    public int getScaledWidth() {
        return Math.max(1, Math.round(WIDTH * this.scale));
    }

    public int getScaledHeight() {
        return Math.max(1, Math.round(HEIGHT * this.scale));
    }

    public void setPosition(int x, int y) {
        this.x = Math.max(0, x);
        this.y = Math.max(0, y);
    }

    public void setScale(float scale) {
        this.scale = Math.max(0.65F, Math.min(2.5F, scale));
    }

    public void saveLayout() {
        saveSetting("shield_status_x", Integer.toString(this.x));
        saveSetting("shield_status_y", Integer.toString(this.y));
        saveSetting("shield_status_scale", Float.toString(this.scale));
    }

    public void toggleGlow() {
        this.glow = !this.glow;
        saveSetting("shield_status_shine", Boolean.toString(this.glow));
    }

    public void toggleShowTarget() {
        this.showTarget = !this.showTarget;
        saveSetting("shield_status_target", Boolean.toString(this.showTarget));
    }

    public void toggleHideWithoutShield() {
        this.hideWithoutShield = !this.hideWithoutShield;
        saveSetting("shield_status_hide_empty", Boolean.toString(this.hideWithoutShield));
    }

    /** The shield-like item (anything with a blocks-attacks component) in the offhand, else the main hand. */
    public static ItemStack findShield(LivingEntity entity) {
        ItemStack offhand = entity.getOffhandItem();
        if (offhand.has(DataComponents.BLOCKS_ATTACKS)) {
            return offhand;
        }
        ItemStack mainHand = entity.getMainHandItem();
        return mainHand.has(DataComponents.BLOCKS_ATTACKS) ? mainHand : ItemStack.EMPTY;
    }

    public State getState(LocalPlayer player) {
        ItemStack shield = findShield(player);
        if (shield.isEmpty()) {
            return State.NONE;
        }
        if (player.getCooldowns().isOnCooldown(shield)) {
            return State.DISABLED;
        }
        if (player.isUsingItem() && player.getUseItem().has(DataComponents.BLOCKS_ATTACKS)) {
            return player.isBlocking() ? State.BLOCKING : State.RAISING;
        }
        return State.READY;
    }

    public void render(GuiGraphicsExtractor graphics) {
        this.render(graphics, false);
    }

    /** Draws the plate. The editor preview is drawn even while the module is off so it can be placed. */
    public void render(GuiGraphicsExtractor graphics, boolean editorPreview) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null || (!editorPreview && !this.isEnabled())) {
            return;
        }
        this.ensureLayout(client);
        ItemStack shield = findShield(player);
        State state = this.getState(player);
        boolean showStatus = editorPreview || state != State.NONE || !this.hideWithoutShield;
        int panelHeight = showStatus ? HEIGHT : 0;
        if (!editorPreview && this.showTarget && this.targetVisible(client)) {
            panelHeight += (panelHeight == 0 ? 0 : 3) + 16;
        }
        if (panelHeight == 0) {
            return;
        }
        int drawX;
        int drawY;
        if (this.atDefault() && !editorPreview) {
            int claimW = Math.max(1, Math.round(WIDTH * this.scale));
            int claimH = Math.max(1, Math.round(panelHeight * this.scale));
            if (!HudLayout.claim(HudLayout.SHIELD, claimW, claimH)) {
                return;
            }
            drawX = HudLayout.x(HudLayout.SHIELD);
            drawY = HudLayout.y(HudLayout.SHIELD);
        } else {
            drawX = this.getX(client);
            drawY = this.getY(client);
            if (!editorPreview && !this.atDefault()) {
                HudLayout.obstacle(drawX, drawY,
                    Math.max(1, Math.round(WIDTH * this.scale)),
                    Math.max(1, Math.round(panelHeight * this.scale)));
            }
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(drawX, drawY);
        graphics.pose().scale(this.scale, this.scale);
        int localY = 0;
        if (showStatus) {
            this.drawStatus(graphics, client, 0, localY, shield, editorPreview && state == State.NONE ? State.READY : state);
            localY += HEIGHT + 3;
        }
        if (!editorPreview && this.showTarget) {
            this.drawTargetStatus(graphics, client, 0, localY);
        }
        graphics.pose().popMatrix();
    }

    private boolean targetVisible(Minecraft client) {
        if (!(client.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity target)) {
            return false;
        }
        return !findShield(target).isEmpty();
    }

    private void ensureLayout(Minecraft client) {
        if (this.x >= 0 && this.y >= 0) {
            return;
        }
        // Sentinel until HudLayout places the panel.
        this.x = -1;
        this.y = -1;
    }

    private boolean atDefault() {
        return this.x < 0 || this.y < 0;
    }

    private void drawStatus(GuiGraphicsExtractor graphics, Minecraft client, int x, int y, ItemStack shield,
                            State state) {
        drawPlate(graphics, x, y, WIDTH, HEIGHT, state.getColor());
        if (shield.isEmpty() && this.placeholder == null) {
            this.placeholder = new ItemStack(Items.SHIELD);
        }
        graphics.item(shield.isEmpty() ? this.placeholder : shield, x + 8, y + 4);
        if (shield.isEmpty()) {
            graphics.fill(x + 8, y + 4, x + 24, y + 20, 0xA0141C24);
        }
        graphics.text(client.font, state.getLabel(), x + 29, y + 4, state.getColor(), false);

        int barX = x + 29;
        int barWidth = WIDTH - 37;
        int barY = y + 16;
        graphics.fill(barX, barY, barX + barWidth, barY + 3, HudLayout.trackColor());
        if (state == State.DISABLED) {
            float remaining = client.player.getCooldowns().getCooldownPercent(shield, 0.0F);
            graphics.fill(barX, barY, barX + Math.round(barWidth * remaining), barY + 3, state.getColor());
            String percent = Math.round(remaining * 100.0F) + "%";
            graphics.text(client.font, percent, x + WIDTH - HudLayout.PAD - client.font.width(percent), y + HudLayout.TITLE_Y,
                HudLayout.mutedColor(), false);
        } else if (!shield.isEmpty() && shield.isDamageableItem()) {
            float durability = Math.max(0.0F, (float) (shield.getMaxDamage() - shield.getDamageValue())
                / shield.getMaxDamage());
            int barColor = durability > 0.5F ? 0xFF65D99B : durability > 0.2F ? 0xFFFFC65E : 0xFFFF6574;
            graphics.fill(barX, barY, barX + Math.round(barWidth * durability), barY + 3, barColor);
            String percent = Math.round(durability * 100.0F) + "%";
            graphics.text(client.font, percent, x + WIDTH - HudLayout.PAD - client.font.width(percent), y + HudLayout.TITLE_Y,
                HudLayout.mutedColor(), false);
        }
    }

    /** Shows whether the entity under the crosshair is holding up, or carrying, a shield. */
    private void drawTargetStatus(GuiGraphicsExtractor graphics, Minecraft client, int x, int y) {
        if (!(client.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity target)) {
            return;
        }
        if (findShield(target).isEmpty()) {
            return;
        }
        boolean blocking = target.isBlocking();
        String text = blocking ? "TARGET BLOCKING" : "TARGET SHIELD DOWN";
        int color = blocking ? 0xFFFF6574 : 0xFF65D99B;
        int width = client.font.width(text) + 16;
        drawPlate(graphics, x, y, width, 16, color);
        graphics.text(client.font, text, x + 9, y + 4, color, false);
    }

    private void drawPlate(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int accent) {
        HudLayout.plate(graphics, x, y, width, height, accent);
    }

    private static boolean readBoolean(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }

    private static int readInt(String key, int fallback) {
        try {
            String value = getSavedSetting(key);
            return value == null ? fallback : Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static float readFloat(String key, float fallback) {
        try {
            String value = getSavedSetting(key);
            return value == null ? fallback : Float.parseFloat(value);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
