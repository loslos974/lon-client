package com.example.examplemod.client.cosmetic;

import com.example.examplemod.ExampleMod;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Small depth-tested wardrobe thumbnails. Rasterize only when the chosen design or dye changes. */
final class CosmeticPreview {
    static final int SIZE = 96;
    private final boolean hat;
    private final Identifier id;
    private DynamicTexture texture;
    private int lastChoice = -1;
    private int lastColor;

    CosmeticPreview(boolean hat) {
        this.hat = hat;
        this.id = Identifier.fromNamespaceAndPath(ExampleMod.MOD_ID, "wardrobe/" + (hat ? "hat" : "aura"));
    }

    Identifier texture(int choice, int color) {
        Minecraft client = Minecraft.getInstance();
        if (texture == null) {
            texture = new DynamicTexture("Lon wardrobe", SIZE, SIZE, true);
            client.getTextureManager().register(id, texture);
        }
        if (choice != lastChoice || lastColor != color) {
            NativeImage pixels = texture.getPixels();
            if (pixels == null) return null;
            int[] image = render(hat, choice, color);
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) pixels.setPixel(x, y, image[y * SIZE + x]);
            }
            texture.upload();
            lastChoice = choice;
            lastColor = color;
        }
        return id;
    }

    private record Surface(Vector3f a, Vector3f b, Vector3f c, Vector3f d, int color) {}

    static int[] render(boolean hat, int choice, int color) {
        return render(hat,choice,color,null,0);
    }

    static int[] render(boolean hat, int choice, int color, CosmeticMesh icon, float angle) {
        PoseStack stack = new PoseStack();
        stack.mulPose(Axis.XP.rotationDegrees(hat ? 17 : 15));
        stack.mulPose(Axis.YP.rotationDegrees(icon!=null ? angle : hat ? -26 : choice >= 13 && choice <= 17 ? 161 : -19));
        List<Surface> faces = new ArrayList<>();
        Vector3f min = new Vector3f(Float.POSITIVE_INFINITY);
        Vector3f max = new Vector3f(Float.NEGATIVE_INFINITY);
        CosmeticWardrobe.Draw draw = (pose, part) -> {
            var transform = pose.last().pose();
            for (var face : part.faces()) {
                Vector3f a = transform.transformPosition(new Vector3f(face.a()));
                Vector3f b = transform.transformPosition(new Vector3f(face.b()));
                Vector3f c = transform.transformPosition(new Vector3f(face.c()));
                Vector3f d = transform.transformPosition(new Vector3f(face.d()));
                min.min(a).min(b).min(c).min(d);
                max.max(a).max(b).max(c).max(d);
                Vector3f normal = transform.transformDirection(new Vector3f(face.normal())).normalize();
                float light = 0.65F + 0.35F * Math.max(0, -0.43F * normal.x + 0.73F * normal.y + 0.53F * normal.z);
                int channel = Math.clamp(Math.round(255 * light), 0, 255);
                int tint = ARGB.multiply(0xFF000000 | channel * 0x010101, color);
                faces.add(new Surface(a, b, c, d, ARGB.multiply(face.color(), tint)));
            }
        };
        if (icon!=null) draw.part(stack,icon);
        else if (choice<0) CosmeticWardrobe.companion(-choice, 12, stack, draw);
        else if (hat) CosmeticWardrobe.hat(choice, 12, stack, draw);
        else CosmeticWardrobe.aura(choice, 19, stack, draw);

        float scale = (SIZE - 8) / Math.max(1, Math.max(max.x - min.x, max.y - min.y));
        float cx = (min.x + max.x) / 2, cy = (min.y + max.y) / 2;
        float[] depth = new float[SIZE * SIZE];
        Arrays.fill(depth, Float.NEGATIVE_INFINITY);
        int[] result = new int[SIZE * SIZE];
        for (Surface face : faces) {
            for (Vector3f p : new Vector3f[]{ face.a, face.b, face.c, face.d }) {
                p.x = SIZE / 2F + (p.x - cx) * scale;
                p.y = SIZE / 2F - (p.y - cy) * scale;
            }
            triangle(face.a, face.b, face.c, face.color, result, depth);
            triangle(face.a, face.c, face.d, face.color, result, depth);
        }
        return result;
    }

    private static void triangle(Vector3f a, Vector3f b, Vector3f c, int color, int[] pixels, float[] depth) {
        float area = (b.y - c.y) * (a.x - c.x) + (c.x - b.x) * (a.y - c.y);
        if (Math.abs(area) < 0.0001F) return;
        int minX = Math.max(0, (int) Math.min(a.x, Math.min(b.x, c.x)));
        int minY = Math.max(0, (int) Math.min(a.y, Math.min(b.y, c.y)));
        int maxX = Math.min(SIZE - 1, (int) Math.max(a.x, Math.max(b.x, c.x)));
        int maxY = Math.min(SIZE - 1, (int) Math.max(a.y, Math.max(b.y, c.y)));
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                float dx = x + 0.5F - c.x, dy = y + 0.5F - c.y;
                float u = ((b.y - c.y) * dx + (c.x - b.x) * dy) / area;
                float v = ((c.y - a.y) * dx + (a.x - c.x) * dy) / area;
                float w = 1 - u - v;
                if (u < -0.0001F || v < -0.0001F || w < -0.0001F) continue;
                float z = a.z * u + b.z * v + c.z * w;
                int at = y * SIZE + x;
                if (z > depth[at]) {
                    pixels[at] = color;
                    depth[at] = z;
                }
            }
        }
    }
}
