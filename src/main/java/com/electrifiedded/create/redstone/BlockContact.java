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

/** Gives a signal while another one faces it. */
public class BlockContact extends ModernBlock implements IWrenchable {
    public BlockContact(ModernSpec s) { super(s, ModernProps.FACING6, ModernProps.POWERED); setDefaultState(getDefaultState().withProperty(ModernProps.FACING6, EnumFacing.UP)); }

    private boolean meets(World w, BlockPos pos, EnumFacing f) {
        IBlockState o = w.isBlockLoaded(pos.offset(f)) ? w.getBlockState(pos.offset(f)) : Blocks.AIR.getDefaultState();
        return o.getBlock() == this && o.getValue(ModernProps.FACING6) == f.getOpposite();
    }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        EnumFacing on = side.getOpposite(), f = p.isSneaking() || meets(w, pos, on) ? on : lookOrder(p)[0].getOpposite();
        return getDefaultState().withProperty(ModernProps.FACING6, f).withProperty(ModernProps.POWERED, meets(w, pos, f));
    }

    private void look(World w, BlockPos pos, IBlockState s) {
        boolean on = meets(w, pos, s.getValue(ModernProps.FACING6));
        if (!w.isRemote && on != s.getValue(ModernProps.POWERED)) w.setBlockState(pos, s.withProperty(ModernProps.POWERED, on), 3);
    }
    @Override public void onBlockAdded(World w, BlockPos pos, IBlockState s) { super.onBlockAdded(w, pos, s); look(w, pos, s); }
    @Override public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) { if (from.equals(pos.offset(s.getValue(ModernProps.FACING6)))) look(w, pos, s); }

    /** a contact on a contraption went by */
    @Override public void updateTick(World w, BlockPos pos, IBlockState s, java.util.Random r) { super.updateTick(w, pos, s, r); look(w, pos, s); }

    @Override public boolean shouldCheckWeakPower(IBlockState s, IBlockAccess w, BlockPos pos, EnumFacing side) { return false; }
    @Override public boolean canProvidePower(IBlockState s) { return s.getValue(ModernProps.POWERED); }
    @Override public boolean canConnectRedstone(IBlockState s, IBlockAccess w, BlockPos pos, EnumFacing side) { return side != null && s.getValue(ModernProps.FACING6) != side.getOpposite(); }
    @Override public int getWeakPower(IBlockState s, IBlockAccess w, BlockPos pos, EnumFacing side) { return s.getValue(ModernProps.POWERED) && side != s.getValue(ModernProps.FACING6).getOpposite() ? 15 : 0; }

    @Override
    public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) {
        EnumFacing f = s.getValue(ModernProps.FACING6);
        if (f.getAxis() == side.getAxis()) return false;
        f = f.rotateAround(side.getAxis());
        return w.setBlockState(pos, s.withProperty(ModernProps.FACING6, f).withProperty(ModernProps.POWERED, meets(w, pos, f)), 3);
    }
}
