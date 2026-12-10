package com.example.examplemod.client.module;

/** Adds forward movement while enabled, without changing the player's hotbar. */
public final class AutoWalkModule extends Module {
    private boolean sprint = true;

    public AutoWalkModule() {
        super("AUTO WALK", -1, Category.MISC);
        String saved = getSavedSetting("auto_walk_sprint");
        if (saved != null) this.sprint = Boolean.parseBoolean(saved);
    }

    public boolean sprint() { return this.sprint; }
    public void toggleSprint() {
        this.sprint = !this.sprint;
        saveSetting("auto_walk_sprint", Boolean.toString(this.sprint));
    }

    @Override
    public String panelNote() {
        return "Holds forward while enabled. Turn off Sprint to walk at normal speed.";
    }
}
