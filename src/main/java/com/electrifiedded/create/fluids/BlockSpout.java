/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.fluids;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import java.util.*;
import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.fluid.*;
import com.electrifiedded.archaiclib.modern.fluid.pipe.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.wrench.*;

public class BlockSpout extends ModernBlock implements IWrenchable {
    public BlockSpout(ModernSpec s) { super(s); shape(box(1, 2, 1, 15, 14, 15)); }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new TileSpout(); }
    @Override public boolean hasComparatorInputOverride(IBlockState s) { return true; }
    @Override public int getComparatorInputOverride(IBlockState s, World w, BlockPos pos) { TileEntity t = w.getTileEntity(pos); return t instanceof TileSpout ? ((TileSpout) t).signal() : 0; }
    @Override public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) { return false; }
}
