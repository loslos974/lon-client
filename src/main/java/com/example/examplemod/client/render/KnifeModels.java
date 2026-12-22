package com.example.examplemod.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;

/** Local coordinates run up the blade, with the grip centered on the hand origin. */
public final class KnifeModels {
    public static final int SAW = 4;
    public static final int GUARD = 5, STAFF = 6, SCANNER = 7, HOOK = 8;
    private static final Identifier WHITE = Identifier.fromNamespaceAndPath("lon", "knife_surface.png");
    private static final int BLACK = 0xFF101420, RUBBER = 0xFF242B3D, GUNMETAL = 0xFF49546C;
    private static final int STEEL = 0xFF95A9C1, EDGE = 0xFFE8F8FF, BRASS = 0xFFFFC576;
    private static final int[] ACCENTS = {0xFF53E1FE, 0xFFFF602C, 0xFFBA7DFF, 0xFF43EDAC, 0xFFFFC340};
    private static final int[] SHADOWS = {0xFF225BCA, 0xFFAA1639, 0xFF5531B5, 0xFF007271, 0xFFB95A12};
    private static final Model[][] CACHE = new Model[HOOK+1][ACCENTS.length];

    private KnifeModels() {}

    record Model(Mesh body, Mesh moving, Mesh second) {}

    static Model model(int id, int finish) {
        Model model = CACHE[id][finish];
        if (model == null) {
            model = build(id, ACCENTS[finish], SHADOWS[finish]);
            CACHE[id][finish] = model;
        }
        return model;
    }

    public static void submit(int id, int finish, float time, float inspect, float slash, float draw,
                              PoseStack pose, SubmitNodeCollector collector, int light) {
        Model model = model(id,finish);
        if (id == SAW) {
            float vibration = (float) Math.sin(time * 2.7) * (0.025F + 0.09F * slash);
            pose.translate(vibration, -vibration, 0);
        }
        model.body.submit(pose, collector, light);
        if (id == 1) {
            // Each handle pivots about its own rivet. Both close back onto the grip.
            float open = (float) Math.pow(Math.sin(inspect * Math.PI), 2);
            float angle = Math.min(150, open * 146 + 136 * draw + slash * 54);
            pivot(model.moving, -0.65F, -angle, pose, collector, light);
            pivot(model.second, 0.65F, angle * 0.94F, pose, collector, light);
        } else if (id == SCANNER || id == STAFF) {
            pose.pushPose();
            float wave = (float)Math.sin(time*.17);
            pose.translate(0,wave*(id==SCANNER ? 3.1f : .56f),0);
            if (id==STAFF) pose.mulPose(Axis.YP.rotationDegrees(time*3));
            model.moving.submit(pose,collector,0xf000f0);
            pose.popPose();
        } else if (id == SAW) {
            float offset = time * 0.32F % 1;
            pose.pushPose();
            pose.translate(0, offset, 0);
            model.moving.submit(pose, collector, light);
            pose.translate(0, -2 * offset, 0);
            model.second.submit(pose, collector, light);
            pose.popPose();
        }
    }

    private static void pivot(Mesh mesh, float x, float angle, PoseStack pose, SubmitNodeCollector collector, int light) {
        pose.pushPose();
        pose.translate(x, 3, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(angle));
        pose.translate(-x, -3, 0);
        mesh.submit(pose, collector, light);
        pose.popPose();
    }

