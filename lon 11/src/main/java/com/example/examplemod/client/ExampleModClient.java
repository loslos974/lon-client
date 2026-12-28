package com.example.examplemod.client;

import com.example.examplemod.client.module.Module;
import com.example.examplemod.client.module.MaceActions;
import com.example.examplemod.client.render.UiRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.lwjgl.glfw.GLFW;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import static com.example.examplemod.client.module.ModuleManager.*;

public final class ExampleModClient implements ClientModInitializer {
    public static ExampleModClient instance;
    public final ClientProfiles config = new ClientProfiles(FabricLoader.getInstance().getConfigDir().resolve("lon11.properties"));
    public final com.example.examplemod.client.module.AutoInventoryTotemModule invTotem=new com.example.examplemod.client.module.AutoInventoryTotemModule();
    public final com.example.examplemod.client.module.CrystalMacroModule crystal=new com.example.examplemod.client.module.CrystalMacroModule();
    public final Notebook notes = new Notebook();
    public final ViewControl view = new ViewControl();
    private final com.example.examplemod.client.module.SurvivalFlyModule flight = new com.example.examplemod.client.module.SurvivalFlyModule();
    private final Mining mining = new Mining();
    private final com.example.examplemod.client.module.AutoTrapModule trap = new com.example.examplemod.client.module.AutoTrapModule();
    private final AuctionFlip auctions=new AuctionFlip();
    public final SiteWork site=new SiteWork();
    public final LocalEffects effects=new LocalEffects();
    public final DuelControl duel=new DuelControl(this);
    public final com.example.examplemod.client.module.anubis.SingleAnchorMacroModule anchor=
            new com.example.examplemod.client.module.anubis.SingleAnchorMacroModule();
    public final SilentAim silent=new SilentAim(this);
    private final PearlWarning incoming=new PearlWarning();
    public final Combat combat = new Combat(config);
    public final InventoryTools inventory = new InventoryTools(this);
    public final HandActions hands = new HandActions(this);
    public final FightStats fights=new FightStats();
    public final Hud hud = new Hud(this);
    private final boolean[] pressed = new boolean[Module.mouseBind(GLFW.GLFW_MOUSE_BUTTON_LAST) + 1];
    private UiRenderer renderer;
    private KeyMapping menuKey;
    private LocalPlayer lastPlayer;
    private Object lastLevel;

