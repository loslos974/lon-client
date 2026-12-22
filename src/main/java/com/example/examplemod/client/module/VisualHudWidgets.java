package com.example.examplemod.client.module;

import com.example.examplemod.client.ClientPreferences;
import com.example.examplemod.client.GuiMotion;
import com.example.examplemod.client.HudLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;

import java.lang.ref.WeakReference;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Widgets controlled directly by HUD settings and the layout editor. */
public final class VisualHudWidgets {
    private VisualHudWidgets() {
    }

    public abstract static class Widget extends Module {
        private final int element;
        final int width;
        final int height;

        Widget(String name, int element, int width, int height) {
            super(name);
            this.element = element;
            this.width = width;
            this.height = height;
        }

        @Override
        public final boolean isEnabled() {
            return ModuleManager.HUD.isElementEnabled(this.element);
        }

        @Override
        public final void setEnabled(boolean enabled) {
            if (enabled != this.isEnabled()) {
                ModuleManager.HUD.toggleElement(this.element);
                ModuleManager.HUD.saveSettings();
            }
        }

        @Override
        public final void toggle() {
            this.setEnabled(!this.isEnabled());
            this.announceToggle();
        }

        abstract void draw(GuiGraphicsExtractor graphics, Minecraft client, boolean preview);
    }

    public static final class ItemCounter extends Widget {
        private final Item[] tracked = {Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE,
            Items.TOTEM_OF_UNDYING, Items.END_CRYSTAL, Items.ENDER_PEARL, Items.OBSIDIAN,
            Items.RESPAWN_ANCHOR, Items.GLOWSTONE};
        private final ItemStack[] icons = new ItemStack[tracked.length];
        private final int[] counts = new int[tracked.length];
        private final int[] sample = {32, 4, 8, 128, 16, 64, 12, 24};
        private final long[] changed = new long[tracked.length];
        private WeakReference<LocalPlayer> owner = new WeakReference<>(null);
        private int tick = -1;

        ItemCounter() {
            super("ITEM COUNTER", HudModule.ITEM_COUNTER, 176, 46);
        }

        @Override public String panelNote() { return "Counts inventory, hotbar and offhand stacks separately by item."; }

        private void update(LocalPlayer player, long now) {
            boolean fresh = owner.get()!=player;
            if (!fresh && tick==player.tickCount) return;
            if (fresh) owner = new WeakReference<>(player);
            tick = player.tickCount;
            var inventory = player.getInventory();
            for (int i=0;i<tracked.length;i++) {
                int total=0;
                for (int slot=0;slot<37;slot++) {
                    ItemStack stack=slot==36 ? player.getOffhandItem() : inventory.getItem(slot);
                    if (stack.is(tracked[i])) total+=stack.getCount();
                }
                if (fresh) changed[i]=0;
                else if (counts[i]!=total) changed[i]=now;
                counts[i]=total;
            }
        }

        @Override void draw(GuiGraphicsExtractor g, Minecraft client, boolean preview) {
            long now=System.nanoTime();
            boolean demo=preview || client.player==null;
            if (!demo) update(client.player,now);
            HudLayout.plate(g,0,0,width,height,HudLayout.accentColor());
            for (int i=0;i<tracked.length;i++) {
                // ModuleManager initializes before Minecraft binds item components.
                if (icons[i] == null) icons[i] = new ItemStack(tracked[i]);
                int x=5+i%4*42,y=5+i/4*20;
                int n=demo?sample[i]:counts[i];
                float t=(now-changed[i])/300000000f;
                float pulse=!demo && ClientPreferences.anim("blend") && t>=0 && t<1
                    ? (float)Math.pow(Math.sin(Math.PI*t),2) : 0;
                g.pose().pushMatrix();
                g.pose().translate(x+8,y+8);
                g.pose().scale(1+.16f*pulse);
                g.item(icons[i],-8,-8);
                g.pose().popMatrix();
                String label=Integer.toString(n);
                int ink=n==0?HudLayout.mutedColor():HudLayout.textColor();
                g.text(client.font,label,x+40-client.font.width(label),y+4,
                    GuiMotion.lerpArgb(ink,HudLayout.accentColor(),pulse),false);
            }
        }
    }

    public static final class Vitals extends Widget {
        private WeakReference<LocalPlayer> lastPlayer = new WeakReference<>(null);
        private long lastFrame;
        private float health;
        private float food;

