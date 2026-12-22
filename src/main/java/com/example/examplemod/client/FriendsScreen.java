package com.example.examplemod.client;

import com.example.examplemod.client.friends.Friends;
import com.example.examplemod.client.friends.FriendStore;
import com.example.examplemod.client.friends.PlayerNames;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** Friends are Minecraft usernames. Offline-mode names work the same way. */
public final class FriendsScreen extends StudioScreen {

    private StudioField usernameField;
    private StudioField nicknameField;
    private StudioField messageField;
    private int selected = -1;
    private final StudioList list = new StudioList();

    public FriendsScreen(Screen parent) {
        super(Component.literal("Friends"), parent);
    }

    @Override
    protected void init() {
        this.layoutWindow(420, Math.min(420, this.height - 24));
        this.buildHeader("FRIENDS", null, 0, index -> {
        });
        this.usernameField = this.addRenderableWidget(new StudioField(this.font, this.bodyX, this.bodyY, 140, "username"));
        this.usernameField.setHint(Component.literal("username"));
        this.usernameField.setMaxLength(16);
        this.nicknameField = this.addRenderableWidget(new StudioField(this.font, this.bodyX + 148, this.bodyY, 120, "nickname"));
        this.nicknameField.setHint(Component.literal("nickname"));
        this.nicknameField.setMaxLength(32);
        this.addRenderableWidget(StudioButton.themed(this.bodyX + 276, this.bodyY, 88, StudioUi.CONTROL_H, "Add", true,
            button -> this.addFriend()));
        int footY = this.winY + this.winH - StudioUi.PAD - StudioUi.CONTROL_H - 22;
        this.messageField = this.addRenderableWidget(new StudioField(this.font, this.bodyX, footY, 250, "message"));
        this.messageField.setHint(Component.literal("message a friend who is online"));
        this.messageField.setMaxLength(160);
        this.addRenderableWidget(StudioButton.themed(this.bodyX + 256, footY, 50, StudioUi.CONTROL_H, "Send", false,
            button -> this.send()));
        this.addRenderableWidget(StudioButton.themed(this.bodyX + 310, footY, 60, StudioUi.CONTROL_H, "Remove", false,
            button -> this.remove()).setTone(StudioUi.DANGER));
        this.layoutList();
    }

    private void layoutList() {
        int top = this.bodyY + StudioUi.CONTROL_H + StudioUi.PAD + 20;
        int bottom = this.winY + this.winH - StudioUi.PAD - StudioUi.CONTROL_H - 30;
        this.list.bounds(this.bodyX, top, this.bodyW, Math.max(40, bottom - top));
        this.list.rows(FriendStore.friends().size(), 24, StudioUi.GAP);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        this.beginFrame(graphics);
        this.layoutList();
        StudioUi.label(graphics, this.font, "You are  " + Friends.selfName(), this.bodyX, this.bodyY + StudioUi.CONTROL_H + 4,
            this.bodyW, StudioUi.ACCENT);
        this.list.tick(this.dt, mouseX, mouseY);
        this.list.begin(graphics);
        List<FriendStore.Friend> friends = FriendStore.friends();
        if (friends.isEmpty()) {
            StudioUi.label(graphics, this.font, "No friends yet.", this.list.x(), this.list.y() + 8, this.list.width(), StudioUi.muted());
        }
        for (int index = this.list.first(); index <= this.list.last() && index < friends.size(); index++) {
            FriendStore.Friend friend = friends.get(index);
            int y = this.list.rowY(index);
            boolean on = Friends.direct(friend.name()) || Friends.here(friend.name());
            boolean direct = Friends.direct(friend.name());
            StudioUi.row(graphics, this.list.x(), y, this.list.rowWidth(), this.list.rowHeight(),
                index == this.selected, this.list.hover(index, this.dt));
            StudioUi.label(graphics, this.font, friend.nickname(), this.list.x() + 6, y + 3, this.list.rowWidth() - 12, StudioUi.bodyInk());
            String state = Friends.here(friend.name()) && !direct ? "HERE"
                : "queued".equals(Friends.link(friend.name())) ? "QUEUED / FALLBACK" : Friends.link(friend.name()).toUpperCase();
            StudioUi.label(graphics, this.font, friend.name() + "   " + state, this.list.x() + 6, y + 12,
                this.list.rowWidth() - 12, on ? StudioUi.OK : StudioUi.muted());
        }
        this.list.end(graphics);
        this.list.scrollbar(graphics);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        this.endFrame(graphics);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            int hit = this.list.rowAt(event.x(), event.y());
            if (hit >= 0) {
                List<FriendStore.Friend> friends = FriendStore.friends();
                if (hit < friends.size()) {
                    this.selected = hit;
                    this.usernameField.setValue(friends.get(hit).name());
                    this.nicknameField.setValue(friends.get(hit).nickname());
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.list.contains(mouseX, mouseY) && this.list.wheel(scrollY)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void addFriend() {
        String name = this.usernameField.getValue().trim();
        if (!PlayerNames.accept(name)) {
            this.warn("Use the name they join with, up to 16 letters, numbers, or _");
            return;
        }
        if (FriendStore.add(name, this.nicknameField.getValue())) {
            this.good("Saved " + name);
            this.selected = FriendStore.friends().size() - 1;
            this.layoutList();
        } else {
            this.warn("That name cannot be added");
        }
    }

    private void remove() {
        List<FriendStore.Friend> friends = FriendStore.friends();
        if (this.selected < 0 || this.selected >= friends.size()) {
            this.warn("Select a friend first");
            return;
        }
        String name = friends.get(this.selected).name();
        FriendStore.remove(name);
        this.selected = -1;
        this.say("Removed " + name);
        this.layoutList();
    }

    private void send() {
        List<FriendStore.Friend> friends = FriendStore.friends();
        if (this.selected < 0 || this.selected >= friends.size()) {
            this.warn("Select a friend first");
            return;
        }
        FriendStore.Friend friend = friends.get(this.selected);
        if (!Friends.direct(friend.name()) && !Friends.here(friend.name())) {
            this.warn(friend.nickname() + " is not reachable yet");
            return;
        }
        boolean sent = Friends.sendMessage(friend.name(), this.messageField.getValue());
        this.messageField.setValue("");
        this.say(sent ? "" : "Queued until the hole opens");
    }
}
