# Lon Client guide

Open ClickGUI with **Right Alt**. Click a new tool to use its controls directly in the settings panel. Bind a key to access it during play. New tools start unbound. Use **KEYS** to inspect conflicts and **FAVS** to organize the wheel.

| Feature | Where to find it | Behavior |
| --- | --- | --- |
| 1. Wings | Cosmetics → Auras → Wings | The existing feather models open with movement and glide during flight. |
| 2. Trails | Breadcrumbs → cosmetic look | Existing third-person trails have glow, color, width and fade controls. |
| 3. Dynamic crosshair | Visual → Motion Studio and HUD → Crosshair | Enable both. Movement, airtime and holding use or attack change the shape or spread. |
| 4. Skies | Ambience → Sky Studio → Scene | Aurora, Galaxy and Sunset use animated sky color and a depth-masked screen effect in the Overworld. |
| 5. Footsteps | Motion Studio → Footprints | Alternating glowing marks fade after 2.4 seconds. |
| 6. Inventory motion | Motion Studio → Inventory motion | Items slide into place. Matching changed stacks animate between slots when a source is known. |
| 7. Weather | Ambience → Weather Changer and Custom Fog | Snow, rain, storm intensity and precipitation column density. Fog has its own controls. |
| 8. Motion blur | Motion Studio → Motion blur | Camera rotation controls directional blur, measured per second. The default is zero. |
| 9. Capes | Cosmetics → Capes | Existing animated textures and local cape files use the game's cape movement. No separate cloth solver. |
| 10. Glass | Settings → GUI style | Existing glass and crystal styles. |
| 11. Dynamic Island | Motion Studio → Dynamic Island | The newest alert takes priority over the playing track. History retains older alerts. |
| 12. Spotify | Misc → Spotify | Windows desktop media session. Click HUD to enable the song display. Artwork and position depend on the session. |
| 13. Radial menu | Misc → Radial Menu | Star modules, bind a key, hold it, point and release. Scroll through groups of eight. Release in the center to cancel. |
| 14. Conflicts | KEYS | Existing red highlights flag duplicate client binds. Orange shows shared uses. Hover for details. |
| 15. Animated hotbar | Motion Studio → Hotbar bounce | The highlight slides and the new item bounces. Selection stays under normal game control. |
| 16. Alignment | HUD editor | Drag for a 4 px grid, edge and center alignment, and 6 px gaps. |
| 17. Theme creator | Misc → Theme Creator | Click or right-click to adjust RGB channels, gradient, radius and font style in the default HUD theme. Editing selects that style. Other themes keep their own colors. |
| 18. Favorites | FAVS | Existing stars also populate the wheel. |
| 19. Live preview | Motion Studio and Theme Creator | Animated crosshair, pill and hotbar samples. Theme colors apply immediately. |
| 20. History | Misc → Notice History | Up to 100 notices in memory, newest first. |
| 21. Rewind | Misc → Inventory Rewind | Browse 40 changed inventory layouts sampled twice a second. Preview only, main storage and hotbar. |
| 22. Planner | Misc → Crafting Planner | Pick an unlocked shaped or shapeless recipe. Adjust the desired quantity for batch totals and estimated base inputs. Uses first variants, stops at cycles and limits recursion. |
| 23. Death recap | Misc → Death Recap | The last 24 health and absorption changes, time, position and client-known cause. |
| 24. Photos | Misc → Screenshot Studio | Choose a filter, crop bars, center focus or freecam. Return to the game and use F2. Cycle options back to natural and off to finish. |
| 25. Profiles | Misc → Server Profiles | Save a profile in Settings first. Click its name while connected to associate it with future joins. Unlink removes the association. Loading uses the existing profile importer and stays in effect after leaving. |
| 26. Profiler | Misc → Render Profiler | Start, play, then return to stop or clear. Shows smoothed CPU microseconds per instrumented render callback. GPU and tick costs are excluded. |
| 27. Chat | Misc → Chat Tabs | Read-only public, private and server message history. Unusual or localized private message formats may be misclassified. |
| 28. Replays | Session Replay | Save a clip, scrub and press M to toggle keyframes or S for two seconds of quarter speed. C flies the camera through the live world. Open a screen to stop. Edits save to the current replay file. |
| 29. Sounds | Misc → Sound Mixer | Click to lower event volume in 10% steps. Right-click restores 100%. Client cues and recently heard game events appear here. |
| 30. Companion | [Local panel](http://127.0.0.1:4070/) | The existing panel works on another monitor on the same PC while the client runs. It has no phone or LAN access. |

## Animation and model additions

Open **Right Alt → Visual**. The new movement, recoil and placement controls start off. None of the models changes inventory or the selected slot.

| Control | What to try |
| --- | --- |
| Motion Studio → Sprint, jump & landing | Select Subtle or Strong in first person. Strafe roll is in Aspect Ratio / Camera Tilt. |
| Motion Studio → Item recoil | Try swords, axes, crystals, throwables, bow and trident. Viewmodel controls the underlying hand pose. |
| Motion Studio → Hit confirmation / Damage direction & danger | Outgoing damage events pulse the crosshair. Incoming damage with a known direction draws a red pointer. Low health and fire tint the edges. |
| Motion Studio → Totem burst | Adds gold and green rays. Hiding the totem animation also suppresses this burst. |
| Motion Studio → Placement | Pulse adds a short outline and dust to locally predicted placements. Preview + pulse also marks a candidate cell. Server corrections can change the result. Scaffold and Block Overlay retain their own placement and mining effects. |
| Motion Studio → 3D notice icons | Rotating module and medal icons, plus item previews for saved restock kits and held items in loadouts. |
| Cosmetics → Hats & Auras | Visor is a hat. Mech, Energy and Torn Wings, Quiver, Sheath, Pack, Lantern, Reactor and Aegis share the aura slot. Check the avatar below the controls or press F5. |
| Cosmetics → Companion | Cycle Off, Drone, Cube, Jelly and Crystal independently of wings. Companions hide with eight or more other players within ten blocks. |
| CS Knives | Sun guard and Prism staff are sword choices. Enable Compass scanner & rod hook for tool models. Select Original for both weapon types to use only tool models. |
| Session Replay | Save a clip. P cycles live players. O orbits, I moves closer, U pulls back, and C follows the clip. S marks two seconds of slow footage and M toggles a keyframe. Open a screen to stop. Camera shots use the live world and may pass through walls. |

The Active HUD rows slide and fade with the Fade preference. The builder bar tracks the current layer verification scan. The replay bar above the map tracks the recording buffer.

## Source map

Java paths below start at `src/main/java/com/example/examplemod/`. Registrations are already in the project.

- `client/module/ModuleManager.java` calls `ClientStudio.register(MODULES)`. `client/ClientStudio.java` registers Motion Studio, `client/FavoriteWheel.java` and the tools in `client/DeskScreen.java`.
- `client/ExampleModClient.java` connects the render, tick and connection callbacks. `client/ClientProfiles.java` reloads settings. `client/Notice.java`, `client/MotionHud.java`, `client/module/HudModule.java` and `client/HudEditorScreen.java` handle HUD behavior. `client/Spotify.java` reads `src/main/resources/lon-spotify.ps1`.
- `client/ClickGuiScreen.java`, `client/StudioTheme.java`, `client/StudioUi.java` and `client/GuiMotion.java` supply previews, palette and animation helpers.
- `client/cosmetic/WornCosmetics.java` supplies movement to `client/cosmetic/CosmeticWardrobe.java`. `client/module/AmbientLight.java` and `client/module/CinematicVisuals.java` expose sky and weather controls. `client/SessionToolsScreen.java` supplies replay camera poses.
- `client/ActionMotion.java` uses the existing client tick, world and HUD callbacks. The client array in `src/main/resources/examplemod.mixins.json` includes `DamageMotionMixin` and `PlacementMotionMixin`. The existing camera, attack, held-item and totem mixins supply the other effects.
- `src/main/resources/examplemod.mixins.json` registers `mixin/SlotMotionMixin.java`, `mixin/SoundMixerMixin.java` and `mixin/StudioPassMixin.java` in the client array. The existing `mixin/CrosshairMixin.java`, `mixin/FreecamCameraMixin.java`, `mixin/CinematicWeatherMixin.java` and `mixin/KawaseBlurMixin.java` provide the other hooks.
- `client/StudioPost.java` uses `src/main/resources/assets/lon/post_effect/studio.json` and `src/main/resources/assets/lon/shaders/post/studio.fsh`. Motion blur, sky scenes and camera effects share one world post-processing pass before the HUD.
