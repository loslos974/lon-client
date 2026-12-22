package com.example.examplemod.client;

import com.example.examplemod.client.DonutModules.Action;
import com.example.examplemod.client.DonutModules.Switch;
import com.example.examplemod.client.building.AuctionRestock;
import com.example.examplemod.client.building.AuctionText;
import com.example.examplemod.client.module.Module;
import com.example.examplemod.client.module.VisualOptions.Option;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static com.example.examplemod.client.module.Module.Category.MISC;

final class MarketTools {
    private MarketTools() {}
    static final String PINS = "donut_market_pins";
    private static final Option HOME = Option.slider("donut_home_index", "Home number (0 opens list)", 0, 10, 1, 0);
    private static final Option WHO = Option.choice("donut_stats_player", "Player", 0, "Self", "Crosshair");
    private static final Option GOAL = Option.slider("donut_stock_goal", "Target items", 1, 2304, 1, 64);
    private static final Option STACKS = Option.slider("donut_remind_stacks", "Full stacks", 1, 27, 1, 9);
    private static final Switch UNIT = new Switch(MISC, "AH UNIT PRICE", "Show the cost per item in auction tooltips.");
    private static final Switch REMINDER = new Switch(MISC, "SELL REMINDER", "Alert for full stacks in your saved basket.", STACKS);
    private static final Watch STOCK = new Watch(false);
    private static final Watch HARVEST = new Watch(true);
    private static final ArrayDeque<String> ledger = new ArrayDeque<>();
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
    private static final Pattern RECEIPT = Pattern.compile(
        "^(?:\\[(?:shop|sell|ah|auction house)\\]\\s*)?(?:you (?:have )?(?:successfully )?sold\\b|your .{1,80} (?:was |has been )?sold\\b).{0,180}\\$[0-9].*");
    private static boolean reminded;

    static void register(List<Module> list) {
        list.add(new Action(MISC, "SALE LEDGER", "VIEW LOG", "View submissions and sale messages this session.",
            mc -> MarketScreen.report(mc, "SALE LEDGER", List.copyOf(ledger), "No sales recorded this session.")));
        list.add(new Action(MISC, "PROFIT CALC", "CALCULATE", "Compare purchase cost and sale price.",
            mc -> mc.gui.setScreen(new PriceScreen(mc.gui.screen(), true, false))));
        list.add(new Action(MISC, "AH REPEAT", "REVIEW PRICE", "Review the last matching auction price.", mc -> PriceScreen.open(mc, true)));
        list.add(new Action(MISC, "SALE LOCK", "EDIT LOCKS", "Protect item types from Lon sell actions.",
            mc -> MarketScreen.manage(mc, true)));
        list.add(UNIT);
        list.add(new Action(MISC, "MARKET PINS", "OPEN PINS", "Pin a held type for price and order searches.",
            mc -> MarketScreen.manage(mc, false)));
        list.add(new Action(MISC, "SHULKER REPORT", "COUNT STOCK", "Total visible items inside carried boxes.", MarketTools::contents));
        list.add(STOCK);
        list.add(HARVEST);
        list.add(REMINDER);
        list.add(new Action(MISC, "BALANCE", "CHECK BAL", "Request your Donut balance.", mc -> DonutModules.command(mc, "bal")));
        list.add(new Action(MISC, "QUICK BUY", "OPEN SHOP", "Open the Donut shop.", mc -> DonutModules.command(mc, "shop")));
        list.add(new Action(MISC, "HOME KEY", "OPEN HOME", "Open homes or visit a numbered home.",
            mc -> DonutModules.command(mc, HOME.index() == 0 ? "homes" : "home " + HOME.index()), HOME));
        list.add(new Action(MISC, "PORTAL MATH", "CONVERT", "Convert between Nether and Overworld.", MarketTools::portal));
        list.add(new Action(MISC, "PLAYER STATS", "VIEW STATS", "Show your stats or the targeted player's.", MarketTools::stats, WHO));
    }

    static void record(String text) {
        ledger.addFirst(CLOCK.format(LocalTime.now()) + "   " + text);
        if (ledger.size() > 100) ledger.removeLast();
    }

    static void receipt(Minecraft mc, String text) {
        if (mc.player == null || text.length() > 320 || !text.contains("$") || !AuctionRestock.onDonut(mc)) return;
        String clean = ChatFormatting.stripFormatting(text);
        if (clean != null && RECEIPT.matcher(AuctionText.normalize(clean)).matches()) {
            record("Server · " + clean.strip().replace('\n', ' '));
        }
    }

    static void unitPrice(Minecraft mc, ItemStack stack, List<Component> lines) {
        if (!UNIT.isEnabled() || mc.player == null || stack.getCount() < 2 || !AuctionRestock.onDonut(mc)
            || !(mc.gui.screen() instanceof AbstractContainerScreen<?> screen)) return;
        String name = AuctionText.normalize(screen.getTitle().getString());
        if (!name.contains("auction") && !name.equals("ah") && !name.startsWith("ah ")) return;
        long total = AuctionText.listingPrice(AuctionText.lore(stack));
        if (total <= 0) return;
        String each = BigDecimal.valueOf(total, 2).divide(BigDecimal.valueOf(stack.getCount()), 2, RoundingMode.HALF_UP).toPlainString();
        lines.add(Component.literal("Lon · $" + each + " each").withStyle(ChatFormatting.AQUA));
    }

