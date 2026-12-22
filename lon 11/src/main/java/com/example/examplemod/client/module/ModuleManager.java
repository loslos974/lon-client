package com.example.examplemod.client.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.lwjgl.glfw.GLFW;

import static com.example.examplemod.client.module.Module.Category.*;
import static com.example.examplemod.client.module.Setting.*;

/** A deliberately small replacement for the 26.2 registry. Order is also the ClickGUI order. */
public final class ModuleManager {
    private ModuleManager() {}
    private static final List<Module> entries = new ArrayList<>();
    public static final List<Module> MODULES = Collections.unmodifiableList(entries);

    private static Module add(Module.Category category, String name, String desc, boolean enabled, Setting... settings) {
        return register(new Module(category, name, desc, enabled, Module.Mode.TOGGLE, -1, settings));
    }
    private static Module action(Module.Category category, String name, String desc, int key, Setting... settings) {
        return register(new Module(category, name, desc, true, Module.Mode.ACTION, key, settings));
    }
    private static Module hold(Module.Category category, String name, String desc, int key, Setting... settings) {
        return register(new Module(category, name, desc, true, Module.Mode.HOLD, key, settings));
    }
    private static Module register(Module module) {
        if (entries.stream().anyMatch(m -> m.id.equals(module.id))) throw new IllegalArgumentException(module.id);
        entries.add(module);
        return module;
    }

    public static final Module AIM_ASSIST = add(COMBAT, "Aim Assist", "Gently turn toward a visible opponent within your field of view.", false,
        range("Range", 35, 20, 60, 1, "dm"), range("Field of view", 48, 8, 120, 2, "°"),
        range("Turn speed", 100, 10, 360, 5, "°/s"), flag("Hold attack", true), flag("Weapons only", true),
        flag("Vertical aim", true), flag("Hostile mobs", false));
    public static final Module AIM_V2 = add(COMBAT,"Aim Assist V2","Follow your mouse toward a visible player. Pauses after 150 ms of idle input.",false,
        range("Range",40,30,60,1,"dm"),range("Field of view",60,10,180,5,"°"),range("Speed",60,10,180,5,"°/s"),flag("Weapons only",true),flag("Vertical",true));
    public static final Module TRIGGER_V2 = add(COMBAT,"Trigger Bot V2","Attack the selected target types after a reaction delay and full weapon cooldown.",false,
        range("Reaction",3,0,10,1," ticks"),choice("Critical hits",1,"Off","Smart","Only"),flag("Hold attack",false),flag("Players",true),flag("Hostile mobs",false),flag("Invisible",false),flag("Weapons only",true));
    public static final Module CRYSTAL_MACRO = add(COMBAT,"Crystal Macro","Hold Use to place obsidian and cycle crystals at your crosshair. Release to return.",false,
        range("Break delay",0,0,10,1," ticks"),range("Place delay",0,0,10,1," ticks"),flag("Auto obsidian",true),
        range("Obsidian delay",2,0,10,1," ticks"),flag("Switch back",true),range("Max self damage",8,0,20,1," HP"),flag("Human pace",true));
    public static final Module INVENTORY_TOTEM = add(COMBAT,"Auto Inventory Totem","Open your inventory to refill an empty offhand. Wait for confirmation before closing.",false,
        range("Delay",3,1,10,1," ticks"),flag("Hotbar totems",false),flag("Close after refill",true));
    public static final Module TRIGGER_BOT = add(COMBAT, "Trigger Bot", "Strike a target under your crosshair when your weapon is ready.", false,
        range("Reaction", 2, 0, 10, 1, " ticks"), choice("Critical hits", 1, "Off", "Smart", "Only"),
        flag("Hold attack", false), flag("Weapons only", true), flag("Hostile mobs", false));
    public static final Module KILL_AURA = add(COMBAT, "Kill Aura", "Face a nearby target and attack on contact with a charged weapon.", false,
        range("Range", 30, 15, 45, 1, "dm"), range("Field of view", 120, 10, 360, 5, "°"),
        range("Turn speed", 360, 60, 900, 15, "°/s"), choice("Priority", 0, "Closest", "Health", "Crosshair"),
        choice("Critical hits", 1, "Off", "Smart", "Only"), flag("Weapons only", true), flag("Hostile mobs", false));
    public static final Module SHIELD_BREAKER = add(COMBAT, "Shield Breaker", "Select a hotbar axe and strike a raised shield.", false,
        flag("Hold attack", true), flag("Switch back", true));
    public static final Module MACE_SWAP = add(COMBAT, "Mace Swap", "Equip your mace for a falling attack and switch back after impact.", false,
        range("Fall distance", 15, 5, 80, 5, "dm"), flag("Hold attack", true), flag("Switch back", true));
    public static final Module W_TAP = add(COMBAT, "W Tap", "Briefly release forward movement after a melee attack.", false,
        range("Release", 1, 1, 4, 1, " ticks"), flag("Players only", true));
    public static final Module JUMP_RESET = add(COMBAT, "Jump Reset", "Jump on a grounded hit to time your knockback reset.", false,
        range("Chance", 100, 5, 100, 5, "%"), flag("Moving only", false));
    public static final Module AUTO_CLICKER = add(COMBAT, "Auto Clicker", "Repeat normal attacks while holding the attack button.", false,
        range("Clicks per second", 9, 1, 20, 1, ""), flag("Wait for cooldown", false), flag("Weapons only", true));
    public static final Module CRYSTAL_AURA = add(COMBAT, "Crystal Aura", "Place and break crystals on the obsidian or bedrock you aim at.", false,
        flag("Hold use", true), range("Delay", 2, 1, 8, 1, " ticks"), range("Minimum health", 12, 0, 20, 1, " HP"), flag("Switch back", true));
    public static final Module ANCHOR_AURA = add(COMBAT, "Anchor Aura", "Place, charge and detonate an anchor at the aimed block outside the Nether.", false,
        flag("Hold use", true), range("Delay", 2, 1, 8, 1, " ticks"), range("Minimum health", 12, 0, 20, 1, " HP"), flag("Switch back", true));
    public static final Module FRIEND_GUARD = add(COMBAT, "Friend Guard", "Middle-click a player to protect them from direct attacks.", true,
        flag("Middle click", true), flag("Protect teammates", true));
    public static final Module ANTI_BOT = add(COMBAT, "Anti Bot", "Skip missing player-list entries and invisible automatic targets.", true,
        flag("Check player list", true), flag("Skip invisible", true));

