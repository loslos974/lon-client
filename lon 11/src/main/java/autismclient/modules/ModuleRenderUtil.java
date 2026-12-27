package autismclient.modules;

public final class ModuleRenderUtil {
    private ModuleRenderUtil() {
    }

    public static int color(Module module, String option, int fallback) {
        if (module == null) {
            return fallback;
        }
        String raw = module.value(option);
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            String text = raw.trim();
            if (text.startsWith("#")) {
                text = text.substring(1);
            }
            long parsed = Long.parseUnsignedLong(text, 16);
            if (text.length() <= 6) {
                parsed |= 0xFF000000L;
            }
            return (int) parsed;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
