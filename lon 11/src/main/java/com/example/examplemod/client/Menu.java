package com.example.examplemod.client;

import com.example.examplemod.client.module.Module;
import com.example.examplemod.client.module.Setting;
import com.example.examplemod.client.render.Canvas;
import com.example.examplemod.client.render.Icon;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.IntConsumer;

import static com.example.examplemod.client.GuiMotion.*;
import static com.example.examplemod.client.module.ModuleManager.*;
import static com.example.examplemod.client.render.Canvas.alpha;
import static com.example.examplemod.client.render.Style.*;

/** Layout, hit testing and input for the ClickGUI. All positions are in the same scaled space. */
public final class Menu {
    public static final int WIDTH = 952, HEIGHT = 586;
    private static final String[] TABS = {"Combat", "Items", "Movement", "Visuals", "HUD", "Interface", "Building", "Utility", "Favorites", "Keyboard", "Friends"};
    private static final Icon[] ICONS = {Icon.SWORD, Icon.BOX, Icon.MOVE, Icon.EYE, Icon.HUD, Icon.GEAR, Icon.EDIT, Icon.BOLT, Icon.STAR, Icon.KEY, Icon.PERSON};
    private static final int FAV = 8, BINDS = 9, FRIENDS = 10;
    private final ClientProfiles config;
    private final Runnable openEditor, close;
    private final List<Hit> hits = new ArrayList<>();
    private final List<Module> visible = new ArrayList<>();
    private final Map<Object, Float> motion = new IdentityHashMap<>();
    private final Map<Module, Float> hover = new IdentityHashMap<>();
    private Module selected = AIM_ASSIST, binding;
    private int page, accent;
    private boolean searching, bindList;
    private int layout;
    private float keyboardIntro;
    private final Map<Integer,String> vanilla=new java.util.HashMap<>();
    private final float[] keysOver=new float[1008];
    private Module mapModule;
    private String mapDetail;
    public void gameKey(int code,String name){vanilla.merge(code,name,(a,b)->a+" · "+b);}
    public void clearKeys(){vanilla.clear();}
    private String search = "", message = "";
    private float messageTime, mx, my, x, y, dt, selectionY, scroll, scrollGoal, maxScroll, settingsScroll, settingsGoal, maxSettings;
    private float sliderStart, sliderWidth, resetTimer, detailProgress = 1;
    private Setting drag;
    private int scrollDrag;
    private float scrollOffset, scrollSpan;
    private record Hit(float x, float y, float w, float h, IntConsumer action) {
        boolean contains(float px, float py) { return px >= x && py >= y && px < x + w && py < y + h; }
    }

    public Menu(ClientProfiles config, Runnable openEditor, Runnable close) {
        this.config = config;
        this.openEditor = openEditor;
        this.close = close;
        selectionY = tabY(0);
    }

    private static float tabY(int i) { return 92 + 35 * i + (i >= FAV ? 34 : 0); }
    private boolean inside(float l, float t, float w, float h) { return mx >= l && my >= t && mx < l + w && my < t + h; }
    private boolean hit(float l, float t, float w, float h, IntConsumer action) {
        hits.add(new Hit(l, t, w, h, action));
        return inside(l, t, w, h);
    }
    private boolean clipped(float l, float t, float w, float h, float top, float bottom, IntConsumer action) {
        float start = Math.max(t, top), end = Math.min(t + h, bottom);
        return end > start && hit(l, start, w, end - start, action);
    }
    private void say(String value) { message = value; messageTime = 2.4f; }
    private void toggle(Module m) { com.example.examplemod.client.module.ModuleManager.toggle(m); config.changed(); }
    private void select(Module m) {
        if (selected == m) return;
        selected = m;
        settingsGoal = settingsScroll = 0;
        detailProgress = 0;
        drag = null;
    }
    private void page(int index) {
        if(index==BINDS && page!=BINDS){mapModule=selected;keyboardIntro=0;bindList=false;}
        page = index;
        search = "";
        searching = false;
        scroll = scrollGoal = 0;
        select(null);
    }
    private void filter() {
        visible.clear();
        String query = search.strip().toLowerCase(Locale.ROOT);
        if (page == FRIENDS && query.isEmpty()) return;
        for (Module m : MODULES) {
            boolean include = !query.isEmpty() ? m.name.toLowerCase(Locale.ROOT).contains(query)
                : page == FAV ? m.isFavorite() : page == BINDS ? m.getKeyCode() >= 0 : m.category.ordinal() == page;
            if (include) visible.add(m);
        }
        if(!query.isEmpty())visible.sort(java.util.Comparator.comparingInt(m->m.name.length()));
        if (!visible.contains(selected)) select(visible.isEmpty() ? null : visible.getFirst());
    }

