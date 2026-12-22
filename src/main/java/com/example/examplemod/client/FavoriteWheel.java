package com.example.examplemod.client;

import com.example.examplemod.client.module.Module;
import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.util.List;

final class FavoriteWheel extends Screen {
    private final Screen parent;
    private final Module key;
    private final List<Module> items;
    private final long opened = System.nanoTime();
    private int page, selected = -1;
    private boolean held, finished;

    FavoriteWheel(Screen parent, Module key) {
        super(Component.literal("Favorites"));
        this.parent = parent;
        this.key = key;
        items = ModuleManager.MODULES.stream().filter(m -> m != key && m.isFavorite()).toList();
    }

    protected void init() {
        held = parent == null && key.isKeyDown(minecraft.getWindow().handle());
    }
    public boolean isPauseScreen() { return false; }
    public void onClose() { finished = true; minecraft.gui.setScreen(parent); }
    public void tick() {
        if (!finished && held && !key.isKeyDown(minecraft.getWindow().handle())) choose();
    }
    private void choose() {
        onClose();
        if (selected < 0) return;
        Module m = items.get(selected);
        if (m instanceof com.example.examplemod.client.module.ToolModule tool) tool.openFromGui(parent);
        else if (m.isActionBind()) m.runKeyAction();
        else m.toggle();
    }
    public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        if (e.button() == 0) choose(); else onClose();
        return true;
    }
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        page = Math.floorMod(page + (dy > 0 ? -1 : 1), Math.max(1, (items.size()+7)/8));
        selected = -1;
        return true;
    }
    public void extractRenderState(GuiGraphicsExtractor g, int x, int y, float delta) {
        int cx = width/2, cy = height/2, n = Math.min(8,items.size()-page*8);
        double angle = Math.atan2(y-cy,x-cx) + Math.PI/2;
        selected = n == 0 || Math.hypot(x-cx,y-cy)<23 ? -1 : page*8 + Math.floorMod((int)Math.round(angle*n/Math.TAU), n);
        double t = ClientPreferences.animationsEnabled() ? 1-Math.exp(-(System.nanoTime()-opened)*2e-8) : 1;
        double radius = Math.min(105, Math.min(cx-48,cy-18))*(.72+.28*t);
        g.fill(0,0,width,height,0x8008101b);
        for (int i=0;i<n;i++) {
            double a = Math.TAU*i/n;
            int px = cx+(int)(Math.sin(a)*radius), py = cy-(int)(Math.cos(a)*radius);
            Module m = items.get(page*8+i);
            boolean hot = selected == page*8+i;
            int w = Math.min(92, (int)(radius*1.2));
            StudioUi.round(g,px-w/2,py-10,w,20,7,hot ? StudioUi.ACCENT : 0xf01a2634);
            String label = font.plainSubstrByWidth(m.getName(),w-8);
            g.text(font,label,px-font.width(label)/2,py-4,hot ? 0xff101926 : m.isEnabled() ? StudioUi.ACCENT : StudioUi.TEXT,false);
        }
        g.centeredText(font,n==0 ? "Star modules in ClickGUI first" : selected < 0 ? "Cancel" : items.get(selected).getName(),cx,cy-4,-1);
        if (items.size()>8) g.centeredText(font,"Scroll · "+(page+1)+"/"+((items.size()+7)/8),cx,cy+9,StudioUi.MUTED);
    }
}
