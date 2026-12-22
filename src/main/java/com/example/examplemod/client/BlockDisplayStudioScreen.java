package com.example.examplemod.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Visual Block Display authoring: paint cells, set scale/offset, export summon commands.
 */
public final class BlockDisplayStudioScreen extends StudioScreen {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String[] PRESET_BLOCKS = {
        "minecraft:white_concrete", "minecraft:black_concrete", "minecraft:red_concrete",
        "minecraft:orange_concrete", "minecraft:yellow_concrete", "minecraft:lime_concrete",
        "minecraft:light_blue_concrete", "minecraft:blue_concrete", "minecraft:purple_concrete",
        "minecraft:pink_concrete", "minecraft:glass", "minecraft:oak_planks",
        "minecraft:stone", "minecraft:smooth_stone", "minecraft:glowstone", "minecraft:sea_lantern"
    };

    private final List<Cell> cells = new ArrayList<>();
    private StudioField blockBox;
    private StudioField nameBox;
    private String brush = "minecraft:white_concrete";
    private float scale = 1.0F;
    private float offsetY = 0.0F;
    private int grid = 8;
    private int selectedPreset;
    private int panelLeft;
    private int panelTop;
    private int panelWidth;
    private int panelHeight;
    private int canvasLeft;
    private int canvasTop;
    private int cellSize;
    private int drawn;
    private int presetTop;
    private final float[] chipHover = new float[12];
    private final String[] chipLabels = new String[12];
    private String project="display";
    private boolean angled;
    private int stroke=-1, last=-1;
    private record State(List<Cell> cells,int grid){}
    private final java.util.ArrayDeque<State> undo=new java.util.ArrayDeque<>(),redo=new java.util.ArrayDeque<>();
    private State snapshot(){return new State(List.copyOf(cells),grid);}
    private void remember(){
        undo.push(snapshot());
        if(undo.size()>60)undo.removeLast();
        redo.clear();
    }
    private void restore(java.util.Deque<State> from,java.util.Deque<State> to){
        if(from.isEmpty())return;
        to.push(snapshot());
        var state=from.pop();
        cells.clear(); cells.addAll(state.cells); grid=state.grid;
        layoutPanels();
    }

    public BlockDisplayStudioScreen(Screen parent) {
        super(Component.literal("Display Studio"), parent);
        this.load();
        this.say("Paint cells, then COPY COMMANDS");
    }

    @Override
    protected void init() {
        this.layoutPanels();
        this.buildHeader("DISPLAY STUDIO", null, 0, index -> {
        });
        this.nameBox = this.addRenderableWidget(new StudioField(this.font, this.panelLeft + 12, this.panelTop + 36, 180, "Name"));
        this.nameBox.setMaxLength(32);
        this.nameBox.setValue(project);
        nameBox.setResponder(v->project=v);
        this.blockBox = this.addRenderableWidget(new StudioField(this.font, this.panelLeft + 12, this.panelTop + 64, 220, "Block"));
        this.blockBox.setMaxLength(128);
        this.blockBox.setValue(this.brush);
        this.blockBox.setResponder(value -> {
            if (value != null && !value.isBlank()) {
                this.brush = normalizeId(value);
            }
        });
        this.refreshChipLabels();
    }

    private void layoutPanels() {
        this.layoutFullWindow();
        this.panelLeft = this.winX;
        this.panelTop = this.winY;
        panelWidth=Math.clamp(winW*2/5,144,285);
        panelHeight=winH;
        bodyX=panelLeft+10;
        bodyW=panelWidth-16;
        bodyY=panelTop+34;
        bodyH=winH-58;
        presetTop=bodyY+48;
        int room=winW-panelWidth-22;
        cellSize=Math.max(1,Math.min(room,winH-80)/grid);
        drawn=cellSize*grid;
        canvasLeft=panelLeft+panelWidth+12+(room-drawn)/2;
        canvasTop=bodyY+15+Math.max(0,(winH-80-drawn)/2);
    }

    private void refreshChipLabels(){
        chipLabels[0]="× "+format(scale);
        chipLabels[1]="Y "+format(offsetY);
        chipLabels[2]=grid+" × "+grid;
        chipLabels[3]="Undo"; chipLabels[4]="Redo"; chipLabels[5]="Clear";
        chipLabels[6]="Copy"; chipLabels[7]="Save"; chipLabels[8]="Run";
        chipLabels[9]=angled?"Paint":"3D view";
    }
    private int rowY(int i){return presetTop+44+(i/3)*23;}
    private int colX(int i){return bodyX+(i%3)*(bodyW/3);}
    private int chipWidth(){return bodyW/3-3;}

