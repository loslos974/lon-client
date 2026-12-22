package com.example.examplemod.client.module;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.client.Notice;
import com.example.examplemod.client.HudLayout;
import com.example.examplemod.client.StudioUi;
import com.example.examplemod.client.building.AuctionRestock;
import com.example.examplemod.client.building.BuildDemand;
import com.example.examplemod.client.building.CrafterSetup;
import com.example.examplemod.client.building.FarmTuning;
import com.example.examplemod.client.building.LayerProgress;
import com.example.examplemod.client.building.LeafClimb;
import com.example.examplemod.client.building.MovementController;
import com.example.examplemod.client.building.OwnedLeaves;
import com.example.examplemod.client.building.PlacementPlanner;
import com.example.examplemod.client.building.PlacementPlanner.Plan;
import com.example.examplemod.client.building.PlacementPlanner.Shot;
import com.example.examplemod.client.building.PlacementPlanner.Target;
import com.example.examplemod.client.building.RotationManager;
import com.example.examplemod.client.building.RotationManager.Look;
import com.example.examplemod.client.building.SchematicView;
import com.example.examplemod.client.building.StepUp;
import com.example.examplemod.client.building.SupportClimb;
import com.example.examplemod.client.module.macro.MacroAim;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

public final class SchematicBuilderModule extends Module implements VisualOptions {
    private static final MovementController.Drive IDLE = new MovementController.Drive(0);
    private static final int PLACEMENT_TIMEOUT = 60;
    private static final double STAND_ARRIVAL = 0.26;
    private static final double FINAL_ARRIVAL = 0.08;
    private static final String PLANNING = "Looking for the next block";
    private record Pending(BlockState placed, BlockState finished, BlockPos aidGoal, long expiresAt) {}
    private record PendingClick(BlockState before, BlockState wanted, long until) {}
    private final Option range = Option.slider("schematic_builder_range", "Range (blocks)", 1, 6, 0.1F, 4.5F);
    private final Option delay = Option.slider("schematic_builder_delay", "Place Delay (ticks)", 0, 20, 1, 0);
    private final Option speed = Option.slider("schematic_builder_speed", "Rotation Speed (°/s)", 30, 720, 5, 210);
    private final Option tolerance = Option.slider("schematic_builder_tolerance", "Aim Tolerance (°)", 0.5F, 6, 0.25F, 2.5F);
    private final Option walk = toggleOption("walk", "Auto Walk", true);
    private final Option climbWithLeaves = toggleOption("climb_leaves", "Climb with Leaves", false);
    private final Option temporarySupports = toggleOption("temporary_supports", "Temporary Supports", true);
    private final Option stuckSeconds = Option.slider("schematic_builder_stuck_seconds", "Stuck Timeout (seconds)", 15, 120, 5, 45);
    private final Option advanceLayer = toggleOption("advance_layer", "Auto Advance Layer", true);
    private final Option inventorySwap = toggleOption("inventory_swap", "Inventory Swap", false);
    private final Option swapDelay = Option.slider("schematic_builder_swap_delay", "Swap Delay (ticks)", 1, 20, 1, 4);
    private final Option buyFromAuction = toggleOption("auction_buy", "Buy From AH", false);
    private final Option auctionMaxListing = Option.slider("schematic_builder_auction_listing", "AH Max Per Listing ($)", 100, 10_000_000, 100, 100_000);
    private final Option auctionBudget = Option.slider("schematic_builder_auction_budget", "AH Session Budget ($)", 0, 100_000_000, 1_000, 1_000_000);
    private final Option auctionRefresh = Option.slider("schematic_builder_auction_refresh", "AH Refresh (ticks)", 10, 60, 1, 20);
    private final Option order = Option.choice("schematic_builder_order", "Build Order", 0, "Bottom-up", "Closest first");
    private final Option preview = toggleOption("preview", "Render Preview", true);
    private final Option randomStops = toggleOption("random_stops", "Make Random Stops", false);
    private final Option stopIntervalMin = Option.slider("schematic_builder_stop_interval_min", "Stop Interval Min (minutes)", 1, 3, 1, 1);
    private final Option stopIntervalMax = Option.slider("schematic_builder_stop_interval_max", "Stop Interval Max (minutes)", 1, 3, 1, 3);
    private final Option stopTime = Option.slider("schematic_builder_stop_duration_seconds", "Stop Duration (seconds)", 1, 60, 1, 5);
    private final List<Option> options = List.of(this.range, this.delay, this.speed, this.tolerance,
        this.walk, this.climbWithLeaves, this.temporarySupports, this.advanceLayer,
        this.order, this.preview, this.stuckSeconds, this.inventorySwap, this.swapDelay, this.randomStops,
        this.stopIntervalMin, this.stopIntervalMax, this.stopTime,
        this.buyFromAuction, this.auctionMaxListing, this.auctionBudget, this.auctionRefresh);

    private final RotationManager rotation = new RotationManager();
    private final MovementController movement = new MovementController();
    private final LayerProgress layerProgress = new LayerProgress();
    private final AuctionRestock auction = new AuctionRestock();
    private final OwnedLeaves leaves = new OwnedLeaves();
    private final CrafterSetup crafter = new CrafterSetup();
    private final Map<BlockPos, PendingClick> clicks = new HashMap<>();
    private ClientLevel leafWorld;
    private FarmTuning.Job tuning;
    private BlockHitResult tuningHit;
    private Look lastAutoLook;
    private BlockPos crafterPos;
    private boolean cleanup;
    private final BuildDemand.Timer stall = new BuildDemand.Timer();
    private boolean unmet;
    private long nextDemandCheck;
    private int consecutiveAids;
    private long nextAid;
    private long nextPriorityCheck;
    private final Map<BlockPos, Long> retryAt = new HashMap<>();
    private final Map<BlockPos, Pending> pending = new HashMap<>();
    private LocalPlayer actor;
    private ClientLevel level;
    private Object revision;
    private Object layerRevision;
    private Plan plan;
    private Vec3 workGaze;
    private Vec3 buildFrom;
    private String idleStatus = PLANNING;
    private BlockPos obstruction;
    private SupportClimb stepOnto;
    private BlockPos pendingStepOnto;
    private LeafClimb.Step climb;
    private BlockPos climbBase;
    private long climbSince;
    private boolean climbJumped;
    private Vec3 plannedEyes;
    private long tick;
    private long nextScan;
    private long nextPlacement;
    private long nextAuctionScan;
    private long aimSince;
    private long walkProgressAt;
    private double bestWalkDistance;
    private int waypointIndex;
    private boolean triedRepath;
    private long jumpStarted = -1;
    private boolean apiFailed;
    /** 0 idle, 1 inventory is open and waiting, 2 swap sent and waiting to close. */
    private int swapStage;
    private int swapFrom = -1;
    private int swapHotbar = -1;
    private int swapWait;
    private long restUntil;
    private long nextRestCheck;

    public SchematicBuilderModule() {
        super("SCHEMATIC BUILDER", -1, Category.DONUT);
    }

    private static Option toggleOption(String key, String label, boolean initial) {
        return Option.choice("schematic_builder_" + key, label, initial ? 1 : 0, "Off", "On");
    }

    @Override public List<Option> visualOptions() { return this.options; }

