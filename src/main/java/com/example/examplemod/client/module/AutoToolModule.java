package com.example.examplemod.client.module;

import com.example.examplemod.client.RealInput;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Presses the hotbar key for a faster tool while you mine, then the old slot. */
public final class AutoToolModule extends Module {
    private boolean legit = readBool("auto_tool_legit", false);
    private boolean scroll = readBool("auto_tool_scroll", false);
    private int delay = readDelay();
    private int returnSlot = -1;
    private int idle;
    private int wait;
    private int steppingTo = -1;

    public AutoToolModule() {
        super("AUTO TOOL", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN, Category.MISC);
    }

    public boolean isLegit() {
        return this.legit;
    }

    public boolean scrolls() {
        return this.scroll;
    }

    public int getDelay() {
        return this.delay;
    }

    public void toggleLegit() {
        this.legit = !this.legit;
        saveSetting("auto_tool_legit", Boolean.toString(this.legit));
    }

    public void toggleScroll() {
        this.scroll = !this.scroll;
        saveSetting("auto_tool_scroll", Boolean.toString(this.scroll));
    }

    public void setDelay(int delay) {
        this.delay = Math.max(0, Math.min(20, delay));
        saveSetting("auto_tool_delay", Integer.toString(this.delay));
    }

    public void tick(Minecraft client) {
        if (!this.isEnabled() || client.player == null || client.gameMode == null || client.gui.screen() != null) {
            this.returnSlot = -1;
            this.steppingTo = -1;
            return;
        }
        boolean mining = client.gameMode.isDestroying()
            && client.hitResult instanceof BlockHitResult blockHit
            && blockHit.getType() == HitResult.Type.BLOCK;
        int current = client.player.getInventory().getSelectedSlot();
        if (!mining) {
            this.steppingTo = -1;
            if (this.returnSlot < 0) {
                return;
            }
            if (++this.idle <= this.returnDelay()) {
                return;
            }
            this.moveToward(client, current, this.returnSlot);
            if (client.player.getInventory().getSelectedSlot() == this.returnSlot || !this.scroll || !this.legit) {
                if (!this.legit || !this.scroll) {
                    this.returnSlot = -1;
                } else if (current == this.returnSlot) {
                    this.returnSlot = -1;
                }
            }
            return;
        }
        this.idle = 0;
        BlockState state = client.level.getBlockState(((BlockHitResult) client.hitResult).getBlockPos());
        int best = current;
        float bestSpeed = speed(client.player.getInventory().getItem(current), state);
        for (int slot = 0; slot < 9; slot++) {
            float tool = speed(client.player.getInventory().getItem(slot), state);
            if (tool > bestSpeed) {
                bestSpeed = tool;
                best = slot;
            }
        }
        if (best == current || bestSpeed <= 1.0F) {
            return;
        }
        if (this.returnSlot < 0) {
            this.returnSlot = current;
        }
        if (!this.legit) {
            RealInput.hotbar(client, best);
            return;
        }
        if (this.steppingTo != best) {
            this.steppingTo = best;
            this.wait = 0;
        }
        if (this.wait > 0) {
            this.wait--;
            return;
        }
        int next = this.scroll ? toward(current, best) : best;
        if (next != current) {
            RealInput.hotbar(client, next);
        }
        this.wait = Math.max(1, this.delay);
    }

    private void moveToward(Minecraft client, int current, int target) {
        if (!this.legit) {
            RealInput.hotbar(client, target);
            return;
        }
        if (this.wait > 0) {
            this.wait--;
            return;
        }
        int next = this.scroll ? toward(current, target) : target;
        if (next != current) {
            RealInput.hotbar(client, next);
        }
        this.wait = Math.max(1, this.delay);
    }

    private int returnDelay() {
        return this.legit ? Math.max(1, this.delay) : 4;
    }

    private static int toward(int current, int target) {
        int forward = Math.floorMod(target - current, 9);
        int backward = Math.floorMod(current - target, 9);
        return forward <= backward ? Math.floorMod(current + 1, 9) : Math.floorMod(current - 1, 9);
    }

    private static float speed(ItemStack stack, BlockState state) {
        return stack.getDestroySpeed(state);
    }

    private static boolean readBool(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }

    private static int readDelay() {
        String value = getSavedSetting("auto_tool_delay");
        if (value == null) {
            return 4;
        }
        try {
            return Math.max(0, Math.min(20, Integer.parseInt(value)));
        } catch (NumberFormatException ignored) {
            return 4;
        }
    }
}