    private static Model build(int id, int accent, int shadow) {
        Mesh body = new Mesh();
        Mesh moving = new Mesh();
        Mesh second = new Mesh();
        switch (id) {
            case 0 -> {
                body.bar(0, -3.8F, 0, 3.7F, 2.1F, 0.84F, BLACK);
                for (int i = -3; i <= 2; i++) {
                    body.bar(-0.96F, i, 0.96F, i + 0.58F, 0.63F, 0.89F, RUBBER);
                }
                body.bar(-0.76F, -3, -0.76F, 2.6F, 0.18F, 0.94F, accent);
                body.ring(0, -4.8F, 1.52F, 0.51F, 0.67F, STEEL);
                body.ring(0, -4.8F, 1.53F, 0.19F, 0.71F, shadow);
                body.bar(-1.8F, 2.4F, 1.5F, 3.3F, 0.75F, 0.98F, GUNMETAL);
                body.blade(accent, shadow, new Section(2.9F, -1.3F, 1.36F),
                    new Section(5, -1.05F, 1.7F), new Section(7, -1.4F, 1.51F),
                    new Section(8.7F, -2.2F, 0.95F), new Section(10.1F, -3.54F, -0.2F),
                    new Section(11.2F, -5.45F, -2.04F), new Section(11.75F, -7.3F, -4.2F),
                    new Section(11.9F, -7.8F, -7.78F));
                body.bolt(0, 3, 0.52F, 1.02F, accent);
                body.bolt(0, -2.65F, 0.29F, 0.95F, STEEL);
            }
            case 1 -> {
                body.blade(accent, shadow, new Section(2.5F, -0.95F, 0.95F),
                    new Section(4.5F, -1.17F, 1.17F), new Section(6, -0.85F, 0.85F),
                    new Section(11.6F, -1.06F, 1.06F), new Section(13.3F, -0.56F, 0.56F),
                    new Section(15, -0.01F, 0.01F));
                butterflyHandle(moving, -0.65F, accent, shadow);
                butterflyHandle(second, 0.65F, shadow, accent);
            }
            case 2 -> {
                body.bar(0, -6.4F, 0, 3.3F, 1.65F, 0.75F, shadow);
                for (int i = -6; i < 3; i++) {
                    body.bar(-0.85F, i, 0.85F, i + 1, 0.39F, 0.8F, BLACK);
                    body.bar(0.85F, i, -0.85F, i + 1, 0.36F, 0.82F, RUBBER);
                }
                body.bar(-0.92F, -6.4F, 0.92F, -6.4F, 0.65F, 0.88F, BRASS);
                body.bar(-2.6F, 3.2F, 2.6F, 3.2F, 0.53F, 1.35F, BLACK);
                body.bar(-2.6F, 3.22F, 2.6F, 3.22F, 0.15F, 1.39F, BRASS);
                body.bar(0, 3.45F, 0, 4.63F, 1.94F, 0.64F, BRASS);
                body.blade(EDGE, accent, new Section(4.6F, -0.88F, 0.88F),
                    new Section(10, -0.81F, 0.87F), new Section(16, -0.49F, 1.1F),
                    new Section(21.5F, 0.1F, 1.61F), new Section(24, 0.55F, 1.94F),
                    new Section(26, 2.23F, 2.25F));
            }
            case 3 -> {
                body.bar(0, -4.7F, 0, 3.2F, 2, 0.81F, BLACK);
                for (int i = -4; i <= 2; i++) body.bar(-1.03F, i, 1.03F, i, 0.7F, 0.91F, RUBBER);
                body.bar(-1.16F, -4.6F, 1.16F, -4.6F, 0.68F, 0.95F, GUNMETAL);
                body.bar(-2.15F, 3, 1.6F, 3, 0.61F, 1.03F, STEEL);
                body.ring(2.3F, 3, 0.87F, 0.32F, 0.58F, STEEL);
                body.blade(accent, shadow, new Section(3.3F, -1.42F, 1.34F),
                    new Section(5, -1.38F, 1.29F), new Section(12, -1.38F, 1.29F),
                    new Section(13.5F, -1.12F, 0.53F), new Section(16, -0.43F, -0.41F));
                body.bar(0.32F, 6, 0.32F, 11.4F, 0.22F, 0.43F, BLACK);
                for (int i = 0; i < 5; i++) body.bar(1, 5 + i, 1.36F, 5.3F + i, 0.28F, 0.44F, GUNMETAL);
                body.bolt(0, 1.85F, 0.32F, 0.96F, accent);
            }
            case SAW -> {
                body.bar(0, -3.6F, 0, 3, 1.8F, 0.9F, BLACK);
                body.bar(-2.45F, -0.8F, -2.45F, 4, 1, 1, RUBBER);
                body.bar(-2.45F, -0.8F, 0, -2.3F, 0.9F, 1, RUBBER);
                body.bar(0, 4.5F, 0, 15.3F, 3, 0.46F, STEEL);
                body.ring(0, 15.3F, 0.76F, 1.5F, 0.46F, STEEL);
                body.ring(0, 15.3F, 1.54F, 0.28F, 0.5F, BLACK);
                body.bolt(0, 15.3F, 0.61F, 0.52F, GUNMETAL);
                body.bar(0, 7.2F, 0, 13.4F, 0.55F, 0.49F, GUNMETAL);
                for (int side : new int[]{-1, 1}) {
                    body.bar(side * 1.51F, 5, side * 1.51F, 15.3F, 0.31F, 0.54F, BLACK);
                    Mesh track = side < 0 ? moving : second;
                    for (int i = 0; i < 10; i++) {
                        float y = i + (side < 0 ? 5 : 6);
                        track.bar(side * 1.51F, y, side * 1.94F, y - side * 0.25F, 0.39F, 0.56F, GUNMETAL);
                    }
                }
                body.bar(0, 0, 0, 6.1F, 5.4F, 1.79F, shadow);
                body.bar(0, 0.5F, 0, 5.55F, 5.63F, 1.88F, accent);
                body.bar(0, 0.75F, 0, 4.6F, 4.78F, 1.94F, BLACK);
                for (int i = 0; i < 5; i++) body.bar(-1.8F, 1.22F + i * 0.65F, 0.48F, 1.22F + i * 0.65F, 0.27F, 1.98F, GUNMETAL);
                body.bolt(1.54F, 2.7F, 0.58F, 2, BRASS);
                body.bar(-3.3F, 5.6F, 3.3F, 5.6F, 0.68F, 2.08F, BLACK);
            }
            case GUARD -> {
                body.bar(0,-4,0,3,1.5f,.7f,RUBBER);
                body.blade(accent,shadow,new Section(3,-1.28f,1.28f),new Section(15,-.88f,.88f),
                    new Section(18,-.01f,.01f));
                for (int s:new int[]{-1,1}) {
                    body.bar(0,3,s*3,3.6f,1,.92f,BRASS);
                    body.bar(s*3,3.6f,s*4,5.6f,.65f,.72f,BRASS);
                    body.bar(s*2,3,s*2.8f,1.6f,.45f,.66f,accent);
                }
                body.ring(0,3,1.28f,.45f,1,BRASS);
                body.bolt(0,3,.88f,1.07f,accent);
                body.bolt(0,-4,1,1,BRASS);
            }
            case STAFF -> {
                body.bar(0,-11,0,11,1.42f,.72f,BLACK);
                for(int i=-4;i<=9;i+=3) body.bar(-.82f,i,.82f,i,.48f,.86f,BRASS);
                body.ring(0,14,3.58f,.53f,.71f,BRASS);
                for (int s:new int[]{-1,1}) {
                    body.bar(0,8,s*3.4f,12,.62f,.8f,shadow);
                    body.bolt(s*3.58f,14,.63f,.87f,accent);
                }
                moving.blade(accent,shadow,new Section(11.7f,-.01f,.01f),new Section(14,-1.56f,1.56f),
                    new Section(16.3f,-.01f,.01f));
            }
            case SCANNER -> {
                body.bar(0,-3,0,8,8,1,GUNMETAL);
                body.bar(0,-1,0,7,7,1.1f,BLACK);
                body.ring(0,3,2.55f,.22f,1.16f,shadow);
                body.ring(0,3,1.42f,.14f,1.16f,shadow);
                body.bolt(1,4,.37f,1.23f,accent);
                body.bar(-2,-2,2,-2,.38f,1.11f,STEEL);
                moving.bar(-3.1f,3,3.1f,3,.22f,1.26f,accent);
            }
            case HOOK -> {
                body.bar(0,-4,0,5,2.1f,.92f,BLACK);
                for(int i=-3;i<=4;i++) body.bar(-1.1f,i,1.1f,i,.39f,1,shadow);
                body.ring(0,5,1.73f,.71f,1.14f,STEEL);
                body.bar(0,6,0,14,.96f,.55f,GUNMETAL);
                for(int s:new int[]{-1,1}) {
                    body.bar(0,14,s*3.7f,11.7f,1.02f,.67f,STEEL);
                    body.bar(s*3.7f,11.7f,s*3,8.8f,.83f,.52f,EDGE);
                    body.bar(s*3,8.8f,s*2,10,.52f,.42f,accent);
                }
                body.bolt(0,14,1,.88f,accent);
            }
            default -> throw new IllegalArgumentException("Unknown cosmetic");
        }
        return new Model(body, moving, second);
    }

