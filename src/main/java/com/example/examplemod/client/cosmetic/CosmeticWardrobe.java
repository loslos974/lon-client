package com.example.examplemod.client.cosmetic;

import com.example.examplemod.client.module.CosmeticsModule;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Hats and auras are drawn on the local player only. An aura here is the cosmetic kind:
 * solid light, rings, and wisps around the body. It does not change reach, damage, or movement.
 */
public final class CosmeticWardrobe {

    public static final String[] HATS = {
        "CROWN", "TOP HAT", "HALO", "WIZARD", "HORNS",
        "PROPELLER", "FLOWER", "ANTENNA", "SOMBRERO", "BEANIE", "CHINA HAT"
    };
    public static final String[] AURAS = {
        "ORBIT", "RING", "HELIX", "EMBER", "HEARTS",
        "RUNES", "STORM", "GALAXY", "WINGS", "PULSE"
    };

    private CosmeticWardrobe() {
    }

    public static void render(Minecraft client, CosmeticsModule cosmetics) {
        if (client.player == null || client.level == null) {
            return;
        }
        float partial = client.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        double time = (System.currentTimeMillis() % 100_000L) / 1000.0;
        double yaw = Math.toRadians(client.player.getYRot(partial));
        Vec3 feet = client.player.getPosition(partial);
        boolean firstPerson = client.options.getCameraType().isFirstPerson();
        if (cosmetics.areHatsEnabled() && !firstPerson) {
            Vec3 eye = client.player.getEyePosition(partial);
            Vec3 scalp = new Vec3(eye.x, eye.y + 0.2, eye.z);
            drawHat(cosmetics.getHatChoice(), new Frame(scalp, yaw), time);
        }
        if (cosmetics.areAurasEnabled()) {
            Vec3 body = new Vec3(feet.x, feet.y + client.player.getBbHeight() * 0.58, feet.z);
            drawAura(cosmetics.getAuraChoice(), new Frame(body, yaw), time);
        }
    }

    private static void drawHat(int choice, Frame frame, double time) {
        switch (Math.floorMod(choice, HATS.length)) {
            case 0 -> crown(frame);
            case 1 -> topHat(frame);
            case 2 -> halo(frame, time);
            case 3 -> wizard(frame);
            case 4 -> horns(frame);
            case 5 -> propeller(frame, time);
            case 6 -> flower(frame);
            case 7 -> antenna(frame, time);
            case 8 -> sombrero(frame);
            case 10 -> sombrero(frame);
            default -> beanie(frame);
        }
    }

    private static void drawAura(int choice, Frame frame, double time) {
        switch (Math.floorMod(choice, AURAS.length)) {
            case 0 -> orbit(frame, time);
            case 1 -> rings(frame, time);
            case 2 -> helix(frame, time);
            case 3 -> ember(frame, time);
            case 4 -> hearts(frame, time);
            case 5 -> runes(frame, time);
            case 6 -> storm(frame, time);
            case 7 -> galaxy(frame, time);
            case 8 -> wings(frame, time);
            default -> pulse(frame, time);
        }
    }

    private static void crown(Frame frame) {
        band(frame, 0.05, 0.27, 0.045, 0.055, 0xFFC9A227);
        band(frame, 0.05, 0.24, 0.02, 0.04, 0xFFFFE7A0);
        for (int point = 0; point < 5; point++) {
            double angle = point / 5.0 * Math.PI * 2.0;
            double x = Math.cos(angle) * 0.22;
            double z = Math.sin(angle) * 0.22;
            part(frame, x, 0.14, z, 0.035, 0.09, 0.035, 0xFFFFD56A);
            part(frame, x, 0.24, z, 0.028, 0.028, 0.028, point % 2 == 0 ? 0xFFFF3355 : 0xFF3DDC97);
        }
    }

    private static void topHat(Frame frame) {
        part(frame, 0, 0.02, 0, 0.42, 0.018, 0.42, 0xFF141414);
        part(frame, 0, 0.035, 0, 0.36, 0.01, 0.36, 0xFF2A2A2A);
        part(frame, 0, 0.2, 0, 0.16, 0.16, 0.16, 0xFF101010);
        part(frame, 0, 0.34, 0, 0.17, 0.02, 0.17, 0xFF1C1C1C);
        part(frame, 0, 0.08, 0, 0.17, 0.028, 0.17, 0xFFB42323);
        part(frame, 0, 0.08, 0.16, 0.03, 0.02, 0.012, 0xFFFFD56A);
    }

