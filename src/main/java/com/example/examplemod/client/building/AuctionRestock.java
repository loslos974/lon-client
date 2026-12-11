package com.example.examplemod.client.building;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import com.example.examplemod.mixin.AuctionDialogAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.dialog.body.ItemBody;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/** One auction search and one purchase at a time, via DonutSMP's visible server menus. */
public final class AuctionRestock {
    private static final int TIMEOUT = 100, STABLE_TICKS = 4, MAX_REFRESHES = 3, MAX_PAGES = 2;
    private static final long RETRY_NANOS = 60_000_000_000L;
    private enum Stage { RESULTS, SELECTED, CONFIRMED }
    private record Offer(int slot, ItemStack stack, long price) {}
    private record Review(long price, Runnable accept) {}

    private final Map<Item, Long> retryAt = new HashMap<>();
    private LocalPlayer actor;
    private ClientLevel level;
    private Item item;
    private int wanted;
    private String search;
    private Stage stage;
    private Screen owned;
    private Offer offer;
    private long stableSince, screenSince, deadline, nextRefresh, commandAt;
    private long spent, reserved, maxListing, budget;
    private int before, refreshes, pages, refreshDelay;
    private int listingState;
    private boolean sawReview;

    public boolean active() { return this.item != null; }

    public boolean canTry(Item item) {
        return System.nanoTime() >= this.retryAt.getOrDefault(item, 0L);
    }

    public static boolean onDonut(Minecraft client) {
        var server = client.getCurrentServer();
        if (server == null) return false;
        String host = ServerAddress.parseString(server.ip).getHost().toLowerCase(Locale.ROOT);
        if (host.endsWith(".")) host = host.substring(0, host.length() - 1);
        return host.equals("donutsmp.net") || host.endsWith(".donutsmp.net");
    }

    public boolean ready(Minecraft client, int maxPrice, int maxSpend) {
        LocalPlayer player = client.player;
        return !this.active() && maxPrice > 0 && this.spent < maxSpend * 100L
            && player != null && client.level != null && client.gameMode != null
            && client.getConnection() != null && client.gui.screen() == null && player.onGround()
            && player.getDeltaMovement().horizontalDistanceSqr() < 0.04
            && player.containerMenu == player.inventoryMenu && player.containerMenu.getCarried().isEmpty();
    }

    public boolean start(Minecraft client, Item item, int quantity, int maxPrice, int maxSpend, int refreshDelay, long tick) {
        if (!this.ready(client, maxPrice, maxSpend) || !this.canTry(item) || !hasRoom(client.player, item)) return false;
        String path = BuiltInRegistries.ITEM.getKey(item).getPath();
        if (!path.matches("[a-z0-9_/]+")) return false;
        this.actor = client.player;
        this.level = client.level;
        this.item = item;
        this.search = searchName(item, path);
        this.wanted = Math.max(1, quantity);
        this.refreshDelay = refreshDelay;
        this.commandAt = tick;
        this.maxListing = maxPrice * 100L;
        this.budget = maxSpend * 100L;
        this.stage = Stage.RESULTS;
        this.before = count(this.actor, item);
        this.deadline = tick + TIMEOUT;
        this.nextRefresh = tick + refreshDelay;
        this.actor.connection.sendCommand("ah " + this.search);
        chat(client, "Looking for " + this.search + " on the auction house.");
        return true;
    }

    public void tick(Minecraft client, long tick) {
        if (!this.active()) return;
        if (client.player != this.actor || client.level != this.level || client.gameMode == null) {
            this.clear();
            return;
        }
        Screen screen = client.gui.screen();
        if (this.stage != Stage.RESULTS) {
            ChestMenu returned = chest(this.actor, screen);
            if (returned != null && market(screen, returned)) this.owned = screen;
        }
        if (this.stage != Stage.RESULTS && count(this.actor, this.item) >= this.before + this.offer.stack.getCount()) {
            this.finish(client, "Bought " + this.offer.stack.getCount() + "× " + this.search + " for "
                + AuctionText.money(this.reserved) + ".", false);
            return;
        }
        if (tick >= this.deadline) {
            String message = this.stage == Stage.RESULTS ? "No usable " + this.search + " listing found."
                : this.stage == Stage.SELECTED && this.sawReview
                    ? "Couldn't verify the " + this.search + " confirmation; it wasn't submitted."
                    : "Couldn't verify receipt of " + this.search + "; that amount still counts toward the AH budget.";
            this.finish(client, message, true);
            return;
        }
        if (this.stage == Stage.RESULTS) {
            this.scan(client, screen, tick);
        } else if (this.stage == Stage.SELECTED && screen != null && screen != this.owned) {
            this.review(client, screen, tick);
        } else if (this.stage == Stage.SELECTED && this.sawReview && screen == this.owned) {
            this.review(client, screen, tick);
        }
    }

