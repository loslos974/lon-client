package com.example.examplemod.client;

import com.example.examplemod.client.module.Module;
import com.example.examplemod.mixin.FishingBite;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import static com.example.examplemod.client.module.ModuleManager.*;

/** Single owner of optional construction, farming and fishing actions. */
final class Toolbelt {
    private int original=-1, torchSlot=-1, nextTorch, nextUse, nextSupply, recast=-1, rodSlot, death;
    private BlockPos lastTorch;
    private BlockPos replant;
    private int plantUntil;
    private net.minecraft.world.level.block.Block crop;
    private boolean torchPlaced, sentRespawn;
    private Object hook;
    private int mountId=-1;

    void clear(){
        original=torchSlot=recast=mountId=-1;
        death=nextTorch=nextUse=nextSupply=0;
        hook=lastTorch=null;
        replant=null;crop=null;
        torchPlaced=sentRespawn=false;
    }
    void observe(Minecraft mc){
        if(mc.player==null||mc.level==null)return;
        LocalPlayer p=mc.player;
        if(mc.screen instanceof DeathScreen && p.isDeadOrDying()){
            if(RESPAWN.isEnabled() && !sentRespawn && !mc.level.getLevelData().isHardcore()
                    && mc.isWindowActive() && death++>=RESPAWN.value("Delay")*20){
                sentRespawn=true;
                p.respawn();
            }
        }else{death=0;sentRespawn=false;}
        if(!FISH.isEnabled()||!p.getMainHandItem().is(Items.FISHING_ROD)||mc.screen!=null
                || mc.options.keyUse.isDown()||!mc.isWindowActive()||p.getInventory().getSelectedSlot()!=rodSlot)recast=-1;
        if(p.fishing==null)hook=null;
        if(!MOUNT.isActive())mountId=-1;
        if(!HARVEST.isActive() || mc.screen!=null || p.tickCount>plantUntil)replant=null;
    }

