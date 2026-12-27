package com.example.examplemod.client;

import autismclient.modules.ScaffoldModule;
import autismclient.util.AutismInputClicker;
import autismclient.util.AutismSharedState;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.stream.Collectors;
import static com.example.examplemod.client.module.ModuleManager.AUTISM_SCAFFOLD;

public final class Bridge {
    private static ScaffoldModule engine;
    private static volatile boolean running;
    private static int filter=-1;
    private static int count;
    static String supply(){
        if(!running)return "";
        String mode=modes[AUTISM_SCAFFOLD.value("Mode")];
        return mode+"  ·  "+count+" blocks"+(count<=com.example.examplemod.client.module.ModuleManager.BRIDGE_HUD.value("Warn at")?"  ·  Low":"");
    }
    private static final String[] modes={"Legit","Rage","Telly"};
    private Bridge(){}
    public static boolean active(){ return running; }
    static void clear(){
        if(engine==null || !running)return;
        running=false;
        engine.setEnabled(false);
        engine.onGameLeft();
        AutismInputClicker.releaseOwnedInput();
        autismclient.util.AutismServerRotationView.reset();
        count=0;
    }
    static boolean tick(Minecraft mc,boolean available){
        var m=AUTISM_SCAFFOLD;
        if(!m.isEnabled() || !available || mc.player==null || mc.player.isSpectator() || mc.player.isPassenger()){
            if(running){
                engine.restoreSelection();
                clear();
            }
            return false;
        }
        if(engine==null)engine=new ScaffoldModule();
        AutismSharedState.get().onClientTickStart();
        AutismInputClicker.onClientTickStart();
        engine.setValue("mode",modes[m.value("Mode")]);
        engine.setValue("switch-back",Boolean.toString(m.on("Switch back")));
        engine.setValue("remove-limits",Boolean.toString(m.on("Remove limits")));
        engine.setValue("rage-blocks",Integer.toString(m.value("Blocks ahead")));
        engine.setValue("place-animation",Boolean.toString(m.on("Place animation")));
        if(filter!=m.value("Block filter")){
            filter=m.value("Block filter");
            engine.setValue("filter-mode",filter==0?"Off":filter==4?"Blacklist":"Whitelist");
            engine.setValue("blocks",BuiltInRegistries.BLOCK.keySet().stream().filter(key->{
                String s=key.getPath();
                return switch(filter){
                    case 1 -> s.endsWith("stone")||s.endsWith("deepslate")||s.equals("tuff")||s.equals("andesite");
                    case 2 -> s.endsWith("_planks");
                    case 3 -> s.endsWith("_wool");
                    case 4 -> s.endsWith("glass");
                    default -> false;
                };
            }).map(Object::toString).collect(Collectors.joining("|")));
        }
        engine.setEnabled(true);
        running=true;
        engine.preMovementTick();
        engine.tick();
        if(com.example.examplemod.client.module.ModuleManager.BRIDGE_HUD.isEnabled())count=engine.usableBlockCount();
        return true;
    }
}
