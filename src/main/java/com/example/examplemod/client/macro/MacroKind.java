package com.example.examplemod.client.macro;

/** Action kinds taken from the Autism Client macro list. Inventory audit is intentionally absent. */
public enum MacroKind {
    JUMP("MOVE", "Jump"),
    SNEAK("MOVE", "Sneak"),
    SPRINT("MOVE", "Sprint"),
    MOVE("MOVE", "Move"),
    ROTATE("MOVE", "Rotate"),
    AIM("MOVE", "Aim"),
    LOOK_AT_BLOCK("MOVE", "Look at block"),
    GO_TO("MOVE", "Go to"),
    SELECT_SLOT("ITEMS", "Select slot"),
    SLOT_BACK("ITEMS", "Slot back"),
    USE_ITEM("ITEMS", "Use item"),
    DROP("ITEMS", "Drop"),
    SWAP_SLOTS("ITEMS", "Swap slots"),
    CLICK_SLOT("ITEMS", "Click slot"),
    CLOSE_GUI("ITEMS", "Close screen"),
    CLICK("COMBAT", "Click"),
    MINE("COMBAT", "Mine"),
    OPEN_CONTAINER("COMBAT", "Open block"),
    INTERACT_ENTITY("COMBAT", "Interact"),
    DELAY("WAIT", "Delay"),
    WAIT_HEALTH("WAIT", "Wait health"),
    WAIT_ITEM("WAIT", "Wait item"),
    WAIT_GUI("WAIT", "Wait screen"),
    WAIT_CHAT("WAIT", "Wait chat"),
    WAIT_COOLDOWN("WAIT", "Wait cooldown"),
    REPEAT("FLOW", "Repeat"),
    LABEL("FLOW", "Label"),
    IF("FLOW", "If"),
    IF_ELSE("FLOW", "If else"),
    ELSE("FLOW", "Else"),
    START_MACRO("FLOW", "Start macro"),
    STOP_MACRO("FLOW", "Stop macro"),
    TOGGLE_MODULE("FLOW", "Toggle module"),
    SEND_CHAT("CHAT", "Send chat"),
    DISCONNECT("CHAT", "Disconnect");

    public static final String[] FOLDERS = {"MOVE", "ITEMS", "COMBAT", "WAIT", "FLOW", "CHAT"};

    public final String folder;
    public final String title;

    MacroKind(String folder, String title) {
        this.folder = folder;
        this.title = title;
    }