    private int scanPercent = -1;
    public void renderStatus(GuiGraphicsExtractor graphics) {
        Minecraft client = Minecraft.getInstance();
        if (!this.isEnabled() || client.player == null || this.actor != client.player || this.level != client.level) return;
        String status;
        if (this.tick < this.restUntil) status = "Taking a break";
        else if (MovementController.manualMovement(client) || client.options.keyShift.isDown()) status = "Manual control";
        else if (this.crafter.active()) status = "Setting crafter slots";
        else if (this.auction.active()) status = "Restocking";
        else if (this.swapStage != 0) status = "Getting materials";
        else if (this.pendingStepOnto != null) status = "Waiting for the step to confirm";
        else if ((this.plan != null && this.plan.jump()) || (this.climb != null && this.climb.permanent())) status = "Jump placing";
        else if (this.stepOnto != null) status = client.player.onGround() ? "Approaching support" : "Jumping onto support";
        else if (this.climb != null) status = "Climbing";
        else if (this.cleanup) status = "Removing temporary blocks";
        else if (this.tuning != null) status = "Adjusting block settings";
        else if (this.plan != null && this.plan.hit() == null) status = "Walking to placement";
        else if (this.plan != null) status = this.plan.shot().sneak() ? "Crouch placing" : "Lining up placement";
        else if (!this.pending.isEmpty()) status = "Waiting for placement confirmation";
        else if (!this.clicks.isEmpty()) status = "Waiting for block settings";
        else status = this.idleStatus;

        String text = StudioUi.fit(client.font, "Builder  ·  " + status, Math.max(64, graphics.guiWidth() - 32));
        int width = HudLayout.panelWidth(client.font.width(text));
        int x = (graphics.guiWidth() - width) / 2;
        int y = 10;
        HudLayout.obstacle(x, y, width, HudLayout.singleHeight(client.font));
        HudLayout.singleLine(graphics, client.font, text, x, y, width, HudLayout.accentColor());
        if (scanPercent>=0 && layerProgress.watching() && status.equals(idleStatus)) {
            int bottom=y+HudLayout.singleHeight(client.font)-2;
            graphics.fill(x+5,bottom,x+5+(width-10)*scanPercent/100,bottom+2,HudLayout.accentColor());
        }
    }

    @Override
    public String panelNote() {
        if (this.apiFailed) return "Incompatible Litematica or MaLiLib version. See the client log.";
        return SchematicView.available()
            ? "Auto Walk uses built steps first. A stuck build sounds a horn and sends a chat message."
            : "Install Litematica and MaLiLib to enable building.";
    }

    @Override
    public void toggle() {
        if (!this.isEnabled() && (!SchematicView.available() || this.apiFailed)) {
            Notice.show(this.panelNote());
            return;
        }
        this.setEnabled(!this.isEnabled());
        this.announceToggle();
    }

    @Override
    public void setEnabled(boolean enabled) {
        boolean available = enabled && !this.apiFailed && SchematicView.available();
        super.setEnabled(available);
        if (!available) this.reset();
    }

    public void disconnected() {
        this.reset();
        this.leaves.clear();
        this.leafWorld = null;
    }

    public void startTick(Minecraft client) {
        if (!this.isEnabled()) return;
        if (client.player == null || client.level == null) {
            this.disconnected();
            return;
        }
        LocalPlayer player = client.player;
        if (this.actor != player || this.level != client.level) {
            this.reset();
            this.actor = player;
            this.level = client.level;
        }
        if (this.leafWorld != client.level) {
            this.leaves.clear();
            this.leafWorld = client.level;
        }
        this.tick++;
        this.pending.values().removeIf(placement -> placement.expiresAt <= this.tick);
        if (this.pendingStepOnto != null && !this.pending.containsKey(this.pendingStepOnto)) {
            this.pendingStepOnto = null;
        }
        this.clicks.values().removeIf(click -> click.until <= this.tick);
        this.retryAt.values().removeIf(until -> until <= this.tick);
        if (this.swapStage != 0) {
            this.tickVisibleSwap(client, player);
            return;
        }
        if (this.randomStops.index() == 1 && !this.auction.active() && !this.crafter.active()
            && this.stepOnto == null && this.pendingStepOnto == null && !this.climbJumped
            && this.jumpStarted < 0 && !this.cleanup) {
            if (this.resting(player)) return;
        } else if (this.randomStops.index() == 0) {
            this.restUntil = this.nextRestCheck = 0;
        }
        if (this.crafter.active()) {
            SchematicView source = this.openSource();
            if (!this.sameSelection(source)) this.crafter.reset(client);
            else if (this.crafter.tick(client, source, this.tick)) this.realProgress();
            if (!this.crafter.active()) {
                if (this.crafterPos != null) this.retryAt.put(this.crafterPos, this.tick + 40);
                this.crafterPos = null;
                this.nextScan = this.tick;
            }
            return;
        }
        // Auction screens pause normal building, but restocking must keep receiving ticks while they are open.
        if (this.auction.active()) {
            this.dropPlan();
            this.releaseCamera();
            if (this.buyFromAuction.index() == 0 || !this.sameSelection(this.openSource())) {
                this.auction.cancel(client);
            } else {
                this.auction.tick(client, this.tick);
            }
            if (!this.auction.active()) this.nextScan = this.tick + 1;
            return;
        }
        if (!this.canBuild(client)) {
            this.idleStatus = this.pauseReason(client, player);
            this.obstruction = null;
            this.cancelStep();
            this.dropPlan();
            this.releaseCamera();
            return;
        }
        SchematicView source = this.openSource();
        if (source == null) {
            this.cancelStep();
            this.dropPlan();
            this.revision = null;
            this.layerRevision = null;
            this.layerProgress.reset();
            this.realProgress();
            this.idleStatus = "Select an enabled Litematica placement";
            this.releaseCamera();
            return;
        }
        if (!Objects.equals(this.revision, source.revision())) {
            this.cancelStep();
            this.resetFocus();
            this.layerProgress.reset();
            boolean changed = this.revision != null;
            this.revision = source.revision();
            this.realProgress();
            this.retryAt.clear();
            this.pending.forEach((pos, attempt) -> this.retryAt.put(pos, attempt.expiresAt));
            this.dropPlan();
            // A changed transform can enqueue schematic chunk rebuilds later in this tick.
            this.nextScan = this.tick + (changed ? 2 : 0);
        }
        if (!Objects.equals(this.layerRevision, source.layerRevision())) {
            this.cancelStep();
            if (this.layerRevision != null) {
                this.dropPlan();
                this.retryAt.clear();
                this.pending.forEach((pos, attempt) -> this.retryAt.put(pos, attempt.expiresAt));
                this.nextScan = this.tick;
            }
            this.layerRevision = source.layerRevision();
            this.resetFocus();
            this.layerProgress.reset();
            this.realProgress();
        }
        if (MovementController.manualMovement(client) || client.options.keyShift.isDown()) {
            this.cancelStep();
            this.dropPlan();
            this.releaseCamera();
            return;
        }
        double reach = this.reach(player);
        if (this.order.index() == 0 && this.buildFrom == null) {
            this.buildFrom = farCorner(source, player.position());
        }
        if (this.temporarySupports.index() == 0 || this.walk.index() == 0) this.cancelStep();
        if (this.pendingStepOnto != null) return;
        if (this.stepOnto != null) {
            if (this.stepOnto.advance(this.level, player, source, reach, this.inventorySwap.index() == 1, this.tick)) {
                this.animate(client);
                return;
            }
            this.retryAt.remove(this.stepOnto.goal());
            this.cancelStep();
            this.nextScan = this.tick;
        }
        if (this.watchdog(client, player, source, reach)) return;
        // A temporary target is never a commitment to finish an entire pillar/bridge.
        // Keep checking for a real placement or a route over newly built terrain.
        if ((this.climb != null && !this.climbJumped || this.plan != null && this.plan.target().supported() != null)
            && this.tick >= this.nextPriorityCheck) {
            this.nextPriorityCheck = this.tick + 8;
            Plan direct = this.findRealPlan(player, source, reach);
            if (direct != null) {
                this.dropPlan();
                this.startPlan(player, direct);
            }
        }
        if (this.tuning != null) {
            this.updateTuning(player, source, reach);
            if (this.tuning != null) {
                this.animate(client);
                return;
            }
        }
        if (this.climb != null) {
            if (!this.validClimb(source, player) || this.tick - this.climbSince > this.aimTimeout()
                || this.climbJumped && player.onGround() && this.tick - this.climbSince > 3) {
                this.defer(this.climb.pos(), 12);
            } else {
                this.animate(client);
                return;
            }
        }
        if (this.plan != null && !this.validTarget(source, player, this.plan.target())) {
            this.dropPlan();
            this.nextScan = this.tick;
        }
        if (this.plan != null && this.plan.jump() && (this.walk.index() == 0
            || (this.jumpStarted >= 0 && player.onGround() && this.tick - this.jumpStarted > 2)
            || this.tick - this.aimSince > this.aimTimeout())) {
            this.defer(this.plan.target().pos(), 16);
        }
        if (this.plan != null && this.plan.hit() != null && !this.plan.jump()
            && this.plannedEyes.distanceToSqr(player.getEyePosition()) > 0.0036) {
            Shot refreshed = PlacementPlanner.findShot(this.level, player, this.plan.target(), reach);
            if (refreshed == null) {
                this.dropPlan();
                this.nextScan = this.tick;
            } else {
                this.plan = new Plan(this.plan.target(), refreshed, List.of());
                this.plannedEyes = player.getEyePosition();
            }
        }
        if (this.plan != null && this.plan.hit() == null && this.tick >= this.nextScan) {
            this.nextScan = this.tick + 4;
            Vec3 waypoint = this.waypoint();
            boolean reachedEnd = this.waypointIndex == this.plan.route().size() - 1
                && MovementController.arrived(player, waypoint, FINAL_ARRIVAL);
            boolean settled = player.onGround() && player.getDeltaMovement().horizontalDistanceSqr() < 0.0036;
            Shot reached = settled && PlacementPlanner.canTarget(this.level, player, this.plan.target().pos(), this.plan.target().state())
                ? PlacementPlanner.findShot(this.level, player, this.plan.target(), reach) : null;
            if (reached != null) {
                this.beginAim(player, new Plan(this.plan.target(), reached, List.of()));
            } else if (this.walk.index() == 0) {
                this.dropPlan();
            } else if (MovementController.manualMovement(client) || client.options.keyShift.isDown()) {
                this.walkProgressAt = this.tick;
            } else {
                double distance = this.walkDistance(player);
                if (distance + 0.12 < this.bestWalkDistance) {
                    this.bestWalkDistance = distance;
                    this.walkProgressAt = this.tick;
                }
                if ((reachedEnd && settled) || this.tick - this.walkProgressAt >= 24) {
                    Target target = this.plan.target();
                    List<Vec3> alternate = List.of();
                    if (!this.triedRepath) {
                        this.triedRepath = true;
                        alternate = PlacementPlanner.findRoute(this.level, player, target, reach, waypoint);
                        if (!alternate.isEmpty() && alternate.getLast().distanceToSqr(this.plan.route().getLast()) < 0.04
                            && (reachedEnd || alternate.getFirst().distanceToSqr(waypoint) < 0.04)) {
                            alternate = List.of();
                        }
                    }
                    if (!alternate.isEmpty()) {
                        this.followPlan(player, new Plan(target, null, alternate));
                    } else {
                        this.defer(target.pos(), 45);
                    }
                }
            }
        }
        if (this.plan == null && !this.cleanup && this.tick >= this.nextScan) {
            // Continue an in-progress proof without restarting the expensive local path search.
            if (!this.layerProgress.watching()) this.choosePlan(player, source, reach);
            if (this.plan == null && this.tuning == null && this.climb == null && this.pending.isEmpty() && this.clicks.isEmpty()) {
                this.inspectIdle(client, player, source, reach);
            }
        }
        this.animate(client);
    }

