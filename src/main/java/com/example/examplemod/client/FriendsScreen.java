package com.example.examplemod.client;

import com.example.examplemod.client.friends.Friends;
import com.example.examplemod.client.friends.FriendStore;
import com.example.examplemod.client.friends.PlayerNames;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** Friends are Minecraft usernames. Offline-mode names work the same way. */
public final class FriendsScreen extends Screen {

    private final Screen parent;
    private EditBox usernameField;
    private EditBox nicknameField;
    private EditBox messageField;
    private int selected = -1;
    private String note = "";
    private int listTop;

    public FriendsScreen(Screen parent) {
        super(Component.literal("Friends"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 180;
        this.usernameField = new EditBox(this.font, left, 52, 140, 18, Component.literal("username"));
        this.usernameField.setHint(Component.literal("username"));
        this.usernameField.setMaxLength(16);
        this.nicknameField = new EditBox(this.font, left + 146, 52, 120, 18, Component.literal("nickname"));
        this.nicknameField.setHint(Component.literal("nickname"));
        this.nicknameField.setMaxLength(32);
        this.messageField = new EditBox(this.font, left, this.height - 46, 250, 18, Component.literal("message"));
        this.messageField.setHint(Component.literal("message a friend who is online"));
        this.messageField.setMaxLength(160);
        this.addRenderableWidget(this.usernameField);
        this.addRenderableWidget(this.nicknameField);
        this.addRenderableWidget(this.messageField);
        this.addRenderableWidget(Button.builder(Component.literal("Add"), button -> this.addFriend())
            .bounds(left + 272, 51, 88, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Send"), button -> this.send())
            .bounds(left + 256, this.height - 47, 50, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Remove"), button -> this.remove())
            .bounds(left + 310, this.height - 47, 60, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Close"), button -> this.onClose())
            .bounds(this.width - 78, 8, 64, 18).build());
        this.listTop = 84;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0xC0101824);
        int left = this.width / 2 - 180;
        graphics.text(this.font, "FRIENDS", left, 12, 0xFFF4FBFF, true);
        graphics.text(this.font, "You are  " + Friends.selfName(), left, 30, 0xFF9ED4E4, false);
        graphics.text(this.font, "Add someone by the name they join with. Offline names work. Chat is peer to peer.",
            left, 72, 0xFF8AA0B0, false);
        List<FriendStore.Friend> friends = FriendStore.friends();
        int y = this.listTop;
        if (friends.isEmpty()) {
            graphics.text(this.font, "No friends yet.", left, y + 8, 0xFFB7C6D4, false);
        }
        for (int index = 0; index < friends.size() && y < this.height - 70; index++) {
            FriendStore.Friend friend = friends.get(index);
            boolean on = Friends.direct(friend.name()) || Friends.here(friend.name());
            boolean direct = Friends.direct(friend.name());
            int fill = index == this.selected ? 0xAA2A6A78 : 0x88202A36;
            graphics.fill(left, y, left + 360, y + 22, fill);
            graphics.text(this.font, friend.nickname(), left + 6, y + 3, 0xFFF4FBFF, false);
            String state = Friends.here(friend.name()) && !direct ? "HERE"
                : "queued".equals(Friends.link(friend.name())) ? "QUEUED / FALLBACK" : Friends.link(friend.name()).toUpperCase();
            graphics.text(this.font, friend.name() + "   " + state, left + 6, y + 12,
                on ? 0xFF3DDC97 : 0xFF8AA0B0, false);
            y += 24;
        }
        int logY = this.height - 78;
        List<String> log = java.util.List.of();
        int start = Math.max(0, log.size() - 2);
        for (int index = start; index < log.size(); index++) {
            graphics.text(this.font, log.get(index), left, logY, 0xFFD5E4EE, false);
            logY += 10;
        }
        if (!this.note.isEmpty()) {
            graphics.text(this.font, this.note, left, this.height - 24, 0xFFFFC96F, false);
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }
        if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        List<FriendStore.Friend> friends = FriendStore.friends();
        int left = this.width / 2 - 180;
        int y = this.listTop;
        for (int index = 0; index < friends.size() && y < this.height - 70; index++) {
            if (event.x() >= left && event.x() <= left + 360 && event.y() >= y && event.y() <= y + 22) {
                this.selected = index;
                this.usernameField.setValue(friends.get(index).name());
                this.nicknameField.setValue(friends.get(index).nickname());
                return true;
            }
            y += 24;
        }
        return false;
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void addFriend() {
        String name = this.usernameField.getValue().trim();
        if (!PlayerNames.accept(name)) {
            this.note = "Use the name they join with, up to 16 letters, numbers, or _";
            return;
        }
        if (FriendStore.add(name, this.nicknameField.getValue())) {
            this.note = "Saved " + name;
            this.selected = FriendStore.friends().size() - 1;
        } else {
            this.note = "That name cannot be added";
        }
    }

    private void remove() {
        List<FriendStore.Friend> friends = FriendStore.friends();
        if (this.selected < 0 || this.selected >= friends.size()) {
            this.note = "Select a friend first";
            return;
        }
        String name = friends.get(this.selected).name();
        FriendStore.remove(name);
        this.selected = -1;
        this.note = "Removed " + name;
    }

    private void send() {
        List<FriendStore.Friend> friends = FriendStore.friends();
        if (this.selected < 0 || this.selected >= friends.size()) {
            this.note = "Select a friend first";
            return;
        }
        FriendStore.Friend friend = friends.get(this.selected);
        if (!Friends.direct(friend.name()) && !Friends.here(friend.name())) {
            this.note = friend.nickname() + " is not reachable yet";
            return;
        }
        boolean sent = Friends.sendMessage(friend.name(), this.messageField.getValue());
        this.messageField.setValue("");
        this.note = sent ? "" : "Queued until the hole opens";
    }
}