    private void scan(Minecraft client, Screen screen, long tick) {
        if (screen == null) {
            if (this.owned != null) this.finish(client, null, true);
            return;
        }
        ChestMenu menu = chest(this.actor, screen);
        if (menu == null || !market(screen, menu)) {
            // The search command needs a moment before the results chest exists.
            if (tick - this.commandAt < 25) return;
            this.finish(client, "Stopped restocking: the auction results didn't open.", true);
            return;
        }
        if (screen != this.owned) {
            this.owned = screen;
            this.offer = null;
            this.screenSince = tick;
        }
        long limit = Math.min(this.maxListing, this.budget - this.spent);
        if (!menu.getCarried().isEmpty() || !hasRoom(this.actor, this.item) || limit <= 0) {
            this.finish(client, "Stopped restocking: no inventory space or auction budget remaining.", true);
            return;
        }
        Offer best = this.bestOffer(menu, limit);
        int state = menu.getStateId();
        if (!sameOffer(best, this.offer) || state != this.listingState) {
            this.offer = best;
            this.stableSince = tick;
            this.listingState = state;
        }
        if (this.offer != null && tick - this.stableSince >= STABLE_TICKS && tick - this.screenSince >= STABLE_TICKS) {
            this.stage = Stage.SELECTED;
            this.before = count(this.actor, this.item);
            this.deadline = tick + TIMEOUT;
            // Some DonutSMP accounts have instant buy enabled. Reserve before the listing click.
            this.charge(this.offer.price);
            click(client, menu, this.offer.slot);
            return;
        }
        if (this.offer != null || tick < this.nextRefresh || tick - this.screenSince < STABLE_TICKS) return;
        int next = this.pages < MAX_PAGES ? control(menu, "next page", false) : -1;
        if (next >= 0) {
            this.pages++;
            click(client, menu, next);
        } else {
            int refresh = control(menu, "refresh", true);
            if (refresh < 0 || this.refreshes >= MAX_REFRESHES) return;
            this.refreshes++;
            click(client, menu, refresh);
        }
        this.stableSince = this.screenSince = tick;
        this.nextRefresh = tick + this.refreshDelay;
        this.deadline = tick + TIMEOUT;
    }

    private Offer bestOffer(ChestMenu menu, long limit) {
        Offer best = null;
        double score = Double.POSITIVE_INFINITY;
        String username = AuctionText.normalize(this.actor.getName().getString());
        for (int slot = 0; slot < (menu.getRowCount() - 1) * 9; slot++) {
            ItemStack stack = menu.getSlot(slot).getItem();
            if (!stack.is(this.item) || stack.getCount() > stack.getMaxStackSize()) continue;
            List<String> lines = AuctionText.lore(stack);
            if (lines.stream().map(AuctionText::normalize).anyMatch(line -> line.equals("seller: " + username))) continue;
            long price = AuctionText.listingPrice(lines);
            if (price <= 0) price = AuctionText.price(lines);
            if (price <= 0 || price > limit) continue;
            double costForNeeded = (double) price / Math.min(stack.getCount(), this.wanted);
            if (best == null || costForNeeded < score || (costForNeeded == score && price < best.price)) {
                best = new Offer(slot, stack.copy(), price);
                score = costForNeeded;
            }
        }
        return best;
    }

