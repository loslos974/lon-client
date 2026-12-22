package com.example.examplemod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayDeque;
import static com.example.examplemod.client.ClientStudio.FX;

public final class MotionHud {
    private record Step(Vec3 pos, double yaw, long born) {}
    private static final ArrayDeque<Step> steps = new ArrayDeque<>();
    private static Vec3 last;
    private static boolean left;
    private static float gap, width = 54, height = 15;
    private static int previous = -1;
    private static long barTime, changed;
    private static float barX;

    static void reset() {
        steps.clear();
        last = null;
        previous = -1;
        gap = 0;
        ClientStudio.latest = "";
    }

    public static boolean slots() { return FX.active(FX.slots) && ClientPreferences.animationsEnabled(); }

    public static int spread(Minecraft mc) {
        var p = mc.player;
        if (p == null || !FX.active(FX.cross)) return 0;
        float target = (float)Math.min(5,p.getDeltaMovement().horizontalDistance()*14)
            + (p.onGround()?0:3) + (mc.options.keyUse.isDown() || mc.options.keyAttack.isDown()?3:0);
        gap = ClientPreferences.animationsEnabled() ? GuiMotion.damp(gap,target,HudLayout.deltaSeconds(),.075f) : target;
        return Math.round(gap);
    }

    public static int hotbar(int original) {
        if (Minecraft.getInstance().player == null || !FX.active(FX.bar) || !ClientPreferences.animationsEnabled()) { previous = -1; return original; }
        long now = System.nanoTime();
        int selected = Minecraft.getInstance().player.getInventory().getSelectedSlot();
        float dt = (now-barTime)*1e-9f;
        if (dt>.25f || previous<0) barX = selected;
        else if (previous!=selected) changed = now;
        barTime = now;
        previous = selected;
        barX = GuiMotion.damp(barX,selected,dt,.052f);
        return original + Math.round(20*(barX-selected));
    }

    public static float bounce(int x, int center) {
        if (previous<0 || x != center-88+previous*20 || !FX.active(FX.bar)) return 0;
        float t = (System.nanoTime()-changed)*1e-9f;
        return t<.23 ? (float)(-3*Math.sin(t*Math.PI/.23)) : 0;
    }

    static void preview(GuiGraphicsExtractor g, int x, int y, int w) {
        double wave=ClientPreferences.animationsEnabled() ? .5+.5*Math.sin(System.nanoTime()*3e-9) : .5;
        int px=x+w/6, gap=FX.cross.index()==0?2:2+(int)(4*wave);
        for (int side=-1;side<=1;side+=2) {
            g.fill(px+side*gap-1,y,px+side*gap+2,y+1,StudioUi.ACCENT);
            g.fill(px,y+side*gap-1,px+1,y+side*gap+2,StudioUi.ACCENT);
        }
        int islandWidth=FX.island.index()==0?0:Math.min(w/4,32+(int)(30*wave));
        if (islandWidth>0) {
            int left=x+w/2-islandWidth/2;
            StudioUi.round(g,left,y-7,islandWidth,15,7,0xff090c12);
            StudioUi.round(g,left+6,y-2,4,4,2,StudioUi.ACCENT);
            g.fill(left+13,y-1,left+islandWidth-5,y+1,StudioUi.MUTED);
        }
        int bar=x+w*5/6-22;
        for (int i=0;i<5;i++) StudioUi.round(g,bar+i*9,y-4,8,8,2,0xff364658);
        g.outline(bar+(FX.bar.index()==0?0:(int)(36*wave))-1,y-5,10,10,StudioUi.ACCENT);
    }

    static boolean island(GuiGraphicsExtractor g) {
        boolean island = FX.active(FX.island), music = FX.active(FX.music);
        if (!island && !music) return false;
        var font = Minecraft.getInstance().font;
        boolean alert = (island || music) && !ClientStudio.latest.isEmpty() && System.nanoTime()-ClientStudio.noticeAt<3200000000L;
        boolean song = !alert && music && Spotify.playing();
        if (!island && (!song || alert)) return false;
        String text = alert ? ClientStudio.latest : song ? Spotify.title() : "Lon Client";
        int limit = Math.min(300,g.guiWidth()-16);
        float dt = HudLayout.deltaSeconds();
        boolean icon = alert && FX.active(FX.icons);
        int target = Math.min(limit,font.width(text)+(song?46:icon?38:26)), h = song?30:19;
        width = ClientPreferences.animationsEnabled()?GuiMotion.damp(width,target,dt,.075f):target;
        height = ClientPreferences.animationsEnabled()?GuiMotion.damp(height,h,dt,.075f):h;
        int w = Math.min(limit,Math.round(width));
        h = Math.round(height);
        if (!HudLayout.claim(HudLayout.BANNERS,w,h)) return island;
        int x=HudLayout.x(HudLayout.BANNERS), y=HudLayout.y(HudLayout.BANNERS);
        StudioUi.round(g,x,y,w,h,h/2,0xf3090c12);
        if (song && h>=25) {
            Spotify.art(g,x+7,y+4,19);
            g.fill(x+30,y+h-7,x+30+(int)((w-41)*Spotify.progress()),y+h-5,0xff55df91);
        }
        if (icon && w>=38) Notice.islandIcon(g,x+6,y+(h-14)/2);
        StudioUi.label(g,font,text,x+(song?30:icon?24:12),y+(song?6:(h-8)/2),Math.max(0,w-(song?40:icon?35:23)),StudioUi.TEXT);
        return island;
    }

    static void footprints() {
        var p = Minecraft.getInstance().player;
        if (!FX.active(FX.steps) || p==null) { steps.clear(); last=null; return; }
        long now = System.nanoTime();
        Vec3 pos = p.position();
        if (last!=null && pos.distanceToSqr(last)>64) { steps.clear(); last=null; }
        if (p.onGround() && !p.isPassenger() && (last==null || last.distanceToSqr(pos)>.42)) {
            double a = Math.toRadians(p.getYRot()), side = (left=!left)?.115:-.115;
            steps.add(new Step(pos.add(Math.cos(a)*side,.018,Math.sin(a)*side),a,now));
            last = pos;
        }
        while (!steps.isEmpty() && (steps.size()>40 || now-steps.peek().born>2400000000L)) steps.remove();
        for (Step s:steps) {
            Vec3 axis = new Vec3(-Math.sin(s.yaw),0,Math.cos(s.yaw));
            float f = 1-(now-s.born)/2400000000f;
            Vec3 a = s.pos.subtract(axis.scale(.12)), b = s.pos.add(axis.scale(.11));
            Gizmos.line(a,b,((int)(65*f)<<24)|0x40dcff,7f);
            Gizmos.line(a,b,((int)(235*f)<<24)|0xaaf4ff,3f);
        }
    }
}