    public void draw(Canvas c, float mouseX, float mouseY, float delta, float open) {
        hits.clear();
        boolean animate = MOTION.isEnabled();
        dt = animate ? delta * MOTION.value("Speed") * .01f : 10;
        resetTimer = Math.max(0, resetTimer - delta);
        messageTime = Math.max(0, messageTime - delta);
        c.theme(HUD_STYLE.value("Style"));
        accent = config.color();
        x = (c.width - WIDTH) / 2;
        y = (c.height - HEIGHT) / 2 + (1 - open) * 14;
        mx = mouseX; my = mouseY;
        filter();
        c.opacity(open);
        c.fill(0, 0, c.width, c.height, c.glass()?0x4206233b:0x6b030610);
        c.shadow(x, y + 11, WIDTH, HEIGHT, 42, c.glass()?0x5600142d:0xb6000000);
        if(!c.glass())c.round(x - 1, y - 1, WIDTH + 2, HEIGHT + 2, 21, 0xff384051);
        c.round(x, y, WIDTH, HEIGHT, 20, BASE);
        if(c.glass()){
            float spot=animate("glass-x",Math.clamp(mouseX-x,120f,WIDTH-120f));
            c.rotated(Icon.BLOOM,x+spot,y+116,370,0,0x4674ceff);
            c.rotated(Icon.BLOOM,x+WIDTH-spot,y+HEIGHT-120,330,0,0x324c83fd);
        }
        c.round(x, y, 181, HEIGHT, 20, RAIL);
        c.fill(x + 152, y, 30, HEIGHT, RAIL);
        c.fill(x + 182, y, 1, HEIGHT, EDGE);
        HudSkin.edge(c,x,y,WIDTH,HEIGHT,true);
        if(HUD_STYLE.value("Style")==2) HudSkin.star(c,x+163,y+26,9);
        navigation(c);
        header(c);
        if (page == FRIENDS && search.isBlank()) drawFriends(c);
        else if(page==BINDS && !bindList && search.isBlank()) keyboard(c);
        else {
            drawList(c);
            if(page==BINDS && search.isBlank()){
                c.round(x+305,y+88,99,27,7,HOVER);
                c.center("Show map",x+355,y+102,13,accent,true);
                hit(x+305,y+88,99,27,b->bindList=false);
            }
            drawInspector(c, open);
        }
        c.fill(x + 183, y + 538, WIDTH - 183, 1, EDGE);
        if (binding != null) {
            c.icon(Icon.KEY, x + 207, y + 554, 17, accent);
            c.text("Press a key or mouse button for " + binding.name, x + 234, y + 562, 14, TEXT, true);
            c.right("Esc cancels     Del clears", x + 925, y + 562, 13, SOFT, false);
        } else if (page==BINDS && !bindList && search.isBlank() && messageTime<=0) {
            c.text("Select a module, then click a key to bind it.   ·   Right-click a key to clear it.", x+207,y+562,14,MUTED,false);
        } else if (messageTime > 0) {
            c.text(message, x + 207, y + 562, 14, accent, true);
        } else {
            c.icon(Icon.MOUSE, x + 205, y + 554, 17, DIM);
            c.text("Click to edit     ·     Right-click to toggle     ·     Middle-click to bind", x + 230, y + 562, 13, MUTED, false);
            c.right("Ctrl + scroll    " + config.guiScale() + "%", x + 926, y + 562, 13, SOFT, true);
        }
        c.opacity(1);
    }

