package com.example.examplemod.client;

import com.example.examplemod.client.module.Module;
import net.minecraft.network.chat.Component;
import java.util.*;

final class StudioTheme {
    private static final String[] labels={"Accent","Body text","Muted text","Window","Panel","Border","Gradient","Title","Sections","Controls","Highlight"};
    private static final int[] defaults={0x8cdbec,0xf0f4fa,0xa8b6c8,0x171f2b,0x111721,0x344052,0x171f2b,0xffffff,0x7fb6c6,0x1b2431,0x203d49};
    static int[] colors=defaults.clone();
    static int type;

    static void reload() {
        for (int i=0;i<colors.length;i++) colors[i]=read(i,defaults[i]) & 0xffffff;
        type=Math.floorMod(read(21,0),3);
        StudioUi.RADIUS_WINDOW=Math.clamp(read(20,8),1,18);
        StudioUi.RADIUS_PANEL=Math.max(1,StudioUi.RADIUS_WINDOW-2);
        StudioUi.RADIUS_CONTROL=Math.max(1,StudioUi.RADIUS_WINDOW/2);
        StudioUi.ACCENT=color(0);
        StudioUi.TEXT=color(1);
        StudioUi.MUTED=color(2);
        StudioUi.TITLE=color(7);
        StudioUi.SECTION=color(8);
        StudioUi.clearTextCache();
    }
    static int color(int i) { return 0xff000000|colors[i]; }
    static Component text(String label) {
        return Component.literal(label).withStyle(s->s.withBold(type==1).withItalic(type==2));
    }
    private static int read(int index,int fallback) {
        try {return Integer.parseInt(Module.getSavedSetting("studio_palette_"+index));}
        catch (NumberFormatException e) {return fallback;}
    }
    static List<String> rows() {
        List<String> rows=new ArrayList<>();
        rows.add("Corner radius    "+StudioUi.RADIUS_WINDOW);
        rows.add("Font style    "+new String[]{"Regular","Bold","Italic"}[type]);
        rows.add("Restore default theme");
        for (int i=0;i<labels.length;i++) {
            for (int j=0;j<3;j++) rows.add(String.format("%s   #%06X   ·   %s   %d",labels[i],colors[i],
                new String[]{"Red","Green","Blue"}[j],colors[i]>>(16-8*j)&255));
        }
        return rows;
    }
    static void adjust(int row,int direction) {
        int key,value;
        if (row==2) {
            Map<String,String> reset=new HashMap<>();
            for (int i=0;i<defaults.length;i++) reset.put("studio_palette_"+i,""+defaults[i]);
            reset.put("studio_palette_20","8");
            reset.put("studio_palette_21","0");
            Module.saveSettings(reset);
            reload();
            return;
        }
        if (row==0) { key=20; value=Math.clamp(StudioUi.RADIUS_WINDOW+direction,1,18); }
        else if (row==1) { key=21; value=Math.floorMod(type+direction,3); }
        else {
            key=(row-3)/3;
            int shift=16-8*((row-3)%3);
            int channel=Math.clamp((colors[key]>>shift&255)+direction*8,0,255);
            value=(colors[key]&~(255<<shift))|(channel<<shift);
        }
        Module.saveSetting("studio_palette_"+key,""+value);
        reload();
    }
}
