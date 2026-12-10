package com.example.examplemod.client.module;

import java.util.Arrays;

/** Client-side visibility switches for screen, world, entity, and particle rendering. */
public final class NoRenderModule extends Module {
    public enum Feature {
        HURTCAM("Hurtcam"), FIRE_OVERLAY("Fire Overlay"), PUMPKIN_BLUR("Pumpkin Blur"),
        PORTAL_OVERLAY("Portal Overlay"), VIGNETTE("Vignette"), SPYGLASS_OVERLAY("Spyglass Overlay"),
        BOSS_BARS("Boss Bars"), SCOREBOARD("Scoreboard"), TOTEM_ANIMATION("Totem Animation"),
        POTION_EFFECTS("Potion Effects"), CROSSHAIR("Crosshair"),
        WEATHER("Weather"), FOG("Fog"), SKY("Sky"), CLOUDS("Clouds"), VOID("Void"), UNDERWATER("Underwater"),
        ARMOR_STANDS("Armor Stands"), DROPPED_ITEMS("Dropped Items"), EXPERIENCE_ORBS("Experience Orbs"),
        PAINTINGS("Paintings"), ITEM_FRAMES("Item Frames"), MINECARTS("Minecarts"), BOATS("Boats"),
        ANIMALS("Animals"), MONSTERS("Monsters"), PLAYERS("Players"),
        BLOCK_ENTITIES("Block Entities"), BEACONS("Beacons"), ENCHANTMENT_GLINT("Enchantment Glint"),
        ALL_PARTICLES("All Particles"), EXPLOSIONS("Explosions"), BLOCK_BREAK("Block Break"),
        PORTAL_PARTICLES("Portal Particles"), POTION_PARTICLES("Potion Particles"),
        WATER_LAVA_DRIP("Water/Lava Drip"), CRIT_HIT("Crit/Hit"),
        TOTEM_ENTITY("Totem (Entity)"), SHIELDS("Shields"), ELYTRA("Elytra"), CAPE("Cape"), NAME_TAGS("Name Tags");

        private final String label;
        Feature(String label) { this.label = label; }
        public String label() { return this.label; }
    }

    private final boolean[] hidden = new boolean[Feature.values().length];

    public NoRenderModule() {
        super("NO RENDER", -1, Category.VISUAL);
        for (Feature feature : Feature.values()) {
            this.hidden[feature.ordinal()] = Boolean.parseBoolean(getSavedSetting("no_render_" + feature.name().toLowerCase()));
        }
    }

    public boolean hides(Feature feature) {
        return this.isEnabled() && this.hidden[feature.ordinal()];
    }

    public boolean isHidden(Feature feature) {
        return this.hidden[feature.ordinal()];
    }

    public void toggle(Feature feature) {
        int index = feature.ordinal();
        this.hidden[index] = !this.hidden[index];
        saveSetting("no_render_" + feature.name().toLowerCase(), Boolean.toString(this.hidden[index]));
    }

    public static Feature[] features() {
        return Arrays.copyOf(Feature.values(), Feature.values().length);
    }
}