    private static void stats(Minecraft mc) {
        if (WHO.index() == 0) {
            DonutModules.command(mc, "stats");
        } else if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Player target
            && target.getGameProfile().name().matches("[A-Za-z0-9_]{1,16}")) {
            DonutModules.command(mc, "stats " + target.getGameProfile().name());
        } else {
            DonutModules.returnToGame(mc);
            Notice.show("Aim at a player first");
        }
    }

    private static void portal(Minecraft mc) {
        var dimension = mc.level.dimension();
        var pos = mc.player.blockPosition();
        String line;
        if (dimension.equals(Level.OVERWORLD)) {
            line = "Nether · X " + Math.floorDiv(pos.getX(), 8) + "  Z " + Math.floorDiv(pos.getZ(), 8);
        } else if (dimension.equals(Level.NETHER)) {
            line = "Overworld · X " + 8L * pos.getX() + "  Z " + 8L * pos.getZ();
        } else line = "Visit the Overworld or Nether to convert coordinates.";
        DonutModules.returnToGame(mc);
        mc.gui.hud.getChat().addClientSystemMessage(Component.literal("[Lon] " + line));
    }

    private static void contents(Minecraft mc) {
        Map<String, Integer> counts = new HashMap<>();
        int boxes = 0;
        for (int i = 0; i <= 36; i++) {
            ItemStack stack = i == 36 ? mc.player.getOffhandItem() : mc.player.getInventory().getItem(i);
            var contents = stack.get(DataComponents.CONTAINER);
            if (contents == null || !DonutModules.id(stack).endsWith("shulker_box")) continue;
            boxes++;
            contents.nonEmptyItemCopyStream().forEach(inside ->
                counts.merge(DonutModules.id(inside), inside.getCount(), Integer::sum));
        }
        List<String> rows = new ArrayList<>();
        counts.entrySet().stream().sorted(Map.Entry.<String,Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
            .forEach(e -> rows.add(e.getValue() + "   " + e.getKey().replace('_', ' ')));
        MarketScreen.report(mc, "SHULKER REPORT · " + boxes + " BOXES", rows, "No visible contents in carried shulker boxes.");
    }

    private static final class Watch extends Switch {
        final boolean harvest;
        Item type;
        String name;
        int previous, gained;
        long started;

        Watch(boolean harvest) {
            super(MISC, harvest ? "HARVEST METER" : "STOCK GOAL",
                harvest ? "Measure gains of the held type. Toggle off for totals." : "Hold an item and track its inventory count.",
                harvest ? new Option[0] : new Option[]{GOAL});
            this.harvest = harvest;
        }

        @Override public void toggle() {
            var mc = Minecraft.getInstance();
            DonutModules.returnToGame(mc);
            if (isEnabled()) {
                setEnabled(false);
                if (type != null) Notice.show(harvest ? summary() : "Stock goal stopped");
                type = null;
                return;
            }
            if (!DonutModules.ready(mc) || mc.player.getMainHandItem().isEmpty()) {
                Notice.show("Hold the item you want to track");
                return;
            }
            type = mc.player.getMainHandItem().getItem();
            name = mc.player.getMainHandItem().getHoverName().getString();
            started = System.nanoTime();
            previous = DonutModules.count(mc.player, type);
            gained = 0;
            setEnabled(true);
            Notice.show(harvest ? "Counting gains · " + name : name + " · " + previous + " / " + GOAL.index());
        }

        private String summary() {
            long seconds = Math.max(1, (System.nanoTime() - started) / 1_000_000_000L);
            return name + " +" + gained + " · " + (gained * 60L / seconds) + "/min";
        }

        void sample(Minecraft mc) {
            if (!isEnabled()) return;
            if (type == null) {
                setEnabled(false);
                return;
            }
            if (mc.gui.screen() != null || mc.player.containerMenu != mc.player.inventoryMenu) {
                previous = DonutModules.count(mc.player, type);
                return;
            }
            int count = DonutModules.count(mc.player, type);
            if (harvest) {
                gained += Math.max(0, count - previous);
                if (mc.player.tickCount % 600 == 0) Notice.show(summary(), false);
            } else if (count >= GOAL.index()) {
                Notice.show("Goal reached · " + count + " " + name);
                setEnabled(false);
                type = null;
            }
            previous = count;
        }

        void clear() {
            setEnabled(false);
            type = null;
        }
    }

    static void tick(Minecraft mc) {
        if (mc.player.tickCount % 10 != 0 || !mc.player.isAlive()) return;
        STOCK.sample(mc);
        HARVEST.sample(mc);
        if (!REMINDER.isEnabled()) {
            reminded = false;
            return;
        }
        if (mc.player.tickCount % 40 != 0 || mc.gui.screen() != null || !AuctionRestock.onDonut(mc)) return;
        var types = SellMacros.saved(SellMacros.BASKET);
        boolean ready = !types.isEmpty() && SalePlan.select(SalePlan.Mode.AUTO, mc.player.getInventory()::getItem,
            0, 0, types, SellMacros.saved(SellMacros.LOCKED), 0, STACKS.index()).size() >= STACKS.index();
        if (ready && !reminded) Notice.show("Basket ready · " + STACKS.index() + "+ full stacks");
        reminded = ready;
    }

    static void reset() {
        PriceScreen.reset();
        ledger.clear();
        STOCK.clear();
        HARVEST.clear();
        reminded = false;
    }
}