    public static final Module AUTO_TOTEM = add(KIT, "Auto Totem", "Equip an offhand totem automatically from the inventory or hotbar.", false,
        choice("Mode", 0, "Smart", "Always"), range("Health", 14, 1, 20, 1, " HP"), flag("Include absorption", true),
        flag("Fall danger", true), flag("Nearby crystals", true), flag("Restore offhand", true));
    public static final Module KEY_PEARL = action(KIT, "Key Pearl", "Throw a hotbar pearl with one press.", Module.mouseBind(3), flag("Switch back", true));
    public static final Module KEY_WIND = action(KIT, "Wind Charge", "Throw a wind charge from your hotbar.", -1, flag("Switch back", true));
    public static final Module PEARL_CATCH = action(KIT, "Pearl Catch", "Look up, throw a pearl, then follow it with a wind charge.", -1,
        range("Delay", 2, 1, 6, 1, " ticks"), flag("Switch back", true));

    public static final Module ANCHOR_MACRO = action(KIT, "Anchor Macro", "Run one anchor sequence at your crosshair outside the Nether.", -1,
        range("Delay", 2, 1, 8, 1, " ticks"), flag("Switch back", true));
    public static final Module LUNGE_SWAP = action(KIT, "Lunge Swap", "Equip a spear, attack once and return to your previous slot.", GLFW.GLFW_KEY_H,
        flag("Switch back", true));
    public static final Module ELYTRA_SWAP = action(KIT, "Elytra Swap", "Swap between chest armor and elytra using the chest equipment slot.", -1);
    public static final Module AUTO_POT = add(KIT, "Auto Pot", "Look down and splash a hotbar healing potion at low health.", false,
        range("Health", 10, 1, 20, 1, " HP"), flag("Ground only", true), flag("Switch back", true));
    public static final Module POT_REFILL = add(KIT, "Pot Refill", "Refill empty hotbar slots with splash healing potions.", false,
        range("Keep ready", 2, 1, 6, 1, ""), range("Delay", 5, 2, 20, 1, " ticks"));
    public static final Module AUTO_EAT = add(KIT, "Auto Eat", "Eat hotbar food at low hunger. Moving the selection interrupts eating.", false,
        range("Hunger", 14, 1, 19, 1, ""), flag("Allow golden apples", false), flag("Switch back", true));
    public static final Module FAST_XP = hold(KIT, "XP Bottles", "Hold the bind to throw experience bottles at your feet.", -1,
        range("Delay", 2, 1, 8, 1, " ticks"), flag("Switch back", true));
    public static final Module DROP_GUARD = add(KIT, "Drop Guard", "Prevent dropping protected items from your hand with the drop key.", false,
        flag("Weapons", true), flag("Totems", true), flag("Tools", true), flag("Require sneak", true));

