package com.example.examplemod.client;

import com.example.examplemod.client.cosmetic.CosmeticWardrobe;
import com.example.examplemod.client.cosmetic.TungCosmeticLibrary;
import com.example.examplemod.client.module.AnchorAuraModule;
import com.example.examplemod.client.module.AntiHungerModule;
import com.example.examplemod.client.module.HackerShaderModule;
import com.example.examplemod.client.module.Golden3BlockModule;
import com.example.examplemod.client.module.ElytraSwapModule;
import com.example.examplemod.client.module.AutoToolModule;
import com.example.examplemod.client.module.BlockEspModule;
import com.example.examplemod.client.module.BlockOverlayModule;
import com.example.examplemod.client.module.AutoEatModule;
import com.example.examplemod.client.module.AutoWalkModule;
import com.example.examplemod.client.module.StorageMemoryModule;
import com.example.examplemod.client.module.ShieldBreakerModule;
import com.example.examplemod.client.module.AutoJumpModule;
import com.example.examplemod.client.module.AnchorMacroModule;
import com.example.examplemod.client.module.CrystalMacroModule;
import com.example.examplemod.client.module.EntityEspModule;
import com.example.examplemod.client.module.ItemEspModule;
import com.example.examplemod.client.module.InventoryMoveModule;
import com.example.examplemod.client.module.Module;
import com.example.examplemod.client.module.ModuleManager;
import com.example.examplemod.client.module.HudModule;
import com.example.examplemod.client.module.AntiBotModule;
import com.example.examplemod.client.module.AutoPotModule;
import com.example.examplemod.client.module.PotRefillModule;
import com.example.examplemod.client.module.TeamsModule;
import com.example.examplemod.client.module.InstaChargeModule;
import com.example.examplemod.client.module.FullbrightModule;
import com.example.examplemod.client.module.KeyToCommandModule;
import com.example.examplemod.client.module.KeyPearlModule;
import com.example.examplemod.client.module.KillEffectModule;
import com.example.examplemod.client.module.LibraryModule;
import com.example.examplemod.client.module.RecorderModule;
import com.example.examplemod.client.module.ToolModule;
import com.example.examplemod.client.module.WaypointModule;
import com.example.examplemod.client.module.PearlCatchModule;
import com.example.examplemod.client.module.KillAuraModule;
import com.example.examplemod.client.module.LowFireModule;
import com.example.examplemod.client.module.PerformanceModule;
import com.example.examplemod.client.module.StaffListModule;
import com.example.examplemod.client.module.AntiVanishModule;
import com.example.examplemod.client.module.NameMaskModule;
import com.example.examplemod.client.module.ScaffoldModule;
import com.example.examplemod.client.module.AimAssistModule;
import com.example.examplemod.client.module.AimAssistV2Module;
import com.example.examplemod.client.module.AutoClickerModule;
import com.example.examplemod.client.module.TriggerBotModule;
import com.example.examplemod.client.module.TriggerBotV2Module;
import com.example.examplemod.client.module.WTapRecodeModule;
import com.example.examplemod.client.module.JumpResetModule;
import com.example.examplemod.client.module.AutoTrapModule;
import com.example.examplemod.client.module.AutoTotemModule;
import com.example.examplemod.client.module.AutoInventoryTotemModule;
import com.example.examplemod.client.module.LungeSwapModule;
import com.example.examplemod.client.module.MaceSwapModule;
import com.example.examplemod.client.module.SmallShieldModule;
import com.example.examplemod.client.module.SmallTotemModule;
import com.example.examplemod.client.module.NoRenderModule;
import com.example.examplemod.client.module.CpsTesterModule;
import com.example.examplemod.client.module.BreadcrumbsModule;
import com.example.examplemod.client.module.ShieldStatusModule;
import com.example.examplemod.client.module.TextStuffModule;
import com.example.examplemod.client.module.MedalWarnModule;
import com.example.examplemod.client.module.AppleSkinModule;
import com.example.examplemod.client.module.CosmeticsModule;
import com.example.examplemod.client.module.CrystalAuraModule;
import com.example.examplemod.client.module.FreecamModule;
import com.example.examplemod.client.module.FreeLookModule;
import com.example.examplemod.client.module.InventoryAlertsModule;
import com.example.examplemod.client.module.SurvivalFlyModule;
import com.example.examplemod.client.module.SpawnerEspModule;
import com.example.examplemod.client.module.StepModule;
import com.example.examplemod.client.module.StorageEspModule;
import com.example.examplemod.client.module.TungPackSettings;
import com.example.examplemod.client.module.ZoomModule;
import com.example.examplemod.client.module.VisualsGroupModule;
import com.example.examplemod.client.module.RegionMapModule;
import com.example.examplemod.client.module.VisualHudWidgets;
import com.example.examplemod.client.module.VisualOptions;
import com.example.examplemod.client.module.WorldMoodModule;
import com.example.examplemod.client.render.BlurManager;
import com.example.examplemod.client.render.CrystalGlassRenderer;
import com.example.examplemod.client.render.LiquidGlassRenderer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import org.lwjgl.glfw.GLFW;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ClickGuiScreen extends Screen {

    private static final Module.Category[] CATEGORIES = {
        Module.Category.VISUAL, Module.Category.AMBIENCE, Module.Category.MISC, Module.Category.DONUT, Module.Category.COMBAT, Module.Category.BETA,
        Module.Category.STREAMING, Module.Category.FAVORITES, Module.Category.KEYBOARD, Module.Category.SETTINGS
    };
    private static final String[] CATEGORY_NAMES = {"VISUAL", "AMBIENCE", "MISC", "DONUT", "COMBAT", "BETA", "STREAM", "FAVS", "KEYS", "SETTINGS"};
    private static final String[] CATEGORY_TEXTURES = {"eye", "moon", "package", "donut", "sword", "sparkles", "video", "heart", "key", "settings"};
    private static final net.minecraft.resources.Identifier[] CATEGORY_ICONS = java.util.Arrays.stream(CATEGORY_TEXTURES)
        .map(name -> net.minecraft.resources.Identifier.fromNamespaceAndPath("lon",
            "textures/gui/categories/" + name + ".png"))
        .toArray(net.minecraft.resources.Identifier[]::new);
    private int keyboardLayout;
    private int keyboardScroll;
    private float keyboardScrollVisual;
    private long keyboardLayoutChangedAt = System.nanoTime();
    private final Map<String, Float> keyboardHover = new HashMap<>();
    private String keyboardTooltipKey;
    private List<String> keyboardTooltipLines = List.of();

    private static int guiStyle = loadGuiStyle();

    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;
    private int sidebarX;
    private int sidebarWidth;
    private int moduleX;
    private int moduleWidth;
    private int contentX;
    private int contentWidth;
    private int closeX;
    private int closeY;
    private int macrosY;
    private int moduleListY;
    private Module.Category selectedCategory = Module.Category.VISUAL;
    private int typeTop;
    private int typeHeight;
    private int typeWidth;
    private int wheelX;
    private int wheelY;
    private int wheelSize;
    private int sliderX;
    private int sliderWidth;
    private int spawnerSliderX;
    private int spawnerSliderWidth;
    private int fullbrightSliderX;
    private int fullbrightSliderWidth;
    private int zoomSliderX;
    private int zoomSliderWidth;
    private int bindButtonX;
    private int bindButtonY;

    private int selectedModule;
    private int moduleScroll;
    private float moduleScrollVisual;
    private int gridColumns;
    private int noRenderPage;
    private int selectedStorageType;
    private int selectedEntityKind;
    private String blockQuery = "";
    private String blockColorId = "";
    private boolean blockAdding;
    private boolean blockOverlaySecondaryColor;
    private int draggingSlider = -1;
    private VisualOptions.Option visualDrag;
    private int visualWheelY;
    private static final int VISUAL_WHEEL_SIZE = 70;
    private static final int COLOR_SWATCHES = 6;
    private boolean draggingWheel;
    private boolean waitingForKey;
    private final List<int[]> hoverSpots = new ArrayList<>();
    private boolean viewingSettings;
    private Module hudWidgetPage;
    private int hudParentScroll;
    private int settingsScroll;
    private Module bindingModule;
    private int recorderBind;
    private int waypointPick;
    private EditBox commandField;
    private int editHomeX;
    private int editHomeY;
    private boolean draggingEditBox;
    private float selectionIndicatorY = Float.NaN;
    private float hue;
    private float saturation;
    private float brightness = 1.0F;
    private static final float OPEN_SECONDS = 0.32F;
    private static final float CLOSE_SECONDS = 0.22F;
    private long openedAtNanos = System.nanoTime();
    private long lastFrameNanos;
    private float frameDt = 1.0F / 60.0F;
    private boolean closing;
    private boolean dismissed;
    private boolean openSoundPlayed;
    private long closeAtNanos;
    private float displayedReveal = 1.0F;
    private float closeFrom;
    private float categoryBarY = Float.NaN;
    private long listEpochNanos = System.nanoTime();
    private float settingsBlend;
    private float settingsScrollVisual;
    private int controlScrollY;
    private int controlClipTop = Integer.MIN_VALUE;
    private int controlClipBottom = Integer.MAX_VALUE;
    private final java.util.Map<Integer, Float> hoverGlow = new java.util.HashMap<>();
    private final java.util.Set<Integer> hoverTouched = new java.util.HashSet<>();
    private final Map<Module, Float> enabledBlend = new HashMap<>();
    private final List<CpsClickEffect> cpsClickEffects = new ArrayList<>();
    private int pointerX;
    private int pointerY;
    private int uiCue;
    private boolean namingProfile;
    private String profileName = ClientProfiles.active().isEmpty() ? "default" : ClientProfiles.active();
    private String profileNote = "";
    private int settingsSpan;
    private EditBox moduleSearch;
    private String moduleQuery = "";
    private final List<Module> categoryModules = new ArrayList<>();
    private String categoryModulesKey = "\0";

    public ClickGuiScreen() {
        this(Module.Category.VISUAL);
    }

    public ClickGuiScreen(Module.Category category) {
        super(Component.literal("Lon Client"));
        if (category != null) {
            this.selectedCategory = category;
        }
    }

    @Override
    public void added() {
        this.openedAtNanos = System.nanoTime();
        this.listEpochNanos = this.openedAtNanos;
        this.lastFrameNanos = 0L;
        this.openSoundPlayed = false;
        this.closing = false;
        this.dismissed = false;
        this.displayedReveal = ClientPreferences.anim("open") ? 0.0F : 1.0F;
        this.moduleScrollVisual = this.moduleScroll / Math.max(1, this.gridColumns) * TILE_STEP;
        if (!this.viewingSettings) {
            this.settingsBlend = 0.0F;
        }
        super.added();
    }

    @Override
    protected void init() {
        int margin = this.width < 320 || this.height < 220 ? 4 : 8;
        this.panelWidth = Math.max(1, Math.min(720, this.width - margin * 2));
        this.panelHeight = Math.max(1, Math.min(400, this.height - margin * 2));
        this.panelX = Math.max(0, Math.min(this.width - this.panelWidth, (this.width - this.panelWidth) / 2));
        this.panelY = Math.max(0, Math.min(this.height - this.panelHeight, (this.height - this.panelHeight) / 2));
        this.invalidateCategoryModules();
        this.categoryTop = this.panelY + Math.min(70, Math.max(54, this.panelHeight - 143));
        int categorySpace = this.panelY + this.panelHeight - 35 - this.categoryTop;
        int categoryGap = categorySpace >= CATEGORIES.length * 12 + 3 * (CATEGORIES.length - 1) ? 3 : 2;
        this.categoryButtonHeight = Math.max(9, Math.min(22,
            (categorySpace - categoryGap * (CATEGORIES.length - 1)) / CATEGORIES.length));
        this.categoryStep = this.categoryButtonHeight + categoryGap;
        this.sidebarX = this.panelX + 14;
        this.sidebarWidth = Math.min(94, Math.max(86, this.panelWidth / 7));
        this.layoutCenter();
        this.closeX = this.panelX + this.panelWidth - 34;
        this.closeY = this.panelY + 9;
        this.macrosY = this.panelY + this.panelHeight - 30;
        this.moduleListY = this.panelY + 94;
        if (!this.viewingSettings) {
            int columns = this.tileColumns();
            int count = this.getCategoryModules().size();
            if (columns != this.gridColumns) {
                this.gridColumns = columns;
                this.moduleScroll = this.moduleScroll / columns * columns;
                this.adjustModuleScroll(count);
                this.moduleScrollVisual = this.moduleScroll / columns * TILE_STEP;
            } else {
                this.moduleScroll = Math.min(this.moduleScroll, this.maxModuleScroll(count));
                this.selectedModule = Math.max(0, Math.min(this.selectedModule, count - 1));
            }
            this.moduleScrollVisual = Math.min(this.moduleScrollVisual,
                this.maxModuleScroll(count) / columns * TILE_STEP);
        }
        this.moduleSearch = new EditBox(this.font, this.moduleX + 8, this.panelY + 70, Math.max(40, this.moduleWidth - 16), 16,
            Component.literal("Search"));
        this.moduleSearch.setMaxLength(32);
        this.moduleSearch.setHint(Component.literal("Search all modules"));
        this.moduleSearch.setValue(this.moduleQuery);
        this.moduleSearch.setResponder(value -> {
            this.moduleQuery = value == null ? "" : value;
            this.moduleScroll = 0;
            this.moduleScrollVisual = 0.0F;
            this.selectedModule = 0;
            this.listEpochNanos = System.nanoTime();
        });
        this.styleSearchField();
        this.addRenderableWidget(this.moduleSearch);

        this.typeTop = this.panelY + 83;
        this.typeHeight = 21;
        this.typeWidth = Math.max(1, (this.contentWidth - 30) / 4);
        this.placeColorWheel();
        int sliderStart = this.wheelX + this.wheelSize + 18;
        this.sliderX = sliderStart + 54;
        this.sliderWidth = Math.max(24, this.contentX + this.contentWidth - 14 - this.sliderX);
        this.spawnerSliderX = this.contentX + 92;
        this.spawnerSliderWidth = Math.max(24, this.contentWidth - 116);
        this.fullbrightSliderX = this.contentX + 14;
        this.fullbrightSliderWidth = Math.max(24, this.contentWidth - 28);
        this.zoomSliderX = this.fullbrightSliderX;
        this.zoomSliderWidth = this.fullbrightSliderWidth;
        this.bindButtonX = this.contentX + this.contentWidth - 151;
        this.bindButtonY = this.panelY + 55;
        this.readSelectedColor();
        if (this.getSelectedModule() instanceof KeyToCommandModule commandModule) {
            this.placeEditBox(this.panelY + 127, 22, 128, "message or /command",
                commandModule.getCommand(), commandModule::setCommand);
        } else if (this.getSelectedModule() instanceof TextStuffModule textStuff) {
            this.placeEditBox(this.panelY + 112, 20, TextStuffModule.MAX_TEXT, "text, :heart:, &c, &#FF55AA",
                textStuff.getText(), textStuff::setText);
        } else if (this.getSelectedModule() instanceof WaypointModule && !WaypointModule.markers().isEmpty()) {
            this.waypointPick = Math.max(0, Math.min(this.waypointPick, WaypointModule.markers().size() - 1));
            WaypointModule.Marker marker = WaypointModule.markers().get(this.waypointPick);
            this.placeEditBox(this.panelY + 118, 18, 32, "waypoint name", marker.name, this::renameWaypoint);
        } else if (this.getSelectedModule() instanceof BlockEspModule) {
            this.placeEditBox(this.panelY + 92, 18, 32, "Search blocks", this.blockQuery, value -> {
                this.blockQuery = value == null ? "" : value;
                this.settingsScroll = 0;
            });
        }
    }

    /** The list and the settings share the center. Only one of them is shown. */
    private void layoutCenter() {
        int innerLeft = this.sidebarX + this.sidebarWidth + 8;
        int innerWidth = Math.max(1, this.panelX + this.panelWidth - 14 - innerLeft);
        this.moduleX = innerLeft;
        this.contentX = innerLeft;
        this.contentWidth = innerWidth;
        this.moduleWidth = this.viewingSettings ? 0 : innerWidth;
    }

    private void styleSearchField() {
        if (this.moduleSearch != null) {
            this.moduleSearch.setBordered(!isHudStyle());
            this.moduleSearch.setY(this.panelY + (isHudStyle() ? 74 : 70));
            this.moduleSearch.setTextColor(hudTextColor());
        }
    }

    private static final int TILE_HEIGHT = 32;
    private static final int TILE_STEP = 36;
    private static final int HUD_TOGGLE_COUNT = HudModule.REGION;
    private int categoryTop;
    private int categoryStep = 28;
    private int categoryButtonHeight = 24;

    private int tileColumns() {
        int available = Math.max(1, this.moduleWidth - 8);
        return Math.max(1, available / 86);
    }

    private int tileRows() {
        return Math.max(0, (this.gridBottom() - this.moduleListY + TILE_STEP - TILE_HEIGHT) / TILE_STEP);
    }

    private int gridBottom() {
        return this.macrosY - 5;
    }

    private int footerWidth() {
        int available = this.contentWidth >= 178 ? this.contentWidth : this.panelWidth - 28;
        return Math.max(1, Math.min(72, (available - 18) / 4));
    }

    private int footerX(int fromRight) {
        return this.panelX + this.panelWidth - 14 - this.footerWidth() - fromRight * (this.footerWidth() + 6);
    }

    private int maxModuleScroll(int count) {
        int columns = this.tileColumns();
        return Math.max(0, (count + columns - 1) / columns - Math.max(1, this.tileRows())) * columns;
    }

    private int tileWidth() {
        int columns = this.tileColumns();
        int gaps = (columns - 1) * 4;
        return Math.max(1, (this.moduleWidth - 8 - gaps) / columns);
    }

    private void placeColorWheel() {
        this.wheelSize = Math.max(48, Math.min(110, this.panelHeight - 150));
        if (this.getSelectedModule() instanceof SpawnerEspModule) {
            this.wheelX = this.contentX + this.contentWidth - this.wheelSize - 18;
            this.wheelY = this.panelY + 88;
        } else if (this.getSelectedModule() instanceof EntityEspModule) {
            this.wheelX = this.contentX + 14;
            this.wheelY = this.panelY + 214;
        } else if (this.getSelectedModule() instanceof BlockEspModule) {
            this.wheelSize = Math.max(48, Math.min(84, this.wheelSize));
            this.wheelX = this.contentX + this.contentWidth - this.wheelSize - 14;
            this.wheelY = this.panelY + 126;
        } else {
            this.wheelX = this.contentX + 14;
            this.wheelY = this.panelY + 124;
        }
    }

    private void advanceMotion(int mouseX, int mouseY) {
        long now = System.nanoTime();
        if (this.lastFrameNanos == 0L) {
            this.lastFrameNanos = now;
        }
        this.frameDt = Math.min(0.05F, (now - this.lastFrameNanos) / 1_000_000_000.0F);
        this.lastFrameNanos = now;
        this.displayedReveal = this.sampleReveal(now);
        this.pointerX = (int) Math.round(this.layoutX(mouseX));
        this.pointerY = (int) Math.round(this.layoutY(mouseY));
        this.hoverTouched.clear();
        float settingsTarget = this.viewingSettings ? 1.0F : 0.0F;
        this.settingsBlend = ClientPreferences.anim("fade")
            ? GuiMotion.damp(this.settingsBlend, settingsTarget, this.frameDt, 0.09F) : settingsTarget;
        this.settingsScrollVisual = ClientPreferences.anim("scroll")
            ? GuiMotion.damp(this.settingsScrollVisual, this.settingsScroll, this.frameDt, 0.075F) : this.settingsScroll;
        if (Math.abs(this.settingsScrollVisual - this.settingsScroll) < 0.2F) {
            this.settingsScrollVisual = this.settingsScroll;
        }
        if (!this.viewingSettings) {
            int target = this.moduleScroll / this.tileColumns() * TILE_STEP;
            boolean animate = ClientPreferences.anim("scroll")
                && Math.abs(this.moduleScrollVisual - target) <= TILE_STEP * 3.0F;
            this.moduleScrollVisual = animate
                ? GuiMotion.damp(this.moduleScrollVisual, target, this.frameDt, 0.065F) : target;
            if (Math.abs(this.moduleScrollVisual - target) < 0.25F) {
                this.moduleScrollVisual = target;
            }
        }
        if (!this.openSoundPlayed && !this.closing) {
            this.openSoundPlayed = GuiSounds.open();
        }
    }

    private float sampleReveal(long now) {
        if (!ClientPreferences.anim("open")) {
            return this.closing ? 0.0F : 1.0F;
        }
        if (this.closing) {
            float t = GuiMotion.clamp01((now - this.closeAtNanos) / (CLOSE_SECONDS * 1_000_000_000.0F));
            return this.closeFrom * (1.0F - t * t * (3.0F - 2.0F * t));
        }
        return GuiMotion.easeOut((now - this.openedAtNanos) / (OPEN_SECONDS * 1_000_000_000.0F));
    }

    private float reveal() {
        return this.displayedReveal;
    }

    private float panelScale() {
        return 0.982F + 0.018F * this.reveal();
    }

    private float panelLift() {
        return (1.0F - this.reveal()) * 7.0F;
    }

    private double layoutX(double screenX) {
        float scale = this.panelScale();
        float centerX = this.panelX + this.panelWidth / 2.0F;
        return centerX + (screenX - centerX) / scale;
    }

    private double layoutY(double screenY) {
        float scale = this.panelScale();
        float centerY = this.panelY + this.panelHeight / 2.0F;
        return centerY + (screenY - centerY - this.panelLift()) / scale;
    }

    private MouseButtonEvent toLayout(MouseButtonEvent event) {
        return new MouseButtonEvent(this.layoutX(event.x()), this.layoutY(event.y()), event.buttonInfo());
    }

    private int scrollOffset() {
        return Math.round(this.settingsScrollVisual);
    }

    private float enabledAmount(Module module) {
        float target = module.isEnabled() ? 1.0F : 0.0F;
        if (!ClientPreferences.anim("blend")) {
            this.enabledBlend.put(module, target);
            return target;
        }
        float current = this.enabledBlend.getOrDefault(module, target);
        float next = GuiMotion.damp(current, target, this.frameDt, 0.08F);
        this.enabledBlend.put(module, next);
        return next;
    }

    private float hoverAmount(int x, int y, int width, int height) {
        if (!ClientPreferences.anim("hover")) {
            return 0.0F;
        }
        int key = (x * 73856093) ^ (y * 19349663) ^ (width * 83492791) ^ height;
        float current = this.hoverGlow.getOrDefault(key, 0.0F);
        boolean hot = this.pointerY >= this.controlClipTop && this.pointerY < this.controlClipBottom
            && inside(this.pointerX, this.pointerY + this.controlScrollY, x, y, width, height) && !this.closing;
        float next = GuiMotion.damp(current, hot ? 1.0F : 0.0F, this.frameDt, 0.075F);
        this.hoverGlow.put(key, next);
        this.hoverTouched.add(key);
        return next;
    }

    private void withLift(GuiGraphicsExtractor graphics, int x, int y, int width, int height, Runnable draw) {
        float hover = this.hoverAmount(x, y, width, height);
        graphics.pose().pushMatrix();
        graphics.pose().translate(0.0F, -hover * 1.0F);
        draw.run();
        if (hover > 0.04F) {
            int sheen = Math.round(26.0F * hover);
            graphics.fill(x + 2, y + 1, x + width - 2, y + Math.max(3, height / 3), (sheen << 24) | 0xFFFFFF);
        }
        graphics.pose().popMatrix();
    }

    private void drawSheen(GuiGraphicsExtractor graphics) {
        if (!ClientPreferences.anim("sheen")
            || isRetroStyle() || isMinecraftStyle() || isIsraelStyle() || isCaveStyle()) {
            return;
        }
        float reveal = this.reveal();
        if (reveal < 0.45F) {
            return;
        }
        float travel = (float) ((System.nanoTime() / 1_000_000_000.0) % 5.4) / 5.4F;
        int band = 42;
        int sheenX = this.panelX + 10 - band + Math.round((this.panelWidth + band) * travel);
        for (int column = 0; column < band; column++) {
            float bell = (float) Math.sin(Math.PI * column / (double) band);
            int alpha = Math.round(15.0F * bell * reveal);
            if (alpha <= 0) {
                continue;
            }
            int x = sheenX + column;
            if (x <= this.panelX + 14 || x >= this.panelX + this.panelWidth - 14) {
                continue;
            }
            graphics.fill(x, this.panelY + 6, x + 1, this.panelY + 38, (alpha << 24) | 0xFFFFFF);
        }
    }

    private void beginClose() {
        if (this.closing) {
            return;
        }
        this.closeFrom = this.reveal();
        this.closing = true;
        this.closeAtNanos = ClientPreferences.anim("open") ? System.nanoTime() : 0L;
        GuiSounds.close();
    }

    @Override
    protected void extractBlurredBackground(GuiGraphicsExtractor graphics) {
        // Screen schedules the vanilla menu blur from extractBackground(). This
        // screen schedules its single custom Kawase blur in extractRenderState().
        // Suppressing the default request avoids Minecraft's one-blur-per-frame guard.
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        this.advanceMotion(mouseX, mouseY);
        this.hoverSpots.clear();
        if (this.closing && this.reveal() <= 0.0F) {
            return;
        }
        BlurManager.blurBeforeGlassLayer(graphics);
        int dim = Math.round((isHudStyle() ? 76.0F : 40.0F) * this.reveal());
        graphics.fill(0, 0, this.width, this.height, (dim << 24) | 0x040A14);

        boolean gliding = this.reveal() < 1.0F;
        if (gliding) {
            float centerX = this.panelX + this.panelWidth / 2.0F;
            float centerY = this.panelY + this.panelHeight / 2.0F;
            graphics.pose().pushMatrix();
            graphics.pose().translate(centerX, centerY + this.panelLift());
            graphics.pose().scale(this.panelScale(), this.panelScale());
            graphics.pose().translate(-centerX, -centerY);
        }

        if (isCrystalStyle()) {
            CrystalGlassRenderer.drawPanel(graphics, this.panelX, this.panelY, this.panelWidth, this.panelHeight,
                16, 0x149CC6DA);
            CrystalGlassRenderer.drawPanel(graphics, this.sidebarX, this.panelY + 49,
                this.sidebarWidth, this.panelHeight - 62, 11, 0x22304A5E);
            this.drawCenterPanel(graphics);
            CrystalGlassRenderer.drawCondensation(graphics, this.panelX, this.panelY, this.panelWidth,
                this.panelHeight, 14);
        } else if (isHudStyle()) {
            StudioUi.frame(graphics, this.panelX, this.panelY, this.panelWidth, this.panelHeight, true);
            StudioUi.frame(graphics, this.sidebarX, this.panelY + 49,
                this.sidebarWidth, this.panelHeight - 62, false);
            this.drawCenterPanel(graphics);
        } else if (isBetaStyle()) {
            this.drawBetaPanel(graphics, this.panelX, this.panelY, this.panelWidth, this.panelHeight, 16);
            this.drawBetaPanel(graphics, this.sidebarX, this.panelY + 49,
                this.sidebarWidth, this.panelHeight - 62, 10);
            this.drawCenterPanel(graphics);
        } else if (isMinecraftStyle()) {
            this.drawMinecraftPanel(graphics, this.panelX, this.panelY, this.panelWidth, this.panelHeight, true);
            this.drawMinecraftPanel(graphics, this.sidebarX, this.panelY + 49,
                this.sidebarWidth, this.panelHeight - 62, false);
            this.drawCenterPanel(graphics);
        } else if (isSpaceStyle()) {
            this.drawSpacePanel(graphics, this.panelX, this.panelY, this.panelWidth, this.panelHeight);
            this.drawSpacePanel(graphics, this.sidebarX, this.panelY + 49,
                this.sidebarWidth, this.panelHeight - 62);
            this.drawCenterPanel(graphics);
        } else if (isIsraelStyle()) {
            this.drawIsraelPanel(graphics, this.panelX, this.panelY, this.panelWidth, this.panelHeight, true);
            this.drawIsraelPanel(graphics, this.sidebarX, this.panelY + 49,
                this.sidebarWidth, this.panelHeight - 62, false);
            this.drawCenterPanel(graphics);
        } else if (isCaveStyle()) {
            this.drawCavePanel(graphics, this.panelX, this.panelY, this.panelWidth, this.panelHeight);
            this.drawCavePanel(graphics, this.sidebarX, this.panelY + 49,
                this.sidebarWidth, this.panelHeight - 62);
            this.drawCenterPanel(graphics);
        } else if (isHackerStyle()) {
            this.drawHackerPanel(graphics, this.panelX, this.panelY, this.panelWidth, this.panelHeight);
            this.drawHackerPanel(graphics, this.sidebarX, this.panelY + 49,
                this.sidebarWidth, this.panelHeight - 62);
            this.drawCenterPanel(graphics);
        } else if (!isRetroStyle()) {
            LiquidGlassRenderer.drawGlassPanel(graphics, this.panelX, this.panelY,
                this.panelWidth, this.panelHeight, 15, 0x2598B3C6);
            LiquidGlassRenderer.drawGlassPanel(graphics, this.sidebarX, this.panelY + 49,
                this.sidebarWidth, this.panelHeight - 62, 10, 0x244A6680);
            this.drawCenterPanel(graphics);
        } else {
            this.drawRetroPanel(graphics, this.panelX, this.panelY, this.panelWidth, this.panelHeight);
            this.drawRetroPanel(graphics, this.sidebarX, this.panelY + 49,
                this.sidebarWidth, this.panelHeight - 62);
            this.drawCenterPanel(graphics);
        }

        this.drawHeader(graphics);
        this.drawModules(graphics);
        if (ClientPreferences.friendsEnabled()) {
            this.drawButton(graphics, this.footerX(3), this.macrosY, this.footerWidth(), 20, "FRIENDS", false);
        }
        this.drawButton(graphics, this.footerX(2), this.macrosY, this.footerWidth(), 20, "CONFIG",
            this.selectedCategory == Module.Category.SETTINGS);
        this.drawButton(graphics, this.footerX(1), this.macrosY, this.footerWidth(), 20, "LIBRARY", false);
        this.drawButton(graphics, this.footerX(0), this.macrosY, this.footerWidth(), 20, "MACROS", false);
        if (this.viewingSettings) {
            this.drawEditor(graphics, this.pointerX, this.pointerY);
            if (this.settingsBlend < 0.985F) {
                int veil = Math.round(108.0F * (1.0F - this.settingsBlend));
                graphics.fill(this.contentX, this.panelY + 49, this.contentX + this.contentWidth,
                    this.panelY + this.panelHeight - 13, (veil << 24) | 0x071018);
            }
        }
        this.drawCpsClickEffects(graphics);

        if (!isHudStyle() && !isCrystalStyle() && !isMinecraftStyle() && !isSpaceStyle() && !isIsraelStyle()
            && !isCaveStyle() && !isHackerStyle()) {
            float pulse = ClientPreferences.anim("pulse")
                ? 0.8F + 0.2F * (float) Math.sin(System.nanoTime() / 980_000_000.0) : 1.0F;
            int outlineAlpha = Math.round(0x75 * pulse * this.reveal());
            graphics.outline(this.panelX, this.panelY, this.panelWidth, this.panelHeight,
                (outlineAlpha << 24) | 0x8DE0F5);
        }
        this.snapEditBox();
        if (gliding && this.commandField != null) {
            this.commandField.setVisible(false);
        }
        if (this.moduleSearch != null) {
            this.moduleSearch.setVisible(!this.viewingSettings
                && this.selectedCategory != Module.Category.SETTINGS
                && this.selectedCategory != Module.Category.KEYBOARD && !this.closing);
        }
        super.extractRenderState(graphics, this.pointerX, this.pointerY, delta);
        if (gliding) {
            graphics.pose().popMatrix();
        }
        this.hoverGlow.keySet().removeIf(key -> !this.hoverTouched.contains(key));
    }

    private void drawCenterPanel(GuiGraphicsExtractor graphics) {
        int x = this.viewingSettings ? this.contentX : this.moduleX;
        int width = this.viewingSettings ? this.contentWidth : this.moduleWidth;
        int y = this.panelY + 49;
        int height = this.panelHeight - 62;
        if (isCrystalStyle()) {
            CrystalGlassRenderer.drawPanel(graphics, x, y, width, height, 11, 0x22304A5E);
        } else if (isHudStyle()) {
            StudioUi.frame(graphics, x, y, width, height, false);
        } else if (isBetaStyle()) {
            this.drawBetaPanel(graphics, x, y, width, height, 10);
        } else if (isMinecraftStyle()) {
            this.drawMinecraftPanel(graphics, x, y, width, height, false);
        } else if (isSpaceStyle()) {
            this.drawSpacePanel(graphics, x, y, width, height);
        } else if (isIsraelStyle()) {
            this.drawIsraelPanel(graphics, x, y, width, height, false);
        } else if (isCaveStyle()) {
            this.drawCavePanel(graphics, x, y, width, height);
        } else if (isHackerStyle()) {
            this.drawHackerPanel(graphics, x, y, width, height);
        } else if (!isRetroStyle()) {
            LiquidGlassRenderer.drawGlassPanel(graphics, x, y, width, height, 10, 0x244A6680);
        } else {
            this.drawRetroPanel(graphics, x, y, width, height);
        }
    }

    private void drawHeader(GuiGraphicsExtractor graphics) {
        if (isHudStyle()) {
            StudioUi.round(graphics, this.panelX + 16, this.panelY + 10, 25, 25, 6, 0xFF274454);
            graphics.text(this.font, "L", this.panelX + 26, this.panelY + 19, StudioUi.ACCENT, false);
            graphics.text(this.font, "Lon Client", this.panelX + 49, this.panelY + 11, StudioUi.TEXT, false);
            String subtitle = this.viewingSettings ? "Module settings" : "Left click to toggle · Right click for settings";
            int available = this.panelWidth - 162;
            if (available > 0) {
                graphics.text(this.font, this.font.plainSubstrByWidth(subtitle, available),
                    this.panelX + 49, this.panelY + 25, StudioUi.MUTED, false);
            }
        } else {
            int titleColor = isHackerStyle() ? 0xFFD8FFE6 : isCaveStyle() ? 0xFFFFF1D6 : 0xFFF5FAFF;
            int markColor = isHackerStyle() ? 0xFF3DFF78 : isCaveStyle() ? 0xFFE08A3C : 0xFF7FE0FF;
            int hintColor = isHackerStyle() ? 0xFF7DCAA0 : isCaveStyle() ? 0xFFD7C4A3 : 0xFF9EB3C6;
            this.drawSheen(graphics);
            graphics.text(this.font, "LON", this.panelX + 18, this.panelY + 11, titleColor, true);
            graphics.text(this.font, "CLIENT", this.panelX + 18 + this.font.width("LON "), this.panelY + 11,
                markColor, true);
            String hint = this.viewingSettings ? "ESC OR BACK RETURNS" : "LMB TOGGLES  ·  RMB OPENS";
            graphics.text(this.font, hint, this.panelX + 18, this.panelY + 25, hintColor, false);
        }
        this.drawButton(graphics, this.panelX + this.panelWidth - 105, this.panelY + 9, 65, 21,
            styleName(), !isGlassStyle() && !isRetroStyle());
        if (isHudStyle()) {
            this.drawButton(graphics, this.closeX, this.closeY, 21, 21, "×", false);
            graphics.horizontalLine(this.panelX + 14, this.panelX + this.panelWidth - 14,
                this.panelY + 42, 0xFF2C394A);
            return;
        }
        this.withLift(graphics, this.closeX, this.closeY, 21, 21, () -> {
            this.markHover(this.closeX, this.closeY, 21, 21);
            if (isCrystalStyle()) {
                CrystalGlassRenderer.drawButton(graphics, this.closeX, this.closeY, 21, 21, "×", 0xFFEAF5FC, 0x4C91AABD);
            } else {
                roundedFill(graphics, this.closeX, this.closeY, 21, 21, 8, 0x4C91AABD);
                graphics.centeredText(this.font, "×", this.closeX + 10, this.closeY + 6, 0xFFEAF5FC);
            }
        });
        if (isCrystalStyle()) {
            CrystalGlassRenderer.drawPrismLine(graphics, this.panelX + 13, this.panelX + this.panelWidth - 13,
                this.panelY + 42);
        } else {
            graphics.horizontalLine(this.panelX + 13, this.panelX + this.panelWidth - 13,
                this.panelY + 42, isHackerStyle() ? 0x663DFF78 : isCaveStyle() ? 0x66E08A3C : 0x3288D3E8);
        }
    }

    private void drawClientSettings(GuiGraphicsExtractor graphics) {
        int left = this.moduleX + 8;
        int width = Math.max(40, this.moduleWidth - 16);
        int top = this.panelY + 56;
        int bottom = this.panelY + this.panelHeight - 8;
        graphics.text(this.font, "CLIENT", left, this.panelY + 57, 0xFF9ED4E4, true);
        graphics.enableScissor(this.moduleX, top + 16, this.moduleX + this.moduleWidth, bottom);
        graphics.pose().pushMatrix();
        graphics.pose().translate(0.0F, -this.scrollOffset());
        int y = top + 20;
        y = this.drawPlayerCard(graphics, left, y, width);
        y += 6;
        y = this.drawSettingsLabel(graphics, left, y, "ACTION BINDS");
        y = this.drawActionBindRow(graphics, left, y, width, "PEARL", ModuleManager.KEY_PEARL, 0);
        y = this.drawActionBindRow(graphics, left, y, width, "INSTA CHARGE", ModuleManager.INSTA_CHARGE, 0);
        y = this.drawActionBindRow(graphics, left, y, width, "ELYTRA SWAP", ModuleManager.ELYTRA_SWAP, 0);
        y = this.drawActionBindRow(graphics, left, y, width, "MACE SWAP", null, 0);
        y = this.drawActionBindRow(graphics, left, y, width, "WAYPOINTS", ModuleManager.WAYPOINTS, 0);
        y = this.drawActionBindRow(graphics, left, y, width, "WAYPOINT ADD", ModuleManager.WAYPOINTS, 3);
        y = this.drawActionBindRow(graphics, left, y, width, "RECORDER START / STOP", ModuleManager.RECORDER, 0);
        y = this.drawActionBindRow(graphics, left, y, width, "RECORDER PAUSE", ModuleManager.RECORDER, 2);
        y += 6;
        y = this.drawSettingsLabel(graphics, left, y, "FRIENDS");
        y = this.drawSettingsToggle(graphics, left, y, width, "FRIENDS", ClientPreferences.friendsEnabled());
        graphics.text(this.font, "Off keeps chat, LAN, and the hole punch stopped.",
            left, y, 0xFF9FB1C2, false);
        y += 14;
        y += 6;
        y = this.drawSettingsLabel(graphics, left, y, "TEXTURES");
        y = this.drawSettingsToggle(graphics, left, y, width, "LON TEXTURES", ClientPreferences.lonTexturesEnabled());
        y = this.drawSettingsToggle(graphics, left, y, width, "LON MENU", ClientPreferences.lonLoadingEnabled());
        y += 6;
        y = this.drawSettingsLabel(graphics, left, y, "ANIMATIONS");
        y = this.drawSettingsToggle(graphics, left, y, width, "ALL ANIMATIONS", ClientPreferences.animationsEnabled());
        for (int index = 0; index < ClientPreferences.ANIMATIONS.length; index++) {
            y = this.drawSettingsToggle(graphics, left, y, width, ClientPreferences.ANIMATIONS[index],
                ClientPreferences.animationFlag(index));
        }
        y += 6;
        y = this.drawSettingsLabel(graphics, left, y, "SOUNDS");
        y = this.drawSettingsToggle(graphics, left, y, width, "ALL SOUNDS", ClientPreferences.soundsEnabled());
        for (int index = 0; index < ClientPreferences.SOUNDS.length; index++) {
            y = this.drawSettingsToggle(graphics, left, y, width, ClientPreferences.SOUNDS[index],
                ClientPreferences.soundFlag(index));
        }
        y += 6;
        y = this.drawSettingsLabel(graphics, left, y, "CONFIG");
        graphics.text(this.font, "Saves keybinds, HUD layout, cosmetics, and these switches.",
            left, y, 0xFF9FB1C2, false);
        y += 14;
        boolean naming = this.namingProfile;
        this.paintTogglePlate(graphics, left, y, width, 18, naming);
        String shown = this.profileName.isEmpty() ? "type a name" : this.profileName;
        graphics.text(this.font, shown + (naming ? "_" : ""), left + 8, y + 5, this.toggleInk(naming), false);
        y += 22;
        int third = Math.max(24, (width - 8) / 3);
        this.drawButton(graphics, left, y, third, 18, "SAVE", false);
        this.drawButton(graphics, left + third + 4, y, third, 18, "LOAD", false);
        this.drawButton(graphics, left + (third + 4) * 2, y, width - (third + 4) * 2, 18, "DELETE", false);
        y += 22;
        if (!this.profileNote.isEmpty()) {
            graphics.text(this.font, this.profileNote, left, y, 0xFFB7E0A0, false);
            y += 14;
        }
        String active = ClientProfiles.active();
        graphics.text(this.font, active.isEmpty() ? "No config loaded" : "Loaded: " + active,
            left, y, 0xFF9ED4E4, false);
        y += 16;
        for (String name : ClientProfiles.names()) {
            boolean current = name.equals(active);
            this.paintTogglePlate(graphics, left, y, width, 16, current);
            graphics.text(this.font, name, left + 8, y + 4, this.toggleInk(current), false);
            y += 18;
        }
        this.settingsSpan = y - top;
        graphics.pose().popMatrix();
        graphics.disableScissor();
    }

    private int drawPlayerCard(GuiGraphicsExtractor graphics, int x, int y, int width) {
        this.paintTogglePlate(graphics, x, y, width, 44, true);
        net.minecraft.resources.Identifier skin = this.playerSkin();
        if (skin != null) {
            graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, skin, x + 6, y + 4,
                8.0F, 8.0F, 36, 36, 8, 8, 64, 64);
            graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, skin, x + 6, y + 4,
                40.0F, 8.0F, 36, 36, 8, 8, 64, 64);
        }
        graphics.text(this.font, this.playerName(), x + 50, y + 8, this.toggleInk(true), true);
        graphics.text(this.font, "PROFILE  ·  WIP", x + 50, y + 24, 0xFF9FB1C2, false);
        return y + 48;
    }

    private String playerName() {
        if (this.minecraft != null && this.minecraft.player != null) {
            return this.minecraft.player.getName().getString();
        }
        if (this.minecraft != null && this.minecraft.getUser() != null) {
            return this.minecraft.getUser().getName();
        }
        return "Player";
    }

    private net.minecraft.resources.Identifier playerSkin() {
        net.minecraft.resources.Identifier masked = com.example.examplemod.client.module.NameMaskModule.skinTexture();
        if (masked != null) {
            return masked;
        }
        if (this.minecraft != null && this.minecraft.player != null && this.minecraft.player.getSkin() != null
            && this.minecraft.player.getSkin().body() != null) {
            return this.minecraft.player.getSkin().body().texturePath();
        }
        return null;
    }

    private int drawSettingsLabel(GuiGraphicsExtractor graphics, int x, int y, String label) {
        graphics.text(this.font, label, x, y, 0xFFBDD0DE, true);
        return y + 14;
    }

    private int drawActionBindRow(GuiGraphicsExtractor graphics, int x, int y, int width, String label,
                                  Module module, int special) {
        int h = 18;
        this.paintTogglePlate(graphics, x, y, width, h, false);
        graphics.text(this.font, label, x + 8, y + 5, 0xFFEAF5FC, false);
        String key;
        boolean binding;
        if (module == null) {
            key = "ATTACK";
            binding = false;
        } else if (module instanceof WaypointModule waypoint && special == 3) {
            key = waypoint.addKeyName();
            binding = this.waitingForKey && this.bindingModule == module && this.recorderBind == 3;
        } else if (module instanceof RecorderModule recorder && special == 2) {
            key = recorder.pauseKeyName();
            binding = this.waitingForKey && this.bindingModule == module && this.recorderBind == 2;
        } else {
            key = module.getKeyName();
            binding = this.waitingForKey && this.bindingModule == module && this.recorderBind == 0;
        }
        int buttonW = Math.min(92, Math.max(58, this.font.width(key) + 16));
        this.drawButton(graphics, x + width - buttonW - 4, y + 1, buttonW, 16,
            binding ? "PRESS KEY" : key, binding);
        return y + 20;
    }

    private int drawSettingsToggle(GuiGraphicsExtractor graphics, int x, int y, int width, String label, boolean on) {
        this.paintTogglePlate(graphics, x, y, width, 16, on);
        graphics.text(this.font, label, x + 8, y + 4, this.toggleInk(on), false);
        graphics.text(this.font, on ? "ON" : "OFF", x + width - 28, y + 4, this.toggleInk(on), false);
        this.markHover(x, y - this.scrollOffset(), width, 16);
        return y + 18;
    }

    private boolean handleSettingsClick(MouseButtonEvent event) {
        double x = event.x();
        double y = event.y() + this.scrollOffset();
        int left = this.moduleX + 8;
        int width = Math.max(40, this.moduleWidth - 16);
        int row = this.panelY + 76;
        row += 48;
        row += 6;
        row += 14;
        Module[] bindModules = {
            ModuleManager.KEY_PEARL, ModuleManager.INSTA_CHARGE, ModuleManager.ELYTRA_SWAP,
            null, ModuleManager.WAYPOINTS, ModuleManager.WAYPOINTS, ModuleManager.RECORDER, ModuleManager.RECORDER
        };
        int[] bindSpecials = {0, 0, 0, 0, 0, 3, 0, 2};
        for (int index = 0; index < bindModules.length; index++) {
            if (inside(x, y, left, row, width, 18)) {
                if (bindModules[index] != null) {
                    this.bindingModule = bindModules[index];
                    this.recorderBind = bindSpecials[index];
                    this.waitingForKey = true;
                }
                return true;
            }
            row += 20;
        }
        row += 6;
        row += 14;
        if (this.settingsHit(x, y, left, width, row)) {
            ClientPreferences.toggleFriends();
            return true;
        }
        row += 18;
        row += 14;
        row += 6;
        row += 14;
        if (this.settingsHit(x, y, left, width, row)) {
            ClientPreferences.toggleLonTextures();
            return true;
        }
        row += 18;
        if (this.settingsHit(x, y, left, width, row)) {
            ClientPreferences.toggleLonLoading();
            return true;
        }
        row += 18;
        row += 6;
        row += 14;
        if (this.settingsHit(x, y, left, width, row)) {
            ClientPreferences.toggleAnimations();
            return true;
        }
        row += 18;
        for (int index = 0; index < ClientPreferences.ANIMATIONS.length; index++) {
            if (this.settingsHit(x, y, left, width, row)) {
                ClientPreferences.toggleAnimation(index);
                return true;
            }
            row += 18;
        }
        row += 6;
        row += 14;
        if (this.settingsHit(x, y, left, width, row)) {
            ClientPreferences.toggleSounds();
            return true;
        }
        row += 18;
        for (int index = 0; index < ClientPreferences.SOUNDS.length; index++) {
            if (this.settingsHit(x, y, left, width, row)) {
                ClientPreferences.toggleSound(index);
                return true;
            }
            row += 18;
        }
        row += 6;
        row += 14;
        row += 14;
        if (this.settingsHit(x, y, left, width, row)) {
            this.namingProfile = true;
            return true;
        }
        row += 22;
        int third = Math.max(24, (width - 8) / 3);
        if (inside(x, y, left, row, third, 18)) {
            this.profileNote = ClientProfiles.save(this.profileName) ? "Saved config " + ClientProfiles.clean(this.profileName) : "Name needed";
            this.namingProfile = false;
            return true;
        }
        if (inside(x, y, left + third + 4, row, third, 18)) {
            this.profileNote = ClientProfiles.load(this.profileName) ? "Loaded config " + ClientProfiles.clean(this.profileName) : "No config";
            this.namingProfile = false;
            return true;
        }
        if (inside(x, y, left + (third + 4) * 2, row, width - (third + 4) * 2, 18)) {
            this.profileNote = ClientProfiles.delete(this.profileName) ? "Deleted config" : "No config";
            this.namingProfile = false;
            return true;
        }
        row += 22;
        if (!this.profileNote.isEmpty()) {
            row += 14;
        }
        row += 16;
        for (String name : ClientProfiles.names()) {
            if (this.settingsHit(x, y, left, width, row)) {
                this.profileName = name;
                this.namingProfile = false;
                this.profileNote = ClientProfiles.load(name) ? "Loaded config " + name : "Could not load";
                return true;
            }
            row += 18;
        }
        this.namingProfile = false;
        return false;
    }

    private boolean settingsHit(double x, double y, int left, int width, int row) {
        return inside(x, y, left, row, width, 16);
    }

    private void drawModules(GuiGraphicsExtractor graphics) {
        graphics.text(this.font, "CATEGORIES", this.sidebarX + 8, this.panelY + 57,
            isHudStyle() ? StudioUi.MUTED : 0xFF9ED4E4, !isHudStyle());
        int selectedCategoryIndex = 0;
        for (int index = 0; index < CATEGORIES.length; index++) {
            if (this.selectedCategory == CATEGORIES[index]) {
                selectedCategoryIndex = index;
            }
        }
        float categoryTarget = this.categoryTop + selectedCategoryIndex * this.categoryStep;
        if (Float.isNaN(this.categoryBarY) || !ClientPreferences.anim("category")) {
            this.categoryBarY = categoryTarget;
        } else {
            this.categoryBarY = GuiMotion.damp(this.categoryBarY, categoryTarget, this.frameDt, 0.08F);
        }
        int barY = Math.round(this.categoryBarY);
        float barPulse = !isHudStyle() && ClientPreferences.anim("pulse")
            ? 0.84F + 0.16F * (float) Math.sin(this.lastFrameNanos / 860_000_000.0) : 1.0F;
        int accent = styleAccent();
        int barAlpha = Math.round(((accent >>> 24) & 255) * barPulse);
        graphics.fill(this.sidebarX + 2, barY + 3, this.sidebarX + 5, barY + this.categoryButtonHeight - 3,
            (barAlpha << 24) | (accent & 0xFFFFFF));
        for (int index = 0; index < CATEGORIES.length; index++) {
            int y = this.categoryTop + index * this.categoryStep;
            boolean selected = this.selectedCategory == CATEGORIES[index];
            this.drawCategoryButton(graphics, y, index, selected);
        }
        if (this.selectedCategory == Module.Category.SETTINGS) {
            this.drawClientSettings(graphics);
            return;
        }
        if (this.selectedCategory == Module.Category.KEYBOARD) {
            this.drawKeyboard(graphics);
            return;
        }
        if (this.viewingSettings) {
            return;
        }
        List<Module> modules = this.getCategoryModules();
        int labelColor = isHudStyle() ? StudioUi.MUTED : 0xFF9ED4E4;
        graphics.text(this.font, this.moduleQuery.isBlank() ? "MODULES" : "SEARCH RESULTS",
            this.moduleX + 8, this.panelY + 57, labelColor, !isHudStyle());
        String count = Integer.toString(modules.size());
        graphics.text(this.font, count, this.moduleX + this.moduleWidth - 8 - this.font.width(count),
            this.panelY + 57, labelColor, false);
        if (isHudStyle() && this.moduleWidth > 16) {
            StudioUi.control(graphics, this.moduleX + 4, this.panelY + 69, this.moduleWidth - 8, 21,
                0.0F, this.hoverAmount(this.moduleX + 4, this.panelY + 69, this.moduleWidth - 8, 21),
                this.moduleSearch != null && this.moduleSearch.isFocused());
        }
        if (this.gridBottom() <= this.moduleListY) {
            return;
        }
        if (modules.isEmpty()) {
            String empty = !this.moduleQuery.isBlank() ? "No matching modules"
                : this.selectedCategory == Module.Category.FAVORITES ? "Star a module to add it here" : "No modules here";
            graphics.text(this.font, this.font.plainSubstrByWidth(empty, Math.max(0, this.moduleWidth - 16)),
                this.moduleX + 8, this.moduleListY + 4, labelColor, false);
            return;
        }
        int columns = this.tileColumns();
        int tileWidth = this.tileWidth();
        int offset = Math.round(this.moduleScrollVisual);
        int first = Math.max(0, offset / TILE_STEP) * columns;
        int end = Math.min(modules.size(), ((offset + this.gridBottom() - this.moduleListY + TILE_STEP - 1)
            / TILE_STEP) * columns);
        float age = (this.lastFrameNanos - this.listEpochNanos) / 1_000_000_000.0F;
        boolean cascade = ClientPreferences.anim("cascade") && age < 0.32F;
        graphics.enableScissor(this.moduleX, this.moduleListY, this.moduleX + this.moduleWidth, this.gridBottom());
        for (int moduleIndex = first; moduleIndex < end; moduleIndex++) {
            Module module = modules.get(moduleIndex);
            int x = this.moduleTileX(moduleIndex, columns, tileWidth);
            int y = this.moduleTileY(moduleIndex, columns);
            boolean selected = moduleIndex == this.selectedModule;
            float enabledAmount = this.enabledAmount(module);
            int hitTop = Math.max(y, this.moduleListY);
            int hitHeight = Math.min(y + TILE_HEIGHT, this.gridBottom()) - hitTop;
            float hover = hitHeight > 0 ? this.hoverAmount(x, hitTop, tileWidth, hitHeight) : 0.0F;
            if (isHudStyle()) {
                StudioUi.control(graphics, x, y, tileWidth, TILE_HEIGHT, enabledAmount, hover, selected);
                int dot = GuiMotion.lerpArgb(0xFF607186, StudioUi.ACCENT, enabledAmount);
                StudioUi.round(graphics, x + tileWidth - 10, y + TILE_HEIGHT - 9, 4, 4, 2, dot);
            } else {
                paintMenuPlate(graphics, x, y, tileWidth, TILE_HEIGHT, false, false);
                int wash = Math.round(0x37 * enabledAmount);
                if (wash > 0) {
                    graphics.fill(x + 1, y + 1, x + tileWidth - 1, y + TILE_HEIGHT - 1, withAlpha(accent, wash));
                }
                if (selected || enabledAmount > 0.04F) {
                    graphics.outline(x, y, tileWidth, TILE_HEIGHT,
                        withAlpha(accent, selected ? 255 : Math.round(210 * enabledAmount)));
                }
                if (hover > 0.04F) {
                    graphics.fill(x + 2, y + 1, x + tileWidth - 2, y + 8,
                        withAlpha(0xFFFFFFFF, Math.round(24 * hover)));
                }
            }
            int ink = GuiMotion.lerpArgb(menuInk(false), menuInk(true), enabledAmount);
            this.drawFittedLabel(graphics, module.getName(), x + tileWidth / 2.0F, y + TILE_HEIGHT / 2.0F,
                tileWidth - 16, ink, !isHudStyle());
            graphics.text(this.font, module.isFavorite() ? "★" : "☆", x + 5, y + 4,
                module.isFavorite() ? 0xFFFFD66E : labelColor, false);
            if (this.isBlatant(module)) {
                graphics.text(this.font, "!", x + tileWidth - 12, y + 4, 0xFFFF3B3B, true);
                if (this.pointerX >= x + tileWidth - 14 && this.pointerX <= x + tileWidth - 2
                    && this.pointerY >= Math.max(y + 2, this.moduleListY)
                    && this.pointerY <= Math.min(y + 14, this.gridBottom())) {
                    graphics.setTooltipForNextFrame(Component.literal("This module is blatant"),
                        this.pointerX, this.pointerY);
                }
            }
            if (cascade) {
                float settled = GuiMotion.easeOut((age - Math.min(7, moduleIndex / columns - first / columns)
                    * 0.012F) / 0.18F);
                int veil = Math.round(94.0F * (1.0F - settled));
                if (veil > 0) {
                    StudioUi.round(graphics, x, y, tileWidth, TILE_HEIGHT, 6, withAlpha(0xFF101722, veil));
                }
            }
            if (hitHeight > 0) {
                this.markHover(x, hitTop, tileWidth, hitHeight);
            }
        }
        graphics.disableScissor();
        int scrollEnd = this.maxModuleScroll(modules.size()) / columns * TILE_STEP;
        if (isHudStyle() && scrollEnd > 0) {
            int track = this.gridBottom() - this.moduleListY;
            int thumb = Math.min(track, Math.max(8, track * track / (track + scrollEnd)));
            int top = this.moduleListY + Math.round((track - thumb) * GuiMotion.clamp01(this.moduleScrollVisual / scrollEnd));
            int right = this.moduleX + this.moduleWidth - 1;
            graphics.fill(right - 2, this.moduleListY, right, this.gridBottom(), 0xFF273241);
            graphics.fill(right - 2, top, right, top + thumb, 0xFF66889E);
        }
    }

    private void drawKeyboard(GuiGraphicsExtractor graphics) {
        this.keyboardTooltipKey = null;
        this.keyboardTooltipLines = List.of();
        graphics.text(this.font, "KEYBOARD MAP", this.moduleX + 10, this.panelY + 57, 0xFF9ED4E4, true);
        int buttonW = 58;
        int startX = this.moduleX + this.moduleWidth - buttonW * 3 - 22;
        String[] names = {"100%", "75%", "60%"};
        for (int i = 0; i < names.length; i++) {
            this.drawButton(graphics, startX + i * (buttonW + 4), this.panelY + 54, buttonW, 22, names[i], this.keyboardLayout == i);
        }
        Map<String, List<String>> uses = this.keyUses();
        this.keyboardScrollVisual = GuiMotion.damp(this.keyboardScrollVisual, this.keyboardScroll, this.frameDt, 0.16F);
        int keyW = Math.max(13, Math.min(19, (this.moduleWidth - 70) / 20));
        int keyH = 17, gap = 2, y = this.panelY + 101 - Math.round(this.keyboardScrollVisual);
        graphics.enableScissor(this.moduleX + 5, this.panelY + 82, this.moduleX + this.moduleWidth - 5, this.panelY + this.panelHeight - 43);
        float appear = GuiMotion.cream((System.nanoTime() - this.keyboardLayoutChangedAt) / 240_000_000.0F);
        int rowIndex = 0;
        String[][] rows = {
            this.keyboardLayout == 2 ? new String[]{} : new String[]{"ESC","F1","F2","F3","F4","F5","F6","F7","F8","F9","F10","F11","F12","PRTSC","SCRLK","PAUSE"},
            {"GRAVE","1","2","3","4","5","6","7","8","9","0","-","=","BACK"},
            {"TAB","Q","W","E","R","T","Y","U","I","O","P","[","]","\\"},
            {"CAPS","A","S","D","F","G","H","J","K","L",";","'","ENTER"},
            {"LSHIFT","Z","X","C","V","B","N","M",",",".","/","RSHIFT"},
            {"LCTRL","WIN","LALT","SPACE","RALT","MENU","RCTRL"}
        };
        for (String[] row : rows) {
            if (row.length == 0) { rowIndex++; continue; }
            int x = this.moduleX + 12;
            for (String key : row) {
                int width = wideKey(key, keyW);
                this.drawKeyboardKey(graphics, uses, key, x, y + rowIndex * (keyH + gap) + Math.round((1.0F - appear) * 5), width, keyH);
                x += width + gap;
            }
            rowIndex++;
        }
        int extraX = this.moduleX + 12;
        if (this.keyboardLayout == 0) {
            this.drawExtraKeys(graphics, uses, extraX, y + 125, new String[][]{{"INS","HOME","PGUP"},{"DEL","END","PGDN"},{"UP"},{"LEFT","DOWN","RIGHT"}});
            this.drawExtraKeys(graphics, uses, extraX + 90, y + 125, new String[][]{{"NUM","KP/","KP*","KP-"},{"KP7","KP8","KP9","KP+"},{"KP4","KP5","KP6","KP+"},{"KP1","KP2","KP3","KPENTER"},{"KP0","KP."}});
        } else if (this.keyboardLayout == 1) {
            this.drawExtraKeys(graphics, uses, extraX, y + 125, new String[][]{{"INS","HOME","PGUP"},{"DEL","END","PGDN"},{"UP"},{"LEFT","DOWN","RIGHT"}});
        } else {
            this.drawExtraKeys(graphics, uses, extraX, y + 125, new String[][]{{"UP"},{"LEFT","DOWN","RIGHT"}});
        }
        int mouseY = this.panelY + 350 - Math.round(this.keyboardScrollVisual);
        graphics.text(this.font, "MOUSE · BUTTONS 1–" + this.detectedMouseButtons() + " (AUTO-EXTENDS FOR BINDS)", this.moduleX + 12, mouseY, 0xFFBDD0DE, true);
        int count = Math.min(8, Math.max(3, this.detectedMouseButtons()));
        for (int button = 0; button < count; button++) {
            String key = "MOUSE " + (button + 1);
            this.drawKeyboardKey(graphics, uses, key, this.moduleX + 12 + button * 42, mouseY + 16, 38, 22);
        }
        this.drawLegend(graphics, uses, this.panelY + this.panelHeight - 39);
        graphics.disableScissor();
        if (this.keyboardTooltipKey != null) this.drawKeyboardTooltip(graphics);
    }

    private int wideKey(String key, int keyW) {
        return switch (key) {
            case "BACK", "TAB", "CAPS", "ENTER", "LSHIFT", "RSHIFT", "LCTRL", "RCTRL", "SPACE" -> keyW * 2;
            default -> keyW;
        };
    }

    private void drawExtraKeys(GuiGraphicsExtractor graphics, Map<String, List<String>> uses, int x, int y, String[][] rows) {
        int w = 19, h = 17;
        for (int r = 0; r < rows.length; r++) for (int c = 0; c < rows[r].length; c++) {
            String key = rows[r][c];
            this.drawKeyboardKey(graphics, uses, key, x + c * (w + 3), y + r * (h + 3), w, h);
        }
    }

    private void drawKeyboardKey(GuiGraphicsExtractor graphics, Map<String, List<String>> uses, String key,
                                 int x, int y, int width, int height) {
        List<String> owners = this.ownersFor(uses, key);
        int target = 0x88434D5C;
        if (!owners.isEmpty()) {
            long clientOwners = owners.stream().filter(owner -> owner.startsWith("CLIENT:")).count();
            target = owners.size() >= 2 && clientOwners >= 2 ? 0xFFE64B5D : owners.size() >= 2 ? 0xFFFFA638 : 0xFF33C879;
        }
        boolean hovered = inside(this.pointerX, this.pointerY, x, y, width, height);
        float current = this.keyboardHover.getOrDefault(key, 0.0F);
        float next = hovered ? GuiMotion.damp(current, 1.0F, this.frameDt, 0.18F) : GuiMotion.damp(current, 0.0F, this.frameDt, 0.18F);
        this.keyboardHover.put(key, next);
        int base = target == 0x88434D5C ? target : GuiMotion.lerpArgb(0x88434D5C, target, Math.max(0.0F, Math.min(1.0F, 0.72F + next * 0.28F)));
        graphics.fill(x, y, x + width, y + height, base);
        if (next > 0.02F) graphics.fill(x, y, x + width, y + height, (Math.round(next * 45.0F) << 24) | 0xFFFFFF);
        graphics.outline(x, y, width, height, hovered ? 0xFFFFFFFF : target);
        String caption = switch (key) { case "PRTSC" -> "PRT"; case "SCRLK" -> "SCRL"; case "PAUSE" -> "PAU"; case "GRAVE" -> "GRV"; case "SPACE" -> "SPC"; case "MENU" -> "FN"; case "RSHIFT" -> "SHIFT"; case "KPENTER" -> "ENTER"; default -> key; };
        graphics.centeredText(this.font, caption, x + width / 2, y + (height - 8) / 2, 0xFFFFFFFF);
        if (hovered) {
            String details = owners.isEmpty() ? "No bind assigned" : owners.stream().map(owner -> owner.startsWith("CLIENT:")
                ? owner.substring(7) : owner.substring(5)).distinct().reduce((a, b) -> a + "\n" + b).orElse("Unbound");
            this.keyboardTooltipKey = key;
            this.keyboardTooltipLines = this.wrapTooltip(details, 216);
        }
    }

    private List<String> wrapTooltip(String text, int width) {
        List<String> result = new ArrayList<>();
        for (String part : text.split("\\n")) {
            String line = "";
            for (String word : part.split(" ")) {
                String next = line.isEmpty() ? word : line + " " + word;
                if (!line.isEmpty() && this.font.width(next) > width) { result.add(line); line = word; }
                else line = next;
            }
            if (!line.isEmpty()) result.add(line);
        }
        return result;
    }

    private void drawKeyboardTooltip(GuiGraphicsExtractor graphics) {
        int width = 232, height = 22 + this.keyboardTooltipLines.size() * 11;
        int screenW = this.minecraft.getWindow().getGuiScaledWidth(), screenH = this.minecraft.getWindow().getGuiScaledHeight();
        int x = Math.min(screenW - width - 6, Math.max(6, this.pointerX + 14));
        int y = Math.min(screenH - height - 6, Math.max(6, this.pointerY + 14));
        graphics.fill(x, y, x + width, y + height, 0xF018202B);
        graphics.outline(x, y, width, height, 0xFF7FE0FF);
        graphics.text(this.font, this.keyboardTooltipKey, x + 8, y + 5, 0xFF7FE0FF, true);
        for (int i = 0; i < this.keyboardTooltipLines.size(); i++) {
            graphics.text(this.font, this.keyboardTooltipLines.get(i), x + 8, y + 17 + i * 11, 0xFFEAF5FC, false);
        }
    }

    private void drawLegend(GuiGraphicsExtractor graphics, Map<String, List<String>> uses, int y) {
        graphics.fill(this.moduleX + 12, y, this.moduleX + 21, y + 9, 0xFF33C879);
        graphics.text(this.font, "1 bind", this.moduleX + 25, y + 1, 0xFFEAF5FC, false);
        graphics.fill(this.moduleX + 92, y, this.moduleX + 101, y + 9, 0xFFFFA638);
        graphics.text(this.font, "2 uses · may differ by context", this.moduleX + 106, y + 1, 0xFFEAF5FC, false);
        graphics.fill(this.moduleX + 300, y, this.moduleX + 309, y + 9, 0xFFE64B5D);
        graphics.text(this.font, "duplicate client binds", this.moduleX + 314, y + 1, 0xFFEAF5FC, false);
    }

    private List<String> ownersFor(Map<String, List<String>> uses, String key) {
        if (key.startsWith("MOUSE ")) {
            int button = Integer.parseInt(key.substring(6)) - 1;
            List<String> found = new ArrayList<>();
            for (Module module : ModuleManager.MODULES) if (module.getKeyCode() == Module.mouseBind(button)) found.add("CLIENT:" + module.getName());
            for (KeyMapping mapping : this.minecraft.options.keyMappings) {
                String name = mapping.getTranslatedKeyMessage().getString().toUpperCase(java.util.Locale.ROOT);
                if (name.contains("MOUSE " + (button + 1))) found.add("GAME:" + Component.translatable(mapping.getName()).getString());
            }
            return found;
        }
        List<String> result = uses.get(key);
        return result == null ? List.of() : result;
    }

    private int detectedMouseButtons() {
        int highest = 0;
        for (Module module : ModuleManager.MODULES) if (Module.isMouseBind(module.getKeyCode())) highest = Math.max(highest, module.getKeyCode() - Module.MOUSE_BIND_BASE + 1);
        for (KeyMapping mapping : this.minecraft.options.keyMappings) {
            if (mapping.isUnbound()) continue;
            String name = normalizeKeyboardName(mapping.getTranslatedKeyMessage().getString());
            for (int b = 1; b <= 8; b++) if (name.contains("MOUSE " + b)) highest = Math.max(highest, b);
        }
        return Math.min(8, Math.max(3, highest));
    }

    private String keyboardKeyName(int code) {
        if (code >= GLFW.GLFW_KEY_A && code <= GLFW.GLFW_KEY_Z) return Character.toString((char) code);
        if (code >= GLFW.GLFW_KEY_0 && code <= GLFW.GLFW_KEY_9) return Character.toString((char) code);
        return switch (code) {
            case GLFW.GLFW_KEY_SPACE -> "SPACE"; case GLFW.GLFW_KEY_ESCAPE -> "ESC";
            case GLFW.GLFW_KEY_ENTER -> "ENTER"; case GLFW.GLFW_KEY_TAB -> "TAB";
            case GLFW.GLFW_KEY_BACKSPACE -> "BACK"; case GLFW.GLFW_KEY_LEFT_SHIFT -> "LSHIFT";
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RSHIFT"; case GLFW.GLFW_KEY_LEFT_CONTROL -> "LCTRL";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "RCTRL"; case GLFW.GLFW_KEY_LEFT_ALT -> "LALT";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "RALT"; case GLFW.GLFW_KEY_LEFT_SUPER, GLFW.GLFW_KEY_RIGHT_SUPER -> "WIN";
            case GLFW.GLFW_KEY_MENU -> "MENU"; case GLFW.GLFW_KEY_GRAVE_ACCENT -> "GRAVE";
            case GLFW.GLFW_KEY_MINUS -> "-"; case GLFW.GLFW_KEY_EQUAL -> "=";
            case GLFW.GLFW_KEY_LEFT_BRACKET -> "["; case GLFW.GLFW_KEY_RIGHT_BRACKET -> "]";
            case GLFW.GLFW_KEY_BACKSLASH -> "\\"; case GLFW.GLFW_KEY_SEMICOLON -> ";";
            case GLFW.GLFW_KEY_APOSTROPHE -> "'"; case GLFW.GLFW_KEY_COMMA -> ",";
            case GLFW.GLFW_KEY_PERIOD -> "."; case GLFW.GLFW_KEY_SLASH -> "/";
            case GLFW.GLFW_KEY_PRINT_SCREEN -> "PRTSC"; case GLFW.GLFW_KEY_SCROLL_LOCK -> "SCRLK";
            case GLFW.GLFW_KEY_PAUSE -> "PAUSE"; case GLFW.GLFW_KEY_INSERT -> "INS";
            case GLFW.GLFW_KEY_DELETE -> "DEL"; case GLFW.GLFW_KEY_HOME -> "HOME";
            case GLFW.GLFW_KEY_END -> "END"; case GLFW.GLFW_KEY_PAGE_UP -> "PGUP";
            case GLFW.GLFW_KEY_PAGE_DOWN -> "PGDN"; case GLFW.GLFW_KEY_UP -> "UP";
            case GLFW.GLFW_KEY_DOWN -> "DOWN"; case GLFW.GLFW_KEY_LEFT -> "LEFT";
            case GLFW.GLFW_KEY_RIGHT -> "RIGHT";
            case GLFW.GLFW_KEY_KP_0 -> "KP0"; case GLFW.GLFW_KEY_KP_1 -> "KP1";
            case GLFW.GLFW_KEY_KP_2 -> "KP2"; case GLFW.GLFW_KEY_KP_3 -> "KP3";
            case GLFW.GLFW_KEY_KP_4 -> "KP4"; case GLFW.GLFW_KEY_KP_5 -> "KP5";
            case GLFW.GLFW_KEY_KP_6 -> "KP6"; case GLFW.GLFW_KEY_KP_7 -> "KP7";
            case GLFW.GLFW_KEY_KP_8 -> "KP8"; case GLFW.GLFW_KEY_KP_9 -> "KP9";
            case GLFW.GLFW_KEY_KP_DECIMAL -> "KP."; case GLFW.GLFW_KEY_KP_DIVIDE -> "KP/";
            case GLFW.GLFW_KEY_KP_MULTIPLY -> "KP*"; case GLFW.GLFW_KEY_KP_SUBTRACT -> "KP-";
            case GLFW.GLFW_KEY_KP_ADD -> "KP+"; case GLFW.GLFW_KEY_KP_ENTER -> "KPENTER";
            case GLFW.GLFW_KEY_F1 -> "F1"; case GLFW.GLFW_KEY_F2 -> "F2"; case GLFW.GLFW_KEY_F3 -> "F3";
            case GLFW.GLFW_KEY_F4 -> "F4"; case GLFW.GLFW_KEY_F5 -> "F5"; case GLFW.GLFW_KEY_F6 -> "F6";
            case GLFW.GLFW_KEY_F7 -> "F7"; case GLFW.GLFW_KEY_F8 -> "F8"; case GLFW.GLFW_KEY_F9 -> "F9";
            case GLFW.GLFW_KEY_F10 -> "F10"; case GLFW.GLFW_KEY_F11 -> "F11"; case GLFW.GLFW_KEY_F12 -> "F12";
            default -> null;
        };
    }
    private String normalizeKeyboardName(String value) {
        String name = value.toUpperCase(java.util.Locale.ROOT).trim();
        return switch (name) {
            case "LEFT SHIFT" -> "LSHIFT"; case "RIGHT SHIFT" -> "RSHIFT";
            case "LEFT CTRL", "LEFT CONTROL" -> "LCTRL"; case "RIGHT CTRL", "RIGHT CONTROL" -> "RCTRL";
            case "LEFT ALT" -> "LALT"; case "RIGHT ALT" -> "RALT";
            case "BACKSPACE" -> "BACK"; case "ESCAPE" -> "ESC";
            case "PRINT SCREEN" -> "PRTSC"; case "SCROLL LOCK" -> "SCRLK";
            case "PAGE UP" -> "PGUP"; case "PAGE DOWN" -> "PGDN";
            case "LEFT SUPER", "RIGHT SUPER" -> "WIN";
            case "GRAVE ACCENT" -> "GRAVE"; case "COMMA" -> ","; case "PERIOD" -> ".";
            case "SLASH" -> "/"; case "SEMICOLON" -> ";"; case "APOSTROPHE" -> "'";
            case "LEFT BRACKET" -> "["; case "RIGHT BRACKET" -> "]"; case "BACKSLASH" -> "\\";
            default -> name;
        };
    }

    private Map<String, List<String>> keyUses() {
        Map<String, List<String>> uses = new HashMap<>();
        if (this.minecraft != null && this.minecraft.options != null) {
            for (KeyMapping mapping : this.minecraft.options.keyMappings) {
                if (!mapping.isUnbound()) {
                    String name = normalizeKeyboardName(mapping.getTranslatedKeyMessage().getString());
                    String action = Component.translatable(mapping.getName()).getString();
                    uses.computeIfAbsent(name, ignored -> new ArrayList<>()).add("GAME:" + action);
                }
            }
        }
        for (Module module : ModuleManager.MODULES) {
            int code = module.getKeyCode();
            String name = keyboardKeyName(code);
            if (name != null) {
                uses.computeIfAbsent(name, ignored -> new ArrayList<>()).add("CLIENT:" + module.getName());
            }
        }
        return uses;
    }

    private DeskScreen desk;
    private int deskX,deskY,deskW,deskH;

    boolean musicVisible() {
        return viewingSettings && ClientStudio.pages.get(getSelectedModule())==DeskScreen.Page.MUSIC;
    }

    void refreshFavorites() {
        if (selectedCategory!=Module.Category.FAVORITES) invalidateCategoryModules();
    }

    private void drawEditor(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        Module module = this.getSelectedModule();
        int headingY = this.panelY + 56;
        if (module == null) {
            graphics.text(this.font, "NO MODULES", this.contentX + 12, headingY, 0xFFF2F7FC, true);
            graphics.text(this.font, "This category has no modules yet.", this.contentX + 14,
                this.panelY + 99, 0xFF9FB1C2, false);
            return;
        }
        this.drawButton(graphics, this.contentX + 12, headingY - 2, 48, 18, "BACK", 0xFFEAF5FC, 0x885C7183);
        DeskScreen.Page page=ClientStudio.pages.get(module);
        if (page!=null) {
            StudioUi.label(graphics,font,module.getName(),contentX+68,headingY+1,contentWidth-170,StudioUi.TEXT);
            drawButton(graphics,contentX+contentWidth-98,panelY+53,86,20,
                waitingForKey?"PRESS KEY":"BIND: "+module.getKeyName(),waitingForKey);
            int x=contentX+12,y=panelY+84,w=contentWidth-24,h=gridBottom()-y;
            if (desk==null || desk.page!=page || x!=deskX || y!=deskY || w!=deskW || h!=deskH) {
                desk=new DeskScreen(this,page);
                desk.embed(deskX=x,deskY=y,deskW=w,deskH=h);
            }
            desk.extractRenderState(graphics,mouseX,mouseY,frameDt);
            return;
        }
        graphics.text(this.font, module.getName(), this.contentX + 68, headingY, 0xFFF2F7FC, true);

        if (module instanceof VisualsGroupModule) {
            this.drawVisualsEditor(graphics);
            return;
        }

        if (hasVisualQuickSettings(module)) {
            int left = this.contentX + 12;
            int width = Math.max(1, this.contentWidth - 24);
            int half = Math.max(1, (width - 4) / 2);
            this.drawButton(graphics, left, this.panelY + 84, half, 22,
                module.isEnabled() ? "ENABLED" : "DISABLED", module.isEnabled());
            this.drawButton(graphics, left + half + 4, this.panelY + 84, half, 22,
                this.waitingForKey ? "PRESS A KEY" : "BIND: " + module.getKeyName(), this.waitingForKey);
            graphics.text(this.font, this.font.plainSubstrByWidth(module.panelNote(), width),
                left, this.panelY + 116, isHudStyle() ? StudioUi.MUTED : menuInk(false), false);
            if (module instanceof WorldMoodModule mood) {
                this.drawButton(graphics, left, this.panelY + 134, width, 22, "INTENSITY: " + mood.intensityName(), false);
                StudioUi.round(graphics, left + 6, this.panelY + 141, 8, 8, 3, mood.accent());
            } else if (module instanceof RegionMapModule map) {
                this.drawButton(graphics, left, this.panelY + 134, half, 22, "NUMBERS " + onOff(map.showsNumbers()), map.showsNumbers());
                this.drawButton(graphics, left + half + 4, this.panelY + 134, half, 22, "LEGEND " + onOff(map.showsLegend()), map.showsLegend());
                this.drawButton(graphics, left, this.panelY + 162, width, 22, "EDIT MAP LAYOUT", false);
            } else if (module instanceof VisualHudWidgets.Widget) {
                this.drawButton(graphics, left, this.panelY + 134, width, 22, "EDIT HUD LAYOUT", false);
            }
            return;
        }

        if (module instanceof StorageMemoryModule memory) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            this.drawButton(graphics, this.contentX + this.contentWidth - 62, this.panelY + 55, 52, 23,
                module.isEnabled() ? "ON" : "OFF", module.isEnabled());
            this.drawButton(graphics, this.bindButtonX, this.bindButtonY, 82, 23,
                this.waitingForKey ? "ESC UNBIND" : "BIND: " + module.getKeyName(),
                hudTextColor(), 0x885C7183);
            this.drawButton(graphics, left, this.panelY + 102, width, 24,
                memory.learning() ? "STOP LEARNING" : "START LEARNING", memory.learning());
            this.drawButton(graphics, left, this.panelY + 130, width, 24,
                "MEMORY MODE: " + onOff(memory.memoryMode()), memory.memoryMode());
            this.drawButton(graphics, left, this.panelY + 158, width, 24, "WIPE MEMORIES", false);
            graphics.text(this.font, memory.memoryCount() + " CONTAINERS STORED", left + 2,
                this.panelY + 192, 0xFF9FB1C2, false);
            graphics.text(this.font, "Learning stores each screen you open. Memory mode shows that copy instantly.",
                left + 2, this.panelY + 208, 0xFF9FB1C2, false);
            graphics.text(this.font, "Sneak still uses the real block. Turning memory mode off is normal again.",
                left + 2, this.panelY + 222, 0xFF9FB1C2, false);
            return;
        }
        if (module instanceof AutoEatModule autoEat) {
            int left = this.contentX + 12;
            int half = (this.contentWidth - 28) / 2;
            this.drawButton(graphics, left, this.panelY + 102, half, 24,
                "HUNGER ≤ " + autoEat.hungerThreshold() + "  (click − / right +)", false);
            this.drawButton(graphics, left + half + 4, this.panelY + 102, half, 24,
                "HEALTH ≤ " + autoEat.healthThreshold() + "  (click − / right +)", false);
            graphics.text(this.font, "Uses safe hotbar food, visibly changes slot, then restores it.",
                left + 2, this.panelY + 140, 0xFF9FB1C2, false);
            graphics.text(this.font, "Won't eat rotten flesh, spider eyes, pufferfish, or chorus fruit.",
                left + 2, this.panelY + 156, 0xFF9FB1C2, false);
            return;
        }
        if (module instanceof AutoWalkModule autoWalk) {
            this.drawButton(graphics, this.contentX + 12, this.panelY + 102, this.contentWidth - 24, 24,
                "SPRINT: " + onOff(autoWalk.sprint()), autoWalk.sprint());
            graphics.text(this.font, "Adds forward movement while enabled.", this.contentX + 14,
                this.panelY + 142, 0xFF9FB1C2, false);
            return;
        }

        int toggleWidth = 52;
        int toggleX = this.contentX + this.contentWidth - toggleWidth - 10;
        int toggleY = this.panelY + 55;
        if (!(module instanceof HudModule) && !(module instanceof VisualOptions)) {
            this.drawButton(graphics, toggleX, toggleY, toggleWidth, 23,
                module.isEnabled() ? "ON" : "OFF", module.isEnabled());
            this.drawButton(graphics, this.bindButtonX, this.bindButtonY, 82, 23,
                this.waitingForKey ? "ESC UNBIND" : "BIND: " + module.getKeyName(),
                isHackerStyle() ? 0xFFB6FFC8 : hudTextColor(),
                isHackerStyle() ? 0x663DFF78 : this.waitingForKey ? 0xAA9B6C3D : 0x885C7183);
        }

        this.settingsScroll = Math.max(0, Math.min(this.settingsScroll, this.maxSettingsScroll(module)));
        int scrollTop = this.panelY + 84;
        int scrollBottom = this.settingsBottom(module);
        graphics.enableScissor(this.contentX, scrollTop, this.contentX + this.contentWidth, scrollBottom);
        graphics.pose().pushMatrix();
        graphics.pose().translate(0.0F, -this.scrollOffset());
        this.controlScrollY = this.scrollOffset();
        this.controlClipTop = scrollTop;
        this.controlClipBottom = scrollBottom;
        try {
        if (module instanceof VisualOptions visuals) {
            this.drawVisualOptions(graphics, module, visuals);
            return;
        }
        if (module instanceof ShieldBreakerModule shield) {
            int left = this.contentX + 12, width = this.contentWidth - 24;
            this.drawButton(graphics, left, this.panelY + 94, width, 21, "MODE: " + (shield.autoMode() ? "AUTO" : "PASSIVE"), shield.autoMode());
            this.drawButton(graphics, left, this.panelY + 120, width, 21, "SWITCH BACK: " + onOff(shield.switchBack()), shield.switchBack());
            this.fullbrightSliderX = left;
            this.fullbrightSliderWidth = width;
            graphics.text(this.font, "RANGE: " + shield.range() + " blocks", left, this.panelY + 158, 0xFFBDD0DE, true);
            this.drawWideSlider(graphics, left, this.panelY + 176, width, (shield.range() - 1.0F) / 5.0F,
                shield.range() + " blocks", 0xFF8FE2E7);
            graphics.text(this.font, "AUTO HIT DELAY: " + shield.attackDelay() + " ticks", left, this.panelY + 202, 0xFFBDD0DE, true);
            this.drawWideSlider(graphics, left, this.panelY + 220, width, (shield.attackDelay() - 1.0F) / 19.0F,
                shield.attackDelay() + " ticks", 0xFF8FE2E7);
            graphics.text(this.font, "RETURN DELAY: " + shield.returnDelay() + " ticks", left, this.panelY + 246, 0xFFBDD0DE, true);
            this.drawWideSlider(graphics, left, this.panelY + 264, width, (shield.returnDelay() - 1.0F) / 9.0F,
                shield.returnDelay() + " ticks", 0xFF8FE2E7);
            graphics.text(this.font, "Passive selects an axe only while your attack key is held.", left,
                this.panelY + 286, 0xFF9FB1C2, false);
            return;
        }
        if (module instanceof AutoJumpModule autoJump) {
            int left = this.contentX + 12, width = this.contentWidth - 24;
            this.drawButton(graphics, left, this.panelY + 96, width, 22, "MODE: " + (autoJump.lowHop() ? "LOW HOP" : "JUMP"), autoJump.lowHop());
            this.drawButton(graphics, left, this.panelY + 124, width, 22, "JUMP IF: " + autoJump.jumpIfName(), false);
            this.fullbrightSliderX = left;
            this.fullbrightSliderWidth = width;
            graphics.text(this.font, String.format(java.util.Locale.ROOT, "LOW HOP VELOCITY: %.2f", autoJump.velocityHeight()), left, this.panelY + 164, 0xFFBDD0DE, true);
            this.drawWideSlider(graphics, left, this.panelY + 183, width, autoJump.velocityHeight() / 2.0F,
                String.format(java.util.Locale.ROOT, "%.2f", autoJump.velocityHeight()), 0xFF8FE2E7);
            graphics.text(this.font, "Choose Sprinting, Walking, or Always. Low Hop uses the slider value.", left,
                this.panelY + 207, 0xFF9FB1C2, false);
            return;
        }
        if (module instanceof AnchorMacroModule anchorMacro) {
            int left = this.contentX + 12, width = this.contentWidth - 24;
            this.drawButton(graphics, left, this.panelY + 96, width, 22, "MODE: " + anchorMacro.mode().toUpperCase(java.util.Locale.ROOT), false);
            this.drawButton(graphics, left, this.panelY + 122, width, 22, "SAFE ANCHOR: " + onOff(anchorMacro.safeAnchor()), anchorMacro.safeAnchor());
            this.drawButton(graphics, left, this.panelY + 148, width, 22, "IF UNGUARDED: " + anchorMacro.ifUnguarded().toUpperCase(java.util.Locale.ROOT), false);
            this.drawButton(graphics, left, this.panelY + 174, width, 22, "SWITCH BACK: " + onOff(anchorMacro.switchBack()), anchorMacro.switchBack());
            this.drawButton(graphics, left, this.panelY + 200, width, 22, "PROTECT LOOT: " + onOff(anchorMacro.protectLoot()), anchorMacro.protectLoot());
            this.fullbrightSliderX = left;
            this.fullbrightSliderWidth = width;
            graphics.text(this.font, "DELAY: " + anchorMacro.delayTicks() + " ticks", left, this.panelY + 229, 0xFFBDD0DE, true);
            this.drawWideSlider(graphics, left, this.panelY + 245, width, anchorMacro.delayTicks() / 5.0F,
                anchorMacro.delayTicks() + " ticks", 0xFF8FE2E7);
            return;
        }
        if (module instanceof CrystalMacroModule crystalMacro) {
            int left = this.contentX + 12, width = this.contentWidth - 24;
            int gap = 6, half = (width - gap) / 2;
            this.drawButton(graphics, left, this.panelY + 96, half, 22, "AUTO OBSIDIAN: " + onOff(crystalMacro.autoObsidian()), crystalMacro.autoObsidian());
            this.drawButton(graphics, left + half + gap, this.panelY + 96, half, 22, "SWITCH BACK: " + onOff(crystalMacro.switchBack()), crystalMacro.switchBack());
            this.drawButton(graphics, left, this.panelY + 122, half, 22, "HUMAN PACE: " + onOff(crystalMacro.humanPace()), crystalMacro.humanPace());
            this.fullbrightSliderX = left;
            this.fullbrightSliderWidth = width;
            graphics.text(this.font, "BREAK DELAY: " + crystalMacro.breakDelay() + " ticks", left, this.panelY + 154, 0xFFBDD0DE, true);
            this.drawWideSlider(graphics, left, this.panelY + 170, width, crystalMacro.breakDelay() / 10.0F, crystalMacro.breakDelay() + " ticks", 0xFF8FE2E7);
            graphics.text(this.font, "PLACE DELAY: " + crystalMacro.placeDelay() + " ticks", left, this.panelY + 189, 0xFFBDD0DE, true);
            this.drawWideSlider(graphics, left, this.panelY + 205, width, crystalMacro.placeDelay() / 10.0F, crystalMacro.placeDelay() + " ticks", 0xFF8FE2E7);
            int halfWidth = (width - 8) / 2;
            graphics.text(this.font, "OBSIDIAN: " + crystalMacro.obsidianDelay() + " ticks", left, this.panelY + 224, 0xFFBDD0DE, true);
            graphics.text(this.font, "MAX DAMAGE: " + String.format(java.util.Locale.ROOT, "%.1f", crystalMacro.maxSelfDamage()), left + halfWidth + 8, this.panelY + 224, 0xFFBDD0DE, true);
            this.drawWideSlider(graphics, left, this.panelY + 240, halfWidth, crystalMacro.obsidianDelay() / 10.0F, crystalMacro.obsidianDelay() + " ticks", 0xFF8FE2E7);
            this.drawWideSlider(graphics, left + halfWidth + 8, this.panelY + 240, halfWidth, crystalMacro.maxSelfDamage() / 20.0F, String.format(java.util.Locale.ROOT, "%.1f", crystalMacro.maxSelfDamage()), 0xFF8FE2E7);
            return;
        }
        if (module instanceof BlockOverlayModule overlay) {
            this.drawBlockOverlayEditor(graphics, overlay);
            return;
        }
        if (module instanceof ZoomModule) {
            graphics.text(this.font, "SCROLL TO ZOOM", this.contentX + 14, this.panelY + 99,
                0xFFBDD0DE, true);
            graphics.text(this.font, "While zoom is on, the wheel zooms in and out.", this.contentX + 14,
                this.panelY + 122, 0xFF9FB1C2, false);
            graphics.text(this.font, "The hotbar does not scroll during that.", this.contentX + 14,
                this.panelY + 136, 0xFF9FB1C2, false);
            graphics.text(this.font, "Default bind is C.", this.contentX + 14,
                this.panelY + 158, 0xFF9FB1C2, false);
            return;
        }
        if (module instanceof BreadcrumbsModule breadcrumbs) {
            int left = this.contentX + 12;
            float[] hsb = Color.RGBtoHSB((breadcrumbs.getColor() >> 16) & 0xFF,
                (breadcrumbs.getColor() >> 8) & 0xFF, breadcrumbs.getColor() & 0xFF, null);
            if (!this.draggingWheel) {
                this.hue = hsb[0];
                this.saturation = hsb[1];
                this.brightness = hsb[2];
            }
            this.wheelX = left;
            this.wheelY = this.panelY + 110;
            this.wheelSize = Math.max(72, Math.min(104, this.panelHeight - 210));
            graphics.text(this.font, "TRAIL COLOR", left, this.panelY + 94, 0xFFBDD0DE, true);
            this.drawColorWheel(graphics);

            int right = this.wheelX + this.wheelSize + 18;
            int rightWidth = Math.max(64, this.contentX + this.contentWidth - 12 - right);
            this.fullbrightSliderX = right;
            this.fullbrightSliderWidth = rightWidth;
            graphics.text(this.font, "THICKNESS", right, this.panelY + 113, 0xFFBDD0DE, true);
            this.drawWideSlider(graphics, right, this.panelY + 137, rightWidth,
                (breadcrumbs.getThickness() - 0.5F) / 5.5F,
                String.format(java.util.Locale.ROOT, "%.1f px", breadcrumbs.getThickness()), 0xFF72D6E7);
            this.drawButton(graphics, right, this.panelY + 159, rightWidth, 20,
                breadcrumbs.cosmeticTrail() ? breadcrumbs.fadeName() : "SAVE TRAIL " + onOff(breadcrumbs.savesTrail()),
                !breadcrumbs.cosmeticTrail() && breadcrumbs.savesTrail());
            this.drawButton(graphics, right, this.panelY + 183, rightWidth, 20, "CLEAR TRAIL", false);
            this.drawButton(graphics, left, this.panelY + 219, this.contentWidth - 24, 22,
                breadcrumbs.lookName(), breadcrumbs.cosmeticTrail());
            if (breadcrumbs.cosmeticTrail()) {
                graphics.text(this.font, "Cosmetic trails appear in third person (F5).", left, this.panelY + 250, StudioUi.MUTED, false);
            }
            graphics.text(this.font, breadcrumbs.pointCount() + " TRAIL POINTS", right,
                this.panelY + 211, 0xFF9FB1C2, false);
            graphics.text(this.font, "Disable clears · save keeps it.", right,
                this.panelY + 228, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof FreecamModule freecam) {
            graphics.text(this.font, "CAMERA SPEED", this.contentX + 14, this.panelY + 99,
                0xFFBDD0DE, true);
            this.drawWideSlider(graphics, this.fullbrightSliderX, this.panelY + 133,
                this.fullbrightSliderWidth, (freecam.getSpeed() - 0.1F) / 9.9F,
                String.format(java.util.Locale.ROOT, "%.1f", freecam.getSpeed()), 0xFF8FE2E7);
            graphics.text(this.font, "WASD + jump/sneak move. Scroll changes speed; sprint moves faster.", this.contentX + 14,
                this.panelY + 162, 0xFF9FB1C2, false);
            int left = this.contentX + 12;
            int gap = 4;
            int half = Math.max(1, (this.contentWidth - 28) / 2);
            int right = left + half + gap;
            int y = this.panelY + 181;
            this.drawButton(graphics, left, y, half, 20, freecam.isStaticView() ? "STATIC VIEW: ON" : "STATIC VIEW: OFF", freecam.isStaticView());
            this.drawButton(graphics, right, y, half, 20, freecam.reloadChunks() ? "RELOAD CHUNKS: ON" : "RELOAD CHUNKS: OFF", freecam.reloadChunks());
            this.drawButton(graphics, left, y + 23, half, 20, freecam.showHands() ? "SHOW HANDS: ON" : "SHOW HANDS: OFF", freecam.showHands());
            this.drawButton(graphics, right, y + 23, half, 20, freecam.keepsSneaking() ? "STAY SNEAKING: ON" : "STAY SNEAKING: OFF", freecam.keepsSneaking());
            this.drawButton(graphics, left, y + 46, half, 20, freecam.togglesOnDamage() ? "STOP ON DAMAGE: ON" : "STOP ON DAMAGE: OFF", freecam.togglesOnDamage());
            this.drawButton(graphics, right, y + 46, half, 20, freecam.togglesOnDeath() ? "STOP ON DEATH: ON" : "STOP ON DEATH: OFF", freecam.togglesOnDeath());
            this.drawButton(graphics, left, y + 69, this.contentWidth - 24, 20,
                freecam.togglesOnLog() ? "STOP ON DISCONNECT: ON" : "STOP ON DISCONNECT: OFF", freecam.togglesOnLog());
            return;
        }

        if (module instanceof FreeLookModule freeLook) {
            graphics.text(this.font, "CAMERA LOOK", this.contentX + 14, this.panelY + 99,
                0xFFBDD0DE, true);
            this.drawButton(graphics, this.contentX + 12, this.panelY + 113,
                this.contentWidth - 24, 22, "MODE: " + (freeLook.isToggleMode() ? "TOGGLE" : "HOLD"),
                freeLook.isToggleMode());
            graphics.text(this.font, "CAMERA PERSPECTIVE", this.contentX + 14, this.panelY + 148,
                0xFFBDD0DE, true);
            this.drawButton(graphics, this.contentX + 12, this.panelY + 163,
                this.contentWidth - 24, 22, freeLook.getPerspectiveName(), 0xFFEAF5FC,
                0x885C7183);
            graphics.text(this.font, "MAXIMUM CAMERA YAW", this.contentX + 14, this.panelY + 198,
                0xFFBDD0DE, true);
            this.drawWideSlider(graphics, this.fullbrightSliderX, this.panelY + 229,
                this.fullbrightSliderWidth, (freeLook.getMaxYaw() - 5.0F) / 355.0F,
                Math.round(freeLook.getMaxYaw()) + "°", 0xFF8FE2E7);
            graphics.text(this.font, "G is the default key · camera angle returns when released.", this.contentX + 14,
                this.panelY + 258, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof SurvivalFlyModule) {
            return;
        }

        if (module instanceof AntiHungerModule antiHunger) {
            boolean privateWorld = this.minecraft != null && this.minecraft.hasSingleplayerServer();
            boolean active = antiHunger.isEnabled() && privateWorld && antiHunger.isActive();
            graphics.text(this.font, "HUNGER PROTECTION", this.contentX + 14, this.panelY + 99,
                0xFFBDD0DE, true);
            tile(graphics, this.contentX + 12, this.panelY + 119,
                this.contentWidth - 24, 47, isRetroStyle() ? 0 : 7,
                active ? 0x66448369 : 0x44394552);
            String status = active ? "Food and saturation are locked"
                : !antiHunger.isEnabled() ? "Anti hunger is disabled"
                : "Waiting for a private singleplayer world";
            graphics.text(this.font, status, this.contentX + 21, this.panelY + 130, 0xFFEAF5FC, true);
            graphics.text(this.font, "Singleplayer only; it pauses on LAN or servers.",
                this.contentX + 21, this.panelY + 148, 0xFF9FB1C2, false);
            graphics.text(this.font, "Eating still fills you up; the bar just never drains.", this.contentX + 14,
                this.panelY + 187, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof CosmeticsModule cosmetics) {
            this.drawCosmeticsEditor(graphics, cosmetics);
            return;
        }

        if (module instanceof AppleSkinModule appleSkin) {
            graphics.text(this.font, "FOOD HUD SETTINGS", this.contentX + 14, this.panelY + 98,
                0xFFBDD0DE, true);
            this.drawAppleSkinOption(graphics, appleSkin, 0, "SATURATION BAR", this.panelY + 119);
            this.drawAppleSkinOption(graphics, appleSkin, 1, "HELD FOOD PREVIEW", this.panelY + 151);
            this.drawAppleSkinOption(graphics, appleSkin, 2, "FOOD VALUES IN TOOLTIP", this.panelY + 183);
            graphics.text(this.font, "Shows nutrition and saturation for edible items.", this.contentX + 14,
                this.panelY + 216, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof KeyToCommandModule commandModule) {
            graphics.text(this.font, "CHAT MESSAGE OR COMMAND", this.contentX + 14, this.panelY + 99,
                0xFFBDD0DE, true);
            graphics.outline(this.contentX + 12, this.panelY + 124, this.contentWidth - 24, 28,
                isRetroStyle() ? 0xFFB8A45A : isHudStyle() ? 0xFF73DDEC : 0x7790A9BC);
            graphics.text(this.font, "Press the bind to send the text in the box.",
                this.contentX + 14, this.panelY + 165, 0xFF9FB1C2, false);
            graphics.text(this.font, "Start with / to send a command; otherwise it sends chat.", this.contentX + 14,
                this.panelY + 183, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof TungPackSettings) {
            graphics.text(this.font, "BUILT-IN RESOURCE PACK", this.contentX + 14, this.panelY + 99,
                0xFFBDD0DE, true);
            tile(graphics, this.contentX + 12, this.panelY + 117, this.contentWidth - 24, 54, 8,
                module.isEnabled() ? 0x5A368B81 : 0x44394552);
            graphics.text(this.font, module.isEnabled() ? "Tung Tung sounds + totem are active"
                : "Tung Tung sounds + totem are disabled", this.contentX + 22, this.panelY + 129,
                0xFFEAF5FC, true);
            graphics.text(this.font, "One combined pack · changes reload resource assets",
                this.contentX + 22, this.panelY + 147, 0xFFAABBC9, false);
            graphics.text(this.font, "Use the ON / OFF button above to switch it.", this.contentX + 14,
                this.panelY + 188, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof KillAuraModule aura) {
            this.drawKillAuraEditor(graphics, aura);
            return;
        }

        if (module instanceof KeyPearlModule) {
            graphics.text(this.font, "HOTBAR PEARL", this.contentX + 14, this.panelY + 99,
                0xFFBDD0DE, true);
            graphics.text(this.font, "The hotbar actually selects the pearl, then throws,", this.contentX + 14,
                this.panelY + 122, 0xFF9FB1C2, false);
            graphics.text(this.font, "then selects the slot you were holding.", this.contentX + 14,
                this.panelY + 136, 0xFF9FB1C2, false);
            graphics.text(this.font, "Side mouse buttons can be bound. Default is mouse 4.", this.contentX + 14,
                this.panelY + 158, 0xFF9FB1C2, false);
            graphics.text(this.font, "Press Esc while binding to clear the key.", this.contentX + 14,
                this.panelY + 172, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof PearlCatchModule) {
            graphics.text(this.font, "SILENT CLUTCH", this.contentX + 14, this.panelY + 99,
                0xFFBDD0DE, true);
            graphics.text(this.font, "Silent aim looks straight up on the server and throws.", this.contentX + 14,
                this.panelY + 122, 0xFF9FB1C2, false);
            graphics.text(this.font, "throws an ender pearl, then a wind charge right after,", this.contentX + 14,
                this.panelY + 136, 0xFF9FB1C2, false);
            graphics.text(this.font, "then puts your hotbar and look back.", this.contentX + 14,
                this.panelY + 150, 0xFF9FB1C2, false);
            graphics.text(this.font, "Both items need to be on the hotbar.", this.contentX + 14,
                this.panelY + 172, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof PotRefillModule) {
            int left = this.contentX + 12;
            graphics.text(this.font, "Bind a key. It opens your inventory, shift-clicks", left, this.panelY + 99, 0xFF9FB1C2, false);
            graphics.text(this.font, "health splash and lingering pots into empty", left, this.panelY + 113, 0xFF9FB1C2, false);
            graphics.text(this.font, "hotbar slots, then closes the inventory.", left, this.panelY + 127, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof AntiBotModule) {
            AntiBotModule antiBot = (AntiBotModule) module;
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            this.drawButton(graphics, left, this.panelY + 92, width, 22,
                "MODE  " + antiBot.mode().name(), false);
            graphics.text(this.font, "Skips duplicate names, invalid profiles, and", left, this.panelY + 124, 0xFF9FB1C2, false);
            graphics.text(this.font, "impossible pitch. Missing tab entries are", left, this.panelY + 138, 0xFF9FB1C2, false);
            graphics.text(this.font, "checked after a short join grace period.", left, this.panelY + 152, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof TeamsModule teams) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            this.drawButton(graphics, left, this.panelY + 92, width, 20, "NAME COLOR", teams.usesNameColor());
            this.drawButton(graphics, left, this.panelY + 116, width, 20, "AUTO TEAMS", teams.usesAutoTeams());
            this.drawButton(graphics, left, this.panelY + 140, width, 20, "HELMET COLOR", teams.usesHelmetColor());
            graphics.text(this.font, "Also checks scoreboard teams and alliances.", left, this.panelY + 170, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof AutoPotModule autoPot) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            this.drawButton(graphics, left, this.panelY + 92, width, 20, "SLOW FALL", autoPot.throwsSlowFalling());
            this.drawButton(graphics, left, this.panelY + 116, width, 20, "POISON", autoPot.throwsPoison());
            this.drawButton(graphics, left, this.panelY + 140, width, 20, "BAD EFFECTS", autoPot.throwsBadEffects());
            graphics.text(this.font, "One press throws one of each stack. Silent aim stays down until it finishes.",
                left + 2, this.panelY + 168, 0xFF9FB1C2, false);
            graphics.text(this.font, "Slow Falling, Poison, and other harmful effects stay unless enabled.", left + 2,
                this.panelY + 182, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof InstaChargeModule) {
            graphics.text(this.font, "WIND CHARGE", this.contentX + 14, this.panelY + 99,
                0xFFBDD0DE, true);
            graphics.text(this.font, "Silent aim looks straight down on the server and throws.", this.contentX + 14,
                this.panelY + 122, 0xFF9FB1C2, false);
            graphics.text(this.font, "The camera stays where it is. The charge still goes down.", this.contentX + 14,
                this.panelY + 136, 0xFF9FB1C2, false);
            graphics.text(this.font, "The wind charge has to be on your hotbar.", this.contentX + 14,
                this.panelY + 158, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof CrystalAuraModule crystal) {
            int left = this.contentX + 12;
            graphics.text(this.font, "DELAY", left, this.panelY + 94, 0xFFBDD0DE, true);
            this.drawWideSlider(graphics, this.fullbrightSliderX, this.panelY + 118, this.fullbrightSliderWidth,
                crystal.getDelay() / 500.0F, crystal.getDelay() + " ms", 0xFF8FE2E7);
            graphics.text(this.font, "Hold right click on obsidian with an end crystal. Your click is not sent.", left,
                this.panelY + 140, 0xFF9FB1C2, false);
            graphics.text(this.font, "Silent aim breaks and places, even if a crystal is in the way.", left,
                this.panelY + 154, 0xFF9FB1C2, false);
            graphics.text(this.font, "The delay is the wait between each hit, in milliseconds.", left,
                this.panelY + 168, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof LungeSwapModule) {
            graphics.text(this.font, "SPEAR MACRO", this.contentX + 14, this.panelY + 92, 0xFFBDD0DE, true);
            graphics.text(this.font, "One press runs the macro once, like Insta Charge.", this.contentX + 14,
                this.panelY + 112, 0xFF9FB1C2, false);
            graphics.text(this.font, "It only works in the 9th hotbar slot.", this.contentX + 14,
                this.panelY + 126, 0xFF9FB1C2, false);
            graphics.text(this.font, "The lunge spear has to be there. Select 0 is the other slot.", this.contentX + 14,
                this.panelY + 148, 0xFF9FB1C2, false);
            graphics.text(this.font, "Changing this keybind also changes the macro keybind.", this.contentX + 14,
                this.panelY + 170, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof ScaffoldModule scaffold) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int half = (width - 4) / 2;
            this.drawButton(graphics, left, this.panelY + 92, half, 20, "MODE  " + scaffold.getModeName(), false);
            this.drawButton(graphics, left + half + 4, this.panelY + 92, width - half - 4, 20, "SWITCH BACK",
                scaffold.switchesBack());
            this.drawButton(graphics, left, this.panelY + 116, half, 20, "REMOVE LIMITS", scaffold.removesLimits());
            this.drawButton(graphics, left + half + 4, this.panelY + 116, width - half - 4, 20, "ANIMATION",
                scaffold.showsAnimation());
            this.drawButton(graphics, left, this.panelY + 140, width, 20, "BLOCKS AHEAD  " + scaffold.getBlocksAhead(), false);
            graphics.text(this.font, "Legit aims down and sneaks the edge. Rage places ahead.", left + 2,
                this.panelY + 170, 0xFF9FB1C2, false);
            graphics.text(this.font, "Telly jumps and places in the air. Hold jump to stair up.", left + 2,
                this.panelY + 184, 0xFF9FB1C2, false);
            graphics.text(this.font, "Remove Limits is Legit only. Blocks Ahead is Rage only.", left + 2,
                this.panelY + 198, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof AutoClickerModule clicker) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int half = (width - 4) / 2;
            this.drawButton(graphics, left, this.panelY + 92, half, 20, "MODE  " + clicker.getModeName(), false);
            this.drawButton(graphics, left + half + 4, this.panelY + 92, width - half - 4, 20,
                "BUTTON  " + clicker.getButtonName(), false);
            this.drawButton(graphics, left, this.panelY + 116, half, 20, "MIN CPS  " + clicker.getMinCps(), false);
            this.drawButton(graphics, left + half + 4, this.panelY + 116, width - half - 4, 20,
                "MAX CPS  " + clicker.getMaxCps(), false);
            graphics.text(this.font, "Constant clicks inside the CPS band. Hold Down clicks", left + 2,
                this.panelY + 148, 0xFF9FB1C2, false);
            graphics.text(this.font, "while you hold the mouse. Hold keeps the button down.", left + 2,
                this.panelY + 162, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof TriggerBotModule trigger) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int half = (width - 4) / 2;
            this.drawButton(graphics, left, this.panelY + 92, width, 20, "TARGET  " + trigger.getTargetName(), false);
            this.drawButton(graphics, left, this.panelY + 116, half, 20, "COOLDOWN", trigger.respectsCooldown());
            this.drawButton(graphics, left + half + 4, this.panelY + 116, width - half - 4, 20, "JITTER",
                trigger.jitters());
            graphics.text(this.font, "Attacks when your crosshair is already on the target.", left + 2,
                this.panelY + 148, 0xFF9FB1C2, false);
            graphics.text(this.font, "Cooldown waits for a full swing. Jitter adds a short delay.", left + 2,
                this.panelY + 162, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof TriggerBotV2Module trigger) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int half = (width - 4) / 2;
            this.drawButton(graphics, left, this.panelY + 92, half, 20, "PLAYERS", trigger.targetsPlayers());
            this.drawButton(graphics, left + half + 4, this.panelY + 92, width - half - 4, 20,
                "HOSTILES", trigger.targetsHostiles());
            this.drawButton(graphics, left, this.panelY + 116, half, 20, "INVISIBLE", trigger.targetsInvisible());
            this.drawButton(graphics, left + half + 4, this.panelY + 116, width - half - 4, 20,
                "WEAPONS ONLY", trigger.weaponsOnly());
            this.drawButton(graphics, left, this.panelY + 140, half, 20,
                "CRITS  " + trigger.getCritMode(), false);
            this.drawButton(graphics, left + half + 4, this.panelY + 140, width - half - 4, 20,
                "HOLD ATTACK", trigger.holdsAttack());
            this.drawWideSlider(graphics, this.aimSliderX(false), this.panelY + 180,
                this.aimSliderWidth(true), trigger.getReaction() / 10.0F,
                "REACTION  " + trigger.getReaction() + " ticks", 0xFFFFB966);
            graphics.text(this.font, "Attacks targets already under your crosshair.", left + 2,
                this.panelY + 214, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof WTapRecodeModule wtap) {
            this.drawButton(graphics, this.contentX + 12, this.panelY + 92, this.contentWidth - 24, 20,
                "MODE  " + wtap.getModeName(), false);
            this.drawWideSlider(graphics, this.aimSliderX(false), this.panelY + 132,
                this.aimSliderWidth(true), (wtap.getHoldTicks() - 1) / 2.0F,
                "HOLD  " + wtap.getHoldTicks() + " ticks", 0xFF8FE2E7);
            graphics.text(this.font, "Resets sprint after your charged sprint hit.", this.contentX + 14,
                this.panelY + 166, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof JumpResetModule jumpReset) {
            graphics.text(this.font, jumpReset.panelNote(), this.contentX + 14, this.panelY + 92,
                0xFF9FB1C2, false);
            return;
        }

        if (module instanceof AutoTrapModule trap) {
            this.drawButton(graphics, this.contentX + 12, this.panelY + 92,
                this.contentWidth - 24, 20, "TOP BLOCK", trap.placesTop());
            this.drawWideSlider(graphics, this.aimSliderX(false), this.panelY + 132,
                this.aimSliderWidth(true), (trap.getRange() - 1.0F) / 5.0F,
                "RANGE  " + String.format(java.util.Locale.ROOT, "%.1f", trap.getRange()), 0xFF8FE2E7);
            graphics.text(this.font, trap.panelNote(), this.contentX + 14, this.panelY + 166,
                0xFF9FB1C2, false);
            return;
        }

        if (module instanceof AimAssistModule aim) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int half = (width - 4) / 2;
            this.drawButton(graphics, left, this.panelY + 92, half, 20, "TARGET  " + aim.getTargetName(), false);
            this.drawButton(graphics, left + half + 4, this.panelY + 92, width - half - 4, 20,
                "POINT  " + aim.getPointName(), false);
            this.drawButton(graphics, left, this.panelY + 116, half, 20, "SORT  " + aim.getPriorityName(), false);
            this.drawButton(graphics, left + half + 4, this.panelY + 116, width - half - 4, 20,
                "AXIS  " + aim.getAxisName(), false);
            this.drawButton(graphics, left, this.panelY + 140, half, 20, "SMOOTH  " + aim.getSmoothName(), false);
            this.drawButton(graphics, left + half + 4, this.panelY + 140, width - half - 4, 20, "ONLY WEAPON",
                aim.onlyWeapon());
            this.drawButton(graphics, left, this.panelY + 164, half, 20, "PREDICT", aim.predicts());
            int speedY = this.panelY + 216;
            this.drawWideSlider(graphics, this.aimSliderX(false), speedY, this.aimSliderWidth(true),
                (aim.getSpeed() - 1) / 99.0F, "SPEED  " + aim.getSpeed() + "%", 0xFFFFB966);
            int row = speedY + 40;
            this.drawWideSlider(graphics, this.aimSliderX(false), row, this.aimSliderWidth(true),
                aim.getLead() / 100.0F, "LEAD  " + aim.getLead() + "%", 0xFFFFB966);
            row += 40;
            this.drawWideSlider(graphics, this.aimSliderX(false), row, this.aimSliderWidth(false),
                (aim.getRange() - 1.0F) / 7.0F, "RANGE  " + aim.getRangeLabel(), 0xFF8FE2E7);
            this.drawWideSlider(graphics, this.aimSliderX(true), row, this.aimSliderWidth(false),
                (aim.getFov() - 1) / 179.0F, "FOV  " + aim.getFov(), 0xFF8FE2E7);
            row += 40;
            this.drawWideSlider(graphics, this.aimSliderX(false), row, this.aimSliderWidth(false),
                aim.getSafeZone() / 100.0F, "SAFE  " + aim.getSafeZone() + "%", 0xFF8FE2E7);
            this.drawWideSlider(graphics, this.aimSliderX(true), row, this.aimSliderWidth(false),
                aim.getHurtTime() / 10.0F, "HURT  " + aim.getHurtTime(), 0xFF8FE2E7);
            row += 40;
            this.drawWideSlider(graphics, this.aimSliderX(false), row, this.aimSliderWidth(false),
                (aim.getHorizontalSpeed() - 1) / 99.0F, "YAW  " + aim.getHorizontalSpeed() + "%", 0xFF8FE2E7);
            this.drawWideSlider(graphics, this.aimSliderX(true), row, this.aimSliderWidth(false),
                (aim.getVerticalSpeed() - 1) / 99.0F, "PITCH  " + aim.getVerticalSpeed() + "%", 0xFF8FE2E7);
            row += 40;
            this.drawWideSlider(graphics, this.aimSliderX(false), row, this.aimSliderWidth(false),
                aim.getDirectionFactor() / 100.0F, "REACT  " + aim.getDirectionFactor() + "%", 0xFF8FE2E7);
            this.drawWideSlider(graphics, this.aimSliderX(true), row, this.aimSliderWidth(false),
                aim.getMidpoint(), "CURVE  " + aim.getMidpointLabel(), 0xFF8FE2E7);
            graphics.text(this.font, "Only Weapon aims while you hold a weapon. Predict leads them.", left + 2,
                row + 22, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof AimAssistV2Module aim) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int half = (width - 4) / 2;
            this.drawButton(graphics, left, this.panelY + 92, half, 20, "WEAPONS ONLY", aim.weaponsOnly());
            this.drawButton(graphics, left + half + 4, this.panelY + 92, width - half - 4, 20,
                "VERTICAL", aim.vertical());
            this.drawWideSlider(graphics, this.aimSliderX(false), this.panelY + 158,
                this.aimSliderWidth(true), (aim.getRange() - 3.0F) / 3.0F,
                "RANGE  " + String.format(java.util.Locale.ROOT, "%.1f", aim.getRange()), 0xFF8FE2E7);
            this.drawWideSlider(graphics, this.aimSliderX(false), this.panelY + 198,
                this.aimSliderWidth(true), (aim.getFov() - 10.0F) / 170.0F,
                "FOV  " + Math.round(aim.getFov()), 0xFF8FE2E7);
            this.drawWideSlider(graphics, this.aimSliderX(false), this.panelY + 238,
                this.aimSliderWidth(true), (aim.getSpeed() - 10.0F) / 170.0F,
                "SPEED  " + Math.round(aim.getSpeed()) + "°/s", 0xFFFFB966);
            graphics.text(this.font, "Follows your mouse for a short, smooth nudge.", left + 2,
                this.panelY + 270, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof AutoTotemModule totem) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int half = (width - 4) / 2;
            this.drawButton(graphics, left, this.panelY + 92, half, 20, "MODE  " + totem.getModeName(), false);
            this.drawButton(graphics, left + half + 4, this.panelY + 92, width - half - 4, 20, "HEALTH",
                totem.usesHealth());
            this.drawButton(graphics, left, this.panelY + 116, half, 20, "HP  " + totem.getThreshold(), false);
            this.drawButton(graphics, left + half + 4, this.panelY + 116, width - half - 4, 20,
                totem.getHoleLabel(), totem.usesSafety());
            this.drawButton(graphics, left, this.panelY + 140, half, 20, "SWITCH BACK", totem.switchesBack());
            this.drawButton(graphics, left + half + 4, this.panelY + 140, width - half - 4, 20, "PAUSE",
                totem.pausesMovement());
            this.drawButton(graphics, left, this.panelY + 164, half, 20, "NO POP", totem.hidesPop());
            this.drawButton(graphics, left + half + 4, this.panelY + 164, width - half - 4, 20, "CRYSTALS",
                totem.predictsExplosions());
            this.drawButton(graphics, left, this.panelY + 188, half, 20, "FALL", totem.predictsFall());
            this.drawButton(graphics, left + half + 4, this.panelY + 188, width - half - 4, 20, "NO ARMOR",
                totem.wantsArmor());
            graphics.text(this.font, "Switch swaps offhand. Smart uses the hotbar swap key.", left + 2,
                this.panelY + 216, 0xFF9FB1C2, false);
            graphics.text(this.font, "PickUp moves the cursor. Health keeps the totem for danger.", left + 2,
                this.panelY + 230, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof AutoInventoryTotemModule totem) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int half = (width - 4) / 2;
            this.drawButton(graphics, left, this.panelY + 92, half, 20, "CLOSE AFTER REFILL",
                totem.closesAfterRefill());
            this.drawButton(graphics, left + half + 4, this.panelY + 92, width - half - 4, 20,
                "USE HOTBAR TOTEMS", totem.usesHotbarTotems());
            this.drawWideSlider(graphics, this.aimSliderX(false), this.panelY + 132,
                this.aimSliderWidth(true), (totem.getDelayTicks() - 1) / 9.0F,
                "REFILL DELAY  " + totem.getDelayTicks() + " ticks", 0xFF8FE2E7);
            graphics.text(this.font, "Opens the inventory when your offhand is empty.", left + 2,
                this.panelY + 166, 0xFF9FB1C2, false);
            graphics.text(this.font, "Refills with a visible click, then closes if selected.", left + 2,
                this.panelY + 182, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof NameMaskModule) {
            graphics.text(this.font, "NAME MASK", this.contentX + 14, this.panelY + 92, 0xFFBDD0DE, true);
            graphics.text(this.font, "While this is on, your name reads lon in the", this.contentX + 14,
                this.panelY + 114, 0xFF9FB1C2, false);
            graphics.text(this.font, "tab list, nametag, scoreboard name, and chat.", this.contentX + 14,
                this.panelY + 128, 0xFF9FB1C2, false);
            graphics.text(this.font, "Your skin becomes the orange Tung Tung figure.", this.contentX + 14,
                this.panelY + 150, 0xFF9FB1C2, false);
            graphics.text(this.font, "Other players still see your real name and skin.", this.contentX + 14,
                this.panelY + 172, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof ShieldStatusModule shieldStatus) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int half = (width - 4) / 2;
            this.drawButton(graphics, left, this.panelY + 92, half, 20, "EDIT POSITION",
                0xFFEAF5FC, 0x885C7183);
            this.drawButton(graphics, left + half + 4, this.panelY + 92, width - half - 4, 20, "HIDE IF EMPTY",
                shieldStatus.hidesWithoutShield());
            this.drawButton(graphics, left, this.panelY + 116, width, 20, "TARGET INFO", shieldStatus.showsTarget());
            if (this.minecraft != null && this.minecraft.player != null) {
                ShieldStatusModule.State state = shieldStatus.getState(this.minecraft.player);
                graphics.text(this.font, "NOW: " + state.getLabel(), left + 2, this.panelY + 148, state.getColor(), true);
            }
            graphics.text(this.font, "Edit Position moves this plate in the HUD editor.", left + 2, this.panelY + 166,
                0xFF9FB1C2, false);
            graphics.text(this.font, "Disabled = axed; the bar is the cooldown.", left + 2, this.panelY + 194,
                0xFF9FB1C2, false);
            return;
        }

        if (module instanceof EntityEspModule esp) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int third = Math.max(24, (width - 8) / 3);
            for (int kind = 0; kind < 3; kind++) {
                this.drawButton(graphics, left + kind * (third + 4), this.panelY + 92, third, 22,
                    EntityEspModule.label(kind), esp.shows(kind));
            }
            this.drawButton(graphics, left, this.panelY + 120, width, 22, "TRACERS", esp.showsTracers());
            graphics.text(this.font, "RANGE", left, this.panelY + 150, 0xFFBDD0DE, true);
            this.drawWideSlider(graphics, this.fullbrightSliderX, this.panelY + 168, this.fullbrightSliderWidth,
                (esp.getRange() - 8) / 120.0F, esp.getRange() + " blocks", 0xFF8FE2E7);
            graphics.text(this.font, "COLOR  " + EntityEspModule.label(this.selectedEntityKind), left,
                this.panelY + 196, 0xFFBDD0DE, true);
            this.placeColorWheel();
            graphics.text(this.font, "COLOR WHEEL", this.wheelX, this.wheelY - 12, 0xFF91A7B9, false);
            this.drawColorWheel(graphics);
            return;
        }

        if (module instanceof HackerShaderModule hacker) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            this.drawButton(graphics, left, this.panelY + 92, width, 24,
                "GRADE · " + hacker.getStyleName(), 0xFFEAF5FC, 0x885C7183);
            graphics.text(this.font, "Retints the world, then adds scanlines and a vignette.", left,
                this.panelY + 132, 0xFF9FB1C2, false);
            graphics.text(this.font, "Matrix, amber, cyan, or glitch. Nothing about combat changes.", left,
                this.panelY + 146, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof Golden3BlockModule) {
            graphics.text(this.font, "GOLDEN 3 BLOCK", this.contentX + 14, this.panelY + 92, 0xFFBDD0DE, true);
            graphics.text(this.font, "While a player is within 8 blocks, you walk toward them", this.contentX + 14,
                this.panelY + 114, 0xFF9FB1C2, false);
            graphics.text(this.font, "or back away until the gap is exactly 3 blocks.", this.contentX + 14,
                this.panelY + 128, 0xFF9FB1C2, false);
            graphics.text(this.font, "At 3 blocks, Kill Aura turns on if it is still off.", this.contentX + 14,
                this.panelY + 150, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof WaypointModule) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            this.drawButton(graphics, left, this.panelY + 92, width - 90, 20, "ADD HERE", true);
            boolean bindingAdd = this.waitingForKey && this.recorderBind == 3;
            this.drawButton(graphics, left + width - 86, this.panelY + 92, 86, 20,
                bindingAdd ? "ESC UNBIND" : "KEY " + ModuleManager.WAYPOINTS.addKeyName(), bindingAdd);
            java.util.List<WaypointModule.Marker> markers = WaypointModule.markers();
            int rowY = this.panelY + 146;
            for (int index = 0; index < markers.size(); index++) {
                WaypointModule.Marker marker = markers.get(index);
                this.drawButton(graphics, left, rowY, width, 18, marker.name + "  " + marker.x + " " + marker.y + " " + marker.z,
                    index == this.waypointPick);
                rowY += 20;
            }
            if (markers.isEmpty()) {
                graphics.text(this.font, "No waypoints yet.", left, this.panelY + 150, 0xFF9FB1C2, false);
                return;
            }
            WaypointModule.Marker picked = markers.get(Math.max(0, Math.min(this.waypointPick, markers.size() - 1)));
            int tools = rowY + 8;
            int half = (width - 4) / 2;
            this.drawButton(graphics, left, tools, half, 18, "COLOR", false);
            this.drawButton(graphics, left + half + 4, tools, width - half - 4, 18, picked.global ? "GLOBAL" : "LOCAL", picked.global);
            this.drawButton(graphics, left, tools + 22, half, 18, picked.visible ? "SHOWN" : "HIDDEN", picked.visible);
            this.drawButton(graphics, left + half + 4, tools + 22, width - half - 4, 18, "DELETE", false);
            this.drawButton(graphics, left, tools + 44, 36, 18, "X-", false);
            this.drawButton(graphics, left + 40, tools + 44, 36, 18, "X+", false);
            this.drawButton(graphics, left + 80, tools + 44, 36, 18, "Y-", false);
            this.drawButton(graphics, left + 120, tools + 44, 36, 18, "Y+", false);
            this.drawButton(graphics, left + 160, tools + 44, 36, 18, "Z-", false);
            this.drawButton(graphics, left + 200, tools + 44, 36, 18, "Z+", false);
            this.drawButton(graphics, left, tools + 66, width, 18, "TELEPORT", false);
            return;
        }

        if (module instanceof KillEffectModule effect) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            this.drawButton(graphics, left, this.panelY + 99, width, 22, "‹   " + effect.designName() + "   ›", false);
            this.drawButton(graphics, left, this.panelY + 128, width, 22,
                effect.showsNearby() ? "EVENTS: NEARBY DEATHS" : "EVENTS: YOUR KILLS", effect.showsNearby());
            graphics.text(this.font, "Totem bursts are in Pop Particles.", left, this.panelY + 162, StudioUi.MUTED, false);
            return;
        }

        if (module instanceof MaceSwapModule mace) {
            int left = this.contentX + 12;
            graphics.text(this.font, "MIN FALL  " + String.format(java.util.Locale.ROOT, "%.1f", mace.getMinFall()),
                left, this.panelY + 96, 0xFFBDD0DE, true);
            this.drawWideSlider(graphics, this.fullbrightSliderX, this.panelY + 140, this.fullbrightSliderWidth,
                (mace.getMinFall() - 0.5F) / 7.5F, String.format(java.util.Locale.ROOT, "%.1f", mace.getMinFall()), 0xFFFFB966);
            graphics.text(this.font, "While you are falling, a sword or axe hit", left, this.panelY + 166, 0xFF9FB1C2, false);
            graphics.text(this.font, "presses that hotbar key, then the old slot.", left, this.panelY + 180, 0xFF9FB1C2, false);
            graphics.text(this.font, "Density is used first. Breach is the fallback.", left, this.panelY + 194, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof ElytraSwapModule elytra) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int half = (width - 4) / 2;
            this.drawButton(graphics, left, this.panelY + 92, width, 22, elytra.modeName(), elytra.isKeyMode());
            this.drawButton(graphics, left, this.panelY + 118, half, 22, "PLAYERS", elytra.targetsPlayers());
            this.drawButton(graphics, left + half + 4, this.panelY + 118, width - half - 4, 22,
                "HOSTILES", elytra.targetsHostiles());
            graphics.text(this.font, "BLOCKS UNDER YOU", left, this.panelY + 152, 0xFFBDD0DE, true);
            this.drawWideSlider(graphics, this.fullbrightSliderX, this.panelY + 184, this.fullbrightSliderWidth,
                (elytra.getBlocks() - 1.0F) / 15.0F, String.format(java.util.Locale.ROOT, "%.0f", elytra.getBlocks()), 0xFF8FE2E7);
            if (elytra.isKeyMode()) {
                graphics.text(this.font, "Selects that hotbar slot, right clicks, then", left, this.panelY + 206, 0xFF9FB1C2, false);
                graphics.text(this.font, "selects the slot you were holding.", left, this.panelY + 220, 0xFF9FB1C2, false);
            } else {
                graphics.text(this.font, "Wearing an elytra, that swap runs when a", left, this.panelY + 206, 0xFF9FB1C2, false);
                graphics.text(this.font, "chosen target is within this many blocks below.", left, this.panelY + 220, 0xFF9FB1C2, false);
            }
            return;
        }

        if (module instanceof RecorderModule recorder) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int bindW = 86;
            int actionW = Math.max(40, width - bindW - 4);
            graphics.text(this.font, "NOW: " + recorder.status(), left, this.panelY + 92, 0xFFBDD0DE, true);
            boolean bindingStart = this.waitingForKey && this.recorderBind == 1;
            boolean bindingPause = this.waitingForKey && this.recorderBind == 2;
            this.drawButton(graphics, left, this.panelY + 112, actionW, 22, "START/STOP RECORDING", false);
            this.drawButton(graphics, left + actionW + 4, this.panelY + 112, bindW, 22,
                bindingStart ? "ESC UNBIND" : "BIND " + recorder.getKeyName(), bindingStart);
            this.drawButton(graphics, left, this.panelY + 140, actionW, 22,
                com.example.examplemod.client.media.GameRecorder.isPaused() ? "RESUME RECORDING" : "PAUSE RECORDING",
                false);
            this.drawButton(graphics, left + actionW + 4, this.panelY + 140, bindW, 22,
                bindingPause ? "ESC UNBIND" : "BIND " + recorder.pauseKeyName(), bindingPause);
            return;
        }

        if (module instanceof LibraryModule) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            this.drawButton(graphics, left, this.panelY + 99, width, 22, "OPEN LIBRARY", false);
            graphics.text(this.font, "Screenshots are copied to the clipboard.", left,
                this.panelY + 132, 0xFF9FB1C2, false);
            graphics.text(this.font, "Recordings from Recorder are listed here too.", left,
                this.panelY + 146, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof ToolModule tool) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            this.drawButton(graphics, this.bindButtonX, this.bindButtonY, 82, 23,
                this.waitingForKey ? "ESC UNBIND" : "BIND: " + module.getKeyName(),
                hudTextColor(), 0x885C7183);
            this.drawButton(graphics, left, this.panelY + 102, width, 24, tool.openButtonLabel(), false);
            String note = tool.panelNote();
            if (note != null && !note.isBlank()) {
                graphics.text(this.font, this.font.plainSubstrByWidth(note, width), left + 2,
                    this.panelY + 138, 0xFF9FB1C2, false);
            }
            return;
        }

        if (module instanceof LowFireModule) {
            graphics.text(this.font, "Drops the fire on your screen so you can still see.", this.contentX + 14,
                this.panelY + 99, 0xFF9FB1C2, false);
            return;
        }
        if (module instanceof PerformanceModule performance) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            this.drawButton(graphics, left, this.panelY + 96, width, 21,
                performance.optimize() ? "OPTIMIZE CLIENT: ON" : "OPTIMIZE CLIENT: OFF", performance.optimize());
            this.drawButton(graphics, left, this.panelY + 122, width, 21,
                performance.showStats() ? "SHOW STATS: ON" : "SHOW STATS: OFF", performance.showStats());
            this.drawButton(graphics, left, this.panelY + 148, width, 21,
                performance.distanceCull() ? "DISTANCE CULL: ON" : "DISTANCE CULL: OFF", performance.distanceCull());
            this.drawButton(graphics, left, this.panelY + 174, width, 21,
                String.format(java.util.Locale.ROOT, "SCAN BUDGET  %.1f MS", performance.scanBudgetMs()), false);
            graphics.text(this.font, "Optimize slows block and storage scans.", left, this.panelY + 206, 0xFF9FB1C2, false);
            graphics.text(this.font, "Distance cull skips far mobs. A higher budget scans sooner.", left,
                this.panelY + 220, 0xFF9FB1C2, false);
            return;
        }
        if (module instanceof StaffListModule staff) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            this.drawButton(graphics, left, this.panelY + 96, width, 21,
                staff.chatAlerts() ? "CHAT ALERTS: ON" : "CHAT ALERTS: OFF", staff.chatAlerts());
            graphics.text(this.font, "Ranks on the tab list show at the top right.", left, this.panelY + 128, 0xFF9FB1C2, false);
            graphics.text(this.font, "A staff member who was close and drops off the tab stays listed.", left,
                this.panelY + 142, 0xFF9FB1C2, false);
            return;
        }
        if (module instanceof AntiVanishModule vanish) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            this.drawButton(graphics, left, this.panelY + 96, width, 21,
                vanish.chatAlerts() ? "CHAT ALERTS: ON" : "CHAT ALERTS: OFF", vanish.chatAlerts());
            graphics.text(this.font, "Players who leave the tab while they were nearby stay listed.", left,
                this.panelY + 128, 0xFF9FB1C2, false);
            graphics.text(this.font, "A body with no tab entry, or a spectator with no body, is listed too.", left,
                this.panelY + 142, 0xFF9FB1C2, false);
            return;
        }
        if (module instanceof SmallShieldModule) {
            graphics.text(this.font, "Shrinks the shield in your hand.", this.contentX + 14,
                this.panelY + 99, 0xFF9FB1C2, false);
            return;
        }
        if (module instanceof SmallTotemModule) {
            graphics.text(this.font, "Shrinks the totem in your hand.", this.contentX + 14,
                this.panelY + 99, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof CpsTesterModule cps) {
            int left = this.contentX + 12, width = this.contentWidth - 24;
            graphics.text(this.font, "CLICKS PER SECOND", left, this.panelY + 99, 0xFFBDD0DE, true);
            int tabGap = 6, tabWidth = (width - tabGap * 2) / 3;
            int[] durations = {5, 10, 60};
            for (int i = 0; i < durations.length; i++) {
                this.drawButton(graphics, left + i * (tabWidth + tabGap), this.panelY + 111, tabWidth, 20,
                    durations[i] == 60 ? "1 MIN" : durations[i] + " SEC", cps.getDurationSeconds() == durations[i]);
            }
            int gap = 10, half = (width - gap) / 2;
            int boxY = this.panelY + 141;
            int leftX2 = left + half + gap;
            this.drawButton(graphics, left, boxY, half, 96,
                String.format(java.util.Locale.ROOT, "LEFT  ·  %d CLICKS  ·  %.1f CPS", cps.getClicks(true), cps.getCps(true)), false);
            this.drawButton(graphics, leftX2, boxY, width - half - gap, 96,
                String.format(java.util.Locale.ROOT, "RIGHT  ·  %d CLICKS  ·  %.1f CPS", cps.getClicks(false), cps.getCps(false)), false);
            float leftPulse = cps.clickPulse(true), rightPulse = cps.clickPulse(false);
            if (leftPulse > 0.01F) graphics.outline(left, boxY, half, 96, (Math.round(leftPulse * 220) << 24) | 0x75E7FF);
            if (rightPulse > 0.01F) graphics.outline(leftX2, boxY, width - half - gap, 96, (Math.round(rightPulse * 220) << 24) | 0x75E7FF);
            String status = cps.isRunning() ? String.format(java.util.Locale.ROOT, "TIME LEFT  %.1f S", cps.getSecondsLeft())
                : cps.getClicks(true) + cps.getClicks(false) > 0
                    ? String.format(java.util.Locale.ROOT, "COMPLETE  ·  LEFT %.1f CPS  ·  RIGHT %.1f CPS", cps.getCps(true), cps.getCps(false))
                    : "CHOOSE A DURATION, THEN CLICK THE LEFT OR RIGHT PANEL";
            graphics.text(this.font, status, left, this.panelY + 247, 0xFF9FB1C2, false);
            this.drawButton(graphics, left, this.panelY + 270, width, 20, "RESET", false);
            return;
        }

        if (module instanceof NoRenderModule noRender) {
            NoRenderModule.Feature[] features = NoRenderModule.features();
            int pageSize = 14;
            int pages = (features.length + pageSize - 1) / pageSize;
            this.noRenderPage = Math.max(0, Math.min(this.noRenderPage, pages - 1));
            int left = this.contentX + 12;
            int gap = 4;
            int colWidth = (this.contentWidth - 28 - gap) / 2;
            int startY = this.panelY + 98;
            graphics.text(this.font, "VISIBILITY OPTIONS", left, this.panelY + 91, 0xFFBDD0DE, true);
            for (int i = 0; i < pageSize; i++) {
                int index = this.noRenderPage * pageSize + i;
                if (index >= features.length) break;
                int col = i / 7;
                int row = i % 7;
                int x = left + col * (colWidth + gap);
                int y = startY + row * 23;
                this.drawButton(graphics, x, y, colWidth, 20, features[index].label(), noRender.isHidden(features[index]));
            }
            this.drawButton(graphics, left, this.panelY + 270, 70, 20, "PREV", this.noRenderPage > 0);
            graphics.centeredText(this.font, (this.noRenderPage + 1) + " / " + pages,
                this.contentX + this.contentWidth / 2, this.panelY + 276, 0xFFEAF5FC);
            this.drawButton(graphics, this.contentX + this.contentWidth - 82, this.panelY + 270,
                70, 20, "NEXT", this.noRenderPage + 1 < pages);
            return;
        }

        if (module instanceof HudModule hud) {
            int tileWidth = this.hudTileWidth();
            this.drawButton(graphics, this.hudTileX(0), this.panelY + 87, tileWidth, 22,
                "HUD " + onOff(hud.isEnabled()), hud.isEnabled());
            this.drawButton(graphics, this.hudTileX(1), this.panelY + 87, tileWidth, 22,
                this.waitingForKey ? "PRESS A KEY" : "BIND: " + hud.getKeyName(), this.waitingForKey);
            this.drawButton(graphics, this.hudTileX(2), this.panelY + 87, tileWidth, 22, "EDIT LAYOUT", false);
            for (int slot = 0; slot < HUD_TOGGLE_COUNT; slot++) {
                this.drawButton(graphics, this.hudTileX(slot), this.hudTileY(slot), tileWidth, 21,
                    hud.getElementLabel(slot), hud.isElementEnabled(slot));
            }
            int extraY = this.hudExtrasY();
            int half = (this.contentWidth - 28) / 2;
            graphics.text(this.font, "HUD WIDGETS", this.contentX + 12, extraY - 12, StudioUi.MUTED, false);
            for (int index = 0; index < ModuleManager.HUD_COMPONENTS.size(); index++) {
                Module widget = ModuleManager.HUD_COMPONENTS.get(index);
                int x = this.contentX + 12 + index % 2 * (half + 4);
                int y = extraY + index / 2 * 24;
                int optionsWidth = this.hudWidgetOptionsWidth(half);
                this.drawButton(graphics, x, y, half - optionsWidth - 2, 20, widget.getName(), widget.isEnabled());
                this.drawButton(graphics, x + half - optionsWidth, y, optionsWidth, 20, "›", false);
            }
            int crossY = this.hudCrossY();
            this.drawButton(graphics, this.contentX + 12, crossY, half, 18,
                "CROSSHAIR " + (hud.isCrosshairEnabled() ? "ON" : "OFF"), hud.isCrosshairEnabled());
            this.drawButton(graphics, this.contentX + 16 + half, crossY, half, 18,
                hud.getCrosshairShapeName(), 0xFFEAF5FC, 0x885C7183);
            this.drawButton(graphics, this.contentX + 12, crossY + 22, half, 18, "OUTLINE", hud.hasCrosshairOutline());
            graphics.fill(this.contentX + 20 + half, crossY + 24, this.contentX + 20 + half + 18, crossY + 38, hud.getCrosshairColor());
            graphics.text(this.font, "COLOR", this.contentX + 44 + half, crossY + 26, 0xFFEAF5FC, false);
            this.drawWideSlider(graphics, this.fullbrightSliderX, crossY + 58, this.fullbrightSliderWidth,
                (hud.getCrosshairSize() - 2) / 14.0F, "SIZE " + hud.getCrosshairSize(), hud.getCrosshairColor());
            this.drawWideSlider(graphics, this.fullbrightSliderX, crossY + 84, this.fullbrightSliderWidth,
                hud.getCrosshairGap() / 10.0F, "GAP " + hud.getCrosshairGap(), 0xFF8FE2E7);
            tile(graphics, this.contentX + 12, crossY + 100, this.contentWidth - 24, 27, 8, 0xA93A87A2);
            graphics.centeredText(this.font, "DRAW CROSSHAIR", this.contentX + this.contentWidth / 2,
                crossY + 109, 0xFFF1FAFC);
            return;
        }

        if (module instanceof FullbrightModule fullbright) {
            graphics.text(this.font, "BRIGHTNESS LEVEL", this.contentX + 14, this.panelY + 99,
                0xFFBDD0DE, true);
            int percent = fullbright.getBrightnessPercent();
            this.drawWideSlider(graphics, this.fullbrightSliderX, this.panelY + 133,
                this.fullbrightSliderWidth, (percent + 100.0F) / 1600.0F,
                String.format(java.util.Locale.ROOT, "%+d%%", percent), 0xFFFFB966);
            graphics.text(this.font, "−100%", this.fullbrightSliderX, this.panelY + 151, 0xFF91A4B6, false);
            graphics.text(this.font, "1500%", this.fullbrightSliderX + this.fullbrightSliderWidth - this.font.width("1500%"),
                this.panelY + 151, 0xFF91A4B6, false);
            graphics.text(this.font, "Changes world lighting only; it does not change your saved gamma option.",
                this.contentX + 14, this.panelY + 174, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof SpawnerEspModule spawnerEsp) {
            int left = this.contentX + 14;
            this.placeColorWheel();
            this.spawnerSliderX = left;
            this.spawnerSliderWidth = Math.max(48, this.wheelX - left - 16);
            graphics.text(this.font, "OUTLINE COLOR", left, this.panelY + 88, 0xFFBDD0DE, true);
            int colorButtonY = this.panelY + 104;
            tile(graphics, left, colorButtonY, this.spawnerSliderWidth, 22, 7, 0x3A344555);
            roundedFill(graphics, left + 8, colorButtonY + 5, 12, 12, 5, spawnerEsp.getOutlineColor());
            graphics.text(this.font, "Drag the color wheel", left + 26, colorButtonY + 7, 0xFFE4ECF3, false);
            graphics.text(this.font, "COLOR WHEEL", this.wheelX, this.wheelY - 14, 0xFF91A7B9, false);
            this.drawColorWheel(graphics);
            graphics.text(this.font, "OUTLINE WIDTH", left, this.panelY + 138, 0xFFAFBFCE, false);
            this.drawFixedSlider(graphics, this.spawnerSliderX, this.panelY + 154, this.spawnerSliderWidth,
                (spawnerEsp.getOutlineWidth() - 1.0F) / 9.0F, 0xFFFF5C68);
            String outline = String.format(java.util.Locale.ROOT, "%.1f px", spawnerEsp.getOutlineWidth());
            graphics.text(this.font, outline, left + this.spawnerSliderWidth - this.font.width(outline),
                this.panelY + 138, 0xFFAABBC9, false);
            graphics.text(this.font, "TRACERS", left, this.panelY + 176, 0xFFAFBFCE, false);
            this.paintTogglePlate(graphics, left, this.panelY + 190, 64, 20, spawnerEsp.areTracersEnabled());
            graphics.centeredText(this.font, spawnerEsp.areTracersEnabled() ? "ON" : "OFF",
                left + 32, this.panelY + 196, this.toggleInk(spawnerEsp.areTracersEnabled()));
            graphics.text(this.font, "TRACER WIDTH", left, this.panelY + 220, 0xFFAFBFCE, false);
            this.drawFixedSlider(graphics, this.spawnerSliderX, this.panelY + 236, this.spawnerSliderWidth,
                (spawnerEsp.getTracerWidth() - 0.5F) / 5.5F, 0xFF75DDEE);
            String tracer = String.format(java.util.Locale.ROOT, "%.1f", spawnerEsp.getTracerWidth());
            graphics.text(this.font, tracer, left + this.spawnerSliderWidth - this.font.width(tracer),
                this.panelY + 220, 0xFFAABBC9, false);
            return;
        }

        if (module instanceof TextStuffModule textStuff) {
            this.drawTextStuffEditor(graphics, textStuff);
            return;
        }

        if (module instanceof MedalWarnModule medal) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            this.drawButton(graphics, left, this.panelY + 92, width, 22, "HIDE FROM MEDAL", medal.hidesVisuals());
            graphics.text(this.font, "You still see the whole client. Medal's recording does not.", left,
                this.panelY + 124, 0xFF9FB1C2, false);
            graphics.text(this.font, "An open click GUI looks, in the clip, like you are", left,
                this.panelY + 138, 0xFF9FB1C2, false);
            graphics.text(this.font, "just standing and looking at the world.", left,
                this.panelY + 152, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof BlockEspModule blocks) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int listWidth = Math.max(120, width / 2 - 8);
            if (this.commandField != null) {
                this.commandField.setVisible(this.blockAdding);
            }
            if (this.blockAdding) {
                this.drawButton(graphics, left, this.panelY + 118, 70, 18, "BACK", false);
                java.util.List<net.minecraft.world.level.block.Block> shown = blocks.matching(this.blockQuery);
                int y = this.panelY + 144;
                if (shown.isEmpty()) {
                    graphics.text(this.font, "No blocks match.", left, y, 0xFF9FB1C2, false);
                }
                int drawn = 0;
                for (net.minecraft.world.level.block.Block block : shown) {
                    if (drawn++ > 80) {
                        break;
                    }
                    boolean on = blocks.isSelected(block);
                    this.paintTogglePlate(graphics, left, y, width, 16, on);
                    graphics.text(this.font, block.getName().getString(), left + 8, y + 4, this.toggleInk(on), false);
                    y += 18;
                }
                return;
            }
            this.drawButton(graphics, left, this.panelY + 92, listWidth, 20, "ADD BLOCK", false);
            java.util.List<net.minecraft.world.level.block.Block> chosen = blocks.selectedBlocks();
            int y = this.panelY + 118;
            if (chosen.isEmpty()) {
                graphics.text(this.font, "Add a block, then right-click its row.", left, y, 0xFF9FB1C2, false);
            }
            for (net.minecraft.world.level.block.Block block : chosen) {
                boolean picked = BlockEspModule.idOf(block).equals(this.blockColorId);
                this.paintTogglePlate(graphics, left, y, listWidth, 18, picked);
                roundedFill(graphics, left + 5, y + 4, 10, 10, 3, blocks.colorOf(block));
                graphics.text(this.font, block.getName().getString(), left + 20, y + 5, this.toggleInk(true), false);
                y += 20;
            }
            if (!this.blockColorId.isEmpty()) {
                net.minecraft.world.level.block.Block block = blockFromId(this.blockColorId);
                if (block != null) {
                    int right = left + listWidth + 12;
                    int rightWidth = Math.max(80, this.contentX + this.contentWidth - 12 - right);
                    graphics.text(this.font, block.getName().getString(), right, this.panelY + 92, 0xFFBDD0DE, true);
                    graphics.text(this.font, blocks.countInRange(block) + " in range", right, this.panelY + 108, 0xFF9FB1C2, false);
                    graphics.text(this.font, "THICKNESS", right, this.panelY + 128, 0xFFBDD0DE, true);
                    this.drawFixedSlider(graphics, right, this.panelY + 148, rightWidth,
                        (blocks.thicknessOf(block) - 0.5F) / 5.5F, 0xFF8FE2E7);
                    this.spawnerSliderX = right;
                    this.spawnerSliderWidth = rightWidth;
                    this.wheelSize = Math.max(48, Math.min(96, rightWidth));
                    this.wheelX = right;
                    this.wheelY = this.panelY + 176;
                    graphics.text(this.font, "COLOR", right, this.wheelY - 12, 0xFF91A7B9, false);
                    this.drawColorWheel(graphics);
                }
            }
            return;
        }

        if (module instanceof AnchorAuraModule anchor) {
            int left = this.contentX + 12;
            graphics.text(this.font, "DELAY", left, this.panelY + 96, 0xFFBDD0DE, true);
            this.drawWideSlider(graphics, this.fullbrightSliderX, this.panelY + 124, this.fullbrightSliderWidth,
                anchor.getDelay() / 8.0F, anchor.getDelay() + " ticks", 0xFFFFB966);
            graphics.text(this.font, "Zero is the fastest. Each step waits this many ticks.", left,
                this.panelY + 150, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof StepModule step) {
            int left = this.contentX + 12;
            graphics.text(this.font, "HEIGHT", left, this.panelY + 96, 0xFFBDD0DE, true);
            this.drawWideSlider(graphics, this.fullbrightSliderX, this.panelY + 124, this.fullbrightSliderWidth,
                (step.getHeight() - 1.0F) / 2.0F, String.format(java.util.Locale.ROOT, "%.1f blocks", step.getHeight()),
                0xFF8FE2E7);
            graphics.text(this.font, "Walk up a ledge of this height without jumping.", left,
                this.panelY + 150, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof ItemEspModule items) {
            int left = this.contentX + 12;
            graphics.text(this.font, "DROPPED ITEMS", left, this.panelY + 96, 0xFFBDD0DE, true);
            for (int index = 0; index < KillAuraModule.MARKER_COLORS.length; index++) {
                int chip = left + index * 22;
                roundedFill(graphics, chip, this.panelY + 118, 16, 16, 4, KillAuraModule.MARKER_COLORS[index]);
                if ((items.getColor() & 0x00FFFFFF) == (KillAuraModule.MARKER_COLORS[index] & 0x00FFFFFF)) {
                    graphics.outline(chip - 1, this.panelY + 117, 18, 18, 0xFFFFFFFF);
                }
            }
            graphics.text(this.font, "Items on the ground get an outline in the chosen color.", left,
                this.panelY + 146, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof AutoToolModule tool) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int half = (width - 4) / 2;
            this.drawButton(graphics, left, this.panelY + 92, half, 22, "LEGIT", tool.isLegit());
            this.drawButton(graphics, left + half + 4, this.panelY + 92, width - half - 4, 22, "SCROLL", tool.scrolls());
            graphics.text(this.font, "DELAY", left, this.panelY + 128, 0xFFBDD0DE, true);
            this.drawWideSlider(graphics, this.fullbrightSliderX, this.panelY + 152, this.fullbrightSliderWidth,
                tool.getDelay() / 20.0F, tool.getDelay() + " ticks", 0xFFFFB966);
            graphics.text(this.font, "Legit waits between swaps. Scroll steps one hotbar slot at a time.", left,
                this.panelY + 176, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof InventoryMoveModule move) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            this.drawButton(graphics, left, this.panelY + 92, width, 22, "LOOK ONLY", move.isLookOnly());
            graphics.text(this.font, "Look only keeps the cursor on the slots, so you can", left, this.panelY + 126, 0xFF9FB1C2, false);
            graphics.text(this.font, "click the inventory while WASD still moves you.", left, this.panelY + 140, 0xFF9FB1C2, false);
            graphics.text(this.font, "Turn it off and the cursor also turns your head.", left, this.panelY + 154, 0xFF9FB1C2, false);
            return;
        }

        if (module instanceof InventoryAlertsModule alerts) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            this.drawButton(graphics, left, this.panelY + 96, width, 21,
                alerts.alertsWhenFull() ? "FULL INVENTORY ALERT: ON" : "FULL INVENTORY ALERT: OFF",
                alerts.alertsWhenFull());
            this.drawButton(graphics, left, this.panelY + 122, width, 21,
                alerts.alertsWhenLow() ? "LOW ITEM ALERT: ON" : "LOW ITEM ALERT: OFF",
                alerts.alertsWhenLow());
            graphics.text(this.font, "WARN AT OR BELOW " + alerts.getLowThreshold() + " ITEMS",
                left, this.panelY + 155, 0xFFBDD0DE, true);
            this.fullbrightSliderX = left;
            this.fullbrightSliderWidth = width;
            this.drawWideSlider(graphics, left, this.panelY + 179, width,
                (alerts.getLowThreshold() - 1) / 63.0F, Integer.toString(alerts.getLowThreshold()), 0xFF8FE2E7);
            graphics.text(this.font, "Low alerts trigger as item totals cross the limit.", left,
                this.panelY + 202, 0xFF9FB1C2, false);
            return;
        }

        if (!(module instanceof StorageEspModule storageEsp)) {
            String note = module.panelNote();
            graphics.text(this.font, note == null ? "No visual settings for this module." : note,
                this.contentX + 12, this.panelY + 94, 0xFF9FB1C2, false);
            return;
        }

        graphics.text(this.font, "OUTLINE COLOR", this.contentX + 12, this.panelY + 72, 0xFFBDD0DE, true);
        int chipStart = this.contentX + 12;
        for (int index = 0; index < storageEsp.getStorageTypeCount(); index++) {
            int chipX = chipStart + index * (this.typeWidth + 3);
            boolean selected = index == this.selectedStorageType;
            tile(graphics, chipX, this.typeTop, this.typeWidth, this.typeHeight, 6,
                selected ? 0x67456D7F : 0x382A3948);
            roundedFill(graphics, chipX + 5, this.typeTop + 7, 7, 7, 3, storageEsp.getColor(index));
            String label = switch (index) {
                case 0 -> "CHST";
                case 1 -> "SHUL";
                case 2 -> "BRRL";
                default -> "HOPR";
            };
            graphics.text(this.font, label, chipX + 15, this.typeTop + 7,
                selected ? 0xFFEAF5FC : 0xFFB0C0CE, false);
            if (mouseX >= chipX && mouseX < chipX + this.typeWidth
                && mouseY >= this.typeTop && mouseY < this.typeTop + this.typeHeight) {
                graphics.setTooltipForNextFrame(Component.literal(storageEsp.getStorageTypeName(index)), mouseX, mouseY);
            }
        }

        graphics.text(this.font, "COLOR WHEEL", this.contentX + 12, this.panelY + 103, 0xFF91A7B9, false);
        this.drawColorWheel(graphics);
        this.drawSlider(graphics, "BRIGHTNESS", this.brightness, this.wheelY + this.wheelSize / 2 - 17,
            0xFFDAE9F4);
        float widthFraction = (storageEsp.getOutlineWidth() - 0.5F) / 5.5F;
        this.drawSlider(graphics, "THICKNESS", widthFraction, this.wheelY + this.wheelSize / 2 + 17,
            0xFF75DDEE);

        String hex = String.format(java.util.Locale.ROOT, "#%06X", storageEsp.getColor(this.selectedStorageType) & 0xFFFFFF);
        graphics.text(this.font, hex + "   ·   " + String.format(java.util.Locale.ROOT, "%.1f px", storageEsp.getOutlineWidth()),
            this.contentX + 12, this.panelY + this.panelHeight - 22, 0xFFA8BECE, false);

        int footerY = this.panelY + this.panelHeight - 22;
        graphics.horizontalLine(this.contentX + 10, this.contentX + this.contentWidth - 10,
            footerY - 9, 0x248AC1D9);
        } finally {
            this.controlScrollY = 0;
            this.controlClipTop = Integer.MIN_VALUE;
            this.controlClipBottom = Integer.MAX_VALUE;
            graphics.pose().popMatrix();
            graphics.disableScissor();
        }
    }

    /** Layout rows: mode, color pair, wheel, brightness, paired sliders, toggles, bottom, wheel size. */
    private int[] blockOverlayLayout() {
        int y = this.panelY + 123;
        int style = y;
        y += 27;
        int chips = y;
        y += 29;
        int wheel = y;
        int wheelSize = Math.max(96, Math.min(112, this.panelHeight - 230));
        int bright = wheel + wheelSize + 28;
        int sliders = bright + 34;
        int toggles = sliders + 4 * 44;
        int bottom = toggles + 4 * 24 + 16;
        return new int[] {style, style, chips, wheel, bright, sliders, toggles, bottom, wheelSize};
    }

    private void drawBlockOverlayEditor(GuiGraphicsExtractor graphics, BlockOverlayModule overlay) {
        int[] rows = this.blockOverlayLayout();
        int left = this.contentX + 12;
        int width = this.contentWidth - 24;
        int half = Math.max(40, (width - 6) / 2);
        if (!this.draggingWheel && this.draggingSlider != 45) {
            this.readSelectedColor();
        }
        String[] presetNames = {"MINIMAL", "GLASS", "NEON"};
        int presetWidth = Math.max(1, (width - 8) / 3);
        for (int i = 0; i < presetNames.length; i++) {
            this.drawButton(graphics, left + i * (presetWidth + 4), this.panelY + 85, presetWidth, 20, presetNames[i], false);
        }
        graphics.text(this.font, "OVERLAY STYLE", left, rows[0] - 11, 0xFF9CAFC0, true);
        this.drawButton(graphics, left, rows[0], half, 20, overlay.styleName().toUpperCase(java.util.Locale.ROOT), false);
        this.drawButton(graphics, left + half + 6, rows[0], half, 20,
            overlay.colorModeName().toUpperCase(java.util.Locale.ROOT), false);
        int chip = Math.max(40, (width - 6) / 2);
        graphics.text(this.font, "COLOR PAIR", left, rows[2] - 11, 0xFF9CAFC0, true);
        this.drawButton(graphics, left, rows[2], chip, 20,
            this.blockOverlaySecondaryColor ? "MAIN COLOR" : "MAIN COLOR ✓", !this.blockOverlaySecondaryColor);
        this.drawButton(graphics, left + chip + 6, rows[2], chip, 20,
            this.blockOverlaySecondaryColor ? "ACCENT ✓" : "ACCENT", this.blockOverlaySecondaryColor);
        this.wheelSize = rows[8];
        this.wheelX = left;
        this.wheelY = rows[3];
        this.fullbrightSliderX = left;
        this.fullbrightSliderWidth = width;
        this.drawColorWheel(graphics);
        int active = this.blockOverlaySecondaryColor ? overlay.secondaryColor() : overlay.primaryColor();
        graphics.text(this.font, "HUE & SATURATION", left, rows[3] - 11, 0xFF9CAFC0, true);
        this.drawWideSlider(graphics, left, rows[4], width, this.brightness,
            String.format(java.util.Locale.ROOT, "BRIGHTNESS %.0f%%", this.brightness * 100.0F), active);
        String[] labels = {
            "FILL " + overlay.fillOpacity() + "%",
            String.format(java.util.Locale.ROOT, "WIDTH %.1f", overlay.width()),
            "LINE " + overlay.outlineOpacity() + "%",
            "GLOW " + overlay.glowStrength() + "%",
            "SMOOTH " + overlay.smoothSpeed(),
            String.format(java.util.Locale.ROOT, "FLOW %.2f", overlay.flowSpeed()),
            String.format(java.util.Locale.ROOT, "FADE IN %.2f", overlay.fadeIn()),
            String.format(java.util.Locale.ROOT, "FADE OUT %.2f", overlay.fadeOut())
        };
        float[] values = {
            (overlay.fillOpacity() - 2) / 58.0F,
            (overlay.width() - 1.0F) / 4.0F,
            (overlay.outlineOpacity() - 10) / 90.0F,
            (overlay.glowStrength() - 10) / 90.0F,
            (overlay.smoothSpeed() - 4) / 36.0F,
            (overlay.flowSpeed() - 0.1F) / 1.4F,
            (overlay.fadeIn() - 0.05F) / 0.45F,
            (overlay.fadeOut() - 0.05F) / 0.55F
        };
        int sliderGap = 10;
        int sliderWidth = Math.max(48, (width - sliderGap) / 2);
        for (int i = 0; i < labels.length; i++) {
            int column = i % 2;
            int row = i / 2;
            int sliderX = left + column * (sliderWidth + sliderGap);
            this.drawWideSlider(graphics, sliderX, rows[5] + row * 44, sliderWidth, values[i], labels[i], active);
        }
        graphics.text(this.font, "BEHAVIOR", left, rows[6] - 11, 0xFF9CAFC0, true);
        String[] toggles = {
            "FLOW " + onOff(overlay.flow()), "GLOW " + onOff(overlay.glow()),
            "SMOOTH " + onOff(overlay.smooth()), "ANIMATE " + onOff(overlay.animated()),
            "PULSE " + onOff(overlay.pulse()), "MINING " + onOff(overlay.miningProgress()),
            "FACE " + onOff(overlay.faceOnly()), "SEE THROUGH " + onOff(overlay.seeThrough())
        };
        boolean[] on = {
            overlay.flow(), overlay.glow(), overlay.smooth(), overlay.animated(),
            overlay.pulse(), overlay.miningProgress(), overlay.faceOnly(), overlay.seeThrough()
        };
        for (int i = 0; i < toggles.length; i++) {
            int column = i % 2;
            int row = i / 2;
            this.drawButton(graphics, left + column * (half + 6), rows[6] + row * 24, half, 20, toggles[i], on[i]);
        }
    }

    private boolean clickBlockOverlay(MouseButtonEvent event, BlockOverlayModule overlay) {
        int[] rows = this.blockOverlayLayout();
        int left = this.contentX + 12;
        int width = this.contentWidth - 24;
        int half = Math.max(40, (width - 6) / 2);
        int presetWidth = Math.max(1, (width - 8) / 3);
        for (int i = 0; i < 3; i++) {
            if (inside(event.x(), event.y(), left + i * (presetWidth + 4), this.panelY + 85, presetWidth, 20)) {
                overlay.applyPreset(i);
                this.readSelectedColor();
                return true;
            }
        }
        if (inside(event.x(), event.y(), left, rows[0], half, 20)) {
            overlay.cycleStyle();
            this.uiCue = 3;
            return true;
        }
        if (inside(event.x(), event.y(), left + half + 6, rows[0], half, 20)) {
            overlay.cycleColorMode();
            this.uiCue = 3;
            return true;
        }
        int chip = Math.max(40, (width - 6) / 2);
        if (inside(event.x(), event.y(), left, rows[2], chip, 20)) {
            this.blockOverlaySecondaryColor = false;
            this.readSelectedColor();
            return true;
        }
        if (inside(event.x(), event.y(), left + chip + 6, rows[2], chip, 20)) {
            this.blockOverlaySecondaryColor = true;
            this.readSelectedColor();
            return true;
        }
        if (this.inColorWheel(event.x(), event.y())) {
            this.draggingWheel = true;
            this.updateWheel(event.x(), event.y(), null);
            return true;
        }
        if (inside(event.x(), event.y(), left - 5, rows[4] - 8, width + 10, 18)) {
            this.draggingSlider = 45;
            this.fullbrightSliderX = left;
            this.fullbrightSliderWidth = width;
            this.updateDraggingSlider(event.x());
            return true;
        }
        int sliderGap = 10;
        int sliderWidth = Math.max(48, (width - sliderGap) / 2);
        for (int i = 0; i < 8; i++) {
            int column = i % 2;
            int row = i / 2;
            int sliderX = left + column * (sliderWidth + sliderGap);
            int center = rows[5] + row * 44;
            if (inside(event.x(), event.y(), sliderX - 5, center - 8, sliderWidth + 10, 18)) {
                this.draggingSlider = 46 + i;
                this.fullbrightSliderX = sliderX;
                this.fullbrightSliderWidth = sliderWidth;
                this.updateDraggingSlider(event.x());
                return true;
            }
        }
        for (int i = 0; i < 8; i++) {
            int column = i % 2;
            int row = i / 2;
            if (!inside(event.x(), event.y(), left + column * (half + 6), rows[6] + row * 24, half, 20)) {
                continue;
            }
            switch (i) {
                case 0 -> overlay.toggleFlow();
                case 1 -> overlay.toggleGlow();
                case 2 -> overlay.toggleSmooth();
                case 3 -> overlay.toggleAnimated();
                case 4 -> overlay.togglePulse();
                case 5 -> overlay.toggleMiningProgress();
                case 6 -> overlay.toggleFaceOnly();
                default -> overlay.toggleSeeThrough();
            }
            this.uiCue = 3;
            return true;
        }
        return false;
    }

    private int maxSettingsScroll(Module module) {
        if (module instanceof VisualOptions visuals) {
            var options = visuals.visualOptions();
            return Math.max(0, this.visualRowY(options, options.size()) + 32 - this.settingsBottom(module));
        }
        int bodyBottom = this.panelY + 280;
        if (module instanceof HudModule) {
            bodyBottom = this.hudCrossY() + 136;
        }
        if (module instanceof KillAuraModule || module instanceof StorageEspModule
            || module instanceof SpawnerEspModule || module instanceof EntityEspModule
            || module instanceof CosmeticsModule
            || module instanceof AutoTotemModule || module instanceof ScaffoldModule) {
            bodyBottom = this.panelY + 520;
        }
        if (module instanceof CosmeticsModule) bodyBottom = this.panelY + 644;
        if (module instanceof AimAssistModule) {
            bodyBottom = this.panelY + 520;
        }
        if (module instanceof TriggerBotV2Module) {
            bodyBottom = this.panelY + 250;
        }
        if (module instanceof WTapRecodeModule) {
            bodyBottom = this.panelY + 205;
        }
        if (module instanceof JumpResetModule) {
            bodyBottom = this.panelY + 150;
        }
        if (module instanceof AutoTrapModule) {
            bodyBottom = this.panelY + 210;
        }
        if (module instanceof AimAssistV2Module) {
            bodyBottom = this.panelY + 310;
        }
        if (module instanceof AutoInventoryTotemModule) {
            bodyBottom = this.panelY + 220;
        }
        if (module instanceof BlockOverlayModule) {
            bodyBottom = this.blockOverlayLayout()[7];
        }
        if (module instanceof BlockEspModule blocks) {
            if (this.blockAdding) {
                bodyBottom = this.panelY + 160 + Math.min(80, blocks.matching(this.blockQuery).size()) * 18;
            } else if (!this.blockColorId.isEmpty()) {
                bodyBottom = this.panelY + 420;
            } else {
                bodyBottom = this.panelY + 160 + blocks.selectedBlocks().size() * 20;
            }
        }
        return Math.max(0, bodyBottom - this.settingsBottom(module));
    }

    private int settingsBottom(Module module) {
        return module instanceof HudModule || module instanceof VisualOptions ? Math.max(this.panelY + 84, this.gridBottom())
            : this.panelY + this.panelHeight - 8;
    }

    private int visualRowY(List<VisualOptions.Option> options, int index) {
        int y = this.panelY + 141;
        for (int i = 0; i < index; i++) y += options.get(i).isColor() ? 98 : 29;
        return y;
    }

    private void drawVisualOptions(GuiGraphicsExtractor graphics, Module module, VisualOptions visuals) {
        int left = this.contentX + 12;
        int width = Math.max(1, this.contentWidth - 24);
        int half = (width - 4) / 2;
        String action = module instanceof DonutModules.Action shortcut ? shortcut.button()
            : module == ModuleManager.AH_LOOKUP ? "SEARCH NOW" : module == ModuleManager.COORD_SNAPPER ? "COPY NOW"
            : module.isEnabled() ? "ENABLED" : "DISABLED";
        this.drawButton(graphics, left, this.panelY + 87, half, 22, action, module.isEnabled());
        this.drawButton(graphics, left + half + 4, this.panelY + 87, half, 22,
            this.waitingForKey ? "PRESS A KEY" : "BIND: " + module.getKeyName(), this.waitingForKey);
        String note = module.panelNote();
        if (module == ModuleManager.VIEWMODEL_FOV) {
            drawButton(graphics,left,panelY+114,width,21,"EDIT IN 3D",false);
        } else if (module == ClientStudio.FX) {
            MotionHud.preview(graphics, left, this.panelY + 124, width);
        } else if (note != null) {
            this.drawFittedLabel(graphics, note, left + width / 2.0F, this.panelY + 125, width, StudioUi.MUTED, false);
        }
        var options = visuals.visualOptions();
        for (int i = 0; i < options.size(); i++) {
            var option = options.get(i);
            int y = this.visualRowY(options, i);
            if (option.isColor()) {
                this.drawVisualColor(graphics, left, y, width, option);
            } else if (option.isSlider()) {
                this.drawWideSlider(graphics, left + 4, y + 15, Math.max(1, width - 8),
                    option.fraction(), option.caption(), StudioUi.ACCENT);
            } else {
                this.drawButton(graphics, left, y, width, 22, "‹   " + option.caption() + "   ›", false);
            }
        }
        if (!options.isEmpty()) this.drawButton(graphics, left, this.visualRowY(options, options.size()), width, 22, "RESET DEFAULTS", false);
    }

    private boolean clickVisualOptions(MouseButtonEvent event, Module module, VisualOptions visuals) {
        if (module==ModuleManager.VIEWMODEL_FOV && inside(event.x(),event.y(),contentX+12,panelY+114,contentWidth-24,21)) {
            minecraft.gui.setScreen(new PoseEditor(this));
            return true;
        }
        int left = this.contentX + 12;
        int width = Math.max(1, this.contentWidth - 24);
        int half = (width - 4) / 2;
        if (inside(event.x(), event.y(), left, this.panelY + 87, half, 22)) {
            this.toggleModule(module);
            return true;
        }
        if (inside(event.x(), event.y(), left + half + 4, this.panelY + 87, half, 22)) {
            this.bindingModule = module;
            this.waitingForKey = true;
            return true;
        }
        var options = visuals.visualOptions();
        for (int i = 0; i < options.size(); i++) {
            var option = options.get(i);
            int y = this.visualRowY(options, i);
            if (option.isColor()) {
                if (this.clickVisualColor(event, option, left, y, width)) return true;
                continue;
            }
            if (inside(event.x(), event.y(), left, y, width, 24)) {
                if (option.isSlider()) {
                    this.visualDrag = option;
                    this.dragVisualOption(event.x(), event.y());
                } else {
                    option.step(event.x() < left + width / 2.0 ? -1 : 1);
                }
                return true;
            }
        }
        if (inside(event.x(), event.y(), left, this.visualRowY(options, options.size()), width, 22)) {
            visuals.allVisualOptions().forEach(VisualOptions.Option::reset);
            return true;
        }
        return false;
    }

    private void drawVisualColor(GuiGraphicsExtractor graphics, int left, int y, int width, VisualOptions.Option option) {
        float[] hsb = colorHsb(option);
        int rgb = 0xFF000000 | option.rgb();
        graphics.text(this.font, option.caption(), left, y + 2, hudTextColor(), false);
        drawHueDisk(graphics, left, y + 17, VISUAL_WHEEL_SIZE, hsb[0], hsb[1], 1, rgb);
        int right = left + VISUAL_WHEEL_SIZE + 12;
        int swatchWidth = Math.max(4, Math.min(20, (width - VISUAL_WHEEL_SIZE - 12) / COLOR_SWATCHES));
        int stripWidth = swatchWidth * COLOR_SWATCHES;
        StudioUi.round(graphics, right, y + 20, stripWidth, 22, 4, rgb);
        graphics.text(this.font, "Tone", right, y + 48, hudTextColor(), false);
        for (int i = 0; i < COLOR_SWATCHES; i++) {
            int x = right + i * swatchWidth;
            float value = 1.0F - i / (float) (COLOR_SWATCHES - 1);
            graphics.fill(x, y + 61, x + swatchWidth - 1, y + 76, Color.HSBtoRGB(hsb[0], hsb[1], value));
            if (Math.round((1 - hsb[2]) * (COLOR_SWATCHES - 1)) == i) {
                graphics.outline(x, y + 61, swatchWidth - 1, 15, 0xFFEAF6FF);
            }
        }
    }

    private boolean clickVisualColor(MouseButtonEvent event, VisualOptions.Option option, int left, int y, int width) {
        int top = y + 17;
        double dx = event.x() - left - VISUAL_WHEEL_SIZE / 2.0;
        double dy = event.y() - top - VISUAL_WHEEL_SIZE / 2.0;
        if (dx * dx + dy * dy <= VISUAL_WHEEL_SIZE * VISUAL_WHEEL_SIZE / 4.0) {
            this.visualDrag = option;
            this.visualWheelY = top;
            this.dragVisualOption(event.x(), event.y());
            return true;
        }
        int right = left + VISUAL_WHEEL_SIZE + 12;
        int swatchWidth = Math.max(4, Math.min(20, (width - VISUAL_WHEEL_SIZE - 12) / COLOR_SWATCHES));
        if (!inside(event.x(), event.y(), right, y + 61, swatchWidth * COLOR_SWATCHES, 15)) return false;
        int swatch = (int) (event.x() - right) / swatchWidth;
        float[] hsb = colorHsb(option);
        option.setRgb(Color.HSBtoRGB(hsb[0], hsb[1], 1.0F - swatch / (float) (COLOR_SWATCHES - 1)));
        option.save();
        return true;
    }

    private static float[] colorHsb(VisualOptions.Option option) {
        int rgb = option.rgb();
        return Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
    }

    private void dragVisualOption(double x, double y) {
        if (this.visualDrag.isColor()) {
            float radius = VISUAL_WHEEL_SIZE / 2.0F;
            double dx = x - this.contentX - 12 - radius;
            double dy = y - this.visualWheelY - radius;
            float hue = (float) ((Math.atan2(dy, dx) / (Math.PI * 2) + 1) % 1);
            float value = colorHsb(this.visualDrag)[2];
            this.visualDrag.setRgb(Color.HSBtoRGB(hue, Math.min(1, (float) Math.hypot(dx, dy) / radius),
                value == 0 ? 1 : value));
            return;
        }
        this.visualDrag.setFraction(GuiMotion.clamp01((float) ((x - this.contentX - 16) / Math.max(1, this.contentWidth - 32))));
    }

    private boolean finishVisualDrag() {
        if (this.visualDrag == null) return false;
        this.visualDrag.save();
        this.visualDrag = null;
        return true;
    }

    private int hudTileWidth() {
        return Math.max(1, (this.contentWidth - 36) / 3);
    }

    private int hudTileX(int slot) {
        return this.contentX + 12 + slot % 3 * (this.hudTileWidth() + 6);
    }

    private int hudTileY(int slot) {
        return this.panelY + 116 + slot / 3 * 25;
    }

    private int hudExtrasY() {
        return this.hudTileY(((HUD_TOGGLE_COUNT + 2) / 3) * 3) + 18;
    }

    private int hudWidgetOptionsWidth(int width) {
        return Math.max(12, Math.min(20, width / 4));
    }

    private int hudCrossY() {
        return this.hudExtrasY() + ((ModuleManager.HUD_COMPONENTS.size() + 1) / 2) * 24 + 8;
    }

    private void drawTextStuffEditor(GuiGraphicsExtractor graphics, TextStuffModule text) {
        int left = this.contentX + 12;
        int width = this.contentWidth - 24;
        for (int index = 0; index < text.getLineCount(); index++) {
            int x = left + index * 25;
            this.drawButton(graphics, x, this.panelY + 90, 22, 18, Integer.toString(index + 1),
                index == text.getSelected());
        }
        int addX = left + text.getLineCount() * 25;
        this.drawButton(graphics, addX, this.panelY + 90, 36, 18, "ADD", 0xFFEAF5FC, 0x885C7183);
        this.drawButton(graphics, addX + 40, this.panelY + 90, 36, 18, "DEL", 0xFFEAF5FC, 0x885C7183);

        graphics.text(this.font, "EMOJIS", left, this.panelY + 140, 0xFF91A7B9, false);
        for (int index = 0; index < TextStuffModule.EMOJIS.length; index++) {
            int x = left + index * 22;
            this.drawButton(graphics, x, this.panelY + 152, 20, 18, TextStuffModule.EMOJIS[index], false);
        }

        graphics.text(this.font, "COLOR", left, this.panelY + 176, 0xFF91A7B9, false);
        for (int index = 0; index < TextStuffModule.PALETTE.length; index++) {
            int x = left + index * 18;
            int y = this.panelY + 188;
            graphics.fill(x, y, x + 14, y + 14, TextStuffModule.PALETTE[index]);
            if (TextStuffModule.PALETTE[index] == text.getColor()) {
                graphics.outline(x - 1, y - 1, 16, 16, 0xFFFFFFFF);
            }
        }

        int half = (width - 8) / 3;
        this.drawButton(graphics, left, this.panelY + 210, half, 20, "SHADOW", text.hasShadow());
        this.drawButton(graphics, left + half + 4, this.panelY + 210, half, 20, "PLATE", text.hasPlate());
        this.drawButton(graphics, left + (half + 4) * 2, this.panelY + 210, width - (half + 4) * 2, 20,
            "MOVE", 0xFFEAF5FC, 0x885C7183);
        graphics.text(this.font, "Type :heart: or click a symbol. Colors: swatches, &c &e &a &l, or &#FF55AA.",
            left, this.panelY + 236, 0xFF9FB1C2, false);
        text.drawPreview(graphics, this.font, left, this.panelY + 252);
    }

    private boolean handleTextStuffClick(MouseButtonEvent event, TextStuffModule text) {
        int left = this.contentX + 12;
        int width = this.contentWidth - 24;
        for (int index = 0; index < text.getLineCount(); index++) {
            if (inside(event.x(), event.y(), left + index * 25, this.panelY + 90, 22, 18)) {
                text.select(index);
                this.syncTextField(text);
                return true;
            }
        }
        int addX = left + text.getLineCount() * 25;
        if (inside(event.x(), event.y(), addX, this.panelY + 90, 36, 18)) {
            text.addLine();
            this.syncTextField(text);
            return true;
        }
        if (inside(event.x(), event.y(), addX + 40, this.panelY + 90, 36, 18)) {
            text.removeLine();
            this.syncTextField(text);
            return true;
        }
        for (int index = 0; index < TextStuffModule.EMOJIS.length; index++) {
            if (inside(event.x(), event.y(), left + index * 22, this.panelY + 152, 20, 18)) {
                String next = text.getText() + TextStuffModule.EMOJIS[index];
                text.setText(next);
                this.syncTextField(text);
                return true;
            }
        }
        for (int index = 0; index < TextStuffModule.PALETTE.length; index++) {
            if (inside(event.x(), event.y(), left + index * 18, this.panelY + 188, 14, 14)) {
                text.setColor(TextStuffModule.PALETTE[index]);
                return true;
            }
        }
        int half = (width - 8) / 3;
        if (inside(event.x(), event.y(), left, this.panelY + 210, half, 20)) {
            text.toggleShadow();
            return true;
        }
        if (inside(event.x(), event.y(), left + half + 4, this.panelY + 210, half, 20)) {
            text.togglePlate();
            return true;
        }
        if (inside(event.x(), event.y(), left + (half + 4) * 2, this.panelY + 210, width - (half + 4) * 2, 20)) {
            this.minecraft.gui.setScreen(new HudEditorScreen(ModuleManager.HUD, this));
            return true;
        }
        return false;
    }

    private void syncTextField(TextStuffModule text) {
        if (this.commandField != null) {
            this.commandField.setValue(text.getText());
        }
    }

    private void placeEditBox(int y, int height, int maxLength, String hint, String value,
                              java.util.function.Consumer<String> responder) {
        this.editHomeX = this.contentX + 14;
        this.editHomeY = y;
        this.commandField = this.addRenderableWidget(new EditBox(this.font, this.editHomeX, this.editHomeY,
            Math.max(40, this.contentWidth - 28), height, Component.literal(hint)));
        this.commandField.setMaxLength(maxLength);
        this.commandField.setHint(Component.literal(hint));
        this.commandField.setValue(value);
        this.commandField.setResponder(responder);
        this.snapEditBox();
    }

    /** Keeps the text box on the same row as the settings behind it while that page scrolls. */
    private void snapEditBox() {
        if (this.commandField == null) {
            return;
        }
        if (!this.viewingSettings || (this.getSelectedModule() instanceof BlockEspModule && !this.blockAdding)) {
            this.commandField.setVisible(false);
            return;
        }
        int y = this.editHomeY - this.scrollOffset();
        this.commandField.setX(this.editHomeX);
        this.commandField.setY(y);
        int top = this.panelY + 84;
        int bottom = this.panelY + this.panelHeight - 8;
        this.commandField.setVisible(y >= top && y + this.commandField.getHeight() <= bottom);
    }

    private void drawKillAuraEditor(GuiGraphicsExtractor graphics, KillAuraModule aura) {
        int left = this.contentX + 12;
        int width = this.contentWidth - 24;
        int colWidth = Math.max(24, (width - 12) / 4);
        for (int option = 0; option < KillAuraModule.OPTION_LABELS.length; option++) {
            int column = option % 4;
            int row = option / 4;
            this.drawButton(graphics, left + column * (colWidth + 4), this.panelY + 86 + row * 22,
                colWidth, 20, KillAuraModule.OPTION_LABELS[option], aura.isOptionOn(option));
        }
        int cycleY = this.panelY + 154;
        int half = (width - 4) / 2;
        this.drawButton(graphics, left, cycleY, half, 20, "AIM · " + aura.getTargetingName(),
            0xFFEAF5FC, 0x885C7183);
        this.drawButton(graphics, left + half + 4, cycleY, width - half - 4, 20,
            "THROW · " + aura.getThrowablesName(), 0xFFEAF5FC, 0x885C7183);

        int sliderWidth = this.killAuraSliderWidth();
        int fovX = this.killAuraSliderX(false);
        int missX = this.killAuraSliderX(true);
        String fovLabel = Math.round(aura.getFov()) + "°";
        String missLabel = aura.getMissChance() + "%";
        graphics.text(this.font, "FOV", fovX, this.panelY + 178, 0xFFAFBFCE, false);
        graphics.text(this.font, fovLabel, fovX + sliderWidth - this.font.width(fovLabel), this.panelY + 178,
            0xFFFFD69C, false);
        graphics.text(this.font, "MISS", missX, this.panelY + 178, 0xFFAFBFCE, false);
        graphics.text(this.font, missLabel, missX + sliderWidth - this.font.width(missLabel), this.panelY + 178,
            0xFFFFD69C, false);
        this.drawFixedSlider(graphics, fovX, this.panelY + 194, sliderWidth, (aura.getFov() - 10.0F) / 350.0F,
            0xFF8FE2E7);
        this.drawFixedSlider(graphics, missX, this.panelY + 194, sliderWidth, (aura.getMissChance() - 1) / 19.0F,
            0xFFFF6B7A);

        LivingEntity target = aura.getCurrentTarget();
        String status;
        int statusColor;

        if (!aura.isEnabled()) {
            status = "Disabled";
            statusColor = 0xFF9FB1C2;
        } else if (target != null) {
            status = String.format(java.util.Locale.ROOT, "Target: %s · %.1f HP",
                    target.getName().getString(), target.getHealth());
            statusColor = 0xFF86E2CC;
        } else {
            status = "Searching for targets...";
            statusColor = 0xFFBDD0DE;
        }
        graphics.text(this.font, status, left + 2, this.panelY + 210, statusColor, false);
        graphics.text(this.font, "MARKER", left, this.panelY + 228, 0xFFAFBFCE, false);
        for (int index = 0; index < KillAuraModule.MARKER_COLORS.length; index++) {
            int chip = left + index * 22;
            roundedFill(graphics, chip, this.panelY + 244, 16, 16, 4, KillAuraModule.MARKER_COLORS[index]);
            if ((aura.getMarkerColor() & 0x00FFFFFF) == (KillAuraModule.MARKER_COLORS[index] & 0x00FFFFFF)) {
                graphics.outline(chip - 1, this.panelY + 243, 18, 18, 0xFFFFFFFF);
            }
        }
    }

    private int aimSliderHalf() {
        return Math.max(24, (this.fullbrightSliderWidth - 18) / 2);
    }

    private int aimSliderX(boolean right) {
        return this.fullbrightSliderX + (right ? this.aimSliderHalf() + 18 : 0);
    }

    private int aimSliderWidth(boolean full) {
        return full ? this.fullbrightSliderWidth : this.aimSliderHalf();
    }

    private boolean aimSliderHit(double mouseX, double mouseY, int centerY, boolean right, boolean full) {
        return inside(mouseX, mouseY, this.aimSliderX(right && !full) - 5, centerY - 16,
            this.aimSliderWidth(full) + 10, 28);
    }

    private int killAuraSliderWidth() {
        return Math.max(24, (this.contentWidth - 24 - 14) / 2);
    }

    private int killAuraSliderX(boolean right) {
        return this.contentX + 12 + (right ? this.killAuraSliderWidth() + 14 : 0);
    }

    private void drawVisualsEditor(GuiGraphicsExtractor graphics) {
        int right = this.contentX + this.contentWidth - 12;
        graphics.text(this.font, "ZOOMIFY", this.contentX + 14, this.panelY + 90, 0xFFBDD0DE, true);
        this.drawButton(graphics, right - 57, this.panelY + 85, 45, 20,
            ModuleManager.ZOOM.isEnabled() ? "ON" : "OFF", ModuleManager.ZOOM.isEnabled());
        this.drawButton(graphics, right - 126, this.panelY + 85, 62, 20,
            this.waitingForKey ? "ESC UNBIND" : "BIND " + ModuleManager.ZOOM.getKeyName(),
            0xFFEAF5FC, this.waitingForKey ? 0xAA9B6C3D : 0x885C7183);
        graphics.text(this.font, "Scroll while zoomed. The hotbar stays put.", this.contentX + 14,
            this.panelY + 115, 0xFF9FB1C2, false);

        graphics.horizontalLine(this.contentX + 12, right, this.panelY + 157, 0x3288D3E8);
        graphics.text(this.font, "APPLE SKIN", this.contentX + 14, this.panelY + 164,
            0xFFBDD0DE, true);
        this.drawCompactAppleOption(graphics, 0, "SATURATION", this.panelY + 174);
        this.drawCompactAppleOption(graphics, 1, "FOOD PREVIEW", this.panelY + 196);
        this.drawCompactAppleOption(graphics, 2, "TOOLTIPS", this.panelY + 218);

        graphics.horizontalLine(this.contentX + 12, right, this.panelY + 244, 0x3288D3E8);
        graphics.text(this.font, "TUNG TUNG PACK", this.contentX + 14, this.panelY + 252,
            0xFFBDD0DE, true);
        this.drawButton(graphics, right - 57, this.panelY + 247, 45, 20,
            ModuleManager.TUNG_PACK.isEnabled() ? "ON" : "OFF", ModuleManager.TUNG_PACK.isEnabled());
        graphics.text(this.font, "Bundled sounds and totem texture", this.contentX + 14,
            this.panelY + 276, 0xFF9FB1C2, false);
    }

    private void drawCosmeticsEditor(GuiGraphicsExtractor graphics, CosmeticsModule cosmetics) {
        int left = this.contentX + 12;
        int width = this.contentWidth - 24;
        int half = (width - 6) / 2;
        graphics.text(this.font, "TUNG TUNG LIBRARY", this.contentX + 14, this.panelY + 92, 0xFFBDD0DE, true);
        this.drawButton(graphics, left, this.panelY + 106, half, 22,
            "CAPES " + (cosmetics.isCapeOptionEnabled() ? "ON" : "OFF"), cosmetics.isCapeOptionEnabled());
        this.drawButton(graphics, left + half + 6, this.panelY + 106, width - half - 6, 22,
            "SHIELDS " + (cosmetics.isShieldOptionEnabled() ? "ON" : "OFF"), cosmetics.isShieldOptionEnabled());
        this.drawChoiceRow(graphics, left, this.panelY + 136, width, "CAPE", cosmetics.getCapeChoice(),
            cosmetics.getCapeChoiceName(), TungCosmeticLibrary.CAPES.size());
        this.drawChoiceRow(graphics, left, this.panelY + 164, width, "SHIELD", cosmetics.getShieldChoice(),
            cosmetics.getShieldChoiceName(), TungCosmeticLibrary.SHIELDS.size());

        int scale = this.panelHeight >= 320 ? 3 : 2;
        int previewY = this.panelY + 198;
        int capeX = left + 3;
        int shieldX = capeX + TungCosmeticLibrary.CAPE_FACE_WIDTH * scale + 14;
        this.drawCosmeticPreview(graphics, capeX, previewY, false, cosmetics.getCapeChoice(), scale);
        this.drawCosmeticPreview(graphics, shieldX, previewY, true, cosmetics.getShieldChoice(), scale);
        int textX = shieldX + TungCosmeticLibrary.SHIELD_FACE_WIDTH * scale + 14;
        graphics.text(this.font, TungCosmeticLibrary.CAPES.size() + " capes · "
            + TungCosmeticLibrary.SHIELDS.size() + " shields", textX, previewY + 2, 0xFFEAF5FC, true);
        graphics.text(this.font, "Click < or > to browse.", textX, previewY + 18, 0xFF9FB1C2, false);
        graphics.text(this.font, "Local files: custom_cosmetics/", textX, previewY + 34, 0xFF9FB1C2, false);
        this.drawButton(graphics, left, this.panelY + 246, width, 18, "JUMP TO HATS & AURAS", false);

        int hatsY = this.panelY + 268;
        graphics.horizontalLine(left, left + width, hatsY, 0x3288D3E8);
        graphics.text(this.font, "HATS AND AURAS", left, hatsY + 8, 0xFFBDD0DE, true);
        graphics.text(this.font, "Press F5 to see the models on your player.",
            left, hatsY + 22, 0xFF9FB1C2, false);
        int halfRow = (width - 6) / 2;
        this.drawButton(graphics, left, hatsY + 38, halfRow, 22,
            "HATS " + (cosmetics.isHatOptionEnabled() ? "ON" : "OFF"), cosmetics.isHatOptionEnabled());
        this.drawButton(graphics, left + halfRow + 6, hatsY + 38, width - halfRow - 6, 22,
            "AURAS " + (cosmetics.isAuraOptionEnabled() ? "ON" : "OFF"), cosmetics.isAuraOptionEnabled());
        this.drawChoiceRow(graphics, left, hatsY + 66, width, "HAT", cosmetics.getHatChoice(),
            cosmetics.getHatChoiceName(), CosmeticWardrobe.HATS.length);
        this.drawChoiceRow(graphics, left, hatsY + 94, width, "AURA", cosmetics.getAuraChoice(),
            cosmetics.getAuraChoiceName(), CosmeticWardrobe.AURAS.length);
        net.minecraft.resources.Identifier hatTexture =
            com.example.examplemod.client.cosmetic.WornCosmetics.hatTexture(cosmetics.getHatChoice());
        net.minecraft.resources.Identifier auraTexture =
            com.example.examplemod.client.cosmetic.WornCosmetics.auraTexture(cosmetics.getAuraChoice());
        this.drawWardrobeModel(graphics, left, hatsY + 121, halfRow, hatTexture, cosmetics.getHatChoiceName());
        this.drawWardrobeModel(graphics, left + halfRow + 6, hatsY + 121, width - halfRow - 6,
            auraTexture, cosmetics.getAuraChoiceName());
        this.drawButton(graphics, left, hatsY + 163, width, 22, cosmetics.hatTintName(), false);
        StudioUi.round(graphics, left + 7, hatsY + 170, 8, 8, 2, cosmetics.hatTint());
        this.drawButton(graphics, left, hatsY + 191, width, 22, cosmetics.auraTintName(), false);
        StudioUi.round(graphics, left + 7, hatsY + 198, 8, 8, 2, cosmetics.auraTint());
        this.drawButton(graphics, left, hatsY + 219, width, 22, cosmetics.motionName(), false);
        this.drawButton(graphics, left, hatsY + 247, width, 22, cosmetics.companionName(), false);
        int top = hatsY + 275;
        int visibleTop = top - scrollOffset();
        if (minecraft.player != null && visibleTop < settingsBottom(cosmetics) && visibleTop + 90 > panelY + 84) {
            StudioUi.round(graphics,left,top,width,90,7,0xDA121B29);
            float turn = ClientPreferences.animationsEnabled() ? (float)Math.sin(System.nanoTime()*1.1e-9)*58 : 20;
            net.minecraft.client.gui.screens.inventory.InventoryScreen.extractEntityInInventoryFollowsMouse(
                graphics,left,top,left+width,top+90,33,.0625f,left+width*.5f+turn,top+34,minecraft.player);
        }
    }

    private void drawWardrobeModel(GuiGraphicsExtractor graphics, int x, int y, int width,
                                    net.minecraft.resources.Identifier texture, String name) {
        StudioUi.round(graphics, x, y, width, 37, 7, 0xDA121B29);
        boolean showName = width >= this.font.width(name) + 49;
        if (texture != null) {
            graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, texture,
                x + (showName ? 4 : (width - 36) / 2), y, 0.0F, 0.0F, 36, 36, 96, 96, 96, 96);
        }
        if (showName) graphics.text(this.font, name, x + 43, y + 14, 0xFFD3E2F4, false);
    }

    private void drawChoiceRow(GuiGraphicsExtractor graphics, int x, int y, int width, String kind, int choice,
                               String name, int count) {
        this.drawButton(graphics, x, y, 22, 22, "<", 0xFFEAF5FC, 0x885C7183);
        this.drawButton(graphics, x + width - 22, y, 22, 22, ">", 0xFFEAF5FC, 0x885C7183);
        String position = choice < 0 ? "" : "  " + (choice + 1) + "/" + count;
        this.drawButton(graphics, x + 26, y, width - 52, 22, kind + " · " + name + position, 0xFFEAF5FC,
            choice >= 0 ? 0xA542A891 : 0x885C7183);
    }

    private void drawCosmeticPreview(GuiGraphicsExtractor graphics, int x, int y, boolean shield, int choice,
                                     int scale) {
        int width = (shield ? TungCosmeticLibrary.SHIELD_FACE_WIDTH : TungCosmeticLibrary.CAPE_FACE_WIDTH) * scale;
        int height = (shield ? TungCosmeticLibrary.SHIELD_FACE_HEIGHT : TungCosmeticLibrary.CAPE_FACE_HEIGHT) * scale;
        roundedFill(graphics, x - 3, y - 3, width + 6, height + 6, 4, 0x66101820);
        if (choice < 0) {
            roundedFill(graphics, x, y, width, height, 3, 0x44394552);
            graphics.centeredText(this.font, "?", x + width / 2, y + height / 2 - 4, 0xFF9FB1C2);
            return;
        }
        int[] pixels = TungCosmeticLibrary.preview(shield, choice, scale);
        for (int row = 0; row < height; row++) {
            int start = 0;
            for (int column = 1; column <= width; column++) {
                if (column == width || pixels[row * width + column] != pixels[row * width + start]) {
                    graphics.fill(x + start, y + row, x + column, y + row + 1, pixels[row * width + start]);
                    start = column;
                }
            }
        }
    }

    private void drawCompactAppleOption(GuiGraphicsExtractor graphics, int option, String label, int y) {
        AppleSkinModule apple = ModuleManager.APPLE_SKIN;
        boolean enabled = switch (option) {
            case 0 -> apple.isSaturationDisplayEnabled();
            case 1 -> apple.isHeldFoodPreviewEnabled();
            default -> apple.isFoodTooltipEnabled();
        };
        this.paintTogglePlate(graphics, this.contentX + 12, y, this.contentWidth - 24, 19, enabled);
        graphics.text(this.font, label, this.contentX + 20, y + 6, this.toggleInk(enabled), true);
        graphics.text(this.font, enabled ? "ON" : "OFF", this.contentX + this.contentWidth - 42,
            y + 6, this.toggleInk(enabled), false);
    }

    private void drawColorWheel(GuiGraphicsExtractor graphics) {
        drawHueDisk(graphics, this.wheelX, this.wheelY, this.wheelSize, this.hue, this.saturation, this.brightness,
            Color.HSBtoRGB(this.hue, this.saturation, this.brightness));
    }

    private static void drawHueDisk(GuiGraphicsExtractor graphics, int left, int top, int size,
                                    float hue, float saturation, float brightness, int markerColor) {
        int steps = 24;
        float radius = size / 2.0F;
        float centerX = left + radius;
        float centerY = top + radius;

        StudioUi.round(graphics, left, top, size, size, size / 2, 0x66313D49);
        for (int row = 0; row < steps; row++) {
            for (int column = 0; column < steps; column++) {
                float nx = ((column + 0.5F) / steps) * 2.0F - 1.0F;
                float ny = ((row + 0.5F) / steps) * 2.0F - 1.0F;
                float distance = (float) Math.sqrt(nx * nx + ny * ny);
                if (distance > 0.98F) {
                    continue;
                }
                float cellHue = (float) ((Math.atan2(ny, nx) / (Math.PI * 2.0) + 1.0) % 1.0);
                int color = Color.HSBtoRGB(cellHue, distance, brightness);
                graphics.fill(left + column * size / steps, top + row * size / steps,
                    left + (column + 1) * size / steps, top + (row + 1) * size / steps, color);
            }
        }

        int markerX = Math.round(centerX + (float) Math.cos(hue * Math.PI * 2.0) * saturation * radius);
        int markerY = Math.round(centerY + (float) Math.sin(hue * Math.PI * 2.0) * saturation * radius);
        StudioUi.round(graphics, markerX - 5, markerY - 5, 10, 10, 5, 0xFFFFFFFF);
        StudioUi.round(graphics, markerX - 3, markerY - 3, 6, 6, 3, markerColor);
    }

    private void drawSlider(GuiGraphicsExtractor graphics, String label, float value, int centerY, int color) {
        int labelY = centerY - 18;
        graphics.text(this.font, label, this.sliderX, labelY, 0xFFAFBFCE, false);
        if (isCrystalStyle()) {
            CrystalGlassRenderer.drawSlider(graphics, this.sliderX, centerY, this.sliderWidth, value, color);
            return;
        }
        int trackY = centerY;
        roundedFill(graphics, this.sliderX, trackY, this.sliderWidth, 6, 3, 0x77546573);
        int filled = Math.max(3, Math.round(this.sliderWidth * Math.max(0.0F, Math.min(1.0F, value))));
        roundedFill(graphics, this.sliderX, trackY, filled, 6, 3, color);
        roundedFill(graphics, this.sliderX + filled - 4, trackY - 3, 10, 12, 5, 0xFFEAF5FC);
    }

    private void drawFixedSlider(GuiGraphicsExtractor graphics, int x, int centerY, int width,
                                 float value, int color) {
        if (isCrystalStyle()) {
            CrystalGlassRenderer.drawSlider(graphics, x, centerY, width, value, color);
            return;
        }
        int filled = Math.max(3, Math.round(width * Math.max(0.0F, Math.min(1.0F, value))));
        roundedFill(graphics, x, centerY, width, 6, 3, 0x77546573);
        roundedFill(graphics, x, centerY, filled, 6, 3, color);
        roundedFill(graphics, x + filled - 4, centerY - 3, 10, 12, 5, 0xFFEAF5FC);
    }

    private void drawWideSlider(GuiGraphicsExtractor graphics, int x, int centerY, int width,
                                float value, String valueLabel, int color) {
        graphics.text(this.font, valueLabel, x + width - this.font.width(valueLabel), centerY - 24,
            0xFFFFD69C, true);
        this.drawFixedSlider(graphics, x, centerY, width, value, color);
    }

    private void drawAppleSkinOption(GuiGraphicsExtractor graphics, AppleSkinModule module,
                                     int option, String label, int y) {
        boolean enabled = switch (option) {
            case 0 -> module.isSaturationDisplayEnabled();
            case 1 -> module.isHeldFoodPreviewEnabled();
            default -> module.isFoodTooltipEnabled();
        };
        this.paintTogglePlate(graphics, this.contentX + 12, y, this.contentWidth - 24, 25, enabled);
        graphics.text(this.font, label, this.contentX + 21, y + 8, this.toggleInk(enabled), true);
        graphics.text(this.font, enabled ? "ON" : "OFF", this.contentX + this.contentWidth - 42, y + 8,
            this.toggleInk(enabled), false);
    }

    private void drawCategoryButton(GuiGraphicsExtractor graphics, int y, int index, boolean active) {
        int x = this.sidebarX + 5;
        int width = this.sidebarWidth - 10;
        int height = this.categoryButtonHeight;
        boolean hud = isHudStyle();
        Runnable draw = () -> {
            this.markHover(x, y, width, height);
            if (hud) {
                StudioUi.control(graphics, x, y, width, height, active ? 1.0F : 0.0F,
                    this.hoverAmount(x, y, width, height), false);
            } else {
                this.paintTogglePlate(graphics, x, y, width, height, active);
            }
            int size = Math.clamp(height - 2, 8, 16);
            graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, CATEGORY_ICONS[index],
                x + 5, y + (height - size) / 2, 0.0F, 0.0F, size, size, 16, 16, 16, 16);
            int left = x + 8 + size, available = width - 12 - size;
            this.drawFittedLabel(graphics, CATEGORY_NAMES[index], left + available / 2.0F, y + height / 2.0F,
                available, this.toggleInk(active), !hud);
        };
        if (hud) draw.run();
        else this.withLift(graphics, x, y, width, height, draw);
    }

    private void drawButton(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                            String label, boolean active) {
        if (isHudStyle()) {
            this.markHover(x, y, width, height);
            StudioUi.control(graphics, x, y, width, height, active ? 1.0F : 0.0F,
                this.hoverAmount(x, y, width, height), false);
            this.drawFittedLabel(graphics, label, x + width / 2.0F, y + height / 2.0F,
                width - 8, this.toggleInk(active), false);
            return;
        }
        this.withLift(graphics, x, y, width, height, () -> {
            this.markHover(x, y, width, height);
            this.paintTogglePlate(graphics, x, y, width, height, active);
            this.drawFittedLabel(graphics, label, x + width / 2.0F, y + height / 2.0F,
                width - 8, this.toggleInk(active), true);
        });
    }


    private void drawFittedLabel(GuiGraphicsExtractor graphics, String label, float centerX, float centerY,
                                 int available, int color, boolean shadow) {
        if (label == null || available <= 0) {
            return;
        }
        // Prefer an ellipsis over scaling text — keeps the click-GUI crisp at high GUI scales.
        String shown = StudioUi.fit(this.font, label, available);
        int width = StudioUi.width(this.font, shown);
        if (width <= 0) {
            return;
        }
        graphics.text(this.font, shown, Math.round(centerX - width / 2.0F), Math.round(centerY - 4.0F), color, shadow);
    }

    /** Settings plate whose on and off colors stay readable in every menu style. */
    private void paintTogglePlate(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean on) {
        paintMenuPlate(graphics, x, y, width, height, on);
    }

    /** The same on/off plate the click GUI uses for categories and settings. */
    public static void paintMenuPlate(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean on) {
        paintMenuPlate(graphics, x, y, width, height, on, true);
    }

    public static void paintMenuPlate(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean on,
                                      boolean bar) {
        int mark = on ? styleAccent() : 0xFF6A7884;
        if (isHackerStyle()) {
            graphics.fill(x, y, x + width, y + height, on ? 0xE0142A1C : 0xE008100C);
            graphics.outline(x, y, width, height, on ? 0xFF3DFF78 : 0xFF1E6B3A);
            if (height > 6) {
                graphics.fill(x, y, x + 2, y + height, on ? 0xFF3DFF78 : 0xFF1E6B3A);
            }
        } else if (isCrystalStyle()) {
            CrystalGlassRenderer.drawTile(graphics, x, y, width, height, on ? 0xCC6AA8C8 : 0xCC2A3844);
        } else if (isMinecraftStyle()) {
            graphics.fill(x, y, x + width, y + height, on ? 0xFFC6C6C6 : 0xFF8B8B8B);
            graphics.outline(x, y, width, height, 0xFF000000);
            graphics.horizontalLine(x + 1, x + width - 2, y + 1, on ? 0xFFFFFFFF : 0xFFB5B5B5);
        } else if (isSpaceStyle()) {
            graphics.fill(x, y, x + width, y + height, on ? 0xE0182848 : 0xE0101018);
            graphics.outline(x, y, width, height, mark);
            graphics.fill(x, y, x + width, y + 2, mark);
        } else if (isCaveStyle()) {
            graphics.fill(x, y, x + width, y + height, on ? 0xF05A3A22 : 0xF03A2618);
            graphics.outline(x, y, width, height, on ? 0xFFE08A3C : 0xFF1A1008);
            graphics.fill(x, y, x + width, y + 2, on ? 0xFFE08A3C : 0xFF6B4E32);
        } else if (isIsraelStyle()) {
            int stripe = on ? 0xFF0038B8 : 0xFF8AA0C8;
            graphics.fill(x, y, x + width, y + height, 0xFFF7F8FA);
            graphics.outline(x, y, width, height, stripe);
            if (height >= 14) {
                graphics.fill(x + 2, y + 2, x + width - 2, y + 4, stripe);
                graphics.fill(x + 2, y + height - 4, x + width - 2, y + height - 2, stripe);
            }
        } else if (isRetroStyle()) {
            graphics.fill(x, y, x + width, y + height, on ? 0xF0243A2C : 0xF0282020);
            graphics.outline(x, y, width, height, on ? 0xFFE0CD88 : 0xFF6A5A38);
            graphics.horizontalLine(x + 2, x + width - 2, y + 1, on ? 0xFFE0CD88 : 0xFF8A7850);
        } else if (isHudStyle()) {
            StudioUi.control(graphics, x, y, width, height, on ? 1.0F : 0.0F, 0.0F, false);
        } else {
            LiquidGlassRenderer.drawGlassPanel(graphics, x, y, width, height, 6, on ? 0x665C8CA0 : 0x66303844);
            graphics.outline(x, y, width, height, mark);
        }
        if (bar && height > 8 && !isHudStyle()) {
            graphics.fill(x + 2, y + 3, x + 5, y + height - 3, mark);
        }
    }

    public static void drawMenuButton(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, int height,
                                      String label, boolean active) {
        paintMenuPlate(graphics, x, y, width, height, active);
        graphics.centeredText(font, label, x + width / 2, y + (height - 8) / 2, menuInk(active));
    }

    public static int menuInk(boolean on) {
        if (isHackerStyle()) {
            return on ? 0xFFB6FFC8 : 0xFF8FB8A0;
        }
        if (isIsraelStyle() || isMinecraftStyle()) {
            return on ? 0xFF1D1D1D : 0xFF5C5C5C;
        }
        if (isCaveStyle()) {
            return on ? 0xFFFFF1D6 : 0xFFD7C4A3;
        }
        return on ? styleAccent() : hudTextColor();
    }

    private void renameWaypoint(String value) {
        java.util.List<WaypointModule.Marker> markers = WaypointModule.markers();
        if (value == null || value.isBlank() || this.waypointPick < 0 || this.waypointPick >= markers.size()) {
            return;
        }
        WaypointModule.Marker marker = markers.get(this.waypointPick);
        if (value.equals(marker.name)) {
            return;
        }
        marker.name = value;
        String letters = value.replace(" ", "");
        marker.initials = letters.isEmpty() ? "W"
            : letters.substring(0, Math.min(2, letters.length())).toUpperCase(java.util.Locale.ROOT);
        WaypointModule.save();
    }

    private int toggleInk(boolean on) {
        return menuInk(on);
    }

    private void drawButton(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                            String label, int textColor, int fillColor) {
        this.withLift(graphics, x, y, width, height,
            () -> this.drawFlatButton(graphics, x, y, width, height, label, textColor, fillColor));
    }

    private void drawFlatButton(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                            String label, int textColor, int fillColor) {
        this.markHover(x, y, width, height);
        if (isCrystalStyle()) {
            CrystalGlassRenderer.drawButton(graphics, x, y, width, height, label, textColor, fillColor);
        } else if (isMinecraftStyle()) {
            graphics.fill(x, y, x + width, y + height, 0xFFC6C6C6);
            graphics.outline(x, y, width, height, 0xFF000000);
            graphics.horizontalLine(x + 1, x + width - 2, y + 1, 0xFFFFFFFF);
            graphics.centeredText(this.font, label, x + width / 2, y + (height - 8) / 2, 0xFF1D1D1D);
        } else if (isSpaceStyle()) {
            graphics.fill(x, y, x + width, y + height, 0xE0101428);
            graphics.outline(x, y, width, height, 0xFF7A6CFF);
            graphics.fill(x, y, x + width, y + 2, 0xFF7AF0FF);
            graphics.centeredText(this.font, label, x + width / 2, y + (height - 8) / 2, 0xFFE8F7FF);
        } else if (isCaveStyle()) {
            graphics.fill(x, y, x + width, y + height, fillColor);
            graphics.outline(x, y, width, height, 0xFF1A1008);
            graphics.fill(x, y, x + width, y + 2, 0xFFE08A3C);
            graphics.centeredText(this.font, label, x + width / 2, y + (height - 8) / 2, 0xFFFFF1D6);
        } else if (isIsraelStyle()) {
            graphics.fill(x, y, x + width, y + height, 0xFFF7F8FA);
            graphics.fill(x, y + 2, x + width, y + 5, 0xFF0038B8);
            graphics.fill(x, y + height - 5, x + width, y + height - 2, 0xFF0038B8);
            graphics.outline(x, y, width, height, 0xFF0038B8);
            graphics.centeredText(this.font, label, x + width / 2, y + (height - 8) / 2, 0xFF0038B8);
        } else if (isHudStyle()) {
            StudioUi.control(graphics, x, y, width, height, 0.0F, this.hoverAmount(x, y, width, height), false);
            String text = this.font.plainSubstrByWidth(label, Math.max(0, width - 8));
            graphics.text(this.font, text, x + (width - this.font.width(text)) / 2,
                y + (height - 8) / 2, textColor, false);
        } else if (isHackerStyle()) {
            graphics.fill(x, y, x + width, y + height, 0xE0101A14);
            graphics.outline(x, y, width, height, 0xFF1E6B3A);
            graphics.fill(x, y, x + 2, y + height, 0xFF3DFF78);
            graphics.centeredText(this.font, label, x + width / 2, y + (height - 8) / 2, 0xFFB6FFC8);
        } else if (isRetroStyle()) {
            graphics.fill(x, y, x + width, y + height, fillColor);
            graphics.outline(x, y, width, height, 0xFFB8A45A);
            graphics.horizontalLine(x + 2, x + width - 2, y + 1, 0xCCEEE0A6);
            graphics.centeredText(this.font, label, x + width / 2, y + (height - 8) / 2, 0xFFE8E0BC);
        } else {
            LiquidGlassRenderer.drawGlassButton(graphics, x, y, width, height, label, textColor, fillColor);
        }
    }

    private void drawMinecraftPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean window) {
        graphics.fill(x, y, x + width, y + height, 0xFF8B8B8B);
        graphics.fill(x, y, x + width, y + 2, 0xFFFFFFFF);
        graphics.fill(x, y, x + 2, y + height, 0xFFFFFFFF);
        graphics.fill(x, y + height - 2, x + width, y + height, 0xFF373737);
        graphics.fill(x + width - 2, y, x + width, y + height, 0xFF373737);
        int innerTop = window ? 20 : 6;
        if (window && height > 28) {
            graphics.fill(x + 4, y + 4, x + width - 4, y + 16, 0xFF7A5A32);
            graphics.fill(x + 4, y + 4, x + width - 4, y + 8, 0xFF5C8A2E);
        }
        if (width > 16 && height > innerTop + 10) {
            graphics.fill(x + 5, y + innerTop, x + width - 5, y + height - 5, 0xFFC6C6C6);
            graphics.outline(x + 5, y + innerTop, width - 10, height - innerTop - 5, 0xFF000000);
            graphics.fill(x + 6, y + innerTop + 1, x + width - 6, y + innerTop + 2, 0xFF555555);
            graphics.fill(x + 6, y + innerTop + 1, x + 7, y + height - 6, 0xFF555555);
        }
    }

    private void drawSpacePanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, 0xF0060A16);
        graphics.fillGradient(x, y, x + width, y + Math.min(height, 48), 0x553B1D6E, 0x00060A16);
        graphics.outline(x, y, width, height, 0xFF6E5CFF);
        graphics.fill(x, y, x + width, y + 2, 0xFF7AF0FF);
        int stars = Math.max(4, (width * height) / 4000);
        for (int star = 0; star < stars; star++) {
            int sx = x + 6 + (star * 37 + y) % Math.max(1, width - 10);
            int sy = y + 8 + (star * 19) % Math.max(1, height - 12);
            graphics.fill(sx, sy, sx + 1, sy + 1, star % 3 == 0 ? 0xFF7AF0FF : 0xCCFFFFFF);
        }
    }

    private void drawHackerPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        drawHackerPlate(graphics, x, y, width, height);
        if (width < 48 || height < 48) {
            return;
        }
        long time = System.currentTimeMillis();
        int columns = Math.min(7, width / 56);
        for (int column = 0; column < columns; column++) {
            int glyphX = x + 10 + column * Math.max(1, (width - 20) / columns);
            int drop = (int) ((time / 32L + column * 41L) % (height + 28)) - 14;
            for (int cell = 0; cell < 5; cell++) {
                int glyphY = y + drop - cell * 6;
                if (glyphY <= y + 8 || glyphY >= y + height - 8) {
                    continue;
                }
                int alpha = 0x66 - cell * 14;
                graphics.fill(glyphX, glyphY, glyphX + 1, glyphY + 4, (alpha << 24) | 0x3DFF78);
            }
        }
    }

    private static void drawHackerPlate(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, 0xE006100C);
        int step = Math.max(3, height / 8);
        for (int row = y + 2; row < y + height - 1; row += step) {
            graphics.fill(x + 1, row, x + width - 1, row + 1, 0x16000000);
        }
        graphics.outline(x, y, width, height, 0xFF1E6B3A);
        if (height > 4) {
            graphics.fill(x, y, x + Math.min(2, width), y + height, 0xFF3DFF78);
        }
        int arm = Math.max(2, Math.min(7, Math.min(width, height) / 3));
        int glow = 0xFF7CFF9A;
        graphics.fill(x, y, x + arm, y + 1, glow);
        graphics.fill(x, y, x + 1, y + arm, glow);
        graphics.fill(x + width - arm, y, x + width, y + 1, glow);
        graphics.fill(x + width - 1, y, x + width, y + arm, glow);
        graphics.fill(x, y + height - 1, x + arm, y + height, glow);
        graphics.fill(x, y + height - arm, x + 1, y + height, glow);
        graphics.fill(x + width - arm, y + height - 1, x + width, y + height, glow);
        graphics.fill(x + width - 1, y + height - arm, x + width, y + height, glow);
        if (height > 10) {
            int travel = Math.max(1, height - 4);
            int beam = y + 2 + (int) ((System.currentTimeMillis() / 16L) % travel);
            graphics.fill(x + 2, beam, x + width - 2, beam + 1, 0x663DFF78);
        }
    }

    private void drawCavePanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, 0xF0241810);
        if (width > 10 && height > 10) {
            graphics.fill(x + 3, y + 3, x + width - 3, y + height - 3, 0xF04A3422);
        }
        graphics.outline(x, y, width, height, 0xFF1A1008);
        if (width > 8 && height > 8) {
            graphics.outline(x + 2, y + 2, width - 4, height - 4, 0xFF6B4E32);
        }
        graphics.fill(x, y, x + width, y + 3, 0xFFE08A3C);
        int cracks = Math.max(2, (width * Math.max(height, 1)) / 9000);
        for (int crack = 0; crack < cracks; crack++) {
            int cx = x + 8 + (crack * 47) % Math.max(1, width - 16);
            int cy = y + 12 + (crack * 29) % Math.max(1, height - 20);
            graphics.fill(cx, cy, cx + 2, cy + 7, 0xFF24160E);
            graphics.fill(cx + 2, cy + 4, cx + 8, cy + 6, 0xFF24160E);
        }
    }

    private void drawIsraelPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean emblem) {
        graphics.fill(x, y, x + width, y + height, 0xFFF8F9FB);
        int band = Math.max(4, Math.min(10, height / 16));
        int gap = Math.max(8, band + 4);
        graphics.fill(x + 3, y + gap, x + width - 3, y + gap + band, 0xFF0038B8);
        graphics.fill(x + 3, y + height - gap - band, x + width - 3, y + height - gap, 0xFF0038B8);
        graphics.outline(x, y, width, height, 0xFF0038B8);
        if (emblem) {
            this.drawStar(graphics, x + 168, y + 18, 9, 0xFF0038B8);
        }
    }

    private void drawStar(GuiGraphicsExtractor graphics, int cx, int cy, int radius, int color) {
        this.drawTriangle(graphics, cx, cy - radius, cx - radius, cy + radius / 2, cx + radius, cy + radius / 2, color);
        this.drawTriangle(graphics, cx, cy + radius, cx - radius, cy - radius / 2, cx + radius, cy - radius / 2, color);
    }

    private void drawTriangle(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int x3, int y3, int color) {
        int minY = Math.min(y1, Math.min(y2, y3));
        int maxY = Math.max(y1, Math.max(y2, y3));
        for (int y = minY; y <= maxY; y++) {
            int left = Integer.MAX_VALUE;
            int right = Integer.MIN_VALUE;
            int[][] edges = {{x1, y1, x2, y2}, {x2, y2, x3, y3}, {x3, y3, x1, y1}};
            for (int[] edge : edges) {
                if ((y < edge[1] && y < edge[3]) || (y > edge[1] && y > edge[3]) || edge[1] == edge[3]) {
                    continue;
                }
                float t = (y - edge[1]) / (float) (edge[3] - edge[1]);
                int x = Math.round(edge[0] + t * (edge[2] - edge[0]));
                left = Math.min(left, x);
                right = Math.max(right, x);
            }
            if (left <= right) {
                graphics.fill(left, y, right + 1, y + 1, color);
            }
        }
    }

    private void spawnCpsClickEffect(float x, float y) {
        if (this.cpsClickEffects.size() >= 24) {
            this.cpsClickEffects.remove(0);
        }
        long now = System.nanoTime();
        float phase = (float) ((now ^ Float.floatToIntBits(x * 31.0F + y)) & 0xFFFF) / 0xFFFF * 0.65F;
        this.cpsClickEffects.add(new CpsClickEffect(x, y, now, styleAccent(), phase));
    }

    private void drawCpsClickEffects(GuiGraphicsExtractor graphics) {
        if (this.cpsClickEffects.isEmpty()) return;

        long now = System.nanoTime();
        this.cpsClickEffects.removeIf(effect -> now - effect.createdAt >= CpsClickEffect.LIFETIME_NANOS);
        for (CpsClickEffect effect : this.cpsClickEffects) {
            float t = Math.min(1.0F, (now - effect.createdAt) / (float) CpsClickEffect.LIFETIME_NANOS);
            float eased = 1.0F - (1.0F - t) * (1.0F - t);
            float fade = (1.0F - t) * (1.0F - t);
            int accent = withAlpha(effect.color, Math.round(0xD0 * fade));
            int sparkle = withAlpha(0xFFFFFFFF, Math.round(0xE8 * fade));

            // A compact, smooth expanding ring made from small HUD-style pixels.
            float radius = 3.0F + eased * 11.0F;
            for (int i = 0; i < 20; i++) {
                double angle = Math.PI * 2.0 * i / 20.0;
                int px = Math.round(effect.x + (float) Math.cos(angle) * radius);
                int py = Math.round(effect.y + (float) Math.sin(angle) * radius);
                graphics.fill(px, py, px + 2, py + 2, accent);
            }

            // Six tiny glints drift outward and fade with the ring.
            float particleRadius = 4.0F + eased * 13.0F;
            for (int i = 0; i < 6; i++) {
                double angle = effect.phase + Math.PI * 2.0 * i / 6.0;
                int px = Math.round(effect.x + (float) Math.cos(angle) * particleRadius);
                int py = Math.round(effect.y + (float) Math.sin(angle) * particleRadius);
                graphics.fill(px, py, px + 2, py + 2, sparkle);
                if (i % 2 == 0 && t < 0.72F) {
                    graphics.fill(px + 1, py - 2, px + 2, py + 4, accent);
                    graphics.fill(px - 1, py, px + 4, py + 1, accent);
                }
            }
        }
    }

    private static int withAlpha(int color, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0x00FFFFFF);
    }

    private static final class CpsClickEffect {
        private static final long LIFETIME_NANOS = 460_000_000L;
        private final float x;
        private final float y;
        private final long createdAt;
        private final int color;
        private final float phase;

        private CpsClickEffect(float x, float y, long createdAt, int color, float phase) {
            this.x = x;
            this.y = y;
            this.createdAt = createdAt;
            this.color = color;
            this.phase = phase;
        }
    }

    private void drawRetroPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, 0xF0161C18);
        if (width > 6 && height > 6) {
            graphics.fill(x + 2, y + 2, x + width - 2, y + Math.min(height - 2, 23), 0xFF30392B);
            graphics.fill(x + 3, y + 3, x + width - 3, y + 5, 0xFFB7A05B);
        }
        graphics.outline(x, y, width, height, 0xFFE0CD88);
        if (width > 6 && height > 6) {
            graphics.outline(x + 3, y + 3, width - 6, height - 6, 0x775C7652);
        }
    }

    private void drawBetaPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int radius) {
        LiquidGlassRenderer.drawGlassPanel(graphics, x, y, width, height, radius, 0x1848B7E5);
        if (width > 10 && height > 8) {
            graphics.fillGradient(x + radius, y + 2, x + width - radius, y + Math.min(26, height / 3),
                0x36F4FCFF, 0x0057BDE7);
            graphics.outline(x + 1, y + 1, width - 2, height - 2, 0x7FADEBFA);
            graphics.horizontalLine(x + radius, x + width - radius, y + height - 2, 0x728DFFFF);
        }
    }

    public static void reloadStyle() {
        guiStyle = loadGuiStyle();
    }

    private static int loadGuiStyle() {
        String saved = Module.getSavedSetting("gui_style");
        if (saved != null) {
            try { return Math.max(0, Math.min(9, Integer.parseInt(saved))); }
            catch (NumberFormatException ignored) { }
        }
        String legacy = Module.getSavedSetting("gui_hud_style");
        return legacy == null || Boolean.parseBoolean(legacy) ? 0 : 1;
    }

    private static boolean isHudStyle() { return guiStyle == 0; }
    private static boolean isGlassStyle() { return guiStyle == 1; }
    private static boolean isRetroStyle() { return guiStyle == 2; }
    private static boolean isBetaStyle() { return guiStyle == 3; }
    private static boolean isCrystalStyle() { return guiStyle == 4; }
    private static boolean isMinecraftStyle() { return guiStyle == 5; }
    private static boolean isSpaceStyle() { return guiStyle == 6; }
    private static boolean isIsraelStyle() { return guiStyle == 7; }
    private static boolean isCaveStyle() { return guiStyle == 8; }
    private static boolean isHackerStyle() { return guiStyle == 9; }

    public static boolean isHackerStyleSelected() {
        return isHackerStyle();
    }

    public static int styleIndex() {
        return guiStyle;
    }

    public static String styleName() {
        return switch (guiStyle) {
            case 1 -> "GLASS";
            case 2 -> "RETRO";
            case 3 -> "BETA";
            case 4 -> "CRYSTAL";
            case 5 -> "MC";
            case 6 -> "SPACE";
            case 7 -> "ISRAEL";
            case 8 -> "CAVE";
            case 9 -> "HACKER";
            default -> "STUDIO";
        };
    }

    public static void setStyleIndex(int style) {
        guiStyle = Math.max(0, Math.min(9, style));
        Module.saveSetting("gui_style", Integer.toString(guiStyle));
        Module.saveSetting("gui_hud_style", Boolean.toString(guiStyle == 0));
    }

    public static int styleAccent() {
        if (isHudStyle()) return StudioUi.ACCENT;
        return switch (guiStyle) {
            case 2 -> 0xFFE0CD88;
            case 3 -> 0xFF7AF0FF;
            case 5 -> 0xFF000000;
            case 6 -> 0xFF6E5CFF;
            case 7 -> 0xFF0038B8;
            case 8 -> 0xFFE08A3C;
            case 9 -> 0xFF3DFF78;
            case 0 -> StudioUi.ACCENT;
            default -> 0xFF72D6E7;
        };
    }

    /** Lets the in-game HUD follow the CRYSTAL style when it is selected. */
    public static boolean isCrystalStyleSelected() { return isCrystalStyle(); }

    public static int hudTextColor() {
        return switch (guiStyle) {
            case 2, 8 -> 0xFFE8E0BC;
            case 5, 7 -> 0xFF1D1D1D;
            case 9 -> 0xFFB6FFC8;
            case 0 -> StudioUi.TEXT;
            default -> 0xFFF1F7FC;
        };
    }

    /** Draws one HUD plate in the click-GUI style that is currently selected. */
    public static void drawStyledPlate(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int accent) {
        switch (guiStyle) {
            case 1 -> LiquidGlassRenderer.drawGlassPanel(graphics, x, y, width, height, 8, 0x66172638);
            case 2 -> roundedHudPlate(graphics, x, y, width, height, 0xFFE0CD88, 0xFF161C18);
            case 3 -> {
                LiquidGlassRenderer.drawGlassPanel(graphics, x, y, width, height, 8, 0x1848B7E5);
            }
            case 4 -> CrystalGlassRenderer.drawHudPlate(graphics, x, y, width, height, accent);
            case 5 -> roundedHudPlate(graphics, x, y, width, height, 0xFF373737, 0xFFC6C6C6);
            case 6 -> roundedHudPlate(graphics, x, y, width, height, 0xFF6E5CFF, 0xFF060A16);
            case 7 -> roundedHudPlate(graphics, x, y, width, height, 0xFF0038B8, 0xFFF8F9FB);
            case 8 -> roundedHudPlate(graphics, x, y, width, height, 0xFFE08A3C, 0xFF3A2618);
            case 9 -> roundedHudPlate(graphics, x, y, width, height, accent, 0xFF10151C);
            default -> StudioUi.hud(graphics, x, y, width, height, accent);
        }
    }

    private static void roundedHudPlate(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                                       int border, int background) {
        if (width <= 0 || height <= 0) return;
        int radius = Math.min(7, Math.min(width, height) / 2);
        StudioUi.round(graphics, x, y, width, height, radius, border);
        if (width > 2 && height > 2) {
            StudioUi.round(graphics, x + 1, y + 1, width - 2, height - 2, Math.max(0, radius - 1), background);
        }
    }

    private List<Module> getCategoryModules() {
        String query = this.moduleQuery.trim().toLowerCase(java.util.Locale.ROOT);
        int favoriteStamp = this.selectedCategory == Module.Category.FAVORITES ? this.favoriteStamp() : 0;
        String key = this.selectedCategory.name() + '|' + query + '|' + favoriteStamp;
        if (key.equals(this.categoryModulesKey)) {
            return this.categoryModules;
        }
        this.categoryModulesKey = key;
        this.categoryModules.clear();
        if (!query.isEmpty()) {
            for (Module module : ModuleManager.MODULES) {
                if (!ModuleManager.HUD_COMPONENTS.contains(module)
                    && module.getName().toLowerCase(java.util.Locale.ROOT).contains(query)) {
                    this.categoryModules.add(module);
                }
            }
            return this.categoryModules;
        }
        for (Module module : ModuleManager.MODULES) {
            if (ModuleManager.HUD_COMPONENTS.contains(module)) {
                continue;
            }
            if (this.selectedCategory == Module.Category.FAVORITES) {
                if (module.isFavorite()) {
                    this.categoryModules.add(module);
                }
                continue;
            }
            if (this.selectedCategory == Module.Category.VISUAL && module == ModuleManager.VISUALS_GROUP) {
                continue;
            }
            if (module.getCategory() == this.selectedCategory) {
                this.categoryModules.add(module);
            }
        }
        return this.categoryModules;
    }

    /** Cheap fingerprint of favorite membership so the cached list refreshes when stars change. */
    private int favoriteStamp() {
        int stamp = 0;
        for (Module module : ModuleManager.MODULES) {
            if (module.isFavorite()) {
                stamp = stamp * 31 + System.identityHashCode(module);
            }
        }
        return stamp;
    }

    /** Drops the module-list cache (call after toggles that change category membership). */
    private void invalidateCategoryModules() {
        this.categoryModulesKey = "\0";
    }

    private void rebuildCommandWidget() {
        this.clearWidgets();
        this.commandField = null;
        this.init();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.closing) {
            return true;
        }
        this.uiCue = 0;
        boolean handled = this.onGuiClick(this.toLayout(event), doubleClick);
        if (handled && !this.closing) {
            switch (this.uiCue) {
                case 1 -> GuiSounds.success();
                case 2 -> GuiSounds.pop();
                case 3 -> GuiSounds.snap();
                case 4 -> GuiSounds.ding();
                case 5 -> {
                }
                default -> GuiSounds.click();
            }
        }
        return handled;
    }

    private void showModuleSettings(int index) {
        desk=null;
        this.selectedModule = index;
        this.viewingSettings = true;
        this.hudWidgetPage = null;
        this.uiCue = 2;
        this.settingsScroll = 0;
        this.settingsScrollVisual = 0.0F;
        this.settingsBlend = 0.0F;
        this.layoutCenter();
        this.placeColorWheel();
        this.waitingForKey = false;
        this.loadSelectedTypeColor();
        this.rebuildCommandWidget();
    }

    private void toggleModule(Module module) {
        module.toggle();
        this.uiCue = 5;
    }

    private boolean onGuiClick(MouseButtonEvent event, boolean doubleClick) {
        if (this.waitingForKey && event.button() >= GLFW.GLFW_MOUSE_BUTTON_4) {
            Module target = this.bindingModule != null ? this.bindingModule : this.getSelectedModule();
            if (target instanceof RecorderModule recorder && this.recorderBind == 2) {
                recorder.setPauseKey(Module.mouseBind(event.button()));
            } else if (target instanceof WaypointModule && this.recorderBind == 3) {
                ModuleManager.WAYPOINTS.setAddKey(Module.mouseBind(event.button()));
            } else if (target != null) {
                target.setKeyCode(Module.mouseBind(event.button()));
            }
            this.waitingForKey = false;
            this.recorderBind = 0;
            this.bindingModule = null;
            return true;
        }
        if (this.moduleSearch != null && this.moduleSearch.visible && this.moduleSearch.isMouseOver(event.x(), event.y())) {
            return super.mouseClicked(event, doubleClick);
        }

        if (this.viewingSettings && this.getSelectedModule() instanceof PerformanceModule performance) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT
                && inside(event.x(), event.y(), left, this.panelY + 96, width, 21)) {
                performance.toggleOptimize();
                return true;
            }
            if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT
                && inside(event.x(), event.y(), left, this.panelY + 122, width, 21)) {
                performance.toggleStats();
                return true;
            }
            if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT
                && inside(event.x(), event.y(), left, this.panelY + 148, width, 21)) {
                performance.toggleCull();
                return true;
            }
            if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT
                && inside(event.x(), event.y(), left, this.panelY + 174, width, 21)) {
                performance.cycleBudget();
                return true;
            }
        }
        if (this.viewingSettings && this.getSelectedModule() instanceof StaffListModule staff) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT
                && inside(event.x(), event.y(), left, this.panelY + 96, width, 21)) {
                staff.toggleChatAlerts();
                return true;
            }
        }
        if (this.viewingSettings && this.getSelectedModule() instanceof AntiVanishModule vanish) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT
                && inside(event.x(), event.y(), left, this.panelY + 96, width, 21)) {
                vanish.toggleChatAlerts();
                return true;
            }
        }
        if (this.viewingSettings && this.getSelectedModule() instanceof InventoryAlertsModule alerts) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT
                && inside(event.x(), event.y(), left, this.panelY + 96, width, 21)) {
                alerts.toggleFullAlert();
                return true;
            }
            if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT
                && inside(event.x(), event.y(), left, this.panelY + 122, width, 21)) {
                alerts.toggleLowAlert();
                return true;
            }
            if (inside(event.x(), event.y(), this.fullbrightSliderX - 5, this.panelY + 170,
                this.fullbrightSliderWidth + 10, 18)) {
                this.draggingSlider = 27;
                this.updateDraggingSlider(event.x());
                return true;
            }
        }
        if (this.viewingSettings && this.getSelectedModule() instanceof CpsTesterModule cps) {
            int left = this.contentX + 12, width = this.contentWidth - 24;
            int gap = 10, half = (width - gap) / 2, tabGap = 6, tabWidth = (width - 2 * tabGap) / 3;
            if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT && event.y() >= this.panelY + 111 && event.y() < this.panelY + 131) {
                for (int i = 0; i < 3; i++) {
                    if (inside(event.x(), event.y(), left + i * (tabWidth + tabGap), this.panelY + 111, tabWidth, 20)) {
                        cps.setDurationSeconds(new int[]{5, 10, 60}[i]);
                        return true;
                    }
                }
            }
            int boxY = this.panelY + 141;
            if (inside(event.x(), event.y(), left, boxY, half, 96)) {
                if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                    cps.recordClick(true);
                    this.spawnCpsClickEffect((float) event.x(), (float) event.y());
                }
                return true;
            }
            if (inside(event.x(), event.y(), left + half + gap, boxY, width - half - gap, 96)) {
                if (event.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                    cps.recordClick(false);
                    this.spawnCpsClickEffect((float) event.x(), (float) event.y());
                }
                return true;
            }
            if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT
                && inside(event.x(), event.y(), left, this.panelY + 270, width, 20)) {
                cps.reset();
                return true;
            }
        }
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT
            && ClientPreferences.friendsEnabled()
            && inside(event.x(), event.y(), this.footerX(3), this.macrosY, this.footerWidth(), 20)) {
            this.minecraft.gui.setScreen(new FriendsScreen(this));
            return true;
        }
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT
            && inside(event.x(), event.y(), this.footerX(2), this.macrosY, this.footerWidth(), 20)) {
            this.selectedCategory = Module.Category.SETTINGS;
            this.viewingSettings = false;
            this.hudWidgetPage = null;
            this.namingProfile = false;
            this.settingsScroll = 0;
            this.settingsScrollVisual = 0.0F;
            this.layoutCenter();
            return true;
        }
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT
            && inside(event.x(), event.y(), this.footerX(1), this.macrosY, this.footerWidth(), 20)) {
            this.minecraft.gui.setScreen(new MediaLibraryScreen(this));
            return true;
        }
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT
            && inside(event.x(), event.y(), this.footerX(0), this.macrosY, this.footerWidth(), 20)) {
            this.minecraft.gui.setScreen(new MacroLibraryScreen(this));
            return true;
        }
        if (viewingSettings && desk!=null && desk.page==ClientStudio.pages.get(getSelectedModule())
            && inside(event.x(),event.y(),deskX,deskY,deskW,deskH)) {
            desk.mouseClicked(event,doubleClick);
            return true;
        }
        if (!this.viewingSettings && event.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            int index = this.moduleIndexAt(event.x(), event.y());
            if (index >= 0) {
                showModuleSettings(index);
                return true;
            }
        }
        if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return super.mouseClicked(event, doubleClick);
        }
        if (inside(event.x(), event.y(), this.closeX, this.closeY, 21, 21)) {
            this.onClose();
            return true;
        }

        for (int categoryIndex = 0; categoryIndex < CATEGORIES.length; categoryIndex++) {
            int categoryY = this.categoryTop + categoryIndex * this.categoryStep;
            if (inside(event.x(), event.y(), this.sidebarX + 5, categoryY,
                this.sidebarWidth - 10, this.categoryButtonHeight)) {
                boolean changed = this.selectedCategory != CATEGORIES[categoryIndex] || this.viewingSettings;
                this.selectedCategory = CATEGORIES[categoryIndex];
                this.selectedModule = 0;
                this.moduleScroll = 0;
                this.moduleScrollVisual = 0.0F;
                this.waitingForKey = false;
                this.viewingSettings = false;
                this.hudWidgetPage = null;
                this.namingProfile = false;
                if (this.selectedCategory == Module.Category.SETTINGS) {
                    this.settingsScroll = 0;
                    this.settingsScrollVisual = 0.0F;
                }
                this.layoutCenter();
                this.rebuildCommandWidget();
                if (changed) {
                    this.listEpochNanos = System.nanoTime();
                }
                this.uiCue = 3;
                return true;
            }
        }

        if (inside(event.x(), event.y(), this.panelX + this.panelWidth - 105, this.panelY + 9, 65, 21)) {
            guiStyle = (guiStyle + 1) % 10;
            Module.saveSetting("gui_style", Integer.toString(guiStyle));
            Module.saveSetting("gui_hud_style", Boolean.toString(isHudStyle()));
            this.styleSearchField();
            this.uiCue = 3;
            return true;
        }

        if (this.selectedCategory == Module.Category.SETTINGS) {
            if (this.handleSettingsClick(event)) {
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (this.selectedCategory == Module.Category.KEYBOARD) {
            int buttonW = 58;
            int startX = this.moduleX + this.moduleWidth - buttonW * 3 - 22;
            for (int layout = 0; layout < 3; layout++) {
                if (inside(event.x(), event.y(), startX + layout * (buttonW + 4), this.panelY + 54, buttonW, 22)) {
                    this.keyboardLayout = layout;
                    this.keyboardLayoutChangedAt = System.nanoTime();
                    return true;
                }
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (!this.viewingSettings) {
            int index = this.moduleIndexAt(event.x(), event.y());
            if (index >= 0) {
                Module picked = this.getCategoryModules().get(index);
                int columns = this.tileColumns();
                int tileX = this.moduleTileX(index, columns, this.tileWidth());
                int tileY = this.moduleTileY(index, columns);
                if (event.x() <= tileX + 18 && event.y() <= tileY + 16) {
                    picked.toggleFavorite();
                    this.invalidateCategoryModules();
                    this.adjustModuleScroll();
                    return true;
                }
                this.selectedModule = index;
                if (picked==ModuleManager.DISPLAY_STUDIO) ModuleManager.DISPLAY_STUDIO.openFromGui(this);
                else if (ClientStudio.pages.containsKey(picked)) showModuleSettings(index);
                else this.toggleModule(picked);
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (ClientStudio.pages.containsKey(getSelectedModule()) && inside(event.x(),event.y(),contentX+contentWidth-98,panelY+53,86,20)) {
            bindingModule=getSelectedModule();
            waitingForKey=true;
            recorderBind=0;
            return true;
        }
        if (inside(event.x(), event.y(), this.contentX + 12, this.panelY + 54, 48, 18)) {
            this.backFromSettings();
            this.uiCue = 2;
            return true;
        }

        Module module = this.getSelectedModule();
        if (module == null) {
            return super.mouseClicked(event, doubleClick);
        }
        if (hasVisualQuickSettings(module)) {
            int left = this.contentX + 12;
            int width = Math.max(1, this.contentWidth - 24);
            int half = Math.max(1, (width - 4) / 2);
            if (inside(event.x(), event.y(), left, this.panelY + 84, half, 22)) {
                this.toggleModule(module);
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, this.panelY + 84, half, 22)) {
                this.bindingModule = module;
                this.waitingForKey = true;
                return true;
            }
            if (module instanceof WorldMoodModule mood) {
                if (inside(event.x(), event.y(), left, this.panelY + 134, width, 22)) {
                    mood.cycleIntensity();
                    return true;
                }
            } else if (module instanceof RegionMapModule map) {
                if (inside(event.x(), event.y(), left, this.panelY + 134, half, 22)) {
                    map.toggleNumbers();
                    return true;
                }
                if (inside(event.x(), event.y(), left + half + 4, this.panelY + 134, half, 22)) {
                    map.toggleLegend();
                    return true;
                }
                if (inside(event.x(), event.y(), left, this.panelY + 162, width, 22)) {
                    this.minecraft.gui.setScreen(new HudEditorScreen(ModuleManager.HUD, this, true));
                    return true;
                }
            } else if (module instanceof VisualHudWidgets.Widget
                && inside(event.x(), event.y(), left, this.panelY + 134, width, 22)) {
                this.minecraft.gui.setScreen(new HudEditorScreen(ModuleManager.HUD, this));
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }
        if (module instanceof StorageMemoryModule memory) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            if (inside(event.x(), event.y(), this.contentX + this.contentWidth - 62, this.panelY + 55, 52, 23)) {
                this.toggleModule(module);
                return true;
            }
            if (inside(event.x(), event.y(), this.bindButtonX, this.bindButtonY, 82, 23)) {
                this.bindingModule = module;
                this.waitingForKey = true;
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 102, width, 24)) {
                memory.toggleLearning();
                this.uiCue = 3;
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 130, width, 24)) {
                memory.toggleMemoryMode();
                this.uiCue = 3;
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 158, width, 24)) {
                memory.wipe();
                this.uiCue = 3;
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }
        if (module instanceof AutoEatModule autoEat) {
            int left = this.contentX + 12;
            int half = (this.contentWidth - 28) / 2;
            if (inside(event.x(), event.y(), left, this.panelY + 102, half, 24)) {
                autoEat.changeHungerThreshold(event.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? 1 : -1);
                this.uiCue = 3;
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, this.panelY + 102, half, 24)) {
                autoEat.changeHealthThreshold(event.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? 1 : -1);
                this.uiCue = 3;
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }
        if (module instanceof AutoWalkModule autoWalk
            && inside(event.x(), event.y(), this.contentX + 12, this.panelY + 102, this.contentWidth - 24, 24)) {
            autoWalk.toggleSprint();
            this.uiCue = 3;
            return true;
        }
        if (module instanceof VisualsGroupModule) {
            int right = this.contentX + this.contentWidth - 12;
            if (inside(event.x(), event.y(), right - 57, this.panelY + 85, 45, 20)) {
                this.toggleModule(ModuleManager.ZOOM);
                return true;
            }
            if (inside(event.x(), event.y(), right - 126, this.panelY + 85, 62, 20)) {
                this.bindingModule = ModuleManager.ZOOM;
                this.waitingForKey = true;
                return true;
            }
            for (int option = 0; option < 3; option++) {
                int y = this.panelY + 174 + option * 22;
                if (inside(event.x(), event.y(), this.contentX + 12, y,
                    this.contentWidth - 24, 19)) {
                    this.toggleAppleOption(ModuleManager.APPLE_SKIN, option);
                    return true;
                }
            }
            if (inside(event.x(), event.y(), right - 57, this.panelY + 247, 45, 20)) {
                this.toggleModule(ModuleManager.TUNG_PACK);
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }
        if (!(module instanceof HudModule) && !(module instanceof VisualOptions)
            && inside(event.x(), event.y(), this.bindButtonX, this.bindButtonY, 82, 23)) {
            this.bindingModule = module;
            this.waitingForKey = true;
            return true;
        }
        int toggleX = this.contentX + this.contentWidth - 62;
        if (!(module instanceof HudModule) && !(module instanceof VisualOptions)
            && inside(event.x(), event.y(), toggleX, this.panelY + 55, 52, 23)) {
            this.toggleModule(module);
            return true;
        }
        this.snapEditBox();
        if (this.commandField != null && this.commandField.visible
            && this.commandField.isMouseOver(event.x(), event.y())) {
            this.draggingEditBox = true;
            return super.mouseClicked(event, doubleClick);
        }
        this.draggingEditBox = false;
        MouseButtonEvent pointer = event;
        if (event.y() >= this.panelY + 84) {
            event = new MouseButtonEvent(event.x(), event.y() + this.scrollOffset(), event.buttonInfo());
        }

        if (module instanceof VisualOptions visuals) {
            return pointer.y() >= this.panelY + 84 && pointer.y() < this.settingsBottom(module)
                && this.clickVisualOptions(event, module, visuals);
        }

        if (module instanceof ShieldBreakerModule shield) {
            int left = this.contentX + 12, width = this.contentWidth - 24;
            if (inside(event.x(), event.y(), left, this.panelY + 94, width, 21)) { shield.cycleMode(); return true; }
            if (inside(event.x(), event.y(), left, this.panelY + 120, width, 21)) { shield.toggleSwitchBack(); return true; }
            int[] ys = {176, 220, 264};
            for (int i = 0; i < ys.length; i++) if (inside(event.x(), event.y(), left - 5, this.panelY + ys[i] - 7, width + 10, 18)) {
                this.draggingSlider = 46 + i; this.updateDraggingSlider(event.x()); return true;
            }
        }
        if (module instanceof AutoJumpModule autoJump) {
            int left = this.contentX + 12, width = this.contentWidth - 24;
            if (inside(event.x(), event.y(), left, this.panelY + 96, width, 22)) { autoJump.toggleMode(); return true; }
            if (inside(event.x(), event.y(), left, this.panelY + 124, width, 22)) { autoJump.cycleJumpIf(); return true; }
            if (inside(event.x(), event.y(), left - 5, this.panelY + 176, width + 10, 18)) {
                this.draggingSlider = 49; this.updateDraggingSlider(event.x()); return true;
            }
        }
        if (module instanceof AnchorMacroModule anchorMacro) {
            int left = this.contentX + 12, width = this.contentWidth - 24;
            if (inside(event.x(), event.y(), left, this.panelY + 96, width, 22)) { anchorMacro.cycleMode(); return true; }
            if (inside(event.x(), event.y(), left, this.panelY + 122, width, 22)) { anchorMacro.toggleSafeAnchor(); return true; }
            if (inside(event.x(), event.y(), left, this.panelY + 148, width, 22)) { anchorMacro.cycleIfUnguarded(); return true; }
            if (inside(event.x(), event.y(), left, this.panelY + 174, width, 22)) { anchorMacro.toggleSwitchBack(); return true; }
            if (inside(event.x(), event.y(), left, this.panelY + 200, width, 22)) { anchorMacro.toggleProtectLoot(); return true; }
            if (inside(event.x(), event.y(), left - 5, this.panelY + 237, width + 10, 18)) {
                this.draggingSlider = 51; this.updateDraggingSlider(event.x()); return true;
            }
        }
        if (module instanceof CrystalMacroModule crystalMacro) {
            int left = this.contentX + 12, width = this.contentWidth - 24;
            int half = (width - 6) / 2;
            if (inside(event.x(), event.y(), left, this.panelY + 96, half, 22)) { crystalMacro.toggleAutoObsidian(); return true; }
            if (inside(event.x(), event.y(), left + half + 6, this.panelY + 96, half, 22)) { crystalMacro.toggleSwitchBack(); return true; }
            if (inside(event.x(), event.y(), left, this.panelY + 122, half, 22)) { crystalMacro.toggleHumanPace(); return true; }
            if (inside(event.x(), event.y(), left - 5, this.panelY + 167, width + 10, 18)) {
                this.draggingSlider = 52; this.updateDraggingSlider(event.x()); return true;
            }
            if (inside(event.x(), event.y(), left - 5, this.panelY + 202, width + 10, 18)) { this.draggingSlider = 53; this.updateDraggingSlider(event.x()); return true; }
            if (inside(event.x(), event.y(), left - 5, this.panelY + 237, half + 5, 18)) { this.fullbrightSliderX = left; this.fullbrightSliderWidth = half; this.draggingSlider = 54; this.updateDraggingSlider(event.x()); return true; }
            if (inside(event.x(), event.y(), left + half + 6, this.panelY + 237, half + 5, 18)) { this.fullbrightSliderX = left + half + 6; this.fullbrightSliderWidth = half; this.draggingSlider = 55; this.updateDraggingSlider(event.x()); return true; }
        }
        if (module instanceof BlockOverlayModule overlay && this.clickBlockOverlay(event, overlay)) {
            return true;
        }
        if (module instanceof BreadcrumbsModule breadcrumbs) {
            if (this.inColorWheel(event.x(), event.y())) {
                this.draggingWheel = true;
                this.updateWheel(event.x(), event.y(), null);
                return true;
            }
            int right = this.wheelX + this.wheelSize + 18;
            int rightWidth = Math.max(64, this.contentX + this.contentWidth - 12 - right);
            if (inside(event.x(), event.y(), right - 5, this.panelY + 133,
                this.fullbrightSliderWidth + 10, 18)) {
                this.draggingSlider = 25;
                this.updateDraggingSlider(event.x());
                return true;
            }
            if (inside(event.x(), event.y(), right, this.panelY + 159, rightWidth, 20)) {
                if (breadcrumbs.cosmeticTrail()) breadcrumbs.nextLifetime();
                else breadcrumbs.toggleSaveTrail();
                return true;
            }
            if (inside(event.x(), event.y(), right, this.panelY + 183, rightWidth, 20)) {
                breadcrumbs.clearCurrentTrail();
                return true;
            }
            if (inside(event.x(), event.y(), this.contentX + 12, this.panelY + 219, this.contentWidth - 24, 22)) {
                breadcrumbs.nextLook();
                return true;
            }
            return super.mouseClicked(pointer, doubleClick);
        }

        if (module instanceof NoRenderModule noRender) {
            NoRenderModule.Feature[] features = NoRenderModule.features();
            int pageSize = 14;
            int left = this.contentX + 12;
            int gap = 4;
            int colWidth = (this.contentWidth - 28 - gap) / 2;
            int startY = this.panelY + 98;
            for (int i = 0; i < pageSize; i++) {
                int index = this.noRenderPage * pageSize + i;
                if (index >= features.length) break;
                int col = i / 7;
                int row = i % 7;
                int x = left + col * (colWidth + gap);
                int y = startY + row * 23;
                if (inside(event.x(), event.y(), x, y, colWidth, 20)) {
                    noRender.toggle(features[index]);
                    return true;
                }
            }
            int pages = (features.length + pageSize - 1) / pageSize;
            if (inside(event.x(), event.y(), left, this.panelY + 270, 70, 20)) {
                this.noRenderPage = Math.max(0, this.noRenderPage - 1);
                return true;
            }
            if (inside(event.x(), event.y(), this.contentX + this.contentWidth - 82,
                this.panelY + 270, 70, 20)) {
                this.noRenderPage = Math.min(pages - 1, this.noRenderPage + 1);
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof TextStuffModule textStuff) {
            if (this.handleTextStuffClick(event, textStuff)) {
                return true;
            }
            return super.mouseClicked(pointer, doubleClick);
        }

        if (module instanceof MedalWarnModule medal) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            if (inside(event.x(), event.y(), left, this.panelY + 92, width, 22)) {
                medal.toggleHideVisuals();
                return true;
            }
            return super.mouseClicked(pointer, doubleClick);
        }

        if (module instanceof AntiBotModule antiBot) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            if (inside(event.x(), event.y(), left, this.panelY + 92, width, 22)) {
                antiBot.cycleMode();
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof TeamsModule teams) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            if (inside(event.x(), event.y(), left, this.panelY + 92, width, 20)) {
                teams.toggleNameColor();
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 116, width, 20)) {
                teams.toggleAutoTeams();
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 140, width, 20)) {
                teams.toggleHelmetColor();
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof AutoPotModule autoPot) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            if (inside(event.x(), event.y(), left, this.panelY + 92, width, 20)) {
                autoPot.toggleSlowFalling();
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 116, width, 20)) {
                autoPot.togglePoison();
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 140, width, 20)) {
                autoPot.toggleBadEffects();
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof CrystalAuraModule) {
            if (inside(event.x(), event.y(), this.fullbrightSliderX - 5, this.panelY + 113,
                this.fullbrightSliderWidth + 10, 18)) {
                this.draggingSlider = 14;
                this.updateDraggingSlider(event.x());
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof ScaffoldModule scaffold) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int half = (width - 4) / 2;
            if (inside(event.x(), event.y(), left, this.panelY + 92, half, 20)) {
                scaffold.cycleMode();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, this.panelY + 92, width - half - 4, 20)) {
                scaffold.toggleSwitchBack();
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 116, half, 20)) {
                scaffold.toggleRemoveLimits();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, this.panelY + 116, width - half - 4, 20)) {
                scaffold.toggleAnimation();
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 140, width, 20)) {
                scaffold.cycleBlocksAhead();
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof AutoClickerModule clicker) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int half = (width - 4) / 2;
            if (inside(event.x(), event.y(), left, this.panelY + 92, half, 20)) {
                clicker.cycleMode();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, this.panelY + 92, width - half - 4, 20)) {
                clicker.cycleButton();
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 116, half, 20)) {
                clicker.cycleMin();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, this.panelY + 116, width - half - 4, 20)) {
                clicker.cycleMax();
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof TriggerBotModule trigger) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int half = (width - 4) / 2;
            if (inside(event.x(), event.y(), left, this.panelY + 92, width, 20)) {
                trigger.cycleTarget();
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 116, half, 20)) {
                trigger.toggleCooldown();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, this.panelY + 116, width - half - 4, 20)) {
                trigger.toggleJitter();
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof TriggerBotV2Module trigger) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int half = (width - 4) / 2;
            if (inside(event.x(), event.y(), left, this.panelY + 92, half, 20)) {
                trigger.togglePlayers();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, this.panelY + 92, width - half - 4, 20)) {
                trigger.toggleHostiles();
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 116, half, 20)) {
                trigger.toggleInvisible();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, this.panelY + 116, width - half - 4, 20)) {
                trigger.toggleWeaponsOnly();
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 140, half, 20)) {
                trigger.cycleCritMode();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, this.panelY + 140, width - half - 4, 20)) {
                trigger.toggleHoldAttack();
                return true;
            }
            if (this.aimSliderHit(event.x(), event.y(), this.panelY + 180, false, true)) {
                this.draggingSlider = 40;
                this.updateDraggingSlider(event.x());
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof WTapRecodeModule wtap) {
            if (inside(event.x(), event.y(), this.contentX + 12, this.panelY + 92,
                this.contentWidth - 24, 20)) {
                wtap.cycleMode();
                return true;
            }
            if (this.aimSliderHit(event.x(), event.y(), this.panelY + 132, false, true)) {
                this.draggingSlider = 41;
                this.updateDraggingSlider(event.x());
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof AutoTrapModule trap) {
            if (inside(event.x(), event.y(), this.contentX + 12, this.panelY + 92,
                this.contentWidth - 24, 20)) {
                trap.toggleTop();
                return true;
            }
            if (this.aimSliderHit(event.x(), event.y(), this.panelY + 132, false, true)) {
                this.draggingSlider = 42;
                this.updateDraggingSlider(event.x());
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof AimAssistModule aim) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int half = (width - 4) / 2;
            if (inside(event.x(), event.y(), left, this.panelY + 92, half, 20)) {
                aim.cycleTarget();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, this.panelY + 92, width - half - 4, 20)) {
                aim.cyclePoint();
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 116, half, 20)) {
                aim.cyclePriority();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, this.panelY + 116, width - half - 4, 20)) {
                aim.cycleAxis();
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 140, half, 20)) {
                aim.cycleSmooth();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, this.panelY + 140, width - half - 4, 20)) {
                aim.toggleOnlyWeapon();
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 164, half, 20)) {
                aim.togglePredict();
                return true;
            }
            int speedY = this.panelY + 216;
            if (this.aimSliderHit(event.x(), event.y(), speedY, false, true)) {
                this.draggingSlider = 26;
                this.updateDraggingSlider(event.x());
                return true;
            }
            if (this.aimSliderHit(event.x(), event.y(), speedY + 40, false, true)) {
                this.draggingSlider = 35;
                this.updateDraggingSlider(event.x());
                return true;
            }
            int row = speedY + 80;
            int[] ids = {27, 28, 29, 30, 31, 32, 33, 34};
            for (int index = 0; index < ids.length; index++) {
                int y = row + (index / 2) * 40;
                boolean right = index % 2 == 1;
                if (this.aimSliderHit(event.x(), event.y(), y, right, false)) {
                    this.draggingSlider = ids[index];
                    this.updateDraggingSlider(event.x());
                    return true;
                }
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof AimAssistV2Module aim) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int half = (width - 4) / 2;
            if (inside(event.x(), event.y(), left, this.panelY + 92, half, 20)) {
                aim.toggleWeaponsOnly();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, this.panelY + 92, width - half - 4, 20)) {
                aim.toggleVertical();
                return true;
            }
            int[] sliderY = {this.panelY + 158, this.panelY + 198, this.panelY + 238};
            for (int index = 0; index < sliderY.length; index++) {
                if (this.aimSliderHit(event.x(), event.y(), sliderY[index], false, true)) {
                    this.draggingSlider = 36 + index;
                    this.updateDraggingSlider(event.x());
                    return true;
                }
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof AutoTotemModule totem) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int half = (width - 4) / 2;
            if (inside(event.x(), event.y(), left, this.panelY + 92, half, 20)) {
                totem.cycleMode();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, this.panelY + 92, width - half - 4, 20)) {
                totem.toggleHealth();
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 116, half, 20)) {
                totem.cycleThreshold();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, this.panelY + 116, width - half - 4, 20)) {
                totem.clickHole();
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 140, half, 20)) {
                totem.toggleSwitchBack();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, this.panelY + 140, width - half - 4, 20)) {
                totem.togglePause();
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 164, half, 20)) {
                totem.toggleNoRender();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, this.panelY + 164, width - half - 4, 20)) {
                totem.toggleExplosions();
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 188, half, 20)) {
                totem.toggleFall();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, this.panelY + 188, width - half - 4, 20)) {
                totem.toggleArmor();
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof AutoInventoryTotemModule totem) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int half = (width - 4) / 2;
            if (inside(event.x(), event.y(), left, this.panelY + 92, half, 20)) {
                totem.toggleCloseAfterRefill();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, this.panelY + 92, width - half - 4, 20)) {
                totem.toggleHotbarTotems();
                return true;
            }
            if (this.aimSliderHit(event.x(), event.y(), this.panelY + 132, false, true)) {
                this.draggingSlider = 39;
                this.updateDraggingSlider(event.x());
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof HackerShaderModule hacker) {
            if (inside(event.x(), event.y(), this.contentX + 12, this.panelY + 92, this.contentWidth - 24, 24)) {
                hacker.cycleStyle();
                this.uiCue = 3;
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof EntityEspModule esp) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int third = Math.max(24, (width - 8) / 3);
            for (int kind = 0; kind < 3; kind++) {
                if (inside(event.x(), event.y(), left + kind * (third + 4), this.panelY + 92, third, 22)) {
                    if (this.selectedEntityKind == kind) {
                        esp.toggleKind(kind);
                    } else {
                        this.selectedEntityKind = kind;
                    }
                    this.readSelectedColor();
                    return true;
                }
            }
            if (inside(event.x(), event.y(), left, this.panelY + 120, width, 22)) {
                esp.toggleTracers();
                return true;
            }
            if (this.inColorWheel(event.x(), event.y())) {
                this.draggingWheel = true;
                this.updateWheel(event.x(), event.y(), null);
                return true;
            }
            if (inside(event.x(), event.y(), this.fullbrightSliderX - 5, this.panelY + 160,
                this.fullbrightSliderWidth + 10, 18)) {
                this.draggingSlider = 11;
                this.updateDraggingSlider(event.x());
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof BlockEspModule blocks) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int listWidth = Math.max(120, width / 2 - 8);
            if (this.blockAdding) {
                if (inside(event.x(), event.y(), left, this.panelY + 118, 70, 18)) {
                    this.blockAdding = false;
                    return true;
                }
                java.util.List<net.minecraft.world.level.block.Block> shown = blocks.matching(this.blockQuery);
                int y = this.panelY + 144;
                int drawn = 0;
                for (net.minecraft.world.level.block.Block block : shown) {
                    if (drawn++ > 80) {
                        break;
                    }
                    if (inside(event.x(), event.y(), left, y, width, 16)) {
                        blocks.add(block);
                        this.blockAdding = false;
                        this.blockColorId = BlockEspModule.idOf(block);
                        this.readSelectedColor();
                        return true;
                    }
                    y += 18;
                }
                return super.mouseClicked(event, doubleClick);
            }
            if (inside(event.x(), event.y(), left, this.panelY + 92, listWidth, 20)) {
                this.blockAdding = true;
                this.blockQuery = "";
                if (this.commandField != null) {
                    this.commandField.setValue("");
                    this.commandField.setVisible(true);
                }
                return true;
            }
            java.util.List<net.minecraft.world.level.block.Block> chosen = blocks.selectedBlocks();
            int y = this.panelY + 118;
            for (net.minecraft.world.level.block.Block block : chosen) {
                if (inside(event.x(), event.y(), left, y, listWidth, 18)) {
                    if (event.button() == 1) {
                        this.blockColorId = BlockEspModule.idOf(block);
                        this.readSelectedColor();
                    } else if (BlockEspModule.idOf(block).equals(this.blockColorId)) {
                        blocks.toggle(block);
                        this.blockColorId = "";
                    } else {
                        this.blockColorId = BlockEspModule.idOf(block);
                        this.readSelectedColor();
                    }
                    return true;
                }
                y += 20;
            }
            if (!this.blockColorId.isEmpty()) {
                int right = left + listWidth + 12;
                int rightWidth = Math.max(80, this.contentX + this.contentWidth - 12 - right);
                this.spawnerSliderX = right;
                this.spawnerSliderWidth = rightWidth;
                this.wheelSize = Math.max(48, Math.min(96, rightWidth));
                this.wheelX = right;
                this.wheelY = this.panelY + 176;
                if (this.inColorWheel(event.x(), event.y())) {
                    this.draggingWheel = true;
                    this.updateWheel(event.x(), event.y(), null);
                    return true;
                }
                if (inside(event.x(), event.y(), right - 5, this.panelY + 140, rightWidth + 10, 18)) {
                    this.draggingSlider = 22;
                    this.updateDraggingSlider(event.x());
                    return true;
                }
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof AnchorAuraModule) {
            if (inside(event.x(), event.y(), this.fullbrightSliderX - 5, this.panelY + 116,
                this.fullbrightSliderWidth + 10, 18)) {
                this.draggingSlider = 23;
                this.updateDraggingSlider(event.x());
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof StepModule) {
            if (inside(event.x(), event.y(), this.fullbrightSliderX - 5, this.panelY + 116,
                this.fullbrightSliderWidth + 10, 18)) {
                this.draggingSlider = 24;
                this.updateDraggingSlider(event.x());
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof ItemEspModule items) {
            int left = this.contentX + 12;
            for (int index = 0; index < KillAuraModule.MARKER_COLORS.length; index++) {
                if (inside(event.x(), event.y(), left + index * 22, this.panelY + 118, 16, 16)) {
                    items.setColor(KillAuraModule.MARKER_COLORS[index]);
                    return true;
                }
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof AutoToolModule tool) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int half = (width - 4) / 2;
            if (inside(event.x(), event.y(), left, this.panelY + 92, half, 22)) {
                tool.toggleLegit();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, this.panelY + 92, width - half - 4, 22)) {
                tool.toggleScroll();
                return true;
            }
            if (inside(event.x(), event.y(), this.fullbrightSliderX - 5, this.panelY + 144,
                this.fullbrightSliderWidth + 10, 18)) {
                this.draggingSlider = 21;
                this.updateDraggingSlider(event.x());
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof InventoryMoveModule move) {
            if (inside(event.x(), event.y(), this.contentX + 12, this.panelY + 92, this.contentWidth - 24, 22)) {
                move.toggleLookOnly();
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof ShieldStatusModule shieldStatus) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int half = (width - 4) / 2;
            if (inside(event.x(), event.y(), left, this.panelY + 92, half, 20)) {
                this.minecraft.gui.setScreen(new HudEditorScreen(ModuleManager.HUD, this));
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, this.panelY + 92, width - half - 4, 20)) {
                shieldStatus.toggleHideWithoutShield();
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 116, width, 20)) {
                shieldStatus.toggleShowTarget();
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof KillAuraModule aura) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int colWidth = Math.max(24, (width - 12) / 4);
            for (int option = 0; option < KillAuraModule.OPTION_LABELS.length; option++) {
                int column = option % 4;
                int row = option / 4;
                if (inside(event.x(), event.y(), left + column * (colWidth + 4), this.panelY + 86 + row * 22,
                    colWidth, 20)) {
                    aura.toggleOption(option);
                    return true;
                }
            }
            int cycleY = this.panelY + 154;
            int half = (width - 4) / 2;
            if (inside(event.x(), event.y(), left, cycleY, half, 20)) {
                aura.cycleTargeting();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, cycleY, width - half - 4, 20)) {
                aura.cycleThrowables();
                return true;
            }
            for (int slider = 0; slider < 2; slider++) {
                if (inside(event.x(), event.y(), this.killAuraSliderX(slider == 1) - 5, this.panelY + 186,
                    this.killAuraSliderWidth() + 10, 18)) {
                    this.draggingSlider = 9 + slider;
                    this.updateDraggingSlider(event.x());
                    return true;
                }
            }
            for (int index = 0; index < KillAuraModule.MARKER_COLORS.length; index++) {
                if (inside(event.x(), event.y(), left + index * 22, this.panelY + 244, 16, 16)) {
                    aura.setMarkerColor(KillAuraModule.MARKER_COLORS[index]);
                    return true;
                }
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof HudModule hud) {
            if (pointer.y() < this.panelY + 84 || pointer.y() >= this.settingsBottom(hud)) {
                return super.mouseClicked(pointer, doubleClick);
            }
            int tileWidth = this.hudTileWidth();
            if (inside(event.x(), event.y(), this.hudTileX(0), this.panelY + 87, tileWidth, 22)) {
                this.toggleModule(hud);
                return true;
            }
            if (inside(event.x(), event.y(), this.hudTileX(1), this.panelY + 87, tileWidth, 22)) {
                this.bindingModule = hud;
                this.waitingForKey = true;
                return true;
            }
            if (inside(event.x(), event.y(), this.hudTileX(2), this.panelY + 87, tileWidth, 22)) {
                this.minecraft.gui.setScreen(new HudEditorScreen(hud, this));
                return true;
            }
            for (int slot = 0; slot < HUD_TOGGLE_COUNT; slot++) {
                if (inside(event.x(), event.y(), this.hudTileX(slot), this.hudTileY(slot), tileWidth, 21)) {
                    hud.toggleElement(slot);
                    hud.saveSettings();
                    return true;
                }
            }
            int half = (this.contentWidth - 28) / 2;
            for (int index = 0; index < ModuleManager.HUD_COMPONENTS.size(); index++) {
                int x = this.contentX + 12 + index % 2 * (half + 4);
                int y = this.hudExtrasY() + index / 2 * 24;
                int optionsWidth = this.hudWidgetOptionsWidth(half);
                if (inside(event.x(), event.y(), x, y, half - optionsWidth - 2, 20)) {
                    this.toggleModule(ModuleManager.HUD_COMPONENTS.get(index));
                    return true;
                }
                if (inside(event.x(), event.y(), x + half - optionsWidth, y, optionsWidth, 20)) {
                    this.hudParentScroll = this.scrollOffset();
                    this.hudWidgetPage = ModuleManager.HUD_COMPONENTS.get(index);
                    this.settingsScroll = 0;
                    this.settingsScrollVisual = 0.0F;
                    this.settingsBlend = 0.0F;
                    this.waitingForKey = false;
                    this.uiCue = 2;
                    this.rebuildCommandWidget();
                    return true;
                }
            }
            int crossY = this.hudCrossY();
            if (inside(event.x(), event.y(), this.contentX + 12, crossY, half, 18)) {
                hud.toggleCrosshair();
                return true;
            }
            if (inside(event.x(), event.y(), this.contentX + 16 + half, crossY, half, 18)) {
                hud.cycleCrosshairShape();
                return true;
            }
            if (inside(event.x(), event.y(), this.contentX + 12, crossY + 22, half, 18)) {
                hud.toggleCrosshairOutline();
                return true;
            }
            if (inside(event.x(), event.y(), this.contentX + 20 + half, crossY + 22, this.contentWidth / 2, 18)) {
                int[] colors = {0xFFFFFFFF, 0xFFFF5555, 0xFF55FF55, 0xFF55FFFF, 0xFFFFFF55, 0xFFFF55FF};
                int next = 0;
                for (int colorIndex = 0; colorIndex < colors.length; colorIndex++) {
                    if (colors[colorIndex] == hud.getCrosshairColor()) {
                        next = (colorIndex + 1) % colors.length;
                        break;
                    }
                }
                hud.setCrosshairColor(colors[next]);
                return true;
            }
            if (inside(event.x(), event.y(), this.fullbrightSliderX - 5, crossY + 48, this.fullbrightSliderWidth + 10, 16)) {
                this.draggingSlider = 12;
                this.updateDraggingSlider(event.x());
                return true;
            }
            if (inside(event.x(), event.y(), this.fullbrightSliderX - 5, crossY + 74, this.fullbrightSliderWidth + 10, 16)) {
                this.draggingSlider = 13;
                this.updateDraggingSlider(event.x());
                return true;
            }
            if (inside(event.x(), event.y(), this.contentX + 12, crossY + 100,
                this.contentWidth - 24, 27)) {
                this.saveSelectedSettings();
                this.minecraft.gui.setScreen(new CrosshairEditorScreen(hud, this));
                return true;
            }
            return super.mouseClicked(pointer, doubleClick);
        }

        if (module instanceof AppleSkinModule appleSkin) {
            if (inside(event.x(), event.y(), this.contentX + 12, this.panelY + 119,
                this.contentWidth - 24, 25)) {
                appleSkin.toggleSaturationDisplay();
                return true;
            }
            if (inside(event.x(), event.y(), this.contentX + 12, this.panelY + 151,
                this.contentWidth - 24, 25)) {
                appleSkin.toggleHeldFoodPreview();
                return true;
            }
            if (inside(event.x(), event.y(), this.contentX + 12, this.panelY + 183,
                this.contentWidth - 24, 25)) {
                appleSkin.toggleFoodTooltip();
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof CosmeticsModule cosmetics) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int half = (width - 6) / 2;
            if (inside(event.x(), event.y(), left, this.panelY + 106, half, 22)) {
                cosmetics.toggleCapes();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 6, this.panelY + 106, width - half - 6, 22)) {
                cosmetics.toggleShields();
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 136, 22, 22)) {
                cosmetics.cycleCape(-1);
                return true;
            }
            if (inside(event.x(), event.y(), left + 26, this.panelY + 136, width - 26, 22)) {
                cosmetics.cycleCape(1);
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 164, 22, 22)) {
                cosmetics.cycleShield(-1);
                return true;
            }
            if (inside(event.x(), event.y(), left + 26, this.panelY + 164, width - 26, 22)) {
                cosmetics.cycleShield(1);
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 246, width, 18)) {
                this.settingsScroll = Math.min(179, this.maxSettingsScroll(module));
                return true;
            }
            int hatsY = this.panelY + 268;
            int halfRow = (width - 6) / 2;
            if (inside(event.x(), event.y(), left, hatsY + 38, halfRow, 22)) {
                cosmetics.toggleHats();
                this.uiCue = cosmetics.isHatOptionEnabled() ? 1 : 2;
                return true;
            }
            if (inside(event.x(), event.y(), left + halfRow + 6, hatsY + 38, width - halfRow - 6, 22)) {
                cosmetics.toggleAuras();
                this.uiCue = cosmetics.isAuraOptionEnabled() ? 1 : 2;
                return true;
            }
            if (inside(event.x(), event.y(), left, hatsY + 66, 22, 22)) {
                cosmetics.cycleHat(-1);
                return true;
            }
            if (inside(event.x(), event.y(), left + 26, hatsY + 66, width - 26, 22)) {
                cosmetics.cycleHat(1);
                return true;
            }
            if (inside(event.x(), event.y(), left, hatsY + 94, 22, 22)) {
                cosmetics.cycleAura(-1);
                return true;
            }
            if (inside(event.x(), event.y(), left + 26, hatsY + 94, width - 26, 22)) {
                cosmetics.cycleAura(1);
                return true;
            }
            if (inside(event.x(), event.y(), left, hatsY + 163, width, 22)) {
                cosmetics.cycleHatTint();
                return true;
            }
            if (inside(event.x(), event.y(), left, hatsY + 191, width, 22)) {
                cosmetics.cycleAuraTint();
                return true;
            }
            if (inside(event.x(), event.y(), left, hatsY + 219, width, 22)) {
                cosmetics.cycleMotion();
                return true;
            }
            if (inside(event.x(), event.y(), left, hatsY + 247, width, 22)) {
                cosmetics.cycleCompanion();
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof FreecamModule freecam) {
            if (inside(event.x(), event.y(), this.fullbrightSliderX - 5, this.panelY + 125,
                this.fullbrightSliderWidth + 10, 18)) {
                this.draggingSlider = 6;
                this.updateDraggingSlider(event.x());
                return true;
            }
            int left = this.contentX + 12;
            int gap = 4;
            int half = Math.max(1, (this.contentWidth - 28) / 2);
            int right = left + half + gap;
            int y = this.panelY + 181;
            if (inside(event.x(), event.y(), left, y, half, 20)) freecam.toggleStaticView();
            else if (inside(event.x(), event.y(), right, y, half, 20)) freecam.toggleReloadChunks();
            else if (inside(event.x(), event.y(), left, y + 23, half, 20)) freecam.toggleRenderHands();
            else if (inside(event.x(), event.y(), right, y + 23, half, 20)) freecam.toggleStaySneaking();
            else if (inside(event.x(), event.y(), left, y + 46, half, 20)) freecam.toggleOnDamage();
            else if (inside(event.x(), event.y(), right, y + 46, half, 20)) freecam.toggleOnDeath();
            else if (inside(event.x(), event.y(), left, y + 69, this.contentWidth - 24, 20)) freecam.toggleOnLog();
            else return super.mouseClicked(event, doubleClick);
            return true;
        }

        if (module instanceof FreeLookModule freeLook) {
            if (inside(event.x(), event.y(), this.contentX + 12, this.panelY + 113,
                this.contentWidth - 24, 22)) {
                freeLook.setToggleMode(!freeLook.isToggleMode());
                return true;
            }
            if (inside(event.x(), event.y(), this.contentX + 12, this.panelY + 163,
                this.contentWidth - 24, 22)) {
                freeLook.cyclePerspective();
                return true;
            }
            if (inside(event.x(), event.y(), this.fullbrightSliderX - 5, this.panelY + 222,
                this.fullbrightSliderWidth + 10, 18)) {
                this.draggingSlider = 8;
                this.updateDraggingSlider(event.x());
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof KeyToCommandModule) {
            return super.mouseClicked(pointer, doubleClick);
        }

        if (module instanceof ZoomModule) {
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof KillEffectModule effect) {
            if (inside(event.x(), event.y(), this.contentX + 12, this.panelY + 99, this.contentWidth - 24, 22)) {
                effect.cycleDesign(event.x() < this.contentX + this.contentWidth / 2.0 ? -1 : 1);
                return true;
            }
            if (inside(event.x(), event.y(), this.contentX + 12, this.panelY + 128, this.contentWidth - 24, 22)) {
                effect.toggleNearby();
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof ElytraSwapModule elytra) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int half = (width - 4) / 2;
            if (inside(event.x(), event.y(), left, this.panelY + 92, width, 22)) {
                elytra.cycleMode();
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 118, half, 22)) {
                elytra.togglePlayers();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, this.panelY + 118, width - half - 4, 22)) {
                elytra.toggleHostiles();
                return true;
            }
            if (inside(event.x(), event.y(), this.fullbrightSliderX - 5, this.panelY + 176,
                this.fullbrightSliderWidth + 10, 20)) {
                this.draggingSlider = 20;
                this.updateDraggingSlider(event.x());
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof MaceSwapModule) {
            if (inside(event.x(), event.y(), this.fullbrightSliderX - 5, this.panelY + 132,
                this.fullbrightSliderWidth + 10, 20)) {
                this.draggingSlider = 19;
                this.updateDraggingSlider(event.x());
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof WaypointModule) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            if (inside(event.x(), event.y(), left, this.panelY + 92, width - 90, 20)) {
                WaypointModule.openCreator(this);
                return true;
            }
            if (inside(event.x(), event.y(), left + width - 86, this.panelY + 92, 86, 20)) {
                this.bindingModule = module;
                this.recorderBind = 3;
                this.waitingForKey = true;
                return true;
            }
            java.util.List<WaypointModule.Marker> markers = WaypointModule.markers();
            int rowY = this.panelY + 146;
            for (int index = 0; index < markers.size(); index++) {
                if (inside(event.x(), event.y(), left, rowY, width, 18)) {
                    this.waypointPick = index;
                    this.rebuildCommandWidget();
                    return true;
                }
                rowY += 20;
            }
            if (markers.isEmpty()) {
                return super.mouseClicked(event, doubleClick);
            }
            WaypointModule.Marker picked = markers.get(Math.max(0, Math.min(this.waypointPick, markers.size() - 1)));
            int tools = rowY + 8;
            int half = (width - 4) / 2;
            if (inside(event.x(), event.y(), left, tools, half, 18)) {
                int[] colors = WaypointModule.colors();
                int next = 0;
                for (int index = 0; index < colors.length; index++) {
                    if (colors[index] == picked.color) {
                        next = (index + 1) % colors.length;
                    }
                }
                picked.color = colors[next];
                WaypointModule.save();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, tools, width - half - 4, 18)) {
                picked.global = !picked.global;
                WaypointModule.save();
                return true;
            }
            if (inside(event.x(), event.y(), left, tools + 22, half, 18)) {
                picked.visible = !picked.visible;
                WaypointModule.save();
                return true;
            }
            if (inside(event.x(), event.y(), left + half + 4, tools + 22, width - half - 4, 18)) {
                markers.remove(picked);
                this.waypointPick = Math.min(this.waypointPick, markers.size() - 1);
                WaypointModule.save();
                this.rebuildCommandWidget();
                return true;
            }
            if (inside(event.x(), event.y(), left, tools + 44, 36, 18)) {
                picked.x--;
            } else if (inside(event.x(), event.y(), left + 40, tools + 44, 36, 18)) {
                picked.x++;
            } else if (inside(event.x(), event.y(), left + 80, tools + 44, 36, 18)) {
                picked.y--;
            } else if (inside(event.x(), event.y(), left + 120, tools + 44, 36, 18)) {
                picked.y++;
            } else if (inside(event.x(), event.y(), left + 160, tools + 44, 36, 18)) {
                picked.z--;
            } else if (inside(event.x(), event.y(), left + 200, tools + 44, 36, 18)) {
                picked.z++;
            } else if (inside(event.x(), event.y(), left, tools + 66, width, 18)) {
                WaypointModule.teleport(picked);
                this.onClose();
                return true;
            } else {
                return super.mouseClicked(event, doubleClick);
            }
            WaypointModule.save();
            return true;
        }

        if (module instanceof RecorderModule recorder) {
            int left = this.contentX + 12;
            int width = this.contentWidth - 24;
            int bindW = 86;
            int actionW = Math.max(40, width - bindW - 4);
            if (inside(event.x(), event.y(), left, this.panelY + 112, actionW, 22)) {
                recorder.runKeyAction();
                return true;
            }
            if (inside(event.x(), event.y(), left + actionW + 4, this.panelY + 112, bindW, 22)) {
                this.bindingModule = recorder;
                this.recorderBind = 1;
                this.waitingForKey = true;
                return true;
            }
            if (inside(event.x(), event.y(), left, this.panelY + 140, actionW, 22)) {
                recorder.togglePause();
                return true;
            }
            if (inside(event.x(), event.y(), left + actionW + 4, this.panelY + 140, bindW, 22)) {
                this.bindingModule = recorder;
                this.recorderBind = 2;
                this.waitingForKey = true;
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof LibraryModule) {
            if (inside(event.x(), event.y(), this.contentX + 12, this.panelY + 99, this.contentWidth - 24, 22)) {
                this.minecraft.gui.setScreen(new MediaLibraryScreen(this));
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof ToolModule tool) {
            if (inside(event.x(), event.y(), this.bindButtonX, this.bindButtonY, 82, 23)) {
                this.bindingModule = module;
                this.waitingForKey = true;
                return true;
            }
            if (inside(event.x(), event.y(), this.contentX + 12, this.panelY + 102, this.contentWidth - 24, 24)) {
                tool.openFromGui(this);
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof FullbrightModule) {
            if (inside(event.x(), event.y(), this.fullbrightSliderX - 5, this.panelY + 125,
                this.fullbrightSliderWidth + 10, 18)) {
                this.draggingSlider = 2;
                this.updateDraggingSlider(event.x());
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof SpawnerEspModule spawnerEsp) {
            this.placeColorWheel();
            this.spawnerSliderX = this.contentX + 14;
            this.spawnerSliderWidth = Math.max(48, this.wheelX - this.spawnerSliderX - 16);
            if (inside(event.x(), event.y(), this.wheelX, this.wheelY, this.wheelSize, this.wheelSize)) {
                this.draggingWheel = true;
                this.updateWheel(event.x(), event.y(), null);
                return true;
            }
            if (inside(event.x(), event.y(), this.spawnerSliderX, this.panelY + 104, this.spawnerSliderWidth, 22)) {
                spawnerEsp.cycleOutlineColor();
                return true;
            }
            if (inside(event.x(), event.y(), this.contentX + 14, this.panelY + 190, 64, 20)) {
                spawnerEsp.toggleTracers();
                return true;
            }
            if (inside(event.x(), event.y(), this.spawnerSliderX - 5, this.panelY + 146,
                this.spawnerSliderWidth + 10, 18)) {
                this.draggingSlider = 3;
                this.updateDraggingSlider(event.x());
                return true;
            }
            if (inside(event.x(), event.y(), this.spawnerSliderX - 5, this.panelY + 228,
                this.spawnerSliderWidth + 10, 18)) {
                this.draggingSlider = 4;
                this.updateDraggingSlider(event.x());
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (module instanceof StorageEspModule storageEsp) {
            for (int index = 0; index < storageEsp.getStorageTypeCount(); index++) {
                int chipX = this.contentX + 12 + index * (this.typeWidth + 3);
                if (inside(event.x(), event.y(), chipX, this.typeTop, this.typeWidth, this.typeHeight)) {
                    this.selectedStorageType = index;
                    this.readSelectedColor();
                    return true;
                }
            }
            if (this.inColorWheel(event.x(), event.y())) {
                this.draggingWheel = true;
                this.updateWheel(event.x(), event.y(), storageEsp);
                return true;
            }

            int brightnessY = this.wheelY + this.wheelSize / 2 - 17;
            int widthY = this.wheelY + this.wheelSize / 2 + 17;
            if (inside(event.x(), event.y(), this.sliderX - 5, brightnessY - 7, this.sliderWidth + 10, 18)) {
                this.draggingSlider = 0;
                this.updateSlider(event.x(), storageEsp, 0);
                return true;
            }
            if (inside(event.x(), event.y(), this.sliderX - 5, widthY - 7, this.sliderWidth + 10, 18)) {
                this.draggingSlider = 1;
                this.updateSlider(event.x(), storageEsp, 1);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.closing) {
            return true;
        }
        if (this.draggingEditBox) {
            return super.mouseDragged(event, dragX, dragY);
        }
        event = this.toLayout(event);
        if (this.visualDrag != null && event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            this.dragVisualOption(event.x(), event.y() + this.scrollOffset());
            return true;
        }
        if (this.viewingSettings && event.y() >= this.panelY + 84) {
            event = new MouseButtonEvent(event.x(), event.y() + this.scrollOffset(), event.buttonInfo());
        }
        if (this.draggingWheel && (this.getStorageEsp() != null
            || this.getSelectedModule() instanceof SpawnerEspModule
            || this.getSelectedModule() instanceof EntityEspModule
            || this.getSelectedModule() instanceof BlockEspModule
            || this.getSelectedModule() instanceof BlockOverlayModule
            || this.getSelectedModule() instanceof BreadcrumbsModule)) {
            this.updateWheel(event.x(), event.y(), null);
            return true;
        }
        if (this.draggingSlider >= 0) {
            this.updateDraggingSlider(event.x());
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT && this.finishVisualDrag()) {
            return true;
        }
        this.draggingEditBox = false;
        if (this.draggingWheel || this.draggingSlider >= 0) {
            this.draggingWheel = false;
            this.draggingSlider = -1;
            this.saveSelectedSettings();
            return true;
        }
        return super.mouseReleased(event);
    }

    private void markHover(int x, int y, int width, int height) {
        this.hoverSpots.add(new int[] {x, y, width, height});
    }

    private boolean isBlatant(Module module) {
        return module instanceof SurvivalFlyModule
            || module instanceof AntiHungerModule
            || module instanceof InventoryMoveModule;
    }

    private static boolean hasVisualQuickSettings(Module module) {
        return module instanceof WorldMoodModule || module instanceof RegionMapModule || module instanceof VisualHudWidgets.Widget;
    }

    private int moduleIndexAt(double x, double y) {
        if (this.viewingSettings || this.selectedCategory == Module.Category.SETTINGS
            || this.selectedCategory == Module.Category.KEYBOARD
            || !inside(x, y, this.moduleX, this.moduleListY, this.moduleWidth, this.gridBottom() - this.moduleListY)) {
            return -1;
        }
        int columns = this.tileColumns();
        int tileWidth = this.tileWidth();
        int localX = (int) Math.floor(x - this.moduleX - 4);
        int localY = (int) Math.floor(y - this.moduleListY + Math.round(this.moduleScrollVisual));
        if (localX < 0 || localY < 0 || localX % (tileWidth + 4) >= tileWidth || localY % TILE_STEP >= TILE_HEIGHT) {
            return -1;
        }
        int column = localX / (tileWidth + 4);
        int index = localY / TILE_STEP * columns + column;
        return column < columns && index < this.getCategoryModules().size() ? index : -1;
    }

    private int moduleTileX(int index, int columns, int tileWidth) {
        return this.moduleX + 4 + index % columns * (tileWidth + 4);
    }

    private int moduleTileY(int index, int columns) {
        return this.moduleListY + index / columns * TILE_STEP - Math.round(this.moduleScrollVisual);
    }

    @Override
    public void onClose() {
        this.beginClose();
    }

    @Override
    public void tick() {
        if (this.closing && !this.dismissed
            && System.nanoTime() - this.closeAtNanos >= (long) (CLOSE_SECONDS * 1_000_000_000L)) {
            this.dismissed = true;
            this.waitingForKey = false;
            this.saveSelectedSettings();
            super.onClose();
        }
    }

    @Override
    public void removed() {
        this.finishVisualDrag();
        if (!this.closing) {
            GuiSounds.stopOpen();
        }
        BlurManager.clearRequest();
        super.removed();
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (this.namingProfile && this.selectedCategory == Module.Category.SETTINGS
            && event.isAllowedChatCharacter()) {
            String typed = event.codepointAsString();
            if (this.profileName.length() + typed.length() <= 24) {
                this.profileName = ClientProfiles.clean(this.profileName + typed);
                if (this.profileName.isEmpty()) {
                    this.profileName = typed.toLowerCase(java.util.Locale.ROOT);
                }
            }
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.closing) {
            return true;
        }
        if (this.moduleSearch != null && this.moduleSearch.isFocused()) {
            if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
                this.moduleSearch.setFocused(false);
                return true;
            }
            return super.keyPressed(event);
        }
        if (this.namingProfile && this.selectedCategory == Module.Category.SETTINGS) {
            if (event.key() == GLFW.GLFW_KEY_BACKSPACE && !this.profileName.isEmpty()) {
                this.profileName = this.profileName.substring(0, this.profileName.length() - 1);
                return true;
            }
            if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
                this.namingProfile = false;
                return true;
            }
            if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
                this.namingProfile = false;
                return true;
            }
        }
        if (this.waitingForKey) {
            int pressedKey = event.key();
            Module target = this.bindingModule != null ? this.bindingModule : this.getSelectedModule();
            if (pressedKey == GLFW.GLFW_KEY_ESCAPE || event.scancode() == 1) {
                GuiSounds.error();
                if (target instanceof RecorderModule recorder && this.recorderBind == 2) {
                    recorder.setPauseKey(GLFW.GLFW_KEY_UNKNOWN);
                } else if (target instanceof WaypointModule && this.recorderBind == 3) {
                    ModuleManager.WAYPOINTS.setAddKey(GLFW.GLFW_KEY_UNKNOWN);
                } else if (target != null) {
                    target.setKeyCode(GLFW.GLFW_KEY_UNKNOWN);
                }
                this.waitingForKey = false;
                this.recorderBind = 0;
                this.bindingModule = null;
                return true;
            }
            if (pressedKey < 0 || target == null) {
                GuiSounds.error();
                this.waitingForKey = false;
                this.recorderBind = 0;
                this.bindingModule = null;
                return true;
            }
            if (target instanceof RecorderModule recorder && this.recorderBind == 2) {
                recorder.setPauseKey(pressedKey);
            } else if (target instanceof WaypointModule && this.recorderBind == 3) {
                ModuleManager.WAYPOINTS.setAddKey(pressedKey);
            } else {
                target.setKeyCode(pressedKey);
            }
            this.waitingForKey = false;
            this.recorderBind = 0;
            this.bindingModule = null;
            GuiSounds.success();
            return true;
        }
        if (this.commandField != null && this.commandField.isFocused()
            && super.keyPressed(event)) {
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_ESCAPE && this.viewingSettings) {
            this.backFromSettings();
            GuiSounds.pop();
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_ESCAPE || event.key() == GLFW.GLFW_KEY_RIGHT_ALT) {
            this.onClose();
            return true;
        }
        if (!this.viewingSettings && event.key() == GLFW.GLFW_KEY_DOWN && this.selectedModule < this.getCategoryModules().size() - 1) {
            this.selectedModule++;
            this.adjustModuleScroll();
            this.loadSelectedTypeColor();
            this.rebuildCommandWidget();
            GuiSounds.click();
            return true;
        }
        if (!this.viewingSettings && event.key() == GLFW.GLFW_KEY_UP && this.selectedModule > 0) {
            this.selectedModule--;
            this.adjustModuleScroll();
            this.loadSelectedTypeColor();
            this.rebuildCommandWidget();
            GuiSounds.click();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.closing) {
            return true;
        }
        mouseX = this.layoutX(mouseX);
        mouseY = this.layoutY(mouseY);
        if (viewingSettings && desk!=null && desk.page==ClientStudio.pages.get(getSelectedModule()) && inside(mouseX,mouseY,deskX,deskY,deskW,deskH))
            return desk.mouseScrolled(mouseX,mouseY,scrollX,scrollY);
        if (this.selectedCategory == Module.Category.KEYBOARD
            && mouseX >= this.moduleX && mouseX < this.moduleX + this.moduleWidth
            && mouseY >= this.panelY + 82 && mouseY < this.panelY + this.panelHeight - 42) {
            this.keyboardScroll = Math.max(0, Math.min(175, this.keyboardScroll - (int) Math.signum(scrollY) * 38));
            return true;
        }
        if (this.selectedCategory == Module.Category.SETTINGS
            && mouseX >= this.moduleX && mouseX < this.moduleX + this.moduleWidth
            && mouseY >= this.panelY + 50 && mouseY < this.panelY + this.panelHeight) {
            int visible = Math.max(40, this.panelHeight - 80);
            int maxScroll = Math.max(0, this.settingsSpan - visible);
            this.settingsScroll = Math.max(0, Math.min(maxScroll, this.settingsScroll - (int) Math.signum(scrollY) * 24));
            return true;
        }
        if (this.viewingSettings && mouseX >= this.contentX && mouseX < this.contentX + this.contentWidth
            && mouseY >= this.panelY + 84 && mouseY < this.panelY + this.panelHeight) {
            Module module = this.getSelectedModule();
            int maxScroll = module == null ? 0 : this.maxSettingsScroll(module);
            this.settingsScroll = Math.max(0, Math.min(maxScroll, this.settingsScroll - (int) Math.signum(scrollY) * 24));
            this.snapEditBox();
            return true;
        }
        if (this.selectedCategory != Module.Category.SETTINGS && this.selectedCategory != Module.Category.KEYBOARD
            && inside(mouseX, mouseY, this.moduleX, this.moduleListY, this.moduleWidth, this.gridBottom() - this.moduleListY)) {
            int columns = this.tileColumns();
            int count = this.getCategoryModules().size();
            this.moduleScroll = Math.max(0, Math.min(this.maxModuleScroll(count),
                this.moduleScroll - (int) Math.signum(scrollY) * columns));
            int lastVisible = Math.min(count - 1, this.moduleScroll + columns * Math.max(1, this.tileRows()) - 1);
            this.selectedModule = Math.max(this.moduleScroll, Math.min(lastVisible, this.selectedModule));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void updateWheel(double mouseX, double mouseY, StorageEspModule storageEsp) {
        float dx = (float) (mouseX - (this.wheelX + this.wheelSize / 2.0));
        float dy = (float) (mouseY - (this.wheelY + this.wheelSize / 2.0));
        float radius = this.wheelSize / 2.0F;
        float distance = Math.min(1.0F, (float) Math.sqrt(dx * dx + dy * dy) / radius);
        this.hue = (float) ((Math.atan2(dy, dx) / (Math.PI * 2.0) + 1.0) % 1.0);
        this.saturation = distance;
        this.applySelectedColor(storageEsp);
    }

    private void updateSlider(double mouseX, StorageEspModule storageEsp, int slider) {
        float fraction = (float) Math.max(0.0, Math.min(1.0, (mouseX - this.sliderX) / this.sliderWidth));
        if (slider == 0) {
            this.brightness = fraction;
            this.applySelectedColor(storageEsp);
        } else {
            storageEsp.setOutlineWidth(0.5F + fraction * 5.5F);
        }
    }

    private void updateDraggingSlider(double mouseX) {
        float moduleFraction = (float) Math.max(0.0, Math.min(1.0,
            (mouseX - this.fullbrightSliderX) / Math.max(1, this.fullbrightSliderWidth)));
        if (this.draggingSlider == 46 && this.getSelectedModule() instanceof ShieldBreakerModule shield) {
            shield.setRange(1 + Math.round(moduleFraction * 5.0F));
        } else if (this.draggingSlider == 47 && this.getSelectedModule() instanceof ShieldBreakerModule shield) {
            shield.setAttackDelay(1 + Math.round(moduleFraction * 19.0F));
        } else if (this.draggingSlider == 48 && this.getSelectedModule() instanceof ShieldBreakerModule shield) {
            shield.setReturnDelay(1 + Math.round(moduleFraction * 9.0F));
        } else if (this.draggingSlider == 49 && this.getSelectedModule() instanceof AutoJumpModule autoJump) {
            autoJump.setVelocityHeight(moduleFraction * 2.0F);
        } else if (this.draggingSlider == 51 && this.getSelectedModule() instanceof AnchorMacroModule anchorMacro) {
            anchorMacro.setDelayTicks(Math.round(moduleFraction * 5.0F));
        } else if (this.draggingSlider == 52 && this.getSelectedModule() instanceof CrystalMacroModule crystalMacro) {
            crystalMacro.setBreakDelay(Math.round(moduleFraction * 10.0F));
        } else if (this.draggingSlider == 53 && this.getSelectedModule() instanceof CrystalMacroModule crystalMacro) {
            crystalMacro.setPlaceDelay(Math.round(moduleFraction * 10.0F));
        } else if (this.draggingSlider == 54 && this.getSelectedModule() instanceof CrystalMacroModule crystalMacro) {
            crystalMacro.setObsidianDelay(Math.round(moduleFraction * 10.0F));
        } else if (this.draggingSlider == 55 && this.getSelectedModule() instanceof CrystalMacroModule crystalMacro) {
            crystalMacro.setMaxSelfDamage(moduleFraction * 20.0F);
        } else if (this.draggingSlider == 5 && (this.getSelectedModule() instanceof ZoomModule
            || this.getSelectedModule() instanceof VisualsGroupModule)) {
            ZoomModule zoom = ModuleManager.ZOOM;
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.zoomSliderX) / this.zoomSliderWidth));
            zoom.setZoomAmount(Math.round(2.0F + fraction * 14.0F));
        } else if (this.draggingSlider == 2 && this.getSelectedModule() instanceof FullbrightModule fullbright) {
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.fullbrightSliderX) / this.fullbrightSliderWidth));
            fullbright.setBrightnessPercent(Math.round(-100.0F + fraction * 1600.0F));
        } else if (this.draggingSlider == 6 && this.getSelectedModule() instanceof FreecamModule freecam) {
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.fullbrightSliderX) / this.fullbrightSliderWidth));
            freecam.setSpeed(0.1F + fraction * 9.9F);
        } else if (this.draggingSlider == 8
            && this.getSelectedModule() instanceof FreeLookModule freeLook) {
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.fullbrightSliderX) / this.fullbrightSliderWidth));
            freeLook.setMaxYaw(5.0F + fraction * 355.0F);
        } else if ((this.draggingSlider == 3 || this.draggingSlider == 4)
            && this.getSelectedModule() instanceof SpawnerEspModule spawnerEsp) {
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.spawnerSliderX) / this.spawnerSliderWidth));
            if (this.draggingSlider == 3) {
                spawnerEsp.setOutlineWidth(1.0F + fraction * 9.0F);
            } else {
                spawnerEsp.setTracerWidth(0.5F + fraction * 5.5F);
            }
        } else if (this.draggingSlider == 12 && this.getSelectedModule() instanceof HudModule hud) {
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.fullbrightSliderX) / this.fullbrightSliderWidth));
            hud.setCrosshairSize(2 + Math.round(fraction * 14.0F));
        } else if (this.draggingSlider == 13 && this.getSelectedModule() instanceof HudModule hud) {
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.fullbrightSliderX) / this.fullbrightSliderWidth));
            hud.setCrosshairGap(Math.round(fraction * 10.0F));
        } else if (this.draggingSlider == 14 && this.getSelectedModule() instanceof CrystalAuraModule crystal) {
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.fullbrightSliderX) / this.fullbrightSliderWidth));
            crystal.setDelay(Math.round(fraction * 500.0F));
        } else if (this.draggingSlider == 19 && this.getSelectedModule() instanceof MaceSwapModule mace) {
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.fullbrightSliderX) / this.fullbrightSliderWidth));
            mace.setMinFall(0.5F + fraction * 7.5F);
        } else if (this.draggingSlider == 24 && this.getSelectedModule() instanceof StepModule step) {
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.fullbrightSliderX) / this.fullbrightSliderWidth));
            step.setHeight(1.0F + fraction * 2.0F);
        } else if (this.draggingSlider == 25 && this.getSelectedModule() instanceof BreadcrumbsModule breadcrumbs) {
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.fullbrightSliderX) / this.fullbrightSliderWidth));
            breadcrumbs.setThickness(0.5F + fraction * 5.5F);
        } else if (this.draggingSlider == 27 && this.getSelectedModule() instanceof InventoryAlertsModule alerts) {
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.fullbrightSliderX) / this.fullbrightSliderWidth));
            alerts.setLowThreshold(Math.round(1.0F + fraction * 63.0F));
        } else if (this.draggingSlider == 23 && this.getSelectedModule() instanceof AnchorAuraModule anchor) {
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.fullbrightSliderX) / this.fullbrightSliderWidth));
            anchor.setDelay(Math.round(fraction * 8.0F));
        } else if (this.draggingSlider == 22 && this.getSelectedModule() instanceof BlockEspModule blocks
            && !this.blockColorId.isEmpty()) {
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.spawnerSliderX) / this.spawnerSliderWidth));
            blocks.setThickness(this.blockColorId, 0.5F + fraction * 5.5F);
        } else if (this.draggingSlider == 21 && this.getSelectedModule() instanceof AutoToolModule tool) {
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.fullbrightSliderX) / this.fullbrightSliderWidth));
            tool.setDelay(Math.round(fraction * 20.0F));
        } else if (this.draggingSlider == 20 && this.getSelectedModule() instanceof ElytraSwapModule elytra) {
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.fullbrightSliderX) / this.fullbrightSliderWidth));
            elytra.setBlocks(1.0F + fraction * 15.0F);
        } else if (((this.draggingSlider >= 26 && this.draggingSlider <= 34) || this.draggingSlider == 35)
            && this.getSelectedModule() instanceof AimAssistModule aim) {
            boolean full = this.draggingSlider == 26 || this.draggingSlider == 35;
            boolean right = this.draggingSlider == 28 || this.draggingSlider == 30
                || this.draggingSlider == 32 || this.draggingSlider == 34;
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.aimSliderX(right && !full)) / this.aimSliderWidth(full)));
            switch (this.draggingSlider) {
                case 26 -> aim.setSpeed(1 + Math.round(fraction * 99.0F));
                case 27 -> aim.setRange(1.0F + fraction * 7.0F);
                case 28 -> aim.setFov(1 + Math.round(fraction * 179.0F));
                case 29 -> aim.setSafeZone(Math.round(fraction * 100.0F));
                case 30 -> aim.setHurtTime(Math.round(fraction * 10.0F));
                case 31 -> aim.setHorizontal(1 + Math.round(fraction * 99.0F));
                case 32 -> aim.setVertical(1 + Math.round(fraction * 99.0F));
                case 33 -> aim.setDirection(Math.round(fraction * 100.0F));
                case 35 -> aim.setLead(Math.round(fraction * 100.0F));
                default -> aim.setMidpoint(fraction);
            }
        } else if (this.draggingSlider >= 36 && this.draggingSlider <= 38
            && this.getSelectedModule() instanceof AimAssistV2Module aim) {
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.aimSliderX(false)) / this.aimSliderWidth(true)));
            switch (this.draggingSlider) {
                case 36 -> aim.setRange(3.0F + fraction * 3.0F);
                case 37 -> aim.setFov(10.0F + fraction * 170.0F);
                default -> aim.setSpeed(10.0F + fraction * 170.0F);
            }
        } else if (this.draggingSlider == 39
            && this.getSelectedModule() instanceof AutoInventoryTotemModule totem) {
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.aimSliderX(false)) / this.aimSliderWidth(true)));
            totem.setDelayTicks(1 + Math.round(fraction * 9.0F));
        } else if (this.draggingSlider == 40
            && this.getSelectedModule() instanceof TriggerBotV2Module trigger) {
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.aimSliderX(false)) / this.aimSliderWidth(true)));
            trigger.setReaction(Math.round(fraction * 10.0F));
        } else if (this.draggingSlider == 41
            && this.getSelectedModule() instanceof WTapRecodeModule wtap) {
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.aimSliderX(false)) / this.aimSliderWidth(true)));
            wtap.setHoldTicks(1 + Math.round(fraction * 2.0F));
        } else if (this.draggingSlider == 42
            && this.getSelectedModule() instanceof AutoTrapModule trap) {
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.aimSliderX(false)) / this.aimSliderWidth(true)));
            trap.setRange(1.0F + fraction * 5.0F);
        } else if (this.draggingSlider >= 45 && this.draggingSlider <= 53
            && this.getSelectedModule() instanceof BlockOverlayModule overlay) {
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.fullbrightSliderX) / Math.max(1, this.fullbrightSliderWidth)));
            switch (this.draggingSlider) {
                case 45 -> {
                    this.brightness = fraction;
                    this.applySelectedColor(null);
                }
                case 46 -> overlay.previewFillOpacity(Math.round(2 + fraction * 58));
                case 47 -> overlay.previewWidth(1.0F + fraction * 4.0F);
                case 48 -> overlay.previewOutlineOpacity(Math.round(10 + fraction * 90));
                case 49 -> overlay.previewGlowStrength(Math.round(10 + fraction * 90));
                case 50 -> overlay.previewSmoothSpeed(Math.round(4 + fraction * 36));
                case 51 -> overlay.previewFlowSpeed(0.1F + fraction * 1.4F);
                case 52 -> overlay.previewFadeIn(0.05F + fraction * 0.45F);
                default -> overlay.previewFadeOut(0.05F + fraction * 0.55F);
            }
        } else if (this.draggingSlider == 11 && this.getSelectedModule() instanceof EntityEspModule esp) {
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.fullbrightSliderX) / this.fullbrightSliderWidth));
            esp.setRange(8 + Math.round(fraction * 120.0F));
        } else if ((this.draggingSlider == 9 || this.draggingSlider == 10)
            && this.getSelectedModule() instanceof KillAuraModule aura) {
            boolean missSlider = this.draggingSlider == 10;
            float fraction = (float) Math.max(0.0, Math.min(1.0,
                (mouseX - this.killAuraSliderX(missSlider)) / this.killAuraSliderWidth()));
            if (missSlider) {
                aura.setMissChance(1 + Math.round(fraction * 19.0F));
            } else {
                aura.setFov(10.0F + fraction * 350.0F);
            }
        } else if (this.draggingSlider >= 0 && this.getSelectedModule() instanceof StorageEspModule storageEsp) {
            this.updateSlider(mouseX, storageEsp, this.draggingSlider);
        }
    }

    private void saveSelectedSettings() {
        Module selected = this.getSelectedModule();
        if (selected instanceof StorageEspModule storageEsp) {
            storageEsp.saveSettings();
        } else if (selected instanceof SpawnerEspModule spawnerEsp) {
            spawnerEsp.saveSettings();
        } else if (selected instanceof EntityEspModule || selected instanceof BlockEspModule) {
            // Colors are written as they change.
        } else if (selected instanceof FullbrightModule fullbright) {
            fullbright.saveSettings();
        } else if (selected instanceof HudModule hud) {
            hud.saveSettings();
        } else if (selected instanceof ZoomModule zoom) {
            zoom.saveSettings();
        } else if (selected instanceof VisualsGroupModule) {
            ModuleManager.ZOOM.saveSettings();
        } else if (selected instanceof BlockOverlayModule overlay) {
            overlay.saveSettings();
        }
    }

    private void toggleAppleOption(AppleSkinModule appleSkin, int option) {
        switch (option) {
            case 0 -> appleSkin.toggleSaturationDisplay();
            case 1 -> appleSkin.toggleHeldFoodPreview();
            default -> appleSkin.toggleFoodTooltip();
        }
    }

    private void readSelectedColor() {
        int color = -1;
        if (this.getSelectedModule() instanceof SpawnerEspModule spawner) {
            color = spawner.getOutlineColor();
        } else if (this.getSelectedModule() instanceof EntityEspModule entities) {
            color = entities.getColor(this.selectedEntityKind);
        } else if (this.getSelectedModule() instanceof BlockEspModule blocks && !this.blockColorId.isEmpty()) {
            net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.tryParse(this.blockColorId);
            net.minecraft.world.level.block.Block block = id == null ? null : net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(id);
            if (block != null) {
                color = blocks.colorOf(block);
            }
        } else if (this.getSelectedModule() instanceof BreadcrumbsModule breadcrumbs) {
            color = breadcrumbs.getColor();
        } else if (this.getSelectedModule() instanceof BlockOverlayModule overlay) {
            color = this.blockOverlaySecondaryColor ? overlay.secondaryColor() : overlay.primaryColor();
        } else {
            StorageEspModule storageEsp = this.getStorageEsp();
            if (storageEsp != null) {
                color = storageEsp.getColor(this.selectedStorageType);
            }
        }
        if (color >= 0) {
            float[] hsb = Color.RGBtoHSB((color >> 16) & 0xFF, (color >> 8) & 0xFF, color & 0xFF, null);
            this.hue = hsb[0];
            this.saturation = hsb[1];
            this.brightness = hsb[2];
        }
    }

    private void loadSelectedTypeColor() {
        this.selectedStorageType = 0;
        this.readSelectedColor();
    }

    private void applySelectedColor(StorageEspModule storageEsp) {
        int color = Color.HSBtoRGB(this.hue, this.saturation, this.brightness);
        if (this.getSelectedModule() instanceof SpawnerEspModule spawner) {
            spawner.setOutlineColor(color);
            return;
        }
        if (this.getSelectedModule() instanceof EntityEspModule entities) {
            entities.setColor(this.selectedEntityKind, color);
            return;
        }
        if (this.getSelectedModule() instanceof BlockEspModule blocks && !this.blockColorId.isEmpty()) {
            blocks.setColor(this.blockColorId, color);
            return;
        }
        if (this.getSelectedModule() instanceof BreadcrumbsModule breadcrumbs) {
            breadcrumbs.setColor(color);
            return;
        }
        if (this.getSelectedModule() instanceof BlockOverlayModule overlay) {
            if (this.blockOverlaySecondaryColor) {
                overlay.previewSecondaryColor(color);
            } else {
                overlay.previewPrimaryColor(color);
            }
            return;
        }
        if (storageEsp != null) {
            storageEsp.setColor(this.selectedStorageType, color);
        }
    }

    private void adjustModuleScroll() {
        this.adjustModuleScroll(this.getCategoryModules().size());
    }

    private void adjustModuleScroll(int count) {
        int columns = this.tileColumns();
        int visible = Math.max(1, this.tileRows()) * columns;
        this.selectedModule = Math.max(0, Math.min(this.selectedModule, count - 1));
        int selectedRow = this.selectedModule / columns * columns;
        if (this.selectedModule < this.moduleScroll) {
            this.moduleScroll = selectedRow;
        } else if (this.selectedModule >= this.moduleScroll + visible) {
            this.moduleScroll = selectedRow - visible + columns;
        }
        this.moduleScroll = Math.max(0, Math.min(this.moduleScroll, this.maxModuleScroll(count)));
    }

    private Module getSelectedModule() {
        if (this.viewingSettings && this.hudWidgetPage != null) {
            return this.hudWidgetPage;
        }
        List<Module> modules = this.getCategoryModules();
        if (modules.isEmpty()) {
            return null;
        }
        return modules.get(Math.max(0, Math.min(this.selectedModule, modules.size() - 1)));
    }

    private void backFromSettings() {
        this.finishVisualDrag();
        this.waitingForKey = false;
        this.bindingModule = null;
        if (this.hudWidgetPage != null) {
            this.saveSelectedSettings();
            this.hudWidgetPage = null;
            this.settingsScroll = Math.min(this.hudParentScroll, this.maxSettingsScroll(ModuleManager.HUD));
            this.settingsScrollVisual = this.settingsScroll;
        } else {
            this.viewingSettings = false;
            this.settingsScroll = 0;
            this.settingsScrollVisual = 0.0F;
            this.listEpochNanos = System.nanoTime();
            this.layoutCenter();
        }
        this.rebuildCommandWidget();
    }

    private net.minecraft.world.level.block.Block blockFromId(String id) {
        net.minecraft.resources.Identifier parsed = net.minecraft.resources.Identifier.tryParse(id);
        if (parsed == null) {
            return null;
        }
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(parsed);
    }

    private StorageEspModule getStorageEsp() {
        Module module = this.getSelectedModule();
        return module instanceof StorageEspModule storageEsp ? storageEsp : null;
    }

    private boolean inColorWheel(double x, double y) {
        double dx = x - (this.wheelX + this.wheelSize / 2.0);
        double dy = y - (this.wheelY + this.wheelSize / 2.0);
        double radius = this.wheelSize / 2.0;
        return dx * dx + dy * dy <= radius * radius;
    }

    private static boolean inside(double x, double y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }

    private static String onOff(boolean value) {
        return value ? "ON" : "OFF";
    }

    private static String colorHex(int color) {
        return String.format(java.util.Locale.ROOT, "#%06X", color & 0x00FFFFFF);
    }

    /** Option rows and status boxes: thick glass in the CRYSTAL style, a flat rounded fill otherwise. */
    private static void tile(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                             int radius, int color) {
        if (isCrystalStyle()) {
            CrystalGlassRenderer.drawTile(graphics, x, y, width, height, color);
        } else {
            roundedFill(graphics, x, y, width, height, radius, color);
        }
    }

    private static void roundedFill(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                                    int requestedRadius, int color) {
        if (width <= 0 || height <= 0) {
            return;
        }
        if (isHudStyle()) {
            StudioUi.round(graphics, x, y, width, height, requestedRadius, color);
            return;
        }
        if (isRetroStyle() || isCaveStyle()) {
            graphics.fill(x, y, x + width, y + height, color);
            return;
        }
        int radius = Math.min(requestedRadius, Math.min(width / 2, height / 2));
        if (radius <= 1) {
            graphics.fill(x, y, x + width, y + height, color);
            return;
        }
        for (int row = 0; row < radius; row++) {
            int inset = radius - (int) Math.floor(Math.sqrt((double) radius * radius
                - (double) (radius - row) * (radius - row)));
            graphics.fill(x + inset, y + row, x + width - inset, y + row + 1, color);
            graphics.fill(x + inset, y + height - row - 1, x + width - inset, y + height - row, color);
        }
        if (height > radius * 2) {
            graphics.fill(x, y + radius, x + width, y + height - radius, color);
        }
    }
}
