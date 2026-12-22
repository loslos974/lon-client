package com.example.examplemod.client.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

/** Saved choice indices are stable. Preview and player draw the same cached geometry. */
public final class CosmeticWardrobe {
    public static final String[] HATS = {
        "CROWN", "TOP HAT", "HALO", "WIZARD", "HORNS", "PROPELLER",
        "FLOWER", "ANTENNA", "SOMBRERO", "BEANIE", "CHINA HAT", "VISOR"
    };
    public static final String[] AURAS = {
        "ORBIT", "RING", "HELIX", "EMBER", "HEARTS", "RUNES", "STORM", "GALAXY", "WINGS", "PULSE",
        "MECH WINGS", "ENERGY WINGS", "TORN WINGS", "QUIVER", "SHEATH", "PACK", "LANTERN", "REACTOR", "AEGIS"
    };
    private static final int GOLD = 0xEDB251, LIGHT = 0xFFE3A1, BRONZE = 0xA25B2C;
    private static final int INK = 0x202338, VELVET = 0x353653, RED = 0xC93552;
    private static final int STEEL = 0x919CB6;
    private static final int ICE = 0xBCECF6, BLUE = 0x568DD0, INDIGO = 0x51459C;
    private static final int MINT = 0x68D5B4, JADE = 0x2B8778, ROSE = 0xFF86A0;
    private static final int IVORY = 0xFFF0D6, LILAC = 0xB8A2F5;
    private static final Design[] HAT_MODELS = new Design[HATS.length];
    private static final Design[] AURA_MODELS = new Design[AURAS.length];
    private static final Design[] COMPANIONS = new Design[5];

    private CosmeticWardrobe() {}

    @FunctionalInterface
    interface Draw {
        void part(PoseStack pose, CosmeticMesh mesh);
    }

    private record Design(CosmeticMesh base, CosmeticMesh detail) {}

    static void companion(int choice, float ticks, PoseStack pose, Draw draw) {
        Design model = COMPANIONS[choice];
        if (model == null) COMPANIONS[choice] = model = makeCompanion(choice);
        float bob = (float)Math.sin(ticks*.15);
        pose.pushPose();
        if (choice == 4) pose.mulPose(Axis.YP.rotationDegrees(ticks*2.4f));
        pose.translate(10,13.7f+bob*.67f,1);
        pose.mulPose(Axis.YP.rotationDegrees(choice==2 ? ticks*2 : 17*bob));
        if (choice==3) pose.scale(1-.05f*bob,1+.1f*bob,1-.05f*bob);
        draw.part(pose,model.base);
        if (choice==1) pose.mulPose(Axis.YP.rotationDegrees(ticks*23));
        if (choice==4) pose.mulPose(Axis.ZP.rotationDegrees(ticks*3));
        draw.part(pose,model.detail);
        pose.popPose();
    }

    private static Design makeCompanion(int choice) {
        CosmeticMesh m = new CosmeticMesh(), detail = new CosmeticMesh().luminous();
        switch (choice) {
            case 1 -> {
                m.box(0,0,0,3.6,2.4,2.75,VELVET);
                m.box(0,0,1.4,2.4,.82,.3,MINT);
                m.cylinder(1.2,.65,.45,.4,STEEL);
                for (int s : new int[]{-1,1}) {
                    m.box(2*s,0,0,.72,1.84,2.2,IVORY);
                    m.box(s*.83,0,-1.4,.61,.62,.22,ROSE);
                }
                detail.box(0,1.96,0,5.8,.21,.65,ICE);
                detail.box(0,1.96,0,.65,.23,5.8,ICE);
            }
            case 2 -> {
                m.box(0,0,0,3.5,3.5,3.5,INDIGO);
                for (int s : new int[]{-1,1}) {
                    detail.box(0,0,s*1.8,2,.58,.22,LILAC);
                    detail.box(s*1.8,0,0,.22,2,.58,ICE);
                }
            }
            case 3 -> {
                m.box(0,0,0,4,3.25,3.8,MINT);
                m.box(0,-.6,1.95,.8,.33,.2,JADE);
                for (int s : new int[]{-1,1}) {
                    m.box(s,0,1.92,.52,.86,.22,INK);
                    detail.box(s*1.35,-.48,1.94,.54,.29,.2,ROSE);
                    m.box(s,1.85,0,.64,.62,.64,JADE);
                }
            }
            case 4 -> {
                m.gem(0,0,0,1.65,4.7,LILAC,INDIGO);
                detail.ring(0,2.6,.25,.22,12,GOLD);
            }
            default -> throw new IllegalArgumentException("Unknown companion");
        }
        return new Design(m,detail);
    }