    boolean act(Minecraft mc,Module requested,boolean free,boolean building){
        var p=mc.player;
        if(p==null||!free||p.isSpectator()||!InventoryTools.ready(p)||p.isUsingItem()
                ||mc.options.keyUse.isDown()||mc.options.keyAttack.isDown()||mc.gameMode.isDestroying()){
            // Never undo a manual slot change or click through an open menu.
            if(p==null||mc.screen!=null||!free){original=torchSlot=-1;torchPlaced=false;}
            return false;
        }
        if(requested==PICK_BLOCK){
            if(Bridge.active())Bridge.clear();
            pick(mc);original=torchSlot=-1;torchPlaced=false;return true;
        }
        if(requested!=null || building){original=torchSlot=-1;torchPlaced=false;return false;}
        if(torchSlot>=0)return torch(mc);
        if(AUTISM_SCAFFOLD.isEnabled()||SCAFFOLD.isEnabled())return false;
        var stack=p.getMainHandItem();
        int tick=p.tickCount;
        if(tick>=nextUse){
            if(fish(mc,stack))return true;
            if(HARVEST.isActive() && harvest(mc))return true;
            if(DOORS.isEnabled() && stack.isEmpty() && p.getOffhandItem().isEmpty() && mc.options.keyUp.isDown()
                    && !p.isShiftKeyDown() && mc.hitResult instanceof BlockHitResult h && h.getType()==HitResult.Type.BLOCK
                    && p.getEyePosition().distanceToSqr(h.getLocation())<6.25){
                var door=mc.level.getBlockState(h.getBlockPos());
                if(door.is(net.minecraft.tags.BlockTags.WOODEN_DOORS)
                        && !door.getValue(net.minecraft.world.level.block.DoorBlock.OPEN)){
                    nextUse=tick+8;
                    if(mc.gameMode.useItemOn(p,InteractionHand.MAIN_HAND,h).consumesAction())p.swing(InteractionHand.MAIN_HAND);
                    return true;
                }
            }
            if(XP_THROW.isActive() && stack.is(Items.EXPERIENCE_BOTTLE)
                    && (!XP_THROW.on("Look down only") || p.getXRot()>=60) && needsRepair(p)){
                nextUse=tick+XP_THROW.value("Interval");
                return use(mc);
            }
            if(MOUNT.isActive() && stack.isEmpty() && !p.isPassenger() && mc.hitResult instanceof EntityHitResult hit){
                Entity e=hit.getEntity();
                if((e instanceof AbstractBoat||e instanceof AbstractMinecart) && e.getPassengers().isEmpty()
                        && mountId!=e.getId() && p.isWithinEntityInteractionRange(e,0) && p.hasLineOfSight(e)){
                    mountId=e.getId();
                    return interact(mc,e);
                }
            }
            if((SHEAR.isActive()||BREED.isActive()) && !p.isShiftKeyDown()){
                Animal best=null;
                double nearest=Double.MAX_VALUE;
                for(Animal a:mc.level.getEntitiesOfClass(Animal.class,p.getBoundingBox().inflate(p.entityInteractionRange()))){
                    if(!a.isAlive() || !p.isWithinEntityInteractionRange(a,0) || !p.hasLineOfSight(a))continue;
                    boolean cut=SHEAR.isActive() && stack.is(Items.SHEARS) && a instanceof Sheep sheep && sheep.readyForShearing()
                        && (!SHEAR.on("Protect shears") || stack.getMaxDamage()-stack.getDamageValue()>2);
                    boolean feed=BREED.isActive() && stack.getCount()>BREED.value("Reserve") && a.getAge()==0 && a.canFallInLove() && a.isFood(stack);
                    double d=a.distanceToSqr(p);
                    if((feed||cut)&&d<nearest){nearest=d;best=a;}
                }
                if(best!=null)return interact(mc,best);
            }
        }
        if(TOWER.isEnabled() && mc.options.keyJump.isDown() && !p.isShiftKeyDown() && !p.onGround()
                && !p.getAbilities().flying && !p.isPassenger() && !p.isInWater() && !p.isFallFlying()
                && stack.getItem() instanceof BlockItem b && b.getBlock().defaultBlockState().isCollisionShapeFullBlock(mc.level,p.blockPosition())){
            BlockPos cell=p.blockPosition().below();
            if((!TOWER.on("Center only")||Math.abs(p.getX()-cell.getX()-.5)<.25 && Math.abs(p.getZ()-cell.getZ()-.5)<.25)
                    && mc.level.getBlockState(cell).isAir() && SiteWork.place(mc,cell))return true;
        }
        if(BLOCK_REFILL.isEnabled() && tick>=nextSupply && stack.getItem() instanceof BlockItem
                && stack.getCount()<=BLOCK_REFILL.value("At count") && !p.getAbilities().instabuild){
            nextSupply=tick+8;
            int best=-1,count=stack.getCount();
            for(int i=9;i<36;i++){
                var candidate=p.getInventory().getItem(i);
                if(candidate.is(stack.getItem()) && candidate.getCount()>count
                        && (!BLOCK_REFILL.on("Same components")||ItemStack.isSameItemSameComponents(stack,candidate))){
                    count=candidate.getCount();best=i;
                }
            }
            if(best>=0){swap(mc,best);return true;}
        }
        return TORCH.isEnabled() && tick>=nextTorch && torch(mc);
    }

