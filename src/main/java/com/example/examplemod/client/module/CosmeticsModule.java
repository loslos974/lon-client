package com.example.examplemod.client.module;

import com.example.examplemod.client.cosmetic.CosmeticWardrobe;
import com.example.examplemod.client.cosmetic.TungCosmeticLibrary;

/** Capes, shields, and cosmetic hats and auras. Auras are light around the player only. */
public final class CosmeticsModule extends Module {
    /** Choice index used for "use the images in custom_cosmetics/" instead of a library design. */
    public static final int LOCAL_FILES = -1;

    private boolean capesEnabled = readBoolean("cosmetics_capes", true);
    private boolean shieldsEnabled = readBoolean("cosmetics_shields", true);
    private int capeChoice = readChoice("cosmetics_cape_choice", TungCosmeticLibrary.CAPES.size());
    private int shieldChoice = readChoice("cosmetics_shield_choice", TungCosmeticLibrary.SHIELDS.size());
    private boolean hatsEnabled = readBoolean("cosmetics_hats", false);
    private boolean aurasEnabled = readBoolean("cosmetics_auras", false);
    private boolean glowEnabled = readBoolean("cosmetics_glow", false);
    private final VisualOptions.Option hatTone = VisualOptions.Option.choice("cosmetics_hat_tint", "Hat tint", 0,
        "NATURAL", "JADE", "SAKURA", "MOON", "GOLD");
    private int hatChoice = readIndex("cosmetics_hat_choice", CosmeticWardrobe.HATS.length);
    private int auraChoice = readIndex("cosmetics_aura_choice", CosmeticWardrobe.AURAS.length);

    public CosmeticsModule() {
        super("COSMETICS", -1, Category.VISUAL);
        this.setEnabled(true);
    }

    public boolean areCapesEnabled() { return this.isEnabled() && this.capesEnabled; }
    public boolean areShieldsEnabled() { return this.isEnabled() && this.shieldsEnabled; }
    public boolean isCapeOptionEnabled() { return this.capesEnabled; }
    public boolean isShieldOptionEnabled() { return this.shieldsEnabled; }
    public int getCapeChoice() { return this.capeChoice; }
    public int getShieldChoice() { return this.shieldChoice; }
    public boolean areHatsEnabled() { return this.isEnabled() && this.hatsEnabled; }
    public boolean areAurasEnabled() { return this.isEnabled() && this.aurasEnabled; }
    public boolean isHatOptionEnabled() { return this.hatsEnabled; }
    public boolean isAuraOptionEnabled() { return this.aurasEnabled; }
    public boolean isGlowEnabled() { return this.glowEnabled; }
    public int getHatChoice() { return this.hatChoice; }
    public int getAuraChoice() { return this.auraChoice; }
    public String hatTintName() { return this.hatTone.caption(); }
    public void cycleHatTint() { this.hatTone.step(1); }
    public int hatTint() {
        return switch (this.hatTone.index()) {
            case 1 -> 0xFF93F8B5;
            case 2 -> 0xFFFF9CCC;
            case 3 -> 0xFFA6C5FF;
            case 4 -> 0xFFFFD076;
            default -> 0xFFFFFFFF;
        };
    }

    public String getCapeChoiceName() {
        return this.capeChoice == LOCAL_FILES ? "LOCAL FILES" : TungCosmeticLibrary.CAPES.get(this.capeChoice).name();
    }

    public String getShieldChoiceName() {
        return this.shieldChoice == LOCAL_FILES ? "LOCAL FILES" : TungCosmeticLibrary.SHIELDS.get(this.shieldChoice).name();
    }

    public String getHatChoiceName() {
        return CosmeticWardrobe.HATS[this.hatChoice];
    }

    public String getAuraChoiceName() {
        return CosmeticWardrobe.AURAS[this.auraChoice];
    }

    public void toggleCapes() {
        this.capesEnabled = !this.capesEnabled;
        saveSetting("cosmetics_capes", Boolean.toString(this.capesEnabled));
    }

    public void toggleShields() {
        this.shieldsEnabled = !this.shieldsEnabled;
        saveSetting("cosmetics_shields", Boolean.toString(this.shieldsEnabled));
    }

    public void cycleCape(int direction) {
        this.capeChoice = cycle(this.capeChoice, direction, TungCosmeticLibrary.CAPES.size());
        saveSetting("cosmetics_cape_choice", Integer.toString(this.capeChoice));
    }

    public void cycleShield(int direction) {
        this.shieldChoice = cycle(this.shieldChoice, direction, TungCosmeticLibrary.SHIELDS.size());
        saveSetting("cosmetics_shield_choice", Integer.toString(this.shieldChoice));
    }

    public void toggleHats() {
        this.hatsEnabled = !this.hatsEnabled;
        saveSetting("cosmetics_hats", Boolean.toString(this.hatsEnabled));
    }

    public void toggleAuras() {
        this.aurasEnabled = !this.aurasEnabled;
        saveSetting("cosmetics_auras", Boolean.toString(this.aurasEnabled));
    }

    public void toggleGlow() {
        this.glowEnabled = !this.glowEnabled;
        saveSetting("cosmetics_glow", Boolean.toString(this.glowEnabled));
    }

    public void cycleHat(int direction) {
        this.hatChoice = Math.floorMod(this.hatChoice + direction, CosmeticWardrobe.HATS.length);
        saveSetting("cosmetics_hat_choice", Integer.toString(this.hatChoice));
    }

    public void reloadFromSettings() {
        this.hatTone.reload();
        this.capesEnabled = readBoolean("cosmetics_capes", true);
        this.shieldsEnabled = readBoolean("cosmetics_shields", true);
        this.capeChoice = readChoice("cosmetics_cape_choice", TungCosmeticLibrary.CAPES.size());
        this.shieldChoice = readChoice("cosmetics_shield_choice", TungCosmeticLibrary.SHIELDS.size());
        this.hatsEnabled = readBoolean("cosmetics_hats", false);
        this.aurasEnabled = readBoolean("cosmetics_auras", false);
        this.glowEnabled = readBoolean("cosmetics_glow", false);
        this.hatChoice = readIndex("cosmetics_hat_choice", CosmeticWardrobe.HATS.length);
        this.auraChoice = readIndex("cosmetics_aura_choice", CosmeticWardrobe.AURAS.length);
    }

    public void cycleAura(int direction) {
        this.auraChoice = Math.floorMod(this.auraChoice + direction, CosmeticWardrobe.AURAS.length);
        saveSetting("cosmetics_aura_choice", Integer.toString(this.auraChoice));
    }

    /** Steps through LOCAL_FILES followed by every library design, wrapping at both ends. */
    private static int cycle(int current, int direction, int designCount) {
        return Math.floorMod(current + 1 + Integer.signum(direction), designCount + 1) - 1;
    }

    private static boolean readBoolean(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }

    private static int readIndex(String key, int count) {
        String value = getSavedSetting(key);
        if (value == null) {
            return 0;
        }
        try {
            return Math.floorMod(Integer.parseInt(value), count);
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private static int readChoice(String key, int designCount) {
        String value = getSavedSetting(key);
        if (value == null) {
            return LOCAL_FILES;
        }
        try {
            return Math.max(LOCAL_FILES, Math.min(designCount - 1, Integer.parseInt(value)));
        } catch (NumberFormatException ignored) {
            return LOCAL_FILES;
        }
    }
}
