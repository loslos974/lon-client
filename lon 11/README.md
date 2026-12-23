# Lon 11

A lightweight, client-only PvP edition of Lon for Minecraft 1.21.11. It uses Java 21, Fabric Loader 0.19.5 and [Fabric API 0.141.3+1.21.11](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/0.141.3%2B1.21.11/). The original 26.2 client remains available separately.

## New in 1.1.0

Press **Right Alt** and **Ctrl+F** to search. Middle-click a module to bind it. Hotbar changes use the visible selected slot.

- **Auto Mace V2** selects a mace for a falling smash. **Auto Spear** checks your speed. **Sword PvP Bot** follows a visible target with a sword and yields to movement input. **Silent Aim** can redirect a missed melee click within reach without changing the camera.
- **Auto Hit Crystal** follows a melee hit with a crystal attack under the crosshair. **Crystal Optimizer V2** temporarily hides attacked crystals while the server responds. **Auto Inventory Totem V2** checks health and reserves before refilling the offhand in inventory.
- Bind **Anchor Macro V2** for separate charge and detonation delays and **Pearl Catch V2** for a timed wind charge. Check the charge-only setting before using an anchor.
- Hold a bind for **Auto Area Miner** or **Auto Builder** while looking at a block. Release and aim again for another patch. Builder and **Scaffold** use the block in your hand. Reach, support and visibility limit placement.
- **Block Overlay** now follows the block shape and highlights the targeted face. **Atmospheric Particles**, **Swing Animation V2** and **Trails V2** have adjustable styles. **No Farm Lag** hides distant entities in crowded areas. **Spawner Finder V2** scans loaded chunks.
- **Custom Skin** loads your own 64 × 64 PNG from `config/lon-skin.png` in the game directory. Toggle it to reload. Other players see your usual skin. **AC Alert** reports repeated position corrections, which can also happen with lag.
- **Auto Auction Flipper** scans an open AH, Auction House or Auctions chest for a single undamaged item with a whole-coin Price, Buy Now or Cost line. It uses your sale estimate and fee. Confirm each offer and follow any server prompt. Once the inventory count rises, hold the purchased item alone and open inventory within 20 seconds to review and confirm `/ah sell <price>`. Server menus and commands vary.

## Restored controls

- Press **Right Alt** in a world. Open **Combat** for Aim Assist V2, Trigger Bot V2 and Crystal Macro. Start with the modules off and select the version you want. V2 aim follows active mouse input. Trigger Bot V2 waits for the selected target and attack cooldown.
- Turn on **Crystal Macro** and hold Use on a valid position with obsidian and crystals in the hotbar. Release to return when Switch back is on. Adjust break, placement and obsidian delays independently. Self-damage is an estimate.
- Choose **Keyboard** for the 100%, 75% and 60% maps. Select a module and left-click a key to bind. Right-click a bound key to clear it. **Edit HUD** moves widgets. On the title screen, **Edit UI** moves menu buttons, then **Done** saves the layout.
- Find **Waypoints**, **Restock** or **Net Timeline** in search and click Open. Tools share a sidebar. Turn on Storage Memory or Villager Notes before visiting a container or merchant to record it locally. Saved notes are separated by world and dimension under config/lon11-notes.
- [Port coverage](PORT_STATUS.md) · [Keyboard](docs/keyboard.png) · [Title editor](docs/title-edit.png) · [Tools](docs/tools.png)

## Start playing

Open **Lon Client** on the desktop. Choose **1.21.11** in Supported Versions or in the version picker beside Play. The launcher remembers this choice. The version is locked while a local session is running.

