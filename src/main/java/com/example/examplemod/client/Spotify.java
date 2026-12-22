package com.example.examplemod.client;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/** One local Windows media session reader, only while the player or its HUD is open. */
final class Spotify {
    private static final Identifier ART = Identifier.fromNamespaceAndPath("lon","spotify_cover");
    private static final LinkedBlockingQueue<Integer> commands = new LinkedBlockingQueue<>(8);
    private static volatile Process process;
    private static volatile int generation;
    private static boolean active, playing;
    private static long sampled;
    private static double elapsed, length;
    private static int w,h;
    private static String title="Waiting for Spotify";

    static String title() { return title; }
    static boolean playing() { return playing; }
    static float progress() {
        return length<=0 ? 0 : (float)Math.clamp((elapsed+(playing?(System.nanoTime()-sampled)*1e-9:0))/length,0,1);
    }
    static void art(GuiGraphicsExtractor g,int x,int y,int size) {
        if (w>0) g.blit(RenderPipelines.GUI_TEXTURED,ART,x,y,0f,0f,size,size,w,h,w,h);
        else StudioUi.round(g,x,y,size,size,5,0xff20945a);
    }
    static void stop() {
        if (!active) return;
        active=false;
        generation++;
        Process p=process;
        if (p!=null) p.destroy();
        commands.clear();
        clear();
    }
    private static void clear() {
        if (w>0) Minecraft.getInstance().getTextureManager().release(ART);
        w=0;
        title="Waiting for Spotify";
        length=0;
        playing=false;
    }
    static void command(int index) { commands.offer(index); }
    static void tick(boolean enabled) {
        if (!enabled && !DeskScreen.musicOpen()) { stop(); return; }
        if (active) return;
        active=true;
        int id=++generation;
        Thread.ofVirtual().start(()->read(id));
    }

    private static void read(int id) {
        var mc=Minecraft.getInstance();
        try (var resource=Spotify.class.getResourceAsStream("/lon-spotify.ps1")) {
            if (!System.getProperty("os.name").startsWith("Windows") || resource==null) throw new IOException();
            String script=new String(resource.readAllBytes(),StandardCharsets.UTF_8);
            Process p=new ProcessBuilder("powershell.exe","-NoProfile","-NonInteractive","-WindowStyle","Hidden","-Command",script)
                .redirectError(ProcessBuilder.Redirect.DISCARD).start();
            process=p;
            try (var input=p.inputReader(StandardCharsets.UTF_8); var output=p.outputWriter(StandardCharsets.UTF_8)) {
                while (generation==id) {
                    Integer cmd=commands.poll();
                    output.write((cmd==null ? 3 : cmd)+"\n");
                    output.flush();
                    String line=input.readLine();
                    if (line==null) break;
                    var data=JsonParser.parseString(line).getAsJsonObject();
                    String art=data.has("cover")?data.get("cover").getAsString():"";
                    NativeImage image=null;
                    if (!art.isEmpty()) try { image=NativeImage.read(Base64.getDecoder().decode(art)); }
                    catch (IOException ignored) {}
                    NativeImage cover=image;
                    mc.execute(()->{
                        if (generation!=id) { if (cover!=null) cover.close(); return; }
                        if (!data.has("title")) { clear(); return; }
                        String track=data.get("title").getAsString();
                        if (!title.equals(track)) clear();
                        title=track;
                        elapsed=data.get("pos").getAsDouble();
                        length=data.get("duration").getAsDouble();
                        sampled=System.nanoTime();
                        playing=data.get("playing").getAsBoolean();
                        if (cover!=null) {
                            w=cover.getWidth(); h=cover.getHeight();
                            mc.getTextureManager().register(ART,new DynamicTexture(()->"Spotify",cover));
                        }
                    });
                    Integer next=commands.poll(1500,TimeUnit.MILLISECONDS);
                    if (next!=null) commands.offer(next);
                }
            } finally { p.destroy(); }
        } catch (Exception ignored) {
            // Unavailable media sessions should never interrupt the client thread.
        }
        mc.execute(()->{ if (generation==id) { clear(); title="Windows media session unavailable"; } });
    }
}
