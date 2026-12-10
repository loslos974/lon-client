package autismclient.util;

import java.util.Locale;

public final class RegistryListCodec {
    private RegistryListCodec() {
    }

    public static String normalizeId(String entry) {
        if (entry == null) {
            return "";
        }
        String value = entry.trim().toLowerCase(Locale.ROOT);
        if (value.isEmpty()) {
            return value;
        }
        return value.indexOf(':') >= 0 ? value : "minecraft:" + value;
    }
}
