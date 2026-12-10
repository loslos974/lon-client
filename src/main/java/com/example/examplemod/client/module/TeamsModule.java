package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.scores.Team;

/** When on, combat targeting skips players on your scoreboard team. */
public final class TeamsModule extends Module {
    private boolean nameColor = readBool("teams_name_color", true);
    private boolean autoTeams = readBool("teams_auto_teams", true);
    private boolean helmetColor = readBool("teams_helmet_color", true);

    public TeamsModule() {
        super("TEAMS", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN, Category.COMBAT);
    }

    public boolean usesNameColor() {
        return this.nameColor;
    }

    public void toggleNameColor() {
        this.nameColor = !this.nameColor;
        saveSetting("teams_name_color", Boolean.toString(this.nameColor));
    }

    public boolean usesAutoTeams() {
        return this.autoTeams;
    }

    public void toggleAutoTeams() {
        this.autoTeams = !this.autoTeams;
        saveSetting("teams_auto_teams", Boolean.toString(this.autoTeams));
    }

    public boolean usesHelmetColor() {
        return this.helmetColor;
    }

    public void toggleHelmetColor() {
        this.helmetColor = !this.helmetColor;
        saveSetting("teams_helmet_color", Boolean.toString(this.helmetColor));
    }

    public boolean isTeammate(Entity entity) {
        if (!this.isEnabled() || !(entity instanceof Player other)) {
            return false;
        }
        Minecraft client = Minecraft.getInstance();
        Player self = client.player;
        if (self == null || other == self) {
            return false;
        }
        Team mine = self.getTeam();
        Team theirs = other.getTeam();
        if (mine != null && theirs != null && mine.getName().equals(theirs.getName())) {
            return true;
        }
        if (this.autoTeams && self.isAlliedTo(other)) {
            return true;
        }
        if (this.nameColor) {
            String mineColor = teamColor(mine);
            String theirColor = teamColor(theirs);
            if (mineColor != null && mineColor.equals(theirColor)) {
                return true;
            }
            Integer mineStyle = styleColor(self.getDisplayName());
            Integer theirStyle = styleColor(other.getDisplayName());
            if (mineStyle != null && mineStyle.equals(theirStyle)) {
                return true;
            }
        }
        if (!this.helmetColor) {
            return false;
        }
        Integer mineHelmet = dyedHelmetColor(self);
        Integer theirHelmet = dyedHelmetColor(other);
        return mineHelmet != null && mineHelmet.equals(theirHelmet);
    }

    private static Integer dyedHelmetColor(Player player) {
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        if (helmet == null || helmet.isEmpty()) {
            return null;
        }
        var color = helmet.get(net.minecraft.core.component.DataComponents.DYED_COLOR);
        return color == null ? null : color.rgb() & 0xFFFFFF;
    }

    private static String teamColor(Team team) {
        if (team == null || team.getColor().isEmpty()) {
            return null;
        }
        return team.getColor().get().toString();
    }

    private static Integer styleColor(Component component) {
        if (component == null) {
            return null;
        }
        TextColor color = component.getStyle().getColor();
        if (color != null) {
            return color.getValue();
        }
        for (Component sibling : component.getSiblings()) {
            Integer nested = styleColor(sibling);
            if (nested != null) {
                return nested;
            }
        }
        return null;
    }

    private static boolean readBool(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }
}
