package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec2;
import com.example.examplemod.mixin.ClientInputAccessor;

/** Walks toward or away from the nearest player until the gap is 3 blocks, then turns Kill Aura on. */
public final class Golden3BlockModule  {
    private static final double SPACING = 3.0;
    private static final double HOLD = 0.08;
    private static final double NEAR = 8.0;

    public static void applyInput(ClientInput input) {
        Minecraft client = Minecraft.getInstance();
        if (!ModuleManager.GOLDEN.isEnabled() || input == null || client.player == null || client.level == null
            || !com.example.examplemod.client.ExampleModClient.playing(client)
            || input.keyPresses.forward() || input.keyPresses.backward() || input.keyPresses.left() || input.keyPresses.right()) {
            return;
        }
        Player target = nearest(client);
        if (target == null) {
            return;
        }
        double dx = target.getX() - client.player.getX();
        double dz = target.getZ() - client.player.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        ClientInputAccessor accessor = (ClientInputAccessor) input;
        if (Math.abs(distance - SPACING) <= HOLD) {
            Input keys = input.keyPresses;
            accessor.examplemod$setKeyPresses(new Input(false, false, false, false,
                keys.jump(), keys.shift(), keys.sprint()));
            accessor.examplemod$setMoveVector(Vec2.ZERO);
            if (ModuleManager.GOLDEN.on("Enable Kill Aura") && !ModuleManager.KILL_AURA.isEnabled()) {
                ModuleManager.toggle(ModuleManager.KILL_AURA);
                com.example.examplemod.client.ExampleModClient.instance.config.changed();
            }
            return;
        }
        double dirX;
        double dirZ;
        if (distance < 1.0E-4) {
            float yaw = client.player.getYRot() * ((float) Math.PI / 180.0F);
            dirX = Mth.sin(yaw);
            dirZ = -Mth.cos(yaw);
        } else if (distance < SPACING) {
            dirX = -dx / distance;
            dirZ = -dz / distance;
        } else {
            dirX = dx / distance;
            dirZ = dz / distance;
        }
        float yaw = client.player.getYRot() * ((float) Math.PI / 180.0F);
        float sin = Mth.sin(yaw);
        float cos = Mth.cos(yaw);
        float scale = Mth.clamp((float) (Math.abs(distance - SPACING) / 0.4), 0.25F, 1.0F);
        float forward = (float) (dirZ * cos - dirX * sin) * scale;
        float left = (float) (dirX * cos + dirZ * sin) * scale;
        Input keys = input.keyPresses;
        accessor.examplemod$setKeyPresses(new Input(forward > 0.15F, forward < -0.15F,
            left > 0.15F, left < -0.15F, keys.jump(), keys.shift(), keys.sprint()));
        accessor.examplemod$setMoveVector(new Vec2(left, forward));
    }

    private static Player nearest(Minecraft client) {
        Player closest = null;
        double closestSq = NEAR * NEAR;
        for (Player player : client.level.players()) {
            if (player == client.player || !player.isAlive() || player.isSpectator() || com.example.examplemod.client.ExampleModClient.instance.combat.filtered(player)
                    || !client.player.hasLineOfSight(player)) {
                continue;
            }
            double distanceSq = player.distanceToSqr(client.player);
            if (distanceSq < closestSq) {
                closestSq = distanceSq;
                closest = player;
            }
        }
        return closest;
    }
}
