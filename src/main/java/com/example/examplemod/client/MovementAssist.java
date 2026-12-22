package com.example.examplemod.client;

import com.example.examplemod.client.module.ModuleManager;
import com.example.examplemod.mixin.ClientInputAccessor;
import com.example.examplemod.mixin.KeyMappingAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec2;
import org.lwjgl.glfw.GLFW;

/** Applies walk-related modules after vanilla has read the movement keys. */
public final class MovementAssist {
    private MovementAssist() {
    }

    public static void afterKeys(ClientInput input, boolean builderSneak) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null || client.options == null || client.getWindow() == null) {
            return;
        }
        ClientInputAccessor access = (ClientInputAccessor) input;
        Input originalPresses = access.examplemod$getKeyPresses();
        if (originalPresses == null) {
            return;
        }
        // Preserve deliberate jumps and releases of sneak for chest auto-merging.
        if (ModuleManager.SCHEMATIC_BUILDER.ownsMovement(client)) return;
        Input presses = ModuleManager.W_TAP_RECODE.apply(player, originalPresses);
        boolean forward = presses.forward();
        boolean back = presses.backward();
        boolean left = presses.left();
        boolean right = presses.right();
        boolean jump = ModuleManager.JUMP_RESET.consumeJump(presses.jump());
        boolean shift = presses.shift();
        boolean sprint = presses.sprint();
        if (ModuleManager.AUTO_WALK.isEnabled() && client.gui.screen() == null && !player.isPassenger()) {
            forward = true;
            back = false;
            sprint = ModuleManager.AUTO_WALK.sprint();
        }
        if (ModuleManager.INVENTORY_MOVE.isEnabled()
            && client.gui.screen() instanceof AbstractContainerScreen<?>) {
            forward = down(client, client.options.keyUp);
            back = down(client, client.options.keyDown);
            left = down(client, client.options.keyLeft);
            right = down(client, client.options.keyRight);
            jump = down(client, client.options.keyJump);
            shift = down(client, client.options.keyShift);
            sprint = down(client, client.options.keySprint);
        }
        shift = ModuleManager.TOGGLE_SNEAK.sneak(shift && !builderSneak) || builderSneak;
        if (ModuleManager.SAFE_WALK.isEnabled() && !shift && player.onGround() && !player.getAbilities().flying
            && (forward || back || left || right) && edgeAhead(player)) {
            shift = true;
        }
        if (ModuleManager.AUTO_SPRINT.isEnabled() && forward && !shift && !player.isCrouching()) {
            sprint = true;
            player.setSprinting(true);
        }
        if (forward == originalPresses.forward() && back == originalPresses.backward()
            && left == originalPresses.left() && right == originalPresses.right()
            && jump == originalPresses.jump() && shift == originalPresses.shift()
            && sprint == originalPresses.sprint()) {
            return;
        }
        float impulseForward = impulse(forward, back);
        float impulseSide = impulse(left, right);
        access.examplemod$setKeyPresses(new Input(forward, back, left, right, jump, shift, sprint));
        access.examplemod$setMoveVector(new Vec2(impulseSide, impulseForward).normalized());
    }

    private static boolean down(Minecraft client, KeyMapping mapping) {
        if (mapping == null || mapping.isUnbound()) {
            return false;
        }
        InputConstants.Key key = ((KeyMappingAccessor) mapping).lonClient$boundKey();
        long window = client.getWindow().handle();
        if (key.getType() == InputConstants.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;
        }
        return GLFW.glfwGetKey(window, key.getValue()) == GLFW.GLFW_PRESS;
    }

    private static float impulse(boolean positive, boolean negative) {
        if (positive == negative) {
            return 0.0F;
        }
        return positive ? 1.0F : -1.0F;
    }

    private static boolean edgeAhead(LocalPlayer player) {
        var look = player.getLookAngle();
        double x = player.getX() + look.x * 0.35;
        double z = player.getZ() + look.z * 0.35;
        BlockPos feet = BlockPos.containing(x, player.getY() - 0.6, z);
        BlockState ground = player.level().getBlockState(feet);
        return ground.isAir() && player.level().getBlockState(feet.below()).isAir();
    }
}
