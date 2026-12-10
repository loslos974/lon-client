package com.example.examplemod.client.module;

import com.example.examplemod.client.GoliathPickerScreen;
import com.example.examplemod.client.Notice;
import com.example.examplemod.client.donut.DonutGoliaths;
import com.example.examplemod.client.donut.RegionMapHud;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Opens the goliath map, then sends /rtp until you land on one of the picks. */
public final class GoliathRtpModule extends Module {

    private static final int[] HOP = {1, 0, 0, 4, 3, 6, 5};
    private static final int SETTLE_TICKS = 15;
    private static final int RESEND_TICKS = 100;
    private static final double LANDED_SQ = 10000.0D;
    private static Set<DonutGoliaths.Goliath> lastPick = Set.of();

    private Set<DonutGoliaths.Goliath> targets;
    private String pending;
    private int sinceSent;
    private int settle;
    private int sent;
    private double lastX;
    private double lastZ;
    private boolean awaitingPick;

    public GoliathRtpModule() {
        super("GOLIATH RTP", -1, Category.DONUT);
    }

    @Override
    public String panelNote() {
        return "Turn it on, paint the goliaths you want, then it keeps sending /rtp until you land on one.";
    }

    public void tick(Minecraft client) {
        if (!this.isEnabled()) {
            this.targets = null;
            this.pending = null;
            this.awaitingPick = false;
            return;
        }
        if (client.player == null || client.level == null || client.getConnection() == null) {
            Notice.show("Join the server first.");
            this.setEnabled(false);
            return;
        }
        if (this.targets == null) {
            if (client.gui.screen() instanceof GoliathPickerScreen) {
                return;
            }
            if (this.awaitingPick) {
                this.awaitingPick = false;
                this.setEnabled(false);
                return;
            }
            if (client.gui.screen() == null) {
                this.awaitingPick = true;
                client.gui.setScreen(new GoliathPickerScreen(lastPick, this::picked));
            }
            return;
        }
        double dx = client.player.getX() - this.lastX;
        double dz = client.player.getZ() - this.lastZ;
        boolean teleported = dx * dx + dz * dz > LANDED_SQ;
        this.lastX = client.player.getX();
        this.lastZ = client.player.getZ();
        if (this.pending != null) {
            if (!teleported) {
                if (++this.sinceSent >= RESEND_TICKS) {
                    this.send(client, this.pending);
                }
                return;
            }
            this.pending = null;
            this.settle = SETTLE_TICKS;
        }
        DonutGoliaths.Goliath here = RegionMapHud.here(client);
        if (here != null && this.targets.contains(here)) {
            Notice.show("Landed on " + here.label() + " after " + this.sent + " /rtp.");
            this.setEnabled(false);
            return;
        }
        if (this.settle > 0) {
            this.settle--;
            return;
        }
        if (client.level.dimension() == Level.END) {
            return;
        }
        int current = here == null ? -1 : here.region();
        int next = this.bestRegion(current);
        if (next < 0) {
            next = current >= 0 ? HOP[current] : HOP[0];
        }
        String phrase = DonutGoliaths.RTP[next];
        if (phrase != null) {
            this.send(client, phrase);
        }
    }

    private void picked(Set<DonutGoliaths.Goliath> chosen) {
        this.awaitingPick = false;
        if (!this.isEnabled()) {
            return;
        }
        if (chosen == null || chosen.isEmpty()) {
            Notice.show("Goliath RTP cancelled");
            this.setEnabled(false);
            return;
        }
        this.targets = chosen;
        lastPick = chosen;
        this.pending = null;
        this.settle = 0;
        this.sent = 0;
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            this.lastX = client.player.getX();
            this.lastZ = client.player.getZ();
        }
        if (chosen.size() == 1) {
            DonutGoliaths.Goliath only = chosen.iterator().next();
            String phrase = DonutGoliaths.RTP[only.region()];
            Notice.show(phrase == null
                ? "Going to " + only.label() + ". That region has no direct /rtp, so it hops the nearby ones."
                : "Going to " + only.label() + " with /rtp " + phrase + ".");
            return;
        }
        Map<String, Integer> perRegion = new TreeMap<>();
        for (DonutGoliaths.Goliath goliath : chosen) {
            perRegion.merge(DonutGoliaths.REGIONS[goliath.region()], 1, Integer::sum);
        }
        StringBuilder list = new StringBuilder();
        perRegion.forEach((region, count) -> list.append(list.isEmpty() ? "" : ", ").append(region).append(' ').append(count));
        Notice.show("Going to any of " + chosen.size() + " goliaths (" + list + ").");
    }

    private int bestRegion(int current) {
        int[] count = new int[DonutGoliaths.REGIONS.length];
        for (DonutGoliaths.Goliath goliath : this.targets) {
            count[goliath.region()]++;
        }
        int best = -1;
        double bestShare = 0.0D;
        for (int region = 0; region < count.length; region++) {
            if (region == current || count[region] == 0 || DonutGoliaths.RTP[region] == null) {
                continue;
            }
            double share = count[region] / (double) DonutGoliaths.CELLS[region].length;
            if (share > bestShare) {
                best = region;
                bestShare = share;
            }
        }
        return best;
    }

    private void send(Minecraft client, String region) {
        if (client.player == null || client.player.connection == null) {
            return;
        }
        client.player.connection.sendCommand("rtp " + region);
        this.pending = region;
        this.sinceSent = 0;
        this.sent++;
    }
}
