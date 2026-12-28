package com.example.examplemod.client;

import com.example.examplemod.client.render.Canvas;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import static com.example.examplemod.client.module.ModuleManager.*;

public final class Studio {
    private static long started;
    private static ItemStack inspected=ItemStack.EMPTY;
    private static final int[] TINT={0xffffab54,0xff6ccfff,0xffff6599,0xff56edb1};

    static void inspect(Minecraft mc) {
        inspected=mc.player.getMainHandItem();
        started=System.nanoTime();
    }
    public static void pose(PoseStack poses,ItemStack item) {
        if(started==0 || !INSPECT.isEnabled())return;
        double t=(System.nanoTime()-started)*1e-8/INSPECT.value("Duration");
        if(t>=1 || !ItemStack.isSameItemSameComponents(item,inspected)) {
            started=0;inspected=ItemStack.EMPTY;return;
        }
        float curve=(float)Math.pow(Math.sin(t*Math.PI),2);
        float flip=(float)(360*t*t*(3-2*t));
        poses.translate(-.22f*curve,.18f*curve,.08f*curve);
        poses.mulPose(Axis.YP.rotationDegrees(-46*curve));
        switch(INSPECT.value("Style")) {
            case 0 -> poses.mulPose(Axis.ZP.rotationDegrees(74*curve));
            case 1 -> poses.mulPose(Axis.XP.rotationDegrees(flip));
            default -> poses.mulPose(Axis.YP.rotationDegrees(flip));
        }
    }
    public static int light(int original) {
        if(!HAND_SHADER.isEnabled())return original;
        double pulse=.72+.28*Math.sin(System.nanoTime()*1e-9*HAND_SHADER.value("Speed"));
        int level=(int)(pulse*HAND_SHADER.value("Glow")*.15);
        return (original & 0xffff0000) | Math.max(original & 0xffff,level<<4);
    }
    public static void sound(String type,int action) {
        var mc=Minecraft.getInstance();
        if (mc.player==null || !CREAMY.isEnabled() || !CREAMY.on(type) || action==2 || action==0 && !CREAMY.on("Release"))return;
        float volume=CREAMY.value("Volume")*.01f;
        float pitch=switch(type){case "Mouse"->1.45f;case "Scroll"->1.95f;default->1.7f;};
        mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
            SoundEvents.UI_BUTTON_CLICK.value(),action==0?pitch*.7f:pitch,action==0?volume*.45f:volume));
    }
    static void grade(Canvas c) {
        if(!GRADE.isEnabled())return;
        int tint=TINT[GRADE.value("Palette")];
        c.fill(0,0,c.width,c.height,Canvas.alpha(tint,GRADE.value("Tint")*.01f));
        float amount=GRADE.value("Vignette")*.01f;
        int edge=Canvas.alpha(0xff070914,amount);
        c.gradient(0,0,c.width,c.height*.31f,edge,0x00070914);
        c.gradient(0,c.height*.69f,c.width,c.height*.31f,0x00070914,edge);
        float band=c.width*.18f/48;
        for(int i=0;i<48 && amount>0;i++) {
            int shade=Canvas.alpha(edge,(1-i/48f)*(1-i/48f));
            c.fill(band*i,0,band,c.height,shade);
            c.fill(c.width-band*(i+1),0,band,c.height,shade);
        }
    }
}
