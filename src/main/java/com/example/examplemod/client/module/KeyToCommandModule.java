package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;

/** Sends the configured text when its assigned key is pressed: slash-prefixed text is a command. */
public final class KeyToCommandModule extends Module {

    private String command = "";

    public KeyToCommandModule() {
        super("CHAT KEY", -1, Category.MISC);
        String legacyKey = getSavedKeybind("KEY TO COMMAND");
        if (legacyKey != null) {
            if (this.getKeyCode() < 0) {
                try {
                    this.setKeyCode(Integer.parseInt(legacyKey));
                } catch (NumberFormatException ignored) {
                }
            }
            clearSavedKeybind("KEY TO COMMAND");
        }
        this.command = getSavedSetting("key_command");
        if (this.command == null) {
            this.command = "";
        }
        this.setEnabled(true);
    }

    public String getCommand() {
        return this.command;
    }

    public void setCommand(String command) {
        String normalized = command == null ? "" : command.strip();
        this.command = normalized.length() > 128 ? normalized.substring(0, 128) : normalized;
        saveSetting("key_command", this.command);
    }

    @Override
    public boolean isActionBind() {
        return true;
    }

    @Override
    public void runKeyAction() {
        this.sendConfiguredText();
    }

    public void sendConfiguredText() {
        if (!this.isEnabled() || this.command.isBlank()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.gui.screen() != null) {
            return;
        }
        if (this.command.startsWith("/")) {
            String commandToSend = this.command.substring(1).stripLeading();
            if (!commandToSend.isBlank()) {
                client.player.connection.sendCommand(commandToSend);
            }
        } else {
            client.player.connection.sendChat(this.command);
        }
    }
}
