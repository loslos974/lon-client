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
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class ExampleModClient implements ClientModInitializer {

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
        com.example.examplemod.client.friends.Friends.start();
        boolean[] wasRightAltDown = {false};
        boolean[] wasModuleKeyDown = new boolean[GLFW.GLFW_KEY_LAST + 1];
        boolean[] wasMouseDown = new boolean[GLFW.GLFW_MOUSE_BUTTON_LAST + 1];
        ModuleManager.APPLE_SKIN.registerTooltip();
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> ModuleManager.SESSION_CLOCK.joined());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ModuleManager.SESSION_CLOCK.disconnected());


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

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            TungPackSettings.sync(client);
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
            ModuleManager.MEDAL_WARN.tick(client);
            ModuleManager.WAYPOINTS.tick(client);
            ModuleManager.MACE_SWAP.tick(client);
            ModuleManager.KILL_EFFECT.tick(client);
            ModuleManager.RECORDER.tick(client);
            com.example.examplemod.client.media.MediaLibrary.tick();
            com.example.examplemod.client.web.ClientWebPanel.tick(client);
            com.example.examplemod.client.friends.Friends.tick(client);
            boolean[] moduleKeyDown = new boolean[wasModuleKeyDown.length];
            boolean[] mouseDown = new boolean[wasMouseDown.length];
            long window = client.getWindow().handle();
            for (Module module : ModuleManager.MODULES) {
                int keyCode = module.getKeyCode();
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
            for (Module module : ModuleManager.MODULES) {
                module.render(context);
            }
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "custom_hud"),
            (graphics, deltaTracker) -> ModuleManager.HUD.render(graphics));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "staff_list"),
            (graphics, deltaTracker) -> ModuleManager.STAFF_LIST.renderHud(graphics));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "anti_vanish"),
            (graphics, deltaTracker) -> ModuleManager.ANTI_VANISH.renderHud(graphics));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "performance"),
            (graphics, deltaTracker) -> ModuleManager.PERFORMANCE.renderHud(graphics));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "hacker_shader"),
            (graphics, deltaTracker) -> ModuleManager.HACKER_SHADERS.renderOverlay(graphics));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "shield_status"),
            (graphics, deltaTracker) -> ModuleManager.SHIELD_STATUS.render(graphics));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "text_stuff"),
            (graphics, deltaTracker) -> ModuleManager.TEXT_STUFF.render(graphics));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "medal_warn"),
            (graphics, deltaTracker) -> ModuleManager.MEDAL_WARN.render(graphics));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "entity_esp"),
            (graphics, deltaTracker) -> ModuleManager.ENTITY_ESP.renderIcons(graphics));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "waypoints"),
            (graphics, deltaTracker) -> ModuleManager.WAYPOINTS.renderLabels(graphics));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "combo_counter"),
            (graphics, deltaTracker) -> ModuleManager.COMBO_COUNTER.render(graphics));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "entity_arrows"),
            (graphics, deltaTracker) -> ModuleManager.ENTITY_ARROWS.render(graphics));
    }
}
