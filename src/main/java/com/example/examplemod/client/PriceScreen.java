package com.example.examplemod.client;

import com.example.examplemod.client.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.regex.Pattern;

/** Whole server dollars. Only the validated numeric result is used in an auction command. */
final class PriceScreen extends StudioScreen {
    private static final Pattern AMOUNT=Pattern.compile("([0-9]{1,13}(?:\\.[0-9]{1,6})?)([kmb]?)");
    private static ItemStack previous;
    private static long previousTotal;
    private final ItemStack held;
    private final int slot;
    private final boolean calculator;
    private StudioField price, cost, quantity;
    private StudioButton submit;
    private boolean perItem;
    private String initial;

    static void reset() {
        previous=null;
        previousTotal=0;
    }

    static void open(Minecraft mc,boolean repeat) {
        ItemStack item=mc.player.getMainHandItem();
        if (!DonutModules.onServer(mc)) return;
        if (item.isEmpty() || SellMacros.saved(SellMacros.LOCKED).contains(DonutModules.id(item))) {
            Notice.show("Hold an unlocked item");
            return;
        }
        if (repeat && (previous==null || !ItemStack.matches(item,previous))) {
            Notice.show("Match the last AH item and quantity first");
            return;
        }
        mc.gui.setScreen(new PriceScreen(mc.gui.screen(),false,repeat));
    }

    PriceScreen(Screen parent,boolean calculator,boolean repeat) {
        super(Component.literal(calculator ? "Profit calculator" : "Auction listing"),parent);
        this.calculator=calculator;
        var player=Minecraft.getInstance().player;
        slot=player.getInventory().getSelectedSlot();
        held=player.getMainHandItem().copy();
        perItem=calculator;
        initial=repeat ? Long.toString(previousTotal) : "";
        if (!calculator && !repeat) {
            String saved=Module.getSavedSetting(priceKey());
            if (saved!=null && saved.matches("[0-9]{1,13}")) initial=saved;
        }
    }

    private String priceKey() { return "donut_ah_"+DonutModules.id(held)+"_"+held.getCount(); }

    static long amount(String value,int multiplier) {
        if (multiplier<1 || multiplier>1_000_000 || value==null) return -1;
        var match=AMOUNT.matcher(value.strip().toLowerCase(Locale.ROOT));
        if (!match.matches()) return -1;
        int scale=switch(match.group(2)) { case "k" -> 3; case "m" -> 6; case "b" -> 9; default -> 0; };
        try {
            long total=new BigDecimal(match.group(1)).movePointRight(scale)
                .multiply(BigDecimal.valueOf(multiplier)).longValueExact();
            return total>=0 && total<=9_999_999_999_999L ? total : -1;
        } catch (ArithmeticException invalid) {
            return -1;
        }
    }

    private int units() {
        if (!calculator) return held.getCount();
        String value=quantity.getValue();
        return value.matches("[0-9]{1,6}") ? Integer.parseInt(value) : 0;
    }

    private long total() {
        return units()<1 ? -1 : amount(price.getValue(),perItem ? units() : 1);
    }

    @Override protected void init() {
        layoutWindow(360,222);
        buildHeader(calculator ? "PROFIT CALCULATOR" : "AH SELL",null,0,null);
        int half=(bodyW-6)/2;
        price=field(price,bodyX,bodyY+25,half,"Sale price",initial);
        addRenderableWidget(StudioButton.themed(bodyX+half+6,bodyY+25,half,20,modeName(),false,b -> {
            perItem=!perItem;
            ((StudioButton)b).setLabel(modeName());
            price.setValue("");
        }));
        if (calculator) {
            cost=field(cost,bodyX,bodyY+63,half,"Unit cost","0");
            quantity=field(quantity,bodyX+half+6,bodyY+63,half,"Quantity",Integer.toString(Math.max(1,held.getCount())));
        } else {
            submit=addRenderableWidget(StudioButton.themed(bodyX,bodyY+bodyH-20,bodyW,20,"LIST ON AH",true,b -> list()));
            submit.active=false;
        }
        say("Use whole totals, e.g. 2500, 2.5k or 1m.");
        setInitialFocus(price);
    }

    private String modeName() { return perItem ? "PRICE PER ITEM" : "TOTAL PRICE"; }

    private StudioField field(StudioField old,int x,int y,int width,String hint,String value) {
        StudioField field=addRenderableWidget(new StudioField(font,x,y,width,hint));
        field.setMaxLength(21);
        field.setValue(old==null ? value : old.getValue());
        field.setHint(Component.literal(hint));
        return field;
    }

    private void list() {
        long total=total();
        if (total<=0 || !DonutModules.ready(minecraft) || !DonutModules.onServer(minecraft)) return;
        var p=minecraft.player;
        if (slot!=p.getInventory().getSelectedSlot() || !ItemStack.matches(held,p.getMainHandItem())
            || SellMacros.saved(SellMacros.LOCKED).contains(DonutModules.id(held))) {
            warn("Item changed or locked. Reopen the listing.");
            return;
        }
        if (DonutModules.command(minecraft,"ah sell "+total)) {
            previous=held.copy();
            previousTotal=total;
            Module.saveSetting(priceKey(),Long.toString(total));
            MarketTools.record("Listing requested · "+held.getCount()+"× "+DonutModules.id(held)+" · $"+total);
        } else warn("Wait for the previous command and retry.");
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float partial) {
        beginFrame(g);
        if (!held.isEmpty()) g.item(held,bodyX,bodyY);
        StudioUi.label(g,font,held.isEmpty() ? "Enter a sale price and quantity" :
            held.getCount()+"× "+held.getHoverName().getString(),bodyX+20,bodyY+4,bodyW-20,StudioUi.TEXT);
        long total=total();
        if (calculator) {
            int half=(bodyW-6)/2;
            StudioUi.label(g,font,"Cost per item",bodyX,bodyY+51,half,StudioUi.MUTED);
            StudioUi.label(g,font,"Quantity",bodyX+half+6,bodyY+51,half,StudioUi.MUTED);
            long paid=amount(cost.getValue(),units());
            boolean valid=total>0 && paid>=0;
            StudioUi.label(g,font,valid ? "Revenue $"+total+" · Cost $"+paid : "Enter valid amounts",
                bodyX,bodyY+91,bodyW,StudioUi.TEXT);
            if (valid) StudioUi.label(g,font,"Profit before fees  "+(total>=paid ? "+$" : "−$")+Math.abs(total-paid),
                bodyX,bodyY+106,bodyW,total>=paid ? StudioUi.OK : StudioUi.WARN);
        } else {
            submit.active=total>0;
            String each=total>0 ? BigDecimal.valueOf(total).divide(BigDecimal.valueOf(units()),2,RoundingMode.HALF_UP)
                .stripTrailingZeros().toPlainString() : "";
            StudioUi.label(g,font,total>0 ? "Total $"+total+"  ·  $"+each+" each" : "Enter a price for this listing",
                bodyX,bodyY+54,bodyW,StudioUi.TEXT);
            StudioUi.label(g,font,total>0 ? "/ah sell "+total : "Whole server dollars only",bodyX,bodyY+70,bodyW,StudioUi.ACCENT);
            StudioUi.label(g,font,"Listing may be immediate. Check the stack above.",
                bodyX,bodyY+86,bodyW,StudioUi.WARN);
        }
        super.extractRenderState(g,mx,my,partial);
        endFrame(g);
    }
}