    static void hat(int index, float ticks, PoseStack pose, Draw draw) {
        int choice = Math.floorMod(index, HATS.length);
        Design model = HAT_MODELS[choice];
        if (model == null) HAT_MODELS[choice] = model = makeHat(choice);
        pose.pushPose();
        if (choice == 2) {
            pose.translate(0, (float) Math.sin(ticks * 0.09) * 0.34F, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(7));
            pose.mulPose(Axis.YP.rotationDegrees(ticks * 1.4F));
        }
        draw.part(pose, model.base);
        if (model.detail != null) {
            if (choice == 5) pose.mulPose(Axis.YP.rotationDegrees(ticks * 14));
            if (choice == 7) pose.mulPose(Axis.ZP.rotationDegrees((float) Math.sin(ticks * 0.15) * 5));
            if (choice == 11) pose.translate(3.2f * (float)Math.sin(ticks * .13), 0, 0);
            draw.part(pose, model.detail);
        }
        pose.popPose();
    }

    private static Design makeHat(int choice) {
        CosmeticMesh m = new CosmeticMesh();
        CosmeticMesh extra = null;
        switch (choice) {
            case 0 -> {
                // A square circlet hugs the skin layer and leaves its top open.
                for (int side : new int[]{-1, 1}) {
                    for (int trim = 0; trim < 3; trim++) {
                        double y = trim * 0.75 - 0.7;
                        double h = trim == 1 ? 1.23 : 0.34;
                        int color = trim == 1 ? GOLD : trim == 0 ? BRONZE : LIGHT;
                        m.box(0, y, side * 4.62, 9.65, h, 0.42, color);
                        m.box(side * 4.62, y, 0, 0.42, h, 8.82, color);
                    }
                    for (int i = -1; i <= 1; i++) {
                        double height = i == 0 ? 3.55 : 2.1;
                        double offset = 2.86 * i;
                        m.rod(offset, 0.95, 4.56 * side, offset, height, 4.95 * side, 0.96, 0.18, 4, GOLD);
                        m.rod(4.56 * side, 0.95, offset, 4.95 * side, height, offset, 0.96, 0.18, 4, GOLD);
                        m.gem(offset, height, side * 4.95, 0.36, 0.87, LIGHT, GOLD);
                        m.gem(side * 4.95, height, offset, 0.36, 0.87, LIGHT, GOLD);
                    }
                    m.gem(0, 0.53, side * 4.99, 0.85, 2.08, ROSE, RED);
                    m.gem(side * 4.99, 0.53, 0, 0.74, 1.74, MINT, JADE);
                }
            }
            case 1 -> {
                m.cylinder(0, 0.46, 6.85, 6.79, INK);
                m.ring(0.28, 6.78, 0.25, 0.35, 24, VELVET);
                m.cylinder(0.46, 6.2, 4.44, 4.9, INK);
                m.cylinder(6.66, 0.43, 4.98, 4.86, VELVET);
                m.ring(1.35, 4.53, 0.31, 1.48, 24, RED);
                m.box(0, 1.36, 4.71, 1.92, 1.54, 0.23, GOLD);
                m.box(0, 1.36, 4.86, 1.29, 0.9, 0.15, INK);
            }
            case 2 -> {
                m.ring(2.42, 4.9, 0.79, 0.45, 40, GOLD);
                m.ring(2.49, 4.92, 0.33, 0.52, 40, LIGHT);
                m.ring(2.64, 3.84, 0.2, 0.22, 32, IVORY);
                for (int i = 0; i < 8; i++) {
                    double angle = Math.TAU * i / 8;
                    m.gem(4.9 * Math.cos(angle), 2.48, 4.9 * Math.sin(angle), 0.52, i % 2 == 0 ? 2.2 : 1.2, IVORY, GOLD);
                }
            }
            case 3 -> {
                m.cylinder(0, 0.52, 7.18, 6.95, INK);
                m.ring(0.19, 7.06, 0.31, 0.39, 28, INDIGO);
                m.cylinder(0.52, 3.7, 4.78, 3.37, INDIGO);
                m.ring(1.49, 4.53, 0.49, 0.94, 24, VELVET);
                m.gem(0, 1.72, 4.87, 0.94, 2.18, LIGHT, GOLD);
                m.rod(0, 4.04, 0, -0.78, 7.36, 0, 3.49, 2.01, 16, INDIGO);
                m.rod(-0.78, 6.97, 0, -2.54, 9.16, 0, 2.12, 1.01, 16, 0x6954BD);
                m.rod(-2.27, 9, 0, -4.94, 8.68, 0, 1.1, 0.05, 12, 0x7863C6);
                m.gem(-4.94, 8.25, 0, 0.53, 1.62, LIGHT, GOLD);
                m.gem(1.22, 3.23, 3.58, 0.45, 1.33, IVORY, GOLD);
                m.gem(-1.44, 4.81, 3, 0.3, 0.92, LIGHT, GOLD);
            }
            case 4 -> {
                for (int s : new int[]{-1, 1}) {
                    m.rod(s * 3.5, -0.42, 0, s * 5.45, 0.96, -0.4, 1.65, 1.49, 10, BRONZE);
                    m.rod(s * 5.12, 0.59, -0.36, s * 6.71, 2.47, -0.83, 1.56, 1.09, 10, 0xC99162);
                    m.rod(s * 6.5, 2.16, -0.81, s * 6.7, 4.56, -0.38, 1.14, 0.61, 10, 0xEAC89A);
                    m.rod(s * 6.72, 4.34, -0.44, s * 5.68, 6.34, 0.78, 0.66, 0.03, 10, IVORY);
                    m.rod(s * 4.29, 0.11, -0.15, s * 4.68, 0.4, -0.23, 1.71, 1.71, 10, GOLD);
                }
            }
            case 5 -> {
                m.cylinder(-0.22, 0.86, 5.44, 5.33, BLUE);
                m.cylinder(0.64, 1.74, 5.28, 3.78, 0x386DC0);
                m.cylinder(2.38, 0.94, 3.79, 1.18, BLUE);
                m.box(0, 0.13, 5.18, 6.55, 0.5, 3.69, 0x35578C);
                m.rod(0, 3.31, 0, 0, 4.66, 0, 0.38, 0.33, 8, GOLD);
                extra = new CosmeticMesh();
                for (int s : new int[]{-1, 1}) {
                    extra.box(2.71 * s, 4.53, 0, 4.85, 0.35, 1.14, s < 0 ? RED : GOLD);
                    extra.box(4.55 * s, 4.55, 0, 0.57, 0.38, 1.16, IVORY);
                }
                extra.gem(0, 4.65, 0, 0.87, 1.7, LIGHT, BRONZE);
            }
            case 6 -> {
                m.ring(0.46, 5.15, 0.64, 0.65, 20, JADE);
                for (int i = 0; i < 10; i++) {
                    double a = Math.TAU * i / 10;
                    double x = Math.cos(a), z = Math.sin(a);
                    m.rod(4.8 * x, 0.18, 4.8 * z, 5.72 * x - z, 1.7, 5.72 * z + x, 0.52, 0, 5, MINT);
                    for (int j = 0; j < 5; j++) {
                        double b = Math.TAU * j / 5;
                        double d = Math.cos(b) * 0.72;
                        m.gem(5.28 * x - z * d, 1.21 + 0.74 * Math.sin(b), 5.28 * z + x * d,
                            0.54, 1.06, i % 2 == 0 ? IVORY : ROSE, i % 2 == 0 ? LIGHT : RED);
                    }
                    m.gem(x * 5.78, 1.2, z * 5.78, 0.56, 1.09, LIGHT, GOLD);
                }
            }
            case 7 -> {
                m.cylinder(0, 0.93, 2.03, 1.45, INK);
                m.cylinder(0.93, 0.51, 1.43, 1.12, STEEL);
                extra = new CosmeticMesh();
                extra.rod(0, 1.21, 0, 0, 6.32, 0, 0.27, 0.17, 8, STEEL);
                extra.gem(0, 6.48, 0, 1.24, 2.74, ROSE, RED);
                extra.ring(6.44, 1.2, 0.26, 0.27, 12, IVORY);
            }
            case 8 -> {
                m.cylinder(0.02, 0.49, 8.55, 8.33, 0xD79751);
                m.ring(0.67, 8.39, 0.57, 0.81, 28, GOLD);
                m.ring(0.97, 8.39, 0.6, 0.22, 28, RED);
                m.cylinder(0.51, 3.29, 4.6, 3.1, 0xEBB961);
                m.cylinder(3.8, 1.17, 3.1, 1.9, LIGHT);
                m.ring(1.24, 4.36, 0.65, 0.89, 24, JADE);
                for (int i = 0; i < 18; i++) {
                    double a = i * Math.TAU / 18;
                    m.gem(6.75 * Math.cos(a), 0.59, 6.75 * Math.sin(a), 0.61, 0.32, i % 2 == 0 ? RED : JADE, BRONZE);
                }
            }
            case 9 -> {
                m.box(0, 1.05, 0, 9.46, 3.36, 9.46, BLUE);
                m.box(0, 3.27, 0, 8.35, 1.26, 8.35, BLUE);
                m.box(0, 4.32, 0, 6.41, 0.94, 6.41, 0x4477B1);
                m.box(0, 0.11, 0, 9.96, 1.93, 9.96, 0x305182);
                for (int i = -4; i <= 4; i++) {
                    for (int s : new int[]{-1, 1}) {
                        m.box(i, 0.12, s * 5, 0.49, 1.72, 0.13, 0x40669B);
                        m.box(s * 5, 0.12, i, 0.13, 1.72, 0.49, 0x40669B);
                    }
                }
                m.box(0, 1.57, 0, 9.56, 0.55, 9.56, ICE);
                m.box(-2.59, 0.25, 5.16, 1.56, 1.5, 0.23, IVORY);
                m.gem(-2.59, 0.24, 5.33, 0.52, 1.12, BLUE, INDIGO);
                m.box(0, 5.58, 0, 2.45, 2.38, 2.45, IVORY);
                m.box(0, 5.58, 0, 3.28, 1.67, 1.67, LIGHT);
            }
            case 10 -> {
                m.cylinder(0, 0.41, 8.12, 8.02, BRONZE);
                m.cylinder(0.41, 4.89, 8.02, 0.63, 0xE3B36A);
                for (int i = 0; i < 24; i++) {
                    double a = i * Math.TAU / 24;
                    m.rod(7.99 * Math.cos(a), 0.43, 7.99 * Math.sin(a),
                        0.51 * Math.cos(a), 5.29, 0.51 * Math.sin(a), 0.085, 0.058, 4, 0xB78245);
                }
                m.cylinder(5.28, 0.48, 0.74, 0.47, RED);
                m.ring(0.31, 8.04, 0.28, 0.26, 24, 0x734731);
            }
            case 11 -> {
                m.box(0,-5,4.62,9.4,2.35,.65,INK);
                m.box(0,-5,5,8.6,1.12,.22,BLUE);
                for (int s : new int[]{-1,1}) {
                    m.box(s*4.53,-5,1.45,.65,1.37,6.45,VELVET);
                    m.box(s*4.74,-5,0,.75,2.7,2.4,STEEL);
                }
                extra = new CosmeticMesh().luminous();
                extra.box(0,-5,5.16,1.95,.75,.16,ICE);
            }
            default -> throw new IllegalArgumentException("Unknown hat");
        }
        return new Design(m, extra);
    }

