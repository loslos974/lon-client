package com.example.examplemod.client;

import com.example.examplemod.client.module.Module;
import com.example.examplemod.client.module.Setting;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

import static com.example.examplemod.client.module.ModuleManager.*;

/** Separate 1.21.11 profiles, with global friends and per-kit HUD anchors. */
public final class ClientProfiles {
    public static final String[] NAMES = {"Duel", "Crystal", "Mace"};
    public static final int[] COLORS = {0xff80efd1, 0xff87baff, 0xffb69bff, 0xffff90bc, 0xffffb474, 0xffe3ec78};
    private static final Logger LOG = LoggerFactory.getLogger("Lon 11");
    private final Properties data = new Properties();
    private final Map<Module, Anchor> anchors = new HashMap<>();
    private final Map<UUID, String> friends = new LinkedHashMap<>();
    private final Path file;
    private int active, color, guiScale = 100;
    private boolean dirty;
    private long saveAfter;

    public record Anchor(float x, float y) {
        public Anchor {
            x = Float.isFinite(x) ? Math.clamp(x, 0f, 1f) : 0f;
            y = Float.isFinite(y) ? Math.clamp(y, 0f, 1f) : 0f;
        }
    }

    public ClientProfiles(Path file) { this.file = file; }

    public void load() {
        if (Files.isRegularFile(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                data.load(in);
            } catch (IOException | IllegalArgumentException badFile) {
                LOG.warn("Could not read {}. Keeping a backup before a new save.", file, badFile);
                data.clear();
                try {
                    Files.copy(file, file.resolveSibling(file.getFileName() + "." + System.currentTimeMillis() + ".bak"));
                } catch (IOException e) {
                    LOG.warn("Could not back up settings", e);
                }
            }
        }
        friends.clear();
        for (String key : data.stringPropertyNames()) {
            if (key.startsWith("friend.")) {
                try { friends.put(UUID.fromString(key.substring(7)), data.getProperty(key)); }
                catch (IllegalArgumentException ignored) { /* Ignore a single damaged entry. */ }
            }
        }
        active = Math.clamp(integer("profile", 0), 0, NAMES.length - 1);
        guiScale = Math.clamp(integer("guiScale", 100), 75, 135);
        readKit();
    }

    private int integer(String key, int fallback) {
        try { return Integer.parseInt(data.getProperty(key)); }
        catch (NumberFormatException ignored) { return fallback; }
    }
    private boolean bool(String key, boolean fallback) {
        return switch (data.getProperty(key, "")) {
            case "true" -> true;
            case "false" -> false;
            default -> fallback;
        };
    }
    private String prefix() { return "kit." + active + "."; }
    private boolean defaultFavorite(Module module) {
        if (module == KEY_PEARL || module == AUTO_TOTEM || module == TARGET) return true;
        return switch (active) {
            case 1 -> module == CRYSTAL_MACRO || module == ANCHOR_MACRO || module == CRYSTAL_AURA || module == ANCHOR_AURA;
            case 2 -> module == MACE_SWAP || module == ELYTRA_SWAP || module == KEY_WIND || module == LUNGE_SWAP;
            default -> module == AIM_ASSIST || module == TRIGGER_BOT || module == SHIELD_BREAKER || module == W_TAP;
        };
    }

    private void readKit() {
        String prefix = prefix();
        color = Math.clamp(integer(prefix + "accent", active), 0, COLORS.length - 1);
        anchors.clear();
        for (Module m : MODULES) {
            String path = prefix + m.id + ".";
            m.setEnabled(bool(path + "enabled", m.defaultOn));
            m.setFavorite(bool(path + "favorite", defaultFavorite(m)));
            int key = integer(path + "key", m.defaultKey);
            m.setKeyCode(Module.validKey(key) ? key : m.defaultKey);
            for (Setting s : m.settings) s.set(integer(path + s.label, s.initial));
            int x = integer(path + "x", -1), y = integer(path + "y", -1);
            if (x >= 0 && y >= 0) anchors.put(m, new Anchor(x / 10000f, y / 10000f));
        }
        // Earlier builds saved the one-shot macro as armed by default. Do not activate a held macro on migration.
        if (!data.containsKey(prefix+"crystal_macro.Break delay")) CRYSTAL_MACRO.setEnabled(false);
        if (!data.containsKey(prefix+"anchor_macro.Mode")) ANCHOR_MACRO.setEnabled(false);
        if (!data.containsKey(prefix+"auto_mace.Look ahead") && !AUTO_MACE.isEnabled()) {
            for(var setting:AUTO_MACE.settings)if(setting.label.equals("Auto aim") || setting.label.equals("Aim FOV")
                    || setting.label.equals("Turn speed"))setting.set(setting.initial);
        }
        exclusive(null);
        if (INVENTORY_TOTEM.isEnabled()) AUTO_TOTEM.setEnabled(false);
    }

