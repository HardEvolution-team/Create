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

/** On from one filling of the inventory at its target, off again at a lower one. "level" (of the scale) is in the tile. */
public class BlockThreshold extends BlockTargeted {
    public static final PropertyInteger LEVEL = PropertyInteger.create("level", 0, 5);
    public BlockThreshold(ModernSpec s) { super(s, LEVEL); derived(LEVEL); }

    @Nullable static TileThreshold at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TileThreshold ? (TileThreshold) t : null; }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new TileThreshold(); }
    @Override public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos pos) { TileThreshold t = at(w, pos); return t == null ? s : s.withProperty(LEVEL, t.level()); }
    @Override protected boolean suits(World w, BlockPos p, EnumFacing side) { return Contents.has(w.getTileEntity(p), side); }

    @Override public void updateTick(World w, BlockPos pos, IBlockState s, Random r) { TileThreshold t = at(w, pos); if (!w.isRemote && t != null) t.givePower(); }
    @Override public void breakBlock(World w, BlockPos pos, IBlockState s) { TileThreshold t = at(w, pos); if (t != null) t.filter.drop(); super.breakBlock(w, pos, s); }
    @Override public boolean canProvidePower(IBlockState s) { return true; }
    @Override public int getWeakPower(IBlockState s, IBlockAccess w, BlockPos pos, EnumFacing side) { TileThreshold t = side == target(s).getOpposite() ? null : at(w, pos); return t != null && t.gives ? 15 : 0; }
    @Override public boolean canConnectRedstone(IBlockState s, IBlockAccess w, BlockPos pos, EnumFacing side) { return side != null && side.getOpposite() != target(s); }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing side, float x, float y, float z) {
        TileThreshold t = at(w, pos);
        if (t == null || p.isSneaking() || p.getHeldItem(hand).getItem() instanceof WrenchItem) return false;
        if (w.isRemote && hand == EnumHand.MAIN_HAND) com.electrifiedded.create.CreateMod.proxy.openThreshold(t);
        return true;
    }
}
