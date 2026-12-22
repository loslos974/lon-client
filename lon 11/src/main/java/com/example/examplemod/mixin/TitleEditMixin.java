package com.example.examplemod.mixin;

import com.example.examplemod.client.MenuLayout;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TitleScreen.class)
abstract class TitleEditMixin extends Screen {
    protected TitleEditMixin(Component title) { super(title); }

    @Inject(method="init",at=@At("TAIL"))
    private void lon11$init(CallbackInfo ci) {
        Button reset=addRenderableWidget(Button.builder(Component.literal("RESET"), button->{
            MenuLayout.clear(); rebuildWidgets();
        }).bounds(92,8,70,20).build());
        reset.visible=MenuLayout.isEditing();
        addRenderableWidget(Button.builder(Component.literal(reset.visible?"DONE":"EDIT UI"),button->{
            MenuLayout.toggleEditing();
            reset.visible=MenuLayout.isEditing();
            button.setMessage(Component.literal(reset.visible?"DONE":"EDIT UI"));
        }).bounds(8,8,80,20).build());
        MenuLayout.apply(this);
    }
    @Inject(method="mouseClicked",at=@At("HEAD"),cancellable=true)
    private void lon11$click(MouseButtonEvent event, boolean twice, CallbackInfoReturnable<Boolean> ci) {
        if(MenuLayout.onClick(this,event))ci.setReturnValue(true);
    }
    @Override public boolean mouseDragged(MouseButtonEvent event,double dx,double dy) {
        return MenuLayout.onDrag(this,event.x(),event.y()) || super.mouseDragged(event,dx,dy);
    }
    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if(MenuLayout.isEditing())MenuLayout.onRelease();
        return super.mouseReleased(event);
    }
    @Inject(method="render",at=@At("RETURN"))
    private void lon11$draw(GuiGraphics graphics,int x,int y,float delta,CallbackInfo ci){
        MenuLayout.draw(graphics,this,font);
    }
    @Inject(method="removed",at=@At("HEAD"))
    private void lon11$leave(CallbackInfo ci){if(MenuLayout.isEditing())MenuLayout.toggleEditing();}
}
