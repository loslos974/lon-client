package com.example.examplemod.client;

import com.example.examplemod.client.DonutModules.Action;
import com.example.examplemod.client.DonutModules.Switch;
import com.example.examplemod.client.SalePlan.Line;
import com.example.examplemod.client.SalePlan.Mode;
import com.example.examplemod.client.building.AuctionRestock;
import com.example.examplemod.client.module.Module;
import com.example.examplemod.client.module.VisualOptions.Option;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static com.example.examplemod.client.module.Module.Category.DONUT;

final class SellMacros {
    private SellMacros() {}
    static final String BASKET = "donut_sell_basket", LOCKED = "donut_sell_locked";
    static final Option farm = Option.choice("donut_sell_farm","Preset",0,"Crops","Mob drops","Mining","All three");
    static final Option keep = Option.slider("donut_sell_keep","Reserve stacks",0,8,1,0);
    static final Option threshold = Option.slider("donut_sell_threshold","Full stacks to start",1,27,1,9);
    static final Option autoKeep = Option.slider("donut_auto_keep","Keep full stacks per type",0,8,1,1);
    static final Option pause = Option.slider("donut_auto_pause","Minimum gap (seconds)",10,300,5,45);
    static final Option max = Option.slider("donut_auto_limit","Batch limit",1,100,1,10);
    private static final Switch AUTO = new Switch(DONUT,"AUTO SELL",
        "Review saved basket types. Full storage stacks only.",threshold,autoKeep,pause,max) {
        @Override public void toggle() {
            if (isEnabled()) { stop("Auto Sell stopped"); return; }
            var mc = Minecraft.getInstance();
            if (DonutModules.ready(mc) && DonutModules.onServer(mc)) review(mc,Mode.AUTO);
        }
    };

    static void register(List<Module> list) {
        list.add(new Action(DONUT,"SELL MENU","OPEN SELL","Open the server chest for manual sales.",
            mc -> DonutModules.command(mc,"sell")));
        list.add(new Action(DONUT,"SELL HAND","REVIEW STACK","Review just the selected hotbar stack.",
            mc -> review(mc,Mode.HAND)));
        list.add(new Action(DONUT,"SELL MATCH","REVIEW MATCHES","Sell storage copies of the held item.",
            mc -> review(mc,Mode.MATCH),keep));
        list.add(new Action(DONUT,"FARM SELL","REVIEW DROPS","Check a preset batch of farm drops.",
            mc -> review(mc,Mode.FARM),farm));
        list.add(new Action(DONUT,"SELL BASKET","EDIT BASKET","Pick exact slots and save types for Auto Sell.",
            mc -> review(mc,Mode.BASKET)));
        list.add(AUTO);
        list.add(new Action(DONUT,"AH SELL","PRICE STACK","Price the held stack by unit or total.",
            mc -> PriceScreen.open(mc,false)));
        list.add(new Action(DONUT,"ORDER SEARCH","FIND ORDERS","Search buy orders for the held item.",
            mc -> lookup(mc,"order","orders")));
        list.add(new Action(DONUT,"WORTH CHECK","CHECK WORTH","Look up the held item or browse prices.",
            mc -> lookup(mc,"worth","worth")));
        list.add(new Action(DONUT,"SELL HISTORY","OPEN HISTORY","Review server sales with /sellhistory.",
            mc -> DonutModules.command(mc,"sellhistory")));
    }

    private static void lookup(Minecraft mc,String cmd,String empty) {
        var hand=mc.player.getMainHandItem();
        if (hand.isEmpty()) DonutModules.command(mc,empty);
        else DonutModules.search(mc,cmd,DonutModules.id(hand));
    }

    private static void review(Minecraft mc,Mode mode) {
        if (busy()) { Notice.show("A sale is in progress"); return; }
        mc.gui.setScreen(new BasketScreen(mc.gui.screen(),mode));
    }

    static Set<String> saved(String key) {
        String csv=Module.getSavedSetting(key);
        var ids=new HashSet<String>();
        if (csv!=null) for (String id : csv.split(",")) if (id.matches("[a-z0-9_]+")) ids.add(id);
        return ids;
    }

    static void save(String key,Set<String> types) {
        Module.saveSetting(key,String.join(",",new java.util.TreeSet<>(types)));
    }

    private record Rules(Set<String> types, Set<String> locks, int minimum, int reserve, int delay) {}
    private static Rules approvedRules;
    private static int remaining;
    private static long nextAuto;
    private static Transfer transfer;
    private static ClientLevel world;

    static boolean busy() { return transfer!=null; }
    static void reset() {
        AUTO.setEnabled(false);
        approvedRules=null;
        world=null;
        transfer=null;
        remaining=0;
        nextAuto=0;
    }

    static void startAuto(Minecraft mc,Set<String> approved,Set<String> locks) {
        if (approved.isEmpty() || busy() || !DonutModules.ready(mc) || !DonutModules.onServer(mc)
            || !saved(BASKET).equals(approved) || !saved(LOCKED).equals(locks)) return;
        world=mc.level;
        approvedRules=new Rules(Set.copyOf(approved),Set.copyOf(locks),threshold.index(),autoKeep.index(),pause.index());
        remaining=max.index();
        AUTO.setEnabled(true);
        nextAuto=System.nanoTime()+3_000_000_000L;
        DonutModules.returnToGame(mc);
        Notice.show("Auto Sell on · "+remaining+" batches maximum");
    }

