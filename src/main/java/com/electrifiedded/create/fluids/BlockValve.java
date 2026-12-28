/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.fluids;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import java.util.*;
import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.fluid.*;
import com.electrifiedded.archaiclib.modern.fluid.pipe.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.wrench.*;
import net.minecraft.block.properties.PropertyBool;

/** Opens and closes with its shaft. */
public class BlockValve extends BlockKineticDual {
    static final PropertyBool ENABLED = PropertyBool.create("enabled");

    public BlockValve(ModernSpec s) {
        super(s, TileValve::new, ENABLED);
        derived(ENABLED);
        looksAround();
        AxisAlignedBB pole = box(2, 0, 2, 14, 16, 14);
        shape(st -> ModernShapes.along(pole, pipeAxis(st)));
    }

    static Axis pipeAxis(IBlockState s) {
        Axis shaft = ((IRotor) s.getBlock()).rotorAxis(s);
        for (Axis a : Axis.values()) if (a != shaft && a != s.getValue(ModernProps.FACING6).getAxis()) return a;
        return Axis.Y;
    }

    @Override
    public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos pos) {
        TileEntity t = w.getTileEntity(pos);
        return t instanceof TileValve ? s.withProperty(ENABLED, ((TileValve) t).enabled) : s;
    }

    @Override
    public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) {
        if (!super.wrenched(w, pos, s, p, side)) return false;
        PipeGraph.schedule(w, pos);
        return true;
    }

    @Override public void onBlockAdded(World w, BlockPos pos, IBlockState s) { super.onBlockAdded(w, pos, s); Pipes.added(w, pos); }
    @Override public void updateTick(World w, BlockPos pos, IBlockState s, Random r) { super.updateTick(w, pos, s, r); Pipes.ticked(w, pos, s); }
    @Override public void breakBlock(World w, BlockPos pos, IBlockState s) { Pipes.broken(w, pos, s); super.breakBlock(w, pos, s); }
    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        super.neighborChanged(s, w, pos, b, from);
        PipeGraph.neighbour(w, pos, s, from);
    }
}
