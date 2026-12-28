/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.fluids;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import javax.annotation.Nullable;
import java.util.*;
import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.fluid.*;
import com.electrifiedded.archaiclib.modern.fluid.pipe.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.wrench.*;
import com.electrifiedded.archaiclib.modern.logistics.*;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraft.util.SoundCategory;
import com.electrifiedded.archaiclib.modern.goggles.IGoggleInfo;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraft.entity.item.EntityItem;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import com.electrifiedded.create.logistics.TileFunnel;

/** Items roll over it and lose their fluid on the way. */
public class TileDrain extends TileModern implements ISideInput, IGoggleInfo {
    private static final int TIME = 20, POURS_AT = 5;
    @Nullable public Carried held;
    private int ticks;
    private float level = -1, levelBefore;
    public final FluidTank tank = new FluidTank(1500) { @Override protected void onContentsChanged() { if (world != null && !world.isRemote) { sync(); world.updateComparatorOutputLevel(pos, getBlockType()); } } };

    int signal() { return tank.getFluidAmount() == 0 ? 0 : tank.getFluidAmount() * 14 / tank.getCapacity() + 1; }
    public float level(float partial) { return levelBefore + (level - levelBefore) * partial; }

    /** @return what does not fit; the stack stays as it is */
    ItemStack put(ItemStack s, EnumFacing moving, boolean simulate) {
        if (held != null || s.isEmpty() || moving.getAxis() == Axis.Y) return s;
        int n = s.getCount() > 1 && FluidItems.empty(s) != null ? 1 : s.getCount();
        if (!simulate) {
            held = new Carried(ItemHandlerHelper.copyStackWithSize(s, n));
            held.from = moving;
            held.position = held.prevPosition = 0;
            ticks = 0;
            sync();
        }
        return ItemHandlerHelper.copyStackWithSize(s, s.getCount() - n);
    }

    @Override public boolean takesMoving(EnumFacing moving) { return moving.getAxis() != Axis.Y; }
    @Override public ItemStack slideIn(Carried c, EnumFacing moving, boolean simulate) { return put(c.stack, moving, simulate); }

    @Override
    protected void serverTick() {
        if (held == null) { ticks = 0; return; }
        if (ticks > 0) { held.prevPosition = .5f; ticks--; empty(); return; }
        if (!roll()) return;
        if (held.position < 1) { ticks = TIME; sync(); return; }
        leave();
    }

    /** @return whether it has come to the middle with something in it, or to the end */
    private boolean roll() {
        held.prevPosition = held.position;
        held.position += 1 / 8f;
        if (held.position >= 1) { held.position = 1; return true; }
        if (held.prevPosition >= .5f || held.position < .5f || FluidItems.empty(held.stack) == null) return false;
        held.position = .5f;
        return true;
    }

    private void empty() {
        if (ticks < POURS_AT) return;
        FluidItems.Emptied e = FluidItems.empty(held.stack);
        if (e == null) { ticks = 0; sync(); return; }
        // no room: wait
        if (tank.fillInternal(e.fluid().copy(), false) != e.fluid().amount) { ticks = TIME; return; }
        if (ticks > POURS_AT) return;
        tank.fillInternal(e.fluid().copy(), true);
        com.electrifiedded.create.AllAwards.give(this, "drain");
        world.playSound(null, pos, e.fluid().getFluid().getEmptySound(e.fluid()), SoundCategory.BLOCKS, .5f, 1);
        if (e.rest().isEmpty()) held = null; else held.stack = e.rest();
        sync();
    }

    private void leave() {
        EnumFacing d = held.from;
        ItemStack rest = TileFunnel.takeOff(world, pos, held.stack);
        BlockPos to = pos.offset(d);
        if (rest == null) {
            if (!world.isBlockLoaded(to)) return;
            TileEntity t = world.getTileEntity(to);
            if (t instanceof ISideInput) {
                if (!((ISideInput) t).takesMoving(d)) return;
                rest = ((ISideInput) t).slideIn(held, d, false);
                if (t instanceof TileDrain && rest.getCount() < held.stack.getCount()) com.electrifiedded.create.AllAwards.give(this, "chained_drain");
            } else if (world.getBlockState(to).isSideSolid(world, to, d.getOpposite())) return;
            else {
                EntityItem e = new EntityItem(world, pos.getX() + .5 + d.getXOffset() * .75, pos.getY() + 1, pos.getZ() + .5 + d.getZOffset() * .75, held.stack);
                e.motionX = d.getXOffset() / 8d; e.motionY = 1 / 8d; e.motionZ = d.getZOffset() / 8d;
                e.setDefaultPickupDelay();
                e.velocityChanged = true;
                world.spawnEntity(e);
                rest = ItemStack.EMPTY;
            }
        }
        if (rest.getCount() == held.stack.getCount()) return;
        if (rest.isEmpty()) held = null; else held.stack = rest;
        sync();
    }

    @Override
    protected void clientTick() {
        float to = (float) tank.getFluidAmount() / tank.getCapacity();
        if (level < 0) level = to;
        levelBefore = level;
        level += (to - level) * .5f;
        if (held == null) return;
        if (ticks > 0) { held.prevPosition = .5f; ticks--; return; }
        roll();
    }

    /** pipes only take from it */
    private final IFluidHandler out = new IFluidHandler() {
        @Override public net.minecraftforge.fluids.capability.IFluidTankProperties[] getTankProperties() { return tank.getTankProperties(); }
        @Override public int fill(FluidStack f, boolean really) { return 0; }
        @Override public FluidStack drain(FluidStack f, boolean really) { return tank.drain(f, really); }
        @Override public FluidStack drain(int n, boolean really) { return tank.drain(n, really); }
    };
    private IItemHandler in(EnumFacing side) {
        return new IItemHandler() {
            @Override public int getSlots() { return 1; }
            @Override public int getSlotLimit(int i) { return 64; }
            @Override public ItemStack getStackInSlot(int i) { return held == null ? ItemStack.EMPTY : held.stack; }
            @Override public ItemStack insertItem(int i, ItemStack s, boolean simulate) { return put(s, side.getOpposite(), simulate); }
            @Override public ItemStack extractItem(int i, int n, boolean simulate) { return ItemStack.EMPTY; }
        };
    }
    @Override public boolean hasCapability(Capability<?> c, @Nullable EnumFacing f) { return getCapability(c, f) != null; }
    @Override
    public <T> T getCapability(Capability<T> c, @Nullable EnumFacing f) {
        if (c == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY && f != EnumFacing.UP) return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(out);
        if (c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY && f != null && f.getAxis() != Axis.Y) return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(in(f));
        return super.getCapability(c, f);
    }
    @Override public boolean addGoggleLines(List<String> l, boolean sneaking) { return FluidText.contents(l, tank); }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setInteger("ProcessingTicks", ticks);
        t.setTag("Tank", tank.writeToNBT(new NBTTagCompound()));
        if (held != null) t.setTag("HeldItem", held.write());
        return super.writeToNBT(t);
    }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        ticks = t.getInteger("ProcessingTicks");
        tank.setFluid(FluidStack.loadFluidStackFromNBT(t.getCompoundTag("Tank")));
        held = t.hasKey("HeldItem") ? Carried.read(t.getCompoundTag("HeldItem")) : null;
    }
}