    private void inspectIdle(Minecraft client, LocalPlayer player, SchematicView source, double reach) {
        var result = this.layerProgress.check(this.level, source, this.advanceLayer.index() == 1);
        scanPercent = result.stage()==LayerProgress.Stage.CHECKING ? result.percent() : -1;
        this.obstruction = null;
        this.workGaze = null;
        this.releaseCamera();
        if (result.stage() == LayerProgress.Stage.ADVANCED) {
            this.realProgress();
            this.idleStatus = "Moving to the next layer";
            this.nextScan = this.tick + 1;
            return;
        }
        if (result.stage() == LayerProgress.Stage.COMPLETE) {
            this.cleanup = this.leaves.select(client, source, reach, this.walk.index() == 1);
            if (this.cleanup) return;
            String message = source.window() == null ? "Schematic complete" : "Visible layers complete";
            this.setEnabled(false);
            Notice.show("Builder · " + message);
            client.gui.hud.getChat().addClientSystemMessage(Component.literal("[Schematic Builder] " + message));
            return;
        }

        boolean retry = result.pos() != null && this.retryAt.containsKey(result.pos());
        var diagnosis = BuildDemand.diagnose(this.level, player, source, result, reach, this.walk.index() == 1,
            this.inventorySwap.index() == 1, this.temporarySupports.index() == 1, retry);
        this.idleStatus = diagnosis.message();
        if (diagnosis.approach() != null) {
            this.startPlan(player, diagnosis.approach());
            this.nextScan = this.tick + 4;
            return;
        }
        if (result.stage() == LayerProgress.Stage.CHECKING) {
            this.nextScan = this.tick + 1;
            return;
        }

        // Give the player a location and recheck automatically when supplies or chunks arrive.
        this.nextScan = this.tick + (result.stage() == LayerProgress.Stage.MISMATCH ? 8 : 12);
        if (result.stage() == LayerProgress.Stage.MISMATCH) this.obstruction = result.pos();
        this.tryAuctionRestock(client, player, source, reach);
        if (!this.auction.active()) this.cleanup = this.leaves.select(client, source, reach, this.walk.index() == 1);
        else this.dropPlan();
    }

    private String pauseReason(Minecraft client, LocalPlayer player) {
        if (client.gui.screen() != null || client.isPaused() || !client.isWindowActive()) return "Paused · return to the game";
        if (player.getAbilities().flying || player.isFallFlying()) return "Land to resume";
        if (player.isInWater()) return "Leave the water to resume";
        if (player.isPassenger()) return "Dismount to resume";
        if (!player.getAbilities().mayBuild || player.isSpectator()) return "Building unavailable in this game mode";
        if (client.getCameraEntity() != player || ModuleManager.FREECAM.isEnabled() || ModuleManager.FREE_LOOK.isEnabled()) {
            return "Return to player camera";
        }
        if (ModuleManager.SCAFFOLD.isEnabled()) return "Pause Scaffold to resume";
        return "Waiting for player controls";
    }

    private void tryAuctionRestock(Minecraft client, LocalPlayer player, SchematicView source, double reach) {
        int maxListing = this.auctionMaxListing.index();
        int budget = this.auctionBudget.index();
        if (this.buyFromAuction.index() == 0 || this.tick < this.nextAuctionScan || MovementController.manualMovement(client)
            || !this.auction.ready(client, maxListing, budget)) return;
        this.nextAuctionScan = this.tick + 20;
        var need = PlacementPlanner.missingMaterial(this.level, player, source, reach, this.walk.index() == 1,
            this.order.index() == 0, this.auction::canTry);
        if (need == null && this.climbWithLeaves.index() == 1 && this.auction.canTry(Items.OAK_LEAVES)
            && PlacementPlanner.needsClimbingLeaves(this.level, player, source, reach, this.inventorySwap.index() == 1)) {
            need = new PlacementPlanner.MissingMaterial(Items.OAK_LEAVES, LeafClimb.MAX_STEPS);
        }
        if (need != null) {
            this.auction.start(client, need.item(), need.count(), maxListing, budget, this.auctionRefresh.index(), this.tick);
        }
    }

