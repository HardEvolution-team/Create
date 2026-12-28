/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.packages;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.gui.*;
import com.electrifiedded.archaiclib.modern.net.TileMessages;
import com.electrifiedded.create.*;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.init.*;
import net.minecraft.inventory.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.items.*;

import javax.annotation.*;
import java.util.*;

import com.electrifiedded.archaiclib.modern.item.ModernItem;
import com.electrifiedded.archaiclib.modern.logistics.*;

import net.minecraft.entity.item.EntityItem;

/** A package in the world. An item entity, so belts, chutes and funnels take it like any other; but players pick it up by hand, and a blow bursts it. */
public class EntityBox extends EntityItem {
    public EntityBox(World w) { super(w); setSize(.75f, .75f); setNoDespawn(); }
    public EntityBox(World w, double x, double y, double z, ItemStack s) {
        super(w, x, y, z, s);
        setNoDespawn();
        fit();
        setPosition(x, y, z);
        rotationYaw = prevRotationYaw = rand.nextFloat() * 360;
        motionX = motionY = motionZ = 0;
    }
    private void fit() { if (getItem().getItem() instanceof Box) { Box b = (Box) getItem().getItem(); if (width != b.width / 16f || height != b.height / 16f) setSize(b.width / 16f, b.height / 16f); } }
    @Override public void setItem(ItemStack s) { super.setItem(s); fit(); }
    @Override public void notifyDataManagerChange(net.minecraft.network.datasync.DataParameter<?> k) { super.notifyDataManagerChange(k); if (!getItem().isEmpty()) fit(); }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) return;
        if (!world.isRemote && isInWater()) { burst(); return; }
        // boxes stand on each other and give way to the living
        for (Entity e : world.getEntitiesWithinAABBExcludingEntity(this, getEntityBoundingBox())) {
            if (e.noClip || e.isRiding() || !(e instanceof EntityLivingBase || e instanceof EntityBox)) continue;
            double x = posX - e.posX, z = posZ - e.posZ, d = Math.max(.1, Math.sqrt(x * x + z * z));
            motionX += x / d * .05;
            motionZ += z / d * .05;
        }
    }
    @Override public void onCollideWithPlayer(EntityPlayer p) {}
    @Override public boolean canBeCollidedWith() { return !isDead; }
    @Override public boolean canBeAttackedWithItem() { return true; }
    @Override public boolean canBePushed() { return true; }
    @Override public ItemStack getPickedResult(RayTraceResult r) { return getItem().copy(); }
    @Override
    public boolean processInitialInteract(EntityPlayer p, EnumHand h) {
        if (!p.getHeldItem(h).isEmpty() || isDead) return false;
        if (world.isRemote) return true;
        p.setHeldItem(h, getItem().copy());
        world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, .2f, .75f + rand.nextFloat());
        setDead();
        return true;
    }
    @Override
    public boolean attackEntityFrom(DamageSource s, float n) {
        if (world.isRemote || isDead || isEntityInvulnerable(s) || s == DamageSource.FALL || s == DamageSource.IN_WALL) return false;
        if (s == DamageSource.OUT_OF_WORLD) { setDead(); return false; }
        if (s.getTrueSource() instanceof EntityPlayer && !((EntityPlayer) s.getTrueSource()).capabilities.allowEdit) return false;
        if (s.isFireDamage() && !isBurning()) { setFire(5); return false; }
        burst();
        return false;
    }
    private void burst() {
        setDead();
        world.playSound(null, posX, posY, posZ, Box.POP, SoundCategory.BLOCKS, 1, 1);
        ((WorldServer) world).spawnParticle(EnumParticleTypes.ITEM_CRACK, posX, posY + height / 2, posZ, 20, .2, .2, .2, .1, Item.getIdFromItem(getItem().getItem()), 0);
        for (ItemStack s : Box.unpacked(world, getItem(), posX, posY, posZ)) { EntityItem e = new EntityItem(world, posX, posY, posZ, s); e.setDefaultPickupDelay(); world.spawnEntity(e); }
    }
}