    public static final Module AUTO_SPRINT = add(MOVEMENT, "Auto Sprint", "Sprint while moving forward when vanilla sprint conditions allow.", false);
    public static final Module SAFE_WALK = add(MOVEMENT, "Safe Walk", "Stop at block edges while walking on the ground.", false,
        flag("Blocks in hand", false));
    public static final Module AUTO_JUMP = add(MOVEMENT, "Auto Jump", "Keep jumping while moving on solid ground.", false,
        flag("Sprinting only", true));
    public static final Module TOGGLE_SNEAK = add(MOVEMENT, "Toggle Sneak", "Stay crouched until you switch this module off.", false);
    public static final Module INVENTORY_MOVE = add(MOVEMENT, "Inventory Move", "Move and jump in the survival inventory while search is inactive.", false);

    public static final Module ZOOM = hold(VISUAL, "Zoom", "Hold to zoom smoothly. Scroll while zooming to change strength.", GLFW.GLFW_KEY_C,
        range("Magnification", 3, 2, 12, 1, "x"));
    public static final Module LOW_FIRE = add(VISUAL, "Low Fire", "Lower the first-person fire overlay to keep the fight visible.", true,
        range("Lower by", 55, 10, 90, 5, "%"));
    public static final Module SMALL_SHIELD = add(VISUAL, "Small Shield", "Reduce the first-person shield model.", true,
        range("Size", 75, 40, 95, 5, "%"), flag("Keep blocking size", true));
    public static final Module SMALL_TOTEM = add(VISUAL, "Small Totem", "Reduce the first-person totem model.", true,
        range("Size", 75, 40, 95, 5, "%"));
    public static final Module HURT_CAM = add(VISUAL, "No Hurt Cam", "Keep the camera steady when you take damage.", false);
    public static final Module NO_POP = add(VISUAL, "No Totem Flash", "Hide the full-screen totem activation animation.", false);
    public static final Module ENTITY_ESP = add(VISUAL, "Player Outline", "Outline nearby players. Friends and teammates use a separate color.", false,
        range("Range", 48, 8, 96, 4, " m"), flag("Show friends", true));
    public static final Module TRAJECTORY = add(VISUAL, "Trajectory", "Preview the flight of pearls, potions, arrows and other projectiles.", false,
        range("Steps", 64, 16, 96, 8, ""), flag("Entity hits", true));
    public static final Module FULLBRIGHT = add(VISUAL, "Fullbright", "Increase client-side visibility in dark areas.", false);
    public static final Module HIT_SOUND = add(VISUAL, "Hit Sound", "Play a short local cue on a confirmed melee hit.", false,
        choice("Sound", 0, "Chime", "Click", "Bell"), range("Volume", 50, 5, 100, 5, "%"));