    private void choosePlan(LocalPlayer player, SchematicView source, double reach) {
        if (this.stepOnto != null || this.pendingStepOnto != null) return;
        this.nextScan = this.tick + 4;
        Plan direct = this.findRealPlan(player, source, reach);
        if (direct != null) {
            this.dropPlan();
            this.startPlan(player, direct);
            return;
        }
        var adjust = FarmTuning.find(this.level, player, source, reach, this.walk.index() == 1, this.retryAt);
        if (adjust != null) {
            this.dropPlan();
            this.tuning = adjust;
            this.tuningHit = adjust.hit();
            this.aimSince = this.walkProgressAt = this.tick;
            this.bestWalkDistance = Double.POSITIVE_INFINITY;
            this.waypointIndex = 0;
            return;
        }
        if (!this.pending.isEmpty() || !this.clicks.isEmpty() || !player.onGround()) return;
        if (this.walk.index() == 1) {
            var permanent = LeafClimb.permanentStep(this.level, player, source, reach, this.inventorySwap.index() == 1, this.retryAt);
            if (permanent != null) {
                this.dropPlan();
                this.climb = permanent;
                this.climbSince = this.tick;
                return;
            }
            Plan exit = PlacementPlanner.stepAside(this.level, player, source, this.inventorySwap.index() == 1, this.retryAt);
            if (exit != null) {
                this.dropPlan();
                this.startPlan(player, exit);
                return;
            }
        }
        if (this.tick < this.nextAid || this.consecutiveAids >= 2 * LeafClimb.MAX_STEPS) return;
        if (this.temporarySupports.index() == 1) {
            Plan step = this.walk.index() == 1 ? StepUp.find(this.level, player, source, reach,
                this.inventorySwap.index() == 1, this.retryAt, this.pending.keySet()) : null;
            if (step != null) {
                this.dropPlan();
                this.startPlan(player, step);
                return;
            }
            Plan support = PlacementPlanner.findSupport(this.level, player, source, reach, this.walk.index() == 1,
                this.inventorySwap.index() == 1, this.retryAt, this.pending.keySet(), this.orderFocus(), this.buildFrom != null);
            if (support != null) {
                this.dropPlan();
                this.startPlan(player, support);
                return;
            }
        }
        if (this.climbWithLeaves.index() == 1) {
            BlockPos feet = LeafClimb.feet(player);
            if (this.climbBase == null || this.climbBase.getX() != feet.getX() || this.climbBase.getZ() != feet.getZ()
                || feet.getY() < this.climbBase.getY()) this.climbBase = feet;
            int remaining = LeafClimb.MAX_STEPS - (feet.getY() - this.climbBase.getY());
            // Don't jump from a predicted leaf until the server confirms the previous step.
            if (!this.pending.containsKey(feet.below())) {
                var step = LeafClimb.find(this.level, player, source, feet, reach, remaining,
                    this.inventorySwap.index() == 1, this.temporarySupports.index() == 1, this.retryAt, this.pending.keySet());
                if (step != null) {
                    this.dropPlan();
                    this.climb = step;
                    this.climbSince = this.tick;
                }
            }
        }
    }

    private Plan findRealPlan(LocalPlayer player, SchematicView source, double reach) {
        return PlacementPlanner.find(this.level, player, source, reach, this.walk.index() == 1,
            this.order.index() == 0, this.inventorySwap.index() == 1, this.retryAt, this.tick,
            this.order.index() == 0 ? this.orderFocus() : null, this.order.index() == 0 && this.buildFrom != null);
    }

    private void startPlan(LocalPlayer player, Plan next) {
        if (next.hit() != null) {
            this.beginAim(player, next);
        } else {
            this.triedRepath = false;
            this.followPlan(player, next);
        }
    }

    private void updateTuning(LocalPlayer player, SchematicView source, double reach) {
        var job = this.tuning;
        if (!FarmTuning.needed(this.level, source, job)) {
            this.dropPlan();
            this.nextScan = this.tick;
            return;
        }
        // A component may briefly become visible at the apex. Keep steering to the
        // landing instead of switching from movement to aiming in midair.
        this.tuningHit = job.route().isEmpty() || player.onGround()
            ? FarmTuning.hit(this.level, player, job.pos(), reach) : null;
        if (this.tuningHit != null) {
            if (this.tick - this.aimSince > this.aimTimeout()) this.defer(job.pos(), 20);
            return;
        }
        if (job.route().isEmpty() || this.walk.index() == 0) {
            this.defer(job.pos(), 12);
            return;
        }
        this.aimSince = this.tick;
        Vec3 waypoint = job.route().get(this.waypointIndex);
        double distance = player.position().distanceTo(waypoint);
        if (arrived(player, waypoint) && this.waypointIndex < job.route().size() - 1) {
            this.waypointIndex++;
            this.bestWalkDistance = Double.POSITIVE_INFINITY;
            this.walkProgressAt = this.tick;
        } else if (distance + 0.1 < this.bestWalkDistance) {
            this.bestWalkDistance = distance;
            this.walkProgressAt = this.tick;
        } else if (this.tick - this.walkProgressAt > 32) this.defer(job.pos(), 32);
    }

    private void beginAim(LocalPlayer player, Plan next) {
        this.plan = next;
        this.plannedEyes = next.jump()
            ? player.position().add(0, 1.15 + player.getEyeHeight(net.minecraft.world.entity.Pose.CROUCHING), 0)
            : player.getEyePosition();
        this.workGaze = next.hit().getLocation();
        this.aimSince = this.tick;
    }

    private void followPlan(LocalPlayer player, Plan next) {
        this.plan = next;
        this.workGaze = Vec3.atCenterOf(next.target().pos());
        this.waypointIndex = 0;
        this.bestWalkDistance = this.walkDistance(player);
        this.walkProgressAt = this.tick;
    }

    private Vec3 waypoint() {
        return this.plan.route().isEmpty() ? null : this.plan.route().get(this.waypointIndex);
    }

    private double walkDistance(LocalPlayer player) {
        return player.position().distanceTo(this.waypoint());
    }

    private static boolean arrived(LocalPlayer player, Vec3 point) {
        return MovementController.arrived(player, point, STAND_ARRIVAL);
    }

    /** Smooth visible look each render frame (and from tick when no frame runs). */
    public void animate(Minecraft client) {
        if (this.randomStops.index() == 1 && this.tick < this.restUntil) return;
        if (this.actor != client.player || this.level != client.level || !this.canBuild(client)) return;
        if (MovementController.manualMovement(client) || client.options.keyShift.isDown()) {
            this.releaseCamera();
            return;
        }
        LocalPlayer player = client.player;
        Look camera = RotationManager.of(player);
        Vec3 eyes = player.getEyePosition();
        Look goal;
        if (this.stepOnto != null) {
            if (this.stepOnto.waypoint() == null) return;
            goal = travelLook(player, this.stepOnto.waypoint(), Vec3.atCenterOf(this.stepOnto.goal()));
        } else if (this.cleanup || this.tuning != null) {
            var hit = this.cleanup ? this.leaves.hit() : this.tuningHit;
            Vec3 stand = this.cleanup ? this.leaves.waypoint() : this.tuning.route().isEmpty()
                ? null : this.tuning.route().get(this.waypointIndex);
            goal = hit != null ? RotationManager.toward(eyes, hit.getLocation()) : travelLook(player, stand);
        } else if (this.climb != null) {
            Vec3 hit = this.climb.hit().getLocation();
            if (!this.climbJumped && !LeafClimb.centered(player, this.climb)) {
                Vec3 stand = this.climb.stand();
                goal = travelLook(player, stand);
            } else {
                goal = Math.hypot(eyes.x - hit.x, eyes.z - hit.z) < 0.02
                    ? new Look(camera.yaw(), 90.0F) : RotationManager.toward(eyes, hit);
            }
        } else if (this.plan != null && this.plan.hit() != null) {
            this.workGaze = this.plan.hit().getLocation();
            goal = this.placementLook(player);
        } else if (this.plan != null) {
            Vec3 focus = Vec3.atCenterOf(this.plan.target().pos());
            this.workGaze = focus;
            goal = travelLook(player, this.waypoint(), focus);
        } else if (this.workGaze != null) {
            Look at = RotationManager.toward(eyes, this.workGaze);
            goal = new Look(at.yaw(), Math.clamp(at.pitch(), -48.0F, 20.0F));
        } else {
            // Return from a steep builder-owned aim; never pull back a camera the user has taken over.
            if (this.lastAutoLook == null || !camera.within(this.lastAutoLook, 0.5) || Math.abs(camera.pitch()) <= 12) {
                this.releaseCamera();
                return;
            }
            goal = new Look(camera.yaw(), 6.0F * Math.signum(camera.pitch()));
        }
        Look next = this.rotation.advance(camera, goal, this.speed.value(), System.nanoTime());
        this.lastAutoLook = next;
        player.setYRot(next.yaw());
        player.setXRot(next.pitch());
        player.yRotO = next.yaw();
        player.xRotO = next.pitch();
    }