    private static void butterflyHandle(Mesh mesh, float x, int color, int trim) {
        mesh.bar(x, -5.8F, x, 3.5F, 1.17F, 0.64F, GUNMETAL);
        mesh.bar(x, -5.64F, x, 2.15F, 0.94F, 0.68F, color);
        for (int i = 0; i < 5; i++) mesh.bar(x, i * 1.42F - 5, x, i * 1.42F - 4.22F, 0.45F, 0.71F, BLACK);
        mesh.bar(x, -5.9F, x, -5.5F, 1.22F, 0.74F, trim);
        mesh.bolt(x, 3, 0.49F, 0.78F, BRASS);
    }

    private record Section(float y, float left, float right) {}

    record Quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, Vector3f normal, int color) {
        void emit(PoseStack.Pose pose, VertexConsumer out, int light) {
            vertex(pose, out, light, a);
            vertex(pose, out, light, b);
            vertex(pose, out, light, c);
            vertex(pose, out, light, d);
        }

        private void vertex(PoseStack.Pose pose, VertexConsumer out, int light, Vector3f point) {
            out.addVertex(pose, point).setColor(color).setUv(0.5F, 0.5F)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, normal);
        }
    }

    /** Build faces once per finish. Only the component transforms change between frames. */
    static final class Mesh {
        final List<Quad> faces = new ArrayList<>();

        void submit(PoseStack pose, SubmitNodeCollector collector, int light) {
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(WHITE), (transform, out) -> {
                for (Quad face : faces) face.emit(transform, out, light);
            });
        }

        void quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, int color) {
            Vector3f normal = new Vector3f(b).sub(a).cross(new Vector3f(c).sub(a));
            if (normal.lengthSquared() > 1e-12F) faces.add(new Quad(a, b, c, d, normal.normalize(), color));
        }

        void blade(int color, int shade, Section... sections) {
            float[] widths = {0, 0.18F, 0.54F, 0.69F, 0.92F, 1};
            float[] depth = {0, 0.21F, 0.39F, 0.4F, 0.33F, 0};
            int[] colors = {EDGE, color, shade, GUNMETAL, STEEL};
            for (int i = 1; i < sections.length; i++) {
                Section start = sections[i - 1], end = sections[i];
                for (int side : new int[]{1, -1}) {
                    for (int j = 0; j < colors.length; j++) {
                        Vector3f a = profile(start, widths[j], depth[j] * side);
                        Vector3f b = profile(start, widths[j + 1], depth[j + 1] * side);
                        Vector3f c = profile(end, widths[j + 1], depth[j + 1] * side);
                        Vector3f d = profile(end, widths[j], depth[j] * side);
                        if (side > 0) quad(a, b, c, d, colors[j]);
                        else quad(d, c, b, a, colors[j]);
                    }
                }
            }
        }

        private Vector3f profile(Section section, float fraction, float z) {
            float width = section.right - section.left;
            return new Vector3f(section.left + width * fraction, section.y, z * Math.min(1, width));
        }

        void bar(float x, float y, float endX, float endY, float width, float depth, int color) {
            float factor = width * 0.5F / (float) Math.hypot(endX - x, endY - y);
            float dx = (endY - y) * factor, dy = (x - endX) * factor;
            prism(x - dx, y - dy, x + dx, y + dy, endX + dx, endY + dy, endX - dx, endY - dy, depth, color);
        }

        void bolt(float x, float y, float radius, float depth, int color) {
            ring(x, y, radius * 0.51F, radius, depth, color);
            bar(x - radius * 0.52F, y, x + radius * 0.52F, y, radius * 0.33F, depth + 0.03F, BLACK);
        }

        void ring(float x, float y, float radius, float width, float depth, int color) {
            int count = radius < 0.5F ? 10 : 28;
            float inner = radius - width / 2, outer = radius + width / 2;
            for (int i = 0; i < count; i++) {
                double a = i * Math.TAU / count, b = (i + 1) * Math.TAU / count;
                float ax = (float) Math.cos(a), ay = (float) Math.sin(a);
                float bx = (float) Math.cos(b), by = (float) Math.sin(b);
                prism(x + inner * ax, y + inner * ay, x + outer * ax, y + outer * ay,
                    x + outer * bx, y + outer * by, x + inner * bx, y + inner * by, depth, color);
            }
        }

        void prism(float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3,
                   float z, int color) {
            Vector3f a = new Vector3f(x0, y0, z), b = new Vector3f(x1, y1, z);
            Vector3f c = new Vector3f(x2, y2, z), d = new Vector3f(x3, y3, z);
            Vector3f e = new Vector3f(x0, y0, -z), f = new Vector3f(x1, y1, -z);
            Vector3f g = new Vector3f(x2, y2, -z), h = new Vector3f(x3, y3, -z);
            quad(a, b, c, d, color);
            quad(h, g, f, e, color);
            quad(a, e, f, b, color);
            quad(b, f, g, c, color);
            quad(c, g, h, d, color);
            quad(d, h, e, a, color);
        }
    }
}
