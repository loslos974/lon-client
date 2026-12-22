package com.example.examplemod.client;

import com.example.examplemod.client.module.Module;
import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.*;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import static com.example.examplemod.client.ClientStudio.*;

public final class DeskScreen extends StudioScreen {
    enum Page {
        WHEEL("RADIAL MENU","Click modules to add or remove favorites · Hold your bind to choose"),
        HISTORY("NOTICE HISTORY","Last 100 alerts · Scroll to review"),
        INVENTORY("INVENTORY REWIND","Read-only snapshots · Newest first"),
        DEATH("DEATH RECAP","Health changes before the last death"),
        CHAT("CHAT TABS","Recent messages · Private messages use text matching"),
        PLANNER("CRAFTING PLANNER","Known recipes · First ingredient variant · Click to select"),
        PROFILES("SERVER PROFILES","Click a saved profile to load it on future joins"),
        PROFILE("RENDER PROFILER","Average CPU time per render callback · microseconds"),
        SOUND("SOUND MIXER","Click a sound to change volume · Right click to restore"),
        THEME("THEME CREATOR","HUD style · Left or right click to adjust"),
        MUSIC("SPOTIFY","Windows media session · Open Spotify on this PC"),
        PHOTO("SCREENSHOT STUDIO","Use F2 in game · Freecam controls camera movement");
        final String title,help;
        Page(String title, String help) { this.title=title; this.help=help; }
    }

    private static final Map<String,Integer> volumes = new ConcurrentHashMap<>();
    private static final List<String> sounds = new java.util.concurrent.CopyOnWriteArrayList<>();
    private static final String[] FILTERS = {"Natural","Warm","Cool","Mono"};
    static int filter, framing;
    static boolean focus;
    final Page page;
    private boolean embedded;
    private List<Module> choices;

    void embed(int x,int y,int width,int height) {
        embedded=true;
        bodyX=x;
        bodyY=y;
        bodyW=width;
        bodyH=height-18;
        init(parent.width,parent.height);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g,int x,int y,float delta) {
        if (!embedded) super.extractBackground(g,x,y,delta);
    }
    private int tab, offset, count = 1, recipe = -1;
    private List<String> rows = List.of();
    private List<RecipeDisplayEntry> recipes;
    private List<String> recipeNames;
    private final Map<net.minecraft.world.item.Item,Formula> formulas=new HashMap<>();
    private record Formula(int amount, List<ItemStack> inputs) {}
    private List<ItemStack[]> snapshots;
    private int top, capacity;
    private long refreshed;

    public static float mix(float volume, String id) {
        if (!volumes.containsKey(id) && volumes.size()<1024) {
            int value = 100;
            try { value = Math.clamp(Integer.parseInt(Module.getSavedSetting("volume_"+id)),0,100); }
            catch (NumberFormatException ignored) {}
            if (volumes.putIfAbsent(id,value)==null) sounds.addFirst(id);
        }
        return volume*volumes.getOrDefault(id,100)/100f;
    }

    static void reload() { volumes.clear(); sounds.clear(); StudioTheme.reload(); }

    DeskScreen(Screen parent, Page page) {
        super(Component.literal(page.title),parent);
        this.page = page;
        if (page==Page.INVENTORY) snapshots = List.copyOf(inventory);
        if (page==Page.SOUND) for (String event:List.of("open","close","click","error","success","pop","snap","ding")) mix(0,"lon:ui_"+event);
    }

    private void actions(String[] titles, java.util.function.IntConsumer click) {
        int w = bodyW/titles.length;
        for (int i=0;i<titles.length;i++) {
            int index = i;
            addRenderableWidget(StudioButton.themed(bodyX+w*i,bodyY,w-4,20,titles[i],false,b -> {
                click.accept(index);
                refreshed = 0;
            }));
        }
        top += 26;
    }