    private void review(Minecraft client, Screen screen, long tick) {
        String title = AuctionText.normalize(screen.getTitle().getString());
        ChestMenu menu = chest(this.actor, screen);
        if (menu != null && market(screen, menu)) return;
        if (!AuctionText.confirmTitle(title) || !(menu != null || screen instanceof DialogScreen<?>)) {
            this.finish(client, "Stopped restocking: an unexpected screen opened.", true);
            return;
        }
        this.sawReview = true;
        this.owned = screen;
        Review review = menu != null ? this.chestReview(client, menu) : this.dialogReview((DialogScreen<?>) screen, title);
        if (review == null || review.price <= 0) return; // Wait for the server to reveal an unambiguous price.
        if (review.price > this.offer.price || review.price > this.maxListing
            || review.price > this.budget - this.spent + this.reserved || !hasRoom(this.actor, this.item)) {
            this.finish(client, "Stopped restocking: the confirmation no longer matches the auction limits.", true);
            return;
        }
        this.charge(review.price);
        this.stage = Stage.CONFIRMED;
        this.deadline = tick + TIMEOUT;
        review.accept.run();
    }

    private Review chestReview(Minecraft client, ChestMenu menu) {
        List<String> text = new ArrayList<>();
        int button = -1;
        int items = 0;
        for (int slot = 0; slot < menu.getRowCount() * 9; slot++) {
            ItemStack stack = menu.getSlot(slot).getItem();
            if (stack.isEmpty()) continue;
            List<String> lines = AuctionText.text(stack);
            long price = AuctionText.price(lines);
            if (stack.is(this.item)) {
                if (stack.getCount() != this.offer.stack.getCount()) return null;
                text.addAll(lines);
                items++;
            } else if ((stack.is(Items.STAINED_GLASS_PANE.lime()) || stack.is(Items.STAINED_GLASS.lime())
                || stack.is(Items.CONCRETE.lime()) || stack.is(Items.WOOL.lime()) || stack.is(Items.DYE.lime()))
                && AuctionText.affirmative(name(stack))) {
                if (button >= 0) return null;
                button = slot;
                text.addAll(lines);
            } else if (price > 0 && !name(stack).contains("cancel")) {
                return null;
            }
        }
        if (items != 1 || button < 0 || !menu.getCarried().isEmpty()) return null;
        int confirmSlot = button;
        return new Review(AuctionText.price(text), () -> click(client, menu, confirmSlot));
    }

    private Review dialogReview(DialogScreen<?> screen, String title) {
        var dialog = ((AuctionDialogAccessor) screen).tripleT$auctionDialog();
        if (!dialog.common().inputs().isEmpty()) return null;
        List<String> text = new ArrayList<>();
        text.add(title);
        int previews = 0;
        for (var body : dialog.common().body()) {
            if (body instanceof ItemBody itemBody) {
                ItemStack stack = itemBody.item().create();
                if (!stack.is(this.item) || stack.getCount() != this.offer.stack.getCount()) return null;
                previews++;
                text.addAll(AuctionText.text(stack));
                itemBody.description().ifPresent(message -> text.add(message.contents().getString()));
            } else if (body instanceof PlainMessage message) {
                text.add(message.contents().getString());
            }
        }
        if (previews > 1 || (previews == 0 && !textConfirmsItem(text))) return null;
        AbstractButton accept = null;
        for (var child : screen.children()) {
            if (!(child instanceof AbstractButton button) || !button.visible || !button.isActive()
                || !AuctionText.affirmative(AuctionText.normalize(button.getMessage().getString()))) continue;
            if (accept != null) return null;
            accept = button;
        }
        if (accept == null) return null;
        AbstractButton button = accept;
        text.add(button.getMessage().getString());
        return new Review(AuctionText.price(text), () -> button.onPress(new KeyEvent(GLFW.GLFW_KEY_ENTER, 0, 0)));
    }

    private boolean textConfirmsItem(List<String> text) {
        String name = Pattern.quote(AuctionText.normalize(this.offer.stack.getHoverName().getString()));
        Pattern quantity = Pattern.compile("\\b" + this.offer.stack.getCount() + "\\s*(?:x|×)?\\s*" + name + "\\b");
        return text.stream().map(AuctionText::normalize).anyMatch(line -> quantity.matcher(line).find());
    }

    private void charge(long amount) {
        this.spent += amount - this.reserved;
        this.reserved = amount;
    }

