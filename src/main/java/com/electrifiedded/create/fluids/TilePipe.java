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

/** Pipes that nothing turns. The open sides of plain and encased ones are kept here, not in the block state. */
public class TilePipe extends TileModern implements IPipeHost, com.electrifiedded.create.decor.Bracket.Host, com.electrifiedded.archaiclib.modern.contraption.MoveRules.Turned {
    private final com.electrifiedded.create.decor.Bracket.Held held = new com.electrifiedded.create.decor.Bracket.Held();
    @Override public com.electrifiedded.create.decor.Bracket.Held heldBy() { return held; }
    @Override public void turnedBy(com.electrifiedded.archaiclib.modern.contraption.Placing p) { held.turn(p); }
    int mask;
    final PipeFlow flow = new PipeFlow(this) {
        @Override public boolean opens(IBlockState s, EnumFacing d) { return s.getBlock() instanceof BlockPipeBase && ((BlockPipeBase) s.getBlock()).open(s, sides(s), d); }
        @Override public boolean joins(IBlockState s, EnumFacing d) { return s.getBlock() instanceof BlockPipe || opens(s, d); }
        @Override public boolean lets(FluidStack f, EnumFacing d) { return TilePipe.this.lets(f); }
    };

    /** until the server has told, the client works it out itself */
    int sides() { return sides(world.getBlockState(pos)); }
    /** only for a plain pipe: others would ask each other in a circle */
    private int sides(IBlockState s) { return s.getBlock() instanceof BlockPipe && mask == 0 && world != null && world.isRemote ? BlockPipe.connections(world, pos, 0, EnumFacing.UP, null) : mask; }
    protected boolean lets(FluidStack f) { return true; }

    @Override public PipeFlow pipeFlow() { return flow; }
    @Override public void pipeChanged() { sync(); }
    @Override protected void serverTick() { flow.tick(); }
    @Override protected void clientTick() { flow.tick(); }
    @Override protected Object look() { return java.util.Arrays.asList(mask, held.state()); }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        held.write(t);
        t.setByte("Sides", (byte) mask);
        t.setTag("Pipe", flow.write());
        return super.writeToNBT(t);
    }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        held.read(t);
        mask = t.getByte("Sides");
        flow.read(t.getCompoundTag("Pipe"));
    }
}
