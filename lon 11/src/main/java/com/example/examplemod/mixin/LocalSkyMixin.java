package com.example.examplemod.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import static com.example.examplemod.client.module.ModuleManager.*;

/** Leave server updates and the underlying ClientLevelData clock untouched. */
@Mixin(Level.class)
abstract class LocalSkyMixin {
    @ModifyReturnValue(method="getDayTime",at=@At("RETURN"))
    private long lon11$day(long actual){
        if(!((Object)this instanceof ClientLevel) || !TIME_VIEW.isEnabled())return actual;
        return Math.floorDiv(actual,24000L)*24000L + (TIME_VIEW.value("Hour")+18)%24*1000L;
    }
    @ModifyReturnValue(method="getRainLevel",at=@At("RETURN"))
    private float lon11$rain(float actual){
        return (Object)this instanceof ClientLevel && WEATHER_VIEW.isEnabled() ?
            (WEATHER_VIEW.value("Weather")==0?0f:1f):actual;
    }
    @ModifyReturnValue(method="getThunderLevel",at=@At("RETURN"))
    private float lon11$thunder(float actual){
        return (Object)this instanceof ClientLevel && WEATHER_VIEW.isEnabled() ?
            (WEATHER_VIEW.value("Weather")==2?1f:0f):actual;
    }
}