    private void navigation(Canvas c) {
        logo(c, x + 24, y + 40, 26, accent);
        c.text("MODULES", x + 25, y + 76, 11, MUTED, true);
        c.text("LIBRARY", x + 25, y + 389, 11, MUTED, true);
        selectionY = damp(selectionY, tabY(page), dt, .07f);
        if (search.isBlank()) c.round(x + 12, y + selectionY, 158, 35, 9, lerpArgb(RAIL, accent, .13f));
        for (int i = 0; i < TABS.length; i++) {
            int tab = i;
            float ty = y + tabY(i);
            boolean hot = hit(x + 12, ty, 158, 35, b -> page(tab));
            boolean active = i == page && search.isBlank();
            if (hot && !active) c.round(x + 12, ty, 158, 35, 9, SURFACE);
            int fg = active ? accent : hot ? TEXT : SOFT;
            c.icon(ICONS[i], x + 25, ty + 9, 17, fg);
            c.text(TABS[i], x + 53, ty + 17.5f, 15, fg, active);
            if (active) c.circle(x + 153, ty + 17.5f, 2.6f, accent);
        }
        boolean hot = hit(x + 15, y + 527, 152, 41, b -> openEditor.run());
        c.round(x + 15, y + 527, 152, 41, 10, hot ? lerpArgb(accent, TEXT, .18f) : accent);
        c.icon(Icon.EDIT, x + 35, y + 539, 17, BASE);
        c.text("Edit HUD", x + 64, y + 547, 15, BASE, true);
    }

    private void header(Canvas c) {
        c.fill(x + 183, y + 77, WIDTH - 183, 1, EDGE);
        String title = search.isBlank() ? TABS[page] : "Results";
        c.text(title, x + 206, y + 39, 23, TEXT, true);
        float l = x + 367;
        boolean hot = hit(l, y + 21, 228, 36, b -> searching = true);
        c.round(l, y + 21, 228, 36, 10, searching ? accent : hot ? DIM : EDGE);
        c.round(l + 1, y + 22, 226, 34, 9, SURFACE);
        c.icon(Icon.SEARCH, l + 11, y + 31, 16, searching ? accent : MUTED);
        String display = search.isEmpty() && !searching ? "Search modules" : search;
        while (display.length() > 1 && c.measure(display, 14, false) > 155) display = display.substring(1);
        float caret = c.text(display, l + 35, y + 39, 14, searching || !search.isEmpty() ? TEXT : MUTED, false);
        if (searching && (System.nanoTime() / 500_000_000L) % 2 == 0) c.fill(caret + 2, y + 31, 1, 16, accent);
        if (!search.isEmpty()) {
            hit(l + 195, y + 21, 33, 36, b -> page(page));
            c.icon(Icon.CLOSE, l + 203, y + 31, 16, SOFT);
        } else c.text("/", l + 207, y + 39, 14, MUTED, true);

        c.round(x + 612, y + 21, 265, 36, 10, SURFACE);
        for (int i = 0; i < ClientProfiles.NAMES.length; i++) {
            int profile = i;
            float left = x + 615 + 86 * i;
            boolean live = config.index() == i;
            hot = hit(left, y + 24, 86, 30, b -> {
                config.select(profile);
                resetTimer = 0;
                say(config.name() + " profile loaded");
            });
            if (live || hot) c.round(left, y + 24, 86, 30, 8, live ? lerpArgb(SURFACE, accent, .17f) : HOVER);
            c.center(ClientProfiles.NAMES[i], left + 43, y + 39, 14, live ? accent : hot ? TEXT : SOFT, live);
        }
        hot = hit(x + 895, y + 21, 36, 36, b -> close.run());
        if (hot) c.round(x + 895, y + 21, 36, 36, 9, HOVER);
        c.icon(Icon.CLOSE, x + 902, y + 28, 22, hot ? TEXT : MUTED);
    }

    private float animate(Object key, float target) {
        float value = damp(motion.getOrDefault(key, target), target, dt, .065f);
        motion.put(key, value);
        return value;
    }