    protected void init() {
        if (!embedded) {
            layoutWindow(512,330);
            buildHeader(page.title,null,0,null);
        }
        status = page.help;
        top = bodyY;
        switch (page) {
            case WHEEL -> {
                choices=ModuleManager.MODULES.stream().filter(m->m!=wheel && !ModuleManager.HUD_COMPONENTS.contains(m))
                    .sorted(Comparator.comparing(Module::getName)).toList();
                actions(new String[]{"All modules","Favorites","Try wheel"},i->{
                    if (i==2) wheel.openFromGui(parent);
                    else {tab=i; offset=0; refresh();}
                });
            }
            case HISTORY -> actions(new String[]{"Clear history"},i->{ synchronized(ClientStudio.class) { notices.clear(); } refresh(); });
            case DEATH -> actions(new String[]{"Last death","Live health log"},i->{tab=i; offset=0; refresh();});
            case CHAT -> actions(new String[]{"Public","Private","Server"},i->{ tab=i; offset=0; say(new String[]{"Public messages","Private messages","Server announcements"}[i]); });
            case INVENTORY -> actions(new String[]{"Newer","Older"},i->tab=Math.clamp(tab+(i==0?-1:1),0,Math.max(0,snapshots.size()-1)));
            case PROFILE -> actions(new String[]{"Start","Stop","Clear"},i->{ if (i==2) times.clear(); else profiling=i==0; });
            case PROFILES -> actions(new String[]{"Unlink server"},i->link(null));
            case PLANNER -> {
                if (minecraft.player==null || minecraft.level==null) { recipes=List.of(); break; }
                if (recipes==null) {
                    var ctx=SlotDisplayContext.fromLevel(minecraft.level);
                    recipes=minecraft.player.getRecipeBook().getCollections().stream().flatMap(c->c.getRecipes().stream())
                        .filter(e-> e.display() instanceof ShapedCraftingRecipeDisplay || e.display() instanceof ShapelessCraftingRecipeDisplay)
                        .sorted(Comparator.comparing(e->e.display().result().resolveForFirstStack(ctx).getHoverName().getString())).toList();
                    recipeNames=recipes.stream().map(e->e.display().result().resolveForFirstStack(ctx).getHoverName().getString()).toList();
                    for (var entry:recipes) {
                        var display=entry.display();
                        var output=display.result().resolveForFirstStack(ctx);
                        if (output.isEmpty()) continue;
                        var slots=display instanceof ShapedCraftingRecipeDisplay shaped ? shaped.ingredients()
                            : ((ShapelessCraftingRecipeDisplay)display).ingredients();
                        var inputs=slots.stream().map(slot->slot.resolveForFirstStack(ctx)).filter(stack->!stack.isEmpty()).toList();
                        if (!inputs.isEmpty()) formulas.putIfAbsent(output.getItem(),new Formula(output.getCount(),inputs));
                    }
                }
                actions(new String[]{"Recipes","−64","−1","+1","+64"},i->{
                    if (i==0) {recipe=-1; offset=0;}
                    count=Math.clamp(count+new int[]{0,-64,-1,1,64}[i],1,100000);
                    refresh();
                });
            }
            case MUSIC -> actions(new String[]{"Previous","Play / pause","Next","HUD"},i->{
                if (i==3) { FX.music.step(1); if (FX.music.index()==1) FX.setEnabled(true); }
                else Spotify.command(i);
            });
            case PHOTO -> actions(new String[]{"Filter","Frame","Focus","Freecam","Return"},i->{
                switch (i) {
                    case 0 -> filter=(filter+1)%4;
                    case 1 -> framing=(framing+1)%3;
                    case 2 -> focus=!focus;
                    case 3 -> ModuleManager.FREECAM.toggle();
                    case 4 -> minecraft.gui.setScreen(null);
                }
            });
            default -> {}
        }
        capacity=Math.max(1,(bodyY+bodyH-top)/18);
        refresh();
    }

    private void link(String name) {
        String key=server();
        if (key.isEmpty()) { warn("Join a multiplayer server first"); return; }
        String previous = servers.getProperty(key);
        if (name==null) servers.remove(key); else servers.setProperty(key,name);
        try (var out=Files.newOutputStream(file)) {
            servers.store(out,"Server profiles");
            good(name==null?"Unlinked":"Linked to "+name);
        } catch (java.io.IOException e) {
            if (previous==null) servers.remove(key); else servers.setProperty(key,previous);
            warn("Unable to save link");
        }
        refresh();
    }

