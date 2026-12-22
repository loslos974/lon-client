package com.example.examplemod.client.module;

import com.example.examplemod.client.Notice;
import com.example.examplemod.client.SlotHint;
import com.example.examplemod.client.StorageMemoryScreen;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Remembers container screens the player opened, then can show those copies
 * locally so a chest does not wait on the server.
 */
public final class StorageMemoryModule extends Module {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Map<String, Memory> memories = new LinkedHashMap<>();
    private boolean learning;
    private boolean memoryMode;
    private BlockPos learnPos;
    private int learnTicks;
    private String activeKey;
    private boolean watching;
    private String cachedKey;
    private final List<ItemStack> lastStacks = new ArrayList<>();

    public StorageMemoryModule() {
        super("STORAGE MEMORY", -1, Category.MISC);
        this.load();
    }

    public boolean learning() {
        return this.learning;
    }

    public boolean memoryMode() {
        return this.memoryMode;
    }

    public int memoryCount() {
        return (int) this.memories.values().stream().distinct().count();
    }

    public void toggleLearning() {
        this.learning = !this.learning;
        if (this.learning) {
            this.memoryMode = false;
            this.setEnabled(true);
            Notice.show("Storage memory learning");
        } else {
            this.learnPos = null;
            this.activeKey = null;
            this.watching = false;
            this.save();
            Notice.show("Storage memory stopped learning (" + this.memories.size() + ")");
        }
    }

    public void toggleMemoryMode() {
        this.memoryMode = !this.memoryMode;
        if (this.memoryMode) {
            this.learning = false;
            this.learnPos = null;
            this.setEnabled(true);
            Notice.show("Storage memory mode");
        } else {
            Notice.show("Storage memory back to normal");
        }
    }

    public void wipe() {
        this.memories.clear();
        this.activeKey = null;
        this.learnPos = null;
        this.watching = false;
        try {
            Files.deleteIfExists(path());
        } catch (IOException ignored) {
            // The in-memory list is already empty.
        }
        Notice.show("Storage memories wiped");
    }

    /** Called when the player uses a block, so the next real screen can be tied to it. */
    public void noteInteraction(BlockPos pos) {
        if (!this.isEnabled() || !this.learning || pos == null) {
            return;
        }
        this.learnPos = pos.immutable();
        this.learnTicks = 80;
    }

    /**
     * Opens the saved copy and skips the server interaction.
     * Sneaking still uses the block normally, so blocks can be placed.
     */
    public boolean openRemembered(BlockPos pos) {
        Minecraft client = Minecraft.getInstance();
        if (!this.isEnabled() || !this.memoryMode || pos == null || client.player == null || client.level == null
            || client.player.isShiftKeyDown()) {
            return false;
        }
        Memory memory = this.find(client, pos);
        if (memory == null || memory.items == null) {
            return false;
        }
        List<ItemStack> stacks = new ArrayList<>(memory.items.size());
        for (String saved : memory.items) {
            stacks.add(decode(saved, client.level.registryAccess()));
        }
        String title = memory.title == null || memory.title.isBlank() ? "Storage" : memory.title;
        client.gui.setScreen(new StorageMemoryScreen(title, stacks));
        return true;
    }