    private static final int[][] BOARD={
        {256,290,291,292,293,294,295,296,297,298,299,300,301,283,284,285},
        {96,49,50,51,52,53,54,55,56,57,48,45,61,259},
        {258,81,87,69,82,84,89,85,73,79,80,91,93,92},
        {280,65,83,68,70,71,72,74,75,76,59,39,257},
        {340,90,88,67,86,66,78,77,44,46,47,344},
        {341,343,342,32,346,347,348,345}
    };
    private static final int[][] NAV={{260,268,266},{261,269,267},{-1,265,-1},{263,264,262}};
    private static final int[][] PAD={{282,331,332,333},{327,328,329,334},{324,325,326,-1},{321,322,323,335},{320,-1,330,-1}};
    private String keyLabel(int code){
        return switch(code){
            case 256->"Esc"; case 259->"Back";case 257->"Enter";case 260->"Ins";case 261->"Del";
            case 266->"PgU";case 267->"PgD";case 268->"Hm";case 269->"End";case 280->"Caps";case 282->"Num";
            case 283->"Prt";case 284->"Scr";case 285->"Pau";case 340,344->"Shift";case 341,345->"Ctrl";
            case 343,347->"Win";case 342->"Alt";case 346->"RAlt";case 348->"Fn";
            case 263->"<";case 262->">";case 264->"Dn";case 265->"Up";case 330->".";case 331->"/";case 332->"*";
            case 333->"-";case 334->"+";case 335->"Ent";default->code>=320&&code<=329?""+(code-320):Module.keyName(code);
        };
    }
    private void cap(Canvas c,int key,float l,float t,float w,float h){
        if(key<0)return;
        Module bound=null;
        for(var m:MODULES)if(m.getKeyCode()==key){bound=m;break;}
        Module owner=bound;
        String game=vanilla.get(key);
        boolean hot=hit(l,t,w,h,b->{
            if(b==1 && owner!=null){config.bind(owner,-1);say("Cleared "+owner.name);}
            else if(b==0 && mapModule!=null){binding=mapModule;finishBind(key);}
            else if(owner!=null){mapModule=owner;}
        });
        if(hot)mapDetail=keyLabel(key)+"   /   "+(owner==null?"No Lon bind":owner.name)+(game==null?"":"   /   "+game);
        float over=keysOver[key]=damp(keysOver[key],hot?1:0,dt,.055f);
        int tone=owner!=null?accent:game!=null?0xff8ab9ff:SOFT;
        int fill=owner!=null?lerpArgb(RAIL,accent,.24f):game==null?SURFACE:0xff21344e;
        c.round(l,t,w,h,5,lerpArgb(fill,tone,.42f*over));
        c.center(keyLabel(key),l+w/2,t+h/2,w<34?10:12,tone,true);
        if(owner!=null)c.round(l+w*.3f,t+h-4,w*.4f,2,1,accent);
    }
    private void keyboard(Canvas c) {
        mapDetail="Move over a key to see its bindings";
        float left=x+206;
        c.text("Keyboard map",left,y+111,17,TEXT,true);
        String[] names={"100%","75%","60%","Bind list"};
        for(int i=0;i<4;i++){
            int n=i;float l=x+625+76*i;
            boolean hot=hit(l,y+95,71,32,b->{if(n==3)bindList=true;else{layout=n;keyboardIntro=0;}});
            c.round(l,y+95,71,32,8,i==layout?accent:hot?HOVER:SURFACE);
            c.center(names[i],l+35.5f,y+111,13,i==layout?BASE:TEXT,true);
        }
        keyboardIntro=damp(keyboardIntro,1,dt,.08f);
        float top=y+149+(1-keyboardIntro)*9;
        float unit=720f/(layout==0?22.7f:layout==1?18.45f:15);
        for(int r=layout==2?1:0;r<BOARD.length;r++){
            float l=left;
            for(int code:BOARD[r]){
                float width=r==0?15f/16:switch(code){
                    case 259->2;case 258,92->1.5f;case 280->1.75f;case 257,340->2.25f;case 344->2.75f;
                    case 32->6.25f;case 341,343,342,346,347,348,345->1.25f;default->1;
                };
                cap(c,code,l,top+r*39,width*unit-3,35);l+=unit*width;
            }
        }
        if(layout!=2)for(int r=0;r<NAV.length;r++)for(int j=0;j<3;j++)
            cap(c,NAV[r][j],left+unit*(15.3f+j),top+(r<2?r+1:r+2)*39,unit-3,35);
        if(layout==0)for(int r=0;r<PAD.length;r++)for(int j=0;j<4;j++){
            int code=PAD[r][j];
            cap(c,code,left+unit*(18.6f+j),top+(r+1)*39,unit*(code==320?2:1)-3,code==334||code==335?74:35);
        }
        c.text("Mouse",left,y+409,13,MUTED,true);
        for(int i=0;i<8;i++)cap(c,Module.mouseBind(i),left+63+i*45,y+393,41,32);
        c.text("Minecraft",x+744,y+409,13,0xff8ab9ff,true);
        c.text("Lon",x+854,y+409,13,accent,true);
        c.text(c.fit(mapDetail,14,true,710),left,y+453,14,TEXT,true);
        c.round(left,y+479,720,41,9,RAIL);
        c.text("Bind",left+12,y+500,14,MUTED,true);
        int id=mapModule==null?-1:MODULES.indexOf(mapModule);
        c.text(mapModule==null?"Select with arrows":mapModule.name+"   ·   "+mapModule.getKeyName(),left+65,y+500,14,accent,true);
        for(int i=0;i<3;i++){
            int n=i; float l=left+520+i*65;
            boolean hot=hit(l,y+483,60,33,b->mapModule=n==2?null:MODULES.get(Math.floorMod(id+(n==0?-1:1),MODULES.size())));
            c.round(l,y+483,60,33,7,hot?HOVER:EDGE);
            c.center(i==0?"Prev":i==1?"Next":"Clear",l+30,y+500,13,TEXT,true);
        }
    }

