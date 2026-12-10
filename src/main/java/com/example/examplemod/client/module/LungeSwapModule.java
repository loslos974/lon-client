package com.example.examplemod.client.module;

import com.example.examplemod.client.macro.MacroLibrary;
import com.example.examplemod.client.macro.MacroRunner;
import com.example.examplemod.client.macro.SavedMacro;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** One press starts the saved lunge macro. The module keybind is that macro's keybind. */
public final class LungeSwapModule extends Module {

    public LungeSwapModule() {
        super("LUNGE SWAP", GLFW.GLFW_KEY_H, Category.COMBAT);
        if (this.getKeyCode() == GLFW.GLFW_KEY_UNKNOWN) {
            this.setKeyCode(GLFW.GLFW_KEY_H);
        }
        this.setEnabled(true);
        this.syncMacroKey();
    }

    @Override
    public boolean isActionBind() {
        return true;
    }

    @Override
    public void setKeyCode(int keyCode) {
        super.setKeyCode(keyCode);
        this.syncMacroKey();
    }

    @Override
    public void runKeyAction() {
        if (!this.isEnabled()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.gui.screen() != null) {
            return;
        }
        SavedMacro macro = MacroLibrary.system("lunge-spear");
        if (macro == null || MacroRunner.isRunning(macro)) {
            return;
        }
        MacroRunner.start(macro);
    }

    public void tick(Minecraft client) {
    }

    /** Kept so the left-click mixin still has a method to call. */
    public void afterLeftClick() {
    }

    private void syncMacroKey() {
        SavedMacro macro = MacroLibrary.system("lunge-spear");
        if (macro == null || macro.keyCode == this.getKeyCode()) {
            return;
        }
        macro.keyCode = this.getKeyCode();
        MacroLibrary.save();
    }
}
