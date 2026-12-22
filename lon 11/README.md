# Lon 11

A lightweight, client-only PvP edition of Lon for Minecraft 1.21.11. It uses Java 21, Fabric Loader 0.19.5 and [Fabric API 0.141.3+1.21.11](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/0.141.3%2B1.21.11/). The original 26.2 client remains available separately.

## Restored controls

- Press **Right Alt** in a world. Open **Combat** for Aim Assist V2, Trigger Bot V2 and Crystal Macro. Start with the modules off and select the version you want. V2 aim follows active mouse input. Trigger Bot V2 waits for the selected target and attack cooldown.
- Turn on **Crystal Macro** and hold Use on a valid position with obsidian and crystals in the hotbar. Release to return when Switch back is on. Adjust break, placement and obsidian delays independently. Self-damage is an estimate.
- Choose **Keyboard** for the 100%, 75% and 60% maps. Select a module and left-click a key to bind. Right-click a bound key to clear it. **Edit HUD** moves widgets. On the title screen, **Edit UI** moves menu buttons, then **Done** saves the layout.
- Find **Waypoints**, **Restock** or **Net Timeline** in search and click Open. Tools share a sidebar. Turn on Storage Memory or Villager Notes before visiting a container or merchant to record it locally. Saved notes are separated by world and dimension under config/lon11-notes.
- [Port coverage](PORT_STATUS.md) · [Keyboard](docs/keyboard.png) · [Title editor](docs/title-edit.png) · [Tools](docs/tools.png)

## Start playing

Open **Lon Client** on the desktop. Choose **1.21.11** in Supported Versions or in the version picker beside Play. The launcher remembers this choice. The version is locked while a local session is running.

- **Play local** starts the Fabric development session in this project's `run` directory. Choose **Account**, type a 3-16 character player name and press Enter. Select a saved name to switch. Names are saved in launcher/desktop/players.json and shared across both versions. The default is LonPlayer. Changing names can affect which player data Minecraft loads. Open the shortcuts below the version card to see your local worlds, mods, screenshots, activity and settings.
- **Online play** requires a Minecraft account in a signed-in launcher. Lon manages local profiles only. The pack remains available separately.
- To use an existing Fabric 1.21.11 instance, put [the mod JAR](lon-11-1.0.0+1.21.11.jar) and Fabric API for 1.21.11 in that instance's `mods` folder. Keep a single copy of Lon. The local Play button loads the project directly, so its `run/mods` folder does not need another Lon JAR.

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

The 116 modules cover Combat, Items, Movement, Visuals, HUD and Interface. Automatic targeting and attacks start off. Switches use the actual selected hotbar slot. An action waits after switching, and manual selection takes priority over the automatic return. Crystal and anchor sequences use the block under your crosshair.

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
