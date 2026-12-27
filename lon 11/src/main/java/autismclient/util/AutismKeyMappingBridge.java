package autismclient.util;

import com.example.examplemod.mixin.KeyMappingClickAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Touch just the requested game binding, never synthesize OS input or trigger other binds. */
public record AutismKeyMappingBridge(KeyMapping mapping) {
    public static AutismKeyMappingBridge of(KeyMapping key) { return new AutismKeyMappingBridge(key); }

    public boolean autism$isActuallyDown() {
        var key=KeyBindingHelper.getBoundKeyOf(mapping);
        var window=Minecraft.getInstance().getWindow();
        if (key.getValue()<0) return false;
        return key.getType()==InputConstants.Type.MOUSE
            ? GLFW.glfwGetMouseButton(window.handle(),key.getValue())==GLFW.GLFW_PRESS
            : key.getType()==InputConstants.Type.KEYSYM && InputConstants.isKeyDown(window,key.getValue());
    }
    public void autism$resetPressedState() { mapping.setDown(autism$isActuallyDown()); }
    public void autism$simulatePress(boolean pressed) {
        if(pressed) {
            var key=(KeyMappingClickAccessor)(Object)mapping;
            key.lonClient$setClicks(key.lonClient$clickCount()+1);
            mapping.setDown(true);
        } else autism$resetPressedState();
    }
}