    public static final Module STATUS = add(HUD, "Status", "Lon watermark with frame rate, latency and your active profile.", true,
        flag("FPS", true), flag("Ping", true), flag("Profile", true));
    public static final Module TARGET = add(HUD, "Target HUD", "Show target health, absorption, range and shield state.", true,
        range("Stay visible", 4, 1, 10, 1, " s"), flag("On hover", true));
    public static final Module ARMOR = add(HUD, "Armor HUD", "Show remaining durability for all four armor pieces.", true,
        range("Warning", 20, 5, 50, 5, "%"));
    public static final Module COUNTERS = add(HUD, "Item Counter", "Count totems, pearls, crystals and healing supplies.", true,
        flag("Totems", true), flag("Pearls", true), flag("Crystals", true), flag("Potions", true), flag("Apples", false));
    public static final Module COMBO = add(HUD, "Combat Stats", "Confirmed combo, last attack distance and clicks per second.", true,
        flag("Combo", true), flag("Reach", true), flag("CPS", true));
    public static final Module COOLDOWNS = add(HUD, "Cooldowns", "Show shield, pearl and wind charge recovery timers.", true);
    public static final Module EFFECTS = add(HUD, "Effects", "List active potion effects with remaining time.", false);
    public static final Module MODULE_LIST = add(HUD, "Active Modules", "Compact list of enabled modules and live binds.", false,
        flag("Bound only", false), flag("Show keys", true));
    public static final Module KEYSTROKES = add(HUD, "Keystrokes", "Show movement keys and mouse input.", false);
    public static final Module COORDS = add(HUD, "Coordinates", "Show your position and horizontal speed.", false,
        flag("Speed", true));
    public static final Module CROSSHAIR = add(HUD, "Crosshair", "Replace the vanilla reticle with a custom crosshair.", false,
        choice("Shape", 0, "Cross", "Dot", "Ring"), range("Size", 5, 2, 14, 1, " px"),
        range("Gap", 3, 0, 10, 1, " px"), range("Weight", 2, 1, 5, 1, " px"), flag("Use accent", true),
        flag("Outline", true), flag("Attack bar", true));
    public static final Module HIT_MARKER = add(HUD, "Hit Marker", "Animate a short cross on a confirmed melee hit.", true,
        range("Duration", 220, 100, 500, 20, " ms"));
    public static final Module LOW_HEALTH = add(HUD, "Low Health", "Warn when your health drops to a dangerous level.", true,
        range("Health", 6, 1, 16, 1, " HP"));
    public static final Module ARROWS = add(HUD, "Player Arrows", "Point toward nearby players outside your view.", false,
        range("Range", 48, 8, 96, 4, " m"), range("Radius", 84, 48, 160, 4, " px"));
    public static final Module HUD_STYLE = add(SETTINGS, "HUD Layout", "Control the entire overlay, including its scale and background.", true,
        range("Scale", 100, 65, 150, 5, "%"), range("Background", 80, 15, 100, 5, "%"));
    public static final Module NOTICES = add(SETTINGS, "Notifications", "Show brief messages for keybinds, actions and profiles.", true);
    public static final Module MOTION = add(SETTINGS, "Animations", "Smooth menu, toggle, scroll, health and zoom transitions.", true,
        range("Speed", 100, 50, 200, 10, "%"));

    public static final Module AUTO_WALK = add(MOVEMENT, "Auto Walk", "Move forward until disabled. Hold back to override.", false, flag("Sprint", true));
    public static final Module FAST_USE = add(KIT, "Fast Use", "Shorten the pause between uses while holding right click.", false,
        range("Delay", 1, 0, 4, 1, " ticks"), flag("Blocks only", true));
    public static final Module VIEWMODEL = add(VISUAL, "Viewmodel", "Adjust first-person item position, size and rotation for each hand.", false,
        range("Right X", 0,-50,50,1,"%"), range("Right Y", -8,-50,50,1,"%"), range("Right Z", 0,-50,50,1,"%"),
        range("Right size", 90,40,150,5,"%"),range("Right roll",0,-45,45,1,"°"),
        range("Left X", 0,-50,50,1,"%"), range("Left Y", -8,-50,50,1,"%"), range("Left Z", 0,-50,50,1,"%"),
        range("Left size", 90,40,150,5,"%"),range("Left roll",0,-45,45,1,"°"));
    public static final Module INVENTORY_ALERTS = add(KIT, "Inventory Alerts", "Notify when your inventory fills or a stackable supply runs low.",false,
        flag("Full inventory",true),flag("Low supplies",true),range("Threshold",8,1,32,1,""));
    public static final Module SHIELD_STATUS = add(HUD,"Shield Status","Show your shield state and whether the target is blocking.",false,flag("Target",true));
    public static final Module DURABILITY = add(HUD,"Durability","Track remaining uses of your main-hand and offhand equipment.",false,
        flag("Offhand",true),range("Warning",15,5,50,5,"%"));

