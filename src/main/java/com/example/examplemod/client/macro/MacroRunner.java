package com.example.examplemod.client.macro;

import com.example.examplemod.client.RealInput;
import com.example.examplemod.client.module.Module;
import com.example.examplemod.client.module.ModuleManager;
import com.example.examplemod.mixin.KeyMappingAccessor;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Runs one macro stack. A key press starts that folder, and the same key stops it. */
public final class MacroRunner {
    private enum Hold { NONE, JUMP, SNEAK, SPRINT, FORWARD, BACK, LEFT, RIGHT, ATTACK, USE }

    private static final class Frame {
        private SavedMacro macro;
        private int index;
        private int wait;
        private int loops;
        private int repeatLeft;
        private int repeatStart = -1;
        private int repeatEnd = -1;
        private List<MacroStep> list;
        private boolean runElse;
        private String watch = "";
        private String watchText = "";
        private int watchAmount;
        private boolean watchAbove;
        private int chatMark;
    }

    private static final ArrayDeque<Frame> STACK = new ArrayDeque<>();
    private static final Set<SavedMacro> HELD_KEYS = new HashSet<>();
    private static final Set<SavedMacro> POLL_SCRATCH = new HashSet<>();
    private static Hold held = Hold.NONE;
    private static int activatedSlot = -1;

    private MacroRunner() {
    }

    public static void tick(Minecraft client) {
        pollKeys(client);
        if (client.player == null) {
            if (!STACK.isEmpty()) {
                stopAll();
            }
            return;
        }
        int guard = 0;
        while (guard++ < 48 && !STACK.isEmpty()) {
            Frame frame = STACK.peek();
            if (frame.wait > 0) {
                if (ready(client, frame) || --frame.wait <= 0) {
                    finishWait(client, frame);
                    continue;
                }
                return;
            }
            if (frame.index >= stepsOf(frame).size()) {
                frame.loops++;
                boolean again = frame.macro.loop && (frame.macro.loopCount <= 0 || frame.loops < frame.macro.loopCount);
                if (again) {
                    frame.index = 0;
                    frame.repeatLeft = 0;
                    frame.repeatEnd = -1;
                    continue;
                }
                STACK.pop();
                if (STACK.isEmpty()) {
                    release(client);
                }
                continue;
            }
            if (!runStep(client, frame, stepsOf(frame).get(frame.index))) {
                return;
            }
        }
    }