    private List<String> plan() {
        if (minecraft.level==null) return List.of();
        var ctx=SlotDisplayContext.fromLevel(minecraft.level);
        if (recipe<0) return recipeNames==null ? List.of() : recipeNames;
        var display=recipes.get(recipe).display();
        var result=display.result().resolveForFirstStack(ctx);
        int batches=Math.ceilDiv(count,Math.max(1,result.getCount()));
        var inputs=display instanceof ShapedCraftingRecipeDisplay d ? d.ingredients() : ((ShapelessCraftingRecipeDisplay)display).ingredients();
        Map<String,Integer> required=new LinkedHashMap<>();
        for (var input: inputs) {
            var stack=input.resolveForFirstStack(ctx);
            if (!stack.isEmpty()) required.merge(stack.getHoverName().getString(),batches*stack.getCount(),Integer::sum);
        }
        var lines=new ArrayList<String>();
        lines.add(result.getHoverName().getString()+" × "+count+"   ·   "+batches+" crafts   ·   output "+batches*result.getCount());
        required.forEach((name,n)->lines.add(n+" × "+name));
        var raw=new LinkedHashMap<String,Long>();
        var spare=new HashMap<net.minecraft.world.item.Item,Long>();
        var path=new HashSet<net.minecraft.world.item.Item>();
        path.add(result.getItem());
        int[] budget={2048};
        for (var input:inputs) {
            var stack=input.resolveForFirstStack(ctx);
            if (!stack.isEmpty()) expand(stack,(long)batches*stack.getCount(),raw,spare,path,budget);
        }
        lines.add("Base materials · first known recipes, reversible pairs stop here");
        raw.forEach((name,n)->lines.add(n+" × "+name));
        return lines;
    }

    private void expand(ItemStack stack,long amount,Map<String,Long> raw,
                        Map<net.minecraft.world.item.Item,Long> spare,Set<net.minecraft.world.item.Item> path,int[] budget) {
        var item=stack.getItem();
        long left=spare.getOrDefault(item,0L);
        spare.put(item,Math.max(0,left-amount));
        if (left>=amount) return;
        amount-=left;
        var formula=formulas.get(item);
        if (formula==null || --budget[0]<0 || path.size()>=10 || amount>1_000_000_000L ||
            formula.inputs.stream().anyMatch(part->path.contains(part.getItem()) || part.getItem()==item) || !path.add(item)) {
            raw.merge(stack.getHoverName().getString(),amount,Long::sum);
            return;
        }
        long batches=Math.ceilDiv(amount,formula.amount);
        spare.put(item,batches*formula.amount-amount);
        for (var input:formula.inputs) expand(input,batches*input.getCount(),raw,spare,path,budget);
        path.remove(item);
    }

    private void refresh() {
        rows=switch (page) {
            case HISTORY -> history();
            case DEATH -> tab==0?death:List.copyOf(health);
            case WHEEL -> choices.stream().filter(m->tab==0 || m.isFavorite()).map(Module::getName).toList();
            case CHAT -> List.copyOf(chat.get(tab));
            case PROFILES -> ClientProfiles.names();
            case PROFILE -> times.entrySet().stream().sorted(Map.Entry.<String,Double>comparingByValue().reversed())
                .map(e->String.format(Locale.ROOT,"%7.1f µs     %s",e.getValue(),e.getKey())).toList();
            case PLANNER -> plan();
            case SOUND -> List.copyOf(sounds);
            case THEME -> StudioTheme.rows();
            case PHOTO -> List.of("Filter   "+FILTERS[filter],"Frame   "+new String[]{"Off","Cinema","Square"}[framing],
                "Focus   "+(focus?"On":"Off"),"Freecam   "+(ModuleManager.FREECAM.isEnabled()?"On":"Off"));
            default -> List.of();
        };
        offset = Math.clamp(offset,0,Math.max(0,rows.size()-capacity));
        refreshed=System.nanoTime();
    }

    public boolean mouseScrolled(double x,double y,double dx,double dy) {
        offset=Math.clamp(offset-(int)Math.signum(dy)*3,0,Math.max(0,rows.size()-capacity));
        return true;
    }

    public boolean mouseClicked(MouseButtonEvent e,boolean twice) {
        if (super.mouseClicked(e,twice)) return true;
        if (!StudioUi.inside(e.x(),e.y(),bodyX,top,bodyW,capacity*18)) return false;
        int i=offset+(int)(e.y()-top)/18;
        if (i>=rows.size()) return false;
        String key=rows.get(i);
        switch (page) {
            case WHEEL -> {
                choices.stream().filter(m->m.getName().equals(key)).findFirst().ifPresent(Module::toggleFavorite);
                if (parent instanceof ClickGuiScreen gui) gui.refreshFavorites();
            }
            case PROFILES -> link(key);
            case SOUND -> {
                int value=e.button()==1 ? 100 : Math.floorMod(volumes.getOrDefault(key,100)-10,110);
                volumes.put(key,value);
                Module.saveSetting("volume_"+key,""+value);
            }
            case THEME -> { ClickGuiScreen.setStyleIndex(0); StudioTheme.adjust(i,e.button()==1?-1:1); }
            case PLANNER -> { if (recipe<0) {recipe=i; offset=0;} }
            default -> {return false;}
        }
        refresh();
        return true;
    }

