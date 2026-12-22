package com.example.examplemod.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Rolling 30s session replay (position/view) and ping/FPS connection timeline.
 */
public final class SessionToolsScreen extends StudioScreen {
    public enum Tab { REPLAY, CONNECTION }

    private static final Gson GSON = new GsonBuilder().create();
    private static final int REPLAY_HZ = 10;
    private static final int REPLAY_SECONDS = 30;
    private static final int REPLAY_CAP = REPLAY_HZ * REPLAY_SECONDS;
    private static final int NET_CAP = 300;
    private static final String[] TAB_NAMES = {"REPLAY", "CONNECTION"};

    private static final List<Sample> LIVE = new ArrayList<>();
    private static final List<NetSample> NET = new ArrayList<>();
    private static ReplayClip savedClip;
    private static long lastSampleMs;
    private static long lastNetMs;

    private Tab tab;
    private ReplayClip viewing;
    private int scrub;
    private boolean playing;
    private double subTick;
    private enum Shot { PATH, ORBIT, DOLLY_IN, DOLLY_OUT }
    private static Shot shot = Shot.PATH;
    private static int subject;
    private int selectedPlayer;
    private static double speed, heading;
    private static ReplayClip flight;
    private static double cursor;
    private static long previousTime;
    public record View(double x,double y,double z,float yaw,float pitch) {}

    static void resetReplay() {
        flight=null;
        savedClip=null;
        LIVE.clear();
    }

