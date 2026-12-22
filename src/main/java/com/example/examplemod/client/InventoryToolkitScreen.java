package com.example.examplemod.client;

import com.example.examplemod.client.module.ModuleManager;
import com.example.examplemod.client.module.StorageMemoryModule;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Restock kits, chest search, villager notebook, and loadout compare. */
public final class InventoryToolkitScreen extends StudioScreen {
    public enum Tab { RESTOCK, CHEST_SEARCH, VILLAGERS, LOADOUT }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String[] TAB_NAMES = {"RESTOCK", "CHEST SEARCH", "VILLAGERS", "LOADOUT"};
    private static Store STORE = Store.load();

    private Tab tab;
    private StudioField searchBox;
    private StudioField nameBox;
    private StudioButton primary;
    private StudioButton secondary;
    private final StudioList list = new StudioList();
    private int selected;
    private String searchQuery = "";
    private List<StorageMemoryModule.SearchHit> chestHits = List.of();
    private List<Integer> villagerIndex = new ArrayList<>();

    public InventoryToolkitScreen(Screen parent, Tab tab) {
        super(Component.literal("Inventory Tools"), parent);
        this.tab = tab == null ? Tab.RESTOCK : tab;
    }

    public static void tick(Minecraft client) {
        if (client == null || client.player == null) {
            return;
        }
        if (client.gui.screen() instanceof MerchantScreen && client.player.containerMenu instanceof MerchantMenu menu) {
            captureMerchant(client, menu);
        }
    }

    private static void captureMerchant(Minecraft client, MerchantMenu menu) {
        MerchantOffers offers = menu.getOffers();
        if (offers == null || offers.isEmpty()) {
            return;
        }
        String key = "merchant@" + client.player.getBlockX() + "," + client.player.getBlockY() + "," + client.player.getBlockZ();
        for (VillagerEntry existing : STORE.villagers) {
            if (key.equals(existing.key)) {
                existing.trades = encodeOffers(offers);
                existing.lastSeen = System.currentTimeMillis();
                Store.save(STORE);
                return;
            }
        }
        VillagerEntry entry = new VillagerEntry();
        entry.key = key;
        entry.name = "Villager " + (STORE.villagers.size() + 1);
        entry.x = client.player.getBlockX();
        entry.y = client.player.getBlockY();
        entry.z = client.player.getBlockZ();
        entry.trades = encodeOffers(offers);
        entry.lastSeen = System.currentTimeMillis();
        STORE.villagers.add(entry);
        Store.save(STORE);
    }

    private static List<String> encodeOffers(MerchantOffers offers) {
        List<String> lines = new ArrayList<>();
        for (MerchantOffer offer : offers) {
            ItemStack costA = offerStack(offer, "getBaseCostA", "getCostA", "getItemCostA");
            ItemStack costB = offerStack(offer, "getCostB", "getItemCostB");
            ItemStack result = offerStack(offer, "getResult", "getSellItem", "result");
            lines.add(stackLabel(costA) + " + " + stackLabel(costB) + " -> " + stackLabel(result));
        }
        return lines;
    }

    private static ItemStack offerStack(MerchantOffer offer, String... methods) {
        for (String name : methods) {
            try {
                var method = offer.getClass().getMethod(name);
                Object value = method.invoke(offer);
                if (value instanceof ItemStack stack) {
                    return stack;
                }
            } catch (ReflectiveOperationException ignored) {
            }
        }
        return ItemStack.EMPTY;
    }