    private void drawList(Canvas c) {
        float left = x + 205, top = y + 122, bottom = y + 520;
        int enabled = 0;
        for (Module m : visible) if (m.isEnabled()) enabled++;
        c.text(visible.size() + (visible.size() == 1 ? " module" : " modules"), left + 2, y + 102, 14, SOFT, true);
        c.right(enabled + " enabled", left + 328, y + 102, 13, MUTED, false);
        maxScroll = Math.max(0, visible.size() * 56 - 5 - (bottom - top));
        scrollGoal = Math.clamp(scrollGoal, 0f, maxScroll);
        scroll = Math.min(maxScroll, damp(scroll, scrollGoal, dt, .065f));
        c.clip(left, top, 332, bottom - top);
        for (int i = 0; i < visible.size(); i++) {
            Module m = visible.get(i);
            float t = top + i * 56 - scroll, cy = t + 25;
            if (t >= bottom || t + 51 < top) continue;
            boolean hot = clipped(left, t, 330, 51, top, bottom, b -> {
                select(m);
                if (b == 1) toggle(m);
                if (b == 2) binding = m;
            });
            float over = damp(hover.getOrDefault(m, 0f), hot ? 1 : 0, dt, .065f);
            hover.put(m, over);
            float on = animate(m, m.isEnabled() ? 1 : 0);
            boolean current = m == selected;
            int bg = current ? lerpArgb(SURFACE, accent, .1f) : lerpArgb(0xff151b26, HOVER, over);
            if (current) c.round(left, t, 330, 51, 11, lerpArgb(SURFACE, accent, .45f));
            c.round(left + 1, t + 1, 328, 49, 10, bg);
            c.icon(icon(m), left + 15, cy - 9, 19, current ? accent : SOFT);
            c.text(m.name, left + 46, cy, 15, current ? TEXT : 0xffdce3ed, true);
            if (m.getKeyCode() >= 0) {
                String key = m.getKeyName();
                float w = c.measure(key, 12, true) + 14;
                c.round(left + 270 - w, cy - 10, w, 20, 5, 0x7706090e);
                c.center(key, left + 270 - w / 2, cy, 12, SOFT, true);
            } else if (m.isFavorite()) c.icon(Icon.STAR, left + 252, cy - 7, 14, GOLD);
            clipped(left + 276, t, 54, 51, top, bottom, b -> { select(m); toggle(m); });
            com.example.examplemod.client.render.Style.toggle(c, left + 283, cy, on, accent);
        }
        c.unclip();
        scrollbar(c, 1, left + 335, top, bottom - top, scroll, maxScroll);
        if (visible.isEmpty()) {
            c.icon(Icon.SEARCH, left + 151, top + 124, 28, MUTED);
            c.center(page == FAV && search.isEmpty() ? "No favorites yet" : "No matching modules", left + 165, top + 181, 16, TEXT, true);
            c.center("Select another tab or change your search.", left + 165, top + 208, 13, MUTED, false);
        }
    }