    static void aura(int index, float ticks, PoseStack pose, Draw draw) {
        aura(index, ticks, pose, 0, draw);
    }

    static void aura(int index, float ticks, PoseStack pose, float lift, Draw draw) {
        int choice = Math.floorMod(index, AURAS.length);
        Design model = AURA_MODELS[choice];
        if (model == null) AURA_MODELS[choice] = model = makeAura(choice);
        pose.pushPose();
        switch (choice) {
            case 0, 1, 2, 5, 7 -> {
                float tilt = switch (choice) { case 0 -> 22; case 1 -> -11; case 7 -> 28; default -> 0; };
                pose.mulPose(Axis.ZP.rotationDegrees(tilt));
                pose.mulPose(Axis.YP.rotationDegrees(ticks * (choice == 5 ? 0.74F : 1.52F)));
                draw.part(pose, model.base);
                if (model.detail != null) {
                    pose.mulPose(Axis.YP.rotationDegrees(-ticks * 2.4F));
                    draw.part(pose, model.detail);
                }
            }
            case 3, 4 -> {
                int count = choice == 3 ? 13 : 6;
                for (int i = 0; i < count; i++) {
                    double age = (ticks / (choice == 3 ? 43.0 : 77.0) + i * 0.61803398875) % 1;
                    float scale = (float) Math.sin(Math.PI * age);
                    if (scale < 0.001F) continue;
                    pose.pushPose();
                    pose.mulPose(Axis.YP.rotationDegrees(360F * i / count + ticks * 0.86F));
                    pose.translate(0, (float) (age * 24 - 13), 11 + (i % 3));
                    pose.scale(scale, scale, scale);
                    draw.part(pose, model.base);
                    pose.popPose();
                }
            }
            case 6 -> {
                pose.mulPose(Axis.YP.rotationDegrees(ticks * 1.32F));
                pose.translate(0, (float) Math.sin(ticks * 0.12) * 0.6F, 0);
                draw.part(pose, model.base);
            }
            case 8, 10, 11, 12 -> {
                float beat = (float) Math.sin(ticks * 0.135) * (1 - .7f * lift) - lift;
                for (int side = -1; side <= 1; side += 2) {
                    pose.pushPose();
                    pose.translate(side * 2.4F, 5.8F, -3.85F);
                    pose.mulPose(Axis.YP.rotationDegrees(side * (26 + 15 * beat)));
                    pose.mulPose(Axis.ZP.rotationDegrees(side * (6 + 4 * beat + lift * 19)));
                    if (choice == 10) pose.mulPose(Axis.ZP.rotationDegrees(-side * 32 * (1-lift)));
                    draw.part(pose, side == 1 ? model.base : model.detail);
                    pose.popPose();
                }
            }
            case 9 -> {
                for (int i = 0; i < 3; i++) {
                    float phase = (ticks / 54F + i / 3.0F) % 1;
                    float radius = 0.72F + 0.84F * phase;
                    float fade = (float) Math.sin(phase * Math.PI);
                    pose.pushPose();
                    pose.translate(0, -11.8F + phase * 3.5F, 0);
                    pose.scale(radius, Math.max(0.01F, fade), radius);
                    draw.part(pose, model.base);
                    pose.popPose();
                }
            }
            case 13,14,15,16,17 -> {
                pose.translate(0, 3.5f, -4.15f);
                if (choice == 13 || choice == 14) pose.mulPose(Axis.ZP.rotationDegrees(-36));
                if (choice == 16) {
                    pose.translate(0,4,0);
                    pose.mulPose(Axis.ZP.rotationDegrees((float)Math.sin(.16*ticks)*(5+12*lift)));
                    pose.translate(0,-4,0);
                }
                draw.part(pose,model.base);
                if (model.detail != null) {
                    if (choice == 17) pose.mulPose(Axis.YP.rotationDegrees(ticks*3));
                    draw.part(pose,model.detail);
                }
            }
            case 18 -> {
                draw.part(pose,model.base);
                float pulse = 1 + .12f*(float)Math.sin(ticks*.17);
                pose.translate(0,4,3.9f);
                pose.scale(pulse,pulse,pulse);
                draw.part(pose,model.detail);
            }
        }
        pose.popPose();
    }

