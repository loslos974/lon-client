package autismclient.util;

import net.minecraft.client.player.LocalPlayer;

public final class AutismSilentAim {
    private AutismSilentAim() {
    }

    public static Rotation activeOutgoingRotation(LocalPlayer player) {
        return null;
    }

    public record Rotation(float yaw, float pitch) {
    }
}
