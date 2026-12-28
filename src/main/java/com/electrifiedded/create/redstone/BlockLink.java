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

/** Sends its signal to the links with the same two items, or gives what they send. "powered" is in the tile. */
public class BlockLink extends ModernBlock implements IWrenchable {
    public static final PropertyBool RECEIVER = PropertyBool.create("receiver");
    private static final AxisAlignedBB WALL = box(3, 1, -1, 13, 15, 3), FLOOR = box(2, -1, 2, 14, 3, 14);

    public BlockLink(ModernSpec s) {
        super(s, ModernProps.FACING6, RECEIVER, ModernProps.POWERED);
        derived(ModernProps.POWERED);
        placement(Placement.CLICKED_FACE);
        shape(b -> { EnumFacing f = b.getValue(ModernProps.FACING6); return f.getAxis().isVertical() ? ModernShapes.towards(FLOOR, f) : ModernShapes.fromSouth(WALL, f); });
    }

    @Nullable static TileLink at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TileLink ? (TileLink) t : null; }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new TileLink(); }
    @Override public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos pos) { TileLink t = at(w, pos); return t == null ? s : s.withProperty(ModernProps.POWERED, t.powered); }

    private static boolean holds(World w, BlockPos pos, EnumFacing out) { BlockPos p = pos.offset(out.getOpposite()); return !w.getBlockState(p).getBlock().isReplaceable(w, p); }
    @Override public boolean canPlaceBlockOnSide(World w, BlockPos pos, EnumFacing side) { return super.canPlaceBlockOnSide(w, pos, side) && holds(w, pos, side); }

    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        if (w.isRemote) return;
        if (!holds(w, pos, s.getValue(ModernProps.FACING6))) { dropBlockAsItem(w, pos, s, 0); w.setBlockToAir(pos); return; }
        if (!w.isUpdateScheduled(pos, this)) w.scheduleUpdate(pos, this, 1);
    }
    @Override public void onBlockAdded(World w, BlockPos pos, IBlockState s) { super.onBlockAdded(w, pos, s); if (!w.isRemote) w.scheduleUpdate(pos, this, 1); }
    @Override
    public void updateTick(World w, BlockPos pos, IBlockState s, Random r) {
        TileLink t = at(w, pos);
        if (!w.isRemote && t != null && !s.getValue(RECEIVER)) t.signal(w.getRedstonePowerFromNeighbors(pos));
    }

    static void tell(World w, BlockPos pos, IBlockState s) {
        w.notifyNeighborsOfStateChange(pos, s.getBlock(), false);
        w.notifyNeighborsOfStateChange(pos.offset(s.getValue(ModernProps.FACING6).getOpposite()), s.getBlock(), false);
    }
    @Override public void breakBlock(World w, BlockPos pos, IBlockState s) { com.electrifiedded.create.packages.FactoryGauge.broken(w, pos); super.breakBlock(w, pos, s); if (s.getValue(RECEIVER)) tell(w, pos, s); }

    @Override public boolean canProvidePower(IBlockState s) { return s.getValue(RECEIVER); }
    @Override public int getWeakPower(IBlockState s, IBlockAccess w, BlockPos pos, EnumFacing side) { TileLink t = s.getValue(RECEIVER) ? at(w, pos) : null; return t == null ? 0 : t.received; }
    @Override public int getStrongPower(IBlockState s, IBlockAccess w, BlockPos pos, EnumFacing side) { return side == s.getValue(ModernProps.FACING6) ? getWeakPower(s, w, pos, side) : 0; }
    @Override public boolean canConnectRedstone(IBlockState s, IBlockAccess w, BlockPos pos, EnumFacing side) { return side != null; }

    private boolean toggle(World w, BlockPos pos, IBlockState s) {
        TileLink t = at(w, pos);
        if (t == null) return false;
        s = s.cycleProperty(RECEIVER);
        w.setBlockState(pos, s, 3);
        t.modeChanged();
        tell(w, pos, s);
        w.scheduleUpdate(pos, this, 1);
        return true;
    }
    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing side, float x, float y, float z) {
        return hand == EnumHand.MAIN_HAND && p.isSneaking() && p.getHeldItem(hand).isEmpty() && p.capabilities.allowEdit && (w.isRemote || toggle(w, pos, s));
    }
    @Override public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) { return toggle(w, pos, s); }
}
