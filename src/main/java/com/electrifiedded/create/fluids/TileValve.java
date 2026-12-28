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
import java.util.*;
import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.fluid.*;
import com.electrifiedded.archaiclib.modern.fluid.pipe.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.wrench.*;

public class TileValve extends TileKinetic implements IPipeHost {
    boolean enabled;
    /** 0 = closed, 1 = open */
    private float pointer, before;
    final PipeFlow flow = new PipeFlow(this) {
        @Override public boolean opens(IBlockState s, EnumFacing d) { return s.getBlock() instanceof BlockValve && d.getAxis() == BlockValve.pipeAxis(s); }
        @Override public boolean lets(FluidStack f, EnumFacing d) { return enabled; }
    };

    public float pointer(float partial) { return before + (pointer - before) * partial; }

    private void turn() {
        before = pointer;
        float v = speed(), to = v > 0 ? 1 : 0, step = MathHelper.clamp(Math.abs(v) / 16 / 20, 0, 1);
        if (v != 0) pointer = to > pointer ? Math.min(to, pointer + step) : Math.max(to, pointer - step);
    }

    @Override
    protected void kineticTick() {
        super.kineticTick();
        turn();
        if (enabled ? pointer == 0 : pointer == 1) {
            enabled = !enabled;
            PipeGraph.changed(world, pos, world.getBlockState(pos));
            sync();
        }
        flow.tick();
    }
    @Override protected void clientTick() { super.clientTick(); turn(); flow.tick(); }
    @Override public PipeFlow pipeFlow() { return flow; }
    @Override public void pipeChanged() { sync(); }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setBoolean("Enabled", enabled);
        t.setFloat("Pointer", pointer);
        t.setTag("Pipe", flow.write());
        return super.writeToNBT(t);
    }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        boolean was = enabled;
        enabled = t.getBoolean("Enabled");
        if (was != enabled && world != null && world.isRemote) world.markBlockRangeForRenderUpdate(pos, pos);
        pointer = t.getFloat("Pointer");
        if (world == null || !world.isRemote) before = pointer;
        flow.read(t.getCompoundTag("Pipe"));
    }
}
