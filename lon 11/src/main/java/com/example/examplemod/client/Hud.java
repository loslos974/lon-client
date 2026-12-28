package com.example.examplemod.client;

import com.example.examplemod.client.module.Module;
import com.example.examplemod.client.render.Canvas;
import com.example.examplemod.client.render.Icon;
import com.example.examplemod.client.render.UiRenderer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static com.example.examplemod.client.module.ModuleManager.*;
import static com.example.examplemod.client.render.Canvas.alpha;
import static com.example.examplemod.client.render.Style.*;

/** Tick-owned measurements and an independently scaled, movable PvP overlay. */
public final class Hud {
    private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Icon[] ARMOR_ICONS = {Icon.HELMET, Icon.CHEST, Icon.LEGS, Icon.BOOTS};
    private static final Icon[] ITEMS = {Icon.TOTEM, Icon.PEARL, Icon.GEM, Icon.POT, Icon.APPLE};
    private static final String[] COUNTS = {"Totems", "Pearls", "Crystals", "Potions", "Apples"};
    private static final int[] ITEM_COLORS = {0xffffcf75, 0xff79ebd8, 0xffe0adff, 0xffff889f, 0xffffb85b};
    private static final Icon[] TIMERS = {Icon.SHIELD, Icon.PEARL, Icon.WIND};
    private static final String[] COOLDOWN_LABELS = {"Shield", "Pearl", "Wind"};
    private static final String[] LETTERS = {"W", "A", "S", "D", "LMB", "RMB"};
    private static final int ROW = 24;
    private final ExampleModClient lon;
    private final Trajectory trajectory;
    private final NowPlaying track=new NowPlaying();
    private final GuiMotion.Clock clock = new GuiMotion.Clock();
    private final int[] durability = new int[4], count = new int[5];
    private final ItemStack[] cooldownItems = {new ItemStack(Items.SHIELD), new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.WIND_CHARGE)};
    private final float[] cooldowns = new float[3], keys = new float[6];
    private final long[][] clicks = new long[2][80];
    private final int[] cursor = new int[2];
    private final String[] effects = new String[6], durations = new String[6];
    private final Module[] active = new Module[10];
    private final Module[] shortcuts = new Module[8];
    private final float[] keyGlow = new float[8];
    private int shortcutCount;
    private int effectCount, activeCount, accent, panelBg;
    private String fps = "", ping = "", cps = "0 / 0", reach = "0.00 m", coords = "", speed = "", message = "";
    private String targetName = "", targetInfo = "", targetHealth = "";
    private long noticeStart;
    private float dt, targetFade, targetRatio, healthBar, absorption, hurt;
    private LivingEntity lastTarget;
    private boolean editing;
    private float islandW, islandH, expand;
    private String armorLine="", equipmentLine="", effectLine="", impactLine="", popLine="", recapLine="", deathLine="";
    private static String itemLabel(ItemStack stack) { return stack.isEmpty()?"Empty":stack.getHoverName().getString(); }

    private void updateExtras(Minecraft mc,LivingEntity enemy,boolean editor) {
        if (enemy!=null && (TARGET_V2.isEnabled() || editor)) {
            armorLine="Armor "+enemy.getArmorValue()+"   ·   "+targetInfo;
            equipmentLine=itemLabel(enemy.getMainHandItem())+"  /  "+itemLabel(enemy.getOffhandItem());
            var effects=new java.util.StringJoiner("  ·  ");
            for(var e:enemy.getActiveEffects()) {
                effects.add(e.getEffect().value().getDisplayName().getString()+" "+(e.getAmplifier()+1));
            }
            effectLine=effects.length()==0?"No active effects":effects.toString();
        }
        if(IMPACT.isEnabled() || editor) {
            var p=mc.player;
            var stack=p.getMainHandItem();
            if (!stack.is(Items.MACE)) {
                int slot=InventoryTools.find(p.getInventory(),0,9,i->i.is(Items.MACE));
                if(slot>=0)stack=p.getInventory().getItem(slot);
            }
            impactLine=stack.is(Items.MACE)?String.format(Locale.ROOT,"Fall %.1f m   ·   ~%.1f HP",p.fallDistance,
                com.example.examplemod.client.module.MaceActions.smashDamage(p,stack,enemy)):"";
        }
        if(POPS.isEnabled() || editor)popLine=lon.fights.count(enemy);
        if(RECAP.isEnabled() || editor)recapLine=lon.fights.recap();
        if(DEATH_POINT.isEnabled() || editor)deathLine=lon.fights.death(mc);
    }
    private int tick;

    public static final class Box {
        final Module widget;
        float x, y, w, h;
        Box(Module widget) { this.widget = widget; }
        boolean contains(float px, float py) { return px >= x && py >= y && px < x + w && py < y + h; }
    }
    private final List<Box> boxes = List.of(new Box(STATUS), new Box(COMBO), new Box(ARMOR), new Box(COUNTERS), new Box(TARGET),
        new Box(COOLDOWNS), new Box(EFFECTS), new Box(MODULE_LIST), new Box(KEYSTROKES), new Box(COORDS), new Box(LOW_HEALTH),
        new Box(SHIELD_STATUS), new Box(DURABILITY), new Box(APPLE), new Box(CPS_TEST), new Box(STAFF), new Box(VANISH),
        new Box(SESSION), new Box(VITALS), new Box(HOTKEYS), new Box(OFFHAND),
        new Box(TARGET_V2), new Box(IMPACT), new Box(POPS), new Box(RECAP), new Box(DEATH_POINT),
        new Box(BLOCK_INFO),new Box(MATERIALS),new Box(PORTAL_COORDS),new Box(COMPASS),new Box(BRIDGE_HUD),new Box(MUSIC),new Box(REGION));
    private final java.util.Map<net.minecraft.world.item.Item,Integer> previous = new java.util.HashMap<>();
    private final java.util.Map<net.minecraft.world.item.Item,Integer> totals = new java.util.HashMap<>();
    private boolean seeded, wasFull;
    private void supplies(Minecraft mc) {
        if (!INVENTORY_ALERTS.isEnabled()) { seeded=false; return; }
        if (tick % 5 != 0) return;
        boolean full=true;
        totals.clear();
        for (int i=0;i<=36;i++) {
            ItemStack s=i==36?mc.player.getOffhandItem():mc.player.getInventory().getItem(i);
            if(i<36 && s.isEmpty()) full=false;
            if(!s.isEmpty() && s.isStackable()) totals.merge(s.getItem(),s.getCount(),Integer::sum);
        }
        if(seeded && full && !wasFull && INVENTORY_ALERTS.on("Full inventory")) lon.notice("Inventory full");
        else if(seeded && INVENTORY_ALERTS.on("Low supplies")) {
            int limit=INVENTORY_ALERTS.value("Threshold");
            for(var entry:previous.entrySet()) {
                int left=totals.getOrDefault(entry.getKey(),0);
                if(entry.getValue()>limit && left<=limit) {
                    lon.notice(entry.getKey().getDefaultInstance().getHoverName().getString()+" · "+left+" left");
                    break;
                }
            }
        }
        previous.clear(); previous.putAll(totals); seeded=true; wasFull=full;
    }
    public Hud(ExampleModClient lon) { this.lon = lon; this.trajectory = new Trajectory(lon.combat); }
    public void clear() {
        pearlCooling=fullDraw=false;
        warnedEffects=0;
        islandW=islandH=expand=0;
        armorLine=equipmentLine=effectLine=impactLine=popLine=recapLine=deathLine="";
        sessionStart=0;lastPosition=null;weather=-1;nearBorder=false;
        trajectory.clear();
        testStart=0; testCount=0; staffText=vanishText="";
        seeded=false; previous.clear(); totals.clear();
        lastTarget = null;
        noticeStart = tick = activeCount = effectCount = 0;
        message = "";
        targetFade = targetRatio = healthBar = absorption = hurt = 0;
        for (long[] ring : clicks) Arrays.fill(ring, 0);
        Arrays.fill(keys, 0);
        Arrays.fill(keyGlow, 0);
        shortcutCount = 0;
        clock.reset();
    }
    public void notice(String text) { message = text; noticeStart = System.nanoTime(); }
    public void click(int button) {
        if (button < 0 || button > 1) return;
        if (CPS_TEST.isEnabled() && button == CPS_TEST.value("Button")) {
            long now = System.nanoTime();
            if (testStart==0 || now-testStart >= CPS_TEST.value("Duration")*1_000_000_000L) {
                testStart=now; testCount=0;
            }
            testCount++;
        }
        long[] times = clicks[button];
        times[cursor[button]] = System.nanoTime();
        cursor[button] = (cursor[button] + 1) % times.length;
    }
    private int cps(int button, long now) {
        int total = 0;
        for (long time : clicks[button]) if (time != 0 && now - time < 1_000_000_000L) total++;
        return total;
    }

    private boolean pearlCooling, fullDraw;
    private int warnedEffects;

    private void combatAlerts(Minecraft mc) {
        var p=mc.player;
        boolean cooling=PEARL_READY.isEnabled() && p.getCooldowns().isOnCooldown(cooldownItems[1]);
        boolean drawn=BOW_READY.isEnabled() && p.isUsingItem() && p.getUseItem().is(Items.BOW) && p.getTicksUsingItem()>=20;
        if (PEARL_READY.isEnabled() && pearlCooling && !cooling) lon.notice("Pearl ready");
        if (drawn && !fullDraw) lon.notice("Bow at full draw");
        pearlCooling=cooling;
        fullDraw=drawn;
        if (!BUFF_WARNINGS.isEnabled()) { warnedEffects=0; return; }
        if (tick%5!=0) return;
        int mask=0;
        for (var effect:p.getActiveEffects()) {
            if (effect.isInfiniteDuration() || effect.getDuration()>BUFF_WARNINGS.value("Seconds left")*20) continue;
            var type=effect.getEffect();
            if (type.equals(net.minecraft.world.effect.MobEffects.STRENGTH)) mask|=1;
            if (type.equals(net.minecraft.world.effect.MobEffects.SPEED)) mask|=2;
            if (type.equals(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE)) mask|=4;
        }
        int added=mask & ~warnedEffects;
        warnedEffects=mask;
        if (added==0) return;
        var buffs=new java.util.StringJoiner(", ");
        if ((added&1)!=0) buffs.add("Strength");
        if ((added&2)!=0) buffs.add("Speed");
        if ((added&4)!=0) buffs.add("Fire resistance");
        lon.notice("Expiring soon · "+buffs);
    }

    public void tick(Minecraft mc) {
        var p = mc.player;
        tick++;
        lon.fights.tick(mc);
        combatAlerts(mc);
        trajectory.tick(mc);
        track.tick(mc);
        travel(mc);
        if (!CPS_TEST.isEnabled()) { testStart=0; testCount=0; }
        if (p.tickCount%20==0 && (STAFF.isEnabled() || VANISH.isEnabled())) updateRoster(mc);
        supplies(mc);
        boolean editor = mc.screen instanceof HudEditorScreen;
        if (!HUD_STYLE.isEnabled() && !editor) return;
        if (HOTKEYS.isEnabled() || editor) {
            shortcutCount = 0;
            for (Module m : MODULES) {
                if (m == HOTKEYS || m.getKeyCode() < 0 || HOTKEYS.on("Favorites only") && !m.isFavorite()
                        || !HOTKEYS.on("Include disabled") && !m.isEnabled()) continue;
                if (shortcuts[shortcutCount] != m) keyGlow[shortcutCount] = 0;
                shortcuts[shortcutCount++] = m;
                if (shortcutCount == HOTKEYS.value("Rows")) break;
            }
        }
        if (tick % 5 == 1) {
            fps = mc.getFps() + " FPS";
            var info = p.connection.getPlayerInfo(p.getUUID());
            ping = (info == null ? 0 : Math.max(0, info.getLatency())) + " ms";
        }
        if ((tick & 1) == 1) {
            if (COMBO.isEnabled() || editor) {
                long now = System.nanoTime();
                cps = cps(0, now) + " / " + cps(1, now);
                reach = String.format(Locale.ROOT, "%.2f m", lon.combat.reach());
            }
            if (COORDS.isEnabled() || editor) {
                coords = p.getBlockX() + "   " + p.getBlockY() + "   " + p.getBlockZ();
                speed = String.format(Locale.ROOT, "%.1f m/s", p.getDeltaMovement().horizontalDistance() * 20);
            }
            if (ARMOR.isEnabled() || editor) {
                for (int i = 0; i < 4; i++) {
                    ItemStack armor = p.getItemBySlot(ARMOR_SLOTS[i]);
                    durability[i] = armor.isEmpty() ? -1 : armor.isDamageableItem()
                        ? Math.round(100f * (armor.getMaxDamage() - armor.getDamageValue()) / armor.getMaxDamage()) : 100;
                }
            }
            if (COUNTERS.isEnabled() || editor) {
                Arrays.fill(count, 0);
                for (int i = 0; i <= 36; i++) {
                    ItemStack stack = i == 36 ? p.getOffhandItem() : p.getInventory().getItem(i);
                    if (stack.isEmpty()) continue;
                    int n = stack.is(Items.TOTEM_OF_UNDYING) ? 0 : stack.is(Items.ENDER_PEARL) ? 1 :
                        stack.is(Items.END_CRYSTAL) ? 2 : InventoryTools.heal(stack) ? 3 :
                        stack.is(Items.GOLDEN_APPLE) || stack.is(Items.ENCHANTED_GOLDEN_APPLE) ? 4 : -1;
                    if (n >= 0) count[n] += stack.getCount();
                }
            }
            if (EFFECTS.isEnabled() || editor) {
                effectCount = 0;
                for (var e : p.getActiveEffects()) {
                    int left = Math.max(0, (e.getDuration() + 19) / 20);
                    effects[effectCount] = I18n.get(e.getDescriptionId()) + (e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : "");
                    durations[effectCount++] = e.isInfiniteDuration() ? "∞" : String.format(Locale.ROOT, "%d:%02d", left / 60, left % 60);
                    if (effectCount == effects.length) break;
                }
            }
            if (MODULE_LIST.isEnabled() || editor) {
                activeCount = 0;
                for (Module m : MODULES) {
                    if (m.category == Module.Category.HUD || m.category == Module.Category.SETTINGS || !m.isActive()
                            || MODULE_LIST.on("Bound only") && m.getKeyCode() == -1) continue;
                    active[activeCount++] = m;
                    if (activeCount == active.length) break;
                }
            }
        }
        if (COOLDOWNS.isEnabled() || editor) {
            for (int i = 0; i < cooldowns.length; i++) cooldowns[i] = p.getCooldowns().getCooldownPercent(cooldownItems[i], 0);
        }
        LivingEntity target = lon.combat.target();
        if (target != null) {
            targetName = target.getName().getString();
            targetInfo = String.format(Locale.ROOT, "%.1f m", p.distanceTo(target)) + (target.isBlocking() ? "  ·  Blocking" : "");
            targetHealth = Math.round(target.getHealth() + target.getAbsorptionAmount()) + " HP";
            targetRatio = Math.clamp(target.getHealth() / Math.max(1, target.getMaxHealth()), 0f, 1f);
            absorption = Math.clamp(target.getAbsorptionAmount() / Math.max(1, target.getMaxHealth()), 0f, 1f);
            hurt = target.hurtTime / 10f;
            if (lastTarget != target) healthBar = targetRatio;
            lastTarget = target;
        } else lastTarget = null;
        if ((tick&1)==1) updateExtras(mc,target,editor);
    }

    public void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.options.hideGui || mc.screen != null) return;
        if (!HUD_STYLE.isEnabled() && !TRAJECTORY.isEnabled() && !TARGET_ESP.isEnabled() && !lon.fights.projecting()) return;
        float scale = UiRenderer.scale(graphics.guiWidth(), graphics.guiHeight(), HUD_STYLE.value("Scale"), false);
        Canvas c = lon.ui().begin(graphics.guiWidth(), graphics.guiHeight(), scale);
        draw(mc, c, false, delta.getGameTimeDeltaPartialTick(false));
        lon.ui().submit(graphics, c, scale);
    }

    public void draw(Minecraft mc, Canvas c, boolean editor, float partial) {
        editing = editor;
        dt = clock.tick() * (MOTION.isEnabled() ? MOTION.value("Speed") / 100f : 1000);
        accent = lon.config.color();
        panelBg = alpha(0xff0b101a, HUD_STYLE.value("Background") * .01f);
        if (!editor) {
            Studio.grade(c);
            trajectory.draw(mc,c,partial,accent);
        }
        if (!editor && !HUD_STYLE.isEnabled()) return;
        c.theme(HUD_STYLE.value("Style"));
        long now = System.nanoTime();
        float age=(now-noticeStart)*1e-9f;
        boolean toast=!editor && noticeStart!=0 && age<2.4f && NOTICES.isEnabled();
        boolean island=ISLAND.isEnabled() && !editor;
        if(island) {
            expand=GuiMotion.damp(expand,toast?1:0,dt,.086f);
            float w=Math.min(c.width-16,ISLAND.value("Width")+expand*76);
            float h=ISLAND.value("Height")+expand*29;
            islandW=islandW==0?w:GuiMotion.damp(islandW,w,dt,.067f);
            islandH=islandH==0?h:GuiMotion.damp(islandH,h,dt,.067f);
        }
        targetFade = GuiMotion.damp(targetFade, lastTarget != null ? 1 : 0, dt, .09f);
        healthBar = GuiMotion.damp(healthBar, targetRatio, dt, .10f);
        for (int i = 0; i < boxes.size(); i++) {
            Box box = boxes.get(i);
            Module m = box.widget;
            if (!editing && !m.isEnabled()) continue;
            int start=c.quads();
            if (editing && !m.isEnabled()) c.opacity(.48f);
            if (m == STATUS) status(c, box);
            else if (m == COMBO) stats(c, box);
            else if (m == ARMOR) armor(c, box);
            else if (m == COUNTERS) items(c, box);
            else if (m == TARGET || m==TARGET_V2) target(c, box);
            else if (m==IMPACT) readout(c,box,impactLine,"Fall 5.0 m   ·   ~22 HP",c.width/2-104,c.height-142,208);
            else if (m==POPS) readout(c,box,popLine,"Opponent  ·  2 pops",c.width-220,155,205);
            else if (m==RECAP) readout(c,box,recapLine,"6/8 hits  ·  75%  ·  ×4  ·  18 HP  ·  12s",c.width/2-156,c.height-102,312);
            else if (m==DEATH_POINT) readout(c,box,deathLine,"Death  ·  120, 80, 340  ·  186 m",15,c.height-150,287);
            else if (m==BLOCK_INFO) readout(c,box,lon.field.block,"Stone  ·  1.5  ·  Harvestable",c.width-284,c.height-196,269);
            else if (m==MATERIALS) readout(c,box,lon.field.material,"132 × Stone  ·  2 stacks + 4",c.width-284,c.height-157,269);
            else if (m==PORTAL_COORDS) readout(c,box,lon.field.portal,"Nether  ·  30 / -201",15,c.height-192,214);
            else if (m==COMPASS) compass(mc,c,box);
            else if (m==BRIDGE_HUD) readout(c,box,Bridge.supply(),"Legit  ·  96 blocks",c.width/2-104,c.height-184,208);
            else if (m == COOLDOWNS) timers(c, box);
            else if (m == EFFECTS) effects(c, box);
            else if (m == MODULE_LIST) modules(c, box);
            else if (m == HOTKEYS) hotkeys(c, box, mc);
            else if (m == KEYSTROKES) keys(c, box, mc);
            else if (m == REGION) region(c,box,mc);
            else if (m == MUSIC) {
                panel(c,box,15,c.height-252,242,52);
                c.text(c.fit(track.title,14,true,218),box.x+12,box.y+16,14,accent,true);
                c.text(c.fit(track.lyric.isEmpty()?"Minecraft audio":track.lyric,12,false,218),box.x+12,box.y+35,12,0xffe1eaff,false);
            }
            else if (m == COORDS) coordinates(c, box);
            else if (m == SHIELD_STATUS) shield(c,box,mc);
            else if (m == SESSION) {
                long sec=Math.max(0,(System.nanoTime()-sessionStart)/1000000000L);
                panel(c,box,c.width/2+116,14,145,32);
                c.text("Time   %d:%02d:%02d".formatted(sec/3600,(sec/60)%60,sec%60),box.x+10,box.y+16,13,TEXT,true);
            } else if (m == VITALS) {
                panel(c,box,c.width/2+116,52,145,43);
                life=GuiMotion.damp(life,mc.player.getHealth()/mc.player.getMaxHealth(),dt,.1f);
                foodLevel=GuiMotion.damp(foodLevel,mc.player.getFoodData().getFoodLevel()/20f,dt,.1f);
                c.round(box.x+9,box.y+10,life*126,8,4,0xffff7886);
                c.round(box.x+9,box.y+25,foodLevel*126,8,4,0xffffc271);
            }
            else if (m == APPLE || m == CPS_TEST || m == STAFF || m == VANISH) extraWidget(c,box,mc);
            else if (m == DURABILITY) heldDurability(c,box,mc);
            else if (m == OFFHAND) offhand(c,box,mc);
            else if (m == LOW_HEALTH) lowHealth(c, box, mc, now);
            if(island && ISLAND.on("Hide overlap") && box.x<(c.width+islandW)*.5f+4 && box.x+box.w>(c.width-islandW)*.5f-4
                    && box.y<islandH+16 && box.y+box.h>8) c.discardSince(start);
            c.opacity(1);
        }
        if (mc.options.getCameraType().isFirstPerson() && !mc.player.isSpectator()) reticle(mc, c, now, partial);
        if(island) island(c,age);
        else if (toast) {
            float f = MOTION.isEnabled() ? GuiMotion.easeOut(Math.min(age / .18f, (2.4f - age) / .25f)) : 1;
            float w = c.measure(message, 14, true) + 39;
            float x = (c.width - w) / 2, y = 18 - 8 * (1 - f);
            c.opacity(f);
            c.round(x, y, w, 32, 9, panelBg);
            c.circle(x + 15, y + 16, 3, accent);
            c.text(message, x + 26, y + 16, 14, TEXT, true);
            c.opacity(1);
        }
    }

    private static final String[] bearings={"N","NE","E","SE","S","SW","W","NW"};
    private void compass(Minecraft mc,Canvas c,Box b){
        float heading=(mc.gameRenderer.getMainCamera().yRot()%360+540)%360;
        panel(c,b,c.width/2-136,95,272,37);
        float center=b.x+136;
        for(int i=-8;i<=8;i++){
            int mark=Math.round(heading/9)+i;
            float offset=(mark*9-heading)*1.8f;
            if(Math.abs(offset)>121||Math.abs(offset)<26)continue;
            if(mark%5==0)c.center(bearings[Math.floorMod(mark/5,8)],center+offset,b.y+18,12,TEXT,true);
            else c.fill(center+offset,b.y+16,1,5,0x95b5d3ef);
        }
        c.center(Math.round(heading)%360+"°",center,b.y+18,14,accent,true);
    }

    private void readout(Canvas c,Box b,String value,String sample,float x,float y,float w) {
        if(value.isEmpty() && !editing)return;
        panel(c,b,x,y,w,34);
        c.circle(b.x+13,b.y+17,3,accent);
        c.text(c.fit(value.isEmpty()?sample:value,13,true,w-34),b.x+23,b.y+17,13,TEXT,true);
    }

    private void island(Canvas c,float age) {
        float w=Math.min(islandW,c.width-12),x=(c.width-w)/2,y=12,h=islandH;
        float row=y+ISLAND.value("Height")*.5f;
        int style=HUD_STYLE.value("Style");
        float radius=style==0 || style==3?Math.min(h*.5f,22):6;
        c.shadow(x,y+4,w,h,13,0x60000000);
        c.round(x-1,y-1,w+2,h+2,radius+1,alpha(accent,.65f));
        c.round(x,y,w,h,radius,BASE);
        HudSkin.edge(c,x,y,w,h,true);
        if(style==2)HudSkin.star(c,x+27,row,11);
        else if(style==1)c.text(">_",x+16,row,16,accent,true);
        else {
            for(int i=0;i<3;i++){
                float bar=8+i*5;
                c.round(x+17+i*6,row-bar*.5f,4,bar,2,accent);
            }
        }
        c.text("LON",x+45,row,16,TEXT,true);
        if(w>=280)c.center(c.fit(lon.config.name(),14,true,w-220),x+w*.5f-19,row,14,accent,true);
        c.right(w<340?ping:fps+"   ·   "+ping,x+w-17,row,12,SOFT,true);
        if(expand>.02f && h>ISLAND.value("Height")+8) {
            c.opacity(expand);
            c.clip(x,y+5,w,h-9);
            c.center(c.fit(message,14,true,w-42),c.width*.5f,y+h-21,14,TEXT,true);
            float remaining=Math.clamp(1-age/2.4f,0f,1f);
            c.round(x+22,y+h-9,(w-44)*remaining,2,1,accent);
            c.unclip();
            c.opacity(1);
        }
    }

    private void panel(Canvas c, Box b, float left, float top, float w, float h) {
        ClientProfiles.Anchor anchor = lon.config.anchor(b.widget);
        b.w = w; b.h = h;
        b.x = Math.clamp(anchor == null ? left : anchor.x() * (c.width - w), 0f, Math.max(0, c.width - w));
        b.y = Math.clamp(anchor == null ? top : anchor.y() * (c.height - h), 0f, Math.max(0, c.height - h));
        if (editing) {
            c.round(b.x - 2, b.y - 2, w + 4, h + 4, 11, alpha(b.widget.isEnabled() ? accent : MUTED, .55f));
            c.round(b.x, b.y, w, h, 9, RAIL);
        } else {
            c.shadow(b.x, b.y + 2, w, h, 8, 0x3d000000);
            c.round(b.x, b.y, w, h, c.glass()?12:HUD_STYLE.value("Style")==0?9:4, panelBg);
            HudSkin.edge(c,b.x,b.y,w,h,false);
        }
    }

    public Box at(float x, float y) {
        for (int i = boxes.size() - 1; i >= 0; i--) if (boxes.get(i).contains(x, y)) return boxes.get(i);
        return null;
    }

    private int weather=-1;
    private boolean nearBorder;
    private long sessionStart;
    private float life=1, foodLevel=1;
    private net.minecraft.world.phys.Vec3 lastPosition;
    private void travel(Minecraft mc) {
        if(sessionStart==0)sessionStart=System.nanoTime();
        int next=mc.level.isThundering()?2:mc.level.isRaining()?1:0;
        if(WEATHER.isEnabled() && weather!=-1 && weather!=next)
            lon.notice(next==2?"Thunderstorm":next==1?"Rain started":"Clear skies");
        weather=next;
        var p=mc.player;
        if(ARRIVAL.isEnabled() && lastPosition!=null && lastPosition.distanceToSqr(p.position())>=Math.pow(ARRIVAL.value("Distance"),2))
            lon.notice("Arrived at "+p.blockPosition().toShortString());
        lastPosition=p.position();
        if(BORDER.isEnabled()) {
            double dist=mc.level.getWorldBorder().getDistanceToBorder(p);
            if(!nearBorder && dist<=BORDER.value("Distance"))lon.notice("Border · "+(int)dist+" m");
            nearBorder=dist<=BORDER.value("Distance");
        } else nearBorder=false;
    }
    private long testStart;
    private int testCount;
    private String staffText="",vanishText="";
    private static final java.util.regex.Pattern STAFF_TAG = java.util.regex.Pattern.compile("(?i)\\b(admin|moderator|mod|staff|helper|owner)\\b");
    private void updateRoster(Minecraft mc) {
        var listed = new java.util.HashSet<java.util.UUID>();
        var staff = new java.util.ArrayList<String>();
        var absent = new java.util.ArrayList<String>();
        for (var info:mc.player.connection.getListedOnlinePlayers()) {
            listed.add(info.getProfile().id());
            var text=info.getTabListDisplayName();
            String prefix=info.getTeam()==null?"":info.getTeam().getPlayerPrefix().getString();
            if (STAFF_TAG.matcher(prefix+" "+(text==null?"":text.getString())).find()) staff.add(info.getProfile().name());
        }
        for (var p:mc.level.players()) if (p!=mc.player && (!listed.contains(p.getUUID()) || p.isSpectator()))
            absent.add(p.getName().getString()+(p.isSpectator()?" (spec)":" (unlisted)"));
        staffText=String.join(", ",staff); vanishText=String.join(", ",absent);
    }
    public void effect(net.minecraft.world.entity.Entity entity, boolean pop) {
        lon.fights.effect(entity,pop);
        if (entity != null && (pop || lon.combat.target()==entity)) trajectory.effect(entity,pop);
    }
    private void extraWidget(Canvas c,Box b,Minecraft mc) {
        Module m=b.widget;
        int row=m==APPLE?0:m==CPS_TEST?1:m==STAFF?2:3;
        float w=218;
        panel(c,b,(c.width-w)/2,14+38*row,w,32);
        String value;
        if (m==APPLE) {
            var hunger=mc.player.getFoodData();
            var type=net.minecraft.core.component.DataComponents.FOOD;
            var food=mc.player.getMainHandItem().get(type);
            if(food==null)food=mc.player.getOffhandItem().get(type);
            value="Food "+hunger.getFoodLevel()+(food==null?"":" +"+food.nutrition())+"   ·   Sat "+Math.round(hunger.getSaturationLevel()*10)/10f;
        } else if(m==CPS_TEST) {
            float total=CPS_TEST.value("Duration");
            float elapsed=testStart==0?0:Math.min(total,(System.nanoTime()-testStart)/1e9f);
            value=testStart==0?"Click to start  ·  "+(int)total+"s":testCount+" clicks   ·   "+Math.round(testCount*10/Math.max(1,elapsed))/10f+" CPS";
            c.round(b.x+6,b.y+28,(w-12)*elapsed/total,2,1,accent);
        } else {
            String names=m==STAFF?staffText:vanishText;
            value=(m==STAFF?"Staff":"Unlisted / spec")+"   "+(names.isEmpty()?"None":names);
        }
        c.text(c.fit(value,13,true,w-20),b.x+10,b.y+16,13,accent,true);
    }

    private void shield(Canvas c,Box b,Minecraft mc) {
        var p=mc.player;
        var stack=p.getOffhandItem().is(Items.SHIELD)?p.getOffhandItem():p.getMainHandItem();
        var enemy=lon.combat.target();
        String state=!stack.is(Items.SHIELD)?"None":p.getCooldowns().isOnCooldown(stack)?"Disabled":
            p.isBlocking()?"Blocking":p.getUseItem().is(Items.SHIELD)?"Raising":"Ready";
        boolean target=SHIELD_STATUS.on("Target") && (editing || enemy!=null);
        panel(c,b,c.width-212,15,197,32);
        c.text("Shield",b.x+10,b.y+16,13,TEXT,true);
        c.text(state,b.x+63,b.y+16,13,state.equals("Disabled")?0xffff867d:accent,true);
        if(target)c.text(enemy!=null && enemy.isBlocking()?"Guard":"Open",b.x+143,b.y+16,12,SOFT,true);
    }
    private void offhand(Canvas c, Box b, Minecraft mc) {
        var p=mc.player;
        var stack=p.getOffhandItem();
        if (!editing && stack.isEmpty() && OFFHAND.on("Hide empty")) return;
        panel(c,b,c.width/2-307,c.height-85,189,35);
        String label=stack.isEmpty() ? "Empty" : stack.getHoverName().getString();
        String amount=stack.isDamageableItem() ? Integer.toString(stack.getMaxDamage()-stack.getDamageValue())
                : stack.isEmpty() ? "" : "×"+stack.getCount();
        c.text("OFF",b.x+10,b.y+17,11,SOFT,true);
        c.text(c.fit(label,13,true,99),b.x+43,b.y+17,13,TEXT,true);
        c.center(amount,b.x+164,b.y+17,12,TEXT,true);
        if (stack.isEmpty() || !OFFHAND.on("Cooldown bar")) return;
        float remaining=p.getCooldowns().getCooldownPercent(stack,0);
        if (remaining>0) c.round(b.x+9,b.y+30,171*remaining,2,1,SOFT);
    }

    private void heldDurability(Canvas c,Box b,Minecraft mc) {
        var p=mc.player;
        boolean both=DURABILITY.on("Offhand");
        if(!editing && !p.getMainHandItem().isDamageableItem() && !(both && p.getOffhandItem().isDamageableItem()))return;
        panel(c,b,c.width-212,54,197,32);
        for(int i=0;i<(both?2:1);i++){
            var stack=i==0?p.getMainHandItem():p.getOffhandItem();
            int left=stack.getMaxDamage()-stack.getDamageValue();
            boolean worn=stack.isDamageableItem() && 100L*left<=DURABILITY.value("Warning")*(long)stack.getMaxDamage();
            c.text((i==0?"Main  ":"Off  ")+(stack.isDamageableItem()?Integer.toString(left):"-"),b.x+10+95*i,b.y+16,13,worn?0xffff867d:TEXT,true);
        }
    }
    private void status(Canvas c, Box b) {
        float w = 93;
        if (STATUS.on("FPS")) w += c.measure(fps, 14, true) + 22;
        if (STATUS.on("Ping")) w += c.measure(ping, 14, true) + 35;
        if (STATUS.on("Profile")) w += c.measure(lon.config.name(), 14, true) + 22;
        panel(c, b, 15, 15, w, 35);
        float cy = b.y + 17.5f;
        logo(c, b.x + 11, cy, 18, accent);
        float x = b.x + 88;
        if (STATUS.on("FPS")) { divider(c, x, cy); x = c.text(fps, x + 11, cy, 14, TEXT, true) + 11; }
        if (STATUS.on("Ping")) {
            c.icon(Icon.NETWORK, x + 3, cy - 7, 14, accent);
            x = c.text(ping, x + 23, cy, 14, TEXT, true) + 12;
        }
        if (STATUS.on("Profile")) { divider(c, x, cy); c.text(lon.config.name(), x + 11, cy, 14, SOFT, true); }
    }
    private void divider(Canvas c, float x, float cy) { c.fill(x, cy - 7, 1, 14, 0x55adbfd0); }

    private void stats(Canvas c, Box b) {
        boolean combo = COMBO.on("Combo"), range = COMBO.on("Reach"), showCps = COMBO.on("CPS");
        float w = (combo ? 81 : 0) + (range ? 91 : 0) + (showCps ? 89 : 0);
        if (w == 0 && !editing) return;
        panel(c, b, 15, 57, Math.max(w, 100), 34);
        float cy = b.y + 17, x = b.x + 12;
        if (combo) {
            c.icon(Icon.SWORD, x, cy - 8, 16, accent);
            c.text(lon.combat.combo() + "x", x + 24, cy, 14, TEXT, true);
            x += 81;
        }
        if (range) {
            if (combo) divider(c, x - 12, cy);
            c.icon(Icon.FOCUS, x, cy - 8, 16, SOFT);
            c.text(reach, x + 22, cy, 14, TEXT, true);
            x += 91;
        }
        if (showCps) {
            if (combo || range) divider(c, x - 12, cy);
            c.icon(Icon.MOUSE, x, cy - 8, 16, SOFT);
            c.text(cps, x + 22, cy, 14, TEXT, true);
        }
        if (w == 0) c.text("Stats off", b.x + 12, cy, 13, MUTED, true);
    }

    private void coordinates(Canvas c, Box b) {
        float w = c.measure(coords, 14, true) + 47;
        if (COORDS.on("Speed")) w += c.measure(speed, 14, false) + 22;
        panel(c, b, 15, 98, w, 33);
        c.icon(Icon.MOVE, b.x + 11, b.y + 9, 15, accent);
        c.text(coords, b.x + 34, b.y + 16.5f, 14, TEXT, true);
        if (COORDS.on("Speed")) c.right(speed, b.x + w - 12, b.y + 16.5f, 14, SOFT, false);
    }

    private void armor(Canvas c, Box b) {
        panel(c, b, 15, c.height - 113, 250, 44);
        for (int i = 0; i < 4; i++) {
            int health = durability[i];
            int color = health < 0 ? DIM : health <= ARMOR.value("Warning") ? WARN : accent;
            float x = b.x + 10 + i * 61;
            c.icon(ARMOR_ICONS[i], x, b.y + 9, 16, health < 0 ? DIM : TEXT);
            c.text(health < 0 ? "–" : health + "%", x + 19, b.y + 17, 12, health < 0 ? DIM : TEXT, true);
            c.round(x, b.y + 31, 49, 3, 1.5f, 0x55adbfd0);
            if (health > 0) c.round(x, b.y + 31, 49 * health / 100f, 3, 1.5f, color);
        }
    }
    private void items(Canvas c, Box b) {
        int n = 0;
        for (String label : COUNTS) if (COUNTERS.on(label)) n++;
        if (n == 0 && !editing) return;
        panel(c, b, 15, c.height - 62, n == 0 ? 110 : n * 61 + 6, 35);
        float x = b.x + 11;
        for (int i = 0; i < count.length; i++) {
            if (!COUNTERS.on(COUNTS[i])) continue;
            c.icon(ITEMS[i], x, b.y + 9, 17, count[i] > 0 ? ITEM_COLORS[i] : MUTED);
            c.text(Integer.toString(count[i]), x + 21, b.y + 17, count[i] > 999 ? 12 : 14, count[i] > 0 ? TEXT : MUTED, true);
            x += 61;
        }
        if (n == 0) c.text("Counts off", b.x + 12, b.y + 17, 13, MUTED, true);
    }

    private void target(Canvas c, Box b) {
        if (!editing && targetFade < .01f) return;
        boolean sample = editing && lastTarget == null;
        float fade = editing ? 1 : targetFade;
        if (!editing) c.opacity(fade);
        boolean detail=b.widget==TARGET_V2;
        panel(c, b, (c.width - 247) / 2, c.height * .5f + (editing && detail?-130:88) + (1 - fade) * 8, 247, detail?119:74);
        float x = b.x, y = b.y;
        c.round(x + 12, y + 12, 49, 49, 9, GuiMotion.lerpArgb(0xff253243, 0xff782f40, sample ? 0 : hurt));
        c.icon(Icon.PERSON, x + 23, y + 23, 27, TEXT);
        c.text(c.fit(sample ? "Opponent" : targetName, 16, true, 102), x + 73, y + 20, 16, TEXT, true);
        c.right(sample ? "16 HP" : targetHealth, x + 234, y + 20, 14, accent, true);
        c.text(c.fit(detail?(sample?"Armor 18  ·  3.0 m":armorLine):(sample?"3.0 m  ·  Blocking":targetInfo),13,false,161),x+73,y+40,13,SOFT,false);
        if(detail) {
            c.text(c.fit(sample?"Sword  /  Totem":equipmentLine,13,true,222),x+12,y+82,13,TEXT,true);
            c.text(c.fit(sample?"Strength 2  ·  Speed 1":effectLine,12,false,222),x+12,y+101,12,SOFT,false);
        }
        float bar = sample ? .8f : healthBar;
        c.round(x + 73, y + 55, 161, 6, 3, 0xff333e4c);
        c.round(x + 73, y + 55, 161 * bar, 6, 3, bar < .3f ? WARN : accent);
        if (absorption > 0 && !sample) c.round(x + 73, y + 63, 161 * absorption, 3, 1.5f, GOLD);
    }

    private void timers(Canvas c, Box b) {
        int n = 0;
        for (float cd : cooldowns) if (cd > 0 || editing) n++;
        if (n == 0) return;
        panel(c, b, 15, 140, 192, n * ROW + 12);
        float y = b.y + 18;
        for (int i = 0; i < cooldowns.length; i++) {
            if (cooldowns[i] <= 0 && !editing) continue;
            float progress = editing && cooldowns[i] <= 0 ? .35f + i * .2f : 1 - cooldowns[i];
            c.icon(TIMERS[i], b.x + 10, y - 8, 16, accent);
            c.text(COOLDOWN_LABELS[i], b.x + 33, y, 13, TEXT, true);
            c.round(b.x + 87, y - 2, 92, 5, 2.5f, 0xff344050);
            c.round(b.x + 87, y - 2, 92 * progress, 5, 2.5f, accent);
            y += ROW;
        }
    }

    private void effects(Canvas c, Box b) {
        if (effectCount == 0 && !editing) return;
        panel(c, b, c.width - 212, 93, 197, Math.max(1, effectCount) * ROW + 12);
        if (effectCount == 0) {
            c.text("Speed II", b.x + 12, b.y + 18, 14, TEXT, true);
            c.right("1:20", b.x + b.w - 12, b.y + 18, 13, accent, true);
        }
        for (int i = 0; i < effectCount; i++) {
            float y = b.y + 18 + ROW * i;
            c.text(c.fit(effects[i], 14, true, 122), b.x + 12, y, 14, TEXT, true);
            c.right(durations[i], b.x + b.w - 12, y, 13, accent, true);
        }
    }
    private void modules(Canvas c, Box b) {
        if (activeCount == 0 && !editing) return;
        float h = Math.max(1, activeCount) * ROW + 12;
        panel(c, b, c.width - 212, Math.max(48, c.height - h - 27), 197, h);
        for (int i = 0; i < Math.max(1, activeCount); i++) {
            Module m = activeCount == 0 ? MODULE_LIST : active[i];
            float y = b.y + 18 + ROW * i;
            c.circle(b.x + 13, y, 2.5f, accent);
            c.text(c.fit(m.name, 14, true, 115), b.x + 24, y, 14, TEXT, true);
            if (m.getKeyCode() >= 0 && MODULE_LIST.on("Show keys")) c.right(m.getKeyName(), b.x + b.w - 12, y, 12, SOFT, true);
        }
    }
    private void hotkeys(Canvas c, Box b, Minecraft mc) {
        int rows = Math.max(1, shortcutCount);
        panel(c, b, c.width - 425, c.height - 69 - ROW * rows, 205, 40 + ROW * rows);
        c.text("Hotkeys", b.x + 12, b.y + 16, 14, accent, true);
        c.fill(b.x + 10, b.y + 30, b.w - 20, 1, EDGE);
        if (shortcutCount == 0) c.text("No matching binds", b.x + 12, b.y + 45, 13, SOFT, false);
        for (int i = 0; i < shortcutCount; i++) {
            var m = shortcuts[i];
            boolean down = mc.screen == null && mc.isWindowActive() && m.isKeyDown(mc.getWindow());
            float glow = keyGlow[i] = GuiMotion.damp(keyGlow[i], down ? 1 : 0, dt, .06f);
            float y = b.y + 45 + i * ROW;
            int ink = !m.isEnabled() ? MUTED : m.isActive() ? accent : TEXT;
            c.text(c.fit(m.name, 13, true, 116), b.x + 12, y, 13, ink, true);
            c.round(b.x + 134, y - 9, 60, 18, 5, GuiMotion.lerpArgb(EDGE, accent, glow));
            c.center(c.fit(m.getKeyName(), 12, true, 54), b.x + 164, y, 12, GuiMotion.lerpArgb(TEXT, BASE, glow), true);
        }
    }

    private void region(Canvas c,Box b,Minecraft mc) {
        int cell=REGION.value("Cell size");
        float side=cell*3+16;
        panel(c,b,c.width-side-15,204,side,side+20);
        double x=mc.player.getX()/512d,z=mc.player.getZ()/512d;
        int rx=(int)Math.floor(x),rz=(int)Math.floor(z);
        c.text(c.fit("N   ·   "+rx+", "+rz,11,true,side-12),b.x+7,b.y+13,11,accent,true);
        for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++){
            float left=b.x+8+(i+1)*cell,top=b.y+27+(j+1)*cell;
            c.round(left,top,cell-1,cell-1,3,i==0&&j==0?alpha(accent,.34f):0x392e567b);
            if(REGION.on("Grid labels"))
                c.center(c.fit((rx+i)+","+(rz+j),9,false,cell-2),left+cell*.5f,top+cell*.5f,9,0xaadeebff,false);
        }
        float px=b.x+8+cell*(1+(float)(x-rx)),py=b.y+27+cell*(1+(float)(z-rz));
        double a=Math.toRadians(mc.player.getYRot());
        c.line(px,py,px-9*(float)Math.sin(a),py+9*(float)Math.cos(a),2,accent);
        c.circle(px,py,3,0xffffffff);
    }

    private void keys(Canvas c, Box b, Minecraft mc) {
        var o = mc.options;
        panel(c, b, 15, Math.max(229, c.height - 364), 128, 119);
        for (int i = 0; i < keys.length; i++) {
            boolean down = switch (i) {
                case 0 -> o.keyUp.isDown();
                case 1 -> o.keyLeft.isDown();
                case 2 -> o.keyDown.isDown();
                case 3 -> o.keyRight.isDown();
                case 4 -> o.keyAttack.isDown();
                default -> o.keyUse.isDown();
            };
            keys[i] = GuiMotion.damp(keys[i], down ? 1 : 0, dt, .055f);
            float x = b.x + 8 + (i == 0 ? 38 : i < 4 ? (i - 1) * 38 : (i - 4) * 57);
            float y = b.y + (i == 0 ? 7 : i < 4 ? 43 : 79), w = i < 4 ? 35 : 54;
            c.round(x, y, w, 32, 6, GuiMotion.lerpArgb(0xb7303c4c, accent, keys[i]));
            c.center(LETTERS[i], x + w / 2, y + 16, i < 4 ? 14 : 12, GuiMotion.lerpArgb(TEXT, BASE, keys[i]), true);
        }
    }
    private void lowHealth(Canvas c, Box b, Minecraft mc, long now) {
        float hp = mc.player.getHealth() + mc.player.getAbsorptionAmount();
        if (!editing && (hp > LOW_HEALTH.value("Health") || hp <= 0)) return;
        panel(c, b, (c.width - 160) / 2, c.height * .5f - 110, 160, 32);
        float r = MOTION.isEnabled() ? (float) Math.sin(now * 7e-9) * 1.5f : 0;
        c.icon(Icon.HEART, b.x + 11 - r, b.y + 8 - r, 16 + r * 2, WARN);
        c.text("Low health", b.x + 35, b.y + 16, 14, TEXT, true);
        c.right(Math.round(editing ? 6 : hp) + " HP", b.x + 149, b.y + 16, 13, WARN, true);
    }

    private void reticle(Minecraft mc, Canvas c, long now, float partial) {
        float x = c.width / 2, y = c.height / 2;
        if (CROSSHAIR.isEnabled()) {
            float size = CROSSHAIR.value("Size"), gap = CROSSHAIR.value("Gap"), weight = CROSSHAIR.value("Weight");
            if (CROSSHAIR.on("Outline")) mark(c, x, y, size, gap, weight, 1, 0xbb000000);
            mark(c, x, y, size, gap, weight, 0, CROSSHAIR.on("Use accent") ? accent : TEXT);
            if (CROSSHAIR.on("Attack bar")) {
                float cooldown = Math.clamp(mc.player.getAttackStrengthScale(partial), 0f, 1f);
                if (cooldown < .999f) {
                    c.round(x - 12, y + gap + size + 5, 24, 3, 1.5f, 0x88000000);
                    c.round(x - 12, y + gap + size + 5, 24 * cooldown, 3, 1.5f, accent);
                }
            }
        }
        if (HIT_MARKER.isEnabled()) {
            float age = (now - lon.combat.lastHit()) / (HIT_MARKER.value("Duration") * 1_000_000f);
            if (age >= 0 && age < 1) {
                float start = MOTION.isEnabled() ? 7 + age * 5 : 7;
                for (int i = 0; i < 4; i++) {
                    int dx = i < 2 ? 1 : -1, dy = i % 2 == 0 ? -1 : 1;
                    c.line(x + dx * start, y + dy * start, x + dx * (start + 5), y + dy * (start + 5), 2, alpha(TEXT, 1 - age * age));
                }
            }
        }
    }
    private static void mark(Canvas c, float x, float y, float size, float gap, float weight, int pad, int color) {
        float r = weight / 2 + pad;
        switch (CROSSHAIR.value("Shape")) {
            case 1 -> c.circle(x, y, size * .5f + pad, color);
            case 2 -> c.ring(x, y, size, weight + 2 * pad, color);
            default -> {
                float a = gap - pad, b = size + 2 * pad;
                c.round(x + a, y - r, b, r * 2, r, color);
                c.round(x - a - b, y - r, b, r * 2, r, color);
                c.round(x - r, y + a, r * 2, b, r, color);
                c.round(x - r, y - a - b, r * 2, b, r, color);
            }
        }
    }
}