    public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta) {
        if (refreshed==0 || (System.nanoTime()-refreshed>400000000L && (page==Page.CHAT || page==Page.PROFILE || page==Page.HISTORY || page==Page.PHOTO))) refresh();
        if (!embedded) beginFrame(g);
        if (page==Page.INVENTORY && !snapshots.isEmpty()) {
            int x=bodyX+(bodyW-180)/2;
            for (int j=0;j<36;j++) {
                ItemStack stack=snapshots.get(tab)[(j+9)%36];
                int px=x+(j%9)*20,py=top+20+j/9*20+(j>=27?4:0);
                StudioUi.round(g,px-1,py-1,18,18,3,0xff243446);
                g.item(stack,px,py);
                g.itemDecorations(font,stack,px,py);
                if (!stack.isEmpty() && StudioUi.inside(mx,my,px,py,16,16)) g.setTooltipForNextFrame(stack.getHoverName(),mx,my);
            }
            g.centeredText(font,"Snapshot "+(tab+1)+" / "+snapshots.size(),bodyX+bodyW/2,top+3,StudioUi.TEXT);
        } else if (page==Page.MUSIC) {
            Spotify.art(g,bodyX,top,64);
            StudioUi.label(g,font,Spotify.title(),bodyX+74,top+12,bodyW-80,StudioUi.TEXT);
            StudioUi.label(g,font,"HUD "+(FX.active(FX.music)?"on":"off"),bodyX+74,top+30,bodyW-80,StudioUi.MUTED);
            g.fill(bodyX,top+70,bodyX+(int)(bodyW*Spotify.progress()),top+73,0xff52de87);
        } else {
            if (rows.isEmpty()) g.centeredText(font,page==Page.PROFILE && !profiling?"Press Start to record":"No entries yet",bodyX+bodyW/2,top+10,StudioUi.MUTED);
            for (int i=offset;i<Math.min(rows.size(),offset+capacity);i++) {
                int y=top+(i-offset)*18;
                String text=rows.get(i);
                boolean selected=page==Page.PROFILES && text.equals(servers.getProperty(server()));
                if (page==Page.WHEEL) {
                    String name=text;
                    selected=choices.stream().anyMatch(m->m.isFavorite() && m.getName().equals(name));
                    text=(selected?"★   ":"☆   ")+name;
                }
                boolean hover=StudioUi.inside(mx,my,bodyX,y,bodyW,18);
                StudioUi.row(g,bodyX,y,bodyW-4,17,selected,hover?1:0);
                if (page==Page.THEME && i>=3) StudioUi.round(g,bodyX+bodyW-32,y+3,22,11,3,StudioTheme.color((i-3)/3));
                if (page==Page.SOUND) text=volumes.getOrDefault(text,100)+"%    "+text;
                StudioUi.label(g,font,text,bodyX+6,y+5,bodyW-14,selected?StudioUi.ACCENT:StudioUi.TEXT);
                if (hover && font.width(text)>bodyW-14) g.setTooltipForNextFrame(Component.literal(text),mx,my);
            }
            if (rows.size()>capacity) {
                int y=top+offset*capacity*18/rows.size();
                g.fill(bodyX+bodyW-2,y,bodyX+bodyW,y+Math.max(3,capacity*capacity*18/rows.size()),StudioUi.ACCENT);
            }
        }
        super.extractRenderState(g,mx,my,delta);
        if (embedded) StudioUi.label(g,font,status,bodyX,bodyY+bodyH+4,bodyW,statusColor);
        else endFrame(g);
    }

    static boolean musicOpen() { var screen=net.minecraft.client.Minecraft.getInstance().gui.screen(); return screen instanceof DeskScreen d && d.page==Page.MUSIC || screen instanceof ClickGuiScreen gui && gui.musicVisible(); }
}
