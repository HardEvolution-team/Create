/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.fluids;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.*;
import net.minecraftforge.fluids.FluidStack;
import javax.annotation.Nullable;
import java.util.*;
import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.fluid.*;
import com.electrifiedded.archaiclib.modern.fluid.pipe.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.wrench.*;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.archaiclib.modern.filter.FilterSlot;

/** Lets only the fluid of the item in its field through. */
public class TileSmartPipe extends TilePipe implements IValueHost {
    public final FilterSlot filter = new FilterSlot(this, f -> BlockSmartPipe.fieldSpot(world.getBlockState(pos), f), () -> { sync(); PipeGraph.changed(world, pos, world.getBlockState(pos)); }).titled("fluid_filter");

    @Override protected boolean lets(FluidStack f) { return filter.test(f); }
    @Nullable @Override public IValueBox valueOn(EnumFacing side) { return filter.valueSpot(side) == null ? null : filter; }
    @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.merge(filter.write()); return super.writeToNBT(t); }
    @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); filter.read(t); }
}
