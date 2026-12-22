package com.example.examplemod.client.module;

import com.example.examplemod.client.Notice;
import com.example.examplemod.client.building.AuctionRestock;
import com.example.examplemod.client.donut.DonutGoliaths;
import com.example.examplemod.client.donut.DonutGoliaths.Goliath;
import com.example.examplemod.client.donut.RegionMapHud;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import java.util.List;

public final class DonutTools {
    private DonutTools() {}
    private static Goliath previous;
    private static boolean near;
    private static long lastSearch;

    public static final class Arrival extends Module implements VisualOptions {
        private final Option mode = Option.choice("donut_arrival_mode","Notify on",0,"Every Goliath","Region change");
        private final Option coords = Option.choice("donut_arrival_coords","Coordinates",0,"Hidden","Shown");
        private final List<Option> options = List.of(mode,coords);
        Arrival() { super("GOLIATH ARRIVAL",-1,Category.DONUT); }
        public List<Option> visualOptions() { return options; }
        public String panelNote() { return "Shows your destination after travel on DonutSMP."; }
    }

    public static final class Border extends Module implements VisualOptions {
        private final Option distance = Option.slider("donut_edge_distance","Warning distance (blocks)",10,500,10,80);
        private final Option mode = Option.choice("donut_edge_mode","Boundary",0,"Goliath","Region");
        private final List<Option> options = List.of(distance,mode);
        Border() { super("BORDER ALERT",-1,Category.DONUT); }
        public List<Option> visualOptions() { return options; }
        public String panelNote() { return "Warns once when approaching a mapped DonutSMP boundary."; }
    }

    public static final class Lookup extends Module implements VisualOptions {
        private final Option hand = Option.choice("donut_lookup_hand","Search item",0,"Main hand","Offhand");
        private final List<Option> options = List.of(hand);
        Lookup() { super("AH LOOKUP",-1,Category.DONUT); }
        public List<Option> visualOptions() { return options; }
        public String panelNote() { return "Search DonutSMP auctions for the held item. Listings only."; }
        @Override public boolean isActionBind() { return true; }
        @Override public void toggle() { runKeyAction(); }
        @Override public void runKeyAction() {
            var mc=Minecraft.getInstance();
            if (mc.player==null || !AuctionRestock.onDonut(mc)) {
                Notice.show("AH Lookup requires DonutSMP");
                return;
            }
            var stack=hand.index()==0 ? mc.player.getMainHandItem() : mc.player.getOffhandItem();
            if (stack.isEmpty()) { Notice.show("Hold an item to search"); return; }
            String id=BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            if (!id.matches("[a-z0-9_]+")) { Notice.show("Unsupported auction item"); return; }
            long now=System.nanoTime();
            if (lastSearch!=0 && now-lastSearch<1_500_000_000L) return;
            lastSearch=now;
            if (mc.gui.screen() instanceof com.example.examplemod.client.ClickGuiScreen) mc.gui.setScreen(null);
            mc.player.connection.sendCommand("ah "+id.replace('_',' '));
        }
    }

    public static void reset() { previous=null; near=false; lastSearch=0; }

    public static void tick(Minecraft mc) {
        var arrival=ModuleManager.ARRIVAL;
        var border=ModuleManager.BORDER;
        if (!arrival.isEnabled() && !border.isEnabled()) { previous=null; near=false; return; }
        if (mc.player==null || mc.level==null || mc.player.tickCount%5!=0) return;
        Goliath here=AuctionRestock.onDonut(mc)?RegionMapHud.here(mc):null;
        if (here==null) { previous=null; near=false; return; }
        boolean changed=!here.equals(previous);
        if (arrival.isEnabled() && changed &&
            (previous==null || arrival.mode.index()==0 || here.region()!=previous.region())) {
            Notice.show("Entered "+here.label()+(arrival.coords.index()==1?" · "+mc.player.blockPosition().toShortString():""));
        }
        previous=here;
        if (!border.isEnabled()) { near=false; return; }
        int scale=mc.level.dimension()==Level.NETHER?8:1;
        double x=mc.player.getX()*scale, z=mc.player.getZ()*scale;
        int size=DonutGoliaths.SQUARE;
        int u=(int)Math.floor((x+DonutGoliaths.HALF)/size);
        int v=(int)Math.floor((z+DonutGoliaths.HALF)/size);
        double dx=x+DonutGoliaths.HALF-u*size, dz=z+DonutGoliaths.HALF-v*size;
        double best=Double.POSITIVE_INFINITY;
        String direction="";
        for (int i=0;i<4;i++) {
            int du=i==0?-1:i==1?1:0, dv=i==2?-1:i==3?1:0;
            var other=DonutGoliaths.atCell(u+du,v+dv);
            if (here.equals(other) || (border.mode.index()==1 && other!=null && other.region()==here.region())) continue;
            double distance=switch(i){case 0->dx; case 1->size-dx; case 2->dz; default->size-dz;};
            if (distance<best) {
                best=distance;
                direction=switch(i){case 0->"west"; case 1->"east"; case 2->"north"; default->"south";};
            }
        }
        best/=scale;
        if (best>border.distance.value()+10) near=false;
        if (!near && best<=border.distance.value()) {
            Notice.show("Boundary "+(int)Math.ceil(best)+" blocks "+direction);
            near=true;
        }
    }
}
