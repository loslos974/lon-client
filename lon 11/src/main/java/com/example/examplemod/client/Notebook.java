package com.example.examplemod.client;

import com.example.examplemod.client.module.Module;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;
import java.nio.file.*;
import java.io.IOException;
import java.util.*;
import static com.example.examplemod.client.module.ModuleManager.*;

/** Small world-specific notebook. No network requests or access to unopened inventories. */
public final class Notebook {
    static final List<Module> tools=List.of(WAYPOINTS,ROUTES,JOURNAL,RESTOCK,LOADOUT,CHEST_SEARCH,VILLAGERS,REPLAY,TIMELINE);
    static boolean tool(Module page) { return page!=null && tools.contains(page); }
    record Sample(double x,double y,double z,int fps,int ping) {}
    final ArrayDeque<Sample> history=new ArrayDeque<>();
    final Properties data=new Properties();
    private Path file;
    private boolean dirty;
    private int tick,transfer,cursor,clicked;
    private AbstractContainerMenu active;
    private BlockPos lastBlock,container;
    private String lastContents;
    BlockPos destination;
    String label="";
    private int route=-1;
    void register() {
        UseBlockCallback.EVENT.register((p,level,hand,hit)->{
            if(level.isClientSide()) {lastBlock=hit.getBlockPos().immutable();clicked=tick;}
            return InteractionResult.PASS;
        });
        ScreenEvents.AFTER_INIT.register((mc,screen,width,height)->{
            if(AuctionFlip.auction(screen.getTitle().getString()) || !CHEST.isEnabled() || !(screen instanceof AbstractContainerScreen<?> chest) || !storage(chest.getMenu()))return;
            int top=Math.max(2,height/2-24-(chest.getMenu().slots.size()-36)/9*9-60);
            for(int n=0;n<2;n++) {
                int op=n+1;
                Screens.getButtons(screen).add(Button.builder(Component.literal(n==0?"Take":"Dump"),button->{
                    if(!CHEST.isEnabled() || mc.player==null || chest.getMenu()!=mc.player.containerMenu)return;
                    active=chest.getMenu();
                    transfer=transfer==op?0:op;
                    cursor=0;
                }).bounds(width/2-84+n*86,top,82,18).build());
            }
        });
    }
    private static boolean storage(AbstractContainerMenu menu) {return menu instanceof ChestMenu || menu instanceof ShulkerBoxMenu;}
    void open(Module page) {
        var mc=Minecraft.getInstance();
        if(mc.player!=null && mc.level!=null)mc.setScreen(new NotebookScreen(this,page,mc.screen));
    }
    void reset() {
        save();data.clear();history.clear();file=null;dirty=false;
        tick=transfer=0;route=-1;destination=lastBlock=container=null;active=null;lastContents=null;
    }
    void save() {
        if(file==null || !dirty)return;
        try {
            Files.createDirectories(file.getParent());
            var temp=file.resolveSibling(file.getFileName()+".tmp");
            try(var out=Files.newOutputStream(temp)) {data.store(out,"Lon 11 notebook");}
            Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);
            dirty=false;
        } catch(IOException e){ org.slf4j.LoggerFactory.getLogger("Lon 11").warn("Could not save notebook",e); }
    }
    private void load(Minecraft mc) {
        var server=mc.getSingleplayerServer();
        String world=server!=null?server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).toString():
                mc.getCurrentServer()!=null?mc.getCurrentServer().ip:"local";
        var id=UUID.nameUUIDFromBytes((world+"|"+mc.level.dimension().identifier()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        file=FabricLoader.getInstance().getConfigDir().resolve("lon11-notes").resolve(id+".properties");
        if(Files.isRegularFile(file))try(var input=Files.newInputStream(file)) { data.load(input); }
        catch(IOException|IllegalArgumentException e){org.slf4j.LoggerFactory.getLogger("Lon 11").warn("Could not load notebook",e);}
    }
    void put(String key,String value) { if(!value.equals(data.setProperty(key,value)))dirty=true; }
    void remove(String key) { dirty |= data.remove(key)!=null; }
    List<String> keys(String prefix) {return data.stringPropertyNames().stream().filter(k->k.startsWith(prefix)).sorted().toList();}
    static String at(BlockPos pos) { return pos.getX()+" "+pos.getY()+" "+pos.getZ(); }
    static BlockPos pos(String item) {
        String[] parts=item.split(" ",4);
        return new BlockPos(Integer.parseInt(parts[0]),Integer.parseInt(parts[1]),Integer.parseInt(parts[2]));
    }
    void navigate(int index,boolean follow) {
        var points=keys("point.");
        if(index<0 || index>=points.size()) {destination=null;route=-1;return;}
        var row=data.getProperty(points.get(index));
        destination=pos(row);label=row.split(" ",4)[3];route=follow?index:-1;
    }
    static String describe(ItemStack item) {
        if(item.isEmpty())return "Empty";
        return item.getHoverName().getString()+(item.isDamageableItem()?"  "+(item.getMaxDamage()-item.getDamageValue())+"/"+item.getMaxDamage():" ×"+item.getCount());
    }
    static List<String> gear(Minecraft mc) {
        List<String> items=new ArrayList<>();
        for(var slot:List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET,EquipmentSlot.MAINHAND,EquipmentSlot.OFFHAND))
            items.add(describe(mc.player.getItemBySlot(slot)));
        return items;
    }
    static Map<String,Integer> counts(Minecraft mc,int count) {
        Map<String,Integer> kit=new TreeMap<>();
        for(int i=0;i<count;i++) {
            var item=mc.player.getInventory().getItem(i);
            if(!item.isEmpty())kit.merge(item.getHoverName().getString(),item.getCount(),Integer::sum);
        }
        return kit;
    }
    void tick(Minecraft mc) {
        var p=mc.player;
        if(p==null || mc.level==null)return;
        if(file==null)load(mc);
        if(++tick%5==0 && !mc.isPaused()) {
            var info=p.connection.getPlayerInfo(p.getUUID());
            history.add(new Sample(p.getX(),p.getY(),p.getZ(),mc.getFps(),info==null?0:info.getLatency()));
            if(history.size()>120)history.removeFirst();
        }
        if(destination!=null && destination.closerToCenterThan(p.position(),2.5)) {
            ExampleModClient.instance.notice("Reached "+label);
            navigate(route<0?-1:route+1,true);
        }
        var menu=p.containerMenu;
        if(menu!=active) {
            transfer=0;active=menu;lastContents=null;
            container=lastBlock!=null && tick-clicked<50?lastBlock:p.blockPosition();
            if(menu==p.inventoryMenu)save();
        }
        if(!(mc.screen instanceof AbstractContainerScreen<?> screen) || screen.getMenu()!=menu) {transfer=0;return;}
        if(menu instanceof MerchantMenu shop && VILLAGERS.isEnabled() && tick%10==0) {
            int index=0;
            for(var offer:shop.getOffers()) {
                var more=offer.getCostB();
                put("trade."+at(container)+"."+(index++),screen.getTitle().getString()+"   "+describe(offer.getCostA())+
                        (more.isEmpty()?"":" + "+describe(more))+"  →  "+describe(offer.getResult())+"   ·   "+at(container));
            }
        }
        if(!storage(menu))return;
        if(transfer!=0 && CHEST.isEnabled() && menu.getCarried().isEmpty() && mc.gameMode!=null) {
            int moved=0;
            while(cursor<menu.slots.size() && moved<3) {
                var slot=menu.slots.get(cursor++);
                boolean inventory=slot.container==p.getInventory();
                if(!slot.hasItem() || !slot.mayPickup(p) || inventory!=(transfer==2)
                        || inventory && !CHEST.on("Include hotbar") && slot.getContainerSlot()<9)continue;
                mc.gameMode.handleInventoryMouseClick(menu.containerId,slot.index,0,ClickType.QUICK_MOVE,p);
                moved++;
            }
            if(cursor>=menu.slots.size())transfer=0;
        } else transfer=0;
        if(!MEMORY.isEnabled() || container==null || tick%4!=0)return;
        String key="box."+at(container);
        var items=new TreeMap<String,Integer>();
        for(var slot:menu.slots)if(slot.container!=p.getInventory() && slot.hasItem())
            items.merge(slot.getItem().getHoverName().getString(),slot.getItem().getCount(),Integer::sum);
        String value=items.toString();
        if(!value.equals(lastContents)) {
            lastContents=value;
            put(key,System.currentTimeMillis()+" "+value);
        }
    }
}
