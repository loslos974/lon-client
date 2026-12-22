package com.example.examplemod.client;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.lwjgl.system.MemoryStack;
import java.util.Map;

/** Apply only to the rendered world, before the HUD. Motion is camera angle per second. */
public final class StudioPost {
    private static final Identifier EFFECT=Identifier.fromNamespaceAndPath("lon","studio");
    private static long last;
    private static float yaw,pitch,dx,dy;
    private static int scene;
    private static boolean failed;

    public static void render(GameRenderer renderer, GraphicsResourceAllocator pool) {
        var mc=Minecraft.getInstance();
        if (failed || mc.level==null || renderer.mainCamera().isPanoramicMode()) return;
        var camera=renderer.mainCamera();
        long now=System.nanoTime();
        float dt=(now-last)*1e-9f;
        float strength=ClientStudio.FX.isEnabled()?ClientStudio.FX.blur.value()*.00065f:0;
        if (dt>0 && dt<.2 && strength>0) {
            dx=GuiMotion.damp(dx,Math.clamp(Mth.wrapDegrees(camera.yRot()-yaw)*strength/dt,-28,28),dt,.045f);
            dy=GuiMotion.damp(dy,Math.clamp((pitch-camera.xRot())*strength/dt,-28,28),dt,.045f);
        } else dx=dy=0;
        yaw=camera.yRot();
        pitch=camera.xRot();
        last=now;
        scene = mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD
            ? com.example.examplemod.client.module.ModuleManager.SKY_STUDIO.sceneIndex() : 0;
        if (scene==0 && Math.abs(dx)+Math.abs(dy)<.35 && !DeskScreen.focus && DeskScreen.filter==0 && DeskScreen.framing==0) return;
        try {
            var chain=mc.getShaderManager().getPostChain(EFFECT,LevelTargetBundle.MAIN_TARGETS);
            if (chain!=null) chain.process(renderer.mainRenderTarget(),pool);
            else failed=true;
        } catch (RuntimeException e) {
            failed=true;
            com.example.examplemod.ExampleMod.LOGGER.warn("Studio post effect unavailable",e);
        }
    }

    public static void update(Map<String,GpuBuffer> uniforms) {
        GpuBuffer buffer=uniforms.get("LonStudioConfig");
        if (buffer==null) return;
        int flags=GpuBuffer.USAGE_UNIFORM|GpuBuffer.USAGE_COPY_DST;
        if ((buffer.usage()&GpuBuffer.USAGE_COPY_DST)==0) {
            var replacement=RenderSystem.getDevice().createBuffer(()->"Studio parameters",flags,32L);
            uniforms.put("LonStudioConfig",replacement);
            buffer.close();
            buffer=replacement;
        }
        try (MemoryStack stack=MemoryStack.stackPush()) {
            var bytes=stack.malloc(32);
            bytes.putFloat(dx).putFloat(dy).putFloat(DeskScreen.filter).putFloat(DeskScreen.framing);
            bytes.putFloat(DeskScreen.focus?1:0).putFloat(scene).putFloat((System.nanoTime()%628318530718L)*1e-9f).putFloat(pitch).flip();
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(buffer.slice(),bytes);
        }
    }
}