    public static final Module INSTA_CHARGE = action(COMBAT,"Insta Charge","Aim at your feet and throw a wind charge, then return to your previous view.",-1,flag("Switch back",true));
    public static final Module POT_CLUTCH = action(COMBAT,"Pot Clutch","Splash a healing potion at your feet. Checks your offhand first.",-1,flag("Switch back",true));
    public static final Module TRAP = add(COMBAT,"Auto Trap","Surround the nearest opponent with obsidian using reachable support faces.",false,range("Range",4,1,6,1," m"),flag("Top",true));
    public static final Module GOLDEN = add(COMBAT,"Golden 3 Block","Move to a three-block gap. Hold a direction to override.",false,flag("Enable Kill Aura",false));
    public static final Module OPTIMIZER = add(COMBAT,"Crystal Optimizer","Remove attacked crystals locally while waiting for confirmation.",false);
    public static final Module STEP = add(MOVEMENT,"Step","Walk up higher ledges.",false,range("Height",10,6,25,1," dm"));
    public static final Module NO_SLOW = add(MOVEMENT,"No Slow","Keep moving at normal speed while using items.",false);
    public static final Module NO_FALL = add(MOVEMENT,"No Fall","Reset fall distance just before reaching a solid floor.",false);
    public static final Module ANTI_AFK = add(MOVEMENT,"Anti AFK","Hop periodically while standing idle on solid ground.",false,range("Interval",15,5,120,5," s"));
    public static final Module CAMERA_CLIP = add(VISUAL,"Camera Clip","Keep third-person camera distance through solid blocks.",false);
    public static final Module ITEM_ESP = add(VISUAL,"Item ESP","Outline nearby dropped items in light blue.",false,range("Range",32,4,96,4," m"));
    public static final Module AUTO_TOOL = add(KIT,"Auto Tool","Select the fastest hotbar tool while mining. Scroll to override.",false,flag("Switch back",true),flag("Protect tools",true));

    public static final Module TEAMS = add(COMBAT,"Teams","Protect teammates by team, name color or matching dyed helmets.",false,flag("Allies",true),flag("Name color",true),flag("Helmet color",false));
    public static final Module NO_RENDER = add(VISUAL,"No Render","Hide selected vanilla overlays independently.",false,flag("Boss bars",true),flag("Effects",true),flag("Scoreboard",false),flag("Titles",false),flag("Camera overlays",false),flag("Subtitles",false));
    public static final Module APPLE = add(HUD,"AppleSkin","Show hunger, saturation and the nutrition of held food.",false);
    public static final Module CPS_TEST = add(HUD,"CPS Tester","Start a timed click test with the first click. Click again after the timer ends to retry.",false,range("Duration",5,1,30,1," s"),choice("Button",0,"Left","Right"));
    public static final Module STAFF = add(HUD,"Staff List","List visible tab names marked with staff ranks.",false);
    public static final Module VANISH = add(HUD,"Anti Vanish","Show nearby players absent from tab or listed as spectators.",false);
    public static final Module BOX_TIP = add(KIT,"Better Tooltips","List stored items and amounts when hovering a filled container. Hold Shift for vanilla.",false);
    public static final Module MAP_TIP = add(KIT,"Map Tooltip","Show the center, scale and dimension of a filled map.",false);
    public static final Module KILL_FX = add(VISUAL,"Kill Effect","Draw a burst over your last target on death.",false,range("Particles",20,6,48,2,""));
    public static final Module POP_FX = add(VISUAL,"Pop Particles","Draw particles at players who use a totem.",false,range("Particles",16,6,48,2,""));
    public static final Module TRAIL = add(VISUAL,"Breadcrumbs","Draw a fading trail along your recent path.",false,range("Duration",5,1,12,1," s"));
    public static final Module JUMP_FX = add(VISUAL,"Jump Circles","Animate rings at your takeoff point.",false);
    public static final Module BLOCK_OVERLAY = add(VISUAL,"Block Overlay","Draw an accent outline around the block in your crosshair.",false);
    public static final Module STORAGE = add(VISUAL,"Storage ESP","Highlight nearby chests, barrels and shulker boxes in loaded chunks.",false,range("Range",32,8,64,4," m"));
    public static final Module SPAWNERS = add(VISUAL,"Spawner ESP","Mark nearby normal and trial spawners.",false,range("Range",40,8,64,4," m"));
    public static final Module BLOCKS_ESP = add(VISUAL,"Block ESP","Find selected blocks nearby. Scans loaded blocks incrementally.",false,choice("Block",0,"Diamond ore","Ancient debris","Obsidian","Respawn anchor","Gold ore"));

