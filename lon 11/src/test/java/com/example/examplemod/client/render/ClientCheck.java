package com.example.examplemod.client.render;

import com.example.examplemod.client.ClientProfiles;
import com.example.examplemod.client.GuiMotion;
import com.example.examplemod.client.Menu;
import com.example.examplemod.client.module.Module;
import com.example.examplemod.client.module.Setting;
import org.lwjgl.glfw.GLFW;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.UUID;

import static com.example.examplemod.client.module.ModuleManager.*;

/** Standalone JVM checks, independent of the game window and the player's actual settings. */
public final class ClientCheck {
    private static int checks;

    public static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
        checks++;
    }

    public static void main(String[] args) throws Exception {
        var file = Files.createTempDirectory(Path.of("."), "profiles-").resolve("lon11.properties");
        ClientProfiles p = new ClientProfiles(file);
        p.load();
        require(p.name().equals("Duel"), "First run profile");
        var ids = new HashSet<String>();
        for (Module module : MODULES) {
            require(ids.add(module.id), "Duplicate module " + module.name);
            require(Module.validKey(module.defaultKey), "Key " + module.name);
            var labels = new HashSet<String>();
            for (Setting s : module.settings) {
                require(labels.add(s.label), "Duplicate setting " + module.name + " / " + s.label);
                s.set(Integer.MIN_VALUE);
                require(s.get() == s.min && !s.display().isBlank(), s.label + " minimum");
                s.set(Integer.MAX_VALUE);
                require(s.get() == s.max && !s.display().isBlank(), s.label + " maximum");
                s.set(s.initial);
            }
        }
        toggle(TRIGGER_BOT);
        toggle(KILL_AURA);
        require(!TRIGGER_BOT.isEnabled() && !AUTO_CLICKER.isEnabled(), "Attack modes");
        toggle(KILL_AURA);
        toggle(ANCHOR_AURA);
        toggle(CRYSTAL_AURA);
        require(!ANCHOR_AURA.isEnabled(), "Placement modes");
        toggle(CRYSTAL_AURA);
        for (Module[] pair : new Module[][] {
                {AUTO_MACE, AUTO_MACE_V2}, {INVENTORY_TOTEM, TOTEM_V2},
                {OPTIMIZER, OPT_V2}, {TRAIL, TRAILS_V2}, {SWING, SWING_V2}, {SPAWNERS, FINDER}
        }) {
            toggle(pair[0]);
            toggle(pair[1]);
            require(!pair[0].isEnabled() && pair[1].isEnabled(), "Version conflict " + pair[1].name);
            toggle(pair[1]);
        }
        p.bind(AIM_ASSIST, GLFW.GLFW_KEY_C);
        require(ZOOM.getKeyCode() == -1, "Bind collision");
        p.bind(AIM_ASSIST, -1);
        p.bind(ZOOM, GLFW.GLFW_KEY_C);
        p.position(TARGET, 1.1f, Float.NaN);
        require(p.anchor(TARGET).x() == 1 && p.anchor(TARGET).y() == 0, "Bounded anchors");
        UUID friend = UUID.randomUUID();
        p.toggleFriend(friend, "Alex");
        p.select(1);
        require(p.anchor(TARGET) == null && p.isFriend(friend), "Independent HUD, global friends");
        p.bind(KEY_PEARL, -1);
        AUTO_TOTEM.setEnabled(true);
        p.setColor(4);
        p.flush();
        p = new ClientProfiles(file);
        p.load();
        require(p.index() == 1 && KEY_PEARL.getKeyCode() == -1 && AUTO_TOTEM.isEnabled() && p.isFriend(friend), "Persistence");
        p.select(0);
        require(!AUTO_TOTEM.isEnabled() && KEY_PEARL.getKeyCode() == Module.mouseBind(3), "Duel defaults");
        require(p.anchor(TARGET).x() == 1, "Anchor round trip");
        p.resetPositions();
        p.toggleFriend(friend, "Alex");
        float a = 0, b = 0;
        for (int i = 0; i < 12; i++) a = GuiMotion.damp(a, 1, 1f / 60, .08f);
        for (int i = 0; i < 48; i++) b = GuiMotion.damp(b, 1, 1f / 240, .08f);
        require(Math.abs(a - b) < .001f, "Motion depends on FPS");
        Atlas atlas = new Atlas();
        require(atlas.importedIcons == 16, "Corz icons and world textures decoded into the UI atlas");
        Canvas c = new Canvas(atlas);
        BufferedImage mask = atlas.takePixels();
        var cross=atlas.icons.get(Icon.CLOSE);
        require((mask.getRGB(cross.x()+24,cross.y()+24)>>>24)>128
                && (mask.getRGB(cross.x()+24,cross.y()+9)>>>24)<80, "Close icon has a transparent background");
        final boolean[] opened = {false};
        Menu menu = new Menu(p, () -> opened[0] = true, () -> {});
        for (int i = 0; i < 20; i++) {
            c.begin(1100, 680, 1);
            menu.draw(c, 0, 0, .016f, 1);
        }
        require(c.quads() > 300 && c.quads() < 4000, "Menu batch size " + c.quads());
        render(c, mask, "menu.png");
        HUD_STYLE.setting("Style").set(3);
        for(int i=0;i<16;i++){c.begin(1100,680,1);menu.draw(c,350,330,.016f,1);}
        render(c,mask,"liquid-glass.png");
        HUD_STYLE.setting("Style").set(0);
        c.begin(1100,680,1);menu.draw(c,0,0,.016f,1);
        float x = (c.width - Menu.WIDTH) / 2, y = (c.height - Menu.HEIGHT) / 2;
        menu.click(x + 507, y + 146, 0);
        require(AIM_ASSIST.isEnabled(), "Toggle click");
        menu.click(x + 751, y + 315, 0);
        menu.drag(x + 906, y + 315);
        menu.release();
        require(AIM_ASSIST.value("Range") == 60, "Slider mapping");
        menu.click(x + 262, y + 146, 2);
        menu.key(GLFW.GLFW_KEY_J, 0);
        require(AIM_ASSIST.getKeyCode() == GLFW.GLFW_KEY_J, "Keyboard bind");
        menu.click(x + 262, y + 146, 2);
        menu.click(x + 262, y + 146, 4);
        require(AIM_ASSIST.getKeyCode() == Module.mouseBind(4), "Mouse bind");
        menu.click(x + 75, y + 547, 0);
        require(opened[0], "HUD editor button");
        menu.key(GLFW.GLFW_KEY_F, GLFW.GLFW_MOD_CONTROL);
        "Auto Totem".chars().forEach(menu::type);
        c.begin(1100, 680, 1);
        menu.draw(c, 0, 0, .05f, 1);
        menu.click(x + 507, y + 146, 0);
        require(AUTO_TOTEM.isEnabled(), "Global search");
        for (int tab = 0; tab < 9; tab++) {
            menu.click(x + 60, y + 120 + 40 * tab + (tab >= 6 ? 45 : 0), 0);
            for (int row = 0; row < 7; row++) {
                c.begin(1100, 680, 1);
                menu.draw(c, 0, 0, .05f, 1);
                menu.click(x + 273, y + 148 + row * 56, 0);
                require(c.quads() > 0, "Empty page");
                for (int j = 0; j < c.quads() * Canvas.STRIDE; j++) if (!Float.isFinite(c.vertices[j])) throw new AssertionError("Nonfinite mesh");
            }
        }
        System.out.printf("Lon 11: %d checks passed, %d registered modules.%n", checks, MODULES.size());
    }

    /** Sample the actual mask, UVs and ordered mesh for a display-independent regression preview. */
    static void render(Canvas c, BufferedImage mask, String file) throws Exception {
        var out = new BufferedImage((int) (c.width * c.density), (int) (c.height * c.density), BufferedImage.TYPE_INT_RGB);
        float[] p = c.vertices;
        for (int q = 0; q < c.count; q++) {
            int i = q * Canvas.STRIDE;
            int x0 = Math.round(p[i] * c.density), x1 = Math.round(p[i + 4] * c.density);
            int y0 = Math.round(p[i + 1] * c.density), y1 = Math.round(p[i + 5] * c.density);
            if (x0 >= x1 || y0 >= y1) continue;
            for (int y = Math.max(0, y0); y < Math.min(y1, out.getHeight()); y++) {
                float fy = (y - y0 + .5f) / (y1 - y0);
                int color = GuiMotion.lerpArgb(c.colors[q * 2], c.colors[q * 2 + 1], fy);
                int v = (int) ((p[i + 9] + (p[i + 11] - p[i + 9]) * fy) * Atlas.HEIGHT);
                for (int x = Math.max(0, x0); x < Math.min(x1, out.getWidth()); x++) {
                    float fx = (x - x0 + .5f) / (x1 - x0);
                    int u = (int) ((p[i + 8] + (p[i + 10] - p[i + 8]) * fx) * Atlas.WIDTH);
                    float blend = (mask.getRGB(u, v) >>> 24) * (color >>> 24) / 65025f;
                    out.setRGB(x, y, GuiMotion.lerpArgb(out.getRGB(x, y), color, blend));
                }
            }
        }
        ImageIO.write(out, "png", Path.of(file).toFile());
    }
}