    public static void start(SavedMacro macro) {
        if (macro == null || macro.steps == null || macro.steps.isEmpty()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        int slot = client.player == null ? -1 : client.player.getInventory().getSelectedSlot();
        stopAll();
        activatedSlot = slot;
        Frame frame = new Frame();
        frame.macro = macro;
        STACK.push(frame);
    }

    public static void stop(SavedMacro macro) {
        for (Frame frame : STACK) {
            if (frame.macro == macro) {
                stopAll();
                return;
            }
        }
    }

    public static void stopAll() {
        STACK.clear();
        release(Minecraft.getInstance());
    }

    public static boolean isRunning(SavedMacro macro) {
        for (Frame frame : STACK) {
            if (frame.macro == macro) {
                return true;
            }
        }
        return false;
    }

    /** The step currently waiting or running, or -1 when this macro is not on the stack. */
    public static int stepIndex(SavedMacro macro) {
        if (macro == null) {
            return -1;
        }
        for (Frame frame : STACK) {
            if (frame.list == null && frame.macro == macro && frame.index >= 0 && frame.index < macro.steps.size()) {
                return frame.index;
            }
        }
        return -1;
    }

    private static List<MacroStep> stepsOf(Frame frame) {
        return frame.list != null ? frame.list : frame.macro.steps;
    }

    private static void pollKeys(Minecraft client) {
        if (client.getWindow() == null) {
            return;
        }
        long window = client.getWindow().handle();
        Set<SavedMacro> down = POLL_SCRATCH;
        down.clear();
        for (SavedMacro macro : MacroLibrary.all()) {
            if (macro.system) {
                continue;
            }
            if (!MacroLibrary.isKeyDown(macro.keyCode, window)) {
                continue;
            }
            down.add(macro);
            if (!HELD_KEYS.contains(macro) && client.gui.screen() == null) {
                if (isRunning(macro)) {
                    stop(macro);
                } else {
                    start(macro);
                }
            }
        }
        HELD_KEYS.clear();
        HELD_KEYS.addAll(down);
    }

    /** @return false when the step needs later ticks */
    private static boolean runStep(Minecraft client, Frame frame, MacroStep step) {
        MacroKind kind = MacroKind.from(step.type);
        if (kind == null) {
            advance(frame);
            return true;
        }
        LocalPlayer player = client.player;
        return switch (kind) {
            case DELAY -> waitTicks(frame, step.flag ? step.amount : Math.max(1, step.amount / 50), Hold.NONE);
            case JUMP -> waitTicks(frame, step.amount, Hold.JUMP);
            case SNEAK -> waitTicks(frame, step.amount, Hold.SNEAK);
            case SPRINT -> waitTicks(frame, step.amount, Hold.SPRINT);
            case MOVE -> waitTicks(frame, step.amount, moveHold(step.text));
            case USE_ITEM -> waitTicks(frame, step.amount, Hold.USE);
            case MINE -> waitTicks(frame, step.amount, Hold.ATTACK);
            case GO_TO -> {
                double[] at = coords(step.text);
                if (at != null) {
                    lookAt(player, at[0] + 0.5, at[1] + 0.5, at[2] + 0.5);
                }
                yield waitTicks(frame, step.amount, Hold.FORWARD);
            }
            case CLICK -> {
                int times = Math.max(1, step.amount);
                boolean right = "RIGHT".equalsIgnoreCase(step.text);
                for (int count = 0; count < times; count++) {
                    if (right) {
                        RealInput.use(client);
                    } else {
                        RealInput.attack(client);
                    }
                }
                advance(frame);
                yield true;
            }
            case OPEN_CONTAINER, INTERACT_ENTITY -> {
                RealInput.use(client);
                advance(frame);
                yield true;
            }
            case SELECT_SLOT -> {
                select(client, step.text);
                advance(frame);
                yield true;
            }
            case SLOT_BACK -> {
                if (activatedSlot >= 0) {
                    RealInput.hotbar(client, activatedSlot);
                }
                advance(frame);
                yield true;
            }
            case DROP -> {
                drop(client, step);
                advance(frame);
                yield true;
            }
            case SWAP_SLOTS -> {
                MacroSlots.swap(client, parseSlot(step.text, step.amount), parseSlot(step.text2, step.amount2));
                advance(frame);
                yield true;
            }
            case CLICK_SLOT -> {
                MacroSlots.clickSlot(client, step.amount, step.text);
                advance(frame);
                yield true;
            }
            case CLOSE_GUI -> {
                player.closeContainer();
                if (client.gui.screen() != null) {
                    client.gui.setScreen(null);
                }
                advance(frame);
                yield true;
            }
            case ROTATE -> {
                rotate(player, step);
                advance(frame);
                yield true;
            }
            case AIM -> {
                aim(player, step);
                advance(frame);
                yield true;
            }
            case LOOK_AT_BLOCK -> {
                double[] at = coords(step.text);
                if (at != null) {
                    lookAt(player, at[0] + 0.5, at[1] + 0.5, at[2] + 0.5);
                }
                advance(frame);
                yield true;
            }
            case SEND_CHAT -> {
                send(client, step.text);
                advance(frame);
                yield true;
            }
            case DISCONNECT -> {
                if (player.connection != null && player.connection.getConnection() != null) {
                    player.connection.getConnection().disconnect(Component.literal("Disconnected by macro"));
                }
                stopAll();
                yield false;
            }
            case TOGGLE_MODULE -> {
                toggleModule(step.text);
                advance(frame);
                yield true;
            }
            case START_MACRO -> {
                SavedMacro other = MacroLibrary.byName(step.text);
                advance(frame);
                if (other != null && other != frame.macro && STACK.size() < 6) {
                    Frame child = new Frame();
                    child.macro = other;
                    STACK.push(child);
                }
                yield true;
            }
            case STOP_MACRO -> {
                if (step.text == null || step.text.isBlank()) {
                    stopAll();
                    yield false;
                }
                SavedMacro target = MacroLibrary.byName(step.text);
                if (target == null) {
                    advance(frame);
                    yield true;
                }
                boolean current = false;
                for (Frame running : STACK) {
                    if (running.macro == target) {
                        current = true;
                        break;
                    }
                }
                if (current) {
                    stopAll();
                    yield false;
                }
                advance(frame);
                yield true;
            }
            case REPEAT -> {
                int width = Math.max(1, step.amount);
                frame.repeatStart = frame.index + 1;
                frame.repeatEnd = Math.min(stepsOf(frame).size(), frame.index + 1 + width);
                frame.repeatLeft = Math.max(0, step.amount2 - 1);
                frame.index++;
                yield true;
            }
            case LABEL -> {
                advance(frame);
                yield true;
            }
            case IF -> {
                boolean passed = passes(client, step);
                List<MacroStep> list = stepsOf(frame);
                int next = frame.index + 1;
                boolean elseNext = next < list.size() && "ELSE".equals(list.get(next).type);
                frame.runElse = !passed && elseNext;
                if (passed) {
                    frame.index = elseNext ? next + 1 : next;
                } else if (elseNext) {
                    frame.index = next;
                } else {
                    frame.index = next + Math.max(1, step.amount2);
                }
                yield true;
            }
            case IF_ELSE -> {
                boolean passed = passes(client, step);
                advance(frame);
                List<MacroStep> branch = passed ? step.children : step.otherwise;
                if (branch != null && !branch.isEmpty()) {
                    Frame nested = new Frame();
                    nested.macro = frame.macro;
                    nested.list = branch;
                    STACK.push(nested);
                }
                yield true;
            }
            case ELSE -> {
                boolean run = frame.runElse;
                frame.runElse = false;
                advance(frame);
                if (run && step.children != null && !step.children.isEmpty()) {
                    Frame nested = new Frame();
                    nested.macro = frame.macro;
                    nested.list = step.children;
                    STACK.push(nested);
                }
                yield true;
            }
            case WAIT_HEALTH -> {
                boolean above = !"BELOW".equalsIgnoreCase(step.text);
                if ((above && player.getHealth() >= step.amount) || (!above && player.getHealth() <= step.amount)) {
                    advance(frame);
                    yield true;
                }
                frame.watch = "HEALTH";
                frame.watchAbove = above;
                frame.watchAmount = step.amount;
                yield waitTicks(frame, 200, Hold.NONE);
            }
            case WAIT_ITEM -> {
                if (inventoryHas(player, step.text)) {
                    advance(frame);
                    yield true;
                }
                frame.watch = "ITEM";
                frame.watchText = step.text;
                yield waitTicks(frame, step.amount, Hold.NONE);
            }
            case WAIT_GUI -> {
                if (screenMatches(client, step.text)) {
                    advance(frame);
                    yield true;
                }
                frame.watch = "GUI";
                frame.watchText = step.text;
                yield waitTicks(frame, step.amount, Hold.NONE);
            }
            case WAIT_CHAT -> {
                frame.watch = "CHAT";
                frame.watchText = step.text;
                frame.chatMark = MacroChat.cursor();
                yield waitTicks(frame, step.amount, Hold.NONE);
            }
            case WAIT_COOLDOWN -> {
                if (!onCooldown(player)) {
                    advance(frame);
                    yield true;
                }
                frame.watch = "COOLDOWN";
                yield waitTicks(frame, step.amount, Hold.NONE);
            }
        };
    }

    private static boolean waitTicks(Frame frame, int ticks, Hold hold) {
        frame.wait = Math.max(1, ticks);
        Minecraft client = Minecraft.getInstance();
        if (hold == Hold.NONE) {
            release(client);
        } else {
            press(client, hold);
        }
        return false;
    }

    private static void finishWait(Minecraft client, Frame frame) {
        frame.wait = 0;
        frame.watch = "";
        release(client);
        advance(frame);
    }

    private static void advance(Frame frame) {
        frame.index++;
        if (frame.repeatEnd >= 0 && frame.index >= frame.repeatEnd && frame.repeatLeft > 0) {
            frame.repeatLeft--;
            frame.index = frame.repeatStart;
        }
    }

    private static boolean ready(Minecraft client, Frame frame) {
        LocalPlayer player = client.player;
        return switch (frame.watch) {
            case "CHAT" -> MacroChat.seenSince(frame.chatMark, frame.watchText);
            case "HEALTH" -> player != null && (frame.watchAbove
                ? player.getHealth() >= frame.watchAmount
                : player.getHealth() <= frame.watchAmount);
            case "ITEM" -> player != null && inventoryHas(player, frame.watchText);
            case "GUI" -> screenMatches(client, frame.watchText);
            case "COOLDOWN" -> player != null && !onCooldown(player);
            default -> false;
        };
    }

    private static boolean passes(Minecraft client, MacroStep step) {
        LocalPlayer player = client.player;
        if (player == null) {
            return false;
        }
        return switch (step.text == null ? "" : step.text) {
            case "HOLDING" -> itemMatches(player.getMainHandItem(), step.text2);
            case "GROUND" -> player.onGround();
            case "GUI" -> screenMatches(client, step.text2);
            case "LOOKING" -> BlockStates.lookingAt(client, step.text2);
            default -> {
                boolean above = !"BELOW".equalsIgnoreCase(step.text2);
                yield above ? player.getHealth() >= step.amount : player.getHealth() <= step.amount;
            }
        };
    }

    private static void select(Minecraft client, String text) {
        LocalPlayer player = client.player;
        if (player == null || text == null || text.isBlank()) {
            return;
        }
        String trimmed = text.trim();
        if (trimmed.length() <= 2 && trimmed.chars().allMatch(Character::isDigit)) {
            int number = Integer.parseInt(trimmed);
            int slot = number >= 1 && number <= 9 ? number - 1 : Math.max(0, Math.min(8, number));
            RealInput.hotbar(client, slot);
            return;
        }
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < 36; slot++) {
            if (!itemMatches(inventory.getItem(slot), trimmed)) {
                continue;
            }
            if (slot < 9) {
                RealInput.hotbar(client, slot);
            } else if (client.gameMode != null && player.inventoryMenu != null) {
                client.gameMode.handleContainerInput(player.inventoryMenu.containerId, slot,
                    inventory.getSelectedSlot(), ContainerInput.SWAP, player);
            }
            return;
        }
    }