    @Override public void extractRenderState(GuiGraphicsExtractor graphics,int mx,int my,float delta){
        layoutPanels();
        beginFrame(graphics);
        refreshChipLabels();
        nameBox.place(bodyX,bodyY,bodyW-3);
        blockBox.place(bodyX,bodyY+24,bodyW-3);
        int step=bodyW/8;
        for(int i=0;i<PRESET_BLOCKS.length;i++){
            int x=bodyX+i%8*step,y=presetTop+i/8*20;
            boolean hot=StudioUi.inside(mx,my,x,y,step,19);
            StudioUi.round(graphics,x,y,step-1,19,3,brush.equals(PRESET_BLOCKS[i])?StudioUi.ACCENT:hot?0xff415771:0xff263244);
            graphics.item(stackOf(PRESET_BLOCKS[i]),x+(step-16)/2,y+1);
            if(hot)graphics.setTooltipForNextFrame(Component.literal(PRESET_BLOCKS[i]),mx,my);
        }
        for(int i=0;i<9;i++)drawChip(graphics,i,colX(i),rowY(i),chipWidth(),mx,my);
        int left=panelLeft+panelWidth+8;
        int room=winW-panelWidth-16;
        StudioUi.panel(graphics,left,bodyY,room,winH-56);
        StudioUi.label(graphics,font,cells.size()+" blocks",left+6,bodyY+6,room-76,StudioUi.MUTED);
        drawChip(graphics,9,left+room-67,bodyY,64,mx,my);
        if(angled) preview(graphics,left,room);
        else {
            for(int z=0;z<grid;z++)for(int x=0;x<grid;x++){
                int px=canvasLeft+x*cellSize,py=canvasTop+z*cellSize;
                graphics.fill(px,py,px+cellSize-1,py+cellSize-1,(x+z)%2==0?0xff202e41:0xff263548);
            }
            for(Cell cell:cells){
                int x=canvasLeft+cell.x*cellSize,y=canvasTop+cell.z*cellSize;
                graphics.fill(x,y,x+cellSize-1,y+cellSize-1,tintFor(cell.block));
                if(cellSize>=16)graphics.item(stackOf(cell.block),x+(cellSize-16)/2,y+(cellSize-16)/2);
            }
            if(StudioUi.inside(mx,my,canvasLeft,canvasTop,drawn,drawn)){
                int x=(mx-canvasLeft)/cellSize,z=(my-canvasTop)/cellSize;
                graphics.outline(canvasLeft+x*cellSize,canvasTop+z*cellSize,cellSize,cellSize,StudioUi.ACCENT);
            }
        }
        StudioUi.label(graphics,font,"Drag paint · Right erase · Middle pick",left,winY+winH-16,room,StudioUi.MUTED);
        super.extractRenderState(graphics,mx,my,delta);
        endFrame(graphics);
    }

    private void preview(GuiGraphicsExtractor g,int left,int room){
        int mid=left+room/2,base=bodyY+20+(winH-76)/2;
        double unit=Math.min((room-12.0)/(2*grid),(winH-84.0)/(grid+2));
        StudioUi.clip(g,left,bodyY+21,room,winH-78);
        var order=new ArrayList<>(cells);
        order.sort(java.util.Comparator.comparingInt(c->c.x+c.z));
        for(Cell c:order){
            int x=mid+(int)((c.x-c.z)*unit);
            int y=base+(int)(((c.x+c.z-grid+1)*.5-c.offsetY)*unit);
            int w=Math.max(2,(int)(unit*c.scale)),h=Math.max(1,w/2);
            int color=tintFor(c.block);
            int a=GuiMotion.lerpArgb(color,0xff101621,.24f),b=GuiMotion.lerpArgb(color,0xff101621,.48f);
            for(int i=-w;i<w;i++){
                int depth=h-Math.abs(i)*h/w;
                g.fill(x+i,y-w-depth,x+i+1,y-w+depth,color);
                g.fill(x+i,y-w+depth,x+i+1,y+depth,i<0?a:b);
            }
        }
        StudioUi.unclip(g);
    }

