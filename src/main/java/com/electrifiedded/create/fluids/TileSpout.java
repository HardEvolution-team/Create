/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.fluids;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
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
import com.electrifiedded.create.AllContent;
import com.electrifiedded.archaiclib.modern.logistics.*;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraft.util.SoundCategory;
import com.electrifiedded.archaiclib.modern.goggles.IGoggleInfo;
import com.electrifiedded.archaiclib.modern.client.FluidParticle;

/** Fills items on a belt or depot two blocks below. */
public class TileSpout extends TileModern implements IItemProcessor, IGoggleInfo {
    private static final int TIME = 20, POURS_AT = 5;
    public final FluidTank tank = new FluidTank(1000) { @Override protected void onContentsChanged() { if (world != null && !world.isRemote) { sync(); world.updateComparatorOutputLevel(pos, getBlockType()); } } };
    /** counts down; -1 = nothing to do */
    public int ticks = -1;
    private float level = -1, levelBefore;
    /** what was poured, for the drops; sent once */
    @Nullable private FluidStack splash;

    int signal() { return tank.getFluidAmount() == 0 ? 0 : tank.getFluidAmount() * 14 / tank.getCapacity() + 1; }
    public float level(float partial) { return levelBefore + (level - levelBefore) * partial; }

    @Override protected void serverTick() { if (ticks >= 0) { ticks--; markDirty(); } }

    @Override
    public Result received(Carried c, IItemCarrier on) {
        if (!FluidItems.canFill(c.stack)) return Result.PASS;
        if (tank.getFluidAmount() == 0) return Result.HOLD;
        return FluidItems.needs(c.stack, tank.getFluid()) < 0 ? Result.PASS : Result.HOLD;
    }

    @Override
    public Result held(Carried c, IItemCarrier on) {
        if (ticks != -1 && ticks != POURS_AT) return Result.HOLD;
        if (!FluidItems.canFill(c.stack)) return Result.PASS;
        FluidStack f = tank.getFluid();
        if (f == null || f.amount == 0) return Result.HOLD;
        int n = FluidItems.needs(c.stack, f);
        if (n < 0) return Result.PASS;
        if (n > f.amount) return Result.HOLD;
        if (ticks == -1) {
            ticks = TIME;
            world.playSound(null, pos, AllContent.SPOUTING, SoundCategory.BLOCKS, .75f, .9f + .2f * world.rand.nextFloat());
            sync();
            return Result.HOLD;
        }
        splash = f.copy();
        ItemStack out = FluidItems.fill(c.stack, f, world.rand);
        List<Carried> made = new ArrayList<>();
        if (!out.isEmpty()) made.add(c.with(out));
        Carried left = null;
        if (c.stack.getCount() > 1) { left = c.copy(); left.stack.shrink(1); }
        tank.drainInternal(n, true);
        com.electrifiedded.create.AllAwards.give(this, "spout");
        String[] foods = {"chocolate_glazed_berries", "honeyed_apple", "sweet_roll"};
        String made1 = out.isEmpty() ? "" : String.valueOf(out.getItem().getRegistryName().getPath());
        int had = getTileData().getInteger("Foods");
        for (int i = 0; i < 3; i++) if (made1.equals(foods[i])) had |= 1 << i;
        getTileData().setInteger("Foods", had);
        if (had == 7) com.electrifiedded.create.AllAwards.give(this, "foods");
        on.replace(c, made, left);
        sync();
        return Result.HOLD;
    }

    @Override
    protected void clientTick() {
        float to = (float) tank.getFluidAmount() / tank.getCapacity();
        if (level < 0) level = to;
        levelBefore = level;
        level += (to - level) * .5f;
        if (ticks >= 0) ticks--;
        if (ticks >= 8 && tank.getFluid() != null) FluidParticle.spawn(world, tank.getFluid(), pos.getX() + .5, pos.getY() + 3 / 16d, pos.getZ() + .5, 0, -.1, 0);
    }

    // nothing goes in or out below
    private boolean has(Capability<?> c, @Nullable EnumFacing f) { return c == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY && f != EnumFacing.DOWN; }
    @Override public boolean hasCapability(Capability<?> c, @Nullable EnumFacing f) { return has(c, f) || super.hasCapability(c, f); }
    @Override public <T> T getCapability(Capability<T> c, @Nullable EnumFacing f) { return has(c, f) ? CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(tank) : super.getCapability(c, f); }
    @Override public boolean addGoggleLines(List<String> l, boolean sneaking) { return FluidText.contents(l, tank); }
    @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).expand(0, -2, 0); }

    @Override
    public NBTTagCompound getUpdateTag() {
        NBTTagCompound t = super.getUpdateTag();
        if (splash != null) t.setTag("Splash", splash.writeToNBT(new NBTTagCompound()));
        splash = null;
        return t;
    }
    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setInteger("ProcessingTicks", ticks);
        t.setTag("Tank", tank.writeToNBT(new NBTTagCompound()));
        return super.writeToNBT(t);
    }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        ticks = t.hasKey("ProcessingTicks") ? t.getInteger("ProcessingTicks") : -1;
        tank.setFluid(FluidStack.loadFluidStackFromNBT(t.getCompoundTag("Tank")));
        if (world == null || !world.isRemote || !t.hasKey("Splash")) return;
        FluidStack f = FluidStack.loadFluidStackFromNBT(t.getCompoundTag("Splash"));
        Random r = world.rand;
        for (int i = 0; i < 20; i++)
            FluidParticle.spawn(world, f, pos.getX() + .5, pos.getY() - 2 + 5 / 16d + 1, pos.getZ() + .5, (r.nextDouble() - .5) * .25, r.nextDouble() * .125, (r.nextDouble() - .5) * .25);
    }
}
