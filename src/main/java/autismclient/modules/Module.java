package autismclient.modules;

import autismclient.api.module.Setting;
import autismclient.api.module.SettingOwner;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Settings and enable state used by the vendored Auto Totem and Scaffold. */
public abstract class Module implements SettingOwner {
    protected static final Minecraft MC = Minecraft.getInstance();

    private final String id;
    private final List<Setting<?, ?>> settings = new ArrayList<>();
    private final Map<String, String> values = new HashMap<>();
    private boolean enabled;

    protected Module(String id, String name, ModuleCategory category, String description) {
        this.id = id;
        ModuleRegistry.register(this);
    }

    public final String id() {
        return this.id;
    }

    public final boolean isEnabled() {
        return this.enabled;
    }

    public final void setEnabled(boolean enabled) {
        if (this.enabled == enabled) {
            return;
        }
        this.enabled = enabled;
        if (enabled) {
            this.onEnable();
        } else {
            this.onDisable();
        }
    }

    protected final <T, S extends Setting<T, S>> S add(S setting) {
        setting.attach(this);
        this.settings.add(setting);
        this.values.putIfAbsent(setting.id(), setting.defaultValue());
        return setting;
    }

    public void onEnable() {
    }

    public void onDisable() {
    }

    public void onGameLeft() {
    }

    protected void onOptionValueChanged(String settingId) {
    }

    public void preMovementTick() {
    }

    public void tick() {
    }

    public boolean ticksWhenDisabled() {
        return false;
    }

    public boolean hasDisabledTickWork() {
        return false;
    }

    public String info() {
        return "";
    }

    public boolean onPacketSend(Packet<?> packet) {
        return false;
    }

    public boolean shouldCancelAttack(HitResult hitResult) {
        return false;
    }

    public boolean shouldCancelUse(HitResult hitResult, InteractionHand hand) {
        return false;
    }

    protected final boolean bool(String settingId) {
        return Boolean.parseBoolean(this.value(settingId));
    }

    protected final int integer(String settingId) {
        try {
            return Integer.parseInt(this.value(settingId));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    protected final double decimal(String settingId) {
        try {
            return Double.parseDouble(this.value(settingId));
        } catch (NumberFormatException ignored) {
            return 0.0;
        }
    }

    protected final String choice(String settingId) {
        return this.value(settingId);
    }

    protected final List<String> list(String settingId) {
        String raw = this.value(settingId);
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (String part : raw.split("\\|")) {
            String item = part.trim();
            if (!item.isEmpty()) {
                out.add(item);
            }
        }
        return out;
    }

    public final String value(String settingId) {
        Setting<?, ?> setting = this.setting(settingId);
        String fallback = setting == null ? "" : setting.defaultValue();
        return this.values.getOrDefault(settingId, fallback);
    }

    @Override
    public final String settingValue(String name) {
        return this.values.get(name);
    }

    @Override
    public final void putSettingValue(String name, String value) {
        this.setValue(name, value);
    }

    public final void setValue(String settingId, String value) {
        Setting<?, ?> setting = this.setting(settingId);
        String stored = setting == null ? value : setting.defaultValue();
        if (setting != null && value != null) {
            stored = value;
        }
        String previous = this.values.put(settingId, stored);
        if (previous == null || !previous.equals(stored)) {
            this.onOptionValueChanged(settingId);
        }
    }

    private Setting<?, ?> setting(String settingId) {
        for (Setting<?, ?> setting : this.settings) {
            if (setting.id().equals(settingId)) {
                return setting;
            }
        }
        return null;
    }
}
