package com.example.examplemod.client;

import java.nio.file.Files;
import java.util.TreeMap;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import static com.example.examplemod.client.module.ModuleManager.MUSIC;

/** Uses only the current in-game track and optional local LRC files. */
final class NowPlaying {
    private static final Pattern STAMP=Pattern.compile("^\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\](.+)$");
    private final TreeMap<Integer,String> lines=new TreeMap<>();
    private String current;
    String title="No music playing", lyric="";
    private int elapsed;
    private boolean captions;

    void tick(Minecraft mc) {
        if (!MUSIC.isEnabled())return;
        String track=mc.getMusicManager().getCurrentMusicTranslationKey();
        boolean changed=!java.util.Objects.equals(current,track);
        if(changed || captions!=MUSIC.on("Lyrics")) {
            current=track;
            captions=MUSIC.on("Lyrics");
            lines.clear();
            if(changed)elapsed=0;
            title=track==null?"No music playing":Component.translatableWithFallback("music."+track,
                track.substring(track.lastIndexOf('.')+1).replace('_',' ')).getString();
            if(track!=null && captions && track.matches("[a-zA-Z0-9_.-]{1,150}"))load(track);
        }
        var entry=lines.floorEntry(elapsed+MUSIC.value("Offset")*100);
        lyric=entry==null?"":entry.getValue();
        if(track!=null)elapsed+=50;
    }
    private void load(String track) {
        var file=net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("lon11/lyrics").resolve(track+".lrc");
        try {
            if(!Files.isRegularFile(file) || Files.size(file)>262144)return;
            for(String s:Files.readAllLines(file)) {
                var m=STAMP.matcher(s);
                if(!m.matches())continue;
                int fraction=m.group(3)==null?0:Integer.parseInt((m.group(3)+"000").substring(0,3));
                int ms=(Integer.parseInt(m.group(1))*60+Integer.parseInt(m.group(2)))*1000+fraction;
                lines.put(ms,m.group(4).strip());
            }
        } catch(java.io.IOException ignored) { lines.clear(); }
    }
}