    private static void halo(Frame frame, double time) {
        double bob = Math.sin(time * 2.0) * 0.03;
        beadRing(frame, 0.32 + bob, 0.34, 0.028, 0xFFFFE7A0, 18);
        beadRing(frame, 0.34 + bob, 0.28, 0.018, 0xCCFFF6D0, 12);
        part(frame, 0, 0.34 + bob, 0, 0.04, 0.012, 0.04, 0x66FFFFFF);
    }

    private static void wizard(Frame frame) {
        part(frame, 0, 0.02, 0, 0.34, 0.018, 0.34, 0xFF2A1B6A);
        part(frame, 0, 0.1, 0, 0.2, 0.07, 0.2, 0xFF4A32C8);
        part(frame, 0, 0.22, 0, 0.14, 0.07, 0.14, 0xFF6B4CFF);
        part(frame, 0, 0.34, 0, 0.09, 0.06, 0.09, 0xFF8A72FF);
        part(frame, 0, 0.44, 0, 0.045, 0.045, 0.045, 0xFFB7A0FF);
        part(frame, 0, 0.52, 0, 0.03, 0.03, 0.03, 0xFFFFE7A0);
        band(frame, 0.08, 0.2, 0.02, 0.02, 0xFFFFD56A);
    }

    private static void horns(Frame frame) {
        horn(frame, 1);
        horn(frame, -1);
    }

    private static void horn(Frame frame, int side) {
        part(frame, side * 0.16, 0.04, 0.02, 0.05, 0.05, 0.05, 0xFFE8E0D0);
        part(frame, side * 0.24, 0.12, -0.01, 0.04, 0.055, 0.04, 0xFFD9CDB8);
        part(frame, side * 0.32, 0.2, -0.02, 0.03, 0.05, 0.03, 0xFFC4B49A);
        part(frame, side * 0.38, 0.28, 0.0, 0.02, 0.04, 0.02, 0xFF8C7A66);
    }

    private static void propeller(Frame frame, double time) {
        part(frame, 0, 0.08, 0, 0.22, 0.08, 0.22, 0xFF2E6BFF);
        part(frame, 0, 0.16, 0, 0.16, 0.03, 0.16, 0xFF1A4FD0);
        part(frame, 0, 0.22, 0, 0.035, 0.035, 0.035, 0xFFFFD56A);
        double spin = time * 7.0;
        part(frame, Math.cos(spin) * 0.2, 0.26, Math.sin(spin) * 0.2, 0.2, 0.012, 0.045, 0xFF7EE0FF);
        part(frame, Math.cos(spin + Math.PI) * 0.2, 0.26, Math.sin(spin + Math.PI) * 0.2, 0.2, 0.012, 0.045, 0xFFFF7AD1);
    }

    private static void flower(Frame frame) {
        part(frame, 0, 0.04, 0, 0.08, 0.03, 0.08, 0xFF2E8B45);
        int[] petals = {0xFFFF5A8A, 0xFFFFD56A, 0xFF7EE0FF, 0xFFB7A0FF, 0xFFFF9B55, 0xFF3DDC97};
        for (int petal = 0; petal < petals.length; petal++) {
            double angle = petal / (double) petals.length * Math.PI * 2.0;
            part(frame, Math.cos(angle) * 0.16, 0.08, Math.sin(angle) * 0.16, 0.055, 0.02, 0.04, petals[petal]);
        }
        part(frame, 0, 0.1, 0, 0.045, 0.03, 0.045, 0xFFFFE7A0);
    }

    private static void antenna(Frame frame, double time) {
        double bob = Math.sin(time * 3.0) * 0.03;
        part(frame, 0, 0.16, 0, 0.015, 0.16, 0.015, 0xFFD7C4A3);
        part(frame, 0, 0.34 + bob, 0, 0.055, 0.055, 0.055, 0xFFFF3344);
        part(frame, 0, 0.37 + bob, 0.02, 0.02, 0.02, 0.02, 0xFFFFF6D8);
    }

    private static void sombrero(Frame frame) {
        part(frame, 0, 0.02, 0, 0.62, 0.016, 0.62, 0xFFE0A050);
        part(frame, 0, 0.04, 0, 0.4, 0.012, 0.4, 0xFFC46A28);
        part(frame, 0, 0.12, 0, 0.18, 0.07, 0.18, 0xFF8A3A18);
        part(frame, 0, 0.22, 0, 0.12, 0.05, 0.12, 0xFF6B2A10);
        part(frame, 0, 0.3, 0, 0.06, 0.035, 0.06, 0xFF4A1C0C);
        band(frame, 0.1, 0.18, 0.02, 0.02, 0xFF3DDC97);
    }

