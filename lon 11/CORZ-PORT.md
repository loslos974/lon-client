# Local Corz integration for Lon 1.21.11

This build uses selected code and resources from the supplied CorzClient 2.0.1 archive. Its manifest declares All Rights Reserved. The Lucide notice accompanies the icon files. Keep this build separate from the existing public release.

## Adapted source and assets

| Lon feature | Source and integration |
| --- | --- |
| Silent Aim | Adapted aim points, angle math, target scoring, bounding-box reach, view capture and mouse deltas from SilentAim, EntityEyeUtils and MathClampUtils. Lon handles activation, combat conflicts, rotations, movement, mouse, camera and attack hooks. Humanize uses a bounded sensitivity step. |
| Swing Animation V2 | Adapted HandCustomer's transform switch and helper for both arms. The Lon renderer applies these at the vanilla item attack transform. The two styles that use equip progress assume a fully raised hand. |
| Auto Hit Crystal and Crystal Optimizer V2 | Ported the nearest-crystal scan with a rotate option and delay. Retained Lon's damage limit, visibility and interaction range checks. Optimizer includes a Weakness check, the existing temporary hide and an optional local removal mode. |
| Pearl Catch V3 | Adapted PearlCatch and FloorMathUtilsDirection with segment collision checks. Landing predictions do not account for all water currents or entity impacts. |
| Auto Spear, Sword PvP Bot and No Farm Lag | Integrated the piercing attack, one-shot slot selection, turn-speed profiles and item, orb, falling block and TNT filters. Lon manages inputs, movement and slot restoration. |
| Block Overlay and Auto Auction Flipper | Adapted color selection and the inventory capacity check. Lon renders the targeted face. Auction purchases and listings still need confirmations. |
| Graphics | Thirteen menu and HUD icons plus two target textures and the bloom texture are from the ZIP. Lon reads these once into its mask atlas and tints them. The UI retains Lon branding. |

## Remaining differences

The source is a mixed port. Lon retains its own Auto Mace V2, Anchor Macro V2, Auto Inventory Totem V2, outgoing Pearl Catch V2, player tracking, atmospheric renderer, spawner scan and trail rendering. The preset, reserve, targeting and visual options overlap with Corz. The full Corz rotation framework, bot navigation, sound filters, shader pipeline, persistent spawner database and all module settings are not included.

Scaffold and Auto Area Miner use reachable blocks. Auto Builder covers lines, floors and walls. It has no schematic loader or automatic purchasing. AC Alert reports repeated position corrections, which can also be latency. Custom Skin loads a local PNG. It does not replace entity models or play sounds.

## Archive review

Static inspection found a hidden PowerShell deletion command and hidden/system file attributes in CorzclientAttribUtils. SpotifyHUD launches a PowerShell script and performs remote lookups. Other packages contact external services, read the session username, delete saved profiles or issue server commands. These subsystems were excluded. No credential reading, external requests, process launches or file deletion were found in the reused targeting and graphics methods. This review does not establish the safety of the archive or its binaries.

Only selected Java excerpts were adapted to Lon. The original Corz build, scripts, packaged JAR and native code were not used. No Echo files are included. Local tests cover client behavior and an integrated test world. Live server behavior remains unverified.
