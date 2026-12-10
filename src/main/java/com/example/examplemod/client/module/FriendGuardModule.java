package com.example.examplemod.client.module;

import com.example.examplemod.client.friends.FriendStore;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Keeps names saved in the existing Friends system out of combat targeting. */
public final class FriendGuardModule extends Module {
    public FriendGuardModule() {
        super("FRIEND GUARD", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN, Category.COMBAT);
    }

    public boolean protects(Entity entity) {
        if (!isEnabled() || !(entity instanceof Player player)) {
            return false;
        }
        return FriendStore.contains(player.getGameProfile().name());
    }

    @Override
    public String panelNote() {
        return "Combat modules skip players saved in the existing Friends list.";
    }
}