- **Play local** starts Fabric 1.21.11 in this project's `run` directory. Choose **Account**, type a 3-16 character player name and press Enter. Select a saved name to switch. Names are saved in launcher/desktop/players.json and shared across both versions. The default is LonPlayer. Changing names can affect which player data Minecraft loads. Open the shortcuts below the version card to see your local worlds, mods, screenshots, activity and settings.
- **Online play** requires a Minecraft account in a signed-in launcher. Lon manages local profiles only. The pack remains available separately.
- To use an existing Fabric 1.21.11 instance, put [the mod JAR](https://github.com/loslos974/lon-client/releases/tag/v1.1.0-lon11) and Fabric API for 1.21.11 in that instance's `mods` folder. Keep a single copy of Lon. Play loads the matching release JAR from the Lon 11 project root. With no installed release it runs from source. The `run/mods` folder does not need another Lon JAR.

The local and imported installations have separate settings and saves. The launcher's **Settings → Reduce motion** stops the background movement, sparks and button animations. Drag the top edge area to move the window. Press Escape to leave a launcher page.

![Lon launcher](docs/Launcher.png)

## New from Lon 26.2

All six additions start off. Use the search field in Right Alt to enable them.

- **Shield Status** and **Durability** are movable HUD widgets for shield state and remaining item uses.
- **Viewmodel** adjusts size, position and roll separately for each hand.
- **Auto Walk** moves forward with optional sprint. Hold backward to override it.
- **Fast Use** adjusts the use delay and defaults to blocks only.
- **Inventory Alerts** uses Notifications for full inventory and low stack counts.

## Controls

| Input | Action |
| --- | --- |
| Right Alt | Open the ClickGUI in a world. Change the shortcut under Minecraft's key bindings. |
| Left-click a module | Inspect its settings. The switch or a right-click toggles it. |
| Middle-click a module | Assign a key or mouse button. Backspace or Delete clears it. Escape cancels. |
| Ctrl+F | Search modules. Use the star to pin favorites. |
| Ctrl + mouse wheel | Change the ClickGUI scale. |
| Edit HUD | Drag widgets, use arrows to nudge, right-click to toggle and scroll to scale. |
| Mouse 4 | Throw a hotbar ender pearl. |
| H | Use the spear action. |
| Hold C and scroll | Zoom and adjust magnification. |
| Middle-click a player | Add or remove a protected friend. |

**Duel**, **Crystal** and **Mace** are independent saved profiles. Use the Keyboard map or Bind list to assign actions without a default key. Profiles, favorites, HUD positions and friends are in `config/lon11.properties` in the running instance. Friend records are shared between the three profiles. Enable **Interface → Animations** to adjust in-game motion.

The source contains 177 entries across Combat, Items, Movement, Visuals, HUD and Interface. Automatic targeting and attacks start off. Switches use the actual selected hotbar slot. An action waits after switching, and manual selection takes priority over the automatic return. Crystal and anchor sequences use the block under your crosshair.

## HUD styles and Dynamic Island

Open Right Alt → Interface → HUD Layout → Style to select Lon, Hacker or Israel. The style applies to HUD panels and the ClickGUI. HUD → Dynamic Island sets the width, height and overlap rule. The top-center island starts at 360 × 52 and expands for alerts. Hide overlap removes intersecting Lon panels during play. The editor keeps widgets visible and preserves saved positions. Vanilla overlays are unchanged.

## PvP controls

- Enabling a newer version switches off the older one. Aim Assist V4 slows down near the target. Trigger Bot V3 has sword, axe and other cooldown percentages. Crystal Macro V3 adds a minimum health check and a delay after a break. Shield Breaker V2 checks shield direction and supports delayed return. Mace Swap V3 estimates damage using fall distance, armor, Density and Breach. Disable Damage priority to choose an enchantment yourself.
- Bind Spear Lunge V2 to attack with a spear and optionally follow up on the same target. Bind Auto Cart to place a rail and TNT minecart or use an existing rail. Auto Web targets a block near an opponent. Quick Crossbow requires a loaded hotbar crossbow. Pearl Grapple sends a pearl and wind charge along your chosen pitch. Quick Gap uses a golden apple. Weapon Cycle steps through visible hotbar slots.
- Smart Pot uses splash potions for healing or missing Strength and Speed. Auto MLG attempts a water-bucket landing in suitable terrain. Timing, reach, movement and server processing affect outcomes.
- Target HUD V2 shows armor, held equipment and visible effects. Totem Pop Counter tracks observed pops. Fight Recap measures confirmed hits per attempted melee attack, peak combo, estimated health lost and time between the first and last action. Damage Numbers uses observed health changes, which can include simultaneous hits. Aim Visualizer draws the horizontal aim cone as a ring. Mace Indicator estimates a smash before resistance, toughness and server modifiers. Hit Particles and Custom Swing are cosmetic.
- Inventory Profiles stores three hotbar layouts per kit. Select Save and press the assigned key, then select Apply and press the same key to arrange items by type. Leave the survival inventory open until the action finishes. Auto Armor starts with empty slots only and preserves elytra. Upgrade mode compares base armor and toughness. Smart Refill replaces depleted stacks with matching items while the inventory is open. Armor Warning checks durability. Death Waypoint remembers the latest death until you return, disconnect or disable it.

## Mace controls and combat alerts

- **Auto Mace** attacks a visible target under the crosshair during a fall. Hold a mace or enable **Mace Swap V2** to pick one from the hotbar. Auto aim, hostile mobs and chestplate swapping are opt-in. The chestplate option estimates your closest pass using relative velocity. Keep a chestplate on your hotbar. Re-equipping the elytra waits for landing.
- **Mace Swap V2** replaces the original Mace Swap while enabled. Choose Smash, Ground or Any for manual attacks. Choose a starting weapon, enchantment preference, and return item or slot. Slot 0 means the original slot. If the return item is missing, the slot setting applies. Optional Stun slam uses an axe first and checks that the target stopped blocking. Spear follow-up starts with a spear attack above the chosen speed. Manual slot changes cancel pending swings and returns.
- **Dive Bomb** needs a key binding and a pearl on the hotbar. Hotbar mode switches to a wind charge after the pearl. Offhand mode expects a wind charge already in your other hand. The action looks up and restores your pitch unless you move the view yourself.
- **Spear Assist** guides the view while using a spear. Regular aim assists and Kill Aura take priority. **Totem Hit** uses a hotbar sword on a click with a main-hand totem. Knockback is required by default.
- **Replenish** tops up matching low stacks while the survival inventory is open. It skips the selected slot, empty slots and mismatched components. Keep the cursor empty.
- Distance settings in dm use tenths of a block. A value of 16 means 1.6 blocks. Delays are in game ticks.
- Enable **Offhand** in HUD and drag it in the UI editor. Pearl Ready, Bow Ready and Buff Warnings use Notifications.

Aim Assist V3 adds separate yaw and pitch settings and a choice of aim points. Trigger Bot V2 includes optional shield, hurt timer and jump checks. Hotkeys is a movable HUD panel. Target ESP uses the hover and duration settings from Target HUD. These additions require a new build.

[ClickGUI](docs/ClickGUI.png) · [Compact window](docs/Compact.png) · [HUD editor](docs/HUD-editor.png) · [Combat HUD](docs/Combat.png) · [Trajectory](docs/Trajectory.png)

## Build and verify

Run from this folder with a JDK 21 toolchain available.

```powershell
.\gradlew.bat build
.\gradlew.bat -PgameTest runClientGameTest
.\gradlew.bat -PgameTest verifyPackagedClient
```

The first command compiles the mod, runs the configuration and renderer tests, and builds the player JAR in `build/libs` and the [Modrinth pack](https://support.modrinth.com/en/articles/8802351-modrinth-modpack-format-mrpack) in `build/distributions`. The last two commands are optional graphical tests. They create separate test worlds under `build/run`. The packaged test loads the actual two JARs from the pack with a separate test runner. No account is required. Live servers and account sign-in are outside those checks.

### Source map

- `src/main/resources/fabric.mod.json` registers the client entry point. `lon.mixins.json` registers the 1.21.11 client hooks.
- Under `src/main/java/com/example/examplemod/client`, `ExampleModClient` connects Fabric events, input and [HUD rendering](https://docs.fabricmc.net/1.21.11/develop/rendering/hud). `module/ModuleManager` defines the catalog and defaults.
- `ClientProfiles`, `Combat`, `InventoryTools` and `HandActions` handle settings, combat, inventory and visible item use.
- `render/Atlas`, `render/Canvas` and `render/UiRenderer` share antialiased Geist fonts, icons and shape rendering across `Menu`, `Hud` and their editor screens.
- The shared Windows launcher stays under `triple t client/launcher/rust`. The background lives at `launcher/assets/lon-icon.png`. Leave the two client folders side by side so the version picker can locate both projects.

See [credits and licenses](THIRD_PARTY_NOTICES.md).
