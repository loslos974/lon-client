package com.example.examplemod.client;

import com.example.examplemod.client.SalePlan.Line;
import com.example.examplemod.client.SalePlan.Mode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class BasketScreen extends StudioScreen {
    private final Mode mode;
    private final ItemStack[] inventory=new ItemStack[36];
    private final boolean[] picked=new boolean[36], allowed=new boolean[36];
    private final Set<String> locks=SellMacros.saved(SellMacros.LOCKED);
    private final Set<String> types=SellMacros.saved(SellMacros.BASKET);
    private final int hand;
    private final List<String> names;
    private int cell, left, top, page, rows;
    private StudioButton submit;

    BasketScreen(Screen parent,Mode mode) {
        super(Component.literal("Review sale"),parent);
        this.mode=mode;
        var inv=Minecraft.getInstance().player.getInventory();
        hand=inv.getSelectedSlot();
        for (int i=0;i<36;i++) inventory[i]=inv.getItem(i).copy();
        for (var line : SalePlan.select(mode,i -> inventory[i],hand,SellMacros.farm.index(),types,locks,
            mode==Mode.MATCH ? SellMacros.keep.index() : 0,27)) picked[line.index()]=true;
        for (int i=0;i<36;i++)
            allowed[i]=picked[i] || (mode==Mode.BASKET && i>=9 && SalePlan.eligible(inventory[i],locks));
        names=types.stream().sorted().toList();
    }

    @Override protected void init() {
        layoutWindow(400,264);
        buildHeader(switch(mode) {
            case HAND -> "SELL HAND";
            case MATCH -> "SELL MATCH";
            case FARM -> "FARM SELL";
            case BASKET -> "SELL BASKET";
            case AUTO -> "AUTO SELL";
        }, null,0,null);
        int bottom=bodyY+bodyH-20, half=(bodyW-6)/2;
        if (mode==Mode.AUTO) {
            rows=Math.max(1,(bodyH-72)/13);
            page=Math.min(page,Math.max(0,names.size()-1)/rows);
            addRenderableWidget(StudioButton.themed(bodyX,bottom,half,20,"NEXT PAGE",false,
                b -> page=(page+1)%Math.max(1,(names.size()+rows-1)/rows))).active=names.size()>rows;
            submit=addRenderableWidget(StudioButton.themed(bodyX+half+6,bottom,half,20,"START AUTO SELL",true,
                b -> SellMacros.startAuto(minecraft,types,locks)));
            submit.active=names.stream().anyMatch(id -> !locks.contains(id));
            if (!submit.active) warn("Save unlocked item types in Sell Basket first.");
            else say("Stops on disconnect, errors or the batch limit.");
            return;
        }
        cell=Math.clamp(Math.min(bodyW/9,(bodyH-54)/4),17,31);
        left=bodyX+(bodyW-9*cell)/2;
        top=bodyY+15;
        if (mode==Mode.BASKET)
            addRenderableWidget(StudioButton.themed(bodyX,bottom,half,20,"SAVE TYPES",false,b -> saveTypes()));
        else addRenderableWidget(StudioButton.themed(bodyX,bottom,half,20,"CANCEL",false,b -> onClose()));
        submit=addRenderableWidget(StudioButton.themed(bodyX+half+6,bottom,half,20,"SELL",true,b -> sell()));
        summary();
    }

    private void summary() {
        int count=0, stacks=0;
        for (int i=0;i<picked.length;i++) if (picked[i]) {
            count+=inventory[i].getCount();
            stacks++;
        }
        submit.active=stacks>0;
        submit.setLabel("SELL "+count+" ITEMS");
        if (stacks==0) {
            if (mode==Mode.BASKET) say("Select plain storage stacks to sell or save.");
            else warn(mode==Mode.HAND ? "Hold a plain, unlocked stackable item." : "No eligible storage stacks.");
        } else say(stacks+" stacks · Moves items into /sell and closes it.");
    }

    private void saveTypes() {
        Set<String> ids=new HashSet<>();
        for (int i=9;i<36;i++) if (picked[i]) ids.add(DonutModules.id(inventory[i]));
        SellMacros.save(SellMacros.BASKET,ids);
        good(ids.isEmpty() ? "Saved list cleared" : "Saved "+ids.size()+" item types for Auto Sell");
    }

    private void sell() {
        if (!DonutModules.ready(minecraft) || (mode==Mode.HAND && minecraft.player.getInventory().getSelectedSlot()!=hand)) {
            warn("Hand or inventory changed. Reopen the preview.");
            return;
        }
        List<Line> lines=new ArrayList<>();
        for (int i=0;i<36;i++) if (picked[i]) lines.add(new Line(i,inventory[i]));
        if (!SellMacros.submit(minecraft,lines,false)) warn("Check inventory and server, then retry.");
    }

    private int slotAt(double x,double y) {
        if (x<left || x>=left+cell*9 || y<top || y>=top+4*cell) return -1;
        return (9+(int)((y-top)/cell)*9+(int)((x-left)/cell))%36;
    }

    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice) {
        if (mode!=Mode.AUTO && e.button()==0) {
            int slot=slotAt(e.x(),e.y());
            if (slot>=0 && allowed[slot]) {
                picked[slot]=!picked[slot];
                summary();
                return true;
            }
        }
        return super.mouseClicked(e,twice);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float partial) {
        beginFrame(g);
        if (mode==Mode.AUTO) drawAuto(g);
        else drawGrid(g,mx,my);
        super.extractRenderState(g,mx,my,partial);
        endFrame(g);
    }

    private void drawAuto(GuiGraphicsExtractor g) {
        StudioUi.label(g,font,"Full storage stacks only · Keep "+SellMacros.autoKeep.index()+" of each",
            bodyX,bodyY,bodyW,StudioUi.TEXT);
        StudioUi.label(g,font,"Sell "+SellMacros.threshold.index()+"+ stacks · "+SellMacros.pause.index()
            +"s gap · "+SellMacros.max.index()+" batches",bodyX,bodyY+13,bodyW,StudioUi.MUTED);
        StudioUi.label(g,font,"Saved types  "+(page+1)+" / "+Math.max(1,(names.size()+rows-1)/rows),
            bodyX,bodyY+27,bodyW,StudioUi.ACCENT);
        for (int i=0;i<rows && page*rows+i<names.size();i++) {
            String id=names.get(page*rows+i);
            boolean locked=locks.contains(id);
            StudioUi.label(g,font,(locked ? "Locked · " : "")+id.replace('_',' '),
                bodyX+4,bodyY+41+i*13,bodyW-8,locked ? StudioUi.WARN : StudioUi.TEXT);
        }
    }

    private void drawGrid(GuiGraphicsExtractor g,int mx,int my) {
        int hover=slotAt(mx,my);
        String label=switch(mode) {
            case HAND -> "Only the highlighted hotbar stack";
            case MATCH -> "Storage matches · Keep "+SellMacros.keep.index()+" stacks";
            case FARM -> SellMacros.farm.caption();
            default -> "Click stacks · Save Types replaces the auto list";
        };
        if (hover>=0 && !inventory[hover].isEmpty()) label=inventory[hover].getHoverName().getString()
            +" × "+inventory[hover].getCount()+(allowed[hover] ? picked[hover] ? " · Selling" : " · Kept" : " · Protected");
        StudioUi.label(g,font,label,bodyX,bodyY,bodyW,StudioUi.TEXT);
        for(int i=0;i<36;i++) {
            int x=left+(i%9)*cell, y=top+((i+27)%36)/9*cell;
            int ink=picked[i] ? 0xff225b50 : allowed[i] ? 0xff253447 : 0xff161d29;
            StudioUi.round(g,x,y,cell-1,cell-1,3,ink);
            if (i==hover || picked[i]) g.outline(x,y,cell-1,cell-1,i==hover ? StudioUi.TEXT : StudioUi.OK);
            if (!inventory[i].isEmpty()) {
                int ix=x+(cell-16)/2, iy=y+(cell-16)/2;
                g.item(inventory[i],ix,iy);
                g.itemDecorations(font,inventory[i],ix,iy);
                if (!allowed[i]) g.fill(x+1,y+1,x+cell-2,y+cell-2,0x85141b28);
            }
        }
        if (top+cell*4+12<bodyY+bodyH-21)
            StudioUi.label(g,font,"Green sells  ·  Dimmed slots stay in your inventory",
                bodyX,top+4*cell+3,bodyW,StudioUi.MUTED);
    }
}
