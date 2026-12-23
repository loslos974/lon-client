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
        range("Reaction",3,0,10,1," ticks"),choice("Critical hits",1,"Off","Smart","Only"),flag("Hold attack",false),flag("Players",true),flag("Hostile mobs",false),flag("Invisible",false),flag("Weapons only",true),
        flag("Skip shields",false),flag("Wait hurt",false),flag("Crit mode on jump only",false));
    public static final Module AIM_V3 = add(COMBAT,"Aim Assist V3","Follow active mouse input with separate yaw and pitch limits. Keep your aim inside the target.",false,
        range("Range",40,20,60,1," dm"),range("Yaw FOV",70,10,180,5,"°"),range("Pitch FOV",45,10,180,5,"°"),
        range("Yaw speed",75,5,240,5,"°/s"),range("Pitch speed",35,0,180,5,"°/s"),
        choice("Priority",0,"Crosshair","Nearest","Health"),choice("Aim point",0,"Nearest interior","Center","Chest"),
        flag("Keep target",true),flag("Weapons only",true),flag("Hold attack",false));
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
    public static final Module HOTKEYS = add(HUD,"Hotkeys","Show bound actions and toggles. Pressed keys light up.",false,
        range("Rows",5,1,8,1,""),flag("Favorites only",false),flag("Include disabled",true));
    public static final Module TARGET_ESP = add(VISUAL,"Target ESP","Mark the Target HUD opponent with a ring or brackets.",false,
        choice("Style",0,"Ring","Brackets"),range("Size",16,8,32,1," px"),flag("Visible only",true),flag("Pulse",true));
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
        range("Scale", 100, 65, 150, 5, "%"), range("Background", 80, 15, 100, 5, "%"),choice("Style",0,"Lon","Hacker","Israel"));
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
    public static final Module BLOCK_OVERLAY = add(VISUAL,"Block Overlay","Follow the actual block shape with a pulsing outline, face highlight and label.",false,
        choice("Mode",0,"Outline + face","Outline","Face"),range("Width",2,1,5,1," px"),flag("Pulse",true),flag("Label",true));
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

    public static final Module AUTO_MACE = add(COMBAT, "Auto Mace", "Track a falling smash with a held mace. Enable Mace Swap V2 to select one for you.", false,
            range("Fall distance", 16, 5, 80, 1, " dm"),
            range("Range", 30, 15, 45, 1, " dm"),
            flag("Auto aim", false),
            range("Aim FOV", 90, 10, 180, 5, "°"),
            range("Turn speed", 150, 30, 360, 5, "°/s"),
            flag("Hostile mobs", false),
            flag("Chestplate", false),
            range("Equip lead", 4, 2, 10, 1, " ticks"),
            flag("Re-equip elytra", true),
            range("Retry delay", 6, 2, 16, 1, " ticks"));
    public static final Module MACE_V2 = add(COMBAT, "Mace Swap V2", "Click during a fall to select a mace and strike. Auto Mace can start the same sequence.", false,
            range("Fall distance", 16, 5, 80, 1, " dm"),
            choice("Prefer", 0, "Density", "Breach", "Wind Burst", "First mace"),
            choice("Attack window", 0, "Smash", "Ground", "Any"),
            choice("Start with", 0, "Weapons", "Sword", "Axe", "Spear", "Any item"),
            choice("Return item", 0, "Original or slot", "Sword", "Axe", "Spear", "Totem"),
            range("Switch delay", 1, 1, 5, 1, " ticks"),
            range("Return delay", 3, 1, 10, 1, " ticks"),
            flag("Switch back", true),
            range("Return slot", 0, 0, 9, 1, ""),
            flag("Stun slam", false),
            range("Stun delay", 2, 1, 6, 1, " ticks"),
            flag("Spear follow-up", false),
            range("Min spear speed", 12, 0, 40, 1, " dm/t"));
    public static final Module DIVE_BOMB = action(COMBAT, "Dive Bomb", "Bind a key to look up and throw a pearl then a wind charge. Offhand mode needs a prepared charge.", -1,
            choice("Mode", 0, "Hotbar", "Offhand"),
            flag("Auto jump", true),
            range("Delay", 2, 1, 8, 1, " ticks"),
            flag("Switch back", true));
    public static final Module SPEAR_ASSIST = add(COMBAT, "Spear Assist", "Guide your view toward a visible player while holding a spear.", false,
            range("Range", 50, 20, 90, 5, " dm"),
            range("Field of view", 60, 10, 180, 5, "°"),
            range("Yaw speed", 90, 10, 240, 5, "°/s"),
            range("Pitch speed", 45, 0, 180, 5, "°/s"),
            choice("Priority", 0, "Crosshair", "Nearest", "Health"),
            flag("Hold use", true));
    public static final Module TOTEM_HIT = add(COMBAT, "Totem Hit", "Attack with a main-hand totem to use a hotbar sword and return.", false,
            flag("Knockback only", true),
            range("Delay", 1, 1, 5, 1, " ticks"),
            flag("Switch back", true));
    public static final Module REPLENISH = add(KIT, "Replenish", "Top up matching hotbar stacks while your inventory is open. Leaves your selected slot alone.", false,
            range("Threshold", 25, 5, 90, 5, "%"),
            range("Delay", 6, 3, 20, 1, " ticks"),
            flag("Blocks only", false));

    public static final Module OFFHAND = add(HUD,"Offhand","Show your offhand stack, remaining uses and cooldown.",false,
        flag("Hide empty",true),flag("Cooldown bar",true));
    public static final Module PEARL_READY = add(COMBAT,"Pearl Ready","Notify when your ender pearl cooldown finishes.",false);
    public static final Module BOW_READY = add(COMBAT,"Bow Ready","Notify once per full bow draw.",false);
    public static final Module BUFF_WARNINGS = add(COMBAT,"Buff Warnings","Warn before strength, speed and fire resistance expire.",false,
        range("Seconds left",5,1,30,1," s"));
    public static final Module AIM_V4 = add(COMBAT,"Aim Assist V4", "Damp small corrections near the crosshair and accelerate toward larger errors.",false,
        range("Range",40,20,60,1," dm"),range("Yaw FOV",70,10,180,5,"°"),range("Pitch FOV",45,10,180,5,"°"),
        range("Yaw speed",75,5,240,5,"°/s"),range("Pitch speed",35,0,180,5,"°/s"),
        choice("Priority",0,"Crosshair","Nearest","Health"),choice("Aim point",0,"Nearest interior","Center","Chest"),
        flag("Keep target",true),flag("Weapons only",true),flag("Hold attack",false),
        range("Fine control",55,10,100,5,"%"));
    public static final Module TRIGGER_V3 = add(COMBAT,"Trigger Bot V3", "Set the attack cooldown separately for each weapon type.",false,
        range("Reaction",3,0,10,1," ticks"),choice("Critical hits",1,"Off","Smart","Only"),flag("Hold attack",false),flag("Players",true),flag("Hostile mobs",false),flag("Invisible",false),flag("Weapons only",true),
        flag("Skip shields",false),flag("Wait hurt",false),flag("Crit mode on jump only",false),
        range("Sword",95,50,100,5,"%"),range("Axe",100,50,100,5,"%"),range("Other",100,50,100,5,"%"));
    public static final Module CRYSTAL_V3 = add(COMBAT,"Crystal Macro V3", "Hold Use for separate break, placement and recovery timings.",false,
        range("Break delay",0,0,10,1," ticks"),range("Place delay",0,0,10,1," ticks"),flag("Auto obsidian",true),
        range("Obsidian delay",2,0,10,1," ticks"),flag("Switch back",true),range("Max self damage",8,0,20,1," HP"),flag("Human pace",true),
        range("After break",1,0,10,1," ticks"),range("Minimum health",12,0,20,1," HP"));
    public static final Module SHIELD_V2 = add(COMBAT, "Shield Breaker V2", "Pick an axe for a facing shield and return after the strike.", false,
        flag("Hold attack", true), flag("Switch back", true),
        range("Return delay",3,1,8,1," ticks"),flag("Facing only",true));
    public static final Module MACE_V3 = add(COMBAT, "Mace Swap V3", "Estimate Density versus Breach using fall distance and target armor. Disable damage priority for manual preference.", false,
            range("Fall distance", 16, 5, 80, 1, " dm"),
            choice("Prefer", 0, "Density", "Breach", "Wind Burst", "First mace"),
            choice("Attack window", 0, "Smash", "Ground", "Any"),
            choice("Start with", 0, "Weapons", "Sword", "Axe", "Spear", "Any item"),
            choice("Return item", 0, "Original or slot", "Sword", "Axe", "Spear", "Totem"),
            range("Switch delay", 1, 1, 5, 1, " ticks"),
            range("Return delay", 3, 1, 10, 1, " ticks"),
            flag("Switch back", true),
            range("Return slot", 0, 0, 9, 1, ""),
            flag("Stun slam", false),
            range("Stun delay", 2, 1, 6, 1, " ticks"),
            flag("Spear follow-up", false),
            range("Min spear speed", 12, 0, 40, 1, " dm/t"),
        flag("Damage priority",true));
    public static final Module LUNGE_V2 = action(KIT, "Spear Lunge V2", "Attack with your spear and optionally follow up on the same target.", -1,
        flag("Switch back", true),
        choice("Follow up",1,"Off","Sword","Axe","Mace"),range("Delay",3,1,10,1," ticks"));
    public static final Module GRAPPLE = action(KIT, "Pearl Grapple", "Throw a pearl and follow with a charge along the chosen pitch.", -1,
        range("Delay", 2, 1, 6, 1, " ticks"), flag("Switch back", true),
        choice("Pitch",0,"Current","Up","Diagonal"));
    public static final Module AUTO_CART = action(COMBAT, "Auto Cart", "Use the targeted rail or place a rail then a TNT minecart.", -1,
        range("Delay",2,1,8,1," ticks"),flag("Switch back",true));
    public static final Module WEB = action(COMBAT, "Auto Web", "Place a hotbar cobweb at the aimed block near an opponent.", -1,
        range("Distance",18,5,35,1," dm"),flag("Switch back",true));
    public static final Module XBOW = action(COMBAT, "Quick Crossbow", "Fire a loaded crossbow from the hotbar.", -1,flag("Switch back",true));
    public static final Module GAP = action(KIT, "Quick Gap", "Eat a hotbar golden apple and return.", -1,flag("Switch back",true));
    public static final Module SMART_POT = add(KIT, "Smart Pot", "Splash healing at low health or refresh missing combat buffs.", false,
        range("Health",12,2,20,1," HP"),flag("Strength",true),flag("Speed",true),flag("Switch back",true));
    public static final Module MLG = add(KIT, "Auto MLG", "Look down and try a water bucket on a falling approach to solid ground.", false,
        range("Fall distance",4,3,12,1," m"),flag("Switch back",true));
    public static final Module FOV_RING = add(VISUAL, "Aim Visualizer", "Draw the active aim field around the crosshair.", false,
        range("Fallback FOV",50,10,120,5,"°"));
    public static final Module IMPACT = add(HUD, "Mace Indicator", "Show estimated smash damage and current fall distance.", false);
    public static final Module POPS = add(HUD, "Totem Pop Counter", "Track observed totem uses per player until death.", false);
    public static final Module TARGET_V2 = add(HUD, "Target HUD V2", "Show your opponent’s health, equipment, armor and active effects.", false);
    public static final Module NUMBERS = add(VISUAL, "Damage Numbers", "Show observed health loss after confirmed melee hits.", false);
    public static final Module SPARKS = add(VISUAL, "Hit Particles", "Burst of sparks on confirmed melee hits.", false,
        range("Count",10,4,24,1,""),choice("Color",0,"Accent","Gold","Red"));
    public static final Module RECAP = add(HUD, "Fight Recap", "Show confirmed hits, hit rate, combo, damage and duration.", false,
        range("Timeout",12,5,30,1," s"));
    public static final Module SWING = add(VISUAL, "Custom Swing", "Add a first-person swing arc.", false,
        range("Angle",24,0,90,2,"°"),range("Lift",8,0,30,1," cm"));
    public static final Module SMART_REFILL = add(KIT, "Smart Refill", "Replace depleted hotbar stacks from storage while your inventory is open.", false);
    public static final Module AUTO_ARMOR = add(KIT, "Auto Armor", "Equip stronger armor from storage in the survival inventory. Protects elytra.", false,
        flag("Empty only",true));
    public static final Module LAYOUT = action(KIT, "Inventory Profiles", "Bind a key to save or arrange your hotbar by item type in the current kit.", -1,
        choice("Operation",0,"Save","Apply"),choice("Layout",0,"A","B","C"));
    public static final Module CYCLE = action(KIT, "Weapon Cycle", "Select the next hotbar weapon.", -1,
        flag("Include spear",true),flag("Include mace",true));
    public static final Module ARMOR_WARN = add(KIT, "Armor Warning", "Notify once when an armor piece drops below its durability threshold.", false,
        range("Threshold",15,5,50,5,"%"));
    public static final Module DEATH_POINT = add(HUD, "Death Waypoint", "Remember the latest death in this session and show distance in its dimension.", false);
    public static final Module ISLAND = add(HUD, "Dynamic Island", "Expand for notifications and hide overlapping HUD panels during play.", true,
        range("Width",360,260,520,10," px"),range("Height",52,40,80,2," px"),flag("Hide overlap",true));

    public static final Module ANCHOR_V2 = action(KIT, "Anchor Macro V2", "Charge and detonate with separate delays. Optionally stop at a charged anchor.", -1,
        range("Delay",2,1,8,1," ticks"),range("Detonate delay",3,1,10,1," ticks"),flag("Charge only",false),range("Minimum health",12,0,20,1," HP"),flag("Switch back",true));
    public static final Module HIT_CRYSTAL = add(COMBAT, "Auto Hit Crystal", "Break a crystal under your crosshair after a confirmed melee hit.", false,
        range("Window",10,2,24,1," ticks"),range("Max self damage",6,0,20,1," HP"));
    public static final Module TOTEM_V2 = add(COMBAT, "Auto Inventory Totem V2", "Refill the offhand with a health condition, reserve and adjustable wait.", false,
        range("Delay",2,1,10,1," ticks"),range("Health",20,1,40,1," HP"),range("Reserve",0,0,6,1,""),flag("Hotbar totems",false),flag("Close after refill",true));
    public static final Module OPT_V2 = add(COMBAT, "Crystal Optimizer V2", "Skip rendering recently hit crystals for a short confirmation window. Keeps their server state.", false,
        range("Timeout",4,1,10,1," ticks"));
    public static final Module AUTO_MACE_V2 = add(COMBAT, "Auto Mace V2", "Automatically select a hotbar mace for a smash. Axe stun and return work independently of Mace Swap.", false,
        range("Fall distance", 16, 5, 80, 1, " dm"),
            range("Range", 30, 15, 45, 1, " dm"),
            flag("Auto aim", false),
            range("Aim FOV", 90, 10, 180, 5, "°"),
            range("Turn speed", 150, 30, 360, 5, "°/s"),
            flag("Hostile mobs", false),
            flag("Chestplate", false),
            range("Equip lead", 4, 2, 10, 1, " ticks"),
            flag("Re-equip elytra", true),
            range("Retry delay", 6, 2, 16, 1, " ticks"),
            flag("Stun slam",true),flag("Switch back",true),range("Stun delay",2,1,6,1," ticks"),range("Switch delay",1,1,5,1," ticks"),range("Return delay",3,1,10,1," ticks"),choice("Prefer",0,"Density","Breach","Wind Burst","First mace"));
    public static final Module SILENT_AIM = add(COMBAT, "Silent Aim", "Redirect a missed melee click to a visible player within reach, keeping the camera still.", false,
        range("Cone",8,1,30,1,"°"),flag("Weapons only",true),flag("Ready only",true));
    public static final Module ATMOSPHERIC = add(VISUAL, "Atmospheric Particles", "Drifting snow, embers or soft motes around you.", false,
        choice("Effect",0,"Snow","Embers","Motes"),range("Density",48,8,120,4,""),range("Speed",100,25,200,5,"%"));
    public static final Module SWING_V2 = add(VISUAL, "Swing Animation V2", "Smooth first-person weapon arcs with configurable twist and travel.", false,
        choice("Style",0,"Sweep","Thrust","Spin"),range("Angle",44,0,180,2,"°"),range("Travel",14,0,40,1," cm"));
    public static final Module FARM = add(VISUAL, "No Farm Lag", "Cull distant farm animals, dropped items and XP orbs in crowded areas.", false,
        range("Distance",12,4,48,1," m"),range("Threshold",30,5,120,5,""),flag("Animals",true),flag("Items",true));
    public static final Module FINDER = add(VISUAL, "Spawner Finder V2", "Track normal and trial spawners in loaded chunks with coordinates and distance.", false,
        range("Range",64,16,128,8," m"),flag("Alerts",true),flag("Trial",true));
    public static final Module PEARL_V2 = action(KIT, "Pearl Catch V2", "Catch your upward pearl using a timed hotbar charge or a prepared offhand charge.", -1,
        range("Delay",1,1,8,1," ticks"),range("Pitch",90,55,90,5,"°"),flag("Offhand charge",false),flag("Switch back",true));
    public static final Module TRAILS_V2 = add(VISUAL, "Trails V2", "Fading tracers behind you and nearby players with adjustable width.", false,
        range("Duration",3,1,8,1," s"),range("Width",3,1,8,1," px"),flag("Others",true),flag("Glow",true));
    public static final Module AUTO_SPEAR = add(COMBAT, "Auto Spear", "Select a hotbar spear and strike a visible target while moving fast.", false,
        range("Min speed",6,1,35,1," dm/t"),flag("Hold attack",true),flag("Switch back",true));
    public static final Module SCAFFOLD = add(MOVEMENT, "Scaffold", "Place a held building block beneath the next step while walking.", false,
        range("Delay",3,1,10,1," ticks"),flag("Only sneaking",false));
    public static final Module AREA = hold(KIT, "Auto Area Miner", "Hold a bind to mine a visible rectangular patch starting at the aimed face.", -1,
        range("Width",3,1,7,2," blocks"),range("Height",3,1,5,2," blocks"),flag("Match block",true));
    public static final Module FLIP = add(KIT, "Auto Auction Flipper", "Scan auction prices, highlight deals and calculate resale value. Purchases require confirmation.", false,
        choice("Item",0,"Diamond","Netherite ingot","Elytra","Totem","End crystal"),range("Buy ceiling",500,10,10000,10," coins"),range("Sell price",700,10,10000,10," coins"),range("Fee",5,0,30,1,"%"));
    public static final Module BUILDER = hold(KIT, "Auto Builder", "Hold a bind to build a line, floor, or wall from the targeted face with your held block.", -1,
        choice("Shape",0,"Line","Floor","Wall"),range("Length",4,1,12,1," blocks"),range("Size",3,1,8,1," blocks"),range("Delay",3,1,10,1," ticks"));
    public static final Module SWORD_BOT = add(COMBAT, "Sword PvP Bot", "Track, approach, strafe and time sword strikes. Movement keys take priority.", false,
        range("Range",6,3,12,1," m"),range("Turn speed",210,30,360,5,"°/s"),flag("Approach",true),flag("Strafe",true),flag("Hostile mobs",false));
    public static final Module AC_ALERT = add(SETTINGS, "AC Alert", "Notify on repeated server position corrections. These can also be caused by lag.", false,
        range("Corrections",3,1,8,1,""),range("Window",5,2,20,1," s"));
    public static final Module CUSTOM_SKIN = add(VISUAL, "Custom Skin", "Use a local 64 x 64 PNG at config/lon-skin.png for your own player. Toggle to reload.", false,
        choice("Model",0,"Original","Classic","Slim"));

    private static final Module[][] groups = {
        {AUTO_MACE_V2,AUTO_MACE},{OPT_V2,OPTIMIZER},{TOTEM_V2,INVENTORY_TOTEM,AUTO_TOTEM},
        {SWING_V2,SWING},{TRAILS_V2,TRAIL},{FINDER,SPAWNERS},
        {AIM_V4,AIM_V3,AIM_V2,AIM_ASSIST}, {SWORD_BOT,TRIGGER_V3,TRIGGER_V2,TRIGGER_BOT,KILL_AURA,AUTO_CLICKER},
        {CRYSTAL_V3,CRYSTAL_MACRO,CRYSTAL_AURA,ANCHOR_AURA}, {MACE_V3,MACE_V2,MACE_SWAP},
        {SHIELD_V2,SHIELD_BREAKER}, {TARGET_V2,TARGET}, {SMART_POT,AUTO_POT}
    };
    public static void exclusive(Module preferred) {
        for (Module[] group:groups) {
            Module keep=null;
            for (Module m:group) if (m.isEnabled() && (keep==null || m==preferred)) keep=m;
            for (Module m:group) if (m!=keep && m.isEnabled()) m.setEnabled(false);
        }
    }

    public static boolean hud(Module module) { return HUD_STYLE.isEnabled() && module.isEnabled(); }

    public static void toggle(Module module) {
        module.toggle();
        if (module.isEnabled()) {
            exclusive(module);
            if (module == INVENTORY_TOTEM) AUTO_TOTEM.setEnabled(false);
            if (module == AUTO_TOTEM) INVENTORY_TOTEM.setEnabled(false);
        }
    }
}
