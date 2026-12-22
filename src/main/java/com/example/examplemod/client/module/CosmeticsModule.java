package com.example.examplemod.client.module;

import com.example.examplemod.client.cosmetic.CosmeticWardrobe;
import com.example.examplemod.client.cosmetic.TungCosmeticLibrary;

/** Choice indices are shared by the wardrobe previews and the worn models. */
public final class CosmeticsModule extends Module {
    /** Choice index used for "use the images in custom_cosmetics/" instead of a library design. */
    public static final int LOCAL_FILES = -1;

    private boolean capesEnabled = readBoolean("cosmetics_capes", true);
    private boolean shieldsEnabled = readBoolean("cosmetics_shields", true);
    private int capeChoice = readChoice("cosmetics_cape_choice", TungCosmeticLibrary.CAPES.size());
    private int shieldChoice = readChoice("cosmetics_shield_choice", TungCosmeticLibrary.SHIELDS.size());
    private boolean hatsEnabled = readBoolean("cosmetics_hats", false);
    private boolean aurasEnabled = readBoolean("cosmetics_auras", false);
    private final VisualOptions.Option hatTone = VisualOptions.Option.choice("cosmetics_hat_tint", "Hat tint", 0,
        "NATURAL", "JADE", "SAKURA", "MOON", "GOLD");
    private final VisualOptions.Option auraTone = VisualOptions.Option.choice("cosmetics_aura_tint", "Aura tint", 0,
        "NATURAL", "JADE", "SAKURA", "MOON", "GOLD", "SMOKE");
    private final VisualOptions.Option motion = VisualOptions.Option.choice("cosmetics_aura_motion", "Aura motion", 0,
        "NORMAL", "SLOW", "STILL");
    private float lastAge = Float.NaN;
    private final VisualOptions.Option companion = VisualOptions.Option.choice("cosmetics_companion", "Companion", 0,
        "OFF", "DRONE", "CUBE", "JELLY", "CRYSTAL");
    private boolean crowded;
    public String companionName() { return companion.caption(); }
    public void cycleCompanion() { companion.step(1); }
    public int companion() { return crowded ? 0 : companion.index(); }

    public void checkCrowd(net.minecraft.client.Minecraft mc) {
        crowded = false;
        if (!isEnabled() || companion.index()==0 || mc.level == null) return;
        int nearby = 0;
        for (var other : mc.level.players()) {
            if (other != mc.player && other.distanceToSqr(mc.player)<100 && ++nearby>=8) {
                crowded = true;
                break;
            }
        }
    }
    private double animationTime = 19;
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
    public int getHatChoice() { return this.hatChoice; }
    public int getAuraChoice() { return this.auraChoice; }
    public String hatTintName() { return this.hatTone.caption(); }
    public void cycleHatTint() { this.hatTone.step(1); }
    public String auraTintName() { return this.auraTone.caption(); }
    public void cycleAuraTint() { this.auraTone.step(1); }
    public String motionName() { return this.motion.caption(); }
    public void cycleMotion() { this.motion.step(1); }
    public int hatTint() { return tint(this.hatTone.index()); }
    public int auraTint() { return tint(this.auraTone.index()); }

    /** Integrate the speed so changing it does not teleport orbiting parts or reset the wing beat. */
    public float auraTime(float age) {
        float delta = age - lastAge;
        if (delta >= 0 && delta < 40) {
            animationTime += delta * switch (this.motion.index()) { case 1 -> 0.45; case 2 -> 0; default -> 1; };
        }
        lastAge = age;
        return (float) animationTime;
    }

    private static int tint(int index) {
        return switch (index) {
            case 1 -> 0xFF93F8B5;
            case 2 -> 0xFFFF9CCC;
            case 3 -> 0xFFA6C5FF;
            case 4 -> 0xFFFFD076;
            case 5 -> 0xFF9CAAC1;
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

    public void cycleHat(int direction) {
        this.hatChoice = Math.floorMod(this.hatChoice + direction, CosmeticWardrobe.HATS.length);
        saveSetting("cosmetics_hat_choice", Integer.toString(this.hatChoice));
    }

    public void reloadFromSettings() {
        this.hatTone.reload();
        this.auraTone.reload();
        this.motion.reload();
        this.companion.reload();
        this.capesEnabled = readBoolean("cosmetics_capes", true);
        this.shieldsEnabled = readBoolean("cosmetics_shields", true);
        this.capeChoice = readChoice("cosmetics_cape_choice", TungCosmeticLibrary.CAPES.size());
        this.shieldChoice = readChoice("cosmetics_shield_choice", TungCosmeticLibrary.SHIELDS.size());
        this.hatsEnabled = readBoolean("cosmetics_hats", false);
        this.aurasEnabled = readBoolean("cosmetics_auras", false);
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