    private void drawInspector(Canvas c, float open) {
        float l = x + 556, t = y + 95, w = 374, h = 425;
        c.round(l, t, w, h, 14, RAIL);
        if(c.glass())c.lens(l,t,w,h,14);
        if (selected == null) {
            c.center("Select a module to edit", l + w / 2, t + h / 2, 15, MUTED, false);
            return;
        }
        Module m = selected;
        detailProgress = Math.min(1, detailProgress + dt * 7);
        float ease = easeOut(detailProgress);
        c.opacity(open * (.45f + .55f * ease));
        t += (1 - ease) * 6;
        c.round(l + 18, t + 18, 40, 40, 10, lerpArgb(RAIL, accent, .13f));
        c.icon(icon(m), l + 27, t + 27, 22, accent);
        c.text(m.name, l + 70, t + 38, 19, TEXT, true);
        boolean hot = hit(l + w - 95, t + 22, 33, 32, b -> { m.toggleFavorite(); config.changed(); });
        c.icon(Icon.STAR, l + w - 88, t + 28, 19, m.isFavorite() ? GOLD : hot ? TEXT : MUTED);
        hit(l + w - 59, t + 20, 47, 36, b -> toggle(m));
        com.example.examplemod.client.render.Style.toggle(c, l + w - 51, t + 38, animate(m, m.isEnabled() ? 1 : 0), accent);
        int split = m.description.length();
        while (split > 0 && c.measure(m.description.substring(0, split), 14, false) > w - 37) {
            split = Math.max(0, m.description.lastIndexOf(' ', split - 1));
        }
        c.text(m.description.substring(0, split), l + 19, t + 80, 14, SOFT, false);
        if (split < m.description.length()) c.text(c.fit(m.description.substring(split).strip(), 14, false, w - 36),
            l + 19, t + 99, 14, SOFT, false);
        c.fill(l + 18, t + 118, w - 36, 1, EDGE);
        c.icon(Icon.KEY, l + 20, t + 136, 16, SOFT);
        String keyLabel = switch (m.mode) { case TOGGLE -> "Toggle key"; case ACTION -> "Action key"; case HOLD -> "Hold key"; };
        c.text(keyLabel, l + 45, t + 144, 14, SOFT, true);
        hot = hit(l + w - 132, t + 129, 112, 30, b -> {
            if (b == 1) config.bind(m, -1); else binding = m;
        });
        c.round(l + w - 132, t + 129, 112, 30, 7, binding == m ? accent : hot ? HOVER : EDGE);
        c.center(binding == m ? "Press a key" : m.getKeyName(), l + w - 76, t + 144, 13, binding == m ? BASE : TEXT, true);
        c.fill(l + 18, t + 169, w - 36, 1, EDGE);

        float start = t + 180, bottom = t + h - 14, inner = w - 42;
        boolean theme = m == HUD_STYLE;
        int total = theme ? 94 : 0;
        for (Setting setting : m.settings) total += setting.kind == Setting.Kind.SLIDER ? 59 : 43;
        maxSettings = Math.max(0, total - (bottom - start));
        settingsGoal = Math.clamp(settingsGoal, 0f, maxSettings);
        settingsScroll = Math.min(maxSettings, damp(settingsScroll, settingsGoal, dt, .06f));
        c.clip(l + 18, start, w - 33, bottom - start);
        float ty = start - settingsScroll;
        if (Notebook.tool(m)) {
            boolean hover=hit(l+20,ty+4,inner,36,b -> ExampleModClient.instance.notes.open(m));
            c.round(l+20,ty+4,inner,36,8,hover?TEXT:accent);
            c.center("Open "+m.name,l+20+inner/2,ty+22,14,BASE,true);
            ty+=52;
        }
        if (m.settings.isEmpty()) {
            String mode = switch (m.mode) { case TOGGLE -> "Toggle"; case HOLD -> "Hold"; case ACTION -> "Press"; };
            c.text("Activation", l + 20, ty + 21, 14, SOFT, false);
            c.right(mode, l + w - 20, ty + 21, 14, accent, true);
            c.text("Category", l + 20, ty + 64, 14, SOFT, false);
            c.right(m.category.title, l + w - 20, ty + 64, 14, TEXT, true);
        }
        for (Setting s : m.settings) {
            float left = l + 20, right = left + inner, cy = ty + 20;
            c.text(s.label, left, cy, 14, TEXT, false);
            switch (s.kind) {
                case SWITCH -> {
                    clipped(left, ty, inner, 40, start, bottom, b -> { s.advance(1); config.changed(); });
                    com.example.examplemod.client.render.Style.toggle(c, right - 32, cy, animate(s, s.on() ? 1 : 0), accent);
                }
                case CHOICE -> {
                    boolean over = clipped(left, ty, inner, 40, start, bottom, b -> {
                        s.advance(b == 1 || mx < right - 105 ? -1 : 1); config.changed();
                    });
                    c.round(right - 135, cy - 14, 135, 28, 7, over ? HOVER : SURFACE);
                    c.icon(Icon.BACK, right - 129, cy - 7, 14, MUTED);
                    c.center(s.display(), right - 68, cy, 13, TEXT, true);
                    c.icon(Icon.NEXT, right - 20, cy - 7, 14, MUTED);
                }
                case SLIDER -> {
                    c.right(s.display(), right, cy, 14, accent, true);
                    float sx = left + 5, sw = inner - 10;
                    clipped(left, ty + 27, inner, 26, start, bottom, b -> {
                        if (b == 1) { s.set(s.initial); config.changed(); }
                        else { drag = s; sliderStart = sx; sliderWidth = sw; drag(mx, my); }
                    });
                    if(c.glass()){
                        float part=damp(motion.getOrDefault(s,s.fraction()),s.fraction(),dt,drag==s?.028f:.065f);
                        motion.put(s,part);
                        float thumb=sx+sw*part;
                        float stretch=drag==s?Math.min(8,Math.abs(s.fraction()-part)*sw*.45f):0;
                        c.round(sx,cy+17,sw,6,3,0x5f98acc8);
                        c.round(sx,cy+17,sw*part,6,3,0xff39b9ff);
                        c.round(sx,cy+17,sw*part,2,1,0x9ed8faff);
                        c.shadow(thumb-11-stretch,cy+13,22+stretch*2,17,8,0x80001533);
                        c.round(thumb-11-stretch,cy+12,22+stretch*2,16,8,0xe2e9f8ff);
                        c.round(thumb-8-stretch,cy+13,16+stretch*2,5,3,0xc9ffffff);
                        c.round(thumb-6,cy+25,12,1,1,0x977ac6ff);
                        ty+=59;
                        continue;
                    }
                    float part = drag == s ? s.fraction() : animate(s, s.fraction());
                    if (drag == s) motion.put(s, part);
                    c.round(sx, cy + 18, sw, 4, 2, EDGE);
                    c.round(sx, cy + 18, sw * part, 4, 2, accent);
                    c.circle(sx + sw * part, cy + 20, drag == s ? 7 : 5.5f, accent);
                }
            }
            ty += s.kind == Setting.Kind.SLIDER ? 59 : 43;
        }
        if (theme) {
            c.text("Accent", l + 20, ty + 22, 14, TEXT, false);
            for (int i = 0; i < ClientProfiles.COLORS.length; i++) {
                int index = i, color = ClientProfiles.COLORS[i];
                float cx = l + w - 202 + i * 33;
                clipped(cx - 14, ty + 8, 28, 28, start, bottom, b -> config.setColor(index));
                c.circle(cx, ty + 22, 10, color);
                if (color == accent) c.icon(Icon.CHECK, cx - 7, ty + 15, 14, BASE);
            }
            hot = clipped(l + 20, ty + 50, inner, 33, start, bottom, b -> {
                if (resetTimer > 0) {
                    config.resetKit();
                    say(config.name() + " profile reset");
                    resetTimer = 0;
                } else resetTimer = 3;
            });
            c.round(l + 20, ty + 50, inner, 33, 8, hot ? HOVER : SURFACE);
            c.center(resetTimer > 0 ? "Click again to reset this profile" : "Reset " + config.name() + " profile", l + w / 2, ty + 66, 13, resetTimer > 0 ? WARN : SOFT, true);
        }
        c.unclip();
        scrollbar(c, 2, l + w - 9, start, bottom - start, settingsScroll, maxSettings);
        c.opacity(open);
    }