    public static View cameraView() {
        if (flight==null) return null;
        var client=Minecraft.getInstance();
        if (client.gui.screen()!=null || client.player==null || client.player.isDeadOrDying()) {
            flight=null;
            return null;
        }
        long now=System.nanoTime();
        double delta=Math.min(.1,(now-previousTime)*1e-9);
        previousTime=now;
        double target = flight.slow.contains((int)cursor) ? .25 : 1;
        // Integrate the speed curve so playback distance is independent of frame rate.
        double blend = -Math.expm1(-delta/.14);
        cursor+=REPLAY_HZ*(target*delta+(speed-target)*.14*blend);
        speed+=(target-speed)*blend;
        if (cursor>=flight.samples.size()-1) { flight=null; return null; }
        if (shot!=Shot.PATH) {
            if (client.level==null || !(client.level.getEntity(subject) instanceof net.minecraft.world.entity.player.Player player)
                || !player.isAlive() || player.isRemoved()) {
                flight=null;
                return null;
            }
            double u=cursor/(flight.samples.size()-1);
            double eased=u*u*(3-2*u);
            double yaw=heading+(shot==Shot.ORBIT ? 360*eased : 0);
            double radius=switch (shot) {
                case DOLLY_IN -> 8-5.7*eased;
                case DOLLY_OUT -> 2.3+5.7*eased;
                default -> 4;
            };
            Vec3 focus=player.getPosition(client.getDeltaTracker().getGameTimeDeltaPartialTick(false))
                .add(0,player.getBbHeight()*.64,0);
            double angle=Math.toRadians(yaw);
            float partial=client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            Vec3 eye=client.player.getEyePosition(partial);
            float ease=(float)Math.min(1,Math.min(u,1-u)*Math.max(2,(flight.samples.size()-1)/5.0));
            ease=ease*ease*(3-2*ease);
            Vec3 pos=eye.lerp(focus.add(Math.sin(angle)*radius,1.15,-Math.cos(angle)*radius),ease);
            float startYaw=client.player.getViewYRot(partial);
            float startPitch=client.player.getViewXRot(partial);
            float endYaw=startYaw+net.minecraft.util.Mth.wrapDegrees((float)heading-startYaw);
            float viewYaw=endYaw+(float)(yaw-heading);
            if (ease<1) {
                float origin=startYaw+(shot==Shot.ORBIT && u>.5 ? 360 : 0);
                viewYaw=origin+(viewYaw-origin)*ease;
            }
            return new View(pos.x,pos.y,pos.z,viewYaw,
                startPitch+((float)Math.toDegrees(Math.atan2(1.15,radius))-startPitch)*ease);
        }
        int low=(int)cursor, high=low+1;
        if (flight.markers.size()>=2) {
            Integer a=flight.markers.floor(low), b=flight.markers.higher(low);
            if (a!=null && b!=null) { low=a; high=b; }
        }
        Sample a=flight.samples.get(low), b=flight.samples.get(high);
        float f=(float)((cursor-low)/(high-low));
        if (high-low>1) f=f*f*(3-2*f);
        return new View(a.x+(b.x-a.x)*f,a.y+(b.y-a.y)*f+1.62,a.z+(b.z-a.z)*f,
            a.yaw+net.minecraft.util.Mth.wrapDegrees(b.yaw-a.yaw)*f,a.pitch+(b.pitch-a.pitch)*f);
    }

    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent e) {
        if (tab!=Tab.REPLAY || viewing==null || viewing.samples.isEmpty()) return super.keyPressed(e);
        switch (e.key()) {
            case org.lwjgl.glfw.GLFW.GLFW_KEY_M -> {
                if (!viewing.markers.add(scrub)) viewing.markers.remove(scrub);
            }
            case org.lwjgl.glfw.GLFW.GLFW_KEY_S -> {
                boolean remove=viewing.slow.contains(scrub);
                for (int i=scrub;i<Math.min(scrub+20,viewing.samples.size());i++) {
                    if (remove) viewing.slow.remove(i); else viewing.slow.add(i);
                }
            }
            case org.lwjgl.glfw.GLFW.GLFW_KEY_P -> {
                if (minecraft.level==null) return true;
                var players=minecraft.level.players();
                if (players.isEmpty()) return true;
                int next=0;
                for (int i=0;i<players.size();i++) {
                    if (players.get(i).getId()==selectedPlayer) next=(i+1)%players.size();
                }
                var focus=players.get(next);
                selectedPlayer=focus.getId();
                say("Camera subject · "+focus.getName().getString());
                return true;
            }
            case org.lwjgl.glfw.GLFW.GLFW_KEY_C, org.lwjgl.glfw.GLFW.GLFW_KEY_O,
                org.lwjgl.glfw.GLFW.GLFW_KEY_I, org.lwjgl.glfw.GLFW.GLFW_KEY_U -> {
                if (viewing.samples.size()<2) return true;
                if (minecraft.player==null || minecraft.level==null) return true;
                shot=switch (e.key()) {
                    case org.lwjgl.glfw.GLFW.GLFW_KEY_O -> Shot.ORBIT;
                    case org.lwjgl.glfw.GLFW.GLFW_KEY_I -> Shot.DOLLY_IN;
                    case org.lwjgl.glfw.GLFW.GLFW_KEY_U -> Shot.DOLLY_OUT;
                    default -> Shot.PATH;
                };
                subject=minecraft.level.getEntity(selectedPlayer) instanceof net.minecraft.world.entity.player.Player
                    ? selectedPlayer : minecraft.player.getId();
                heading=minecraft.player.getYRot();
                flight=viewing;
                cursor=0;
                speed=1;
                previousTime=System.nanoTime();
                minecraft.gui.setScreen(null);
                return true;
            }
            default -> {return super.keyPressed(e);}
        }
        try { Files.writeString(path(),GSON.toJson(viewing)); good("Timeline saved"); }
        catch (IOException ignored) {warn("Timeline changed in memory only");}
        return true;
    }
    private StudioButton saveButton;
    private StudioButton playButton;
    private StudioButton loadButton;
    private int mapX;
    private int mapY;
    private int mapW;
    private int mapH;
    private int barY;
    private String scrubLabel = "";
    private int scrubIndex = -1;

    public SessionToolsScreen(Screen parent, Tab tab) {
        super(Component.literal("Session Tools"), parent);
        this.tab = tab == null ? Tab.REPLAY : tab;
        this.viewing = savedClip;
        this.scrub = this.viewing == null || this.viewing.samples.isEmpty() ? 0 : this.viewing.samples.size() - 1;
    }

    public static void tick(Minecraft client) {
        if (client == null || client.player == null || client.level == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastSampleMs >= 1000L / REPLAY_HZ) {
            lastSampleMs = now;
            Sample sample = new Sample();
            sample.time = now;
            sample.x = client.player.getX();
            sample.y = client.player.getY();
            sample.z = client.player.getZ();
            sample.yaw = client.player.getYRot();
            sample.pitch = client.player.getXRot();
            sample.onGround = client.player.onGround();
            LIVE.add(sample);
            while (LIVE.size() > REPLAY_CAP) {
                LIVE.remove(0);
            }
        }
        if (now - lastNetMs >= 200L) {
            lastNetMs = now;
            NetSample net = new NetSample();
            net.time = now;
            net.fps = client.getFps();
            net.ping = ping(client);
            NET.add(net);
            while (NET.size() > NET_CAP) {
                NET.remove(0);
            }
        }
    }

    private static int ping(Minecraft client) {
        if (client.getConnection() == null || client.player == null) {
            return -1;
        }
        var info = client.getConnection().getPlayerInfo(client.player.getUUID());
        return info == null ? -1 : Math.max(0, info.getLatency());
    }

    @Override
    protected void init() {
        this.layoutWindow(720, 420);
        this.buildHeader("SESSION TOOLS", TAB_NAMES, this.tab.ordinal(), this::switchTab);
        this.saveButton = this.addRenderableWidget(StudioButton.themed(this.bodyX, this.bodyY, 140, StudioUi.CONTROL_H,
            "SAVE LAST 30S", false, button -> this.saveClip()));
        this.playButton = this.addRenderableWidget(StudioButton.themed(this.bodyX + 148, this.bodyY, 90, StudioUi.CONTROL_H,
            "PLAY", false, button -> this.togglePlay()));
        this.loadButton = this.addRenderableWidget(StudioButton.themed(this.bodyX + 246, this.bodyY, 90, StudioUi.CONTROL_H,
            "LOAD", false, button -> this.loadClip()));
        this.applyTabChrome();
        this.layoutMap();
    }

    private void switchTab(int index) {
        this.tab = index == 0 ? Tab.REPLAY : Tab.CONNECTION;
        this.applyTabChrome();
        this.layoutMap();
    }

    private void applyTabChrome() {
        boolean replay = this.tab == Tab.REPLAY;
        this.saveButton.visible = replay;
        this.playButton.visible = replay;
        this.loadButton.visible = replay;
        this.playButton.setLabel(this.playing ? "PAUSE" : "PLAY");
    }

    private void layoutMap() {
        this.mapX = this.bodyX;
        this.mapY = this.bodyY + StudioUi.CONTROL_H + StudioUi.PAD + 14;
        this.mapW = Math.max(120, this.bodyW);
        this.mapH = Math.max(80, this.bodyH - StudioUi.CONTROL_H - StudioUi.PAD - 40);
        this.barY = this.mapY + this.mapH + StudioUi.GAP;
    }

    @Override
    public void tick() {
        if (this.playing && this.viewing != null && !this.viewing.samples.isEmpty()) {
            double target=viewing.slow.contains(scrub)?.25:1;
            previewSpeed+=(target-previewSpeed)*-Math.expm1(-.05/.14);
            subTick+=previewSpeed*.5;
            if (subTick<1) return;
            subTick-=1;
            this.scrub = Math.min(this.viewing.samples.size() - 1, this.scrub + 1);
            if (this.scrub >= this.viewing.samples.size() - 1) {
                this.playing = false;
                this.playButton.setLabel("PLAY");
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        this.beginFrame(graphics);
        this.layoutMap();
        if (this.tab == Tab.REPLAY) {
            this.drawReplay(graphics, mouseX, mouseY);
        } else {
            this.drawConnection(graphics);
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        this.endFrame(graphics);
    }

    private void drawReplay(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        StudioUi.label(graphics, this.font, "Buffer " + LIVE.size() + "/" + REPLAY_CAP
                + (this.viewing == null ? "" : "  \u00b7  clip " + this.viewing.samples.size() + " samples"),
            this.bodyX, this.bodyY + StudioUi.CONTROL_H + 4, this.bodyW, StudioUi.muted());
        StudioUi.panel(graphics, this.mapX, this.mapY, this.mapW, this.mapH);
        graphics.fill(mapX,mapY-2,mapX+mapW*LIVE.size()/REPLAY_CAP,mapY,StudioUi.ACCENT);
        List<Sample> samples = this.viewing == null ? List.of() : this.viewing.samples;
        if (samples.isEmpty()) {
            StudioUi.label(graphics, this.font, "Save a clip to scrub position and look direction.",
                this.mapX + StudioUi.PAD, this.mapY + StudioUi.PAD, this.mapW - 16, StudioUi.muted());
            return;
        }
        double minX = samples.get(0).x;
        double maxX = minX;
        double minZ = samples.get(0).z;
        double maxZ = minZ;
        for (Sample sample : samples) {
            minX = Math.min(minX, sample.x);
            maxX = Math.max(maxX, sample.x);
            minZ = Math.min(minZ, sample.z);
            maxZ = Math.max(maxZ, sample.z);
        }
        double spanX = Math.max(8.0, maxX - minX);
        double spanZ = Math.max(8.0, maxZ - minZ);
        int prevPx = -1;
        int prevPz = -1;
        StudioUi.clip(graphics, this.mapX + 1, this.mapY + 1, this.mapW - 2, this.mapH - 2);
        for (int i = 0; i < samples.size(); i++) {
            Sample sample = samples.get(i);
            int px = this.mapX + 12 + (int) (((sample.x - minX) / spanX) * (this.mapW - 24));
            int pz = this.mapY + 12 + (int) (((sample.z - minZ) / spanZ) * (this.mapH - 40));
            int color = i == this.scrub ? StudioUi.ACCENT : 0xFF4A6578;
            graphics.fill(px - 1, pz - 1, px + 2, pz + 2, color);
            if (prevPx >= 0) {
                drawLine(graphics, prevPx, prevPz, px, pz, 0x664A6578);
            }
            prevPx = px;
            prevPz = pz;
        }
        StudioUi.unclip(graphics);
        Sample current = samples.get(Math.max(0, Math.min(this.scrub, samples.size() - 1)));
        if (this.scrubIndex != this.scrub) {
            this.scrubIndex = this.scrub;
            this.scrubLabel = String.format(Locale.ROOT, "t=%d  xyz=%.1f %.1f %.1f  look=%.0f/%.0f",
                this.scrub, current.x, current.y, current.z, current.yaw, current.pitch);
        }
        StudioUi.label(graphics, this.font, this.scrubLabel, this.mapX + StudioUi.PAD, this.mapY + this.mapH - 14,
            this.mapW - 16, StudioUi.bodyInk());
        graphics.fill(this.mapX, this.barY, this.mapX + this.mapW, this.barY + 10, 0xFF1A2430);
        for (int i=0;i<samples.size();i++) {
            int x=mapX+Math.round(i*(mapW-4f)/Math.max(1,samples.size()-1));
            if (viewing.slow.contains(i)) graphics.fill(x,barY+6,x+Math.max(2,mapW/samples.size()+1),barY+10,StudioUi.WARN);
            if (viewing.markers.contains(i)) graphics.fill(x,barY-2,x+2,barY+10,StudioUi.OK);
        }
        StudioUi.label(graphics,font,"M mark · S slow · C path · P player · O orbit · I/U dolly · Esc stop",mapX,barY+14,mapW,StudioUi.MUTED);
        int knob = this.mapX + (int) ((this.scrub / (float) Math.max(1, samples.size() - 1)) * (this.mapW - 4));
        graphics.fill(knob, this.barY - 2, knob + 4, this.barY + 12, StudioUi.ACCENT);
        if (StudioUi.inside(mouseX, mouseY, this.mapX, this.barY - 4, this.mapW, 18)) {
            // hover affordance only
        }
    }

    private void drawConnection(GuiGraphicsExtractor graphics) {
        StudioUi.label(graphics, this.font, "Measured ping and FPS only. Packet loss is not claimed.",
            this.bodyX, this.bodyY + 4, this.bodyW, StudioUi.muted());
        int graphX = this.bodyX;
        int graphY = this.bodyY + 20;
        int graphW = this.bodyW;
        int graphH = Math.max(80, this.bodyH - 24);
        StudioUi.panel(graphics, graphX, graphY, graphW, graphH);
        if (NET.isEmpty()) {
            StudioUi.label(graphics, this.font, "Collecting samples\u2026", graphX + StudioUi.PAD, graphY + StudioUi.PAD,
                graphW - 16, StudioUi.muted());
            return;
        }
        int maxPing = 1;
        int maxFps = 1;
        for (NetSample sample : NET) {
            maxPing = Math.max(maxPing, Math.max(0, sample.ping));
            maxFps = Math.max(maxFps, Math.max(1, sample.fps));
        }
        int mid = graphY + graphH / 2;
        StudioUi.label(graphics, this.font, "PING", graphX + 10, graphY + 8, 80, StudioUi.danger());
        StudioUi.label(graphics, this.font, "FPS", graphX + 10, mid + 8, 80, StudioUi.ACCENT);
        StudioUi.clip(graphics, graphX + 1, graphY + 1, graphW - 2, graphH - 2);
        drawSeries(graphics, NET, graphX + 8, graphY + 24, graphW - 16, graphH / 2 - 36, maxPing, true);
        drawSeries(graphics, NET, graphX + 8, mid + 24, graphW - 16, graphH / 2 - 36, maxFps, false);
        StudioUi.unclip(graphics);
        NetSample latest = NET.get(NET.size() - 1);
        StudioUi.label(graphics, this.font, "now  ping " + (latest.ping < 0 ? "--" : latest.ping + "ms")
                + "  fps " + latest.fps,
            graphX + StudioUi.PAD, graphY + graphH - 14, graphW - 16, StudioUi.bodyInk());
    }

    private static void drawSeries(GuiGraphicsExtractor graphics, List<NetSample> samples,
                                   int x, int y, int width, int height, int max, boolean ping) {
        if (samples.size() < 2 || width <= 0 || height <= 0) {
            return;
        }
        int prevX = -1;
        int prevY = -1;
        for (int i = 0; i < samples.size(); i++) {
            NetSample sample = samples.get(i);
            int value = ping ? Math.max(0, sample.ping) : Math.max(0, sample.fps);
            int px = x + (int) ((i / (float) (samples.size() - 1)) * width);
            int py = y + height - (int) ((value / (float) max) * height);
            int color = ping ? StudioUi.DANGER : StudioUi.ACCENT;
            if (prevX >= 0) {
                drawLine(graphics, prevX, prevY, px, py, color);
            }
            prevX = px;
            prevY = py;
        }
    }

    private static void drawLine(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int color) {
        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int err = dx - dy;
        int x = x0;
        int y = y0;
        while (true) {
            graphics.fill(x, y, x + 1, y + 1, color);
            if (x == x1 && y == y1) {
                break;
            }
            int e2 = 2 * err;
            if (e2 > -dy) {
                err -= dy;
                x += sx;
            }
            if (e2 < dx) {
                err += dx;
                y += sy;
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && this.tab == Tab.REPLAY && this.viewing != null && !this.viewing.samples.isEmpty()
            && StudioUi.inside(event.x(), event.y(), this.mapX, this.barY - 4, this.mapW, 18)) {
            float t = ((float) event.x() - this.mapX) / (float) Math.max(1, this.mapW);
            this.scrub = Math.max(0, Math.min(this.viewing.samples.size() - 1,
                Math.round(t * (this.viewing.samples.size() - 1))));
            this.playing = false;
            this.playButton.setLabel("PLAY");
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private double previewSpeed=1;
    private void togglePlay() {
        if (this.viewing == null || this.viewing.samples.isEmpty()) {
            this.warn("No clip loaded");
            return;
        }
        this.playing = !this.playing;
        subTick=0;
        previewSpeed=1;
        if (this.playing && this.scrub >= this.viewing.samples.size() - 1) {
            this.scrub = 0;
        }
        this.playButton.setLabel(this.playing ? "PAUSE" : "PLAY");
    }

    private void saveClip() {
        if (LIVE.isEmpty()) {
            this.warn("Nothing buffered yet");
            return;
        }
        ReplayClip clip = new ReplayClip();
        clip.savedAt = System.currentTimeMillis();
        clip.samples = new ArrayList<>(LIVE);
        savedClip = clip;
        this.viewing = clip;
        this.scrub = clip.samples.size() - 1;
        try {
            Path path = path();
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(clip));
            this.good("Saved " + clip.samples.size() + " samples");
            Notice.show("Session replay saved");
        } catch (IOException ignored) {
            this.say("Saved in memory only");
        }
    }

    private void loadClip() {
        Path path = path();
        if (!Files.isRegularFile(path)) {
            if (savedClip != null) {
                this.viewing = savedClip;
                this.scrub = Math.max(0, this.viewing.samples.size() - 1);
                this.say("Loaded memory clip");
            } else {
                this.warn("No saved clip");
            }
            return;
        }
        try {
            ReplayClip clip = GSON.fromJson(Files.readString(path), ReplayClip.class);
            if (clip == null || clip.samples == null || clip.samples.isEmpty() || clip.markers==null || clip.slow==null || clip.samples.size()>REPLAY_CAP || clip.markers.stream().anyMatch(i->i<0 || i>=clip.samples.size())) {
                this.warn("Clip empty");
                return;
            }
            savedClip = clip;
            this.viewing = clip;
            this.scrub = clip.samples.size() - 1;
            this.good("Loaded " + clip.samples.size() + " samples");
        } catch (RuntimeException | IOException ignored) {
            this.warn("Could not load clip");
        }
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("lon-session-replay.json");
    }

    /** Optional world overlay for the currently scrubbed sample. */
    public static Vec3 ghostPosition() {
        if (savedClip == null || savedClip.samples.isEmpty()) {
            return null;
        }
        return null;
    }

    private static final class Sample {
        private long time;
        private double x;
        private double y;
        private double z;
        private float yaw;
        private float pitch;
        private boolean onGround;
    }

    private static final class NetSample {
        private long time;
        private int ping;
        private int fps;
    }

    private static final class ReplayClip {
        private long savedAt;
        private java.util.TreeSet<Integer> markers=new java.util.TreeSet<>();
        private java.util.HashSet<Integer> slow=new java.util.HashSet<>();
        private List<Sample> samples = new ArrayList<>();
    }
}
