# Lon 11 for Fabric 1.21.11

The current source registers 177 entries, including actions, settings and HUD widgets. It adapts Lon 26.2 for the older game version. The backup's Crystal Macro source contained an internal decompiler error, so the held macro uses the working 26.2 implementation.

## Combat

Aim Assist · Aim Assist V2 · Trigger Bot V2 · Aim Assist V3 · Crystal Macro · Auto Inventory Totem · Trigger Bot · Kill Aura · Shield Breaker · Mace Swap · W Tap · Jump Reset · Auto Clicker · Crystal Aura · Anchor Aura · Friend Guard · Anti Bot · Insta Charge · Pot Clutch · Auto Trap · Golden 3 Block · Crystal Optimizer · Teams · Auto Mace · Mace Swap V2 · Dive Bomb · Spear Assist · Totem Hit · Pearl Ready · Bow Ready · Buff Warnings · Aim Assist V4 · Trigger Bot V3 · Crystal Macro V3 · Shield Breaker V2 · Mace Swap V3 · Auto Cart · Auto Web · Quick Crossbow · Auto Hit Crystal · Auto Inventory Totem V2 · Crystal Optimizer V2 · Auto Mace V2 · Silent Aim · Auto Spear · Sword PvP Bot

## Items

Auto Totem · Key Pearl · Wind Charge · Pearl Catch · Anchor Macro · Lunge Swap · Elytra Swap · Auto Pot · Pot Refill · Auto Eat · XP Bottles · Drop Guard · Fast Use · Inventory Alerts · Auto Tool · Better Tooltips · Map Tooltip · Anti Hunger · Coord Snapper · Weather Notifier · Arrival · Border Alert · Chest Util · Storage Memory · Restock · Loadout Compare · Chest Search · Villager Notes · Waypoints · Waypoint Routes · World Journal · Replenish · Spear Lunge V2 · Pearl Grapple · Quick Gap · Smart Pot · Auto MLG · Smart Refill · Auto Armor · Inventory Profiles · Weapon Cycle · Armor Warning · Anchor Macro V2 · Pearl Catch V2 · Auto Area Miner · Auto Auction Flipper · Auto Builder

## Movement

Auto Sprint · Safe Walk · Auto Jump · Toggle Sneak · Inventory Move · Auto Walk · Step · No Slow · No Fall · Anti AFK · Fly · Scaffold

## Visuals

Zoom · Low Fire · Small Shield · Small Totem · No Hurt Cam · No Totem Flash · Player Outline · Trajectory · Fullbright · Hit Sound · Target ESP · Viewmodel · Camera Clip · Item ESP · No Render · Kill Effect · Pop Particles · Breadcrumbs · Jump Circles · Block Overlay · Storage ESP · Spawner ESP · Block ESP · Free Look · Freecam · Aim Visualizer · Damage Numbers · Hit Particles · Custom Swing · Atmospheric Particles · Swing Animation V2 · No Farm Lag · Spawner Finder V2 · Trails V2 · Custom Skin

## HUD

Status · Target HUD · Armor HUD · Item Counter · Combat Stats · Cooldowns · Effects · Active Modules · Keystrokes · Hotkeys · Coordinates · Crosshair · Hit Marker · Low Health · Player Arrows · Shield Status · Durability · AppleSkin · CPS Tester · Staff List · Anti Vanish · Vitals · Session Clock · Offhand · Mace Indicator · Totem Pop Counter · Target HUD V2 · Fight Recap · Death Waypoint · Dynamic Island

## Interface

HUD Layout · Notifications · Animations · Session Replay · Net Timeline · Performance · AC Alert

## Differences from 26.2

- Combat Stats combines combo, reach and click counts. Player Outline covers player ESP. The held Crystal Macro uses visible slot changes. Some existing modules such as Crystal Aura and Anchor Aura retain the lighter crosshair-based implementation.
- Storage ESP and Spawner ESP show markers in loaded chunks. Block ESP scans a 25-block cube in batches. Tooltips show text summaries. The notebook stores contents and trades from opened screens. Routes use saved point order. Session Replay shows a 30-second path graph. Timeline samples ping and FPS.
- Anti Vanish reports spectator and tab-list differences only. Fly and movement changes depend on the server. Anti Hunger runs in private singleplayer.
- Remaining work includes the complete atmosphere and shader suite, cosmetics, region mapping, schematic tools, server-specific trading and travel commands, media recording, media library and streaming integrations. The current build focuses on PvP. Local launcher profiles do not provide Microsoft authentication.
