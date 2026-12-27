package com.example.examplemod.client;

import com.example.examplemod.client.render.UiRenderer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import static com.example.examplemod.client.module.ModuleManager.*;

/** Real Fabric client and integrated server. Never packaged in the player JAR. */
public final class LonGameCheck implements FabricClientGameTest {
    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
        System.out.println("LON CHECK PASS  " + label);
    }

    private static void clickMenu(ClientGameTestContext ctx, float x, float y, int button) {
        double[] cursor = ctx.computeOnClient(mc -> {
            var w = mc.getWindow();
            int width = mc.screen.width, height = mc.screen.height;
            float scale = UiRenderer.scale(width, height, ExampleModClient.instance.config.guiScale(), true);
            return new double[]{(width / 2f + (x - Menu.WIDTH / 2f) * scale) * w.getScreenWidth() / width,
                (height / 2f + (y - Menu.HEIGHT / 2f) * scale) * w.getScreenHeight() / height};
        });
        ctx.getInput().setCursorPos(cursor[0], cursor[1]);
        ctx.waitTicks(2);
        ctx.getInput().pressMouse(button);
        ctx.waitTicks(2);
    }

    @Override public void runTest(ClientGameTestContext ctx) {
        check(ctx.computeOnClient(mc->{
            var setting=SWING_V2.setting("Swing mode");
            try {
                for(int style=0;style<18;style++) {
                    setting.set(style);
                    for(var arm:net.minecraft.world.entity.HumanoidArm.values())for(int i=0;i<=16;i++) {
                        var pose=new com.mojang.blaze3d.vertex.PoseStack();
                        SwingStyles.render(pose,arm,i/16f);
                        if(!pose.last().pose().isFinite())return false;
                    }
                }
                return true;
            } finally {setting.set(setting.initial);}
        }),"18 Corz swing transforms on both hands");
        check(AuctionFlip.parse("Buy Now: $1,234.00")==1234 && AuctionFlip.parse("Cost: 250 coins")==250,
                "auction whole coin prices");
        check(AuctionFlip.parse("Price: -1")==-1 && AuctionFlip.parse("Price: 22.50")==-1
                && AuctionFlip.parse("Price: 1,234,567,890")==-1 && AuctionFlip.parse("Price: 1 /pay somebody")==-1
                && !AuctionFlip.auction("Chest"), "reject malformed auctions");
        ctx.waitForScreen(TitleScreen.class);
        var input = ctx.getInput();
        input.resizeWindow(1440, 850);
        ctx.runOnClient(mc -> {
            var config = ExampleModClient.instance.config;
            config.select(0);
            config.resetKit();
            config.resize(100);
            mc.options.pauseOnLostFocus = false;
        });
        ctx.waitTicks(22);
        double[] titleScale=ctx.computeOnClient(mc->new double[]{(double)mc.getWindow().getScreenWidth()/mc.screen.width,(double)mc.getWindow().getScreenHeight()/mc.screen.height});
        input.setCursorPos(45*titleScale[0],18*titleScale[1]);input.pressMouse(0);ctx.waitTicks(3);
        check(ctx.computeOnClient(mc->MenuLayout.isEditing()),"title Edit UI");
        var button=ctx.computeOnClient(mc->mc.screen.children().stream().filter(e->e instanceof net.minecraft.client.gui.components.Button b && b.getWidth()>=180).map(e->(net.minecraft.client.gui.components.Button)e).findFirst().orElseThrow());
        int[] origin=ctx.computeOnClient(mc->new int[]{button.getX(),button.getY()});
        input.setCursorPos((origin[0]+40)*titleScale[0],(origin[1]+10)*titleScale[1]);input.holdMouse(0);ctx.waitTicks(2);
        input.moveCursor(-60*titleScale[0],-32*titleScale[1]);ctx.waitTicks(3);input.releaseMouse(0);
        check(ctx.computeOnClient(mc->button.getX()!=origin[0]),"title drag");
        ctx.takeScreenshot("title-edit");
        input.setCursorPos(110*titleScale[0],18*titleScale[1]);input.pressMouse(0);ctx.waitTicks(3);
        input.setCursorPos(45*titleScale[0],18*titleScale[1]);input.pressMouse(0);ctx.waitTicks(3);
        check(ctx.computeOnClient(mc->!MenuLayout.isEditing()),"title Done");
        try (var world = ctx.worldBuilder().create()) {
            world.getClientWorld().waitForChunksRender();
            ctx.waitFor(mc -> mc.player != null && mc.screen == null && mc.getOverlay() == null);
            ctx.waitTicks(15);
            var server = world.getServer();
            server.runCommand("gamemode survival @p");
            server.runCommand("time set day");
            server.runCommand("weather clear");
            server.runCommand("clear @p");
            server.runCommand("item replace entity @p hotbar.0 with minecraft:diamond_sword");
            server.runCommand("item replace entity @p hotbar.1 with minecraft:ender_pearl 3");
            server.runCommand("item replace entity @p hotbar.2 with minecraft:wind_charge 8");
            server.runCommand("item replace entity @p inventory.0 with minecraft:totem_of_undying");
            server.runCommand("item replace entity @p inventory.1 with minecraft:elytra");
            server.runCommand("item replace entity @p weapon.offhand with minecraft:shield");
            server.runCommand("item replace entity @p armor.head with minecraft:diamond_helmet");
            server.runCommand("item replace entity @p armor.chest with minecraft:diamond_chestplate");
            server.runCommand("item replace entity @p armor.legs with minecraft:diamond_leggings");
            server.runCommand("item replace entity @p armor.feet with minecraft:diamond_boots");
            ctx.waitFor(mc -> mc.player.getOffhandItem().is(Items.SHIELD));
            ctx.waitTicks(20);
            check(ctx.computeOnClient(mc -> ExampleModClient.playing(mc)), "client in playable state");
            input.pressKey(GLFW.GLFW_KEY_RIGHT_ALT);
            ctx.waitForScreen(ClickGuiScreen.class);
            ctx.waitTicks(15);
            ctx.takeScreenshot("clickgui");
            ctx.runOnClient(mc->HUD_STYLE.setting("Style").set(3));
            ctx.waitTicks(8);
            ctx.takeScreenshot("glass-menu");
            ctx.runOnClient(mc->HUD_STYLE.setting("Style").set(0));
            input.resizeWindow(960, 540);
            ctx.waitTicks(12);
            ctx.takeScreenshot("compact");
            input.resizeWindow(1440, 850);
            ctx.waitTicks(8);
            clickMenu(ctx, 503, 147, 0);
            check(ctx.computeOnClient(mc -> AIM_ASSIST.isEnabled()), "ClickGUI switch");
            clickMenu(ctx, 503, 147, 0);
            clickMenu(ctx,74,445,0);
            ctx.waitTicks(10);
            ctx.takeScreenshot("keyboard");
            clickMenu(ctx,799,112,0);ctx.waitTicks(6);
            ctx.takeScreenshot("compact-keyboard");
            clickMenu(ctx, 75, 547, 0);
            ctx.waitForScreen(HudEditorScreen.class);
            ctx.waitTicks(12);
            ctx.takeScreenshot("hud-editor");
            double[] pos = ctx.computeOnClient(mc -> {
                var window = mc.getWindow();
                float scale = UiRenderer.scale(mc.screen.width, mc.screen.height, HUD_STYLE.value("Scale"), false);
                return new double[]{30 * scale * window.getScreenWidth() / mc.screen.width, 32 * scale * window.getScreenHeight() / mc.screen.height};
            });
            input.setCursorPos(pos[0], pos[1]);
            input.holdMouse(0);
            input.moveCursor(200, 170);
            ctx.waitTicks(2);
            input.releaseMouse(0);
            check(ctx.computeOnClient(mc -> ExampleModClient.instance.config.anchor(STATUS) != null), "drag HUD widget");
            ctx.runOnClient(mc -> ExampleModClient.instance.config.resetPositions());
            input.pressKey(GLFW.GLFW_KEY_ESCAPE);
            ctx.waitForScreen(ClickGuiScreen.class);
            ctx.waitTicks(10);
            input.pressKey(GLFW.GLFW_KEY_ESCAPE);
            ctx.waitForScreen(null);
            ctx.runOnClient(mc -> {
                AUTO_TOTEM.setting("Mode").set(1);
                AUTO_TOTEM.setEnabled(true);
                CROSSHAIR.setEnabled(true);
                TRAJECTORY.setEnabled(true);
                ExampleModClient.instance.config.bind(ELYTRA_SWAP, GLFW.GLFW_KEY_J);
            });
            ctx.waitTicks(10);
            check(ctx.computeOnClient(mc -> mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)), "offhand totem");
            ctx.runOnClient(mc -> AUTO_TOTEM.setting("Mode").set(0));
            ctx.waitTicks(20);
            check(ctx.computeOnClient(mc -> mc.player.getOffhandItem().is(Items.SHIELD)), "offhand restored");
            input.pressKey(GLFW.GLFW_KEY_J);
            ctx.waitTicks(6);
            check(ctx.computeOnClient(mc -> mc.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)
                && mc.player.inventoryMenu.getCarried().isEmpty()), "elytra swap with empty cursor");
            input.pressKey(GLFW.GLFW_KEY_J);
            ctx.waitTicks(6);
            check(ctx.computeOnClient(mc -> mc.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE)), "chestplate restored");
            ctx.runOnClient(mc -> {
                mc.player.getInventory().setSelectedSlot(0);
                mc.player.setXRot(20);
            });
            ctx.waitTicks(3);
            input.pressMouse(3);
            check(ctx.computeOnClient(mc -> mc.player.getInventory().getSelectedSlot() == 1), "visible M4 pearl selection");
            ctx.waitTicks(7);
            check(ctx.computeOnClient(mc -> mc.player.getInventory().getSelectedSlot() == 0
                && mc.player.getInventory().getItem(1).getCount() == 2), "pearl thrown and slot restored");
            ctx.waitTicks(35);
            input.pressMouse(3);
            ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(2));
            ctx.waitTicks(5);
            check(ctx.computeOnClient(mc -> mc.player.getInventory().getSelectedSlot() == 2), "manual slot wins");
            ctx.runOnClient(mc -> {
                mc.gui.getChat().clearMessages(false);
                mc.getToastManager().clear();
                mc.player.setXRot(4);
                mc.player.getInventory().setSelectedSlot(1);
                KEYSTROKES.setEnabled(true);
                COORDS.setEnabled(true);
                SHIELD_STATUS.setEnabled(true);
                DURABILITY.setEnabled(true);
                VIEWMODEL.setEnabled(true);
                INVENTORY_ALERTS.setEnabled(true);
                FAST_USE.setEnabled(true);
            });
            ctx.waitTicks(10);
            ctx.takeScreenshot("pvp-hud");
            ctx.runOnClient(mc -> {
                mc.player.getInventory().setSelectedSlot(0);
                mc.player.setYRot(22);
                mc.player.setXRot(5);
                AIM_ASSIST.setting("Hold attack").set(0);
                AIM_ASSIST.setting("Hostile mobs").set(1);
                AIM_ASSIST.setting("Field of view").set(100);
                AIM_ASSIST.setting("Turn speed").set(200);
                AIM_ASSIST.setEnabled(true);
                HIT_SOUND.setEnabled(true);
                FULLBRIGHT.setEnabled(true);
                EFFECTS.setEnabled(true);
            });
            server.runCommand("difficulty normal");
            server.runCommand("effect give @p minecraft:speed 120 1 true");
            server.runCommand("execute at @p run summon minecraft:husk ~ ~ ~2.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b}");
            ctx.waitTicks(32);
            check(ctx.computeOnClient(mc -> Math.abs(mc.player.getYRot()) < 7 && Combat.underCursor(mc) instanceof Monster),
                "visible aim assist faces the hostile target");
            ctx.runOnClient(mc -> {
                AIM_ASSIST.setEnabled(false);
                TRIGGER_BOT.setting("Hostile mobs").set(1);
                TRIGGER_BOT.setEnabled(true);
            });
            ctx.waitTicks(11);
            check(ctx.computeOnClient(mc -> ExampleModClient.instance.combat.combo() > 0
                && ExampleModClient.instance.combat.reach() > 0), "trigger attack and confirmed damage event");
            ctx.runOnClient(mc -> TRIGGER_BOT.setEnabled(false));
            ctx.takeScreenshot("combat-hud");
            server.runCommand("kill @e[type=minecraft:husk]");
            ctx.runOnClient(mc -> {
                DROP_GUARD.setEnabled(true);
                AUTO_SPRINT.setEnabled(true);
            });
            input.pressKey(GLFW.GLFW_KEY_Q);
            ctx.waitTicks(3);
            check(ctx.computeOnClient(mc -> mc.player.getMainHandItem().is(Items.DIAMOND_SWORD)), "drop guard");
            input.holdKey(GLFW.GLFW_KEY_W);
            ctx.waitTicks(10);
            check(ctx.computeOnClient(mc -> mc.player.isSprinting()), "sprint while moving forward");
            input.releaseKey(GLFW.GLFW_KEY_W);
            ctx.waitTicks(4);
            ctx.runOnClient(mc -> AUTO_WALK.setEnabled(true));
            ctx.waitTicks(5);
            check(ctx.computeOnClient(mc -> mc.player.input.keyPresses.forward()), "auto walk");
            input.holdKey(GLFW.GLFW_KEY_S);
            ctx.waitTicks(3);
            check(ctx.computeOnClient(mc -> !mc.player.input.keyPresses.forward()), "auto walk manual override");
            input.releaseKey(GLFW.GLFW_KEY_S);
            ctx.runOnClient(mc -> AUTO_WALK.setEnabled(false));
            server.runCommand("item replace entity @p inventory.5 with minecraft:splash_potion[minecraft:potion_contents={potion:'minecraft:strong_healing'}]");
            ctx.runOnClient(mc -> POT_REFILL.setEnabled(true));
            ctx.waitTicks(9);
            check(ctx.computeOnClient(mc -> InventoryTools.heal(mc.player.getInventory().getItem(8))
                && mc.player.getInventory().getSelectedSlot() == 0), "healing pot refill into empty slot");
            ctx.runOnClient(mc -> {
                POT_REFILL.setEnabled(false);
                AUTO_POT.setting("Health").set(20);
                AUTO_POT.setEnabled(true);
            });
            ctx.waitTicks(32);
            check(ctx.computeOnClient(mc -> mc.player.getInventory().getItem(8).isEmpty()
                && mc.player.getInventory().getSelectedSlot() == 0), "splash and restore hotbar");
            server.runCommand("difficulty peaceful");
            server.runCommand("tp @p 20.5 -60 20.5 0 0");
            server.runCommand("item replace entity @p weapon.offhand with minecraft:air");
            server.runCommand("item replace entity @p inventory.4 with minecraft:totem_of_undying");
            ctx.runOnClient(mc->{AUTO_TOTEM.setEnabled(false);AUTO_SPRINT.setEnabled(false);AUTO_POT.setEnabled(false);INVENTORY_TOTEM.setEnabled(true);});
            ctx.waitTicks(20);
            check(ctx.computeOnClient(mc->mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)&&mc.screen==null),"inventory totem refill");
            server.runCommand("item replace entity @p hotbar.8 with minecraft:air");
            server.runCommand("item replace entity @p inventory.6 with minecraft:totem_of_undying");
            ctx.runOnClient(mc->{
                INVENTORY_TOTEM.setEnabled(false);
                TOTEM_V2.setting("Reserve Slot").set(1);
                TOTEM_V2.setting("Health").set(40);
                TOTEM_V2.setEnabled(true);
            });
            ctx.waitTicks(20);
            check(ctx.computeOnClient(mc->mc.player.getInventory().getItem(8).is(Items.TOTEM_OF_UNDYING)
                    && mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING) && mc.screen==null),"reserve totem in empty hotbar slot");
            ctx.runOnClient(mc->{
                TOTEM_V2.setEnabled(false);
                TOTEM_V2.settings.forEach(s->s.set(s.initial));
                var enemy=new net.minecraft.client.player.RemotePlayer(mc.level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"Practice"));
                enemy.setId(900003);
                enemy.setPos(mc.player.getX(),mc.player.getY(),mc.player.getZ()+2.6);
                mc.level.addEntity(enemy);
                ANTI_BOT.setEnabled(false); AIM_V2.setEnabled(true);
                mc.player.setYRot(16);mc.player.setXRot(0);
            });
            ctx.waitTicks(5);
            check(ctx.computeOnClient(mc->mc.player.getYRot()>14),"aim v2 idle");
            for(int i=0;i<10;i++){ctx.runOnClient(mc->ExampleModClient.instance.combat.follow.noteMouseInput(1,0));ctx.waitTicks(1);}
            check(ctx.computeOnClient(mc->mc.player.getYRot()<14),"aim v2 follows active mouse");
            ctx.runOnClient(mc->{
                AIM_V2.setEnabled(false);
                mc.player.setYRot(22); mc.player.setXRot(0);
                SILENT_AIM.setting("Weapons only").set(0);
                SILENT_AIM.setEnabled(true);
            });
            ctx.waitTicks(8);
            check(ctx.computeOnClient(mc->ExampleModClient.instance.silent.camera()
                    && Math.abs(mc.player.getYRot())<2
                    && Math.abs(mc.gameRenderer.getMainCamera().yRot()-22)<2),"silent turn keeps the view independent");
            ctx.takeScreenshot("silent-cone");
            ctx.runOnClient(mc->SILENT_AIM.setting("Rotation").set(2));
            ctx.waitTicks(8);
            check(ctx.computeOnClient(mc->Math.abs(mc.player.getYRot()-22)<2
                    && Math.abs(ExampleModClient.instance.silent.sendYaw(22))<2),"packet mode releases camera and tracks target");
            check(ctx.computeOnClient(mc->{
                SILENT_AIM.setting("Hit Target").set(0);
                if(ExampleModClient.instance.silent.attack(mc))return false;
                SILENT_AIM.setting("Hit Target").set(1);
                SILENT_AIM.setting("Ready only").set(0);
                return ExampleModClient.instance.silent.attack(mc);
            }),"locked hit respects the switch and reaches the practice target");
            ctx.runOnClient(mc->{
                SILENT_AIM.setting("Rotation").set(3);
                SILENT_AIM.setting("FOV").set(160);
                mc.player.setYRot(64);
            });
            ctx.waitTicks(9);
            check(ctx.computeOnClient(mc->{
                var raw=new net.minecraft.world.entity.player.Input(true,false,false,false,false,false,false);
                var corrected=ExampleModClient.instance.silent.movement(raw);
                return corrected.right() && Math.abs(mc.player.getYRot()-64)<2;
            }),"move fix preserves camera-relative forward movement");
            ctx.runOnClient(mc->SILENT_AIM.setting("Rotation").set(1));
            ctx.waitTicks(9);
            check(ctx.computeOnClient(mc->Math.abs(mc.player.getYRot())<2 && !ExampleModClient.instance.silent.camera()),"body rotation");
            ctx.runOnClient(mc->SILENT_AIM.setting("Activation").set(1));
            ctx.waitTicks(3);
            check(ctx.computeOnClient(mc->!ExampleModClient.instance.silent.locked()),"on-click idle unlock");
            ctx.runOnClient(mc->{SILENT_AIM.setEnabled(false);SILENT_AIM.settings.forEach(s->s.set(s.initial));});
            ctx.runOnClient(mc->{mc.level.removeEntity(900003,net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);AIM_V2.setEnabled(false);});
            server.runCommand("difficulty normal");
            server.runCommand("execute at @p run summon minecraft:husk ~ ~ ~2.4 {NoAI:1b,Silent:1b}");
            ctx.runOnClient(mc->{mc.player.setYRot(0); mc.player.setXRot(4); TRIGGER_V2.setting("Hostile mobs").set(1); TRIGGER_V2.setEnabled(true);});
            ctx.waitTicks(14);
            check(ctx.computeOnClient(mc->ExampleModClient.instance.combat.combo()>0),"trigger v2 hostile hit");
            ctx.runOnClient(mc->TRIGGER_V2.setEnabled(false));
            server.runCommand("kill @e[type=minecraft:husk]");
            server.runCommand("gamemode creative @p");
            server.runCommand("tp @p 40.5 -60 40.5 0 33");
            server.runCommand("item replace entity @p hotbar.3 with minecraft:obsidian 16");
            server.runCommand("item replace entity @p hotbar.4 with minecraft:end_crystal 16");
            ctx.waitTicks(10);
            ctx.runOnClient(mc->{mc.player.getInventory().setSelectedSlot(0);CRYSTAL_MACRO.setEnabled(true);CRYSTAL_MACRO.setting("Break delay").set(6);});
            input.holdMouse(1);
            boolean base=false,placed=false,broken=false;
            for(int i=0;i<35;i++){
                ctx.waitTicks(1);
                int state=ctx.computeOnClient(mc->{
                    boolean exists=!mc.level.getEntitiesOfClass(net.minecraft.world.entity.boss.enderdragon.EndCrystal.class,mc.player.getBoundingBox().inflate(6)).isEmpty();
                    return (exists?2:0)+(mc.level.getBlockState(new net.minecraft.core.BlockPos(40,-60,42)).is(net.minecraft.world.level.block.Blocks.OBSIDIAN)?1:0);
                });
                base|=(state&1)!=0;
                if(placed && state<2){broken=true;break;}
                placed|=state>=2;
            }
            input.releaseMouse(1);ctx.waitTicks(4);
            check(base,"held crystal auto obsidian");
            check(placed,"held crystal placement");
            check(broken,"held crystal break");
            check(ctx.computeOnClient(mc->mc.player.getInventory().getSelectedSlot()==0),"crystal release returns weapon");
            ctx.runOnClient(mc->{
                CRYSTAL_MACRO.setEnabled(false);
                for (var module:java.util.List.of(APPLE,CPS_TEST,STAFF,VANISH,STORAGE,FINDER,TRAILS_V2,ATMOSPHERIC,SWING_V2,FARM,PERFORMANCE,NO_RENDER,BLOCK_OVERLAY,BLOCKS_ESP,ITEM_ESP,STEP))
                    module.setEnabled(true);
                BLOCKS_ESP.setting("Block").set(2);
                FINDER.setting("Beam").set(1);
                FINDER.setting("Tracers").set(1);
                BLOCK_OVERLAY.setting("Color").set(2);
                HUD_STYLE.setting("Style").set(3);
                TRAILS_V2.setting("Mode").set(1);
                ATMOSPHERIC.setting("Effect").set(3);
            });
            server.runCommand("setblock 42 -60 44 minecraft:chest");
            server.runCommand("setblock 39 -60 45 minecraft:spawner");
            ctx.waitTicks(25);
            check(ctx.computeOnClient(mc->mc.player.maxUpStep()>=1),"step height");
            ctx.takeScreenshot("extended-hud");
            ctx.runOnClient(mc->HUD_STYLE.setting("Style").set(0));
            ctx.runOnClient(mc->FREECAM.setEnabled(true));ctx.waitTicks(5);
            check(ctx.computeOnClient(mc->ExampleModClient.instance.view.flying && !mc.options.getCameraType().isFirstPerson()),"free camera engaged");
            ctx.runOnClient(mc->FREECAM.setEnabled(false));ctx.waitTicks(4);
            check(ctx.computeOnClient(mc->!ExampleModClient.instance.view.detached && mc.options.getCameraType().isFirstPerson()),"camera restored");
            server.runCommand("item replace entity @p hotbar.5 with minecraft:wind_charge 12");
            ctx.waitTicks(5);
            ctx.runOnClient(mc->ExampleModClient.instance.hands.request(mc,INSTA_CHARGE));
            boolean charge=false;
            for(int i=0;i<32;i++){
                ctx.waitTicks(1);
                charge |= ctx.computeOnClient(mc->mc.player.getMainHandItem().is(Items.WIND_CHARGE));
                if(ctx.computeOnClient(mc->!ExampleModClient.instance.hands.busy()))break;
            }
            check(charge && ctx.computeOnClient(mc->mc.player.getInventory().getSelectedSlot()==0),"insta charge visible swap and return");
            ctx.waitTicks(30);
            server.runCommand("tp @p 50.5 -60 50.5 0 40");
            server.runCommand("item replace entity @p hotbar.6 with minecraft:stone 16");
            var cell=new net.minecraft.core.BlockPos(50,-60,52);
            ctx.waitTicks(8);
            ctx.runOnClient(mc->{
                mc.player.getInventory().setSelectedSlot(6);
                ExampleModClient.instance.config.bind(BUILDER,GLFW.GLFW_KEY_U);
                ExampleModClient.instance.config.bind(AREA,GLFW.GLFW_KEY_I);
                BUILDER.setting("Length").set(1);
                AREA.setting("Width").set(1);
                AREA.setting("Height").set(1);
            });
            ctx.waitTicks(4);
            check(ctx.computeOnClient(mc->mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit &&
                    hit.getBlockPos().relative(hit.getDirection()).equals(cell) && mc.player.getMainHandItem().is(Items.STONE)),
                    "builder setup and target");
            input.holdKey(GLFW.GLFW_KEY_U);
            ctx.waitTicks(8);
            check(ctx.computeOnClient(mc->BUILDER.isActive()), "builder hold binding");
            input.releaseKey(GLFW.GLFW_KEY_U);
            check(ctx.computeOnClient(mc->mc.level.getBlockState(cell).is(net.minecraft.world.level.block.Blocks.STONE)),
                    "builder places held block");
            ctx.waitTicks(4);
            input.holdKey(GLFW.GLFW_KEY_I);
            ctx.waitTicks(8);
            input.releaseKey(GLFW.GLFW_KEY_I);
            check(ctx.computeOnClient(mc->mc.level.getBlockState(cell).isAir() && mc.player.getInventory().getSelectedSlot()==6),
                    "area miner clears target without changing slots");
            server.runCommand("item replace entity @p hotbar.7 with minecraft:diamond_spear");
            ctx.waitTicks(5);
            ctx.runOnClient(mc->{
                AUTO_SPEAR.setting("Spear Slot").set(8);
                AUTO_SPEAR.setting("Mode").set(1);
                AUTO_SPEAR.setEnabled(true);
            });
            boolean spear=false;
            for(int i=0;i<10;i++) {
                ctx.waitTicks(1);
                spear|=ctx.computeOnClient(mc->mc.player.getInventory().getSelectedSlot()==7);
            }
            check(spear && ctx.computeOnClient(mc->!AUTO_SPEAR.isEnabled() && mc.player.getInventory().getSelectedSlot()==6),
                    "one-shot spear selects visibly and returns");
            ctx.runOnClient(mc->ExampleModClient.instance.notes.open(TIMELINE));
            ctx.waitTicks(8);
            check(ctx.computeOnClient(mc->mc.screen instanceof NotebookScreen),"timeline opens");
            ctx.takeScreenshot("tools");
            ctx.runOnClient(mc->{mc.setScreen(null);ExampleModClient.instance.config.resetKit();});
            server.runCommand("gamemode creative @p");
            server.runCommand("tp @p 60.5 -60 60.5 0 40");
            server.runCommand("item replace entity @p hotbar.0 with minecraft:respawn_anchor 8");
            server.runCommand("item replace entity @p hotbar.1 with minecraft:glowstone 8");
            server.runCommand("item replace entity @p hotbar.2 with minecraft:diamond_sword");
            server.runCommand("item replace entity @p weapon.offhand with minecraft:air");
            ctx.waitTicks(10);
            ctx.runOnClient(mc->{mc.player.getInventory().setSelectedSlot(0);ANCHOR_MACRO.setting("Safe anchor").set(0);ANCHOR_MACRO.setEnabled(true);});
            input.holdMouse(1);
            boolean charged=false,detonated=false;
            for(int i=0;i<35;i++){
                ctx.waitTicks(1);
                int anchorCharge=ctx.computeOnClient(mc->{
                    var block=mc.level.getBlockState(new net.minecraft.core.BlockPos(60,-60,62));
                    return block.is(net.minecraft.world.level.block.Blocks.RESPAWN_ANCHOR)
                        ?block.getValue(net.minecraft.world.level.block.RespawnAnchorBlock.CHARGE):-1;
                });
                if(charged && anchorCharge<0){detonated=true;break;}
                charged|=anchorCharge>0;
            }
            input.releaseMouse(1);ctx.waitTicks(5);
            check(charged,"anchor charge");
            check(detonated,"anchor detonation");
            check(ctx.computeOnClient(mc->mc.player.getInventory().getSelectedSlot()==0),"anchor return");
            ctx.runOnClient(mc->ANCHOR_MACRO.setEnabled(false));
            server.runCommand("tp @p 80.5 -60 80.5 0 0");
            server.runCommand("item replace entity @p hotbar.0 with minecraft:mace");
            server.runCommand("summon minecraft:husk 80.5 -60 82.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b}");
            server.runCommand("gamemode survival @p");
            ctx.waitTicks(12);
            ctx.runOnClient(mc->{AUTO_MACE.setting("Hostile mobs").set(1); AUTO_MACE.setEnabled(true);});
            server.runCommand("tp @p 80.5 -54 80.5 18 52");
            boolean smashed=false;
            for(int i=0;i<31 && !smashed;i++){
                ctx.waitTicks(1);
                smashed=ctx.computeOnClient(mc->mc.level.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class,
                    mc.player.getBoundingBox().inflate(10)).stream().anyMatch(h->h.hurtTime>0 || h.isDeadOrDying()));
            }
            check(smashed,"mace V1 off-center descent");
            ctx.runOnClient(mc->AUTO_MACE.setEnabled(false));
        }
        System.out.println("LON 11 GAME TEST PASSED");
    }
}
