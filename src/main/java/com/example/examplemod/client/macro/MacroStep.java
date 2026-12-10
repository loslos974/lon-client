package com.example.examplemod.client.macro;

/** One step inside a macro folder. Field names follow the Autism Client action tags that apply here. */
public final class MacroStep {
    public String type = "DELAY";
    public String text = "";
    public String text2 = "";
    public int amount = 20;
    public int amount2 = 1;
    public int amount3;
    public int amount4;
    public boolean flag;
    /** Steps inside an Else step, or the if branch of an If else step. */
    public java.util.List<MacroStep> children;
    /** The else branch of an If else step. It runs only when the condition fails. */
    public java.util.List<MacroStep> otherwise;

    public MacroStep() {
    }
}
