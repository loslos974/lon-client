package com.example.examplemod.client.module;

import com.example.examplemod.client.HudLayout;
import com.example.examplemod.client.Notice;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Watches the tab list against players that are actually in the world.
 * Someone who was close and then disappears from both is kept on the list for a few seconds.
 */
public final class AntiVanishModule extends Module {

    private final Map<UUID, Tracked> tracked = new HashMap<>();
    private final List<Tracked> rows = new ArrayList<>();
    private final List<String> lines = new ArrayList<>();
    private int textWidth;
    private boolean chatAlerts = true;

    public AntiVanishModule() {
        super("ANTI VANISH", -1, Category.DONUT);
        this.chatAlerts = !"false".equals(getSavedSetting("vanish_chat"));
    }

    public boolean chatAlerts() {
        return this.chatAlerts;
    }

    public void toggleChatAlerts() {
        this.chatAlerts = !this.chatAlerts;
        saveSetting("vanish_chat", Boolean.toString(this.chatAlerts));
    }

    public void tick(Minecraft client) {
        if (!this.isEnabled() || client.player == null || client.level == null || client.getConnection() == null) {
            this.tracked.clear();
            this.rows.clear();
            this.lines.clear();
            return;
        }
        for (Tracked entry : this.tracked.values()) {
            entry.onTab = false;
            entry.inWorld = false;
        }
        for (PlayerInfo info : client.getConnection().getOnlinePlayers()) {
            if (info.getProfile() == null || info.getProfile().id().equals(client.player.getUUID())) {
                continue;
            }
            Tracked entry = this.tracked.computeIfAbsent(info.getProfile().id(), id -> new Tracked(info.getProfile().name()));
            entry.name = info.getProfile().name();
            entry.onTab = true;
            entry.spectator = info.getGameMode() == GameType.SPECTATOR;
            entry.missingTicks = 0;
        }
        for (Player other : client.level.players()) {
            if (other == client.player) {
                continue;
            }
            Tracked entry = this.tracked.computeIfAbsent(other.getUUID(), id -> new Tracked(other.getGameProfile().name()));
            entry.name = other.getGameProfile().name();
            entry.inWorld = true;
            entry.distance = other.distanceTo(client.player);
            entry.wasClose = entry.distance < 96.0F;
            PlayerInfo info = client.getConnection().getPlayerInfo(other.getUUID());
            entry.onTab = info != null;
        }
        this.rows.clear();
        this.tracked.values().removeIf(entry -> {
            if (entry.onTab && entry.inWorld && !entry.spectator) {
                entry.alerted = false;
                entry.reason = "";
                return false;
            }
            if (!entry.onTab && !entry.inWorld) {
                entry.missingTicks++;
            }
            String reason = reason(entry);
            if (reason.isEmpty()) {
                return entry.missingTicks > 40;
            }
            if (!reason.equals(entry.reason)) {
                entry.reason = reason;
                entry.alerted = false;
            }
            if (!entry.alerted && this.chatAlerts) {
                entry.alerted = true;
                Notice.show(entry.name + " " + reason);
            }
            this.rows.add(entry);
            return false;
        });
        this.rebuildLines(client);
    }

    public void renderHud(GuiGraphicsExtractor graphics) {
        Minecraft client = Minecraft.getInstance();
        if (!this.isEnabled() || client.gui.screen() != null || this.rows.isEmpty() || client.font == null) {
            return;
        }
        int count = this.lines.size();
        if (count == 0) {
            return;
        }
        int width = HudLayout.panelWidth(Math.max(this.textWidth, client.font.width("VANISH")));
        int height = HudLayout.titledHeight(count);
        if (!HudLayout.claim(HudLayout.VANISH, width, height)) {
            return;
        }
        int x = HudLayout.x(HudLayout.VANISH);
        int y = HudLayout.y(HudLayout.VANISH);
        HudLayout.titledPlate(graphics, client.font, x, y, width, height, "VANISH", 0xFFFF8D8D);
        for (int index = 0; index < count; index++) {
            HudLayout.line(graphics, client.font, this.lines.get(index), x, y, index, HudLayout.textColor());
        }
    }

    /** Panel text follows the 20 Hz tab scan instead of being rebuilt for every frame. */
    private void rebuildLines(Minecraft client) {
        this.lines.clear();
        this.textWidth = 0;
        if (client.font == null) {
            return;
        }
        for (Tracked entry : this.rows) {
            String line = entry.name + "  " + entry.reason;
            this.lines.add(line);
            this.textWidth = Math.max(this.textWidth, client.font.width(line));
        }
    }

    private static String reason(Tracked entry) {
        if (entry.inWorld && !entry.onTab) {
            return "hidden from tab";
        }
        if (entry.onTab && entry.spectator && !entry.inWorld) {
            return "spectator";
        }
        if (!entry.onTab && !entry.inWorld && entry.wasClose && entry.missingTicks < 200) {
            return "left nearby";
        }
        return "";
    }

    private static final class Tracked {
        private String name;
        private boolean onTab;
        private boolean inWorld;
        private boolean spectator;
        private boolean wasClose;
        private boolean alerted;
        private int missingTicks;
        private float distance = -1.0F;
        private String reason = "";

        private Tracked(String name) {
            this.name = name;
        }
    }
}