    private void finish(Minecraft client, String message, boolean retry) {
        if (retry) {
            boolean received = this.actor != null && this.item != null && count(this.actor, this.item) > this.before;
            this.retryAt.put(this.item, System.nanoTime() + (received ? RETRY_NANOS : 8_000_000_000L));
            if (!received) this.charge(0);
            else this.releaseUnsubmitted();
        }
        this.closeOwned(client);
        if (message != null) chat(client, message);
        this.clear();
    }

    public void cancel(Minecraft client) {
        this.releaseUnsubmitted();
        this.closeOwned(client);
        this.clear();
    }

    public void reset(Minecraft client) {
        this.cancel(client);
        this.spent = 0;
        this.retryAt.clear();
    }

    private void closeOwned(Minecraft client) {
        if (this.owned == null || client.gui.screen() != this.owned || client.player != this.actor) return;
        if (chest(this.actor, this.owned) != null) this.actor.closeContainer();
        else if (this.owned instanceof DialogScreen<?>) client.gui.setScreen(null);
    }

    private void releaseUnsubmitted() {
        if (this.stage == Stage.SELECTED && this.sawReview) this.charge(0);
    }

    private void clear() {
        this.item = null;
        this.actor = null;
        this.level = null;
        this.owned = null;
        this.offer = null;
        this.stage = null;
        this.reserved = 0;
        this.sawReview = false;
        this.refreshes = this.pages = 0;
    }

    private static boolean sameOffer(Offer a, Offer b) {
        return a == b || a != null && b != null && a.slot == b.slot && a.price == b.price
            && a.stack.getCount() == b.stack.getCount() && ItemStack.isSameItemSameComponents(a.stack, b.stack);
    }

    private static ChestMenu chest(LocalPlayer player, Screen screen) {
        return screen instanceof AbstractContainerScreen<?> container && container.getMenu() instanceof ChestMenu menu
            && player.containerMenu == menu ? menu : null;
    }

    private static boolean market(Screen screen, ChestMenu menu) {
        String title = AuctionText.normalize(screen.getTitle().getString());
        return !title.contains("order") && !title.contains("your auction") && !title.contains("sell")
            && !AuctionText.confirmTitle(title)
            && (title.contains("auction") || title.contains("search") || title.contains("browse")
                || title.contains("market") || title.equals("ah") || title.startsWith("ah ")
                || control(menu, "refresh", false) >= 0 || control(menu, "next page", false) >= 0);
    }

    private static int control(ChestMenu menu, String label, boolean sunflower) {
        for (int slot = (menu.getRowCount() - 1) * 9; slot < menu.getRowCount() * 9; slot++) {
            ItemStack stack = menu.getSlot(slot).getItem();
            if (stack.isEmpty()) continue;
            String name = name(stack);
            if (name.equals(label) || name.startsWith(label + " ") || (sunflower && slot == 49 && stack.is(Items.SUNFLOWER))) {
                return slot;
            }
        }
        return -1;
    }

    private static String name(ItemStack stack) { return AuctionText.normalize(stack.getHoverName().getString()); }

    private static void click(Minecraft client, ChestMenu menu, int slot) {
        if (client.player.containerMenu == menu) {
            client.gameMode.handleContainerInput(menu.containerId, slot, 0, ContainerInput.PICKUP, client.player);
        }
    }

    private static boolean hasRoom(LocalPlayer player, Item item) {
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.isEmpty() || stack.is(item) && stack.getCount() < stack.getMaxStackSize()) return true;
        }
        return false;
    }

    private static String searchName(Item item, String path) {
        String name = AuctionText.normalize(new ItemStack(item).getHoverName().getString());
        StringBuilder plain = new StringBuilder(name.length());
        for (int i = 0; i < name.length(); i++) {
            char character = name.charAt(i);
            plain.append(character == '_' || character >= 'a' && character <= 'z' || character >= '0' && character <= '9'
                ? character : ' ');
        }
        String cleaned = plain.toString().trim().replaceAll(" +", " ");
        return cleaned.isEmpty() ? path.replace('_', ' ') : cleaned;
    }

    private static int count(LocalPlayer player, Item item) {
        int count = 0;
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }

    private static void chat(Minecraft client, String text) {
        client.gui.hud.getChat().addClientSystemMessage(Component.literal("[Schematic Builder] " + text));
    }
}
