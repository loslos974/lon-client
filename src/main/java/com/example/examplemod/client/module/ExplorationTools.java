package com.example.examplemod.client.module;

import com.example.examplemod.client.Notice;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Local, edge-triggered helpers. Each module can be bound and configured independently. */
public final class ExplorationTools {
    private ExplorationTools() {}

    public static final class CoordSnapper extends Module implements VisualOptions {
        private final Option target = Option.choice("snap_target", "Source", 0, "Looked-at block", "My position");
        private final Option range = Option.slider("snap_range", "Range (blocks)", 5, 256, 1, 96);
        private final Option fluids = Option.choice("snap_fluids", "Stop at fluids", 0, "Off", "On");
        private final Option format = Option.choice("snap_format", "Format", 0, "X Y Z", "X, Y, Z", "/tp", "Portal link");
        private final Option dimension = Option.choice("snap_dimension", "Include dimension", 0, "Off", "On");
        private final List<Option> options = List.of(target, range, fluids, format, dimension);
        private final List<Option> fixedFormat = List.of(target, range, fluids, format);
        private final List<Option> own = List.of(target, format, dimension);
        private final List<Option> ownFixedFormat = List.of(target, format);

        public CoordSnapper() {
            super("COORD SNAPPER", -1, Category.MISC);
        }

        @Override public String panelNote() { return "Bind a key to copy coordinates to your clipboard."; }
        @Override public boolean isActionBind() { return true; }
        @Override public void toggle() { runKeyAction(); }
        @Override public List<Option> visualOptions() {
            boolean includeWorld = format.index() < 2;
            if (target.index() == 1) return includeWorld ? own : ownFixedFormat;
            return includeWorld ? options : fixedFormat;
        }
        @Override public List<Option> allVisualOptions() { return options; }

        @Override
        public void runKeyAction() {
            Minecraft client = Minecraft.getInstance();
            if (client.level == null || client.player == null) return;
            BlockPos pos = client.player.blockPosition();
            if (target.index() == 0) {
                Vec3 eye = client.player.getEyePosition();
                Vec3 end = eye.add(client.player.getLookAngle().scale(range.value()));
                var hit = client.level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE,
                    fluids.index() == 0 ? ClipContext.Fluid.NONE : ClipContext.Fluid.ANY, client.player));
                if (hit.getType() == HitResult.Type.MISS || !client.level.hasChunkAt(hit.getBlockPos())) {
                    Notice.show("Look at a loaded block within " + range.index() + " blocks.");
                    return;
                }
                pos = hit.getBlockPos();
            }
            var world = client.level.dimension();
            if (format.index() == 3) {
                if (!world.equals(Level.OVERWORLD) && !world.equals(Level.NETHER)) {
                    Notice.show("Portal conversion works in the Overworld and Nether.");
                    return;
                }
                boolean toNether = world.equals(Level.OVERWORLD);
                pos = convertPortal(pos, toNether);
                world = toNether ? Level.NETHER : Level.OVERWORLD;
            }
            String separator = format.index() == 1 ? ", " : " ";
            String coords = pos.getX() + separator + pos.getY() + separator + pos.getZ();
            String text = switch (format.index()) {
                case 2 -> "/tp " + coords;
                case 3 -> coords + " (" + world.identifier().getPath() + ")";
                default -> dimension.index() == 0 ? coords : coords + " (" + world.identifier() + ")";
            };
            client.keyboardHandler.setClipboard(text);
            Notice.show("Copied " + text);
        }

        static BlockPos convertPortal(BlockPos from, boolean toNether) {
            int x = toNether ? Math.floorDiv(from.getX(), 8) : from.getX() * 8;
            int z = toNether ? Math.floorDiv(from.getZ(), 8) : from.getZ() * 8;
            return new BlockPos(x, from.getY(), z);
        }
    }

    public static final class LowHealth extends Module implements VisualOptions {
        private final Option threshold = Option.slider("health_warning_hearts", "Warn at (hearts)", 0.5F, 10, 0.5F, 3);
        private final Option absorption = Option.choice("health_warning_absorb", "Count absorption", 1, "Off", "On");
        private final Option sound = Option.choice("health_warning_sound", "Play sound", 1, "Off", "On");
        private final List<Option> options = List.of(threshold, absorption, sound);
        private int playerId = -1;
        private boolean alerted;

        public LowHealth() { super("LOW HEALTH WARNING", -1, Category.MISC); }

        @Override public List<Option> visualOptions() { return options; }
        @Override public String panelNote() { return "One alert per health drop. Recover a heart to rearm."; }

        public void tick(Minecraft client) {
            var player = client.player;
            if (!isEnabled() || player == null || !player.isAlive() || player.isSpectator() || player.getAbilities().invulnerable) {
                playerId = -1;
                alerted = false;
                return;
            }
            if (playerId != player.getId()) {
                playerId = player.getId();
                alerted = false;
            }
            float hp = player.getHealth() + (absorption.index() == 1 ? player.getAbsorptionAmount() : 0);
            float limit = 2 * threshold.value();
            if (hp >= limit + 2 || hp >= player.getMaxHealth()) alerted = false;
            if (!alerted && hp <= limit && hp < player.getMaxHealth()) {
                alerted = true;
                Notice.show("Low health · " + Math.ceil(hp) / 2.0 + " hearts", false);
                if (sound.index() == 1) player.playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 0.8F, 0.65F);
            }
        }
    }

    public static final class WeatherNotifier extends Module implements VisualOptions {
        private final Option clears = Option.choice("weather_notify_clear", "Notify when clear", 1, "Off", "On");
        private final Option sound = Option.choice("weather_notify_sound", "Play sound", 1, "Off", "On");
        private final List<Option> options = List.of(clears, sound);
        private ClientLevel level;
        private int lastWeather;

        public WeatherNotifier() { super("WEATHER NOTIFIER", -1, Category.MISC); }

        @Override public List<Option> visualOptions() { return options; }
        @Override public String panelNote() { return "Reports real weather even with Weather Changer enabled."; }

        public void tick(Minecraft client) {
            if (!isEnabled() || client.player == null || client.level == null || !Level.OVERWORLD.equals(client.level.dimension())) {
                level = null;
                return;
            }
            int weather = client.level.isThundering() ? 2 : client.level.isRaining() ? 1 : 0;
            if (level != client.level) {
                level = client.level;
                lastWeather = weather;
                return;
            }
            if (weather == lastWeather) return;
            lastWeather = weather;
            if (weather == 0 && clears.index() == 0) return;
            Notice.show(switch (weather) {
                case 2 -> "Thunderstorm in the Overworld";
                case 1 -> "Rain in the Overworld";
                default -> "The weather cleared";
            }, false);
            if (sound.index() == 1) client.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.45F, 1.2F);
        }
    }
}
