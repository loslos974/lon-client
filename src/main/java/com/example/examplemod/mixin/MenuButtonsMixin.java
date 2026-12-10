package com.example.examplemod.mixin;

import com.example.examplemod.client.ClickGuiScreen;
import com.example.examplemod.client.ClientPreferences;
import com.example.examplemod.client.CreditsScreen;
import com.example.examplemod.client.FriendsScreen;
import com.example.examplemod.client.MediaLibraryScreen;
import com.example.examplemod.client.MenuLayout;
import com.example.examplemod.client.StudioButton;
import com.example.examplemod.client.module.Module;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Library and Click GUI buttons on the title screen. */
@Mixin(TitleScreen.class)
public abstract class MenuButtonsMixin extends Screen {
    @Unique
    private Button tripleT$resetButton;

    protected MenuButtonsMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void tripleT$menuButtons(CallbackInfo callback) {
        int y = this.height - 28;
        int gap = 4;
        boolean friends = ClientPreferences.friendsEnabled();
        int count = friends ? 4 : 3;
        int width = Math.max(1, Math.min(100, (this.width - 20 - gap * (count - 1)) / count));
        int x = (this.width - width * count - gap * (count - 1)) / 2;
        this.addRenderableWidget(new StudioButton(x, y, width, 20, "Click GUI", true,
            button -> this.minecraft.gui.setScreen(new ClickGuiScreen())));
        x += width + gap;
        this.addRenderableWidget(new StudioButton(x, y, width, 20, "Library", false,
            button -> this.minecraft.gui.setScreen(new MediaLibraryScreen((Screen) (Object) this))));
        x += width + gap;
        if (friends) {
            this.addRenderableWidget(new StudioButton(x, y, width, 20, "Friends", false,
                button -> this.minecraft.gui.setScreen(new FriendsScreen((Screen) (Object) this))));
            x += width + gap;
        }
        this.addRenderableWidget(new StudioButton(x, y, width, 20, "Config", false,
            button -> this.minecraft.gui.setScreen(new ClickGuiScreen(Module.Category.SETTINGS))));
        this.addRenderableWidget(new StudioButton(this.width / 2 - width / 2, y - 24, width, 20, "Credits", false,
            button -> this.minecraft.gui.setScreen(new CreditsScreen((Screen) (Object) this))));
        this.tripleT$resetButton = new StudioButton(92, 8, 70, 20, "RESET", false, button -> {
            MenuLayout.clear();
            this.clearWidgets();
            this.init();
        });
        this.tripleT$resetButton.visible = MenuLayout.isEditing();
        this.addRenderableWidget(this.tripleT$resetButton);
        this.addRenderableWidget(new StudioButton(8, 8, 80, 20, MenuLayout.isEditing() ? "DONE" : "EDIT UI", false,
            button -> {
                MenuLayout.toggleEditing();
                button.setMessage(Component.literal(MenuLayout.isEditing() ? "DONE" : "EDIT UI"));
                if (this.tripleT$resetButton != null) {
                    this.tripleT$resetButton.visible = MenuLayout.isEditing();
                }
            }));
        MenuLayout.apply((Screen) (Object) this);
    }
}
