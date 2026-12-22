package com.example.examplemod.client;

import com.example.examplemod.client.module.Module;
import com.example.examplemod.client.render.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import java.util.*;
import static com.example.examplemod.client.module.ModuleManager.*;
import static com.example.examplemod.client.render.Style.*;

public final class NotebookScreen extends Screen {
    final Notebook book;
    final Screen parent;
    Module page;
    final GuiMotion.Clock clock=new GuiMotion.Clock();
    final List<Notebook.Sample> samples;
    String query="";
    float left,top,scale,progress;
    int scroll,frame;
    record Row(String key,String text) {}
    final List<Row> rows=new ArrayList<>();
    NotebookScreen(Notebook book,Module page,Screen parent) {
        super(Component.literal("Lon tools"));
        this.book=book;this.page=page;this.parent=parent;
        samples=List.copyOf(book.history);frame=samples.size()-1;
    }
    public boolean isPauseScreen(){return false;}
    public void onClose(){book.save();minecraft.setScreen(parent);}
    public void renderBackground(GuiGraphics g,int x,int y,float t){}
    private boolean points(){return page==WAYPOINTS || page==ROUTES;}
    private boolean graph(){return page==REPLAY || page==TIMELINE;}
    private void row(String key,String text) {
        if(points() || page==JOURNAL || text.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))
            rows.add(new Row(key,text));
    }
    private void refresh(){
        rows.clear();
        var p=minecraft.player;
        if(points() || page==JOURNAL){
            var last=p.blockPosition();
            for(String key:book.keys(points()?"point.":"note.")){
                String v=book.data.getProperty(key);
                if(page==JOURNAL && !v.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))continue;
                var pos=Notebook.pos(v);
                double factor=minecraft.level.dimension()==Level.NETHER?8:.125;
                row(key,v.split(" ",4)[3]+"    ·    "+Notebook.at(pos)+(points()?"    ·    "+Math.round(Math.sqrt(last.distSqr(pos)))+" m":"")+
                    (page==ROUTES?"    ·    Portal XZ  "+(int)Math.floor(pos.getX()*factor)+" "+(int)Math.floor(pos.getZ()*factor):""));
                if(page==ROUTES)last=pos;
            }
        }else if(page==RESTOCK){
            var items=Notebook.counts(minecraft,36);
            for(String key:book.keys("kit.")){
                String name=key.substring(4);
                int have=items.getOrDefault(name,0),need=Integer.parseInt(book.data.getProperty(key));
                row(key,name+"   ·   "+have+" / "+need+(have>=need?"    Ready":"    Missing "+(need-have)));
            }
        }else if(page==LOADOUT){
            var gear=Notebook.gear(minecraft);
            for(int i=0;i<gear.size();i++)row("",gear.get(i)+"     /     Saved   "+book.data.getProperty("gear."+i,"—"));
        }else if(page==CHEST_SEARCH){
            for(String key:book.keys("box.")){
                String[] v=book.data.getProperty(key).split(" ",2);
                String age=(System.currentTimeMillis()-Long.parseLong(v[0]))/60000+"m ago";
                for(String item:v[1].replace("{","").replace("}","").split(", "))
                    if(!item.isEmpty())row(key,item+"    ·    "+key.substring(4)+"   ·   "+age);
            }
        }else if(page==VILLAGERS)for(String key:book.keys("trade."))row(key,book.data.getProperty(key));
        scroll=Math.clamp(scroll,0,Math.max(0,rows.size()-8));
    }
    private void saveEntry(){
        if(points() || page==JOURNAL){
            if(query.isBlank() && page==JOURNAL)return;
            String name=query.isBlank()?"Point "+(book.keys("point.").size()+1):query;
            book.put((points()?"point.":"note.")+System.currentTimeMillis(),Notebook.at(minecraft.player.blockPosition())+" "+name);
        }else if(page==RESTOCK){
            for(String k:book.keys("kit."))book.remove(k);
            Notebook.counts(minecraft,9).forEach((name,n)->book.put("kit."+name,n.toString()));
        }else if(page==LOADOUT){
            var gear=Notebook.gear(minecraft);
            for(int i=0;i<gear.size();i++)book.put("gear."+i,gear.get(i));
        }else return;
        query="";book.save();refresh();
    }
    protected void init(){refresh();}
    public void render(GuiGraphics graphics,int mx,int my,float t){
        var lon=ExampleModClient.instance;
        int accent=lon.config.color();
        scale=Math.min(width/828f,height/508f);
        Canvas c=lon.ui().begin(width,height,scale);
        progress=GuiMotion.damp(progress,1,clock.tick(),MOTION.isEnabled()?.07f:0);
        float x=left=(c.width-780)/2,y=top=(c.height-458)/2+(1-progress)*14;
        c.fill(0,0,c.width,c.height,0x99050a12);
        c.round(x,y,780,458,17,BASE);
        c.text("LON   /   Tools",x+22,y+32,18,accent,true);
        c.text(page.name,x+218,y+32,21,TEXT,true);
        c.right("Esc   Back",x+755,y+32,13,SOFT,true);
        for(int i=0;i<Notebook.tools.size();i++){
            var m=Notebook.tools.get(i);
            float v=y+61+i*42;
            boolean hot=mx/scale>x && mx/scale<x+197 && my/scale>=v && my/scale<v+40;
            c.round(x+12,v,182,38,8,page==m?accent:hot?HOVER:RAIL);
            c.text(m.name,x+24,v+19,14,page==m?BASE:TEXT,true);
        }
        x+=218;
        if(graph()){
            c.text("Last 30 seconds    /    Click to inspect",x,y+75,14,SOFT,false);
            c.round(x,y+102,538,235,10,SURFACE);
            if(frame>=0){
                var sample=samples.get(frame);
                for(int i=1;i<samples.size();i++){
                    float step=500f/Math.max(1,samples.size()-1),u=x+18+i*step;
                    var a=samples.get(i-1);var b=samples.get(i);
                    for(int j=0;j<2;j++){
                        double h=page==TIMELINE?(j==0?a.fps():a.ping()):100+(j==0?a.x()-sample.x():a.z()-sample.z());
                        double k=page==TIMELINE?(j==0?b.fps():b.ping()):100+(j==0?b.x()-sample.x():b.z()-sample.z());
                        c.line(u-step,y+321-(float)Math.clamp(h,0,200),u,y+321-(float)Math.clamp(k,0,200),2,j==0?accent:GOLD);
                    }
                }
                float u=x+18+500f*frame/Math.max(1,samples.size()-1);
                c.line(u,y+111,u,y+330,1,TEXT);
                c.text(page==TIMELINE?sample.fps()+" FPS    /    "+sample.ping()+" ms":
                    "X %.1f    Y %.1f    Z %.1f".formatted(sample.x(),sample.y(),sample.z()),x,y+370,17,accent,true);
                c.text((samples.size()-1-frame)*.25+" seconds ago",x,y+405,14,SOFT,false);
            }
        }else{
            c.round(x,y+62,375,38,8,SURFACE);
            c.text(query.isEmpty()?points()?"Name this location":page==JOURNAL?"Write a note or search":"Type to search":c.fit(query,14,false,346),x+12,y+81,14,query.isEmpty()?MUTED:TEXT,false);
            boolean editable=points() || page==JOURNAL || page==RESTOCK || page==LOADOUT;
            if(editable){
                c.round(x+387,y+62,151,38,8,accent);
                c.center(points() || page==JOURNAL?"Save here":"Save current",x+462,y+81,14,BASE,true);
            }
            for(int i=0;i<8 && i+scroll<rows.size();i++){
                float v=y+113+i*37;
                c.round(x,v,538,34,6,my/scale>=v && my/scale<v+34?HOVER:RAIL);
                c.text(c.fit(rows.get(scroll+i).text,14,false,510),x+11,v+17,14,TEXT,false);
            }
            if(rows.isEmpty())c.text(c.fit(page.description,14,false,530),x,y+142,14,SOFT,false);
            c.text(points()?"Click to track   ·   Right-click to stop   ·   Shift + Delete removes hovered point":
                page==JOURNAL?"Shift + Delete removes hovered note":"Scroll for more",x,y+430,12,SOFT,false);
        }
        lon.ui().submit(graphics,c,scale);
        hovered=mx/scale>=left+218 && mx/scale<left+756 && my/scale>=top+113 && my/scale<top+409?(int)((my/scale-top-113)/37)+scroll:-1;
    }
    private int hovered=-1;
    public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        float x=(float)e.x()/scale-left,y=(float)e.y()/scale-top;
        if(x>680 && y>=0 && y<55)onClose();
        else if(x>=12 && x<194 && y>=61 && y<439){
            page=Notebook.tools.get((int)((y-61)/42));query="";scroll=0;refresh();
        }else if(graph() && x>=218 && y>=102 && y<=337 && !samples.isEmpty())
            frame=Math.clamp(Math.round((x-236)/500*(samples.size()-1)),0,samples.size()-1);
        else if(x>=605 && x<=756 && y>=62 && y<=100)saveEntry();
        else if(points() && hovered>=0 && hovered<rows.size())book.navigate(e.button()==1?-1:hovered,page==ROUTES);
        return true;
    }
    public boolean mouseScrolled(double x,double y,double h,double v){scroll-=Math.signum(v);refresh();return true;}
    public boolean charTyped(CharacterEvent e){
        if(!graph() && query.length()<80 && !Character.isISOControl(e.codepoint())){query+=Character.toString(e.codepoint());scroll=0;refresh();}
        return true;
    }
    public boolean keyPressed(KeyEvent e){
        if(e.key()==256)onClose();
        if(e.key()==257)saveEntry();
        if(e.key()==259 && !query.isEmpty()){query=query.substring(0,query.offsetByCodePoints(query.length(),-1));refresh();}
        if(e.key()==261 && (e.modifiers()&1)!=0 && (points()||page==JOURNAL) && hovered>=0 && hovered<rows.size()){
            book.remove(rows.get(hovered).key);if(points())book.navigate(-1,false);refresh();
        }
        return true;
    }
}