    public static MacroKind from(String type) {
        if (type == null || type.isBlank() || "INVENTORY_AUDIT".equals(type)) {
            return null;
        }
        try {
            return valueOf(type);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public MacroStep create() {
        MacroStep step = new MacroStep();
        step.type = this.name();
        switch (this) {
            case DELAY -> step.amount = 500;
            case CLICK -> {
                step.text = "LEFT";
                step.amount = 1;
            }
            case MOVE -> {
                step.text = "FORWARD";
                step.amount = 10;
            }
            case WAIT_HEALTH -> {
                step.text = "BELOW";
                step.amount = 10;
            }
            case IF, IF_ELSE -> {
                step.text = "HEALTH";
                step.text2 = "BELOW";
                step.amount = 10;
                step.amount2 = 1;
                if (this == IF_ELSE) {
                    step.children = new java.util.ArrayList<>();
                    step.otherwise = new java.util.ArrayList<>();
                }
            }
            case AIM -> {
                step.amount = 0;
                step.amount2 = 0;
                step.amount3 = 0;
                step.amount4 = 0;
            }
            case ELSE -> step.children = new java.util.ArrayList<>();
            case REPEAT -> {
                step.amount = 1;
                step.amount2 = 2;
            }
            case SWAP_SLOTS -> {
                step.text = "0";
                step.text2 = "1";
            }
            case CLICK_SLOT -> {
                step.text = "LEFT";
                step.amount = 0;
            }
            case SELECT_SLOT -> step.text = "1";
            case ROTATE -> {
                step.text = "0";
                step.text2 = "0";
            }
            case LOOK_AT_BLOCK -> step.text = "0 0 0";
            case GO_TO -> {
                step.text = "0 0 0";
                step.amount = 20;
            }
            case WAIT_GUI, WAIT_CHAT, WAIT_COOLDOWN -> step.amount = 100;
            case JUMP, SNEAK, SPRINT, USE_ITEM, MINE -> step.amount = 1;
            case DROP -> step.amount = 1;
            default -> {
            }
        }
        return step;
    }

    public boolean cyclesText() {
        return this == CLICK || this == MOVE || this == WAIT_HEALTH || this == IF || this == IF_ELSE
            || this == CLICK_SLOT;
    }

    public String[] textOptions() {
        return switch (this) {
            case CLICK -> new String[] {"LEFT", "RIGHT"};
            case CLICK_SLOT -> new String[] {"LEFT", "RIGHT", "SHIFT"};
            case MOVE -> new String[] {"FORWARD", "BACK", "LEFT", "RIGHT"};
            case WAIT_HEALTH -> new String[] {"ABOVE", "BELOW"};
            case IF, IF_ELSE -> new String[] {"HEALTH", "HOLDING", "GROUND", "GUI", "LOOKING"};
            default -> new String[0];
        };
    }

    public boolean hasText() {
        return switch (this) {
            case SELECT_SLOT, SEND_CHAT, ROTATE, LOOK_AT_BLOCK, GO_TO, WAIT_ITEM, WAIT_GUI, WAIT_CHAT,
                LABEL, START_MACRO, STOP_MACRO, TOGGLE_MODULE, IF, MOVE, CLICK, WAIT_HEALTH, SWAP_SLOTS,
                CLICK_SLOT -> true;
            default -> false;
        };
    }

    public boolean hasText2() {
        return this == ROTATE || this == IF || this == IF_ELSE || this == SWAP_SLOTS;
    }

    public boolean hasAmount() {
        return switch (this) {
            case SEND_CHAT, CLOSE_GUI, LABEL, START_MACRO, STOP_MACRO, TOGGLE_MODULE, SELECT_SLOT,
                SLOT_BACK, LOOK_AT_BLOCK, ROTATE, DISCONNECT, INTERACT_ENTITY, OPEN_CONTAINER, SWAP_SLOTS,
                ELSE -> false;
            default -> true;
        };
    }

    public boolean hasAmount2() {
        return this == REPEAT || this == IF;
    }

    public boolean hasFlag() {
        return this == DELAY || this == DROP || this == ROTATE;
    }

    public String amountLabel(MacroStep step) {
        return switch (this) {
            case DELAY -> step.flag ? "TICKS" : "MS";
            case CLICK, DROP -> "COUNT";
            case CLICK_SLOT -> "SLOT";
            case REPEAT -> "STEPS";
            case WAIT_HEALTH -> "HEALTH";
            case IF, IF_ELSE -> "HEALTH";
            case WAIT_GUI, WAIT_CHAT, WAIT_COOLDOWN -> "TIMEOUT";
            default -> "TICKS";
        };
    }

    public String amount2Label() {
        return switch (this) {
            case SWAP_SLOTS -> "SLOT B";
            case IF -> "SKIP";
            default -> "TIMES";
        };
    }

    public String flagLabel(MacroStep step) {
        return switch (this) {
            case DELAY -> step.flag ? "UNIT: TICKS" : "UNIT: MS";
            case DROP -> step.flag ? "WHOLE STACK" : "ONE AT A TIME";
            default -> step.flag ? "RELATIVE" : "ABSOLUTE";
        };
    }

    public String textHint() {
        return switch (this) {
            case SWAP_SLOTS -> "from slot";
            case SELECT_SLOT -> "1-9 or item name";
            case SEND_CHAT -> "message or /command";
            case ROTATE -> "yaw";
            case LOOK_AT_BLOCK, GO_TO -> "x y z";
            case WAIT_ITEM -> "item name";
            case WAIT_GUI -> "screen name";
            case WAIT_CHAT -> "chat contains";
            case LABEL, START_MACRO, STOP_MACRO -> "name";
            case TOGGLE_MODULE -> "module name";
            case IF -> "item or screen";
            default -> "";
        };
    }

    public String summary(MacroStep step) {
        String text = step.text == null ? "" : step.text;
        return switch (this) {
            case DELAY -> step.flag ? "Delay " + step.amount + "t" : "Delay " + step.amount + "ms";
            case CLICK -> ( "RIGHT".equals(text) ? "Right click" : "Left click") + " x" + Math.max(1, step.amount);
            case MOVE -> "Move " + text.toLowerCase(java.util.Locale.ROOT) + " " + step.amount + "t";
            case JUMP -> "Jump " + step.amount + "t";
            case SNEAK -> "Sneak " + step.amount + "t";
            case SPRINT -> "Sprint " + step.amount + "t";
            case ROTATE -> "Rotate " + text + " " + step.text2;
            case AIM -> "Aim F" + step.amount + " B" + step.amount2 + " L" + step.amount3 + " R" + step.amount4;
            case IF_ELSE -> "If else " + text.toLowerCase(java.util.Locale.ROOT);
            case LOOK_AT_BLOCK -> "Look " + text;
            case GO_TO -> "Go to " + text;
            case SELECT_SLOT -> "Select " + text;
            case SLOT_BACK -> "Slot back";
            case USE_ITEM -> "Use item " + step.amount + "t";
            case DROP -> step.flag ? "Drop stack" : "Drop x" + step.amount;
            case SWAP_SLOTS -> "Swap " + text + " with " + step.text2;
            case CLICK_SLOT -> step.text + " click slot " + step.amount;
            case CLOSE_GUI -> "Close screen";
            case MINE -> "Mine " + step.amount + "t";
            case OPEN_CONTAINER -> "Open block";
            case INTERACT_ENTITY -> "Interact";
            case WAIT_HEALTH -> "Health " + text.toLowerCase(java.util.Locale.ROOT) + " " + step.amount;
            case WAIT_ITEM -> "Wait item " + text;
            case WAIT_GUI -> "Wait screen " + text;
            case WAIT_CHAT -> "Wait chat " + text;
            case WAIT_COOLDOWN -> "Wait cooldown";
            case REPEAT -> "Repeat " + step.amount + " x" + step.amount2;
            case LABEL -> "Label " + text;
            case IF -> "LOOKING".equals(text) ? "If looking " + BlockStates.shortName(step.text2) : "If " + text.toLowerCase(java.util.Locale.ROOT);
            case ELSE -> "Else" + (step.children == null || step.children.isEmpty() ? "" : " " + step.children.size());
            case START_MACRO -> "Start " + text;
            case STOP_MACRO -> text.isBlank() ? "Stop macros" : "Stop " + text;
            case TOGGLE_MODULE -> "Toggle " + text;
            case SEND_CHAT -> "Chat " + text;
            case DISCONNECT -> "Disconnect";
        };
    }
}
