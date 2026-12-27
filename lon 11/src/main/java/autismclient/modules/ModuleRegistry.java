package autismclient.modules;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.HitResult;

import java.util.HashMap;
import java.util.Map;

public final class ModuleRegistry {
    private static final Map<String, Module> MODULES = new HashMap<>();

    private ModuleRegistry() {
    }

    public static void register(Module module) {
        MODULES.put(module.id(), module);
    }

    public static Module get(String id) {
        return MODULES.get(id);
    }

    public static boolean shouldCancelUseExcept(HitResult hit, InteractionHand hand, String moduleId) {
        return false;
    }

    public static boolean sneakHoldsShift() {
        return false;
    }
}
