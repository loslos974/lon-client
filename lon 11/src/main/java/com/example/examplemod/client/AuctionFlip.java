package com.example.examplemod.client;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.Locale;
import java.util.regex.Pattern;
import static com.example.examplemod.client.module.ModuleManager.FLIP;

/** Only considers single-item listings in an open auction. No command comes from server text. */
final class AuctionFlip {
    private static final Pattern PRICE=Pattern.compile("(?i)^(?:price|buy now|cost)\\s*:?\\s*\\$?\\s*([0-9]{1,3}(?:,[0-9]{3})+|[0-9]{1,8})(?:\\.00)?(?: coins)?$");
    private record Deal(int index,int price,int gain,ItemStack listing) {}
    private Deal offer,armed;
    private Button button;
    private ChestMenu menu;
    private int age,expires;
    private Item pending;
    private int resale,wait,before;
    private boolean holding,listed;

    static int parse(String text) {
        var m=PRICE.matcher(text.strip());
        if(!m.matches())return -1;
        String digits=m.group(1).replace(",","");
        return digits.length()>8?-1:Integer.parseInt(digits);
    }

    private Item wanted() {
        return switch(FLIP.value("Item")) {
            case 1 -> Items.NETHERITE_INGOT;
            case 2 -> Items.ELYTRA;
            case 3 -> Items.TOTEM_OF_UNDYING;
            case 4 -> Items.END_CRYSTAL;
            default -> Items.DIAMOND;
        };
    }

    static boolean auction(String title) {
        String name=title.toLowerCase(Locale.ROOT).strip();
        return name.equals("ah") || name.startsWith("auction house") || name.startsWith("auctions");
    }

    void register() {
        ScreenEvents.AFTER_INIT.register((mc,screen,width,height)->{
            if (!FLIP.isEnabled() || !(screen instanceof AbstractContainerScreen<?> gui) ||
                    !(gui.getMenu() instanceof ChestMenu chest) || !auction(screen.getTitle().getString())) return;
            menu=chest; armed=offer=null;
            button=Button.builder(Component.literal("Scanning auction…"),b->select(mc))
                    .bounds(width/2-115,Math.max(2,height/2-104-chest.getRowCount()*9),230,18).build();
            button.active=false;
            Screens.getButtons(screen).add(button);
        });
    }

    private Deal best() {
        Deal best=null;
        int net=FLIP.value("Sell price")*(100-FLIP.value("Fee"))/100;
        for(int i=0;i<menu.getRowCount()*9;i++) {
            var stack=menu.getSlot(i).getItem();
            if(stack.getCount()!=1 || !stack.is(wanted()) || stack.isDamaged() || stack.has(DataComponents.CUSTOM_NAME))continue;
            var lore=stack.get(DataComponents.LORE);
            if(lore==null)continue;
            int price=-1;
            for(var line:lore.lines()) {
                int n=parse(line.getString());
                if(n<0)continue;
                if(price>=0){price=-1;break;}
                price=n;
            }
            if(price<=0 || price>FLIP.value("Buy ceiling") || price>=net || best!=null && price>=best.price)continue;
            best=new Deal(i,price,net-price,stack.copy());
        }
        return best;
    }

    private static boolean same(Deal a,Deal b) {
        return a!=null && b!=null && a.index==b.index && a.price==b.price && a.gain==b.gain &&
                ItemStack.isSameItemSameComponents(a.listing,b.listing);
    }

    private int count(Minecraft mc) {
        int total=0;
        for(int i=0;i<36;i++) {
            var stack=mc.player.getInventory().getItem(i);
            if(stack.is(pending)) total+=stack.getCount();
        }
        return total;
    }

    // Adapted from Corz AutoAuctionFlipper.hasInventoryRoomFor. Confirm again if the deal changes.
    private boolean hasInventoryRoomFor(Minecraft mc, Item item) {
        var inventory=mc.player.getInventory();
        for (int i=0;i<36;i++) {
            ItemStack stack=inventory.getItem(i);
            if(stack.isEmpty()) return true;
            if(stack.is(item) && stack.getCount()<stack.getMaxStackSize()
                    && ItemStack.isSameItemSameComponents(stack,item.getDefaultInstance()))return true;
        }
        return false;
    }

    private void select(Minecraft mc) {
        if(!FLIP.isEnabled() || mc.player==null || mc.gameMode==null || menu!=mc.player.containerMenu ||
                !menu.getCarried().isEmpty() || !hasInventoryRoomFor(mc,wanted()) || !same(offer,best())) {armed=null;return;}
        if (!same(armed,offer) || age>expires) {
            armed=offer;expires=age+80;
            button.setMessage(Component.literal("Confirm slot "+(offer.index+1)+" · $"+offer.price+" · est +"+offer.gain));
            return;
        }
        pending=wanted();resale=FLIP.value("Sell price");wait=400;holding=false;
        before=count(mc);
        mc.gameMode.handleInventoryMouseClick(menu.containerId,offer.index,0,ClickType.PICKUP,mc.player);
        armed=offer=null;button.active=false;
    }

    void tick(Minecraft mc) {
        age++;
        if(!FLIP.isEnabled() || mc.player==null || mc.gameMode==null) {reset();return;}
        var p=mc.player;
        if(menu!=null && (mc.screen==null || menu!=p.containerMenu)) {menu=null;button=null;armed=offer=null;}
        if(menu!=null && age%5==0) {
            if(!hasInventoryRoomFor(mc,wanted())) {
                button.active=false;
                armed=offer=null;
                button.setMessage(Component.literal("Make room in your inventory"));
                return;
            }
            offer=best();
            button.active=offer!=null && menu.getCarried().isEmpty();
            if(age>expires || !same(armed,offer)) {
                armed=null;
                button.setMessage(Component.literal(offer==null?"No matching deals":offer.listing.getHoverName().getString()
                        +" · $"+offer.price+" · est +"+offer.gain));
            }
        }
        if(pending==null)return;
        if(--wait<=0) {pending=null;return;}
        if(mc.screen!=null || count(mc)<=before)return;
        if(!holding) {
            holding=true;
            ExampleModClient.instance.notice("Hold purchased item · open inventory to list for $"+resale);
        }
    }

    void registerListing() {
        ScreenEvents.AFTER_INIT.register((mc,screen,width,height)->{
            if(!(screen instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen) || pending==null ||
                    !holding || !FLIP.isEnabled() || mc.player==null || count(mc)<=before || !mc.player.getMainHandItem().is(pending))return;
            var held=mc.player.getMainHandItem().copy();
            if(held.getCount()!=1 || held.isDamaged() || held.has(DataComponents.CUSTOM_NAME))return;
            int price=resale;
            listed=false;
            Screens.getButtons(screen).add(Button.builder(Component.literal("List "+held.getHoverName().getString()+" · $"+price),b->{
                if(!FLIP.isEnabled() || mc.player==null || pending==null || price!=resale || count(mc)<=before
                        || !ItemStack.matches(held,mc.player.getMainHandItem()) || !mc.player.containerMenu.getCarried().isEmpty())return;
                if(!listed){listed=true;b.setMessage(Component.literal("Confirm /ah sell "+price));return;}
                pending=null;
                mc.setScreen(null);
                mc.player.connection.sendCommand("ah sell "+price);
            }).bounds(width/2-96,Math.max(2,height/2-105),192,18).build());
        });
    }

    void reset() {menu=null;button=null;armed=offer=null;pending=null;holding=listed=false;}
}
