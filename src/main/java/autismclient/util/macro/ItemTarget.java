package autismclient.util.macro;

import net.minecraft.world.item.ItemStack;

public final class ItemTarget {
    private ItemTarget() {
    }

    public static ItemTarget fromLegacyEntry(String entry) {
        return new ItemTarget();
    }

    public boolean hasIdentity() {
        return false;
    }

    public int score(ItemStack stack, int slot) {
        return -1;
    }
}
