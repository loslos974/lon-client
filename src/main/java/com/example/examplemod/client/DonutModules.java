package com.example.examplemod.client;

import com.example.examplemod.client.building.AuctionRestock;
import com.example.examplemod.client.module.Module;
import com.example.examplemod.client.module.Module.Category;
import com.example.examplemod.client.module.VisualOptions;
import com.example.examplemod.client.module.VisualOptions.Option;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Consumer;

/** Shortcuts are actions, so the same code runs from a tile, a key or the favorite wheel. */
public final class DonutModules {
    private DonutModules() {}
    private static LocalPlayer owner;
    private static long lastCommand;

    static class Switch extends Module implements VisualOptions {
        private final List<Option> options;
        private final String note;

        Switch(Category category, String name, String note, Option... options) {
            super(name, -1, category);
            this.note = note;
            this.options = List.of(options);
        }

        @Override public List<Option> visualOptions() { return options; }
        @Override public String panelNote() { return note; }
    }

    static final class Action extends Switch {
        private final String button;
        private final Consumer<Minecraft> perform;

        Action(Category category, String name, String button, String note, Consumer<Minecraft> perform, Option... options) {
            super(category, name, note, options);
            this.button = button;
            this.perform = perform;
        }

        String button() { return button; }
        @Override public boolean isActionBind() { return true; }
        @Override public void toggle() { runKeyAction(); }
        @Override public void runKeyAction() {
            var mc = Minecraft.getInstance();
            if (!ready(mc)) {
                Notice.show("Join a world and close your inventory first");
                return;
            }
            if (getCategory() == Category.DONUT && !onServer(mc)) return;
            perform.accept(mc);
        }
    }

    public static void register(List<Module> modules) {
        SellMacros.register(modules);
        CombatTools.register(modules);
        MarketTools.register(modules);
    }

    static void start() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> reset(mc));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) MarketTools.receipt(Minecraft.getInstance(), message.getString());
        });
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) ->
            MarketTools.unitPrice(Minecraft.getInstance(), stack, lines));
    }

    private static void reset(Minecraft mc) {
        SellMacros.reset();
        MarketTools.reset();
        CombatTools.reset(mc);
        owner = null;
        lastCommand = 0;
    }

    static void tick(Minecraft mc) {
        if (owner != mc.player) {
            reset(mc);
            owner = mc.player;
        }
        if (owner == null || mc.level == null || mc.gameMode == null) return;
        CombatTools.tick(mc);
        SellMacros.tick(mc);
        MarketTools.tick(mc);
    }

    static boolean ready(Minecraft mc) {
        var player = mc.player;
        return player != null && mc.gameMode != null && mc.level != null && player.isAlive()
            && !player.isSpectator() && player.containerMenu == player.inventoryMenu
            && player.inventoryMenu.getCarried().isEmpty();
    }

    static boolean onServer(Minecraft mc) {
        if (AuctionRestock.onDonut(mc)) return true;
        Notice.show("Connect to DonutSMP to use this shortcut");
        return false;
    }

    static void returnToGame(Minecraft mc) {
        if (mc.gui.screen() instanceof ClickGuiScreen || mc.gui.screen() instanceof StudioScreen) {
            mc.gui.setScreen(null);
        }
    }

    static boolean command(Minecraft mc, String command) {
        if (!ready(mc) || !onServer(mc) || mc.getConnection() == null) return false;
        Screen screen = mc.gui.screen();
        if (screen != null && !(screen instanceof ClickGuiScreen) && !(screen instanceof StudioScreen)) return false;
        long now = System.nanoTime();
        if (lastCommand != 0 && now-lastCommand < 1_000_000_000L) {
            Notice.show("Please wait a second between commands", false);
            return false;
        }
        if (SellMacros.busy()) {
            Notice.show("Finish the current sale first");
            return false;
        }
        lastCommand = now;
        returnToGame(mc);
        mc.player.connection.sendCommand(command);
        return true;
    }

    static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    }

    static boolean search(Minecraft mc, String command, String id) {
        if (!id.matches("[a-z0-9_]+")) return false;
        return command(mc, command + " " + id.replace('_', ' '));
    }

    static int count(LocalPlayer player, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int i=0; i<36; i++) {
            var stack = player.getInventory().getItem(i);
            if (stack.is(item)) total += stack.getCount();
        }
        return total;
    }
}
