/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.create.processing.BlockEncasedFan;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;

import java.util.function.Supplier;

/** Turns what stands before it. */
public class BlockBearing extends BlockKinetic {
    public BlockBearing(ModernSpec s, Supplier<? extends TileKinetic> tile) { super(s, tile, ModernProps.FACING6); }

    @Override public boolean shaftTowards(IBlockAccess w, BlockPos pos, IBlockState s, EnumFacing side) { return side == s.getValue(ModernProps.FACING6).getOpposite(); }
    @Override public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        return BlockEncasedFan.front(w, pos, super.getStateForPlacement(w, pos, side, hx, hy, hz, meta, p), p);
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        if (!p.capabilities.allowEdit || p.isSneaking() || !p.getHeldItem(hand).isEmpty()) return false;
        TileEntity t = w.getTileEntity(pos);
        if (!(t instanceof IAssembler)) return false;
        if (!w.isRemote) ((IAssembler) t).toggle();
        return true;
    }

    /** a tile that takes blocks along and puts them back */
    public interface IAssembler { void toggle(); boolean isMoving(); void letGo(); }
}