        Vitals() {
            super("VITALS", HudModule.VITALS, 108, 40);
        }

        @Override
        public String panelNote() {
            return "Animated health and hunger bars.";
        }

        @Override
        void draw(GuiGraphicsExtractor graphics, Minecraft client, boolean preview) {
            LocalPlayer player = client.player;
            boolean sample = player == null || player.isSpectator();
            int hp = sample ? 16 : Math.max(0, (int) Math.ceil(player.getHealth()));
            int maxHp = sample ? 20 : Math.max(1, (int) Math.ceil(player.getMaxHealth()));
            int foodLevel = sample ? 14 : player.getFoodData().getFoodLevel();
            float hpRatio = sample ? 0.8F : GuiMotion.clamp01(player.getHealth() / Math.max(1.0F, player.getMaxHealth()));
            float foodRatio = GuiMotion.clamp01(foodLevel / 20.0F);
            if (!preview) {
                long now = System.nanoTime();
                float dt = (now - this.lastFrame) / 1_000_000_000.0F;
                boolean samePlayer = this.lastPlayer.get() == player;
                boolean animate = samePlayer && this.lastFrame != 0L && dt <= 0.25F
                    && ClientPreferences.anim("blend");
                this.health = animate ? GuiMotion.damp(this.health, hpRatio, dt, 0.11F) : hpRatio;
                this.food = animate ? GuiMotion.damp(this.food, foodRatio, dt, 0.11F) : foodRatio;
                this.lastFrame = now;
                if (!samePlayer) {
                    this.lastPlayer = new WeakReference<>(player);
                }
            }

            HudLayout.plate(graphics, 0, 0, this.width, this.height, 0xFFFF8592);
            this.row(graphics, client, 5, "Health", hp + "/" + maxHp, preview ? hpRatio : this.health, 0xFFFF8592);
            this.row(graphics, client, 23, "Food", foodLevel + "/20", preview ? foodRatio : this.food, 0xFFF7C988);
        }

        private void row(GuiGraphicsExtractor graphics, Minecraft client, int y, String label, String value,
                         float progress, int accent) {
            int ink = HudLayout.textColor();
            int valueWidth = client.font.width(value);
            int right = this.width - 9;
            graphics.text(client.font, label, 9, y, ink, false);
            graphics.text(client.font, value, right - valueWidth, y, ink, false);
            graphics.fill(9, y + 10, right, y + 13, HudLayout.trackColor());
            int filled = Math.round((right - 9) * progress);
            if (filled > 0) {
                graphics.fill(9, y + 10, 9 + filled, y + 13, accent);
            }
        }
    }

    public static final class SessionClock extends Widget {
        private long joinedAt;
        private long shownSeconds = -1;
        private String time = "00:00";

        SessionClock() {
            super("SESSION CLOCK", HudModule.SESSION_CLOCK, 108, 20);
        }

        @Override
        public String panelNote() {
            return "Elapsed time in your world or server session.";
        }

        public void joined() {
            this.joinedAt = System.nanoTime();
            this.shownSeconds = -1;
        }

        public void disconnected() {
            this.joinedAt = 0L;
            this.shownSeconds = -1;
        }

        @Override
        void draw(GuiGraphicsExtractor graphics, Minecraft client, boolean preview) {
            long seconds = this.joinedAt == 0L ? 0L : (System.nanoTime() - this.joinedAt) / 1_000_000_000L;
            if (seconds != this.shownSeconds) {
                this.shownSeconds = seconds;
                long hours = seconds / 3600;
                this.time = (hours == 0 ? "" : hours + ":") + twoDigits(seconds / 60 % 60) + ":" + twoDigits(seconds % 60);
            }
            String value = preview && this.joinedAt == 0L ? "12:34" : this.time;
            HudLayout.plate(graphics, 0, 0, this.width, this.height, 0xFF8CDBEC);
            int ink = HudLayout.textColor();
            graphics.text(client.font, "Session", 9, HudLayout.SINGLE_Y + 1, ink, false);
            graphics.text(client.font, value, this.width - 9 - client.font.width(value), HudLayout.SINGLE_Y + 1, ink, false);
        }

        private static String twoDigits(long value) {
            return value < 10 ? "0" + value : Long.toString(value);
        }
    }
}