    @Override public void onInitializeClient() {
        config.load();
        ItemDetails.register();
        notes.register();
        auctions.register(); auctions.registerListing();
        var hunger = new com.example.examplemod.client.module.AntiHungerModule();
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(hunger::serverTick);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(hunger::closed);
        instance = this;
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("lon", "main"));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.lon.menu", GLFW.GLFW_KEY_RIGHT_ALT, category));
        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> {
            ui();
            LoggerFactory.getLogger("Lon 11").info("Lon 11 ready with {} modules for Fabric 1.21.11", MODULES.size());
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
            notes.save();
            config.flush();
            if (renderer != null) { renderer.close(); renderer = null; }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> {reset(); fights.forgetDeath();});
        ClientTickEvents.START_CLIENT_TICK.register(this::tick);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player != null && mc.level != null && !mc.isPaused()) hud.tick(mc);
            config.tick();
        });
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!level.isClientSide() || player != Minecraft.getInstance().player) return InteractionResult.PASS;
            if (combat.protectedPlayer(entity)) return InteractionResult.FAIL;
            if (entity instanceof LivingEntity living) combat.onAttack(Minecraft.getInstance(), living);
            return InteractionResult.PASS;
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("lon", "pvp"), hud::render);
    }

    public UiRenderer ui() {
        if (renderer == null) renderer = new UiRenderer();
        return renderer;
    }
    public void notice(String text) { if (NOTICES.isEnabled()) hud.notice(text); }

    public static boolean playing(Minecraft mc) {
        return mc.player != null && mc.level != null && mc.gameMode != null && mc.screen == null
            && mc.getOverlay() == null && !mc.isPaused() && mc.isWindowActive() && mc.player.isAlive() && !mc.player.isSpectator();
    }

    public void key(int code) {
        if (code >= 0 && code < pressed.length && playing(Minecraft.getInstance())) pressed[code] = true;
    }
    public boolean mouse(int button) {
        Minecraft mc = Minecraft.getInstance();
        if (!playing(mc)) return false;
        hud.click(button);
        int bind = Module.mouseBind(button);
        key(bind);
        if (button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE && FRIEND_GUARD.isEnabled() && FRIEND_GUARD.on("Middle click")
                && Combat.underCursor(mc) instanceof Player player) {
            for (Module m : MODULES) if (m.getKeyCode() == bind) return false;
            String name = player.getName().getString();
            boolean added = config.toggleFriend(player.getUUID(), name);
            notice((added ? "Protected " : "Removed ") + name);
            return true;
        }
        return false;
    }

    public boolean handsAvailable() {
        return !anchor.active() && !view.detached && !hands.busy() && !crystal.active() && !trap.active() && !invTotem.wantsHotbar();
    }

    private final Toolbelt tools=new Toolbelt();
    public final FieldDisplay field=new FieldDisplay();
    private void tick(Minecraft mc) {
        if (lastPlayer != mc.player || lastLevel != mc.level) {
            reset();
            lastPlayer = mc.player;
            lastLevel = mc.level;
        }
        effects.tick(mc);
        tools.observe(mc);
        field.tick(mc);
        incoming.tick(mc);
        auctions.tick(mc);
        while (menuKey.consumeClick()) {
            if (mc.screen == null && mc.level != null && mc.player != null) mc.setScreen(new ClickGuiScreen(this));
        }
        boolean canPlay = playing(mc);
        Module requested = null;
        for (int i = 0; i < MODULES.size(); i++) {
            Module m = MODULES.get(i);
            if (m.mode == Module.Mode.HOLD) {
                m.setHeld(canPlay && m.isKeyDown(mc.getWindow()));
                continue;
            }
            int key = m.getKeyCode();
            if (canPlay && key >= 0 && pressed[key]) {
                if (m.mode == Module.Mode.ACTION) {
                    if (m.isEnabled()) requested = m;
                    else notice(m.name + " disabled");
                } else {
                    toggle(m);
                    config.changed();
                    notice(m.name + (m.isEnabled() ? " enabled" : " disabled"));
                }
            }
        }
        Arrays.fill(pressed, false);
        notes.tick(mc);
        if(requested==INSPECT){Studio.inspect(mc);requested=null;}
        if(requested==RULER){field.measure(mc);requested=null;}
        if(requested!=null && Notebook.tool(requested)) {
            notes.open(requested);
            requested=null;canPlay=false;
        }
        flight.tick(mc);
        view.tick(mc, canPlay);
        if(requested==SNAP) {
            mc.keyboardHandler.setClipboard(mc.player.blockPosition().toShortString().replace(",",""));
            notice("Coordinates copied");
            requested=null;
        }
        canPlay &= !view.detached;
        if (!MaceActions.busy() && !hands.busy() && (canPlay || invTotem.wantsHotbar() || mc.screen instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen)) {
            invTotem.tick(mc);
            canPlay=playing(mc) && !view.detached;
        }
        boolean arranging=inventory.kitTick(mc,handsAvailable() && !MaceActions.busy());
        boolean working=AREA.isActive() || BUILDER.isActive() || VEIN.isActive() || BED_DEFEND.isActive();
        if(tools.act(mc,requested,canPlay && !arranging && handsAvailable() && !MaceActions.busy() && !site.mining(),working)){
            if(Bridge.active())Bridge.clear();
            silent.reset();combat.suspend();return;
        }
        if(requested==PICK_BLOCK)requested=null;
        if(Bridge.tick(mc,canPlay && !view.detached && requested==null && !arranging && handsAvailable()
                && !MaceActions.busy() && !working && !site.mining())){
            silent.reset();
            combat.suspend();
            return;
        }
        if (!canPlay || requested!=null || arranging || working) silent.reset();
        else silent.update(mc,false);
        if (!canPlay) {
            if(anchor.active())anchor.cancel();
            site.reset(mc);
            MaceActions.tick(mc, !arranging && handsAvailable() && mc.screen instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen);
            if (mc.player != null) { mining.tick(mc,false); trap.restore(mc); }
            if (crystal.active()) crystal.stop(mc);
            hands.abort(mc, mc.player != null && mc.player.isAlive());
            combat.suspend();
            return;
        }
        boolean anchors=ANCHOR_MACRO.isEnabled() || DOUBLE_ANCHOR.isEnabled() || SAFE_ANCHOR.isEnabled();
        if (!anchors && anchor.active())anchor.cancel();
        if (anchors && (anchor.active() || requested==null && handsAvailable() && !MaceActions.busy())) {
            boolean running=anchor.active();
            anchor.tickMacro();
            if(running || anchor.active()){silent.endMaceTurn();combat.suspend();return;}
        }
        if (requested==DIVE_BOMB) {
            MaceActions.requestDive();
            requested=null;
        }
        if (site.tick(mc,requested==null && handsAvailable() && !MaceActions.busy() && !mc.player.isUsingItem() && !mc.options.keyUse.isDown())) {silent.endMaceTurn();combat.suspend();return;}
        if (defense.tick(mc,requested==null && handsAvailable() && !MaceActions.busy())) {
            silent.endMaceTurn(); combat.suspend();return;
        }
        if (flightKit.tick(mc,requested==null && handsAvailable() && !MaceActions.busy() && !crystal.active())) {
            combat.suspend();
            return;
        }
        if (MaceActions.tick(mc, requested==null && handsAvailable())) {
            combat.suspend();
            return;
        }
        boolean free = requested == null && !hands.busy() && !crystal.active() && !mc.options.keyUse.isDown() && !mc.player.isUsingItem();
        boolean canTrap = TRAP.isEnabled() && free && !mc.options.keyAttack.isDown() && InventoryTools.ready(mc.player);
        if (!canTrap && trap.active()) trap.restore(mc);
        if (mining.tick(mc,free) || canTrap && trap.tick(mc)) { combat.suspend(); return; }
        if(!hands.busy() && requested==null)crystal.tick(mc);
        else if(crystal.active())crystal.stop(mc);
        boolean handBusy = crystal.active() || hands.tick(mc, requested);
        combat.tick(mc, handBusy || duel.tick(mc,!handBusy));
    }
    private final FlightKit flightKit=new FlightKit();
    private final AirDefense defense=new AirDefense();
    void requestGlide(net.minecraft.client.player.LocalPlayer player){ defense.glide(player); }
    public boolean chargingTrident(Minecraft mc) { return flightKit.holding(mc) || defense.holding(mc); }
    public void frame(Minecraft mc) {
        boolean active = playing(mc) && !view.detached;
        if (active) hands.frame(mc);
        duel.frame(mc);
        combat.frame(mc, active && !Bridge.active() && !silent.locked() && !duel.tracking(mc) && !trap.active() && !hands.busy() && !crystal.active());
    }
    private void reset() {
        tools.clear();field.clear();
        site.reset(Minecraft.getInstance());
        Bridge.clear();anchor.clear();silent.reset();duel.reset();effects.reset();auctions.reset();
        incoming.reset();
        MaceActions.reset(); fights.reset();
        notes.reset(); view.clear(); flight.restore();
        mining.clear(); trap.clear();
        invTotem.reset(); crystal.clear(); com.example.examplemod.client.module.macro.MacroCombat.reset();
        hands.clear(); combat.clear(); inventory.clear(); hud.clear();
        Arrays.fill(pressed, false);
        lastPlayer = null; lastLevel = null;
    }
}