    private void scrollbar(Canvas c, int id, float left, float top, float height, float current, float max) {
        if (max <= 0) return;
        float thumb = Math.max(24, height * height / (height + max)), pos = top + (height - thumb) * current / max;
        boolean over = hit(left - 4, top, 11, height, b -> {
            scrollDrag = id; scrollSpan = height - thumb;
            scrollOffset = top + (my >= pos && my <= pos + thumb ? my - pos : thumb / 2);
            drag(mx, my);
        });
        c.round(left, top, 3, height, 1.5f, RAIL);
        c.round(left, pos, 3, thumb, 1.5f, over || scrollDrag == id ? accent : 0xff48566a);
    }

    private void drawFriends(Canvas c) {
        float left = x + 206, top = y + 148, bottom = y + 518;
        c.text("Middle-click a player in game to add or remove a friend.", left, y + 108, 15, TEXT, true);
        c.text("Friend Guard protects your list across all profiles.", left, y + 130, 13, MUTED, false);
        Map<java.util.UUID, String> friends = config.friends();
        maxScroll = Math.max(0, friends.size() * 51 - (bottom - top));
        scrollGoal = Math.clamp(scrollGoal, 0f, maxScroll);
        scroll = Math.min(maxScroll, damp(scroll, scrollGoal, dt, .06f));
        c.clip(left, top, 707, bottom - top);
        float pos = top - scroll;
        for (var friend : friends.entrySet()) {
            if (pos + 46 > top && pos < bottom) {
                c.round(left, pos, 705, 45, 9, SURFACE);
                c.icon(Icon.PERSON, left + 16, pos + 13, 19, accent);
                c.text(c.fit(friend.getValue(), 15, true, 400), left + 48, pos + 22, 15, TEXT, true);
                boolean hot = clipped(left + 600, pos + 4, 96, 36, top, bottom, b -> {
                    config.toggleFriend(friend.getKey(), friend.getValue());
                    say("Removed " + friend.getValue());
                });
                c.right("Remove", left + 688, pos + 22, 14, hot ? WARN : SOFT, true);
            }
            pos += 51;
        }
        if (friends.isEmpty()) c.center("No friends added yet", left + 352, top + 168, 16, SOFT, true);
        c.unclip();
        scrollbar(c, 1, left + 717, top, bottom - top, scroll, maxScroll);
    }