    public void tick(Minecraft client) {
        if (this.learnTicks > 0) {
            this.learnTicks--;
        }
        if ((!this.isEnabled() || !this.memoryMode) && client.gui.screen() instanceof StorageMemoryScreen) {
            client.gui.setScreen(null);
        }
        if (!this.isEnabled() || !this.learning || client.player == null || client.level == null) {
            this.watching = false;
            this.activeKey = null;
            return;
        }
        if (client.gui.screen() instanceof StorageMemoryScreen
            || !(client.gui.screen() instanceof AbstractContainerScreen<?> screen)
            || screen instanceof InventoryScreen
            || screen instanceof CreativeModeInventoryScreen) {
            if (this.watching) {
                this.save();
            }
            this.watching = false;
            this.activeKey = null;
            this.cachedKey = null;
            return;
        }
        if (this.activeKey == null) {
            if (this.learnPos == null || this.learnTicks <= 0) {
                return;
            }
            this.activeKey = this.keyFor(client, this.learnPos);
            Memory memory = this.memories.computeIfAbsent(this.activeKey, ignored -> new Memory());
            memory.title = screen.getTitle().getString();
            memory.lastSeenMs = System.currentTimeMillis();
            this.linkPartner(client, this.learnPos, memory);
        }
        Memory memory = this.memories.get(this.activeKey);
        if (memory == null) {
            return;
        }
        // Encoding every slot to JSON is expensive, so only do it when a slot actually changed.
        if (memory.items != null && this.activeKey.equals(this.cachedKey)) {
            boolean unchanged = true;
            int index = 0;
            for (var slot : screen.getMenu().slots) {
                if (slot == null || SlotHint.isInventorySlot(client, slot)) {
                    continue;
                }
                if (index >= this.lastStacks.size() || !ItemStack.matches(this.lastStacks.get(index), slot.getItem())) {
                    unchanged = false;
                    break;
                }
                index++;
            }
            if (unchanged && index == this.lastStacks.size()) {
                memory.lastSeenMs = System.currentTimeMillis();
                this.watching = true;
                return;
            }
        }
        List<String> items = new ArrayList<>();
        this.lastStacks.clear();
        for (var slot : screen.getMenu().slots) {
            if (slot == null || SlotHint.isInventorySlot(client, slot)) {
                continue;
            }
            items.add(encode(slot.getItem(), client.level.registryAccess()));
            this.lastStacks.add(slot.getItem().copy());
        }
        this.cachedKey = this.activeKey;
        memory.lastSeenMs = System.currentTimeMillis();
        if (!items.equals(memory.items)) {
            memory.items = items;
            this.watching = true;
            this.save();
        } else {
            this.watching = true;
        }
    }

    /** Search remembered containers for item name substrings. */
    public List<SearchHit> search(String query) {
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<SearchHit> hits = new ArrayList<>();
        List<Memory> seen = new ArrayList<>();
        Minecraft client = Minecraft.getInstance();
        HolderLookup.Provider registries = client.level == null ? null : client.level.registryAccess();
        for (Map.Entry<String, Memory> entry : this.memories.entrySet()) {
            Memory memory = entry.getValue();
            if (memory == null || seen.contains(memory)) {
                continue;
            }
            seen.add(memory);
            if (memory.items == null) {
                continue;
            }
            Map<String, Integer> counts = new LinkedHashMap<>();
            for (String saved : memory.items) {
                ItemStack stack = registries == null ? ItemStack.EMPTY : decode(saved, registries);
                if (stack.isEmpty()) {
                    continue;
                }
                String name = stack.getHoverName().getString();
                if (!needle.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(needle)
                    && !BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().contains(needle)) {
                    continue;
                }
                counts.merge(name, stack.getCount(), Integer::sum);
            }
            for (Map.Entry<String, Integer> count : counts.entrySet()) {
                hits.add(new SearchHit(
                    memory.title == null || memory.title.isBlank() ? entry.getKey() : memory.title,
                    entry.getKey(),
                    count.getKey(),
                    count.getValue(),
                    memory.lastSeenMs
                ));
            }
        }
        return hits;
    }

    public record SearchHit(String containerTitle, String key, String itemName, int count, long lastSeenMs) {
    }

    private Memory find(Minecraft client, BlockPos pos) {
        return this.memories.get(this.keyFor(client, pos));
    }