    private Look placementLook(LocalPlayer player) {
        Vec3 eyes = player.getEyePosition();
        if (this.plan.jump() && (this.jumpStarted < 0 || this.tick - this.jumpStarted <= 2)) {
            eyes = this.plannedEyes;
        }
        return RotationManager.toward(eyes, this.plan.hit().getLocation());
    }

    private static Look travelLook(LocalPlayer player, Vec3 stand) {
        return travelLook(player, stand, null);
    }

    private static Look travelLook(LocalPlayer player, Vec3 stand, Vec3 focus) {
        Vec3 eyes = player.getEyePosition();
        float yaw = stand == null || Math.hypot(eyes.x - stand.x, eyes.z - stand.z) < 0.18
            ? player.getYRot() : RotationManager.toward(eyes, stand).yaw();
        float pitch = focus != null
            ? Math.clamp(RotationManager.toward(eyes, focus).pitch(), -48.0F, 20.0F)
            : stand == null ? 0 : (float) Math.clamp((player.getY() - stand.y) * 7.0, -9.0, 10.0);
        return new Look(yaw, pitch);
    }

    private void releaseCamera() {
        this.lastAutoLook = null;
        this.rotation.reset();
    }

    public void beginMovementKeys(Minecraft client) {
        if (this.actor != client.player || !this.canBuild(client)) return;
        if (this.randomStops.index() == 1 && this.tick < this.restUntil) return;
        if (this.stepOnto != null) {
            this.movement.beginKeys(client, this.stepOnto.drive(client.player), false);
            return;
        }
        if (this.cleanup) {
            this.leaves.follow(client, this.movement);
            return;
        }
        if (this.tuning != null) {
            if (this.tuningHit == null && !this.tuning.route().isEmpty() && this.walk.index() == 1) {
                this.movement.beginKeys(client, MovementController.followWaypoint(client.player,
                    this.tuning.route().get(this.waypointIndex), this.tuning.pos(), STAND_ARRIVAL), false);
            }
            return;
        }
        if (this.climb != null) {
            LocalPlayer player = client.player;
            if (MovementController.manualMovement(client)) {
                this.dropPlan();
                return;
            }
            if (!this.climbJumped && !LeafClimb.centered(player, this.climb)) {
                this.movement.beginKeys(client, MovementController.followWaypoint(player, this.climb.stand(),
                    this.climb.permanent() ? null : this.climb.goal().pos(), 0.15), false);
                return;
            }
            boolean jump = !this.climbJumped && player.onGround() && this.tick >= this.nextPlacement
                && this.climb.slot() < PlacementPlanner.HOTBAR_SIZE && LeafClimb.overColumn(player, this.climb.pos())
                && PlacementPlanner.aimedHit(this.level, player, this.climb.hit(), RotationManager.of(player),
                    this.reach(player), this.tolerance.value()) != null;
            this.movement.beginKeys(client, jump ? MovementController.jump() : IDLE, true);
            if (jump) {
                this.climbJumped = true;
                this.climbSince = this.tick;
            }
            return;
        }
        if (this.plan == null) return;
        if (this.plan.hit() != null) {
            LocalPlayer player = client.player;
            boolean jump = this.plan.jump() && this.jumpStarted < 0 && player.onGround()
                && this.tick >= this.nextPlacement && this.plan.target().slot() < PlacementPlanner.HOTBAR_SIZE
                && stanceSent(player, true) && player.getDeltaMovement().horizontalDistanceSqr() < 0.0036
                && RotationManager.of(player).within(this.placementLook(player), this.tolerance.value());
            this.movement.beginKeys(client, jump ? MovementController.jump() : IDLE, this.plan.shot().sneak());
            if (jump) this.jumpStarted = this.tick;
        } else if (this.walk.index() == 1) {
            LocalPlayer player = client.player;
            if (this.waypointIndex < this.plan.route().size() - 1 && arrived(player, this.waypoint())) {
                this.waypointIndex++;
                this.bestWalkDistance = this.walkDistance(player);
                this.walkProgressAt = this.tick;
            }
            double radius = this.waypointIndex == this.plan.route().size() - 1 ? FINAL_ARRIVAL : STAND_ARRIVAL;
            BlockPos target = this.plan.target().pos();
            boolean leaving = player.getBoundingBox().intersects(new AABB(target));
            this.movement.beginKeys(client, MovementController.followWaypoint(player, this.waypoint(),
                leaving ? null : target, radius), false);
        }
    }

    public boolean endMovementKeys() { return this.movement.endKeys(); }

    public boolean ownsLeafDig(Minecraft client, BlockPos pos) {
        return this.cleanup && this.leaves.ownsBreak(client) && pos != null && pos.equals(this.leaves.target()) && this.leaves.hit() != null
            && this.actor == client.player && !MovementController.manualMovement(client) && this.canBuild(client);
    }

    public boolean ownsMovement(Minecraft client) {
        return this.actor == client.player && !(this.randomStops.index() == 1 && this.tick < this.restUntil)
            && (this.cleanup || this.stepOnto != null || this.pendingStepOnto != null || this.tuning != null || this.climb != null
                || this.plan != null && (this.plan.hit() != null || this.walk.index() == 1))
            && !MovementController.manualMovement(client) && this.canBuild(client);
    }

