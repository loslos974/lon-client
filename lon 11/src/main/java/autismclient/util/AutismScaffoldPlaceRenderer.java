package autismclient.util;

import net.minecraft.core.BlockPos;

public final class AutismScaffoldPlaceRenderer {
    private static final int CAP = 32;
    private static final BlockPos[] CELLS = new BlockPos[CAP];
    private static final long[] AT = new long[CAP];
    private static int idx;
    private static boolean on;

    private AutismScaffoldPlaceRenderer() {
    }

    public static void push(boolean enabled, boolean custom, int customArgb) {
        on = enabled;
    }

    public static void disable() {
        on = false;
    }

    public static void recordPlacement(BlockPos pos) {
        if (!on || pos == null) {
            return;
        }
        CELLS[idx] = pos.immutable();
        AT[idx] = System.nanoTime();
        idx = (idx + 1) % CAP;
    }

    public static BlockPos newest(long[] ageNanos) {
        long now = System.nanoTime();
        BlockPos best = null;
        long bestAt = 0L;
        for (int i = 0; i < CAP; i++) {
            if (CELLS[i] != null && AT[i] >= bestAt) {
                best = CELLS[i];
                bestAt = AT[i];
            }
        }
        if (ageNanos != null && ageNanos.length > 0) {
            ageNanos[0] = best == null ? Long.MAX_VALUE : now - bestAt;
        }
        return best;
    }
}
