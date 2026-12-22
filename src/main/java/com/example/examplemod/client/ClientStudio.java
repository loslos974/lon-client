package com.example.examplemod.client;

import com.example.examplemod.client.module.Module;
import com.example.examplemod.client.module.ModuleManager;
import com.example.examplemod.client.module.ToolModule;
import com.example.examplemod.client.module.VisualOptions;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import java.nio.file.Files;
import java.util.*;


public final class ClientStudio {
    public static final class Effects extends Module implements VisualOptions {
        final Option cross = flag("spread", "Dynamic HUD crosshair");
        final Option bar = flag("hotbar", "Hotbar bounce");
        final Option slots = flag("slots", "Inventory motion");
        final Option steps = flag("steps", "Footprints");
        final Option island = flag("island", "Dynamic Island");
        final Option music = Option.choice("studio_music", "Windows Spotify", 0, "Off", "On");
        final Option blur = Option.slider("studio_motion", "Motion blur %", 0, 100, 5, 0);
        final Option movement = Option.choice("studio_movement","Sprint, jump & landing",0,"Off","Subtle","Strong");
        final Option recoil = Option.choice("studio_recoil","Item recoil",0,"Off","Subtle","Strong");
        final Option hits = flag("hits","Hit confirmation");
        final Option danger = flag("danger","Damage direction & danger");
        final Option burst = flag("burst","Totem burst");
        final Option placement = Option.choice("studio_placement","Placement",0,"Off","Pulse","Preview + pulse");
        final Option icons = flag("icons","3D notice icons");
        final List<Option> controls = List.of(cross,bar,slots,steps,island,music,blur,movement,recoil,hits,danger,burst,placement,icons);

        Effects() {
            super("MOTION STUDIO", -1, Category.VISUAL);
            reload();
        }
        public void reload() { super.setEnabled(Boolean.parseBoolean(getSavedSetting("motion_enabled"))); }
        @Override public void setEnabled(boolean on) {
            super.setEnabled(on);
            saveSetting("motion_enabled", Boolean.toString(on));
        }
        @Override public void toggle() { setEnabled(!isEnabled()); announceToggle(); }
        private Option flag(String id, String name) {
            return Option.choice("studio_" + id, name, 1, "Off", "On");
        }
        boolean active(Option option) { return isEnabled() && option.index() != 0; }
        public List<Option> visualOptions() { return controls; }
        public String panelNote() { return "Use HUD for crosshair shapes and Spotify for playback controls."; }
    }

    public static final Effects FX = new Effects();
    static final Deque<String> notices = new ArrayDeque<>(), health = new ArrayDeque<>();
    static final List<Deque<String>> chat = List.of(new ArrayDeque<>(), new ArrayDeque<>(), new ArrayDeque<>());
    static final Deque<ItemStack[]> inventory = new ArrayDeque<>();
    static List<String> death = List.of();
    static final Properties servers = new Properties();
    static final java.nio.file.Path file = FabricLoader.getInstance().getConfigDir().resolve("lon-server-profiles.properties");
    static final Map<String,Double> times = new HashMap<>();
    static boolean profiling;
    static volatile long noticeAt;
    static volatile String latest = "";
    private static float hp = -1;
    private static int tick;
    static final ToolModule wheel = new ToolModule("RADIAL MENU", -1, Module.Category.MISC) {
        public Screen createScreen(Screen parent) { return new FavoriteWheel(parent, this); }
        public String panelNote() { return "Star modules in FAVS. Bind and hold, aim, release. Scroll for pages."; }
    };

    static final Map<Module,DeskScreen.Page> pages = new IdentityHashMap<>();
    public static void register(List<Module> list) {
        list.add(FX);
        list.add(wheel);
        pages.put(wheel, DeskScreen.Page.WHEEL);
        for (DeskScreen.Page page : DeskScreen.Page.values()) {
            if (page==DeskScreen.Page.WHEEL) continue;
            list.add(new ToolModule(page.title, -1, Module.Category.MISC) {
                public Screen createScreen(Screen parent) { return new DeskScreen(parent, page); }
                public String panelNote() { return page.help; }
            });
            pages.put(list.getLast(), page);
        }
    }

    static void start() {
        StudioTheme.reload();
        if (Files.exists(file)) try (var in = Files.newInputStream(file)) { servers.load(in); }
        catch (java.io.IOException e) { Notice.show("Cannot read server profiles"); }
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, type, time) -> message(message.getString(), 0));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) message(message.getString(), 2);
        });
    }

    static String server() {
        var entry = Minecraft.getInstance().getCurrentServer();
        return entry == null ? "" : entry.ip.toLowerCase(Locale.ROOT);
    }

    static void join() {
        String name = servers.getProperty(server());
        if (name != null) Notice.show(ClientProfiles.load(name) ? "Loaded " + name : "Missing profile " + name);
    }

    static void disconnect() {
        chat.forEach(Deque::clear);
        inventory.clear();
        health.clear();
        death = List.of();
        hp = -1;
        MotionHud.reset();
        ActionMotion.reset();
        DeskScreen.filter=DeskScreen.framing=0;
        DeskScreen.focus=false;
        SessionToolsScreen.resetReplay();
        Spotify.stop();
    }

    static void message(String text, int kind) {
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("whispers") || lower.contains(" -> ") || lower.startsWith("[pm]") || lower.startsWith("[msg]")) kind = 1;
        push(chat.get(kind), text, 150);
    }

    static void push(Deque<String> log, String text, int max) {
        log.addFirst(text);
        if (log.size() > max) log.removeLast();
    }

    static synchronized void record(String text) {
        latest = text;
        noticeAt = System.nanoTime();
        push(notices, java.time.LocalTime.now().withNano(0) + "   " + text, 100);
    }

    static synchronized List<String> history() { return List.copyOf(notices); }

    static void tick(Minecraft mc) {
        var p = mc.player;
        if (p == null) return;
        ActionMotion.tick(mc);
        Spotify.tick(FX.active(FX.music));
        float now = p.getHealth() + p.getAbsorptionAmount();
        if (hp != now) {
            if (hp <= 0 && now > 0) health.clear();
            var source = p.getLastDamageSource();
            String event = hp < 0 ? "Joined" : now > hp ? "Recovered" : source == null ? "Damage" : source.getMsgId();
            push(health, java.time.LocalTime.now().withNano(0) + "   " + event + "   " + Math.round(now*10)/10f
                + " HP   " + p.blockPosition().toShortString(), 24);
            if (p.isDeadOrDying()) { death = List.copyOf(health); Notice.show("Death recap saved"); }
            hp = now;
        }
        if (++tick % 10 != 0) return;
        ModuleManager.COSMETICS.checkCrowd(mc);
        var inv = p.getInventory();
        ItemStack[] last = inventory.peek();
        for (int i=0; i<36; i++) {
            if (last != null && ItemStack.matches(last[i], inv.getItem(i))) continue;
            ItemStack[] snapshot = new ItemStack[36];
            for (int j=0; j<36; j++) snapshot[j] = inv.getItem(j).copy();
            inventory.addFirst(snapshot);
            if (inventory.size()>40) inventory.removeLast();
            break;
        }
    }

    static long begin() { return profiling ? System.nanoTime() : 0; }
    static void end(Module module, long start) {
        if (start != 0) times.merge(module.getName(), (System.nanoTime()-start)/1000d, (a,b)->a*.92+b*.08);
    }
}
