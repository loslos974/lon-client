package com.example.examplemod.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

import java.io.IOException;
import java.nio.file.Files;
import java.util.WeakHashMap;

import static com.example.examplemod.client.module.ModuleManager.*;

public final class LocalEffects {
    private static final Identifier ID=Identifier.fromNamespaceAndPath("lon","local_skin");
    private static final ClientAsset.Texture BODY=new ClientAsset.ResourceTexture(ID,ID);
    private final WeakHashMap<Entity,Integer> crystals=new WeakHashMap<>();
    private boolean skinRequested,loaded,crowded;
    private int corrections,windowStart,lastAlert;

    public void hit(Entity crystal) {
        if (OPT_V2.isEnabled()) crystals.put(crystal,crystal.tickCount+OPT_V2.value("Timeout"));
    }

    private static boolean farm(Entity e) {
        // Adapted from Corz NoFarmLag.canBase, with Lon's distance policy kept separately.
        if (e instanceof ItemEntity) return FARM.on("Items");
        if (e instanceof ExperienceOrb) return FARM.on("XP Orbs");
        if (e instanceof net.minecraft.world.entity.item.FallingBlockEntity) return FARM.on("Falling Blocks");
        if (e instanceof net.minecraft.world.entity.item.PrimedTnt) return FARM.on("TNT");
        return FARM.on("Animals") && e instanceof Animal && !e.hasCustomName() && !e.isPassenger() && !e.isVehicle();
    }

    public boolean hidden(Entity entity) {
        if(PERFORMANCE.isEnabled() && PERFORMANCE.on("Entity culling")) {
            var viewer=Minecraft.getInstance().getCameraEntity();
            int limit=PERFORMANCE.value(entity instanceof net.minecraft.world.entity.item.ItemEntity?"Item distance":"Entity distance");
            if(viewer!=null && viewer.distanceToSqr(entity)>limit*limit)return true;
        }
        if(OPT_V2.isEnabled() && entity instanceof net.minecraft.world.entity.boss.enderdragon.EndCrystal
                && crystals.getOrDefault(entity,-1)>entity.tickCount)return true;
        if(!FARM.isEnabled() || !farm(entity))return false;
        if(FARM.value("Mode")==1)return true;
        if(!crowded)return false;
        var p=Minecraft.getInstance().player;
        int range=FARM.value("Distance");
        return p!=null && entity.distanceToSqr(p)>range*range;
    }

    public PlayerSkin skin(PlayerSkin vanilla) {
        if(!CUSTOM_SKIN.isEnabled() || !loaded || vanilla==null)return vanilla;
        var model=switch(CUSTOM_SKIN.value("Model")) {
            case 1 -> PlayerModelType.WIDE;
            case 2 -> PlayerModelType.SLIM;
            default -> vanilla.model();
        };
        return new PlayerSkin(BODY,vanilla.cape(),vanilla.elytra(),model,false);
    }

    private void reload(Minecraft mc) {
        if(loaded)mc.getTextureManager().release(ID);
        loaded=false;
        skinRequested=CUSTOM_SKIN.isEnabled();
        if(!skinRequested)return;
        var path=FabricLoader.getInstance().getConfigDir().resolve("lon-skin.png");
        try {
            if(!Files.isRegularFile(path) || Files.size(path)>1048576)throw new IOException();
            var bytes=Files.readAllBytes(path);
            var header=java.nio.ByteBuffer.wrap(bytes);
            if(bytes.length<24 || header.getLong()!=0x89504e470d0a1a0aL || header.getInt(16)!=64 || header.getInt(20)!=64)throw new IOException();
            var texture=new DynamicTexture(()->"Lon local skin",NativeImage.read(bytes));
            mc.getTextureManager().register(ID,texture);
            loaded=true;
        } catch(IOException | RuntimeException error) {
            ExampleModClient.instance.notice("Use a 64 × 64 PNG at config/lon-skin.png");
        }
    }

    void tick(Minecraft mc) {
        if(skinRequested!=CUSTOM_SKIN.isEnabled())reload(mc);
        if(!OPT_V2.isEnabled())crystals.clear();
        if(!FARM.isEnabled() || mc.player==null || mc.level==null) { crowded=false; return; }
        if(mc.player.tickCount%10==0) {
            int count=0, limit=FARM.value("Threshold");
            for(var e:mc.level.entitiesForRendering())if(farm(e) && ++count>=limit)break;
            crowded=count>=limit;
        }
    }

    public void correction(Minecraft mc) {
        if(!AC_ALERT.isEnabled() || mc.player==null || mc.player.tickCount<100 || mc.hasSingleplayerServer())return;
        int now=mc.player.tickCount;
        if(now-windowStart>AC_ALERT.value("Window")*20) {windowStart=now;corrections=0;}
        if(++corrections>=AC_ALERT.value("Corrections") && now-lastAlert>60) {
            ExampleModClient.instance.notice("Server position corrections ×"+corrections+" · check latency");
            lastAlert=now;corrections=0;windowStart=now;
        }
    }

    void reset() {
        crowded=false;crystals.clear();
        windowStart=corrections=lastAlert=0;
    }
}
