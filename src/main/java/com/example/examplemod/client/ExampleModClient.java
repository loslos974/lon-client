package com.example.examplemod.client;

import com.example.examplemod.client.CaptureFrame;
import com.example.examplemod.client.module.Module;
import com.example.examplemod.client.module.ModuleManager;
import com.example.examplemod.client.module.TungPackSettings;
import com.example.examplemod.client.cosmetic.CosmeticManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class ExampleModClient implements ClientModInitializer {

    /**
     * Modules that override Module.render(LevelRenderContext). Kept as a fixed array so the
     * per-frame BEFORE_GIZMOS hook does not walk every registered module.
     */
    private static final Module[] RENDER_MODULES = {
        ModuleManager.STORAGE_ESP,
        ModuleManager.BLOCK_ESP,
        ModuleManager.BLOCK_OVERLAY,
        ModuleManager.ENTITY_ESP,
        ModuleManager.ITEM_ESP,
        ModuleManager.SPAWNER_ESP,
        ModuleManager.TRAJECTORY,
        ModuleManager.SCAFFOLD,
        ModuleManager.KILL_AURA,
        ModuleManager.WAYPOINTS,
        ModuleManager.KILL_EFFECT,
        ModuleManager.BREADCRUMBS,
        ModuleManager.SCHEMATIC_BUILDER,
        ModuleManager.JUMP_CIRCLES,
        ModuleManager.LANTERN_GLOW
    };

    @Override
    public void onInitializeClient() {
        new aurick.opsec.mod.OpsecClient().onInitializeClient();
        com.example.examplemod.client.macro.MacroLibrary.load();
        com.example.examplemod.client.module.WaypointModule.load();
        com.example.examplemod.client.macro.MacroChat.register();
        com.example.examplemod.client.module.NameMaskModule.register();
        com.example.examplemod.client.web.ClientWebPanel.start();
        TungPackSettings.register();
        com.example.examplemod.client.DefaultTexturePacks.register();
        com.example.examplemod.client.module.AtmosphereModule.registerSkyPack();
        CosmeticManager.initialize();
        ClientStudio.start();
        DonutModules.start();
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> ClientStudio.join());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientStudio.disconnect());
        com.example.examplemod.client.friends.Friends.start();
        boolean[] wasRightAltDown = {false};
        boolean[] wasModuleKeyDown = new boolean[GLFW.GLFW_KEY_LAST + 1];
        boolean[] wasMouseDown = new boolean[GLFW.GLFW_MOUSE_BUTTON_LAST + 1];
        boolean[] moduleKeyDown = new boolean[wasModuleKeyDown.length];
        boolean[] mouseDown = new boolean[wasMouseDown.length];
        int[] packSyncWait = {0};
        ModuleManager.APPLE_SKIN.registerTooltip();
        ModuleManager.BETTER_TOOLTIPS.register();
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> ModuleManager.SESSION_CLOCK.joined());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ModuleManager.SESSION_CLOCK.disconnected());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> com.example.examplemod.client.module.DonutTools.reset());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ModuleManager.SCHEMATIC_BUILDER.disconnected());


        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.KILL_AURA::tick);
        ClientTickEvents.START_CLIENT_TICK.register(client -> ModuleManager.ANTI_BOT.tick());
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.PEARL_CATCH::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.INSTA_CHARGE::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.ELYTRA_SWAP::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.POT_REFILL::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.POT_CLUTCH::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.AUTO_TOOL::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.CHEST_STEAL::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.STORAGE_MEMORY::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.DURABILITY::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.INVENTORY_ALERTS::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.INVENTORY_MOVE::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.BLOCK_ESP::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.AUTO_EAT::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.ANTI_AFK::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.AUTO_POT::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.ANCHOR_AURA::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.CRYSTAL_AURA::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.SHIELD_BREAKER::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.AUTO_JUMP::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.ANCHOR_MACRO::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.CRYSTAL_MACRO::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.LUNGE_SWAP::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.AUTO_TOTEM::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.AUTO_CLICKER::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.TRIGGER_BOT::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.TRIGGER_BOT_V2::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.JUMP_RESET::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.AUTO_TRAP::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.AIM_ASSIST::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.AIM_ASSIST_V2::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.AUTO_INVENTORY_TOTEM::tick);
        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager.SCHEMATIC_BUILDER::startTick);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ModuleManager.SCHEMATIC_BUILDER.finishTick(client);
            ModuleManager.JUMP_CIRCLES.tick(client);
            ModuleManager.LOW_HEALTH.tick(client);
            ModuleManager.WEATHER_NOTIFIER.tick(client);
            ModuleManager.LANTERN_GLOW.tickLantern(client);
            // The pack selection only changes from the resource pack screen or the toggle, so twice a second is plenty.
            if (packSyncWait[0]-- <= 0) {
                packSyncWait[0] = 9;
                TungPackSettings.sync(client);
            }
            CosmeticManager.tick(client);
            ModuleManager.FREECAM.tick(client);
            ModuleManager.FREE_LOOK.tick(client);
            ModuleManager.SURVIVAL_FLY.tick(client);
            ModuleManager.HUD.recordClientTick(System.nanoTime());
            ModuleManager.KEY_PEARL.tick(client);
            com.example.examplemod.client.macro.MacroRunner.tick(client);
            ModuleManager.ATMOSPHERE.tick(client);
            ModuleManager.STAFF_LIST.tick(client);
            ModuleManager.ANTI_VANISH.tick(client);
            ModuleManager.GOLIATH_RTP.tick(client);
            com.example.examplemod.client.module.DonutTools.tick(client);
            DonutModules.tick(client);
            ModuleManager.MEDAL_WARN.tick(client);
            ModuleManager.WAYPOINTS.tick(client);
            ModuleManager.MACE_SWAP.tick(client);
            ModuleManager.KILL_EFFECT.tick(client);
            ModuleManager.RECORDER.tick(client);
            ClientStudio.tick(client);
            com.example.examplemod.client.InventoryToolkitScreen.tick(client);
            com.example.examplemod.client.SessionToolsScreen.tick(client);
            com.example.examplemod.client.media.MediaLibrary.tick();
            com.example.examplemod.client.web.ClientWebPanel.tick(client);
            com.example.examplemod.client.friends.Friends.tick(client);
            // Key state arrays are reused every tick instead of being reallocated.
            Arrays.fill(moduleKeyDown, false);
            Arrays.fill(mouseDown, false);
            long window = client.getWindow().handle();
            List<Module> modules = ModuleManager.MODULES;
            for (int index = 0, count = modules.size(); index < count; index++) {
                Module module = modules.get(index);
                int keyCode = module.getKeyCode();
                // Unbound modules have nothing to poll, except Free Look which needs a release edge.
                if (keyCode == GLFW.GLFW_KEY_UNKNOWN && !(module instanceof com.example.examplemod.client.module.FreeLookModule)) {
                    continue;
                }
                boolean down = module.isKeyDown(window);
                boolean wasDown;
                if (Module.isMouseBind(keyCode)) {
                    int button = keyCode - Module.MOUSE_BIND_BASE;
                    if (button < 0 || button >= mouseDown.length) {
                        continue;
                    }
                    mouseDown[button] = down;
                    wasDown = wasMouseDown[button];
                } else {
                    if (keyCode < 0 || keyCode >= moduleKeyDown.length) {
                        continue;
                    }
                    moduleKeyDown[keyCode] = down;
                    wasDown = wasModuleKeyDown[keyCode];
                }
                if (module instanceof com.example.examplemod.client.module.FreeLookModule freeLook) {
                    freeLook.updateKeyState(down && client.gui.screen() == null);
                    continue;
                }
                if (down && !wasDown && client.gui.screen() == null) {
                    if (module.isActionBind()) {
                        module.runKeyAction();
                    } else {
                        module.toggle();
                    }
                }
            }
            System.arraycopy(moduleKeyDown, 0, wasModuleKeyDown, 0, wasModuleKeyDown.length);
            System.arraycopy(mouseDown, 0, wasMouseDown, 0, wasMouseDown.length);

            boolean rightAltDown = GLFW.glfwGetKey(client.getWindow().handle(), GLFW.GLFW_KEY_RIGHT_ALT) == GLFW.GLFW_PRESS;
            if (rightAltDown && !wasRightAltDown[0]) {
                if (client.gui.screen() instanceof ClickGuiScreen clickGui) {
                    clickGui.onClose();
                } else if (client.gui.screen() == null) {
                    client.gui.setScreen(new ClickGuiScreen());
                }
            }
            wasRightAltDown[0] = rightAltDown;
        });

        ServerTickEvents.END_SERVER_TICK.register(ModuleManager.ANTI_HUNGER::serverTick);

        LevelRenderEvents.BEFORE_GIZMOS.register(context -> {
            CaptureFrame.stashWorld();
            MotionHud.footprints();
            ActionMotion.blocks();
            for (Module module : RENDER_MODULES) {
                long start = ClientStudio.begin();
                module.render(context);
                ClientStudio.end(module, start);
            }
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "custom_hud"),
            (graphics, deltaTracker) -> {
                long start = ClientStudio.begin();
                ModuleManager.HUD.render(graphics);
                ActionMotion.hud(graphics);
                ClientStudio.end(ModuleManager.HUD, start);
            });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "builder_status"),
            (graphics, deltaTracker) -> {
                long start = ClientStudio.begin();
                ModuleManager.SCHEMATIC_BUILDER.renderStatus(graphics);
                ClientStudio.end(ModuleManager.SCHEMATIC_BUILDER, start);
            });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "staff_list"),
            (graphics, deltaTracker) -> {
                long start = ClientStudio.begin();
                ModuleManager.STAFF_LIST.renderHud(graphics);
                ClientStudio.end(ModuleManager.STAFF_LIST, start);
            });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "anti_vanish"),
            (graphics, deltaTracker) -> {
                long start = ClientStudio.begin();
                ModuleManager.ANTI_VANISH.renderHud(graphics);
                ClientStudio.end(ModuleManager.ANTI_VANISH, start);
            });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "performance"),
            (graphics, deltaTracker) -> {
                long start = ClientStudio.begin();
                ModuleManager.PERFORMANCE.renderHud(graphics);
                ClientStudio.end(ModuleManager.PERFORMANCE, start);
            });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "hacker_shader"),
            (graphics, deltaTracker) -> {
                long start = ClientStudio.begin();
                ModuleManager.HACKER_SHADERS.renderOverlay(graphics);
                ClientStudio.end(ModuleManager.HACKER_SHADERS, start);
            });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "shield_status"),
            (graphics, deltaTracker) -> {
                long start = ClientStudio.begin();
                ModuleManager.SHIELD_STATUS.render(graphics);
                ClientStudio.end(ModuleManager.SHIELD_STATUS, start);
            });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "text_stuff"),
            (graphics, deltaTracker) -> {
                long start = ClientStudio.begin();
                ModuleManager.TEXT_STUFF.render(graphics);
                ClientStudio.end(ModuleManager.TEXT_STUFF, start);
            });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "medal_warn"),
            (graphics, deltaTracker) -> {
                long start = ClientStudio.begin();
                ModuleManager.MEDAL_WARN.render(graphics);
                ClientStudio.end(ModuleManager.MEDAL_WARN, start);
            });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "entity_esp"),
            (graphics, deltaTracker) -> {
                long start = ClientStudio.begin();
                ModuleManager.ENTITY_ESP.renderIcons(graphics);
                ClientStudio.end(ModuleManager.ENTITY_ESP, start);
            });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "waypoints"),
            (graphics, deltaTracker) -> {
                long start = ClientStudio.begin();
                ModuleManager.WAYPOINTS.renderLabels(graphics);
                ClientStudio.end(ModuleManager.WAYPOINTS, start);
            });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "combo_counter"),
            (graphics, deltaTracker) -> {
                long start = ClientStudio.begin();
                ModuleManager.COMBO_COUNTER.render(graphics);
                ClientStudio.end(ModuleManager.COMBO_COUNTER, start);
            });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "entity_arrows"),
            (graphics, deltaTracker) -> {
                long start = ClientStudio.begin();
                ModuleManager.ENTITY_ARROWS.render(graphics);
                ClientStudio.end(ModuleManager.ENTITY_ARROWS, start);
            });
    }
}
