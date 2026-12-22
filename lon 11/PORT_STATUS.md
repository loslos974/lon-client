# Lon 11 for Fabric 1.21.11

This build registers 116 entries, including actions, settings and HUD widgets. It adapts Lon 26.2 for the older game version. The backup's Crystal Macro source contained an internal decompiler error, so the held macro uses the working 26.2 implementation.

## Combat

Aim Assist · Aim Assist V2 · Trigger Bot V2 · Crystal Macro · Auto Inventory Totem · Trigger Bot · Kill Aura · Shield Breaker · Mace Swap · W Tap · Jump Reset · Auto Clicker · Crystal Aura · Anchor Aura · Friend Guard · Anti Bot · Insta Charge · Pot Clutch · Auto Trap · Golden 3 Block · Crystal Optimizer · Teams

## Items

Auto Totem · Key Pearl · Wind Charge · Pearl Catch · Anchor Macro · Lunge Swap · Elytra Swap · Auto Pot · Pot Refill · Auto Eat · XP Bottles · Drop Guard · Fast Use · Inventory Alerts · Auto Tool · Better Tooltips · Map Tooltip · Anti Hunger · Coord Snapper · Weather Notifier · Arrival · Border Alert · Chest Util · Storage Memory · Restock · Loadout Compare · Chest Search · Villager Notes · Waypoints · Waypoint Routes · World Journal

## Movement

Auto Sprint · Safe Walk · Auto Jump · Toggle Sneak · Inventory Move · Auto Walk · Step · No Slow · No Fall · Anti AFK · Fly

## Visuals

Zoom · Low Fire · Small Shield · Small Totem · No Hurt Cam · No Totem Flash · Player Outline · Trajectory · Fullbright · Hit Sound · Viewmodel · Camera Clip · Item ESP · No Render · Kill Effect · Pop Particles · Breadcrumbs · Jump Circles · Block Overlay · Storage ESP · Spawner ESP · Block ESP · Free Look · Freecam

## HUD

Status · Target HUD · Armor HUD · Item Counter · Combat Stats · Cooldowns · Effects · Active Modules · Keystrokes · Coordinates · Crosshair · Hit Marker · Low Health · Player Arrows · Shield Status · Durability · AppleSkin · CPS Tester · Staff List · Anti Vanish · Vitals · Session Clock

## Interface

HUD Layout · Notifications · Animations · Session Replay · Net Timeline · Performance

## Differences from 26.2

- Combat Stats combines combo, reach and click counts. Player Outline covers player ESP. The held Crystal Macro uses visible slot changes. Some existing modules such as Crystal Aura and Anchor Aura retain the lighter crosshair-based implementation.
- Storage ESP and Spawner ESP show markers in loaded chunks. Block ESP scans a 25-block cube in batches. Tooltips show text summaries. The notebook stores contents and trades from opened screens. Routes use saved point order. Session Replay shows a 30-second path graph. Timeline samples ping and FPS.
- Anti Vanish reports spectator and tab-list differences only. Fly and movement changes depend on the server. Anti Hunger runs in private singleplayer.
- Remaining work includes the complete atmosphere and shader suite, cosmetics, region mapping, schematic tools, server-specific trading and travel commands, media recording, media library and streaming integrations. The current build focuses on PvP. Local launcher profiles do not provide Microsoft authentication.