    private static void stop(String reason) {
        boolean partial=transfer!=null && transfer.next>0;
        reset();
        String message=reason+(partial ? " · Check your sell chest" : "");
        Notice.show(message);
        var mc=Minecraft.getInstance();
        if (mc.player!=null && mc.gui.screen()!=null)
            mc.gui.hud.getChat().addClientSystemMessage(Component.literal("[Lon] "+message));
    }

    static boolean submit(Minecraft mc,List<Line> lines,boolean auto) {
        if (busy() || !DonutModules.ready(mc) || !SalePlan.unchanged(lines,mc.player.getInventory()::getItem,saved(LOCKED)))
            return false;
        if (!DonutModules.command(mc,"sell")) return false;
        transfer=new Transfer(mc,lines,auto);
        return true;
    }

    static void tick(Minecraft mc) {
        if (!busy() && !AUTO.isEnabled()) return;
        var p=mc.player;
        if (!AuctionRestock.onDonut(mc) || !p.isAlive() || p.isSpectator()
            || (AUTO.isEnabled() && (world!=mc.level || approvedRules==null))) {
            stop("Sale stopped · player or world changed");
            return;
        }
        if (busy()) { transfer.tick(mc); return; }
        if (p.tickCount%10!=0 || System.nanoTime()<nextAuto || mc.gui.screen()!=null
            || !DonutModules.ready(mc) || p.isUsingItem() || p.hurtTime>0 || !p.onGround()
            || p.getDeltaMovement().horizontalDistanceSqr()>.0025 || CombatTools.recentFight()) return;
        if (!saved(BASKET).equals(approvedRules.types()) || !saved(LOCKED).equals(approvedRules.locks())) {
            stop("Auto Sell stopped · basket or locks changed");
            return;
        }
        if (CombatTools.busy()) return;
        var lines=SalePlan.select(Mode.AUTO,p.getInventory()::getItem,0,0,approvedRules.types(),
            approvedRules.locks(),approvedRules.reserve(),27);
        if (lines.size()>=approvedRules.minimum() && !submit(mc,lines,true)) stop("Auto Sell stopped · try again");
    }

    /** One visible chest and one quick move at a time. Never retry a rejected click. */
    private static final class Transfer {
        private final LocalPlayer actor;
        private final ClientLevel level;
        private final List<Line> lines;
        private final boolean auto;
        private AbstractContainerScreen<?> screen;
        private ChestMenu chest;
        private int next, wait, ticks;
        private Slot last;
        private long expires;

        Transfer(Minecraft mc,List<Line> lines,boolean auto) {
            actor=mc.player;
            level=mc.level;
            this.lines=List.copyOf(lines);
            this.auto=auto;
            expires=System.nanoTime()+6_000_000_000L;
        }

        void tick(Minecraft mc) {
            if (actor!=mc.player || level!=mc.level || actor.hurtTime>0 || System.nanoTime()>expires || ++ticks>250
                || (auto && (!AUTO.isEnabled() || CombatTools.recentFight()))) {
                stop("Sale interrupted or timed out");
                return;
            }
            var gui=mc.gui.screen();
            if (gui==null && screen==null) return;
            if (!(gui instanceof AbstractContainerScreen<?> container)
                || !(container.getMenu() instanceof ChestMenu menu) || menu!=actor.containerMenu
                || !SalePlan.sellTitle(gui.getTitle().getString()) || !menu.getCarried().isEmpty()
                || (screen!=null && (screen!=gui || chest!=menu))) {
                stop("Sale stopped · unexpected menu or cursor");
                return;
            }
            if (screen==null) {
                screen=container;
                chest=menu;
                wait=5;
                return;
            }
            if (wait-->0) return;
            var contents=new java.util.ArrayList<net.minecraft.world.item.ItemStack>();
            for (Slot slot : menu.slots) {
                if (slot.container!=actor.getInventory() && slot.hasItem()) contents.add(slot.getItem());
            }
            if ((last!=null && last.hasItem()) || !SalePlan.chestMatches(lines,next,contents)) {
                stop("Unexpected sell chest contents · check manually");
                return;
            }
            if (next==0 && !SalePlan.unchanged(lines,actor.getInventory()::getItem,saved(LOCKED))) {
                stop("Inventory changed before sale");
                return;
            }
            if (next==lines.size()) {
                int quantity=SalePlan.quantity(lines);
                transfer=null;
                actor.closeContainer();
                MarketTools.record("Submitted "+quantity+" items · "+lines.size()+" stacks");
                if (auto && --remaining<=0) {
                    reset();
                    Notice.show("Auto Sell finished · last batch submitted");
                } else {
                    nextAuto=System.nanoTime()+(approvedRules==null ? pause.index() : approvedRules.delay())*1_000_000_000L;
                    Notice.show("Submitted "+quantity+" items"+(auto?" · "+remaining+" batches left":""));
                }
                return;
            }
            Line line=lines.get(next);
            Slot source=null;
            int free=0;
            for (Slot slot : menu.slots) {
                if (slot.container==actor.getInventory()) {
                    if (slot.getContainerSlot()==line.index()) source=slot;
                } else if (!slot.hasItem() && slot.mayPlace(line.stack())) free++;
            }
            if (free<lines.size()-next || source==null || !source.mayPickup(actor)
                || !line.matches(source.getItem()) || saved(LOCKED).contains(DonutModules.id(line.stack()))) {
                stop("Sale stopped · check space and selected stacks");
                return;
            }
            mc.gameMode.handleContainerInput(menu.containerId,source.index,0,ContainerInput.QUICK_MOVE,actor);
            last=source;
            next++;
            wait=next==lines.size() ? 6 : 2;
            expires=System.nanoTime()+4_000_000_000L;
        }
    }
}
