/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.redstone;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.redstone.*;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.archaiclib.modern.wrench.*;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.*;

/** The smart observer: a signal while the block at its target is, has or lets through what the filter says. "powered" is in the tile. */
public class BlockObserver extends BlockTargeted {
    public BlockObserver(ModernSpec s) { super(s, ModernProps.POWERED); derived(ModernProps.POWERED); }

    @Nullable static TileObserver at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TileObserver ? (TileObserver) t : null; }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new TileObserver(); }
    @Override public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos pos) { TileObserver t = at(w, pos); return t == null ? s : s.withProperty(ModernProps.POWERED, t.left > 0); }

    @Override
    protected boolean suits(World w, BlockPos p, EnumFacing side) {
        TileEntity t = w.getTileEntity(p);
        return t instanceof com.electrifiedded.archaiclib.modern.logistics.IItemCarrier || t instanceof com.electrifiedded.create.logistics.TileFunnel || Contents.has(t, side);
    }

    @Override public void breakBlock(World w, BlockPos pos, IBlockState s) { TileObserver t = at(w, pos); if (t != null) t.filter.drop(); super.breakBlock(w, pos, s); }
    @Override public boolean canProvidePower(IBlockState s) { return true; }
    @Override public int getWeakPower(IBlockState s, IBlockAccess w, BlockPos pos, EnumFacing side) { TileObserver t = side == target(s).getOpposite() ? null : at(w, pos); return t != null && t.left > 0 ? 15 : 0; }
    @Override public boolean canConnectRedstone(IBlockState s, IBlockAccess w, BlockPos pos, EnumFacing side) { return side != s.getValue(ModernProps.FACING4).getOpposite(); }
}
