/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.fluids;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.*;
import java.util.*;
import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.fluid.*;
import com.electrifiedded.archaiclib.modern.fluid.pipe.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.wrench.*;

public class TilePump extends TileKinetic implements IPipeHost {
    final PumpFlow flow = new PumpFlow(this) {
        @Override protected EnumFacing front(IBlockState s) { return s.getBlock() instanceof BlockPump ? s.getValue(ModernProps.FACING6) : null; }
        @Override protected float rpm() { return speed(); }
    };

    @Override public PipeFlow pipeFlow() { return flow; }
    @Override public void pipeChanged() { sync(); }
    @Override protected void kineticTick() { super.kineticTick(); flow.tick(); if (speed() != 0 && world.getTotalWorldTime() % 40 == 0) com.electrifiedded.create.AllAwards.give(this, "mechanical_pump_0"); }
    @Override protected void clientTick() { super.clientTick(); flow.tick(); }

    @Override
    public void onSpeedChanged(float before) {
        super.onSpeedChanged(before);
        // the way it turns does not matter
        if (world != null && !world.isRemote && !isInvalid() && Math.abs(before) != Math.abs(speed())) flow.speedChanged();
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setTag("Pipe", flow.write()); return super.writeToNBT(t); }
    @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); flow.read(t.getCompoundTag("Pipe")); }
}
