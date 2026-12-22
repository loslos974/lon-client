package com.example.examplemod.client.cosmetic;

import com.example.examplemod.client.ClientPreferences;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Two small turntables baked once so HUD rendering takes one blit per notification. */
public final class NoticeIcons {
    private static final Identifier ID=Identifier.fromNamespaceAndPath("lon","wardrobe/notice_icons");
    private static final int FRAMES=48, SIZE=32;
    private static DynamicTexture atlas;

    private NoticeIcons() {}

    static CosmeticMesh model(boolean medal) {
        CosmeticMesh mesh=new CosmeticMesh();
        if (medal) {
            for (int side:new int[]{-1,1}) {
                mesh.rod(.5*side,1,0,1.75*side,3.8,0,.67,.79,4,0x5179ee);
                mesh.rod(0,0,.38*side,0,0,.52*side,1.59,1.59,12,0xffb632);
                mesh.gem(0,0,.56*side,.83,2.4,0xfff1a3,0xe57c27);
            }
            mesh.rod(0,0,-.4,0,0,.4,2,2,12,0xffdf7b);
        } else {
            mesh.box(0,0,0,3,3,3,0x589ade);
            for(int side:new int[]{-1,1}) {
                mesh.box(0,0,side*1.5,1.72,1.72,.15,0x9dffff);
                mesh.box(side*1.5,0,0,.15,1.72,1.72,0x9dffff);
            }
            mesh.box(0,1.5,0,1.72,.15,1.72,0xffffff);
        }
        return mesh;
    }

    private static java.util.concurrent.CompletableFuture<int[]> baking;

    private static int[] bake() {
        int[] pixels=new int[SIZE*FRAMES*SIZE*2];
        for(int row=0;row<2;row++) {
            CosmeticMesh mesh=model(row==1);
            for(int frame=0;frame<FRAMES;frame++) {
                int[] image=CosmeticPreview.render(false,0,-1,mesh,360f*frame/FRAMES);
                for(int y=0;y<SIZE;y++) for(int x=0;x<SIZE;x++) {
                    pixels[(row*SIZE+y)*SIZE*FRAMES+frame*SIZE+x]=image[(y*3+1)*CosmeticPreview.SIZE+x*3+1];
                }
            }
        }
        return pixels;
    }

    public static void draw(GuiGraphicsExtractor g,int x,int y,boolean medal,long born) {
        if (atlas==null) {
            if (baking==null) baking=java.util.concurrent.CompletableFuture.supplyAsync(NoticeIcons::bake);
            if (!baking.isDone()) return;
            int[] colors=baking.join();
            baking=null;
            atlas=new DynamicTexture("Lon notice icons",SIZE*FRAMES,SIZE*2,true);
            var pixels=atlas.getPixels();
            for(int row=0;row<SIZE*2;row++) for(int col=0;col<SIZE*FRAMES;col++) {
                pixels.setPixel(col,row,colors[row*SIZE*FRAMES+col]);
            }
            Minecraft.getInstance().getTextureManager().register(ID,atlas);
            atlas.upload();
        }
        double age=Math.max(0,(System.nanoTime()-born)*1e-9);
        int frame=ClientPreferences.animationsEnabled() ? (int)(age*29+3)%FRAMES : 3;
        g.blit(RenderPipelines.GUI_TEXTURED,ID,x,y,frame*SIZE,medal?SIZE:0,14,14,SIZE,SIZE,SIZE*FRAMES,SIZE*2);
    }
}