    private static Design makeAura(int choice) {
        CosmeticMesh m = new CosmeticMesh();
        CosmeticMesh extra = null;
        switch (choice) {
            case 0 -> {
                m.ring(0, 12.5, 0.38, 0.34, 48, BLUE);
                for (int i = 0; i < 3; i++) {
                    double angle = i * Math.TAU / 3;
                    m.gem(12.5 * Math.cos(angle), 0, 12.5 * Math.sin(angle), 1.62, 4.03, ICE, BLUE);
                }
                extra = new CosmeticMesh();
                for (int i = 0; i < 5; i++) {
                    double a = i * Math.TAU / 5;
                    extra.gem(10.8 * Math.cos(a), 1.7 * Math.sin(2 * a), 10.8 * Math.sin(a), 0.7, 1.84, IVORY, GOLD);
                }
            }
            case 1 -> {
                m.ring(0, 11.52, 0.5, 0.56, 48, INDIGO);
                m.ring(0.75, 11.52, 0.17, 0.18, 48, LILAC);
                for (int i = 0; i < 12; i++) {
                    double a = i * Math.TAU / 12;
                    m.gem(11.52 * Math.cos(a), 0.1, 11.52 * Math.sin(a), 0.73, i % 3 == 0 ? 3.84 : 1.9, LILAC, INDIGO);
                }
            }
            case 2 -> {
                for (int strand = 0; strand < 2; strand++) {
                    for (int i = 0; i <= 23; i++) {
                        double a = strand * Math.PI + i * 0.31;
                        double scale = 0.42 + 0.57 * Math.sin(i * Math.PI / 23);
                        m.gem(11.8 * Math.cos(a), i - 11.5, 11.8 * Math.sin(a), scale, scale * 2.3,
                            strand == 0 ? ROSE : ICE, strand == 0 ? RED : BLUE);
                    }
                }
            }
            case 3 -> {
                m.gem(0, 0, 0, 0.83, 2.62, 0xF48C39, RED);
                m.gem(-0.18, 1.36, 0, 0.45, 1.69, LIGHT, GOLD);
                m.gem(0.49, 2.92, 0.05, 0.26, 0.56, LIGHT, 0xFF9D4C);
            }
            case 4 -> {
                m.box(0, -1.22, 0, 0.92, 0.74, 0.65, RED);
                m.box(0, -0.48, 0, 2.42, 0.75, 0.86, 0xDE4360);
                m.box(0, 0.33, 0, 3.69, 0.89, 0.99, 0xF75679);
                for (int side : new int[]{-1, 1}) m.box(side * 0.96, 1.12, 0, 1.21, 0.71, 0.76, ROSE);
                m.box(-1.1, 0.5, 0.53, 0.44, 0.44, 0.12, IVORY);
            }
            case 5 -> {
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.TAU / 8;
                    double x = Math.cos(a) * 11.8, z = Math.sin(a) * 11.8;
                    double dx = -Math.sin(a) * 1.46, dz = Math.cos(a) * 1.46;
                    double y = i % 2 == 0 ? 1.9 : -1.9;
                    m.rod(x, y - 2.9, z, x, y + 2.9, z, 0.21, 0.21, 5, LILAC);
                    for (int s : new int[]{-1, 1}) {
                        m.rod(x, y + s * 2.13, z, x + dx * s, y, z + dz * s, 0.18, 0.18, 5, ICE);
                        m.rod(x + dx * s, y, z + dz * s, x, y - s * 1.03, z, 0.18, 0.18, 5, LILAC);
                    }
                    m.gem(x, y + 3.45, z, 0.43, 1.13, LIGHT, GOLD);
                }
            }
            case 6 -> {
                for (int i = 0; i < 5; i++) {
                    double a = i * Math.TAU / 5;
                    double x = Math.cos(a) * 11.7, z = Math.sin(a) * 11.7;
                    double dx = -Math.sin(a), dz = Math.cos(a);
                    double y = 2.9 * Math.sin(2 * a);
                    m.rod(x - dx, y + 5, z - dz, x + dx * 1.48, y + 0.51, z + dz * 1.48, 0.08, 0.55, 4, ICE);
                    m.rod(x + dx * 1.48, y + 0.51, z + dz * 1.48, x - dx, y - 0.27, z - dz, 0.55, 0.58, 4, BLUE);
                    m.rod(x - dx, y - 0.27, z - dz, x + dx * 1.28, y - 5, z + dz * 1.28, 0.58, 0.04, 4, ICE);
                }
            }
            case 7 -> {
                extra = new CosmeticMesh();
                for (int i = 0; i < 32; i++) {
                    double a = Math.TAU * i / 32;
                    double r = 10.4 + 4.1 * i / 32;
                    double size = i % 8 == 0 ? 1.2 : i % 3 == 0 ? 0.75 : 0.46;
                    m.gem(r * Math.cos(a), 1.55 * Math.sin(a * 3), r * Math.sin(a), size, size * 2.4, LILAC, INDIGO);
                    if (i % 3 == 0) extra.gem(12.8 * Math.cos(a), 2.13 * Math.sin(a * 2), 12.8 * Math.sin(a),
                        size * 0.82, size * 2.6, i % 2 == 0 ? ICE : LIGHT, BLUE);
                }
            }
            case 8 -> {
                // Sweep three overlapping rows of tapered feathers from a shoulder hinge.
                m.rod(0, 0, 0, 7.4, 5.89, -1.2, 1.16, 1.47, 8, GOLD);
                m.rod(7.4, 5.89, -1.2, 16.7, 8.84, -2.4, 1.47, 0.13, 8, LIGHT);
                for (int i = 0; i < 9; i++) {
                    double u = i / 8.0;
                    double x = 0.75 + 13.7 * u;
                    double y = 0.3 + 6.8 * Math.sqrt(u);
                    double z = -0.18 - u * 2;
                    m.feather(x, y, z, 3.2 + 6.1 * u, -10.8 + 7.3 * u, -1.6 - u,
                        1.48, 0xD6E7FA, 0x8FA9CF);
                    m.feather(x, y + 0.65, z - 0.85, 2.5 + 3.4 * u, -6.85 + 4.4 * u, -1.62,
                        1.37, 0xFBF6EC, 0xB6CBE6);
                    m.feather(x, y + 1.2, z - 1.32, 1.5 + 1.4 * u, -3.4 + 1.65 * u, -1.04,
                        1.2, IVORY, LIGHT);
                }
                m.gem(0.83, 0, -2, 1.39, 3.98, LIGHT, GOLD);
                extra = m.mirroredX();
            }
            case 9 -> m.ring(0, 11.82, 0.34, 0.55, 48, MINT);
            case 10,11,12 -> {
                if (choice == 11) m.luminous();
                m.rod(0,0,0,7,5,-1,1,1.22,6,choice==11 ? ICE : INK);
                m.rod(7,5,-1,18,7,-2,1.18,.15,5,choice==12 ? RED : BLUE);
                for (int i=0;i<6;i++) {
                    double x=1+2.65*i, y=i<3 ? .72*x : 5+.19*(x-7);
                    double z=-.15*x, length=10-i;
                    if (choice==10) {
                        m.rod(x,y,z,x+4+i,-length+y,z-2,1.55,.34,4,STEEL);
                        m.rod(x,y,z-.95,x+4+i,y-length,z-2.42,.42,.08,4,MINT);
                        m.rod(x,y,z+1,x,y,z-1.3,.88,.88,8,VELVET);
                    } else if (choice==11) {
                        m.gem(x,y,z,.95,2.5,IVORY,ICE);
                        m.feather(x,y,z,5+i,-length,-2,1.27,i%2==0 ? ICE : LILAC,BLUE);
                    } else if (i!=2) {
                        m.feather(x,y,z,3+i,-length*(i%2==0 ? 1 : .46),-2,1.75,VELVET,RED);
                        m.rod(x,y,z,x+3+i,y-length,z-2,.39,0,5,BRONZE);
                    }
                }
                extra=m.mirroredX();
            }
            case 13 -> {
                m.cylinder(-6,10,1.35,1.86,BRONZE);
                m.ring(3.7,1.82,.34,.85,10,GOLD);
                m.ring(-5.6,1.38,.3,.7,10,INK);
                for (int i=-1;i<=1;i++) {
                    m.rod(i,3,0,i*1.55,9-i,0,.19,.19,5,IVORY);
                    m.box(i*1.5,8-i,0,.87,2.2,.42,RED);
                }
            }
            case 14 -> {
                m.rod(0,-11,0,0,5,0,.54,.9,6,INK);
                m.cylinder(-11,.8,.57,.61,GOLD);
                m.cylinder(5,.55,2,2,GOLD);
                m.cylinder(5.55,5,.56,.56,RED);
                for(int i=0;i<5;i++) m.ring(6+i,.57,.13,.38,8,INK);
            }
            case 15 -> {
                m.box(0,0,-.52,7.9,9.3,3.6,JADE);
                m.box(0,-1.7,-2.88,6.1,4,1.48,BRONZE);
                m.box(0,2.8,-2.52,7.9,2,.88,MINT);
                for(int s:new int[]{-1,1}) m.box(s*2,1.2,-3.02,.86,4.4,.5,GOLD);
                m.rod(-4.6,5,0,4.6,5,0,1.45,1.45,8,IVORY);
            }
            case 16 -> {
                m.ring(0,1.99,.18,.4,8,BRONZE);
                for(int i=0;i<4;i++) {
                    double a=i*Math.PI/2+Math.PI/4;
                    m.box(Math.cos(a)*2,0,Math.sin(a)*2,.38,5,.38,BRONZE);
                }
                m.cylinder(-3,.8,2.4,2.25,INK);
                m.cylinder(2.2,1.5,2.48,.74,INK);
                m.cylinder(3.7,.8,.72,.72,GOLD);
                extra=new CosmeticMesh().luminous();
                extra.box(0,0,0,2.65,4.4,2.65,LIGHT);
            }
            case 17 -> {
                for(int s:new int[]{-1,1}) {
                    m.box(s*3,0,0,1.6,8,2.6,VELVET);
                    m.box(0,s*4,0,6.6,1.2,2.6,STEEL);
                    m.box(s*3,0,-1.38,.7,5,.28,MINT);
                }
                extra=new CosmeticMesh().luminous();
                extra.gem(0,0,0,2,6,ICE,BLUE);
            }
            case 18 -> {
                for(int s:new int[]{-1,1}) {
                    m.box(s*6,9,0,5.4,2.1,6.4,VELVET);
                    m.box(s*7,7.25,0,3.7,1.65,6,STEEL);
                    m.box(s*6,9,0,5.55,.38,6.58,MINT);
                    m.rod(s*4,8,3.24,0,4,3.24,.52,.52,4,GOLD);
                }
                extra=new CosmeticMesh().luminous();
                extra.gem(0,0,0,1.27,3.6,MINT,JADE);
            }
            default -> throw new IllegalArgumentException("Unknown aura");
        }
        return new Design(m, extra);
    }
}