    private void put(String key, Object value) { data.setProperty(key, value.toString()); }

    private void storeKit() {
        String prefix = prefix();
        put("profile", active);
        put("guiScale", guiScale);
        put(prefix + "accent", color);
        for (Module m : MODULES) {
            String path = prefix + m.id + ".";
            put(path + "enabled", m.isEnabled());
            put(path + "favorite", m.isFavorite());
            put(path + "key", m.getKeyCode());
            for (Setting s : m.settings) put(path + s.label, s.get());
            Anchor anchor = anchors.get(m);
            if (anchor == null) {
                data.remove(path + "x");
                data.remove(path + "y");
            } else {
                put(path + "x", Math.round(anchor.x * 10000));
                put(path + "y", Math.round(anchor.y * 10000));
            }
        }
    }

    public int index() { return active; }
    public String name() { return NAMES[active]; }
    public void select(int index) {
        if (index == active || index < 0 || index >= NAMES.length) return;
        storeKit();
        active = index;
        readKit();
        changed();
    }
    public void resetKit() {
        String prefix = prefix();
        data.keySet().removeIf(k -> k.toString().startsWith(prefix));
        readKit();
        changed();
    }
    public void setColor(int index) { color = Math.clamp(index, 0, COLORS.length - 1); changed(); }
    String kitValue(String key) { return data.getProperty(prefix()+key,""); }
    void kitValue(String key,String value) { put(prefix()+key,value); changed(); }
    public int color() {
        return switch(HUD_STYLE.value("Style")) {
            case 1 -> 0xff3dff78;
            case 2 -> 0xff0038b8;
            case 3 -> 0xff77d8ff;
            default -> COLORS[color];
        };
    }
    public int guiScale() { return guiScale; }
    public void resize(int percent) { guiScale = Math.clamp(percent, 75, 135); changed(); }
    public Anchor anchor(Module widget) { return anchors.get(widget); }
    public void position(Module widget, float x, float y) { anchors.put(widget, new Anchor(x, y)); changed(); }
    public void resetPositions() { anchors.clear(); changed(); }
    public Map<UUID, String> friends() { return java.util.Collections.unmodifiableMap(friends); }
    public boolean isFriend(UUID uuid) { return friends.containsKey(uuid); }
    public boolean toggleFriend(UUID uuid, String name) {
        changed();
        if (friends.remove(uuid) != null) {
            data.remove("friend." + uuid);
            return false;
        }
        friends.put(uuid, name);
        put("friend." + uuid, name);
        return true;
    }
    public Module bind(Module module, int code) {
        if (!Module.validKey(code)) return null;
        Module replaced = null;
        for (Module other : MODULES) {
            if (code >= 0 && other != module && other.getKeyCode() == code) {
                other.setKeyCode(-1);
                replaced = other;
            }
        }
        module.setKeyCode(code);
        changed();
        return replaced;
    }

    public void changed() { dirty = true; saveAfter = System.nanoTime() + 350_000_000L; }
    public void tick() { if (dirty && System.nanoTime() >= saveAfter) flush(); }

    public void flush() {
        if (!dirty) return;
        storeKit();
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            try (OutputStream out = Files.newOutputStream(tmp)) {
                data.store(out, "Lon 11 - PvP profiles");
            }
            try { Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException e) { Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING); }
            dirty = false;
        } catch (IOException e) {
            LOG.warn("Could not save {}", file, e);
            saveAfter = System.nanoTime() + 10_000_000_000L;
        }
    }
}