    private static void beanie(Frame frame) {
        part(frame, 0, 0.06, 0, 0.24, 0.05, 0.24, 0xFF163A9A);
        part(frame, 0, 0.14, 0, 0.2, 0.07, 0.2, 0xFF2E6BFF);
        part(frame, 0, 0.22, 0, 0.12, 0.04, 0.12, 0xFF5A8CFF);
        part(frame, 0, 0.28, 0, 0.05, 0.05, 0.05, 0xFFEAF5FC);
    }

    private static void orbit(Frame frame, double time) {
        glowShell(frame, 0.55, 0x227EE0FF);
        int[] colors = {0xFF7EE0FF, 0xFFFF7AD1, 0xFFFFE7A0};
        for (int orb = 0; orb < 3; orb++) {
            double angle = time * 1.8 + orb * Math.PI * 2.0 / 3.0;
            double lift = Math.sin(time * 2.4 + orb) * 0.18;
            for (int trail = 0; trail < 5; trail++) {
                double behind = angle - trail * 0.18;
                double size = 0.055 - trail * 0.008;
                part(frame, Math.cos(behind) * 0.72, lift, Math.sin(behind) * 0.72, size, size, size,
                    withAlpha(colors[orb], 220 - trail * 35));
            }
        }
    }

    private static void rings(Frame frame, double time) {
        glowShell(frame, 0.4, 0x186E5CFF);
        beadRing(frame, Math.sin(time) * 0.05, 0.78, 0.03, 0xFF7EE0FF, 22);
        beadRing(frame, 0.22, 0.55, 0.022, 0xCCFFF6D8, 16);
        beadRing(frame, -0.18, 0.66, 0.026, 0xFFFF7AD1, 18);
    }

    private static void helix(Frame frame, double time) {
        for (int step = 0; step < 22; step++) {
            double height = -0.55 + step * 0.055;
            double angle = time * 2.2 + step * 0.45;
            part(frame, Math.cos(angle) * 0.42, height, Math.sin(angle) * 0.42, 0.03, 0.03, 0.03, 0xFF7EE0FF);
            part(frame, Math.cos(angle + Math.PI) * 0.42, height, Math.sin(angle + Math.PI) * 0.42,
                0.03, 0.03, 0.03, 0xFFFF7AD1);
        }
    }

    private static void ember(Frame frame, double time) {
        glowShell(frame, 0.35, 0x22FF7A2A);
        for (int spark = 0; spark < 16; spark++) {
            double rise = (time * 0.55 + spark * 0.13) % 1.35;
            double angle = spark * 1.7 + time * 0.4;
            int alpha = (int) (230 * (1.0 - rise / 1.35));
            int color = rise < 0.45 ? 0xFFFFE7A0 : rise < 0.8 ? 0xFFFF7A2A : 0xFFFF3344;
            part(frame, Math.cos(angle) * (0.22 + rise * 0.15), -0.35 + rise, Math.sin(angle) * (0.22 + rise * 0.15),
                0.03, 0.04, 0.03, withAlpha(color, alpha));
        }
    }

    private static void hearts(Frame frame, double time) {
        for (int heart = 0; heart < 5; heart++) {
            double rise = (time * 0.4 + heart * 0.2) % 1.15;
            double sway = Math.sin(time * 1.6 + heart) * 0.12;
            double x = sway + (heart - 2) * 0.16;
            heartShape(frame, x, -0.3 + rise * 1.2, 0.2, withAlpha(0xFFFF5A8A, (int) (220 * (1.0 - rise / 1.15))));
        }
    }

    private static void heartShape(Frame frame, double x, double y, double z, int color) {
        part(frame, x - 0.035, y + 0.03, z, 0.03, 0.028, 0.02, color);
        part(frame, x + 0.035, y + 0.03, z, 0.03, 0.028, 0.02, color);
        part(frame, x, y, z, 0.045, 0.03, 0.02, color);
        part(frame, x, y - 0.045, z, 0.028, 0.028, 0.018, color);
    }

    private static void runes(Frame frame, double time) {
        glowShell(frame, 0.5, 0x18B7A0FF);
        for (int rune = 0; rune < 4; rune++) {
            double angle = time * 0.8 + rune * Math.PI / 2.0;
            double x = Math.cos(angle) * 0.7;
            double z = Math.sin(angle) * 0.7;
            double y = Math.sin(time * 2.0 + rune) * 0.08;
            part(frame, x, y, z, 0.07, 0.1, 0.012, 0xCC1A1030);
            part(frame, x, y, z, 0.012, 0.07, 0.02, 0xFFD7C4FF);
            part(frame, x, y, z, 0.05, 0.012, 0.02, 0xFFD7C4FF);
        }
    }

