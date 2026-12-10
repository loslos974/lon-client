package com.example.examplemod.client.macro;

import java.util.ArrayList;
import java.util.List;

/** A saved macro: the folder shown in the Macros category. */
public final class SavedMacro {
    public String name = "New Macro";
    public int keyCode = -1;
    /** When true, the step list runs again after the last step. */
    public boolean loop;
    /** Values of zero or less loop forever. */
    public int loopCount = -1;
    /** Set when a module runs this macro. It is kept in the system folder. */
    public boolean system;
    public String systemId = "";
    public List<MacroStep> steps = new ArrayList<>();
}
