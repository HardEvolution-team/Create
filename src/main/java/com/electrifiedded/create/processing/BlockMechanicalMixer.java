/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.block.ModernSpec;
import com.electrifiedded.archaiclib.modern.kinetics.BlockKinetic;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** Stirs the basin two blocks below. Turned as a small cogwheel. */
public class BlockMechanicalMixer extends BlockKinetic {
    public BlockMechanicalMixer(ModernSpec s) { super(s, TileMechanicalMixer::new); }

    @Override public EnumFacing.Axis rotorAxis(IBlockState s) { return EnumFacing.Axis.Y; }
    @Override public boolean shaftTowards(IBlockAccess w, BlockPos pos, IBlockState s, EnumFacing side) { return false; }
    @Override public Cog cog(IBlockState s) { return Cog.SMALL; }
    @Override public boolean canPlaceBlockAt(World w, BlockPos pos) { return super.canPlaceBlockAt(w, pos) && BlockBasin.at(w, pos.down()) == null; }
}
