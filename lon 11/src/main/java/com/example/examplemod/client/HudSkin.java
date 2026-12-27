package com.example.examplemod.client;

import com.example.examplemod.client.render.Canvas;
import static com.example.examplemod.client.module.ModuleManager.*;

final class HudSkin {
    private HudSkin() {}
    static void edge(Canvas c,float x,float y,float w,float h,boolean emblem) {
        int style=HUD_STYLE.value("Style");
        if(style==0)return;
        if(style==3){
            c.lens(x,y,w,h,emblem?Math.min(h*.5f,22):12);
            return;
        }
        if(style==1) {
            for(float row=3;row<h-2;row+=Math.max(5,h/20))c.fill(x+2,y+row,w-4,1,0x123dff78);
            c.fill(x,y+3,2,h-6,0xff3dff78);
            for(int i=0;i<4;i++) {
                boolean right=(i&1)!=0, lower=i>=2;
                c.fill(right?x+w-9:x+1,lower?y+h-2:y+1,8,1,0xff7cff9a);
                c.fill(right?x+w-2:x+1,lower?y+h-9:y+1,1,8,0xff7cff9a);
            }
            if(MOTION.isEnabled()) {
                float phase=(System.nanoTime()%2_800_000_000L)/2_800_000_000f;
                c.fill(x+3,y+3+(h-6)*phase,w-6,1,Canvas.alpha(0xff3dff78,.24f*(float)Math.sin(phase*Math.PI)));
            }
        } else {
            float band=emblem?3:1.5f;
            c.fill(x+6,y+3,w-12,band,0xff0038b8);
            c.fill(x+6,y+h-3-band,w-12,band,0xff0038b8);
        }
    }
    static void star(Canvas c,float x,float y,float r) {
        for(int sign=-1;sign<=1;sign+=2) {
            float base=y+sign*r*.5f,top=y-sign*r;
            c.line(x,top,x-r*.866f,base,1.6f,0xff0038b8);
            c.line(x,top,x+r*.866f,base,1.6f,0xff0038b8);
            c.line(x-r*.866f,base,x+r*.866f,base,1.6f,0xff0038b8);
        }
    }
}
