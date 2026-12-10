package com.example.examplemod.client.module;

/** One ClickGUI entry for the related client visual add-ons. */
public final class VisualsGroupModule extends Module {

    public VisualsGroupModule() {
        super("VISUALS");
    }

    @Override
    public boolean isEnabled() {
        return ModuleManager.ZOOM.isEnabled()
            || ModuleManager.APPLE_SKIN.isEnabled()
            || ModuleManager.TUNG_PACK.isEnabled();
    }
}
