package com.example.examplemod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import static com.example.examplemod.client.module.ModuleManager.*;

/** Pantheon-inspired travel helpers. Never switch the player's selected slot. */
final class FlightKit {
    private LocalPlayer owner;
    private ItemStack charging;
    private int nextRocket, nextCharge;

    boolean holding(Minecraft mc) {
        return charging!=null && mc.player==owner && owner.isUsingItem() && owner.getUseItem()==charging
                && AUTO_TRIDENT.isEnabled() && ExampleModClient.playing(mc)
                && owner.getTicksUsingItem()<AUTO_TRIDENT.value("Charge ticks");
    }

    boolean tick(Minecraft mc, boolean free) {
        LocalPlayer p=mc.player;
        if (owner!=p) {
            owner=p;
            charging=null;
            nextRocket=nextCharge=0;
        }
        if (p==null || mc.gameMode==null) return false;
        if (charging!=null) {
            if (!p.isUsingItem() || p.getUseItem()!=charging || mc.options.keyUse.isDown()) {
                charging=null;
                return false;
            }
            if (!AUTO_TRIDENT.isEnabled() || p.getTicksUsingItem()>=AUTO_TRIDENT.value("Charge ticks")) {
                mc.gameMode.releaseUsingItem(p);
                charging=null;
                nextCharge=p.tickCount+3;
            }
            return true;
        }
        if (!free || p.isUsingItem() || mc.options.keyAttack.isDown() || mc.options.keyUse.isDown()
                || mc.screen!=null || mc.gameMode.isDestroying() || p.isSpectator()) return false;
        ItemStack main=p.getMainHandItem();
        if (AUTO_TRIDENT.isEnabled() && main.is(Items.TRIDENT) && p.tickCount>=nextCharge
                && p.isInWaterOrRain() && main.getMaxDamage()>0
                && (main.getMaxDamage()-main.getDamageValue())*100>main.getMaxDamage()*AUTO_TRIDENT.value("Min durability")) {
            var riptide=p.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.RIPTIDE);
            if (EnchantmentHelper.getItemEnchantmentLevel(riptide,main)>0) {
                nextCharge=p.tickCount+4;
                mc.gameMode.useItem(p,InteractionHand.MAIN_HAND);
                if (p.isUsingItem() && p.getUseItem()==main) charging=main;
                return charging!=null;
            }
        }
        if (!AUTO_FIREWORK.isEnabled() || ELYTRA_MACE.isEnabled() && ELYTRA_MACE.on("Boost") || !p.isFallFlying() || p.tickCount<nextRocket) return false;
        InteractionHand hand=main.is(Items.FIREWORK_ROCKET)?InteractionHand.MAIN_HAND:InteractionHand.OFF_HAND;
        ItemStack rockets=p.getItemInHand(hand);
        if (!rockets.is(Items.FIREWORK_ROCKET)) return false;
        nextRocket=p.tickCount+AUTO_FIREWORK.value("Delay");
        if (AUTO_FIREWORK.on("Restock") && rockets.getCount()==1 && p.containerMenu==p.inventoryMenu
                && p.containerMenu.getCarried().isEmpty() && !p.getAbilities().instabuild) {
            int best=-1, count=1;
            for (int i=9;i<36;i++) {
                ItemStack stack=p.getInventory().getItem(i);
                if (stack.getCount()>count && ItemStack.isSameItemSameComponents(stack,rockets)) {
                    count=stack.getCount();
                    best=i;
                }
            }
            if (best>=0) {
                int slot=hand==InteractionHand.MAIN_HAND?p.getInventory().getSelectedSlot():40;
                mc.gameMode.handleInventoryMouseClick(p.containerMenu.containerId,best,slot,ClickType.SWAP,p);
                nextRocket=p.tickCount+2;
                return true;
            }
        }
        mc.gameMode.useItem(p,hand);
        return true;
    }
}
