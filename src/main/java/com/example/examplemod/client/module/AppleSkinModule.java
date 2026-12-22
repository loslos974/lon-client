package com.example.examplemod.client.module;

import com.example.examplemod.client.HudLayout;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

/** AppleSkin-style food and saturation information implemented for current Fabric APIs. */
public final class AppleSkinModule extends Module {

    private boolean saturationDisplay = true;
    private boolean heldFoodPreview = true;
    private boolean foodTooltip = true;

    public AppleSkinModule() {
        super("APPLE SKIN");
        this.setEnabled(true);
        String saturationSetting = getSavedSetting("appleskin_saturation");
        String previewSetting = getSavedSetting("appleskin_preview");
        String tooltipSetting = getSavedSetting("appleskin_tooltip");
        if (saturationSetting != null) this.saturationDisplay = Boolean.parseBoolean(saturationSetting);
        if (previewSetting != null) this.heldFoodPreview = Boolean.parseBoolean(previewSetting);
        if (tooltipSetting != null) this.foodTooltip = Boolean.parseBoolean(tooltipSetting);
    }

    public boolean isSaturationDisplayEnabled() {
        return this.saturationDisplay;
    }

    public boolean isHeldFoodPreviewEnabled() {
        return this.heldFoodPreview;
    }

    public boolean isFoodTooltipEnabled() {
        return this.foodTooltip;
    }

    public void toggleSaturationDisplay() {
        this.saturationDisplay = !this.saturationDisplay;
        saveSetting("appleskin_saturation", Boolean.toString(this.saturationDisplay));
    }

    public void toggleHeldFoodPreview() {
        this.heldFoodPreview = !this.heldFoodPreview;
        saveSetting("appleskin_preview", Boolean.toString(this.heldFoodPreview));
    }

    public void toggleFoodTooltip() {
        this.foodTooltip = !this.foodTooltip;
        saveSetting("appleskin_tooltip", Boolean.toString(this.foodTooltip));
    }

    public void registerTooltip() {
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            if (!this.isEnabled() || !this.foodTooltip) {
                return;
            }
            FoodProperties food = stack.get(DataComponents.FOOD);
            if (food != null) {
                lines.add(Component.literal("Food: +" + food.nutrition()));
                lines.add(Component.literal(String.format(java.util.Locale.ROOT,
                    "Saturation: +%.1f", food.nutrition() * food.saturation() * 2.0F)));
            }
        });
    }

    public String getHudText(Minecraft client, boolean preview) {
        StringBuilder text = new StringBuilder();
        if (this.saturationDisplay) {
            float saturation = preview || client.player == null ? 4.5F
                : client.player.getFoodData().getSaturationLevel();
            text.append(String.format(java.util.Locale.ROOT, "SAT %.1f", saturation));
        }
        if (this.heldFoodPreview) {
            FoodProperties food = preview || client.player == null ? null
                : client.player.getMainHandItem().get(DataComponents.FOOD);
            if (food != null) {
                int gainedFood = Math.min(food.nutrition(), 20 - client.player.getFoodData().getFoodLevel());
                float currentSaturation = client.player.getFoodData().getSaturationLevel();
                float gainedSaturation = Math.max(0.0F, Math.min(
                    client.player.getFoodData().getFoodLevel() + gainedFood,
                    currentSaturation + food.nutrition() * food.saturation() * 2.0F) - currentSaturation);
                text.append(text.isEmpty() ? "" : "  ·  ");
                text.append(String.format(java.util.Locale.ROOT, "+%d FOOD  +%.1f SAT", gainedFood, gainedSaturation));
            } else if (preview) {
                text.append(text.isEmpty() ? "" : "  ·  ").append("+4 FOOD  +7.0 SAT");
            }
        }
        return text.isEmpty() ? "FOOD INFO OFF" : text.toString();
    }

    public int getHudWidth(Minecraft client, boolean preview) {
        return client.font.width(this.getHudText(client, preview)) + 16;
    }

    public int getHudHeight() {
        return 22;
    }

    public void drawHudElement(GuiGraphicsExtractor graphics, Minecraft client, int x, int y,
                               float scale, boolean preview) {
        if (!this.isEnabled() && !preview) {
            return;
        }
        String text = this.getHudText(client, preview);
        int width = client.font.width(text) + 16;
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);
        HudLayout.plate(graphics, 0, 0, width, this.getHudHeight(), 0xFFB9DD77);
        graphics.text(client.font, text, HudLayout.PAD, HudLayout.SINGLE_Y + 2, HudLayout.textColor(), true);
        if (this.saturationDisplay) {
            float saturation = preview || client.player == null ? 4.5F : client.player.getFoodData().getSaturationLevel();
            int barWidth = Math.max(8, width - 16);
            graphics.fill(8, 18, 8 + barWidth, 20, HudLayout.trackColor());
            graphics.fill(8, 18, 8 + Math.round(barWidth * Math.max(0.0F, Math.min(1.0F, saturation / 20.0F))),
                20, 0xFFB9DD77);
        }
        graphics.pose().popMatrix();
    }
}
