/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.logistics;

import com.electrifiedded.archaiclib.modern.block.*;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;

/** A chute with a filter that only goes straight down; redstone stops it. "powered" is in the tile. */
public class BlockSmartChute extends BlockChute {
    public BlockSmartChute(ModernSpec s) {
        super(s, FACING, SHAPE, ModernProps.POWERED);
        derived(ModernProps.POWERED);
    }

    @Override IBlockState connected(IBlockAccess w, BlockPos pos, IBlockState s) { return s; }
    @Override public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) { return getDefaultState(); }
    @Override public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) { return false; }

    @Override
    public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos pos) {
        net.minecraft.tileentity.TileEntity t = w.getTileEntity(pos);
        return t instanceof TileChute ? s.withProperty(ModernProps.POWERED, ((TileChute) t).powered) : s;
    }

    private static void power(World w, BlockPos pos) { TileChute t = w.isRemote ? null : at(w, pos); if (t != null) t.power(w.isBlockPowered(pos)); }
    @Override public void onBlockAdded(World w, BlockPos pos, IBlockState s) { super.onBlockAdded(w, pos, s); power(w, pos); }
    @Override public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) { super.neighborChanged(s, w, pos, b, from); power(w, pos); }
}