    public void finishTick(Minecraft client) {
        if (this.randomStops.index() == 1 && this.tick < this.restUntil) return;
        if (this.cleanup || this.tuning != null) {
            if (!this.canBuild(client) || this.actor != client.player || MovementController.manualMovement(client)) return;
            SchematicView source = this.openSource();
            if (!this.sameSelection(source)) {
                this.dropPlan();
                return;
            }
            if (this.cleanup) {
                if (this.leaves.tick(client, source, this.reach(client.player), this.tolerance.value())) {
                    this.cleanup = false;
                    this.nextScan = this.tick + 1;
                }
            } else this.finishTuning(client, source);
            return;
        }
        if (this.climb != null) {
            this.finishClimb(client);
            return;
        }
        if (!this.aiming(client) || this.tick < this.nextPlacement) return;
        LocalPlayer player = client.player;
        if (MovementController.manualMovement(client)) return;
        Look look = RotationManager.of(player);
        Target target = this.plan.target();
        if (this.plan.jump() && target.slot() >= PlacementPlanner.HOTBAR_SIZE) {
            if (!this.startVisibleSwap(client, player, target.slot())) this.defer(target.pos(), 12);
            return;
        }
        if (this.plan.jump() && (this.jumpStarted < 0 || player.onGround())) return;
        BlockHitResult hit = PlacementPlanner.aimedHit(this.level, player, this.plan.hit(), look,
            this.reach(player), this.tolerance.value());
        if (hit == null) {
            if (this.tick - this.aimSince > this.aimTimeout()) this.defer(target.pos(), 12);
            return;
        }
        boolean sneak = this.plan.shot().sneak();
        if (!stanceSent(player, sneak)) {
            // Interactive faces use sneak; the inert-support chest auto-merge uses ordinary right click.
            if (this.tick - this.aimSince > 50) this.defer(target.pos(), 12);
            return;
        }
        SchematicView source = this.openSource();
        if (!this.sameSelection(source) || !this.validTarget(source, player, target)) {
            this.dropPlan();
            return;
        }
        var stack = player.getInventory().getItem(target.slot());
        if (!PlacementPlanner.wouldPlace(player, target, stack, hit, look, sneak)) {
            BlockHitResult precise = this.plan.hit();
            Vec3 eyes = player.getEyePosition();
            double reach = this.reach(player);
            Look preciseLook = RotationManager.toward(eyes, precise.getLocation());
            if (eyes.distanceToSqr(precise.getLocation()) <= reach * reach
                && PlacementPlanner.aimedHit(this.level, player, precise, preciseLook, reach, 0.1F) != null
                && PlacementPlanner.wouldPlace(player, target, stack, precise, look, sneak)) {
                hit = precise;
            } else {
                if (look.within(preciseLook, 0.05) || this.tick - this.aimSince > this.aimTimeout()) {
                    this.defer(target.pos(), 12);
                }
                return;
            }
        }
        if (target.slot() >= PlacementPlanner.HOTBAR_SIZE) {
            if (!this.startVisibleSwap(client, player, target.slot())) this.defer(target.pos(), 12);
            return;
        }
        if (this.place(client, player, target, hit, target.supported())) {
            // Start the next visible turn between ticks; a new position doesn't wait for the previous ack.
            this.choosePlan(player, source, this.reach(player));
        }
    }

    private void finishTuning(Minecraft client, SchematicView source) {
        var job = this.tuning;
        var player = client.player;
        if (this.tick < this.nextPlacement || this.tuningHit == null || (!job.route().isEmpty() && !player.onGround())
            || !stanceSent(player, false)
            || !FarmTuning.needed(this.level, source, job)) return;
        var hit = PlacementPlanner.aimedHit(this.level, player, this.tuningHit, RotationManager.of(player),
            this.reach(player), this.tolerance.value());
        if (hit == null) return;
        BlockState before = this.level.getBlockState(job.pos());
        int mask = job.crafter() ? source.crafterMask(job.pos()) : -1;
        if (job.crafter() && mask < 0) {
            this.defer(job.pos(), 40);
            return;
        }
        var result = client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
        this.nextPlacement = this.tick + Math.max(2, this.delay.index());
        if (!result.consumesAction()) {
            this.defer(job.pos(), 20);
            return;
        }
        player.swing(InteractionHand.MAIN_HAND);
        if (job.crafter()) {
            this.crafterPos = job.pos();
            this.crafter.expectOpen(client, job.pos(), mask, this.tick);
        } else {
            this.clicks.put(job.pos(), new PendingClick(before, job.wanted(), this.tick + PLACEMENT_TIMEOUT));
        }
        this.defer(job.pos(), PLACEMENT_TIMEOUT);
    }

    private void finishClimb(Minecraft client) {
        if (this.actor != client.player || !this.canBuild(client) || this.tick < this.nextPlacement
            || MovementController.manualMovement(client)) return;
        LocalPlayer player = client.player;
        var step = this.climb;
        if (step.slot() >= PlacementPlanner.HOTBAR_SIZE) {
            if (!this.startVisibleSwap(client, player, step.slot())) this.defer(step.pos(), 12);
            return;
        }
        if (!this.climbJumped || !LeafClimb.aboveStep(player, step.pos()) || !stanceSent(player, true)) return;
        Look look = RotationManager.of(player);
        BlockHitResult hit = PlacementPlanner.aimedHit(this.level, player, step.hit(), look,
            this.reach(player), this.tolerance.value());
        if (hit == null) return;
        SchematicView source = this.openSource();
        if (!this.sameSelection(source) || !this.validClimb(source, player)) {
            this.dropPlan();
            return;
        }
        Target leaf = new Target(step.pos(), step.leaf(), step.slot());
        if (PlacementPlanner.wouldPlace(player, leaf, player.getInventory().getItem(step.slot()), hit, look)) {
            this.place(client, player, leaf, hit, step.permanent() ? null : step.goal());
        }
    }

    private boolean place(Minecraft client, LocalPlayer player, Target target, BlockHitResult hit, Target aidFor) {
        player.getInventory().setSelectedSlot(target.slot());
        var result = client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
        boolean used = result.consumesAction();
        if (used) {
            player.swing(InteractionHand.MAIN_HAND);
            BlockPos goal = aidFor == null ? null : (aidFor.supported() == null ? aidFor : aidFor.supported()).pos();
            this.pending.put(target.pos(), new Pending(target.placed(), target.state(), goal, this.tick + PLACEMENT_TIMEOUT));
            if (target.supported() != null && this.walk.index() == 1) {
                // Both temporary bridges and dedicated steps can become a new foothold.
                this.pendingStepOnto = target.pos().immutable();
            }
        }
        this.nextPlacement = this.tick + Math.max(1, this.delay.index());
        this.defer(target.pos(), used ? PLACEMENT_TIMEOUT : 12);
        return used;
    }

    private static boolean stanceSent(LocalPlayer player, boolean sneak) {
        return player.isSecondaryUseActive() == sneak && player.getLastSentInput() != null
            && player.getLastSentInput().shift() == sneak;
    }

    private int aimTimeout() { return Math.max(50, 6_000 / this.speed.index()); }

    private boolean sameSelection(SchematicView source) {
        return source != null && Objects.equals(this.revision, source.revision())
            && Objects.equals(this.layerRevision, source.layerRevision());
    }

    private boolean validClimb(SchematicView source, LocalPlayer player) {
        var step = this.climb;
        if (step != null && step.permanent()) {
            return this.walk.index() == 1 && LeafClimb.overColumn(player, step.pos())
                && this.level.getBlockState(step.pos()).isAir() && this.wantedTarget(source, step.goal())
                && PlacementPlanner.suitableStack(player, step.goal(), player.getInventory().getItem(step.slot()));
        }
        if (step == null || this.climbWithLeaves.index() == 0 || !LeafClimb.overColumn(player, step.pos())
            || !LeafClimb.clearCell(this.level, source, step.pos())
            || !this.wantedTarget(source, step.goal())
            || !PlacementPlanner.canTarget(this.level, player, step.goal().pos(), step.goal().state())
            || (step.slot() >= PlacementPlanner.HOTBAR_SIZE && this.inventorySwap.index() == 0)) return false;
        BlockState leaf = LeafClimb.leafState(player.getInventory().getItem(step.slot()));
        return leaf != null && leaf.getBlock() == step.leaf().getBlock() && this.level.isInWorldBounds(step.pos().below())
            && !this.level.getBlockState(step.pos().below()).canBeReplaced();
    }