    public static final Module FLY = add(MOVEMENT,"Fly","Enable creative-style flight on the client where permitted.",false,range("Speed",5,1,15,1,""));
    public static final Module ANTI_HUNGER = add(KIT,"Anti Hunger","Keep your current food and saturation in private singleplayer worlds.",false);
    public static final Module FREE_LOOK = hold(VISUAL,"Free Look","Hold to orbit the camera around your player without turning your character.",GLFW.GLFW_KEY_G,range("Distance",4,1,8,1," m"));
    public static final Module FREECAM = add(VISUAL,"Freecam","Detach the camera. Fly with movement, jump and sneak. Turn off to return.",false,range("Speed",8,2,28,1," m/s"));
    public static final Module VITALS = add(HUD,"Vitals","Animated health and hunger bars.",false);
    public static final Module SESSION = add(HUD,"Session Clock","Elapsed time since joining the current world.",false);
    public static final Module SNAP = action(KIT,"Coord Snapper","Copy your current coordinates to the clipboard.",-1);
    public static final Module WEATHER = add(KIT,"Weather Notifier","Show a notice when the weather changes.",false);
    public static final Module ARRIVAL = add(KIT,"Arrival","Show your destination after moving a long distance at once.",false,range("Distance",64,32,256,16," m"));
    public static final Module BORDER = add(KIT,"Border Alert","Warn when approaching the current world border.",false,range("Distance",50,10,200,10," m"));

    public static final Module CHEST = add(KIT,"Chest Util","Show Take and Dump buttons on chest, barrel and shulker screens.",false,flag("Include hotbar",false));
    public static final Module MEMORY = add(KIT,"Storage Memory","Save contents of containers you open in this world. Browse them in Chest Search.",false);
    public static final Module RESTOCK = action(KIT,"Restock","Save your hotbar kit and check how many supplies you still need.",-1);
    public static final Module LOADOUT = action(KIT,"Loadout Compare","Compare held equipment and armor with a saved loadout.",-1);
    public static final Module CHEST_SEARCH = action(KIT,"Chest Search","Search saved contents by item or location. Enable Storage Memory to collect entries.",-1);
    public static final Module VILLAGERS = add(KIT,"Villager Notes","Remember offers from merchant screens you visit. Open the notebook to search.",false);
    public static final Module WAYPOINTS = action(KIT,"Waypoints","Save locations and track a destination in the world.",-1);
    public static final Module ROUTES = action(KIT,"Waypoint Routes","Follow saved points in order with distances and converted coordinates.",-1);
    public static final Module JOURNAL = action(KIT,"World Journal","Write and search notes pinned to your current coordinates.",-1);
    public static final Module REPLAY = action(SETTINGS,"Session Replay","Inspect the last 30 seconds of movement with a timeline.",-1);
    public static final Module TIMELINE = action(SETTINGS,"Net Timeline","Compare recent ping and frame rate samples.",-1);

    public static final Module PERFORMANCE = add(SETTINGS,"Performance","Adjust the background scan budget for block and storage markers.",false,
        range("Blocks per tick",400,100,1200,100,""),range("Storage scan gap",30,10,80,5," ticks"),range("Marker limit",48,16,96,8,""));

    public static boolean hud(Module module) { return HUD_STYLE.isEnabled() && module.isEnabled(); }

    public static void toggle(Module module) {
        module.toggle();
        if (module.isEnabled()) {
            if (module == AIM_V2) AIM_ASSIST.setEnabled(false);
            if (module == AIM_ASSIST) AIM_V2.setEnabled(false);
            if (module == INVENTORY_TOTEM) AUTO_TOTEM.setEnabled(false);
            if (module == AUTO_TOTEM) INVENTORY_TOTEM.setEnabled(false);
            if (module == CRYSTAL_MACRO) { ANCHOR_AURA.setEnabled(false); CRYSTAL_AURA.setEnabled(false); }
            if (module == CRYSTAL_AURA || module == ANCHOR_AURA) CRYSTAL_MACRO.setEnabled(false);
            if (module == CRYSTAL_AURA) ANCHOR_AURA.setEnabled(false);
            if (module == ANCHOR_AURA) CRYSTAL_AURA.setEnabled(false);
            if (module == KILL_AURA || module == TRIGGER_V2 || module == TRIGGER_BOT || module == AUTO_CLICKER) {
                if (module != KILL_AURA) KILL_AURA.setEnabled(false);
                if (module != TRIGGER_V2) TRIGGER_V2.setEnabled(false);
                if (module != TRIGGER_BOT) TRIGGER_BOT.setEnabled(false);
                if (module != AUTO_CLICKER) AUTO_CLICKER.setEnabled(false);
            }
        }
    }
}
