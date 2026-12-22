package com.example.examplemod.client.cosmetic;

import com.example.examplemod.ExampleMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Small solid meshes in model pixels, with +Y up and +Z toward the front of the player. */
final class CosmeticMesh {
    private static final Identifier SURFACE = Identifier.fromNamespaceAndPath(ExampleMod.MOD_ID, "knife_surface.png");
    private final List<Face> faces = new ArrayList<>();
    private boolean emissive;

    CosmeticMesh luminous() {
        emissive = true;
        return this;
    }

    record Face(Vector3f a, Vector3f b, Vector3f c, Vector3f d, Vector3f normal, int color) {
        private void vertex(PoseStack.Pose pose, VertexConsumer out, Vector3f point, int tint, int light) {
            out.addVertex(pose, point).setColor(tint).setUv(0.5F, 0.5F)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, normal);
        }

        void draw(PoseStack.Pose pose, VertexConsumer out, int tint, int light) {
            int shaded = tint == -1 ? color : ARGB.multiply(color, tint);
            vertex(pose, out, a, shaded, light);
            vertex(pose, out, b, shaded, light);
            vertex(pose, out, c, shaded, light);
            vertex(pose, out, d, shaded, light);
        }
    }

    void submit(PoseStack stack, SubmitNodeCollector collector, int light, int tint) {
        collector.submitCustomGeometry(stack, RenderTypes.entityCutout(SURFACE), (pose, out) -> {
            for (var face : faces) face.draw(pose, out, tint, emissive ? 0xF000F0 : light);
        });
    }

    List<Face> faces() { return faces; }

    // Mirroring a pose also reverses face winding. Bake a second wing so both
    // sides have outward normals and remain visible with back-face culling.
    CosmeticMesh mirroredX() {
        CosmeticMesh mirror = new CosmeticMesh();
        mirror.emissive = emissive;
        for (Face f : faces) {
            mirror.face(flip(f.c), flip(f.b), flip(f.a), flip(f.d), f.color);
        }
        return mirror;
    }

    private static Vector3f flip(Vector3f v) {
        return new Vector3f(-v.x, v.y, v.z);
    }

    private void face(Vector3f a, Vector3f b, Vector3f c, Vector3f d, int color) {
        Vector3f normal = new Vector3f(b).sub(a).cross(new Vector3f(c).sub(a));
        if (normal.lengthSquared() < 1e-10F) return;
        faces.add(new Face(a, b, c, d, normal.normalize(), color | 0xFF000000));
    }

    private static Vector3f point(double x, double y, double z) {
        return new Vector3f((float) x, (float) y, (float) z);
    }

    void box(double x, double y, double z, double width, double height, double depth, int color) {
        double left = x - width / 2, right = x + width / 2;
        double bottom = y - height / 2, top = y + height / 2;
        double back = z - depth / 2, front = z + depth / 2;
        Vector3f a = point(left, bottom, front), b = point(right, bottom, front);
        Vector3f c = point(right, top, front), d = point(left, top, front);
        Vector3f e = point(left, bottom, back), f = point(right, bottom, back);
        Vector3f g = point(right, top, back), h = point(left, top, back);
        face(a, b, c, d, color);
        face(h, g, f, e, color);
        face(a, e, f, b, color);
        face(b, f, g, c, color);
        face(c, g, h, d, color);
        face(d, h, e, a, color);
    }

    /** A faceted tapered solid. End faces share their rim exactly with the sides. */
    void rod(double x, double y, double z, double x2, double y2, double z2,
             double radius, double tip, int sides, int color) {
        Vector3f from = point(x, y, z), to = point(x2, y2, z2);
        Vector3f axis = new Vector3f(to).sub(from);
        if (axis.lengthSquared() < 1e-8F) return;
        axis.normalize();
        Vector3f radial = Math.abs(axis.y) > 0.95F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f tangent = new Vector3f(axis).cross(radial).normalize();
        radial.set(tangent).cross(axis);
        Vector3f prevA = null, prevB = null;
        for (int i = 0; i <= sides; i++) {
            double angle = i * Math.TAU / sides;
            Vector3f offset = new Vector3f(radial).mul((float) Math.cos(angle)).fma((float) Math.sin(angle), tangent);
            Vector3f a = new Vector3f(from).fma((float) radius, offset);
            Vector3f b = new Vector3f(to).fma((float) tip, offset);
            if (i > 0) {
                if (radius > 0) {
                    face(prevA, a, b, prevB, color);
                    face(from, a, prevA, prevA, color);
                } else {
                    face(prevA, b, prevB, prevB, color);
                }
                if (tip > 0) face(to, prevB, b, b, color);
            }
            prevA = a;
            prevB = b;
        }
    }

    void cylinder(double y, double height, double bottom, double top, int color) {
        rod(0, y, 0, 0, y + height, 0, bottom, top, 24, color);
    }

    void gem(double x, double y, double z, double radius, double height, int color, int shade) {
        Vector3f upper = point(x, y + height * 0.55, z);
        Vector3f lower = point(x, y - height * 0.45, z);
        Vector3f last = point(x + radius, y, z);
        for (int i = 1; i <= 6; i++) {
            double angle = i * Math.TAU / 6;
            Vector3f next = point(x + radius * Math.cos(angle), y, z + radius * Math.sin(angle));
            face(upper, next, last, last, color);
            face(lower, last, next, next, shade);
            last = next;
        }
    }

    /** Curved feather with a raised central ridge and a narrow, closed edge. */
    void feather(double x, double y, double z, double dx, double dy, double dz, double radius, int color, int shade) {
        double length = Math.hypot(dx, dy);
        double nx = -dy / length, ny = dx / length;
        Vector3f left = null, front = null, right = null, back = null;
        for (int i = 0; i <= 5; i++) {
            double t = i / 5.0;
            double sweep = Math.sin(t * Math.PI) * radius * 0.48;
            double cx = x + t * dx - nx * sweep, cy = y + t * dy - ny * sweep;
            double cz = z + t * dz - sweep;
            double width = radius * switch (i) {
                case 0 -> 0.46; case 1 -> 0.88; case 2 -> 1; case 3 -> 0.88; case 4 -> 0.57; default -> 0.03;
            };
            Vector3f l = point(cx - nx * width, cy - ny * width, cz);
            Vector3f r = point(cx + nx * width, cy + ny * width, cz);
            Vector3f f = point(cx, cy, cz + 0.32 * width);
            Vector3f b = point(cx, cy, cz - 0.38 * width);
            if (i == 0) face(l, f, r, b, shade);
            else {
                face(left, l, f, front, shade);
                face(front, f, r, right, color);
                face(right, r, b, back, shade);
                face(back, b, l, left, color);
            }
            left = l; front = f; right = r; back = b;
        }
        face(back, right, front, left, color);
    }

    /** An open, solid band with an inner wall, outer wall and two rims. */
    void ring(double y, double radius, double width, double height, int sides, int color) {
        double inner = radius - width / 2, outer = radius + width / 2;
        double top = y + height / 2, bottom = y - height / 2;
        for (int i = 0; i < sides; i++) {
            double a = Math.TAU * i / sides, b = Math.TAU * (i + 1) / sides;
            double ax = Math.cos(a), az = Math.sin(a), bx = Math.cos(b), bz = Math.sin(b);
            Vector3f p = point(outer * ax, bottom, outer * az), q = point(outer * bx, bottom, outer * bz);
            Vector3f r = point(outer * ax, top, outer * az), s = point(outer * bx, top, outer * bz);
            Vector3f u = point(inner * ax, bottom, inner * az), v = point(inner * bx, bottom, inner * bz);
            Vector3f w = point(inner * ax, top, inner * az), t = point(inner * bx, top, inner * bz);
            face(p, r, s, q, color);
            face(u, v, t, w, color);
            face(w, t, s, r, color);
            face(u, p, q, v, color);
        }
    }
}
