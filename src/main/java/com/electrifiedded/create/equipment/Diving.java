/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.equipment;

import net.minecraft.block.material.Material;
import net.minecraft.enchantment.*;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Enchantments;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.*;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Copper helmet and boots: air from the backtank, and feet on the ground of the sea. */
public class Diving extends ItemArmor {
    public Diving(ArmorMaterial m, EntityEquipmentSlot s) { super(m, 0, s); }
    @Override public boolean canApplyAtEnchantingTable(ItemStack s, Enchantment e) { return e != Enchantments.AQUA_AFFINITY && super.canApplyAtEnchantingTable(s, e); }

    static boolean worn(EntityLivingBase e, EntityEquipmentSlot s) { return e.getItemStackFromSlot(s).getItem() instanceof Diving; }

    @SubscribeEvent
    public static void live(LivingEvent.LivingUpdateEvent ev) {
        EntityLivingBase e = ev.getEntityLiving();
        if (!e.isInWater()) return;
        if (!e.world.isRemote && worn(e, EntityEquipmentSlot.HEAD) && e.isInsideOfMaterial(Material.WATER)) {
            ItemStack t = Air.tank(e);
            if (Air.in(t) > 0) {
                if (e.world.getTotalWorldTime() % 20 == 0) Air.use(e, t, 1);
                e.setAir(300);
                if (e instanceof EntityPlayer) com.electrifiedded.create.AllAwards.give((EntityPlayer) e, "diving_suit");
            }
        }
        // a player moves on their own side, see the client's part
        if (!(e instanceof EntityPlayer) && !e.world.isRemote && worn(e, EntityEquipmentSlot.FEET)) sink(e, false, false);
    }
    public static void sink(EntityLivingBase e, boolean jumps, boolean walks) {
        e.onGround |= e.collidedVertically;
        if (jumps && e.onGround) { e.motionY += .5; e.onGround = false; }
        else e.motionY -= .05;
        if (!walks || e.motionX * e.motionX + e.motionZ * e.motionZ >= .145 * .145) return;
        e.motionX *= 1.3; e.motionZ *= 1.3;
    }
    public static boolean sinks(EntityPlayer p) { return p.isInWater() && !p.capabilities.isFlying && worn(p, EntityEquipmentSlot.FEET); }

    /** the helmet counts as aqua affinity */
    @SubscribeEvent
    public static void dig(PlayerEvent.BreakSpeed e) {
        EntityPlayer p = e.getEntityPlayer();
        if (worn(p, EntityEquipmentSlot.HEAD) && p.isInsideOfMaterial(Material.WATER) && !EnchantmentHelper.getAquaAffinityModifier(p)) e.setNewSpeed(e.getNewSpeed() * 5);
    }
}