    private static void storm(Frame frame, double time) {
        for (int puff = 0; puff < 8; puff++) {
            double angle = puff / 8.0 * Math.PI * 2.0 + time * 0.3;
            part(frame, Math.cos(angle) * 0.35, 0.35, Math.sin(angle) * 0.35, 0.08, 0.04, 0.08, 0xAA2A3344);
        }
        for (int bolt = 0; bolt < 4; bolt++) {
            double angle = bolt * 1.5 + time;
            double flicker = 0.7 + 0.3 * Math.sin(time * 18 + bolt);
            part(frame, Math.cos(angle) * 0.45, 0.05, Math.sin(angle) * 0.45, 0.015, 0.28 * flicker, 0.015,
                bolt % 2 == 0 ? 0xFF7AF0FF : 0xFFEAF5FC);
        }
    }

    private static void galaxy(Frame frame, double time) {
        part(frame, 0, 0, 0, 0.08, 0.08, 0.08, 0xFFFFF6D8);
        part(frame, 0, 0, 0, 0.16, 0.05, 0.16, 0x449B7CFF);
        for (int star = 0; star < 24; star++) {
            double angle = time * 0.7 + star * 0.55;
            double radius = 0.18 + (star % 6) * 0.1;
            double lift = Math.sin(angle * 2.0) * 0.08;
            int color = star % 4 == 0 ? 0xFFFFF6D8 : star % 4 == 1 ? 0xFF9B7CFF : 0xFF7EE0FF;
            part(frame, Math.cos(angle) * radius, lift, Math.sin(angle) * radius * 0.55, 0.02, 0.02, 0.02, color);
        }
    }

    private static void wings(Frame frame, double time) {
        double flap = Math.sin(time * 2.5) * 0.08;
        wing(frame, 1, flap);
        wing(frame, -1, flap);
    }

    private static void wing(Frame frame, int side, double flap) {
        part(frame, side * 0.28, 0.18 + flap, -0.08, 0.16, 0.015, 0.08, 0xEEFFF6D8);
        part(frame, side * 0.5, 0.28 + flap * 1.4, -0.12, 0.18, 0.012, 0.07, 0xCCFFE7A0);
        part(frame, side * 0.7, 0.16 + flap, -0.06, 0.16, 0.01, 0.05, 0xAAFFFFFF);
        part(frame, side * 0.18, 0.05, -0.04, 0.06, 0.08, 0.03, 0x88E8D8B0);
    }

    private static void pulse(Frame frame, double time) {
        glowShell(frame, 0.3, 0x227EE0FF);
        double radius = 0.25 + (time % 1.6) / 1.6 * 1.15;
        int alpha = (int) (200 * (1.0 - (radius - 0.25) / 1.15));
        beadRing(frame, 0, radius, 0.028, withAlpha(0xFF7EE0FF, alpha), 20);
        double radiusB = 0.25 + ((time + 0.8) % 1.6) / 1.6 * 1.15;
        int alphaB = (int) (160 * (1.0 - (radiusB - 0.25) / 1.15));
        beadRing(frame, 0.12, radiusB * 0.85, 0.02, withAlpha(0xFFFFF6D8, alphaB), 14);
    }

    private static void glowShell(Frame frame, double radius, int color) {
        part(frame, 0, 0, 0, radius, radius * 0.75, radius, color);
    }

    private static void band(Frame frame, double y, double radius, double thick, double height, int color) {
        part(frame, 0, y, radius, radius, height, thick, color);
        part(frame, 0, y, -radius, radius, height, thick, color);
        part(frame, radius, y, 0, thick, height, radius, color);
        part(frame, -radius, y, 0, thick, height, radius, color);
    }

    private static void beadRing(Frame frame, double y, double radius, double size, int color, int count) {
        for (int step = 0; step < count; step++) {
            double angle = step / (double) count * Math.PI * 2.0;
            part(frame, Math.cos(angle) * radius, y, Math.sin(angle) * radius, size, size, size, color);
        }
    }

    private static void part(Frame frame, double right, double up, double forward, double halfX, double halfY,
                             double halfZ, int color) {
        Vec3 center = frame.at(right, up, forward);
        Gizmos.cuboid(new AABB(center.x - halfX, center.y - halfY, center.z - halfZ,
            center.x + halfX, center.y + halfY, center.z + halfZ), GizmoStyle.fill(color)).setAlwaysOnTop();
    }

    private static int withAlpha(int color, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0xFFFFFF);
    }

    /** Head or body anchor, with yaw so hats face the way the player looks. */
    private record Frame(Vec3 origin, double yaw) {
        Vec3 at(double right, double up, double forward) {
            double sine = Math.sin(this.yaw);
            double cosine = Math.cos(this.yaw);
            return new Vec3(
                this.origin.x + right * cosine - forward * sine,
                this.origin.y + up,
                this.origin.z + right * sine + forward * cosine);
        }
    }
}