    private String keyFor(Minecraft client, BlockPos pos) {
        if (client.level != null && client.level.getBlockState(pos).is(Blocks.ENDER_CHEST)) {
            return this.serverKey(client) + "|ender";
        }
        return this.serverKey(client) + "|" + client.level.dimension().identifier()
            + "|" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private void linkPartner(Minecraft client, BlockPos pos, Memory memory) {
        Level level = client.level;
        if (level == null) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ChestBlock) || !state.hasProperty(ChestBlock.TYPE)
            || state.getValue(ChestBlock.TYPE) == ChestType.SINGLE) {
            return;
        }
        var facing = state.getValue(ChestBlock.FACING);
        var toOther = state.getValue(ChestBlock.TYPE) == ChestType.LEFT
            ? facing.getClockWise() : facing.getCounterClockWise();
        BlockPos other = pos.relative(toOther);
        if (level.getBlockState(other).getBlock() == state.getBlock()) {
            this.memories.put(this.keyFor(client, other), memory);
        }
    }

    private String serverKey(Minecraft client) {
        if (client.getCurrentServer() != null) {
            return client.getCurrentServer().ip;
        }
        if (client.getSingleplayerServer() != null) {
            return "singleplayer:" + client.getSingleplayerServer().getWorldData().getLevelName();
        }
        return "local";
    }

    private static String encode(ItemStack stack, HolderLookup.Provider registries) {
        if (stack.isEmpty()) {
            return "";
        }
        try {
            var encoded = ItemStack.CODEC.encodeStart(registries.createSerializationContext(JsonOps.INSTANCE), stack);
            if (encoded.result().isPresent()) {
                return encoded.result().get().toString();
            }
        } catch (RuntimeException ignored) {
            // Fall through to the id and count.
        }
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return "simple:" + id + "|" + stack.getCount();
    }

    private static ItemStack decode(String saved, HolderLookup.Provider registries) {
        if (saved == null || saved.isEmpty()) {
            return ItemStack.EMPTY;
        }
        try {
            if (saved.startsWith("simple:")) {
                String[] parts = saved.substring(7).split("\\|");
                Identifier id = Identifier.tryParse(parts[0]);
                int count = parts.length > 1 ? Integer.parseInt(parts[1]) : 1;
                if (id == null) {
                    return ItemStack.EMPTY;
                }
                return new ItemStack(BuiltInRegistries.ITEM.getValue(id), Math.max(1, count));
            }
            return ItemStack.CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE), JsonParser.parseString(saved))
                .result().orElse(ItemStack.EMPTY);
        } catch (RuntimeException ignored) {
            return ItemStack.EMPTY;
        }
    }

    private void load() {
        Path path = path();
        if (!Files.isRegularFile(path)) {
            return;
        }
        try {
            FileData data = GSON.fromJson(Files.readString(path), FileData.class);
            if (data == null || data.entries == null) {
                return;
            }
            for (Entry entry : data.entries) {
                if (entry == null || entry.key == null) {
                    continue;
                }
                Memory memory = new Memory();
                memory.title = entry.title;
                memory.items = entry.items == null ? new ArrayList<>() : new ArrayList<>(entry.items);
                memory.lastSeenMs = entry.lastSeenMs;
                this.memories.put(entry.key, memory);
                if (entry.partner != null) {
                    this.memories.put(entry.partner, memory);
                }
            }
        } catch (RuntimeException | IOException ignored) {
            // Keep an empty memory list if the file is unreadable.
        }
    }

    private void save() {
        List<Entry> entries = new ArrayList<>();
        List<Memory> seen = new ArrayList<>();
        for (Map.Entry<String, Memory> entry : this.memories.entrySet()) {
            Memory memory = entry.getValue();
            if (memory == null || seen.contains(memory)) {
                continue;
            }
            seen.add(memory);
            Entry stored = new Entry();
            stored.key = entry.getKey();
            stored.title = memory.title;
            stored.items = memory.items == null ? List.of() : memory.items;
            stored.lastSeenMs = memory.lastSeenMs;
            for (Map.Entry<String, Memory> other : this.memories.entrySet()) {
                if (other.getValue() == memory && !other.getKey().equals(entry.getKey())) {
                    stored.partner = other.getKey();
                    break;
                }
            }
            entries.add(stored);
        }
        FileData data = new FileData();
        data.entries = entries;
        try {
            Path path = path();
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(data));
        } catch (IOException ignored) {
            Notice.show("Could not save storage memories");
        }
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("lon-storage-memory.json");
    }

    @Override
    public void toggle() {
        super.toggle();
        if (!this.isEnabled()) {
            this.learning = false;
            this.memoryMode = false;
            this.learnPos = null;
            this.activeKey = null;
            this.watching = false;
        }
    }

    @Override
    public String panelNote() {
        return "Learn container screens, then open the saved copy without waiting on ping.";
    }

    private static final class Memory {
        private String title = "";
        private List<String> items = new ArrayList<>();
        private long lastSeenMs;
    }

    private static final class FileData {
        private List<Entry> entries = new ArrayList<>();
    }

    private static final class Entry {
        private String key;
        private String partner;
        private String title;
        private long lastSeenMs;
        private List<String> items = new ArrayList<>();
    }
}
