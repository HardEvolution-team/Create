/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.fluids;

import net.minecraft.block.state.IBlockState;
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
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.FluidTankProperties;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.minecraft.util.text.TextFormatting;

public class TileHosePulley extends TileKinetic {
    private static final int LOOKS = 10;
    /** blocks the hose hangs down */
    private float offset, before;
    private boolean moving = true, endless;
    private final FluidTank tank = new FluidTank(1500) { @Override protected void onContentsChanged() { markDirty(); } };
    private final FluidArea.Drain drain = new FluidArea.Drain(this, this::told);
    private final FluidArea.Fill fill = new FluidArea.Fill(this, this::told);

    private void told() { if (world == null || world.isRemote) return; endless = drain.isEndless() || fill.isEndless(); sync(); }
    void letGo() { drain.reset(); fill.reset(); }

    public float offset(float partial) { return Math.max(before + (offset - before) * partial, 3 / 16f); }
    /** down is positive */
    private float step() { return speed() / 512; }
    private boolean free(float o) { BlockPos p = pos.down((int) Math.ceil(o)); return p.equals(pos) || world.getBlockState(p).getBlock().isReplaceable(world, p); }

    @Override
    public void onSpeedChanged(float was) {
        super.onSpeedChanged(was);
        if (world == null) return;
        moving = speed() != 0;
        if (!moving) offset = Math.round(offset);
        else if (offset + step() < 0 || !free(offset + step())) moving = false;
        if (moving && !world.isRemote) letGo();
    }

    private void move() {
        before = offset;
        float n = offset + step();
        if (n < 0) { n = 0; moving = false; }
        if (!free(n)) { n = (int) n; moving = false; }
        if (speed() == 0) moving = false;
        offset = n;
    }

    @Override
    protected void kineticTick() {
        super.kineticTick();
        move();
        drain.tick();
        fill.tick();
        if (moving) { markDirty(); return; }
        if ((world.getTotalWorldTime() + pos.hashCode()) % LOOKS != 0) return;
        if (tank.getFluidAmount() > 0) {
            com.electrifiedded.create.AllAwards.give(this, "hose_pulley");
            if (drain.isEndless() && tank.getFluid().getFluid() == net.minecraftforge.fluids.FluidRegistry.LAVA) com.electrifiedded.create.AllAwards.give(this, "hose_pulley_lava");
        }
        if (step() > 0 && free(offset + step())) { moving = true; letGo(); }
        sync();
    }
    @Override protected void clientTick() { super.clientTick(); move(); }

    private final IFluidHandler access = new IFluidHandler() {
        private BlockPos root() { return pos.down((int) Math.ceil(offset)); }
        private boolean takes(@Nullable FluidStack f) { return f != null && (tank.getFluid() == null || tank.getFluid().isFluidEqual(f)); }

        @Override
        public IFluidTankProperties[] getTankProperties() {
            FluidStack f = tank.getFluid();
            return new IFluidTankProperties[]{new FluidTankProperties(f != null || moving ? f : drain.offers(root()), tank.getCapacity())};
        }

        @Override
        public int fill(FluidStack f, boolean really) {
            if (!takes(f) || f.amount <= 0 || WorldFluids.block(f.getFluid(), false) == null) return 0;
            int diff = f.amount;
            FluidStack rest = f.copy();
            boolean put = false;
            if (!moving && diff + tank.getFluidAmount() >= 1000 && fill.put(f.getFluid(), root(), really)) {
                drain.otherActed();
                rest.amount -= 1000;
                diff -= 1000;
                put = true;
            }
            if (diff <= 0) { if (really) tank.drain(-diff, true); return f.amount; }
            rest.amount = diff;
            // the room that the poured bucket makes
            if (put) return Math.min(f.amount, 1000 + tank.fill(rest, really));
            return tank.fill(rest, really);
        }

        @Override public FluidStack drain(FluidStack f, boolean really) { return f == null ? null : draw(f.amount, f, really); }
        @Override public FluidStack drain(int n, boolean really) { return draw(n, null, really); }

        private FluidStack draw(int n, @Nullable FluidStack only, boolean really) {
            FluidStack in = tank.getFluid();
            if (only != null && in != null && !in.isFluidEqual(only)) return null;
            if (tank.getFluidAmount() >= 1000 || moving) return tank.drain(n, really);
            FluidStack got = drain.offers(root());
            // the first question makes it look at the lake
            if (got == null) drain.pull(root(), false);
            if (got == null || in != null && !in.isFluidEqual(got)) return tank.drain(n, really);
            if (only != null && !got.isFluidEqual(only)) return null;
            if (!drain.pull(root(), really)) return tank.drain(n, really);
            fill.otherActed();
            int all = 1000 + tank.getFluidAmount(), out = Math.min(n, all);
            if (really) tank.setFluid(all > out ? new FluidStack(got, all - out) : null);
            return new FluidStack(got, out);
        }
    };

    private boolean has(Capability<?> c, @Nullable EnumFacing f) {
        if (c != CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY || world == null) return false;
        IBlockState s = world.getBlockState(pos);
        return f == null || s.getBlock() instanceof BlockHosePulley && f == BlockHosePulley.pipeSide(s);
    }
    @Override public boolean hasCapability(Capability<?> c, @Nullable EnumFacing f) { return has(c, f) || super.hasCapability(c, f); }
    @Override public <T> T getCapability(Capability<T> c, @Nullable EnumFacing f) { return has(c, f) ? CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(access) : super.getCapability(c, f); }

    @Override
    public boolean addGoggleLines(List<String> l, boolean sneaking) {
        boolean any = super.addGoggleLines(l, sneaking);
        if (!endless) return any;
        KineticText.line(l, 0, TextFormatting.GOLD + KineticText.tr("hint.hose_pulley.title"));
        for (String s : KineticText.hint(KineticText.tr("hint.hose_pulley"), 36)) KineticText.line(l, 0, s);
        return true;
    }

    @Override public AxisAlignedBB getRenderBoundingBox() { return super.getRenderBoundingBox().expand(0, -offset - 1, 0); }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setFloat("Offset", offset);
        t.setBoolean("Moving", moving);
        t.setBoolean("Infinite", endless);
        t.setTag("Tank", tank.writeToNBT(new NBTTagCompound()));
        t.setTag("Drainer", drain.write());
        t.setTag("Filler", fill.write());
        return super.writeToNBT(t);
    }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        float o = t.getFloat("Offset");
        // small differences of the client even out by themselves
        if (world == null || !world.isRemote || Math.abs(o - offset) > .25f || speed() == 0) { offset = o; if (world == null || !world.isRemote) before = o; }
        moving = t.getBoolean("Moving");
        endless = t.getBoolean("Infinite");
        tank.setFluid(FluidStack.loadFluidStackFromNBT(t.getCompoundTag("Tank")));
        if (world != null && world.isRemote) return;
        drain.read(t.getCompoundTag("Drainer"));
        fill.read(t.getCompoundTag("Filler"));
    }
}