    public void click(float px, float py, int button) {
        mx = px; my = py;
        if (binding != null) { finishBind(Module.mouseBind(button)); return; }
        searching = false;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit hit = hits.get(i);
            if (hit.contains(px, py)) { hit.action.accept(button); return; }
        }
    }
    private void finishBind(int key) {
        if (!Module.validKey(key)) { say("That key is reserved"); binding = null; return; }
        Module previous = config.bind(binding, key);
        say(previous == null ? binding.name + "   ·   " + binding.getKeyName() : "Moved " + binding.getKeyName() + " from " + previous.name + " to " + binding.name);
        binding = null;
    }
    public void drag(float px, float py) {
        if (drag != null) { drag.setFraction((px - sliderStart) / sliderWidth); config.changed(); }
        if (scrollDrag > 0) {
            float ratio = Math.clamp((py - scrollOffset) / scrollSpan, 0f, 1f);
            if (scrollDrag == 1) scroll = scrollGoal = maxScroll * ratio;
            else settingsScroll = settingsGoal = maxSettings * ratio;
        }
    }
    public void release() { drag = null; scrollDrag = 0; }
    public void wheel(float px, float py, double amount, boolean control) {
        if (control) { config.resize(config.guiScale() + (amount > 0 ? 5 : -5)); return; }
        if (px < x + 180 || px > x + WIDTH || py < y + 78 || py > y + 538) return;
        if (px >= x + 550 && (page != FRIENDS || !search.isBlank())) settingsGoal = Math.clamp(settingsGoal - (float) amount * 39, 0f, maxSettings);
        else scrollGoal = Math.clamp(scrollGoal - (float) amount * 53, 0f, maxScroll);
    }
    public void type(int codepoint) {
        if (!searching && binding == null && codepoint == '/') { searching = true; return; }
        if (searching && search.length() < 40 && codepoint >= 32 && codepoint < 127) {
            search += Character.toString(codepoint); scrollGoal = scroll = 0;
        }
    }
    public void key(int key, int mods) {
        if (binding != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE) binding = null;
            else if (key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) finishBind(-1);
            else if (key != -1) finishBind(key);
            return;
        }
        if (key == GLFW.GLFW_KEY_RIGHT_ALT) { close.run(); return; }
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (searching || !search.isEmpty()) page(page);
            else close.run();
        } else if (key == GLFW.GLFW_KEY_F && (mods & GLFW.GLFW_MOD_CONTROL) != 0) {
            searching = true;
        } else if (searching && key == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1); scroll = scrollGoal = 0;
        } else if (key == GLFW.GLFW_KEY_ENTER) {
            if (searching) searching = false; else if (selected != null) toggle(selected);
        } else if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN) {
            int next = visible.indexOf(selected) + (key == GLFW.GLFW_KEY_UP ? -1 : 1);
            if (next < 0 || next >= visible.size()) return;
            select(visible.get(next));
            if (next * 56 < scrollGoal) scrollGoal = next * 56;
            if (next * 56 + 51 > scrollGoal + 398) scrollGoal = next * 56 + 51 - 398;
        }
    }
}