    private static boolean needsRepair(LocalPlayer p){
        var enchantment=p.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
            .getOrThrow(net.minecraft.world.item.enchantment.Enchantments.MENDING);
        for(var slot:net.minecraft.world.entity.EquipmentSlot.values()){
            var gear=p.getItemBySlot(slot);
            if(gear.isDamaged() && (gear.getMaxDamage()-gear.getDamageValue())*100L<gear.getMaxDamage()*(long)XP_THROW.value("Goal")
                    && net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(enchantment,gear)>0)return true;
        }
        return false;
    }
    private boolean harvest(Minecraft mc){
        var p=mc.player;
        if(p.getAbilities().instabuild)return false;
        if(replant!=null){
            if(!HARVEST.on("Replant") || !(p.getMainHandItem().getItem() instanceof BlockItem seeds)
                    || seeds.getBlock()!=crop || !p.isWithinBlockInteractionRange(replant,0)){
                replant=null;return false;
            }
            if(mc.level.getBlockState(replant).isAir()){
                SiteWork.place(mc,replant);
                replant=null;
            }
            return true;
        }
        if(!(mc.hitResult instanceof BlockHitResult hit) || hit.getType()!=HitResult.Type.BLOCK)return false;
        var pos=hit.getBlockPos();
        var state=mc.level.getBlockState(pos);
        if(!(state.getBlock() instanceof net.minecraft.world.level.block.CropBlock plant) || !plant.isMaxAge(state))return false;
        if(!mc.gameMode.startDestroyBlock(pos,hit.getDirection()))return false;
        p.swing(InteractionHand.MAIN_HAND);
        nextUse=p.tickCount+2;
        if(HARVEST.on("Replant")){replant=pos.immutable();crop=plant;plantUntil=p.tickCount+8;}
        return true;
    }
    private static void pick(Minecraft mc){
        if(!(mc.hitResult instanceof BlockHitResult h)||h.getType()!=HitResult.Type.BLOCK)return;
        var item=mc.level.getBlockState(h.getBlockPos()).getBlock().asItem();
        if(item==Items.AIR)return;
        var inv=mc.player.getInventory();
        int index=InventoryTools.find(inv,0,PICK_BLOCK.on("Inventory")?36:9,s->s.is(item));
        if(index<0){ExampleModClient.instance.notice("No matching block");return;}
        if(index<9)inv.setSelectedSlot(index);else swap(mc,index);
    }
    private static void swap(Minecraft mc,int slot){
        var p=mc.player;
        mc.gameMode.handleInventoryMouseClick(p.inventoryMenu.containerId, InventoryTools.menuSlot(slot),
            p.getInventory().getSelectedSlot(),ClickType.SWAP,p);
    }
    private static boolean use(Minecraft mc){
        if(!mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND).consumesAction())return false;
        mc.player.swing(InteractionHand.MAIN_HAND);
        return true;
    }
    private boolean interact(Minecraft mc,Entity e){
        nextUse=mc.player.tickCount+5;
        if(!mc.gameMode.interact(mc.player,e,InteractionHand.MAIN_HAND).consumesAction())return false;
        mc.player.swing(InteractionHand.MAIN_HAND);
        return true;
    }
    private boolean fish(Minecraft mc,ItemStack held){
        var p=mc.player;
        if(!FISH.isEnabled()||!held.is(Items.FISHING_ROD))return false;
        if(FISH.on("Protect rod")&&held.getMaxDamage()-held.getDamageValue()<=5){recast=-1;return false;}
        if(p.fishing!=null && hook!=p.fishing && ((FishingBite)p.fishing).lon11$biting()){
            hook=p.fishing;
            rodSlot=p.getInventory().getSelectedSlot();
            recast=use(mc)?p.tickCount+FISH.value("Recast"):-1;
            return true;
        }
        if(recast>=0 && p.tickCount>=recast){
            recast=-1;
            if(p.fishing==null)return use(mc);
        }
        return false;
    }

    static boolean dark(Minecraft mc,BlockPos pos,int max,boolean sky){
        return mc.level.hasChunkAt(pos) && mc.level.getBlockState(pos).isAir()
            && mc.level.getBlockState(pos.above()).isAir()
            && mc.level.getBlockState(pos.below()).isFaceSturdy(mc.level,pos.below(),Direction.UP)
            && (sky?mc.level.getMaxLocalRawBrightness(pos):mc.level.getBrightness(LightLayer.BLOCK,pos))<=max;
    }
    private boolean torch(Minecraft mc){
        var p=mc.player;
        var inv=p.getInventory();
        int current=inv.getSelectedSlot();
        if(torchSlot>=0 && current!=torchSlot){original=torchSlot=-1;torchPlaced=false;nextTorch=p.tickCount+20;return false;}
        BlockPos pos=p.blockPosition();
        boolean place=TORCH.isEnabled()&&!torchPlaced&&p.onGround()&&!p.isShiftKeyDown()&&!p.isPassenger()
            && (lastTorch==null||!lastTorch.closerThan(pos,TORCH.value("Spacing")))
            && dark(mc,pos,TORCH.value("Max light"),TORCH.on("Check sky"));
        if(torchSlot<0){
            nextTorch=p.tickCount+6;
            if(!place)return false;
            int index=InventoryTools.find(inv,0,9,s->s.is(Items.TORCH));
            if(index<0)return false;
            original=current;torchSlot=index;inv.setSelectedSlot(index);
            return true;
        }
        if(place && p.getMainHandItem().is(Items.TORCH) && SiteWork.place(mc,pos)){
            lastTorch=pos;torchPlaced=true;
            return true;
        }
        if(TORCH.on("Switch back") && original>=0)inv.setSelectedSlot(original);
        original=torchSlot=-1;
        torchPlaced=false;
        nextTorch=p.tickCount+10;
        return true;
    }
}