    /** Called with an authoritative server state, not the result of client prediction. */
    public void confirmBlock(Minecraft client, BlockPos pos, BlockState state) {
        if (this.leafWorld != null && this.leafWorld == client.level) this.leaves.observe(pos, state);
        if (this.level != client.level || this.actor != client.player) return;
        this.layerProgress.noteBlockUpdate(client.level, pos, state);
        PendingClick click = this.clicks.get(pos);
        if (click != null && tuningAdvanced(state, click)) {
            this.clicks.remove(pos);
            this.retryAt.remove(pos);
            this.realProgress();
        }
        if (this.pending.isEmpty()) return;
        Pending attempt = this.pending.get(pos);
        if (attempt == null || (!PlacementPlanner.matchesPlacementState(state, attempt.placed)
            && !PlacementPlanner.matchesState(state, attempt.finished))) return;
        this.pending.remove(pos);
        this.retryAt.remove(pos);
        if (pos.equals(this.pendingStepOnto) && attempt.aidGoal != null) {
            this.pendingStepOnto = null;
            this.stepOnto = new SupportClimb(pos, state, attempt.aidGoal, this.tick);
        }
        if (attempt.aidGoal == null) {
            this.realProgress();
        } else {
            this.consecutiveAids++;
            if (state.is(BlockTags.LEAVES)) this.leaves.record(pos.immutable(), state, attempt.aidGoal);
            if (!this.pending.containsKey(attempt.aidGoal) && !this.clicks.containsKey(attempt.aidGoal))
                this.retryAt.remove(attempt.aidGoal);
        }
        // A new support can make a previously failed face or jump possible immediately.
        this.retryAt.keySet().removeIf(other -> other.distManhattan(pos) <= 2 && !this.pending.containsKey(other)
            && !this.clicks.containsKey(other));
        this.nextScan = this.tick + 1;
        // The planner rotates failed probes out for 12 ticks. Let those real targets
        // come back into consideration before spending another temporary block.
        this.nextAid = this.tick + 14;
        client.gui.hud.getChat().addClientSystemMessage(Component.literal("[Schematic Builder] Placed ")
            .append(state.getBlock().getName()).append(" at " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ()));
    }

    private static boolean tuningAdvanced(BlockState actual, PendingClick click) {
        if (actual.getBlock() != click.wanted.getBlock()) return false;
        if (actual.getBlock() instanceof RepeaterBlock) {
            int goal = click.wanted.getValue(RepeaterBlock.DELAY);
            return Math.floorMod(goal - actual.getValue(RepeaterBlock.DELAY), 4)
                < Math.floorMod(goal - click.before.getValue(RepeaterBlock.DELAY), 4);
        }
        return actual.getBlock() instanceof ComparatorBlock
            && actual.getValue(ComparatorBlock.MODE) == click.wanted.getValue(ComparatorBlock.MODE);
    }

    public boolean watchesBlockUpdates() {
        return !this.pending.isEmpty() || !this.clicks.isEmpty() || this.leaves.tracking() || this.layerProgress.watching();
    }

