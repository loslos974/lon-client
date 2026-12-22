package com.example.examplemod.client;

import com.example.examplemod.client.module.ModuleManager;
import com.example.examplemod.client.module.VisualOptions.Option;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.util.*;

/** The world renderer provides the live viewport. Dragging changes only the pose options. */
final class PoseEditor extends Screen {
    private static final int[] COLORS={0xffff7484,0xff78e6a7,0xff73adff};
    private static final String[] MODES={"Move","Rotate","Scale"};
    private final Screen parent;
    private final com.example.examplemod.client.module.ViewmodelFovModule model=ModuleManager.VIEWMODEL_FOV;
    private final boolean enabled=model.isEnabled();
    private final Map<Option,Float> original=new LinkedHashMap<>();
    private final Deque<Map<Option,Float>> history=new ArrayDeque<>();
    private int mode,axis,cx,cy,r;
    private boolean dragging,snap;
    private double lastX,lastY;
    private float value;

    PoseEditor(Screen parent) {
        super(Component.literal("Viewmodel studio"));
        this.parent=parent;
        model.setEnabled(true);
        original.putAll(snapshot());
    }
    private Map<Option,Float> snapshot() {
        Map<Option,Float> state=new LinkedHashMap<>();
        for (Option o:model.allVisualOptions()) if(o.isSlider()) state.put(o,o.fraction());
        return state;
    }
    private void remember() {
        history.push(snapshot());
        if(history.size()>48) history.removeLast();
    }
    private void restore(Map<Option,Float> state) {
        state.forEach((o,f)->{if(Math.abs(o.fraction()-f)>.00001f){o.setFraction(f);o.save();}});
    }
    public boolean isPauseScreen(){return false;}
    public void extractBackground(GuiGraphicsExtractor g,int x,int y,float dt){}
    public void onClose(){finish();minecraft.gui.setScreen(parent);}
    private Option selected(){return model.visualOptions().get(mode==2?4:(mode==1?5:1)+axis);}
    private void finish(){if(dragging)selected().save();dragging=false;}
    private int hx(int i){return cx+(i==0?r:i==2?-r*2/3:0);}
    private int hy(int i){return cy+(i==1?-r:i==2?r*2/3:0);}
    private void button(GuiGraphicsExtractor g,int x,int y,int w,String name,boolean lit,int mx,int my){
        StudioUi.button(g,font,x,y,w,18,name,lit?1:0,StudioUi.inside(mx,my,x,y,w,18)?1:0,true);
    }
    public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        var options=model.visualOptions();
        cx=158+(width-158)/2; cy=height/2;
        r=Math.clamp((width-174)/4,24,56);
        StudioUi.round(g,8,8,148,208,8,0xf0151e2b);
        StudioUi.title(g,font,"VIEWMODEL",16,16,128);
        button(g,15,31,134,options.getFirst().caption(),true,mx,my);
        for(int i=0;i<3;i++)button(g,15+45*i,54,44,MODES[i],mode==i,mx,my);
        for(int i=0;i<3;i++){
            int y=78+i*19;
            if(mode==2 && i>0)break;
            Option o=options.get(mode==2?4:(mode==0?1:5)+i);
            StudioUi.round(g,15,y,134,17,4,i==axis||mode==2?0xff314558:0xff202d3b);
            StudioUi.label(g,font,o.caption(),20,y+5,126,mode==2?StudioUi.TEXT:COLORS[i]);
        }
        button(g,15,138,65,"Snap",snap,mx,my);
        button(g,83,138,66,"Undo",false,mx,my);
        button(g,15,160,134,"Reset hand",false,mx,my);
        button(g,15,187,65,"Cancel",false,mx,my);
        button(g,83,187,66,"Done",true,mx,my);
        if(mode==1) {
            for(int i=0;i<160;i++){
                double a=i*Math.TAU/160;
                int x=cx+(int)(Math.cos(a)*r),y=cy+(int)(Math.sin(a)*r);
                g.fill(x,y,x+2,y+2,COLORS[axis]);
            }
        }
        for(int i=0;i<(mode==2?1:3);i++){
            int x=hx(i),y=hy(i),color=mode==2?0xffffca74:COLORS[i];
            for(int j=0;j<r;j++){
                int px=cx+(x-cx)*j/r,py=cy+(y-cy)*j/r;
                g.fill(px,py,px+2,py+2,color);
            }
            StudioUi.round(g,x-8,y-8,17,17,mode==2?2:8,color);
            g.centeredText(font,mode==2?"S":"XYZ".substring(i,i+1),x,y-4,0xff101722);
        }
        g.centeredText(font,selected().caption(),cx,cy+r+12,-1);
        StudioUi.label(g,font,"G move   R rotate   S scale   •   X Y Z axis   •   Drag to edit",166,12,width-174,StudioUi.TEXT);
    }
    public boolean keyPressed(KeyEvent e){
        finish();
        int i="GRS".indexOf(e.key()),j="XYZ".indexOf(e.key());
        if(i>=0)mode=i;
        else if(j>=0)axis=j;
        else return super.keyPressed(e);
        return true;
    }
    public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        finish();
        int x=(int)e.x(),y=(int)e.y();
        if(e.button()!=0)return false;
        if(x<=156){
            if(x<15||x>149)return true;
            if(y>=31&&y<49)model.visualOptions().getFirst().step(1);
            else if(y>=54&&y<72)mode=(x-15)/45;
            else if(y>=78&&y<135){axis=(y-78)/19;start(x,y);}
            else if(y>=138&&y<156){if(x<82)snap=!snap;else if(!history.isEmpty())restore(history.pop());}
            else if(y>=160&&y<178){remember();model.visualOptions().subList(1,8).forEach(Option::reset);}
            else if(y>=187&&y<205){if(x<82){restore(original);model.setEnabled(enabled);}onClose();}
            return true;
        }
        for(int i=0;i<3;i++)if(Math.hypot(x-hx(i),y-hy(i))<13)axis=i;
        start(x,y);
        return true;
    }
    private void start(double x,double y){remember();dragging=true;lastX=x;lastY=y;value=selected().fraction();}
    public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
        if(!dragging)return false;
        double x=e.x(),y=e.y();
        double distance=mode==2?x-lastX+lastY-y:axis==0?x-lastX:axis==1?lastY-y:(lastX-x+y-lastY)*.7;
        if(mode==1 && Math.hypot(lastX-cx,lastY-cy)>12 && lastX>156){
            double a=Math.atan2(y-cy,x-cx)-Math.atan2(lastY-cy,lastX-cx);
            distance=Math.IEEEremainder(a,Math.TAU)*240/Math.PI;
        }
        value=Math.clamp(value+(float)distance/(mode==0?440:240),0,1);
        int ticks=mode==0?40:mode==1?12:18;
        selected().setFraction(snap?Math.round(value*ticks)/(float)ticks:value);
        lastX=x;lastY=y;
        return true;
    }
    public boolean mouseReleased(MouseButtonEvent e){finish();return true;}
}
