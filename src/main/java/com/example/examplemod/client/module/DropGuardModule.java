package com.example.examplemod.client.module;

import com.example.examplemod.client.Notice;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** Prevent accidental manual throws from the hotbar or inventory. */
public final class DropGuardModule extends Module implements VisualOptions {
    private final Option mode = Option.choice("guard_scope", "Protect", 0, "Selected items", "Everything");
    private final Option enchanted = Option.choice("guard_enchanted", "Enchanted", 1, "Off", "On");
    private final Option named = Option.choice("guard_named", "Custom names", 1, "Off", "On");
    private final Option containers = Option.choice("guard_containers", "Filled containers", 1, "Off", "On");
    private final Option gear = Option.choice("guard_gear", "Tools and armor", 0, "Off", "On");
    private final List<Option> options = List.of(mode, enchanted, named, containers, gear);
    private final List<Option> all = List.of(mode);
    private long nextAlert;

    public DropGuardModule() { super("DROP GUARD", -1, Category.MISC); }

    @Override public List<Option> visualOptions() { return mode.index() == 1 ? all : options; }
    @Override public List<Option> allVisualOptions() { return options; }
    @Override public String panelNote() { return "Hold left Alt while dropping to allow it once."; }

    public boolean blockThrow(ItemStack stack) {
        if (!isEnabled() || stack == null || stack.isEmpty()) return false;
        Minecraft client = Minecraft.getInstance();
        if (GLFW.glfwGetKey(client.getWindow().handle(), GLFW.GLFW_KEY_LEFT_ALT) == GLFW.GLFW_PRESS) return false;
        if (!protects(stack)) return false;
        long now = System.nanoTime();
        if (now >= nextAlert) {
            Notice.show("Drop blocked · hold left Alt to allow");
            nextAlert = now + 1_000_000_000L;
        }
        return true;
    }

    private boolean protects(ItemStack stack) {
        if (mode.index() == 1 || (enchanted.index() == 1 && (stack.isEnchanted() || stack.has(DataComponents.STORED_ENCHANTMENTS)))
            || (named.index() == 1 && stack.has(DataComponents.CUSTOM_NAME))
            || (gear.index() == 1 && stack.isDamageableItem())) return true;
        if (containers.index() == 0) return false;
        var contents = stack.get(DataComponents.CONTAINER);
        var bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        return (contents != null && contents.nonEmptyItems().iterator().hasNext())
            || (bundle != null && !bundle.isEmpty());
    }
}
