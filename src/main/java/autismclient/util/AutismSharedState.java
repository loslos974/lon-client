package autismclient.util;

public final class AutismSharedState {
    private static final AutismSharedState INSTANCE = new AutismSharedState();
    private int clientTick;

    private AutismSharedState() {
    }

    public static AutismSharedState get() {
        return INSTANCE;
    }

    /** One count for the whole client tick, shared by placement and the later use-key pass. */
    public void onClientTickStart() {
        this.clientTick++;
    }

    public int getClientTickCounter() {
        return this.clientTick;
    }
}
