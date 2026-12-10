package com.example.examplemod.client.cosmetic;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.client.module.ModuleManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;

/** Hats and auras rendered with the same kind of model and texture the capes use. */
public final class WornCosmetics {

    private static final int SIZE = 64;
    private static Model<Unit>[] hats;
    private static Model<Unit>[] auras;
    private static Model<Unit>[] aurasFlat;
    private static Identifier[] hatTextures;
    private static Identifier[] auraTextures;
    private static boolean ready;

    private WornCosmetics() {
    }

    public static Identifier hatTexture(int choice) {
        prepare();
        return ready ? hatTextures[Math.floorMod(choice, hatTextures.length)] : null;
    }

    public static Identifier auraTexture(int choice) {
        prepare();
        return ready ? auraTextures[Math.floorMod(choice, auraTextures.length)] : null;
    }

    public static void submit(AvatarRenderState state, PoseStack pose, SubmitNodeCollector collector) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || state.id != client.player.getId() || state.isInvisible
            || !ModuleManager.COSMETICS.isEnabled()) {
            return;
        }
        prepare();
        if (!ready) {
            return;
        }
        int light = state.lightCoords;
        if (ModuleManager.COSMETICS.areHatsEnabled() && !client.options.getCameraType().isFirstPerson()) {
            int choice = Math.floorMod(ModuleManager.COSMETICS.getHatChoice(), hats.length);
            pose.pushPose();
            pose.translate(0.0, state.boundingBoxHeight - (state.isCrouching ? 0.22 : 0.12), 0.0);
            pose.mulPose(Axis.YP.rotationDegrees(180.0F - state.bodyRot));
            pose.mulPose(Axis.XP.rotationDegrees(state.xRot));
            pose.scale(-1.0F, -1.0F, 1.0F);
            Model<Unit> hat = hats[choice];
            collector.submitModel(hat, Unit.INSTANCE, pose, hat.renderType(hatTextures[choice]), light,
                OverlayTexture.NO_OVERLAY, ModuleManager.COSMETICS.hatTint(), null, 0, null);
            pose.popPose();
        }
        if (ModuleManager.COSMETICS.areAurasEnabled()) {
            int choice = Math.floorMod(ModuleManager.COSMETICS.getAuraChoice(), auras.length);
            pose.pushPose();
            pose.translate(0.0, state.boundingBoxHeight * 0.55, 0.0);
            pose.mulPose(Axis.YP.rotationDegrees(choice == 8 ? 180.0F - state.bodyRot : state.ageInTicks * 3.0F));
            pose.scale(-1.0F, -1.0F, 1.0F);
            Model<Unit> aura = aurasFlat[choice];
            collector.submitModel(aura, Unit.INSTANCE, pose, auraTextures[choice], light,
                OverlayTexture.NO_OVERLAY, -1, null);
            pose.popPose();
        }
    }

    private static void prepare() {
        if (ready) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getTextureManager() == null) {
            return;
        }
        hats = new Model[] {
            model(0, WornCosmetics::crown), model(0, WornCosmetics::topHat), model(0, WornCosmetics::halo),
            model(0, WornCosmetics::wizard), model(0, WornCosmetics::horns), model(0, WornCosmetics::propeller),
            model(0, WornCosmetics::flower), model(0, WornCosmetics::antenna), model(0, WornCosmetics::sombrero),
            model(0, WornCosmetics::beanie), model(0, WornCosmetics::conicalHat)
        };
        auras = new Model[] {
            model(1, WornCosmetics::lantern), model(1, WornCosmetics::lantern), model(1, WornCosmetics::lantern),
            model(1, WornCosmetics::lantern), model(1, WornCosmetics::lantern), model(1, WornCosmetics::runes),
            model(1, WornCosmetics::lantern), model(1, WornCosmetics::lantern), model(1, WornCosmetics::wings),
            model(1, WornCosmetics::lantern)
        };
        aurasFlat = new Model[] {
            model(2, WornCosmetics::lantern), model(2, WornCosmetics::lantern), model(2, WornCosmetics::lantern),
            model(2, WornCosmetics::lantern), model(2, WornCosmetics::lantern), model(2, WornCosmetics::runes),
            model(2, WornCosmetics::lantern), model(2, WornCosmetics::lantern), model(2, WornCosmetics::wings),
            model(2, WornCosmetics::lantern)
        };
        hatTextures = new Identifier[hats.length];
        auraTextures = new Identifier[auras.length];
        for (int index = 0; index < hats.length; index++) {
            hatTextures[index] = register(client, "library/hats/" + index, paintHat(index), false);
        }
        for (int index = 0; index < auras.length; index++) {
            auraTextures[index] = register(client, "library/auras/" + index, paintAura(index), true);
        }
        ready = true;
    }

    private static Model<Unit> model(int layer,
                                    java.util.function.Consumer<net.minecraft.client.model.geom.builders.PartDefinition> build) {
        MeshDefinition mesh = new MeshDefinition();
        build.accept(mesh.getRoot());
        ModelPart root = LayerDefinition.create(mesh, SIZE, SIZE).bakeRoot();
        java.util.function.Function<Identifier, net.minecraft.client.renderer.rendertype.RenderType> type = switch (layer) {
            case 1 -> RenderTypes::entityTranslucentEmissive;
            case 2 -> RenderTypes::entityTranslucent;
            default -> RenderTypes::entityCutout;
        };
        return new Model<>(root, type) {
            @Override
            public void setupAnim(Unit unit) {
            }
        };
    }

    private static void crown(net.minecraft.client.model.geom.builders.PartDefinition root) {
        root.addOrReplaceChild("band", box(8, 8, -4.6F, -2.2F, -4.6F, 9.2F, 2.2F, 9.2F), PartPose.ZERO);
        root.addOrReplaceChild("rim", box(32, 32, -5.0F, -0.4F, -5.0F, 10.0F, 0.6F, 10.0F), PartPose.ZERO);
        for (int point = 0; point < 8; point++) {
            float angle = point / 8.0F * ((float) Math.PI * 2.0F);
            float x = (float) Math.sin(angle) * 3.4F;
            float z = (float) Math.cos(angle) * 3.4F;
            root.addOrReplaceChild("base" + point, box(8, 8, -0.7F, -4.2F, -0.7F, 1.4F, 2.2F, 1.4F), PartPose.offset(x, 0.0F, z));
            root.addOrReplaceChild("tip" + point, box(32, 8, -0.35F, -6.6F, -0.35F, 0.7F, 2.6F, 0.7F), PartPose.offset(x, 0.0F, z));
        }
        root.addOrReplaceChild("jewel", box(32, 8, -1.1F, -3.2F, -4.9F, 2.2F, 1.6F, 0.6F), PartPose.ZERO);
    }

    private static void topHat(net.minecraft.client.model.geom.builders.PartDefinition root) {
        root.addOrReplaceChild("brim", box(8, 8, -6.5F, -0.7F, -6.5F, 13.0F, 0.7F, 13.0F), PartPose.ZERO);
        root.addOrReplaceChild("brim2", box(32, 32, -5.4F, -1.2F, -5.4F, 10.8F, 0.6F, 10.8F), PartPose.ZERO);
        root.addOrReplaceChild("crown", box(8, 8, -3.1F, -8.4F, -3.1F, 6.2F, 7.4F, 6.2F), PartPose.ZERO);
        root.addOrReplaceChild("lip", box(32, 8, -3.4F, -8.8F, -3.4F, 6.8F, 0.7F, 6.8F), PartPose.ZERO);
        root.addOrReplaceChild("band", box(32, 32, -3.3F, -2.4F, -3.3F, 6.6F, 1.3F, 6.6F), PartPose.ZERO);
    }

    private static void halo(net.minecraft.client.model.geom.builders.PartDefinition root) {
        int pieces = 16;
        for (int piece = 0; piece < pieces; piece++) {
            float angle = piece / (float) pieces * ((float) Math.PI * 2.0F);
            root.addOrReplaceChild("arc" + piece, box(32, 8, -0.7F, -0.35F, -0.7F, 1.4F, 0.7F, 1.4F),
                PartPose.offsetAndRotation((float) Math.sin(angle) * 4.6F, -7.5F, (float) Math.cos(angle) * 4.6F, 0.0F, -angle, 0.0F));
        }
    }

    private static void wizard(net.minecraft.client.model.geom.builders.PartDefinition root) {
        root.addOrReplaceChild("brim", box(8, 8, -6.2F, -0.6F, -6.2F, 12.4F, 0.6F, 12.4F), PartPose.ZERO);
        float[] radii = {3.4F, 2.9F, 2.4F, 1.9F, 1.4F, 0.9F, 0.45F};
        for (int layer = 0; layer < radii.length; layer++) {
            float radius = radii[layer];
            float y = -1.2F - layer * 1.7F;
            root.addOrReplaceChild("cone" + layer, box(8, 8, -radius, y - 1.7F, -radius, radius * 2.0F, 1.7F, radius * 2.0F), PartPose.ZERO);
        }
        root.addOrReplaceChild("star", box(32, 8, -0.6F, -14.2F, -0.6F, 1.2F, 1.2F, 1.2F), PartPose.ZERO);
        root.addOrReplaceChild("band", box(32, 32, -3.6F, -2.0F, -3.6F, 7.2F, 0.8F, 7.2F), PartPose.ZERO);
    }

    private static void horns(net.minecraft.client.model.geom.builders.PartDefinition root) {
        horn(root, "l", -3.2F, 1.0F);
        horn(root, "r", 3.2F, -1.0F);
    }

    private static void horn(net.minecraft.client.model.geom.builders.PartDefinition root, String name, float side, float lean) {
        float x = side;
        float y = -0.4F;
        for (int segment = 0; segment < 6; segment++) {
            float size = 1.5F - segment * 0.2F;
            y -= 1.35F;
            x += lean * 0.55F;
            root.addOrReplaceChild(name + segment, box(8, 8, -size / 2.0F, -1.3F, -size / 2.0F, size, 1.4F, size),
                PartPose.offsetAndRotation(x, y, 0.0F, -0.15F * segment, 0.0F, lean * 0.18F));
        }
    }

    private static void propeller(net.minecraft.client.model.geom.builders.PartDefinition root) {
        root.addOrReplaceChild("cap", box(8, 8, -3.6F, -2.4F, -3.6F, 7.2F, 2.4F, 7.2F), PartPose.ZERO);
        root.addOrReplaceChild("dome", box(32, 8, -2.2F, -3.6F, -2.2F, 4.4F, 1.4F, 4.4F), PartPose.ZERO);
        root.addOrReplaceChild("hub", box(32, 32, -0.8F, -4.6F, -0.8F, 1.6F, 1.2F, 1.6F), PartPose.ZERO);
        root.addOrReplaceChild("bladeA", box(8, 8, -7.5F, -4.9F, -0.35F, 6.2F, 0.35F, 0.7F), PartPose.ZERO);
        root.addOrReplaceChild("bladeB", box(8, 8, 1.3F, -4.9F, -0.35F, 6.2F, 0.35F, 0.7F), PartPose.ZERO);
        root.addOrReplaceChild("bladeC", box(8, 8, -0.35F, -4.9F, -7.5F, 0.7F, 0.35F, 6.2F), PartPose.ZERO);
        root.addOrReplaceChild("bladeD", box(8, 8, -0.35F, -4.9F, 1.3F, 0.7F, 0.35F, 6.2F), PartPose.ZERO);
    }

    private static void flower(net.minecraft.client.model.geom.builders.PartDefinition root) {
        root.addOrReplaceChild("cap", box(8, 8, -3.2F, -1.4F, -3.2F, 6.4F, 1.4F, 6.4F), PartPose.ZERO);
        for (int petal = 0; petal < 8; petal++) {
            float angle = petal / 8.0F * ((float) Math.PI * 2.0F);
            root.addOrReplaceChild("petal" + petal, box(32, 8, -1.1F, -0.25F, 2.4F, 2.2F, 0.5F, 3.4F),
                PartPose.offsetAndRotation(0.0F, -1.6F, 0.0F, 0.55F, angle, 0.0F));
        }
        root.addOrReplaceChild("core", box(32, 32, -1.3F, -2.5F, -1.3F, 2.6F, 1.3F, 2.6F), PartPose.ZERO);
        root.addOrReplaceChild("core2", box(32, 8, -0.7F, -3.2F, -0.7F, 1.4F, 0.9F, 1.4F), PartPose.ZERO);
    }

    private static void antenna(net.minecraft.client.model.geom.builders.PartDefinition root) {
        root.addOrReplaceChild("cap", box(8, 8, -3.4F, -1.2F, -3.4F, 6.8F, 1.2F, 6.8F), PartPose.ZERO);
        root.addOrReplaceChild("stalk", box(8, 8, -0.28F, -7.4F, -0.28F, 0.56F, 6.4F, 0.56F), PartPose.ZERO);
        root.addOrReplaceChild("ball", box(32, 8, -1.3F, -9.4F, -1.3F, 2.6F, 2.2F, 2.6F), PartPose.ZERO);
        root.addOrReplaceChild("ball2", box(32, 32, -0.7F, -10.2F, -0.7F, 1.4F, 1.0F, 1.4F), PartPose.ZERO);
    }

    private static void sombrero(net.minecraft.client.model.geom.builders.PartDefinition root) {
        root.addOrReplaceChild("brim", box(8, 8, -8.5F, -0.45F, -8.5F, 17.0F, 0.45F, 17.0F), PartPose.ZERO);
        root.addOrReplaceChild("edge", box(32, 32, -8.8F, -0.2F, -8.8F, 17.6F, 0.35F, 17.6F), PartPose.ZERO);
        float[] radii = {3.2F, 2.6F, 2.0F, 1.3F};
        for (int layer = 0; layer < radii.length; layer++) {
            float radius = radii[layer];
            root.addOrReplaceChild("crown" + layer, box(8, 8, -radius, -1.2F - layer * 1.6F, -radius, radius * 2.0F, 1.6F, radius * 2.0F), PartPose.ZERO);
        }
        root.addOrReplaceChild("band", box(32, 32, -3.4F, -1.8F, -3.4F, 6.8F, 0.7F, 6.8F), PartPose.ZERO);
    }

    private static void conicalHat(net.minecraft.client.model.geom.builders.PartDefinition root) {
        for (int layer = 0; layer < 9; layer++) {
            float radius = 8.3F - layer * 0.89F;
            float edge = radius * 0.58F;
            float y = -1.6F - layer * 0.68F;
            for (int turn = 0; turn < 3; turn++) {
                root.addOrReplaceChild("weave" + layer + "_" + turn,
                    box(layer == 0 ? 32 : 8, 8, -radius, y, -edge, 2 * radius, 0.72F, 2 * edge),
                    PartPose.offsetAndRotation(0, 0, 0, 0, turn * (float) Math.PI / 3.0F, 0));
            }
        }
        root.addOrReplaceChild("tip", box(32, 8, -0.75F, -8.0F, -0.75F, 1.5F, 1.2F, 1.5F), PartPose.ZERO);
    }

    private static void beanie(net.minecraft.client.model.geom.builders.PartDefinition root) {
        float[] radii = {4.2F, 4.0F, 3.4F, 2.6F, 1.6F};
        for (int layer = 0; layer < radii.length; layer++) {
            float radius = radii[layer];
            root.addOrReplaceChild("wool" + layer, box(8, 8, -radius, -1.1F - layer * 1.15F, -radius, radius * 2.0F, 1.2F, radius * 2.0F), PartPose.ZERO);
        }
        root.addOrReplaceChild("rib", box(32, 32, -4.4F, -1.3F, -4.4F, 8.8F, 1.3F, 8.8F), PartPose.ZERO);
        root.addOrReplaceChild("pom", box(32, 8, -1.2F, -7.4F, -1.2F, 2.4F, 2.0F, 2.4F), PartPose.ZERO);
        root.addOrReplaceChild("pom2", box(32, 32, -0.7F, -8.2F, -0.7F, 1.4F, 1.0F, 1.4F), PartPose.ZERO);
    }

    private static void lantern(net.minecraft.client.model.geom.builders.PartDefinition root) {
        root.addOrReplaceChild("north", cube(-6.0F, -12.0F, -8.0F, 12, 20, 1), PartPose.ZERO);
        root.addOrReplaceChild("south", cube(-6.0F, -12.0F, 7.0F, 12, 20, 1), PartPose.ZERO);
        root.addOrReplaceChild("west", cube(-8.0F, -12.0F, -6.0F, 1, 20, 12), PartPose.ZERO);
        root.addOrReplaceChild("east", cube(7.0F, -12.0F, -6.0F, 1, 20, 12), PartPose.ZERO);
        root.addOrReplaceChild("ring", cube(-7.0F, -1.0F, -7.0F, 14, 1, 14), PartPose.ZERO);
    }

    private static void runes(net.minecraft.client.model.geom.builders.PartDefinition root) {
        root.addOrReplaceChild("a", cube(-1.0F, -8.0F, -9.0F, 8, 12, 1), PartPose.offset(-6.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("b", cube(-1.0F, -8.0F, 8.0F, 8, 12, 1), PartPose.offset(4.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("c", cube(-9.0F, -6.0F, -1.0F, 1, 12, 8), PartPose.ZERO);
        root.addOrReplaceChild("d", cube(8.0F, -10.0F, -4.0F, 1, 12, 8), PartPose.ZERO);
    }

    private static void wings(net.minecraft.client.model.geom.builders.PartDefinition root) {
        root.addOrReplaceChild("left", cube(-18.0F, -12.0F, 1.0F, 14, 18, 1),
            PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.2F, 0.4F, 0.3F));
        root.addOrReplaceChild("right", cube(4.0F, -12.0F, 1.0F, 14, 18, 1),
            PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.2F, -0.4F, -0.3F));
    }

    private static CubeListBuilder cube(float x, float y, float z, float width, float height, float depth) {
        return box(8, 24, x, y, z, width, height, depth);
    }

    private static CubeListBuilder box(int u, int v, float x, float y, float z, float width, float height, float depth) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, width, height, depth);
    }

    private static Identifier register(Minecraft client, String path, int[] pixels, boolean glow) {
        NativeImage image = new NativeImage(NativeImage.Format.RGBA, SIZE, SIZE, false);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                image.setPixel(x, y, pixels[y * SIZE + x]);
            }
        }
        Identifier id = Identifier.fromNamespaceAndPath(ExampleMod.MOD_ID, path);
        DynamicTexture texture = new DynamicTexture(() -> "Triple T " + path, image);
        client.getTextureManager().register(id, texture);
        texture.upload();
        if (glow) {
            // The emissive render type is chosen by the model; the texture still carries alpha.
        }
        return id;
    }

    private static int[] paintHat(int choice) {
        int[] pixels = new int[SIZE * SIZE];
        int[] main = {0xFFFFD56A, 0xFF1A1A1A, 0xFFFFE7A0, 0xFF6B4CFF, 0xFFE8E0D0, 0xFF2E6BFF, 0xFFFF5A8A, 0xFFD7C4A3, 0xFFE0A050, 0xFF2E6BFF, 0xFFFFE2B0};
        int[] trim = {0xFFFF3355, 0xFFB42323, 0xFFFFFFFF, 0xFFFFE7A0, 0xFF8C7A66, 0xFFFF7AD1, 0xFF3DDC97, 0xFFFF3344, 0xFF3DDC97, 0xFFEAF5FC, 0xFFCAC1AF};
        fill(pixels, main[choice]);
        int light = lighten(main[choice]);
        int shade = darken(main[choice]);
        for (int y = 0; y < 28; y++) {
            for (int x = 0; x < 28; x++) {
                set(pixels, x + 4, y + 4, y < 10 ? light : main[choice]);
            }
        }
        for (int y = 32; y < 48; y++) {
            for (int x = 0; x < 32; x++) {
                set(pixels, x, y, trim[choice]);
            }
        }
        for (int y = 32; y < 56; y++) {
            for (int x = 32; x < 56; x++) {
                set(pixels, x, y, shade);
            }
        }
        emblem(pixels, choice, trim[choice]);
        return pixels;
    }

    private static int[] paintAura(int choice) {
        int[] pixels = new int[SIZE * SIZE];
        int[] glow = {0xFF7EE0FF, 0xFF9B7CFF, 0xFFFF7AD1, 0xFFFF7A2A, 0xFFFF5A8A, 0xFFD7C4FF, 0xFF7AF0FF, 0xFF9B7CFF, 0xFFFFF6D8, 0xFF7EE0FF};
        int color = glow[choice];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double dx = (x - 32) / 32.0;
                double dy = (y - 32) / 32.0;
                double distance = Math.sqrt(dx * dx + dy * dy);
                int alpha = (int) (180 * Math.max(0.0, 1.0 - distance));
                if ((x + y + choice * 3) % 7 == 0) {
                    alpha = Math.min(255, alpha + 70);
                }
                if (choice == 1 && Math.abs(distance - 0.55) < 0.08) {
                    alpha = 230;
                }
                if (choice == 4 && distance < 0.35) {
                    alpha = 240;
                }
                set(pixels, x, y, (alpha << 24) | (color & 0xFFFFFF));
            }
        }
        return pixels;
    }

    private static void emblem(int[] pixels, int choice, int color) {
        for (int y = 20; y < 36; y++) {
            for (int x = 20; x < 36; x++) {
                boolean mark = switch (choice) {
                    case 0, 2, 3 -> (x + y) % 4 == 0;
                    case 6 -> (x - 28) * (x - 28) + (y - 28) * (y - 28) < 20;
                    case 7 -> x > 26 && x < 30;
                    default -> y == 28 || x == 28;
                };
                if (mark) {
                    set(pixels, x, y, color);
                }
            }
        }
    }

    private static int lighten(int color) {
        int red = Math.min(255, ((color >> 16) & 255) + 40);
        int green = Math.min(255, ((color >> 8) & 255) + 40);
        int blue = Math.min(255, (color & 255) + 40);
        return 0xFF000000 | (red << 16) | (green << 8) | blue;
    }

    private static int darken(int color) {
        int red = Math.max(0, ((color >> 16) & 255) - 45);
        int green = Math.max(0, ((color >> 8) & 255) - 45);
        int blue = Math.max(0, (color & 255) - 45);
        return 0xFF000000 | (red << 16) | (green << 8) | blue;
    }

    private static void fill(int[] pixels, int color) {
        for (int index = 0; index < pixels.length; index++) {
            pixels[index] = color;
        }
    }

    private static void set(int[] pixels, int x, int y, int color) {
        if (x >= 0 && y >= 0 && x < SIZE && y < SIZE) {
            pixels[y * SIZE + x] = color;
        }
    }
}