    private static int parseSlot(String text, int fallback) {
        if (text == null || text.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static void drop(Minecraft client, MacroStep step) {
        if (client.options == null || client.options.keyDrop == null || client.player == null) {
            return;
        }
        if (step.flag) {
            client.player.drop(true);
            return;
        }
        int times = Math.max(1, step.amount);
        KeyMapping mapping = client.options.keyDrop;
        if (mapping.isUnbound()) {
            return;
        }
        for (int count = 0; count < times; count++) {
            KeyMapping.click(((KeyMappingAccessor) mapping).lonClient$boundKey());
        }
    }

    private static void send(Minecraft client, String text) {
        if (client.player == null || client.player.connection == null || text == null || text.isBlank()) {
            return;
        }
        String message = text.strip();
        if (message.startsWith("/") && message.length() > 1) {
            client.player.connection.sendCommand(message.substring(1));
        } else {
            client.player.connection.sendChat(message);
        }
    }

    private static void toggleModule(String name) {
        if (name == null || name.isBlank()) {
            return;
        }
        for (Module module : ModuleManager.MODULES) {
            if (module.getName().equalsIgnoreCase(name.trim())) {
                module.toggle();
                return;
            }
        }
    }

    private static void rotate(LocalPlayer player, MacroStep step) {
        float yaw = parseFloat(step.text, player.getYRot());
        float pitch = parseFloat(step.text2, player.getXRot());
        if (step.flag) {
            player.setYRot(player.getYRot() + yaw);
            player.setXRot(player.getXRot() + pitch);
        } else {
            player.setYRot(yaw);
            player.setXRot(pitch);
        }
        player.setYHeadRot(player.getYRot());
    }

    private static void aim(LocalPlayer player, MacroStep step) {
        int forward = Math.max(0, step.amount);
        int back = Math.max(0, step.amount2);
        int left = Math.max(0, step.amount3);
        int right = Math.max(0, step.amount4);
        if (forward != 0 || back != 0) {
            player.setXRot(net.minecraft.util.Mth.clamp(player.getXRot() + forward - back, -90.0F, 90.0F));
        }
        if (left != 0 || right != 0) {
            player.setYRot(player.getYRot() + right - left);
            player.setYHeadRot(player.getYRot());
        }
    }

    private static void lookAt(LocalPlayer player, double x, double y, double z) {
        Vec3 eye = player.getEyePosition();
        double dx = x - eye.x;
        double dy = y - eye.y;
        double dz = z - eye.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        player.setYRot((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0));
        player.setXRot((float) (-Math.toDegrees(Math.atan2(dy, horizontal))));
    }

    private static Hold moveHold(String text) {
        if (text == null) {
            return Hold.FORWARD;
        }
        return switch (text.toUpperCase(Locale.ROOT)) {
            case "BACK" -> Hold.BACK;
            case "LEFT" -> Hold.LEFT;
            case "RIGHT" -> Hold.RIGHT;
            default -> Hold.FORWARD;
        };
    }

    private static void press(Minecraft client, Hold hold) {
        release(client);
        setHold(client, hold, true);
        held = hold;
    }

    private static void release(Minecraft client) {
        if (held == Hold.NONE || client == null) {
            held = Hold.NONE;
            return;
        }
        setHold(client, held, false);
        held = Hold.NONE;
    }

    private static void setHold(Minecraft client, Hold hold, boolean down) {
        if (client.options == null) {
            return;
        }
        KeyMapping mapping = switch (hold) {
            case JUMP -> client.options.keyJump;
            case SNEAK -> client.options.keyShift;
            case SPRINT -> client.options.keySprint;
            case FORWARD -> client.options.keyUp;
            case BACK -> client.options.keyDown;
            case LEFT -> client.options.keyLeft;
            case RIGHT -> client.options.keyRight;
            case ATTACK -> client.options.keyAttack;
            case USE -> client.options.keyUse;
            default -> null;
        };
        if (mapping != null) {
            mapping.setDown(down);
        }
    }

    private static boolean inventoryHas(LocalPlayer player, String query) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < 36; slot++) {
            if (itemMatches(inventory.getItem(slot), query)) {
                return true;
            }
        }
        return false;
    }

