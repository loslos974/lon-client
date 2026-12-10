package autismclient.modules;

public final class PackFreecamState {
    private PackFreecamState() {
    }

    public static boolean isActive() {
        return com.example.examplemod.client.module.ModuleManager.FREECAM.isFreecamActive();
    }
}
