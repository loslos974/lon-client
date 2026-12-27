package com.example.examplemod.client.render;

import com.example.examplemod.client.module.Module;
import static com.example.examplemod.client.module.ModuleManager.*;
import static com.example.examplemod.client.GuiMotion.lerpArgb;

public final class Style {
    private Style() {}
    public static final int BASE = 0xff10141c, RAIL = 0xff141923, SURFACE = 0xff1a202c, HOVER = 0xff242d3b;
    public static final int TEXT = 0xfff2f6fb, SOFT = 0xffb1bdcf, MUTED = 0xff8b99af, DIM = 0xff66738a;
    public static final int EDGE = 0xff2a3242, WARN = 0xffff827f, GOLD = 0xffffcd7b;

    public static Icon icon(Module m) {
        if (m == AIM_ASSIST || m == TARGET || m == KILL_AURA) return Icon.FOCUS;
        if (m == TRIGGER_BOT || m == AUTO_CLICKER) return Icon.MOUSE;
        if (m == MACE_SWAP || m == LUNGE_SWAP || m == SHIELD_BREAKER || m == W_TAP) return Icon.SWORD;
        if (m == ARROWS || m == JUMP_RESET || m == AUTO_JUMP) return Icon.MOVE;
        if (m == ANCHOR_MACRO || m == ANCHOR_AURA) return Icon.BOX;
        if (m == CRYSTAL_AURA || m == CRYSTAL_MACRO) return Icon.GEM;
        if (m == AUTO_TOTEM || m == NO_POP || m == SMALL_TOTEM) return Icon.TOTEM;
        if (m == ANTI_BOT || m == SMALL_SHIELD || m == ARMOR || m == SAFE_WALK || m == DROP_GUARD) return Icon.SHIELD;
        if (m == FRIEND_GUARD || m == ENTITY_ESP) return Icon.PERSON;
        if (m == ELYTRA_SWAP) return Icon.CHEST;
        if (m == KEY_PEARL || m == PEARL_CATCH) return Icon.PEARL;
        if (m == KEY_WIND) return Icon.WIND;
        if (m == AUTO_POT || m == POT_REFILL || m == FAST_XP || m == EFFECTS) return Icon.POT;
        if (m == AUTO_EAT) return Icon.APPLE;
        if (m == CROSSHAIR || m == HIT_MARKER) return Icon.CROSS;
        if (m == LOW_HEALTH) return Icon.HEART;
        if (m == ZOOM) return Icon.SEARCH;
        if (m == COOLDOWNS) return Icon.CLOCK;
        if (m == KEYSTROKES) return Icon.KEY;
        if (m == STATUS) return Icon.LON;
        if (m == COMBO || m == FULLBRIGHT || m == AUTO_SPRINT) return Icon.BOLT;
        return switch (m.category) {
            case COMBAT -> Icon.SWORD;
            case KIT -> Icon.BOX;
            case MOVEMENT -> Icon.MOVE;
            case VISUAL -> Icon.EYE;
            case HUD -> Icon.HUD;
            case SETTINGS -> Icon.GEAR;
            case BUILDING -> Icon.EDIT;
            case UTILITY -> Icon.BOLT;
        };
    }

    public static void toggle(Canvas c, float x, float y, float value, int accent) {
        if(c.glass()){
            c.round(x,y-9,32,18,9,lerpArgb(0x55a9c4dd,0xe643c2ff,value));
            c.round(x+1,y-8,30,7,4,0x26ffffff);
            float cx=x+9+14*value;
            c.circle(cx,y+1,7.6f,0x59002343);
            c.circle(cx,y,7,0xf4ffffff);
            c.circle(cx-1,y-2,4,0x8adcf6ff);
            return;
        }
        c.round(x, y - 9, 32, 18, 9, lerpArgb(0xff394356, accent, value));
        c.circle(x + 9 + 14 * value, y, 6, lerpArgb(0xffd9e1ed, 0xff101d22, value));
    }

    public static void logo(Canvas c, float x, float cy, float size, int accent) {
        c.icon(Icon.LON, x, cy - size / 2, size, accent);
        float end = c.text("Lon", x + size + 7, cy, size * .88f, TEXT, true);
        c.text("11", end + 4, cy, size * .88f, accent, true);
    }
}
