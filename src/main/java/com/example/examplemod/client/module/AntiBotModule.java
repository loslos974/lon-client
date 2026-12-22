package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Conservative player validation based on the Autism Client AntiBot behavior. */
public final class AntiBotModule extends Module {
    private static final int PROFILE_GRACE_TICKS = 40;
    private static final int GROUND_VIOLATION_LIMIT = 10;
    private static final int CACHE_LIMIT = 4096;

    private final Set<UUID> confirmedBots = new HashSet<>();
    private final Set<Integer> duplicateNameIds = new HashSet<>();
    private final Map<Integer, Integer> groundViolations = new HashMap<>();
    private Object cachedLevel;
    private int cachedPlayerCount = -1;
    private Mode mode = readMode();

    public AntiBotModule() {
        super("ANTI BOT", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN, Category.COMBAT);
    }

    public Mode mode() {
        return this.mode;
    }

    public void cycleMode() {
        this.mode = this.mode == Mode.CONSERVATIVE ? Mode.AGGRESSIVE : Mode.CONSERVATIVE;
        saveSetting("antibot_mode", this.mode.name());
        reset();
    }

    /** Rebuilds tick-based checks once per client tick instead of scanning in each render frame. */
    public void tick() {
        Minecraft client = Minecraft.getInstance();
        if (!isEnabled() || client.level == null || client.player == null) {
            reset();
            return;
        }
        rebuildDuplicates(client);
        if (this.mode == Mode.AGGRESSIVE) {
            updateGroundViolations(client);
        } else {
            this.groundViolations.clear();
        }
    }

    public boolean ignores(Entity entity) {
        if (!isEnabled() || !(entity instanceof Player player)) {
            return false;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null || player == client.player) {
            return false;
        }

        UUID uuid = player.getUUID();
        if (this.confirmedBots.contains(uuid)) {
            return true;
        }

        if (duplicateIds(client).contains(player.getId())
            || !validProfileName(player)
            || Math.abs(player.getXRot()) > 90.0f
            || this.mode == Mode.AGGRESSIVE
                && this.groundViolations.getOrDefault(player.getId(), 0) >= GROUND_VIOLATION_LIMIT) {
            confirm(uuid);
            return true;
        }

        ClientPacketListener connection = client.getConnection();
        return player.tickCount >= PROFILE_GRACE_TICKS
            && connection != null
            && connection.getPlayerInfo(uuid) == null;
    }

    private Set<Integer> duplicateIds(Minecraft client) {
        if (this.cachedLevel != client.level || this.cachedPlayerCount != client.level.players().size()) {
            rebuildDuplicates(client);
        }
        return this.duplicateNameIds;
    }

    private void rebuildDuplicates(Minecraft client) {
        this.duplicateNameIds.clear();
        Map<String, Player> seen = new HashMap<>();
        for (Player player : client.level.players()) {
            String name = player.getGameProfile() == null ? null : player.getGameProfile().name();
            if (name == null) {
                continue;
            }
            String key = name.toLowerCase(Locale.ROOT);
            Player previous = seen.putIfAbsent(key, player);
            if (previous != null && !previous.getUUID().equals(player.getUUID())) {
                this.duplicateNameIds.add(previous.getId());
                this.duplicateNameIds.add(player.getId());
            }
        }
        this.cachedLevel = client.level;
        this.cachedPlayerCount = client.level.players().size();
    }

    private void updateGroundViolations(Minecraft client) {
        Set<Integer> present = new HashSet<>();
        for (Player player : client.level.players()) {
            if (player == client.player) {
                continue;
            }
            int id = player.getId();
            present.add(id);
            int violations = this.groundViolations.getOrDefault(id, 0);
            if (player.onGround() && player.yOld != player.getY()) {
                this.groundViolations.put(id, violations + 1);
            } else if (!player.onGround() && violations > 0) {
                int decayed = violations / 2;
                if (decayed == 0) {
                    this.groundViolations.remove(id);
                } else {
                    this.groundViolations.put(id, decayed);
                }
            }
        }
        this.groundViolations.keySet().retainAll(present);
    }

    private void confirm(UUID uuid) {
        if (this.confirmedBots.size() >= CACHE_LIMIT) {
            this.confirmedBots.clear();
        }
        this.confirmedBots.add(uuid);
    }

    private static boolean validProfileName(Player player) {
        if (player.getGameProfile() == null) {
            return false;
        }
        String name = player.getGameProfile().name();
        return name != null && VALID_NAME.matcher(name).matches();
    }

    private static final java.util.regex.Pattern VALID_NAME = java.util.regex.Pattern.compile("[A-Za-z0-9_]{1,16}");

    private void reset() {
        this.confirmedBots.clear();
        this.duplicateNameIds.clear();
        this.groundViolations.clear();
        this.cachedLevel = null;
        this.cachedPlayerCount = -1;
    }

    private static Mode readMode() {
        String value = getSavedSetting("antibot_mode");
        return "AGGRESSIVE".equalsIgnoreCase(value) ? Mode.AGGRESSIVE : Mode.CONSERVATIVE;
    }

    @Override
    public String panelNote() {
        return "Filters duplicate names, invalid profiles, impossible pitch, and missing tab entries.";
    }

    public enum Mode {
        CONSERVATIVE,
        AGGRESSIVE
    }
}
