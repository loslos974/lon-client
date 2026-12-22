package com.example.examplemod.client.module;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/** Outlines chosen block types. One entry per block, not per block state. */
public final class BlockEspModule extends Module {
    private static final int RADIUS = 24;
    private static final int HEIGHT = 16;
    private static List<Block> catalog;

    private final Set<String> selected = new HashSet<>();
    private final Map<String, Integer> colors = new HashMap<>();
    private final Map<String, Float> thickness = new HashMap<>();
    private final List<Marked> found = new ArrayList<>();
    private int scanWait;
    private Object scannedLevel;
    private Map<Block, String> lookup;
    private final Predicate<BlockState> wantedState =
        state -> this.lookup != null && this.lookup.containsKey(state.getBlock());

    public BlockEspModule() {
        super("BLOCK ESP", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN, Category.VISUAL);
        String saved = getSavedSetting("block_esp_selected");
        if (saved != null) {
            for (String id : saved.split(",")) {
                if (!id.isBlank()) {
                    this.selected.add(id.trim());
                }
            }
        }
        String painted = getSavedSetting("block_esp_colors");
        if (painted != null) {
            for (String piece : painted.split(",")) {
                int split = piece.indexOf('=');
                if (split <= 0) {
                    continue;
                }
                try {
                    this.colors.put(piece.substring(0, split),
                        0xFF000000 | (int) Long.parseLong(piece.substring(split + 1), 16));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        String thick = getSavedSetting("block_esp_thickness");
        if (thick != null) {
            for (String piece : thick.split(",")) {
                int split = piece.indexOf('=');
                if (split <= 0) {
                    continue;
                }
                try {
                    this.thickness.put(piece.substring(0, split), Float.parseFloat(piece.substring(split + 1)));
                } catch (NumberFormatException ignored) {
                }
            }
        }
    }

    public static List<Block> catalog() {
        if (catalog == null) {
            catalog = new ArrayList<>();
            for (Block block : BuiltInRegistries.BLOCK) {
                if (!block.defaultBlockState().isAir()) {
                    catalog.add(block);
                }
            }
            catalog.sort(Comparator.comparing(block -> block.getName().getString(), String.CASE_INSENSITIVE_ORDER));
        }
        return catalog;
    }

    public static String idOf(Block block) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        return id == null ? "" : id.toString();
    }

    public List<Block> matching(String query) {
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (needle.isEmpty()) {
            return catalog();
        }
        List<Block> found = new ArrayList<>();
        for (Block block : catalog()) {
            if (block.getName().getString().toLowerCase(Locale.ROOT).contains(needle)
                || idOf(block).contains(needle)) {
                found.add(block);
            }
        }
        return found;
    }

    public boolean isSelected(Block block) {
        return this.selected.contains(idOf(block));
    }

    public List<Block> selectedBlocks() {
        List<Block> blocks = new ArrayList<>();
        for (Block block : catalog()) {
            if (this.selected.contains(idOf(block))) {
                blocks.add(block);
            }
        }
        return blocks;
    }

    public void add(Block block) {
        String id = idOf(block);
        if (id.isEmpty()) {
            return;
        }
        this.selected.add(id);
        this.colors.putIfAbsent(id, defaultColor(id));
        this.thickness.putIfAbsent(id, 2.0F);
        this.save();
        this.lookup = null;
        this.found.clear();
    }

    public int countInRange(Block block) {
        String id = idOf(block);
        int count = 0;
        for (Marked mark : this.found) {
            if (id.equals(mark.id)) {
                count++;
            }
        }
        return count;
    }

    public float thicknessOf(Block block) {
        return this.thickness.getOrDefault(idOf(block), 2.0F);
    }

    public void setThickness(String id, float width) {
        if (id == null || id.isBlank()) {
            return;
        }
        this.thickness.put(id, Math.max(0.5F, Math.min(6.0F, width)));
        this.save();
    }

    public void toggle(Block block) {
        String id = idOf(block);
        if (!this.selected.remove(id)) {
            this.selected.add(id);
            this.colors.putIfAbsent(id, defaultColor(id));
        }
        this.save();
        this.lookup = null;
        this.found.clear();
    }

    public int colorOf(Block block) {
        return this.colors.getOrDefault(idOf(block), defaultColor(idOf(block)));
    }

    public void setColor(String id, int color) {
        if (id == null || id.isBlank()) {
            return;
        }
        this.colors.put(id, 0xFF000000 | (color & 0x00FFFFFF));
        this.save();
    }

    public void tick(Minecraft client) {
        if (client.player == null || client.level == null) {
            this.found.clear();
            return;
        }
        if (!this.isEnabled() || this.selected.isEmpty()) {
            this.found.clear();
            return;
        }
        if (this.scannedLevel != client.level) {
            this.found.clear();
            this.scannedLevel = client.level;
            this.scanWait = 0;
        }
        if (this.scanWait > 0) {
            this.scanWait--;
            return;
        }
        this.scanWait = PerformanceModule.blockScanGap();
        this.found.clear();
        Map<Block, String> wanted = this.lookup();
        if (wanted.isEmpty()) {
            return;
        }
        ClientLevel level = client.level;
        BlockPos origin = client.player.blockPosition();
        int originX = origin.getX();
        int originY = origin.getY();
        int originZ = origin.getZ();
        int minChunkX = (originX - RADIUS) >> 4;
        int minChunkZ = (originZ - RADIUS) >> 4;
        int columns = ((originX + RADIUS) >> 4) - minChunkX + 1;
        int rows = ((originZ + RADIUS) >> 4) - minChunkZ + 1;
        // One palette check per 16x16x16 section lets us skip every section that cannot hold a wanted block.
        ChunkAccess[] chunks = new ChunkAccess[columns * rows];
        boolean[][] masks = new boolean[columns * rows][];
        int sectionCount = level.getSectionsCount();
        for (int cx = 0; cx < columns; cx++) {
            for (int cz = 0; cz < rows; cz++) {
                ChunkAccess chunk = level.getChunkSource().getChunk(minChunkX + cx, minChunkZ + cz, ChunkStatus.FULL, false);
                if (chunk == null) {
                    continue;
                }
                boolean[] mask = new boolean[sectionCount];
                boolean any = false;
                for (int section = 0; section < sectionCount; section++) {
                    LevelChunkSection data = chunk.getSection(section);
                    if (!data.hasOnlyAir() && data.maybeHas(this.wantedState)) {
                        mask[section] = true;
                        any = true;
                    }
                }
                if (any) {
                    chunks[cx * rows + cz] = chunk;
                    masks[cx * rows + cz] = mask;
                }
            }
        }
        int minY = level.getMinY();
        int maxY = level.getMaxY();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = -RADIUS; x <= RADIUS; x++) {
            int blockX = originX + x;
            int columnX = ((blockX >> 4) - minChunkX) * rows;
            for (int y = -HEIGHT; y <= HEIGHT; y++) {
                int blockY = originY + y;
                if (blockY < minY || blockY > maxY) {
                    continue;
                }
                int section = level.getSectionIndex(blockY);
                for (int z = -RADIUS; z <= RADIUS; z++) {
                    int blockZ = originZ + z;
                    int column = columnX + ((blockZ >> 4) - minChunkZ);
                    boolean[] mask = masks[column];
                    if (mask == null || !mask[section]) {
                        continue;
                    }
                    cursor.set(blockX, blockY, blockZ);
                    BlockState state = chunks[column].getBlockState(cursor);
                    if (state.isAir()) {
                        continue;
                    }
                    String id = wanted.get(state.getBlock());
                    if (id != null) {
                        this.found.add(new Marked(cursor.immutable(), id, this.colors.getOrDefault(id, defaultColor(id))));
                        if (this.found.size() >= 500) {
                            return;
                        }
                    }
                }
            }
        }
    }

    /** Block objects to look for, resolved once per selection change instead of one registry lookup per scanned block. */
    private Map<Block, String> lookup() {
        Map<Block, String> map = this.lookup;
        if (map == null) {
            map = new HashMap<>();
            for (Block block : BuiltInRegistries.BLOCK) {
                String id = idOf(block);
                if (this.selected.contains(id)) {
                    map.put(block, id);
                }
            }
            this.lookup = map;
        }
        return map;
    }

    @Override
    public void render(LevelRenderContext context) {
        if (!this.isEnabled() || this.found.isEmpty()) {
            return;
        }
        for (Marked mark : this.found) {
            float width = this.thickness.getOrDefault(mark.id, 2.0F);
            Gizmos.cuboid(mark.pos, GizmoStyle.stroke(mark.color, width)).setAlwaysOnTop();
        }
    }

    private void save() {
        saveSetting("block_esp_selected", String.join(",", this.selected));
        StringBuilder colors = new StringBuilder();
        for (Map.Entry<String, Integer> entry : this.colors.entrySet()) {
            if (!colors.isEmpty()) {
                colors.append(',');
            }
            colors.append(entry.getKey()).append('=').append(Integer.toHexString(entry.getValue()));
        }
        saveSetting("block_esp_colors", colors.toString());
        StringBuilder widths = new StringBuilder();
        for (Map.Entry<String, Float> entry : this.thickness.entrySet()) {
            if (!widths.isEmpty()) {
                widths.append(',');
            }
            widths.append(entry.getKey()).append('=').append(entry.getValue());
        }
        saveSetting("block_esp_thickness", widths.toString());
    }

    private static int defaultColor(String id) {
        int hash = id.hashCode();
        int red = 80 + (hash & 0x7F);
        int green = 80 + ((hash >> 8) & 0x7F);
        int blue = 80 + ((hash >> 16) & 0x7F);
        return 0xFF000000 | (red << 16) | (green << 8) | blue;
    }

    private record Marked(BlockPos pos, String id, int color) {
    }
}