    private void drawChip(GuiGraphicsExtractor graphics, int index, int x, int y, int w, int mouseX, int mouseY) {
        boolean hot = StudioUi.inside(mouseX, mouseY, x, y, w, StudioUi.CONTROL_H);
        this.chipHover[index] = GuiMotion.hover(this.chipHover[index], hot, this.dt);
        StudioUi.button(graphics, this.font, x, y, w, StudioUi.CONTROL_H, this.chipLabels[index], 0.0F, this.chipHover[index], true);
    }

    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        int x=(int)e.x(),y=(int)e.y();
        if(super.mouseClicked(e,twice))return true;
        int step=bodyW/8;
        if(StudioUi.inside(x,y,bodyX,presetTop,step*8,40)){
            selectedPreset=(y-presetTop)/20*8+(x-bodyX)/step;
            blockBox.setValue(PRESET_BLOCKS[selectedPreset]);
            return true;
        }
        if(StudioUi.inside(x,y,panelLeft+winW-75,bodyY,64,20)){angled=!angled;return true;}
        boolean down=e.button()==1;
        for(int i=0;i<9;i++)if(StudioUi.inside(x,y,colX(i),rowY(i),chipWidth(),20)){
            if(i>=3 && e.button()!=0)return true;
            switch(i){
                case 0 -> scale=nextScale(scale,down);
                case 1 -> offsetY=nextOffset(offsetY,down);
                case 2 -> {
                    int n=Math.clamp(grid+(down?-2:2),4,24);
                    if(cells.stream().anyMatch(c->c.x>=n||c.z>=n))warn("Erase outer blocks first");
                    else {remember();grid=n;layoutPanels();}
                }
                case 3 -> restore(undo,redo);
                case 4 -> restore(redo,undo);
                case 5 -> {remember();cells.clear();}
                case 6 -> copyCommands();
                case 7 -> save();
                case 8 -> runCommands();
            }
            return true;
        }
        if(!angled && StudioUi.inside(x,y,canvasLeft,canvasTop,drawn,drawn)){
            if(e.button()==2){
                for(Cell c:cells)if(c.x==(x-canvasLeft)/cellSize && c.z==(y-canvasTop)/cellSize){
                    blockBox.setValue(c.block);scale=c.scale;offsetY=c.offsetY;break;
                }
                return true;
            }
            if(e.button()>1)return true;
            if(e.button()==0 && (blockBox.getValue().isBlank()||stackOf(brush).isEmpty())){warn("Choose a valid block");return true;}
            remember();stroke=e.button();last=-1;mark(x,y);return true;
        }
        return false;
    }
    private void mark(int x,int y){
        if(!StudioUi.inside(x,y,canvasLeft,canvasTop,drawn,drawn)){last=-1;return;}
        int gx=(x-canvasLeft)/cellSize,gz=(y-canvasTop)/cellSize;
        if(last==gz*grid+gx)return;
        int ax=last<0?gx:last%grid,az=last<0?gz:last/grid;
        int steps=Math.max(1,Math.max(Math.abs(gx-ax),Math.abs(gz-az)));
        for(int i=1;i<=steps;i++){
            int px=ax+Math.round((gx-ax)*i/(float)steps),pz=az+Math.round((gz-az)*i/(float)steps);
            if(stroke==1)cells.removeIf(c->c.x==px&&c.z==pz);
            else paint(px,pz,brush);
        }
        last=gz*grid+gx;
    }
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
        if(stroke<0)return super.mouseDragged(e,dx,dy);
        mark((int)e.x(),(int)e.y());return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent e){
        stroke=-1;return super.mouseReleased(e);
    }
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0) {
            this.scale = nextScale(this.scale, scrollY < 0);
            this.refreshChipLabels();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void paint(int x, int z, String block) {
        this.cells.removeIf(cell -> cell.x == x && cell.z == z);
        Cell cell = new Cell();
        cell.x = x;
        cell.z = z;
        cell.block = normalizeId(block);
        cell.scale = this.scale;
        cell.offsetY = this.offsetY;
        this.cells.add(cell);
    }

    private void copyCommands() {
        String commands = this.buildCommands();
        if (commands.isBlank()) {
            this.warn("Nothing to copy");
            return;
        }
        if (this.minecraft != null) {
            GLFW.glfwSetClipboardString(this.minecraft.getWindow().handle(), commands);
        }
        this.good("Copied " + this.cells.size() + " summons");
        Notice.show("Block display commands copied");
    }

    private void runCommands() {
        if (this.minecraft == null || this.minecraft.player == null) {
            this.warn("Join a world first");
            return;
        }
        List<String> lines = this.commandLines();
        if (lines.isEmpty()) {
            this.warn("Nothing to run");
            return;
        }
        int sent = 0;
        for (String line : lines) {
            String command = line.startsWith("/") ? line.substring(1) : line;
            if (!command.isBlank()) {
                this.minecraft.player.connection.sendCommand(command);
                sent++;
            }
        }
        this.good("Sent " + sent + " commands");
        Notice.show("Sent " + sent + " display commands");
    }

    private String buildCommands() {
        return String.join("\n", this.commandLines());
    }

    private List<String> commandLines() {
        List<String> lines = new ArrayList<>();
        float half = (this.grid - 1) * 0.5F;
        for (Cell cell : this.cells) {
            float tx = (cell.x - half) * cell.scale;
            float ty = cell.offsetY;
            float tz = (cell.z - half) * cell.scale;
            lines.add(String.format(Locale.ROOT,
                "/summon minecraft:block_display ~%.3f ~%.3f ~%.3f {block_state:{Name:\"%s\"},transformation:{translation:[0f,0f,0f],left_rotation:[0f,0f,0f,1f],scale:[%.3ff,%.3ff,%.3ff],right_rotation:[0f,0f,0f,1f]},Tags:[\"lon_display\",\"%s\"]}",
                tx, ty, tz, cell.block, cell.scale, cell.scale, cell.scale, sanitizeTag(this.nameBox.getValue())));
        }
        return lines;
    }

    private void save() {
        ProjectData data = new ProjectData();
        data.name = this.nameBox.getValue();
        data.brush = this.brush;
        data.scale = this.scale;
        data.offsetY = this.offsetY;
        data.grid = this.grid;
        data.cells = new ArrayList<>(this.cells);
        try {
            Path path = path();
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(data));
            good("Saved "+project);
        } catch (IOException ignored) {
            this.warn("Save failed");
        }
    }

    private void load() {
        Path path = path();
        if (!Files.isRegularFile(path)) {
            return;
        }
        try {
            ProjectData data = GSON.fromJson(Files.readString(path), ProjectData.class);
            if (data == null) {
                return;
            }
            if(data.name!=null)project=data.name;
            if (data.cells != null) {
                this.cells.clear();
                this.cells.addAll(data.cells);
            }
            if (data.brush != null && !data.brush.isBlank()) {
                this.brush = normalizeId(data.brush);
            }
            this.scale = data.scale <= 0 ? 1.0F : data.scale;
            this.offsetY = data.offsetY;
            this.grid = Math.max(4, Math.min(24, data.grid <= 0 ? 8 : data.grid));
        } catch (RuntimeException | IOException ignored) {
        }
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("lon-display-studio.json");
    }

    private static float nextScale(float current, boolean down) {
        float step = 0.125F;
        float next = down ? current - step : current + step;
        return Math.max(0.125F, Math.min(4.0F, Math.round(next * 1000F) / 1000F));
    }

    private static float nextOffset(float current, boolean down) {
        float step = 0.25F;
        float next = down ? current - step : current + step;
        return Math.max(-8.0F, Math.min(16.0F, Math.round(next * 1000F) / 1000F));
    }

    private static String format(float value) {
        return String.format(Locale.ROOT, "%.3f", value);
    }

    private static String normalizeId(String raw) {
        String value = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        if (value.isEmpty()) {
            return "minecraft:stone";
        }
        if (!value.contains(":")) {
            value = "minecraft:" + value;
        }
        return value;
    }

    private static String shortBlock(String id) {
        int colon = id.indexOf(':');
        String name = colon >= 0 ? id.substring(colon + 1) : id;
        return name.length() > 10 ? name.substring(0, 10) : name;
    }

    private static String sanitizeTag(String name) {
        String value = name == null || name.isBlank() ? "display" : name.trim().toLowerCase(Locale.ROOT);
        return value.replaceAll("[^a-z0-9_]", "_");
    }

    private static ItemStack stackOf(String id) {
        Identifier identifier = Identifier.tryParse(normalizeId(id));
        if (identifier == null) {
            return ItemStack.EMPTY;
        }
        Block block = BuiltInRegistries.BLOCK.getValue(identifier);
        if (block == null || block == Blocks.AIR) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(block.asItem());
    }

    private static int tintFor(String id) {
        int[] palette={0xffe1e3e3,0xff20212a,0xffba3636,0xffed7622,0xffffce30,0xff78be32,0xff48b5de,0xff4051ab,0xff873eae,0xffed95b1,0xffa1d4de,0xffbd945e,0xff898d94,0xffb8b9bd,0xffe9b361,0xffcbfff0};
        for(int i=0;i<PRESET_BLOCKS.length;i++)if(PRESET_BLOCKS[i].equals(id))return palette[i];
        int hash = normalizeId(id).hashCode();
        int r = 80 + (hash & 0x7F);
        int g = 80 + ((hash >> 8) & 0x7F);
        int b = 80 + ((hash >> 16) & 0x7F);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    @Override
    public void onClose() {
        this.save();
        super.onClose();
    }

    private static final class Cell {
        private int x;
        private int z;
        private String block = "minecraft:stone";
        private float scale = 1.0F;
        private float offsetY;
    }

    private static final class ProjectData {
        private String name = "display";
        private String brush = "minecraft:white_concrete";
        private float scale = 1.0F;
        private float offsetY;
        private int grid = 8;
        private List<Cell> cells = new ArrayList<>();
    }
}
