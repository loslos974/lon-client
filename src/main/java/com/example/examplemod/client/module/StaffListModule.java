package com.example.examplemod.client.module;

import com.example.examplemod.client.ClickGuiScreen;
import com.example.examplemod.client.Notice;
import com.example.examplemod.client.donut.StaffMatcher;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Lists tab-list staff and keeps a nearby one on screen after they drop off the tab. */
public final class StaffListModule extends Module {

    private final StaffMatcher matcher = new StaffMatcher();
    private final Map<UUID, Staff> staff = new HashMap<>();
    private final List<Staff> rows = new ArrayList<>();
    private boolean chatAlerts = true;

    public StaffListModule() {
        super("STAFF LIST", -1, Category.DONUT);
        this.chatAlerts = !"false".equals(getSavedSetting("staff_chat"));
    }

    public boolean chatAlerts() {
        return this.chatAlerts;
    }

    public void toggleChatAlerts() {
        this.chatAlerts = !this.chatAlerts;
        saveSetting("staff_chat", Boolean.toString(this.chatAlerts));
    }

    public void tick(Minecraft client) {
        if (!this.isEnabled() || client.player == null || client.level == null || client.getConnection() == null) {
            this.staff.clear();
            this.rows.clear();
            return;
        }
        for (Staff entry : this.staff.values()) {
            entry.onTab = false;
            entry.inWorld = false;
            entry.distance = -1.0F;
        }
        for (PlayerInfo info : client.getConnection().getOnlinePlayers()) {
            if (info.getProfile() == null || info.getProfile().id().equals(client.player.getUUID())) {
                continue;
            }
            String name = info.getProfile().name();
            String tab = display(info);
            String team = teamText(client, name);
            StaffMatcher.Match match = this.matcher.match(name, tab, team);
            if (match == null) {
                continue;
            }
            boolean spectator = info.getGameMode() == net.minecraft.world.level.GameType.SPECTATOR;
            Staff entry = this.staff.computeIfAbsent(info.getProfile().id(), Staff::new);
            boolean fresh = entry.name.isEmpty();
            entry.name = name;
            entry.rank = match.rank();
            entry.seniority = match.seniority();
            entry.onTab = true;
            entry.spectator = spectator;
            entry.missingTicks = 0;
            if (fresh && this.chatAlerts) {
                Notice.show(entry.rank + " " + entry.name + " is on the tab");
            }
        }
        for (Player other : client.level.players()) {
            Staff entry = this.staff.get(other.getUUID());
            if (entry == null) {
                continue;
            }
            entry.inWorld = true;
            entry.distance = other.distanceTo(client.player);
            entry.wasClose = entry.distance < 160.0F;
        }
        this.rows.clear();
        this.staff.entrySet().removeIf(pair -> {
            Staff entry = pair.getValue();
            if (!entry.onTab) {
                entry.missingTicks++;
                if (entry.wasClose && entry.missingTicks == 1 && this.chatAlerts) {
                    Notice.show(entry.rank + " " + entry.name + " left the tab nearby");
                }
            }
            boolean keep = entry.onTab || (entry.wasClose && entry.missingTicks < 200);
            if (keep) {
                this.rows.add(entry);
            }
            return !keep;
        });
        this.rows.sort(Comparator.comparingInt((Staff entry) -> entry.seniority).thenComparing(entry -> entry.name));
    }

    public void renderHud(GuiGraphicsExtractor graphics) {
        Minecraft client = Minecraft.getInstance();
        if (!this.isEnabled() || client.gui.screen() != null || this.rows.isEmpty() || client.font == null) {
            return;
        }
        int width = client.font.width("STAFF");
        List<String> lines = new ArrayList<>();
        for (Staff entry : this.rows) {
            String state = entry.onTab ? (entry.spectator ? "SPEC" : (entry.distance >= 0.0F ? Math.round(entry.distance) + "m" : "TAB")) : "VANISHED";
            String line = entry.rank + "  " + entry.name + "  " + state;
            lines.add(line);
            width = Math.max(width, client.font.width(line));
        }
        width += 16;
        int height = 16 + lines.size() * 11;
        int x = Math.max(4, client.getWindow().getGuiScaledWidth() - width - 6);
        int y = 6;
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        ClickGuiScreen.drawStyledPlate(graphics, 0, 0, width, height, 0xFFE7C07A);
        graphics.text(client.font, "STAFF", 8, 4, ClickGuiScreen.hudTextColor(), true);
        for (int index = 0; index < lines.size(); index++) {
            Staff entry = this.rows.get(index);
            int color = entry.onTab ? ClickGuiScreen.hudTextColor() : 0xFFFF8D8D;
            graphics.text(client.font, lines.get(index), 8, 16 + index * 11, color, false);
        }
        graphics.pose().popMatrix();
    }

    private static String display(PlayerInfo info) {
        Component tab = info.getTabListDisplayName();
        return tab == null ? info.getProfile().name() : tab.getString();
    }

    private static String teamText(Minecraft client, String name) {
        PlayerTeam team = client.level.getScoreboard().getPlayersTeam(name);
        if (team == null) {
            return "";
        }
        String prefix = team.getPlayerPrefix() == null ? "" : team.getPlayerPrefix().getString();
        String suffix = team.getPlayerSuffix() == null ? "" : team.getPlayerSuffix().getString();
        return prefix + " " + team.getName() + " " + suffix;
    }

    private static final class Staff {
        private final UUID id;
        private String name = "";
        private String rank = "";
        private int seniority;
        private boolean onTab;
        private boolean inWorld;
        private boolean spectator;
        private boolean wasClose;
        private int missingTicks;
        private float distance = -1.0F;

        private Staff(UUID id) {
            this.id = id;
        }
    }
}