    private static boolean itemMatches(ItemStack stack, String query) {
        if (stack.isEmpty() || query == null || query.isBlank()) {
            return false;
        }
        String expected = query.toLowerCase(Locale.ROOT).replace(' ', '_');
        String description = stack.getItem().getDescriptionId().toLowerCase(Locale.ROOT);
        String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
        return description.contains(expected) || name.contains(expected);
    }

    private static boolean screenMatches(Minecraft client, String query) {
        Screen screen = client.gui.screen();
        if (query == null || query.isBlank()) {
            return screen != null;
        }
        if (screen == null) {
            return false;
        }
        String haystack = (screen.getTitle().getString() + " " + screen.getClass().getSimpleName()).toLowerCase(Locale.ROOT);
        return haystack.contains(query.toLowerCase(Locale.ROOT));
    }

    private static boolean onCooldown(LocalPlayer player) {
        ItemStack stack = player.getMainHandItem();
        return !stack.isEmpty() && player.getCooldowns().isOnCooldown(stack);
    }

    private static double[] coords(String text) {
        if (text == null) {
            return null;
        }
        String[] parts = text.trim().split("\\s+");
        if (parts.length < 3) {
            return null;
        }
        try {
            return new double[] {Double.parseDouble(parts[0]), Double.parseDouble(parts[1]), Double.parseDouble(parts[2])};
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static float parseFloat(String text, float fallback) {
        if (text == null || text.isBlank()) {
            return fallback;
        }
        try {
            return Float.parseFloat(text.trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