    /** Opens the inventory, waits, swaps onto the hotbar, waits, then closes. */
    private boolean startVisibleSwap(Minecraft client, LocalPlayer player, int from) {
        if (this.inventorySwap.index() == 0 || from < PlacementPlanner.HOTBAR_SIZE) return false;
        if (this.swapStage != 0) return true;
        if (!player.containerMenu.getCarried().isEmpty()) return false;
        int destination = player.getInventory().getSelectedSlot();
        for (int slot = 0; slot < PlacementPlanner.HOTBAR_SIZE; slot++) {
            if (player.getInventory().getItem(slot).isEmpty()) {
                destination = slot;
                break;
            }
        }
        this.swapFrom = from;
        this.swapHotbar = destination;
        this.swapStage = 1;
        this.swapWait = Math.max(1, this.swapDelay.index());
        this.releaseCamera();
        client.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(player));
        return true;
    }

    private void tickVisibleSwap(Minecraft client, LocalPlayer player) {
        if (!(client.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen)
            || player.containerMenu != player.inventoryMenu) {
            this.swapStage = 0;
            if (client.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen) {
                client.gui.setScreen(null);
            }
            return;
        }
        if (this.swapWait > 0) {
            this.swapWait--;
            return;
        }
        if (this.swapStage == 1) {
            int menuSlot = this.swapFrom < PlacementPlanner.HOTBAR_SIZE ? 36 + this.swapFrom : this.swapFrom;
            client.gameMode.handleContainerInput(player.containerMenu.containerId, menuSlot, this.swapHotbar,
                ContainerInput.SWAP, player);
            player.getInventory().setSelectedSlot(this.swapHotbar);
            if (this.plan != null && this.plan.target().slot() == this.swapFrom) {
                this.plan = new Plan(this.plan.target().withSlot(this.swapHotbar), this.plan.shot(), this.plan.route(), this.plan.jump());
            }
            if (this.climb != null && this.climb.slot() == this.swapFrom) {
                this.climb = this.climb.withSlot(this.swapHotbar);
            }
            this.swapStage = 2;
            this.swapWait = Math.max(1, this.swapDelay.index());
            return;
        }
        client.gui.setScreen(null);
        this.swapStage = 0;
        this.nextScan = this.tick;
    }

    private void resetFocus() {
        this.buildFrom = this.workGaze = null;
        this.idleStatus = PLANNING;
        this.obstruction = null;
    }

    /** Build order needs a direction only. The planner checks actual blocks as it visits them. */
    private static Vec3 farCorner(SchematicView source, Vec3 player) {
        Vec3 focus = player;
        double farthest = -1;
        for (BoundingBox box : source.visibleRegions()) {
            double x = player.x < (box.minX() + box.maxX() + 1) * 0.5 ? box.maxX() + 0.5 : box.minX() + 0.5;
            double z = player.z < (box.minZ() + box.maxZ() + 1) * 0.5 ? box.maxZ() + 0.5 : box.minZ() + 0.5;
            double distance = player.distanceToSqr(x, player.y, z);
            if (distance > farthest) {
                farthest = distance;
                focus = new Vec3(x, box.minY() + 0.5, z);
            }
        }
        return focus;
    }

    private Vec3 orderFocus() {
        return this.buildFrom != null ? this.buildFrom : this.workGaze;
    }

    private void cancelStep() {
        this.stepOnto = null;
        this.pendingStepOnto = null;
    }

    /** Schedules a randomized pause within the configured interval range. */
    private boolean resting(LocalPlayer player) {
        if (this.restUntil > 0) {
            if (this.tick < this.restUntil) {
                this.releaseCamera();
                this.movement.endKeys();
                return true;
            }
            this.restUntil = 0;
            this.scheduleNextRest(player);
        }
        if (this.nextRestCheck == 0) this.scheduleNextRest(player);
        if (this.tick < this.nextRestCheck || !player.onGround()) return false;
        this.dropPlan();
        this.workGaze = null;
        this.nextScan = this.tick;
        this.restUntil = this.tick + Math.max(1, this.stopTime.index()) * 20L;
        this.releaseCamera();
        this.movement.endKeys();
        return true;
    }

    private void scheduleNextRest(LocalPlayer player) {
        int minimum = Math.max(1, this.stopIntervalMin.index()) * 60 * 20;
        int maximum = Math.max(this.stopIntervalMin.index(), this.stopIntervalMax.index()) * 60 * 20;
        this.nextRestCheck = this.tick + minimum + player.getRandom().nextInt(maximum - minimum + 1);
    }

    private boolean canBuild(Minecraft client) {
        LocalPlayer player = client.player;
        return this.isEnabled() && !this.apiFailed && SchematicView.available()
            && player != null && client.level != null && client.gameMode != null
            && client.getCameraEntity() == player && client.gui.screen() == null && !client.isPaused()
            && client.isWindowActive() && player.isAlive() && !player.isSpectator() && player.getAbilities().mayBuild
            && !player.isPassenger() && !player.isSleeping() && !player.isFallFlying() && !player.isInWater()
            && !player.getAbilities().flying && !player.isUsingItem()
            && !client.options.keyAttack.isDown() && !client.options.keyUse.isDown()
            && !ModuleManager.FREECAM.isEnabled() && !ModuleManager.FREE_LOOK.isEnabled()
            && !ModuleManager.SCAFFOLD.isEnabled() && !MacroAim.blocksActions()
            && ModuleManager.KILL_AURA.silentPacketRotation() == null && ModuleManager.PEARL_CATCH.silentRotation() == null
            && ModuleManager.POT_CLUTCH.silentRotation() == null && ModuleManager.AUTO_POT.silentRotation() == null
            && ModuleManager.INSTA_CHARGE.silentRotation() == null && ModuleManager.CRYSTAL_AURA.silentRotation() == null;
    }

    private boolean aiming(Minecraft client) {
        return this.plan != null && this.plan.hit() != null && this.actor == client.player
            && this.level == client.level && this.canBuild(client);
    }

    private boolean validTarget(SchematicView source, LocalPlayer player, Target target) {
        boolean leaving = this.plan != null && this.plan.hit() == null && this.level.hasChunkAt(target.pos())
            && this.level.getWorldBorder().isWithinBounds(target.pos())
            && this.level.getBlockState(target.pos()).canBeReplaced()
            && player.getBoundingBox().intersects(new AABB(target.pos()));
        return this.wantedTarget(source, target) && !this.pending.containsKey(target.pos())
            && (leaving || PlacementPlanner.canTarget(this.level, player, target.pos(), target.state()))
            && (target.slot() < PlacementPlanner.HOTBAR_SIZE || this.inventorySwap.index() == 1)
            && PlacementPlanner.suitableStack(player, target, player.getInventory().getItem(target.slot()));
    }

    private void realProgress() {
        this.idleStatus = PLANNING;
        this.obstruction = null;
        this.stall.progress();
        this.consecutiveAids = 0;
        this.nextDemandCheck = this.tick;
        this.unmet = false;
    }

    private boolean watchdog(Minecraft client, LocalPlayer player, SchematicView source, double reach) {
        boolean working = this.plan != null || this.climb != null || this.tuning != null || !this.pending.isEmpty()
            || !this.clicks.isEmpty();
        if (!working && this.tick >= this.nextDemandCheck) {
            this.nextDemandCheck = this.tick + 40;
            this.unmet = BuildDemand.nearby(this.level, player, source, reach, this.walk.index() == 1, this.inventorySwap.index() == 1);
        }
        if (!this.stall.expired(working || this.unmet, this.stuckSeconds.index())) return false;
        this.setEnabled(false); // tear down inputs and mining before sending the one-shot alarm
        player.playSound(SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(0).value(), 4.0F, 1.0F);
        player.connection.sendChat("I got stuck, stopping");
        client.gui.hud.getChat().addClientSystemMessage(Component.literal("[Schematic Builder] Stopped: no schematic progress."));
        return true;
    }

    private boolean wantedTarget(SchematicView source, Target target) {
        Target goal = target.supported();
        return goal == null
            ? source.targetAt(target.pos()) == target.state() && PlacementPlanner.placementStillValid(this.level, source, target)
            : this.temporarySupports.index() == 1 && this.level.isInWorldBounds(target.pos())
                && this.level.hasChunkAt(target.pos()) && this.level.getWorldBorder().isWithinBounds(target.pos())
                && this.level.getBlockState(target.pos()).isAir() && source.canScaffoldAt(target.pos())
                && source.targetAt(goal.pos()) == goal.state() && PlacementPlanner.placementStillValid(this.level, source, goal)
                && this.level.getBlockState(goal.pos()).canBeReplaced();
    }

    private double reach(LocalPlayer player) {
        return Math.min(this.range.value(), player.blockInteractionRange());
    }

    private SchematicView openSource() {
        try {
            return SchematicView.open();
        } catch (LinkageError incompatible) {
            this.apiFailed = true;
            this.setEnabled(false);
            ExampleMod.LOGGER.warn("Schematic Builder could not link the installed Litematica/MaLiLib API", incompatible);
            return null;
        }
    }

    private void defer(BlockPos pos, long ticks) {
        this.retryAt.put(pos, this.tick + ticks);
        this.dropPlan();
        this.nextScan = this.tick + 1;
    }

    private void dropPlan() {
        this.jumpStarted = -1;
        if (this.cleanup) this.leaves.cancel(Minecraft.getInstance());
        this.cleanup = false;
        this.tuning = null;
        this.tuningHit = null;
        this.plan = null;
        this.plannedEyes = null;
        this.climb = null;
        this.climbJumped = false;
    }

    private void reset() {
        this.dropPlan();
        this.releaseCamera();
        this.movement.endKeys();
        this.layerProgress.reset();
        this.auction.reset(Minecraft.getInstance());
        this.crafter.reset(Minecraft.getInstance());
        this.crafterPos = null;
        this.clicks.clear();
        this.retryAt.clear();
        this.pending.clear();
        this.actor = null;
        this.level = null;
        this.revision = null;
        this.layerRevision = null;
        this.climbBase = null;
        this.resetFocus();
        this.cancelStep();
        this.tick = this.nextPlacement = this.nextScan = this.nextAuctionScan = 0;
        this.swapStage = 0;
        this.restUntil = this.nextRestCheck = 0;
        this.nextAid = this.nextPriorityCheck = 0;
        this.realProgress();
    }

    @Override
    public void render(LevelRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (this.preview.index() == 0 || this.actor != client.player || this.level != client.level || !this.canBuild(client)) return;
        if (this.plan == null && this.climb == null && this.tuning == null && !this.cleanup) {
            if (this.obstruction != null && this.stepOnto == null && this.level.hasChunkAt(this.obstruction)) {
                Gizmos.cuboid(new AABB(this.obstruction).inflate(0.003),
                    GizmoStyle.stroke(0xFFFFB260, 2.0F)).setAlwaysOnTop();
            }
            return;
        }
        if (this.cleanup || this.tuning != null) {
            BlockPos pos = this.cleanup ? this.leaves.target() : this.tuning.pos();
            if (pos != null) Gizmos.cuboid(new AABB(pos).inflate(0.002),
                GizmoStyle.stroke(this.cleanup ? 0xFFE0AE78 : 0xFF81DBFF, 2.0F)).setAlwaysOnTop();
            return;
        }
        if (this.climb != null) {
            Gizmos.cuboid(new AABB(this.climb.pos()).inflate(0.002), GizmoStyle.stroke(0xFFA8ED69, 2.0F)).setAlwaysOnTop();
            return;
        }
        boolean placing = this.plan.hit() != null;
        AABB block = new AABB(this.plan.target().pos()).inflate(0.002);
        int color = this.plan.target().supported() != null ? 0xFFA8ED69 : placing ? 0xFF76E7CD : 0xFFFFCF78;
        Gizmos.cuboid(block, GizmoStyle.stroke(color, 2.0F)).setAlwaysOnTop();
        if (!placing) {
            if (!this.plan.route().isEmpty()) {
                Vec3 from = client.player.position().add(0, 0.06, 0);
                for (int i = this.waypointIndex; i < Math.min(this.waypointIndex + 8, this.plan.route().size()); i++) {
                    Vec3 to = this.plan.route().get(i).add(0, 0.06, 0);
                    Gizmos.line(from, to, 0xD076E7CD, 1.55F);
                    from = to;
                }
            }
            return;
        }
        var hit = this.plan.hit();
        var face = hit.getDirection();
        Vec3 point = hit.getLocation().add(face.getStepX() * 0.012, face.getStepY() * 0.012, face.getStepZ() * 0.012);
        double x = face.getStepX() != 0 ? 0.004 : 0.16;
        double y = face.getStepY() != 0 ? 0.004 : 0.16;
        double z = face.getStepZ() != 0 ? 0.004 : 0.16;
        AABB marker = new AABB(point.x - x, point.y - y, point.z - z, point.x + x, point.y + y, point.z + z);
        Gizmos.cuboid(marker, GizmoStyle.stroke(0xFFFFF1A2, 2.2F)).setAlwaysOnTop();
    }
}