    private static String stackLabel(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return "-";
        }
        return stack.getHoverName().getString() + " x" + stack.getCount();
    }

    @Override
    protected void init() {
        this.layoutWindow(720, 420);
        this.buildHeader("INVENTORY TOOLS", TAB_NAMES, this.tab.ordinal(), this::switchTab);
        int toolY = this.bodyY;
        this.nameBox = this.addRenderableWidget(new StudioField(this.font, this.bodyX, toolY, 180, "Name"));
        this.nameBox.setMaxLength(32);
        this.searchBox = this.addRenderableWidget(new StudioField(this.font, this.bodyX, toolY, 220, "Search"));
        this.searchBox.setMaxLength(64);
        this.searchBox.setHint(Component.literal("search\u2026"));
        this.searchBox.setResponder(value -> {
            this.searchQuery = value == null ? "" : value;
            this.list.reset();
            this.refreshFilters();
        });
        this.primary = this.addRenderableWidget(StudioButton.themed(this.bodyX + 188, toolY, 120, StudioUi.CONTROL_H,
            "SAVE", false, button -> this.primaryAction()));
        this.secondary = this.addRenderableWidget(StudioButton.themed(this.bodyX + 316, toolY, 88, StudioUi.CONTROL_H,
            "DELETE", false, button -> this.deleteSelected()).setTone(StudioUi.DANGER));
        this.applyTabChrome();
        this.refreshNameField();
        this.refreshFilters();
        this.layoutList();
    }

    private void switchTab(int index) {
        this.tab = Tab.values()[Math.max(0, Math.min(Tab.values().length - 1, index))];
        this.selected = 0;
        this.list.reset();
        this.applyTabChrome();
        this.refreshNameField();
        this.refreshFilters();
        this.layoutList();
    }

    private void applyTabChrome() {
        boolean search = this.tab == Tab.CHEST_SEARCH || this.tab == Tab.VILLAGERS;
        boolean named = this.tab != Tab.CHEST_SEARCH;
        this.searchBox.visible = search;
        this.searchBox.setVisible(search);
        this.nameBox.visible = named && this.tab != Tab.CHEST_SEARCH;
        this.nameBox.setVisible(named && this.tab != Tab.CHEST_SEARCH);
        this.primary.visible = this.tab != Tab.CHEST_SEARCH;
        this.secondary.visible = this.tab != Tab.CHEST_SEARCH;
        String primary = switch (this.tab) {
            case RESTOCK -> "SAVE HOTBAR";
            case VILLAGERS -> "RENAME";
            case LOADOUT -> "SNAPSHOT GEAR";
            default -> "SAVE";
        };
        this.primary.setLabel(primary);
        this.primary.setSize(this.tab == Tab.LOADOUT ? 130 : 120, StudioUi.CONTROL_H);
        int toolY = this.bodyY;
        this.nameBox.place(this.bodyX, toolY, 180);
        this.searchBox.place(this.bodyX, toolY, 220);
        int actionX = this.bodyX + (search ? 228 : 188);
        this.primary.setX(actionX);
        this.primary.setY(toolY);
        this.secondary.setX(actionX + this.primary.getWidth() + StudioUi.GAP);
        this.secondary.setY(toolY);
    }

    private void layoutList() {
        int listTop = this.bodyY + StudioUi.CONTROL_H + StudioUi.PAD;
        this.list.bounds(this.bodyX, listTop, Math.min(300, this.bodyW / 2),
            Math.max(40, this.bodyH - StudioUi.CONTROL_H - StudioUi.PAD));
        int row = switch (this.tab) {
            case RESTOCK -> 44;
            case LOADOUT -> 36;
            case CHEST_SEARCH -> 16;
            default -> StudioUi.CONTROL_H;
        };
        this.list.rows(this.rowCount(), row, StudioUi.GAP);
    }

    private int rowCount() {
        return switch (this.tab) {
            case RESTOCK -> STORE.kits.size();
            case LOADOUT -> STORE.loadouts.size();
            case CHEST_SEARCH -> this.chestHits.size();
            case VILLAGERS -> this.villagerIndex.size();
        };
    }

    private void refreshFilters() {
        if (this.tab == Tab.CHEST_SEARCH) {
            this.chestHits = ModuleManager.STORAGE_MEMORY.search(this.searchQuery);
        } else if (this.tab == Tab.VILLAGERS) {
            this.villagerIndex.clear();
            String query = this.searchQuery.toLowerCase(Locale.ROOT);
            for (int index = 0; index < STORE.villagers.size(); index++) {
                if (query.isBlank() || STORE.villagers.get(index).matches(query)) {
                    this.villagerIndex.add(index);
                }
            }
        }
        this.list.count(this.rowCount());
    }

    private void refreshNameField() {
        if (this.tab == Tab.RESTOCK && this.selected >= 0 && this.selected < STORE.kits.size()) {
            this.nameBox.setValue(STORE.kits.get(this.selected).name);
        } else if (this.tab == Tab.LOADOUT && this.selected >= 0 && this.selected < STORE.loadouts.size()) {
            this.nameBox.setValue(STORE.loadouts.get(this.selected).name);
        } else if (this.tab == Tab.VILLAGERS && this.selected >= 0 && this.selected < STORE.villagers.size()) {
            this.nameBox.setValue(STORE.villagers.get(this.selected).name);
        } else if (this.nameBox != null) {
            this.nameBox.setValue("");
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        this.beginFrame(graphics);
        this.layoutList();
        this.list.tick(this.dt, mouseX, mouseY);
        this.list.begin(graphics);
        int first = this.list.first();
        int last = this.list.last();
        for (int index = first; index <= last; index++) {
            this.drawRow(graphics, index, this.list.rowY(index), this.list.hover(index, this.dt));
        }
        this.list.end(graphics);
        this.list.scrollbar(graphics);
        this.drawDetail(graphics);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        this.endFrame(graphics);
    }

    private void drawRow(GuiGraphicsExtractor graphics, int index, int y, float hover) {
        int width = this.list.rowWidth();
        int height = this.list.rowHeight();
        boolean selected = this.isSelected(index);
        StudioUi.row(graphics, this.list.x(), y, width, height, selected, hover);
        int ink = selected ? StudioUi.titleInk() : StudioUi.bodyInk();
        int muted = StudioUi.muted();
        switch (this.tab) {
            case RESTOCK -> {
                Kit kit = STORE.kits.get(index);
                StudioUi.label(graphics, this.font, kit.name, this.list.x() + StudioUi.PAD, y + 6, width - 16, ink);
                StudioUi.label(graphics, this.font, missingSummary(kit), this.list.x() + StudioUi.PAD, y + 22, width - 16, muted);
            }
            case LOADOUT -> {
                Loadout loadout = STORE.loadouts.get(index);
                StudioUi.label(graphics, this.font, loadout.name, this.list.x() + StudioUi.PAD, y + 6, width - 16, ink);
                StudioUi.label(graphics, this.font, loadout.summary(), this.list.x() + StudioUi.PAD, y + 20, width - 16, muted);
            }
            case CHEST_SEARCH -> {
                StorageMemoryModule.SearchHit hit = this.chestHits.get(index);
                String line = hit.itemName() + " x" + hit.count() + "  \u00b7  " + hit.containerTitle() + "  \u00b7  " + ageLabel(hit.lastSeenMs());
                StudioUi.label(graphics, this.font, line, this.list.x() + StudioUi.PAD, y + 4, width - 16, ink);
            }
            case VILLAGERS -> {
                VillagerEntry entry = STORE.villagers.get(this.villagerIndex.get(index));
                StudioUi.label(graphics, this.font, entry.name + "  @ " + entry.x + " " + entry.y + " " + entry.z,
                    this.list.x() + StudioUi.PAD, y + 6, width - 16, ink);
            }
        }
    }

    private boolean isSelected(int index) {
        return switch (this.tab) {
            case RESTOCK, LOADOUT -> index == this.selected;
            case VILLAGERS -> index < this.villagerIndex.size() && this.villagerIndex.get(index) == this.selected;
            case CHEST_SEARCH -> false;
        };
    }

    private void drawDetail(GuiGraphicsExtractor graphics) {
        int detailX = this.list.x() + this.list.width() + StudioUi.PAD;
        int detailW = this.winX + this.winW - StudioUi.PAD - detailX;
        if (detailW < 80) {
            return;
        }
        int row = this.list.y();
        switch (this.tab) {
            case RESTOCK -> {
                if (this.selected < 0 || this.selected >= STORE.kits.size()) {
                    StudioUi.label(graphics, this.font, "Save your current hotbar as a kit checklist.",
                        detailX, row, detailW, StudioUi.muted());
                    return;
                }
                StudioUi.section(graphics, this.font, "MISSING", detailX, row, detailW);
                row += 14;
                for (String line : missingLines(STORE.kits.get(this.selected))) {
                    StudioUi.label(graphics, this.font, line, detailX, row, detailW, StudioUi.danger());
                    row += 12;
                    if (row > this.winY + this.winH - 36) {
                        break;
                    }
                }
            }
            case VILLAGERS -> {
                if (this.selected < 0 || this.selected >= STORE.villagers.size()) {
                    StudioUi.label(graphics, this.font, "Open a villager trading screen to bookmark it automatically.",
                        detailX, row, detailW, StudioUi.muted());
                    return;
                }
                StudioUi.section(graphics, this.font, "TRADES", detailX, row, detailW);
                row += 14;
                for (String trade : STORE.villagers.get(this.selected).trades) {
                    StudioUi.label(graphics, this.font, trade, detailX, row, detailW, StudioUi.bodyInk());
                    row += 12;
                    if (row > this.winY + this.winH - 36) {
                        break;
                    }
                }
            }
            case LOADOUT -> {
                if (this.selected < 0 || this.selected >= STORE.loadouts.size()) {
                    return;
                }
                Loadout loadout = STORE.loadouts.get(this.selected);
                StudioUi.section(graphics, this.font, "DETAILS", detailX, row, detailW);
                row += 14;
                for (String line : loadout.details) {
                    StudioUi.label(graphics, this.font, line, detailX, row, detailW, StudioUi.bodyInk());
                    row += 12;
                    if (row > this.winY + this.winH - 48) {
                        break;
                    }
                }
                if (STORE.loadouts.size() >= 2) {
                    Loadout other = STORE.loadouts.get(this.selected == 0 ? 1 : 0);
                    StudioUi.label(graphics, this.font, "VS " + other.name, detailX, Math.min(row + 8, this.winY + this.winH - 40),
                        detailW, StudioUi.muted());
                }
            }
            case CHEST_SEARCH -> {
                if (this.chestHits.isEmpty()) {
                    StudioUi.label(graphics, this.font, "No matches. Enable Storage Memory learning and open chests first.",
                        detailX, row, detailW, StudioUi.muted());
                }
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            int hit = this.list.rowAt(event.x(), event.y());
            if (hit >= 0) {
                this.selectRow(hit);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void selectRow(int index) {
        switch (this.tab) {
            case RESTOCK, LOADOUT -> this.selected = index;
            case VILLAGERS -> {
                if (index < this.villagerIndex.size()) {
                    this.selected = this.villagerIndex.get(index);
                }
            }
            default -> {
            }
        }
        this.refreshNameField();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.list.contains(mouseX, mouseY) && this.list.wheel(scrollY)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void primaryAction() {
        switch (this.tab) {
            case RESTOCK -> this.saveHotbarKit();
            case VILLAGERS -> {
                if (this.selected >= 0 && this.selected < STORE.villagers.size()) {
                    STORE.villagers.get(this.selected).name = blankTo(this.nameBox.getValue(), "Villager");
                    Store.save(STORE);
                    this.good("Renamed villager note");
                }
            }
            case LOADOUT -> this.snapshotLoadout();
            default -> {
            }
        }
        this.refreshFilters();
        this.layoutList();
    }

    private void deleteSelected() {
        switch (this.tab) {
            case RESTOCK -> {
                if (this.selected >= 0 && this.selected < STORE.kits.size()) {
                    STORE.kits.remove(this.selected);
                    this.selected = Math.min(this.selected, STORE.kits.size() - 1);
                    Store.save(STORE);
                    this.refreshNameField();
                    this.say("Kit deleted");
                }
            }
            case VILLAGERS -> {
                if (this.selected >= 0 && this.selected < STORE.villagers.size()) {
                    STORE.villagers.remove(this.selected);
                    this.selected = Math.min(this.selected, STORE.villagers.size() - 1);
                    Store.save(STORE);
                    this.refreshNameField();
                    this.say("Deleted villager note");
                }
            }
            case LOADOUT -> {
                if (this.selected >= 0 && this.selected < STORE.loadouts.size()) {
                    STORE.loadouts.remove(this.selected);
                    this.selected = Math.min(this.selected, STORE.loadouts.size() - 1);
                    Store.save(STORE);
                    this.refreshNameField();
                    this.say("Loadout deleted");
                }
            }
            default -> {
            }
        }
        this.refreshFilters();
        this.layoutList();
    }

    private void saveHotbarKit() {
        Minecraft client = this.minecraft;
        if (client == null || client.player == null) {
            this.warn("Join a world first");
            return;
        }
        Kit kit = new Kit();
        kit.name = blankTo(this.nameBox.getValue(), "Kit " + (STORE.kits.size() + 1));
        Inventory inventory = client.player.getInventory();
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty()) {
                KitItem item = new KitItem();
                item.id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                item.name = stack.getHoverName().getString();
                item.count = stack.getCount();
                kit.items.add(item);
            }
        }
        if (kit.items.isEmpty()) {
            this.warn("Hotbar is empty");
            return;
        }
        STORE.kits.add(kit);
        this.selected = STORE.kits.size() - 1;
        Store.save(STORE);
        this.refreshNameField();
        this.good("Saved kit from hotbar");
        ItemStack preview = ItemStack.EMPTY;
        for (int slot=0;slot<9 && preview.isEmpty();slot++) preview=inventory.getItem(slot);
        Notice.show("Restock kit saved",true,preview);
    }

    private void snapshotLoadout() {
        Minecraft client = this.minecraft;
        if (client == null || client.player == null) {
            this.warn("Join a world first");
            return;
        }
        Loadout loadout = new Loadout();
        loadout.name = blankTo(this.nameBox.getValue(), "Loadout " + (STORE.loadouts.size() + 1));
        for (ItemStack stack : List.of(
            client.player.getItemBySlot(EquipmentSlot.HEAD),
            client.player.getItemBySlot(EquipmentSlot.CHEST),
            client.player.getItemBySlot(EquipmentSlot.LEGS),
            client.player.getItemBySlot(EquipmentSlot.FEET),
            client.player.getMainHandItem(),
            client.player.getOffhandItem()
        )) {
            if (stack.isEmpty()) {
                continue;
            }
            loadout.details.add(describeGear(stack));
        }
        if (loadout.details.isEmpty()) {
            this.warn("No gear equipped");
            return;
        }
        STORE.loadouts.add(loadout);
        this.selected = STORE.loadouts.size() - 1;
        Store.save(STORE);
        this.refreshNameField();
        this.good("Loadout snapshot saved");
        Notice.show("Loadout saved",true,client.player.getMainHandItem());
    }

    private static String describeGear(ItemStack stack) {
        StringBuilder line = new StringBuilder(stack.getHoverName().getString());
        if (stack.isDamageableItem()) {
            int max = stack.getMaxDamage();
            int left = max - stack.getDamageValue();
            line.append("  ").append(left).append('/').append(max);
            line.append("  dmg ").append(Math.max(0, stack.getDamageValue()));
        }
        if (stack.isEnchanted()) {
            line.append("  enchanted");
        }
        return line.toString();
    }

    private static List<String> missingLines(Kit kit) {
        Minecraft client = Minecraft.getInstance();
        List<String> missing = new ArrayList<>();
        if (client.player == null) {
            missing.add("Join a world to compare");
            return missing;
        }
        for (KitItem wanted : kit.items) {
            int have = countInInventory(client, wanted.id);
            if (have < wanted.count) {
                missing.add(wanted.name + "  need " + wanted.count + "  have " + have);
            }
        }
        if (missing.isEmpty()) {
            missing.add("All set");
        }
        return missing;
    }

    private static String missingSummary(Kit kit) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            return kit.items.size() + " items";
        }
        int missing = 0;
        for (KitItem wanted : kit.items) {
            if (countInInventory(client, wanted.id) < wanted.count) {
                missing++;
            }
        }
        return missing == 0 ? "ready" : missing + " missing";
    }

    private static int countInInventory(Minecraft client, String id) {
        Identifier identifier = Identifier.tryParse(id);
        if (identifier == null || client.player == null) {
            return 0;
        }
        int total = 0;
        Inventory inventory = client.player.getInventory();
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(identifier)) {
                total += stack.getCount();
            }
        }
        ItemStack offhand = client.player.getOffhandItem();
        if (!offhand.isEmpty() && BuiltInRegistries.ITEM.getKey(offhand.getItem()).equals(identifier)) {
            total += offhand.getCount();
        }
        return total;
    }

    private static String ageLabel(long epochMs) {
        if (epochMs <= 0L) {
            return "unknown age";
        }
        long minutes = Math.max(0L, (System.currentTimeMillis() - epochMs) / 60_000L);
        if (minutes < 1L) {
            return "just now";
        }
        if (minutes < 60L) {
            return minutes + "m ago";
        }
        long hours = minutes / 60L;
        if (hours < 48L) {
            return hours + "h ago";
        }
        return (hours / 24L) + "d ago";
    }

    private static String blankTo(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private static final class Kit {
        private String name = "Kit";
        private List<KitItem> items = new ArrayList<>();
    }

    private static final class KitItem {
        private String id = "minecraft:stone";
        private String name = "Stone";
        private int count = 1;
    }

    private static final class VillagerEntry {
        private String key = "";
        private String name = "Villager";
        private int x;
        private int y;
        private int z;
        private long lastSeen;
        private List<String> trades = new ArrayList<>();

        private boolean matches(String query) {
            if (this.name.toLowerCase(Locale.ROOT).contains(query)) {
                return true;
            }
            for (String trade : this.trades) {
                if (trade.toLowerCase(Locale.ROOT).contains(query)) {
                    return true;
                }
            }
            return false;
        }
    }

    private static final class Loadout {
        private String name = "Loadout";
        private List<String> details = new ArrayList<>();

        private String summary() {
            return this.details.size() + " pieces";
        }
    }

    private static final class Store {
        private List<Kit> kits = new ArrayList<>();
        private List<VillagerEntry> villagers = new ArrayList<>();
        private List<Loadout> loadouts = new ArrayList<>();

        private static Store load() {
            Path path = path();
            if (!Files.isRegularFile(path)) {
                return new Store();
            }
            try {
                Store store = GSON.fromJson(Files.readString(path), Store.class);
                if (store == null) {
                    return new Store();
                }
                if (store.kits == null) {
                    store.kits = new ArrayList<>();
                }
                if (store.villagers == null) {
                    store.villagers = new ArrayList<>();
                }
                if (store.loadouts == null) {
                    store.loadouts = new ArrayList<>();
                }
                return store;
            } catch (RuntimeException | IOException ignored) {
                return new Store();
            }
        }

        private static void save(Store store) {
            try {
                Path path = path();
                Files.createDirectories(path.getParent());
                Files.writeString(path, GSON.toJson(store));
            } catch (IOException ignored) {
            }
        }

        private static Path path() {
            return FabricLoader.getInstance().getConfigDir().resolve("lon-inventory-toolkit.json");
        }
    }
}
