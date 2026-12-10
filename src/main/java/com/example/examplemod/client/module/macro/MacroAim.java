package com.example.examplemod.client.module.macro;

import com.example.examplemod.client.module.KillAuraRotations;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The look Anubis sends for anchor guard placement: one stepped turn, then the camera eases back. */
public final class MacroAim {
    private static final float MAX_STEP = 25.0F;
    private static final int EASE_TICKS = 10;
    private static final float EASE_DONE = 0.5F;
    private static final float EASE_GIVE_UP = 150.0F;

    private static KillAuraRotations.Rotation requested;
    private static KillAuraRotations.Rotation sent;
    private static boolean desynced;
    private static boolean appliedThisTick;
    private static int easeLeft;

    private MacroAim() {
    }

    public static void request(KillAuraRotations.Rotation rotation) {
        if (requested == null) {
            requested = rotation;
        }
    }

    public static boolean blocksActions() {
        return requested != null || desynced;
    }

    public static KillAuraRotations.Rotation sent() {
        return sent;
    }

    public static boolean canRotate(LocalPlayer player) {
        return player != null
            && !player.isFallFlying()
            && !player.isSleeping()
            && !player.isPassenger()
            && !player.isSwimming()
            && player.connection != null
            && player.connection.getConnection().isConnected();
    }

    public static void beginTick() {
        appliedThisTick = false;
    }

    /** GCD-aligned look from the last sent rotation, capped the way Anubis steps a turn. */
    public static KillAuraRotations.Rotation packetRotation(LocalPlayer player) {
        if (player == null) {
            requested = null;
            easeLeft = 0;
            return null;
        }
        KillAuraRotations.Rotation wanted = requested;
        requested = null;
        if (wanted != null) {
            easeLeft = EASE_TICKS;
        } else if (easeLeft > 0) {
            easeLeft--;
            if (sent == null || closeToCamera(player)) {
                easeLeft = 0;
            } else {
                wanted = new KillAuraRotations.Rotation(player.getYRot(), player.getXRot());
            }
        }
        if (wanted == null || !canRotate(player)) {
            return null;
        }
        KillAuraRotations.Rotation stepped = step(player, wanted);
        if (stepped.yaw() == player.getYRot() && stepped.pitch() == player.getXRot()) {
            return null;
        }
        appliedThisTick = true;
        return stepped;
    }

    public static void noteSent(float yaw, float pitch) {
        sent = new KillAuraRotations.Rotation(yaw, pitch);
        desynced = appliedThisTick;
    }

    /** Full mouse-aligned look, used to decide whether a guard face can be clicked. */
    public static KillAuraRotations.Rotation align(LocalPlayer player, KillAuraRotations.Rotation wanted) {
        KillAuraRotations.Rotation base = sent != null
            ? sent
            : new KillAuraRotations.Rotation(player.getYRot(), player.getXRot());
        double unit = Math.max(KillAuraRotations.mouseGcd(), 1.0E-4);
        long yawCounts = Math.round(Mth.wrapDegrees(wanted.yaw() - base.yaw()) / unit);
        long pitchCounts = Math.round((wanted.pitch() - base.pitch()) / unit);
        float yaw = base.yaw() + (float) (yawCounts * unit);
        float pitch = Mth.clamp(base.pitch() + (float) (pitchCounts * unit), -90.0F, 90.0F);
        return new KillAuraRotations.Rotation(yaw, pitch);
    }

    public static void releaseRequest() {
        requested = null;
    }

    private static KillAuraRotations.Rotation step(LocalPlayer player, KillAuraRotations.Rotation wanted) {
        KillAuraRotations.Rotation base = sent != null
            ? sent
            : new KillAuraRotations.Rotation(player.getYRot(), player.getXRot());
        double unit = Math.max(KillAuraRotations.mouseGcd(), 1.0E-4);
        double yaw = Mth.wrapDegrees(wanted.yaw() - base.yaw());
        double pitch = wanted.pitch() - base.pitch();
        double bigger = Math.max(Math.abs(yaw), Math.abs(pitch));
        double scale = bigger > MAX_STEP ? MAX_STEP / bigger : 1.0;
        long cap = Math.max(1L, (long) Math.floor(MAX_STEP / unit));
        long yawCounts = Mth.clamp(Math.round(yaw * scale / unit), -cap, cap);
        long pitchCounts = Mth.clamp(Math.round(pitch * scale / unit), -cap, cap);
        return new KillAuraRotations.Rotation(
            base.yaw() + (float) (yawCounts * unit),
            Mth.clamp(base.pitch() + (float) (pitchCounts * unit), -90.0F, 90.0F));
    }

    private static boolean closeToCamera(LocalPlayer player) {
        double unit = KillAuraRotations.mouseGcd();
        double yaw = Math.abs(Mth.wrapDegrees(player.getYRot() - sent.yaw()));
        double pitch = Math.abs(player.getXRot() - sent.pitch());
        double off = Math.max(yaw, pitch);
        return off <= Math.max(EASE_DONE, 2.0 * unit) || off > EASE_GIVE_UP;
    }
}
