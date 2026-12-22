package com.example.examplemod.client.render;

import com.example.examplemod.mixin.GuiGraphicsAccessor;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.joml.Matrix3x2f;

import java.awt.image.DataBufferInt;
import java.util.ArrayDeque;

/** The HUD and both screens share one linearly filtered atlas and reuse their mesh buffers. */
public final class UiRenderer implements AutoCloseable {
    private final ArrayDeque<Canvas> free = new ArrayDeque<>();
    private final Atlas atlas = new Atlas();
    private final DynamicTexture texture;
    private final TextureSetup setup;

    public UiRenderer() {
        var image = atlas.takePixels();
        int[] argb = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
        NativeImage nativeImage = new NativeImage(Atlas.WIDTH, Atlas.HEIGHT, false);
        for (int i = 0; i < argb.length; i++) {
            // Keep transparent texels white so linear filtering never darkens the glyph fringe.
            nativeImage.setPixel(i % Atlas.WIDTH, i / Atlas.WIDTH, argb[i] | 0xffffff);
        }
        image.flush();
        texture = new DynamicTexture(() -> "lon11/glyphs", nativeImage);
        setup = TextureSetup.singleTexture(texture.getTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
    }

    public static float scale(int width, int height, int percent, boolean menu) {
        int guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        float pixels = Math.min(width * guiScale / 1440f, height * guiScale / 850f);
        float desired = Math.clamp(pixels, .95f, 2.3f) * percent / (100f * guiScale);
        float max = Math.min(width / (menu ? 992f : 840f), height / (menu ? 626f : 520f));
        return Math.max(.05f, Math.min(desired, max));
    }

    public Canvas begin(int width, int height, float scale) {
        Canvas c = free.pollFirst();
        if (c == null) c = new Canvas(atlas);
        c.begin(width / scale, height / scale, scale * Minecraft.getInstance().getWindow().getGuiScale());
        return c;
    }

    public void submit(GuiGraphics graphics, Canvas c, float scale) {
        if (c.count == 0) { recycle(c); return; }
        var pose = new Matrix3x2f(graphics.pose()).scale(scale);
        var bounds = new ScreenRectangle(0, 0, graphics.guiWidth(), graphics.guiHeight());
        ((GuiGraphicsAccessor) graphics).lon11$renderState().submitGuiElement(new Layer(c, pose, bounds));
    }

    private void recycle(Canvas c) { if (free.size() < 4) free.addFirst(c); }
    @Override public void close() { free.clear(); texture.close(); }

    private final class Layer implements GuiElementRenderState {
        private final Canvas canvas;
        private final Matrix3x2f pose;
        private final ScreenRectangle bounds;

        Layer(Canvas canvas, Matrix3x2f pose, ScreenRectangle bounds) {
            this.canvas = canvas; this.pose = pose; this.bounds = bounds;
        }
        @Override public ScreenRectangle bounds() { return bounds; }
        @Override public ScreenRectangle scissorArea() { return null; }
        @Override public RenderPipeline pipeline() { return RenderPipelines.GUI_TEXTURED; }
        @Override public TextureSetup textureSetup() { return setup; }

        @Override public void buildVertices(VertexConsumer out) {
            float[] v = canvas.vertices;
            for (int q = 0, i = 0; q < canvas.count; q++, i += Canvas.STRIDE) {
                int a = canvas.colors[2 * q], b = canvas.colors[2 * q + 1];
                out.addVertexWith2DPose(pose, v[i], v[i+1]).setUv(v[i+8], v[i+9]).setColor(a);
                out.addVertexWith2DPose(pose, v[i+2], v[i+3]).setUv(v[i+8], v[i+11]).setColor(b);
                out.addVertexWith2DPose(pose, v[i+4], v[i+5]).setUv(v[i+10], v[i+11]).setColor(b);
                out.addVertexWith2DPose(pose, v[i+6], v[i+7]).setUv(v[i+10], v[i+9]).setColor(a);
            }
            // Minecraft defers this callback until extraction is complete.
            recycle(canvas);
        }
    }
}
