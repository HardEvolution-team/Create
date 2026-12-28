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

/** Of lamps that touch only the one that got the last pulse shines. A comparator reads how far away that is. */
public class BlockLamp extends ModernBlock implements IWrenchable {
    static final PropertyBool POWERING = BlockTimedDiode.POWERING, ACTIVATE = PropertyBool.create("activate");
    private static final int REACH = 16;

    public BlockLamp(ModernSpec s) { super(s, ModernProps.POWERED, POWERING, ACTIVATE); }

    @Override public int getLightValue(IBlockState s) { return s.getValue(POWERING) ? 15 : 0; }
    @Override public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) { return getDefaultState().withProperty(ModernProps.POWERED, w.isBlockPowered(pos)); }
    @Override public boolean shouldCheckWeakPower(IBlockState s, IBlockAccess w, BlockPos pos, EnumFacing side) { return false; }

    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        if (w.isRemote) return;
        boolean was = s.getValue(ModernProps.POWERED);
        if (was == w.isBlockPowered(pos)) return;
        if (was) { w.setBlockState(pos, s.withProperty(ModernProps.POWERED, false), 2); return; }
        for (BlockPos p : cluster(w, pos)) {
            w.setBlockState(p, w.getBlockState(p).withProperty(POWERING, false), 2);
            soon(w, p);
        }
        w.setBlockState(pos, s.withProperty(ModernProps.POWERED, true).withProperty(POWERING, true).withProperty(ACTIVATE, true), 2);
        w.notifyNeighborsOfStateChange(pos, this, false);
        soon(w, pos);
    }
    private void soon(World w, BlockPos p) { if (!w.isUpdateScheduled(p, this)) w.scheduleUpdate(p, this, 1); }

    /** the lamps that hang together with this one, without it */
    private List<BlockPos> cluster(World w, BlockPos pos) {
        List<BlockPos> l = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>(Collections.singleton(pos));
        Deque<BlockPos> next = new ArrayDeque<>(seen);
        while (!next.isEmpty()) {
            BlockPos o = next.poll();
            for (EnumFacing d : EnumFacing.VALUES) {
                BlockPos p = o.offset(d);
                if (Math.abs(p.getX() - pos.getX()) + Math.abs(p.getY() - pos.getY()) + Math.abs(p.getZ() - pos.getZ()) > REACH || !seen.add(p)) continue;
                if (!w.isBlockLoaded(p) || w.getBlockState(p).getBlock() != this) continue;
                l.add(p);
                next.add(p);
            }
        }
        return l;
    }

    @Override
    public void updateTick(World w, BlockPos pos, IBlockState s, Random r) {
        if (w.isRemote) return;
        if (s.getValue(POWERING) || s.getValue(ACTIVATE)) w.setBlockState(pos, s.withProperty(ACTIVATE, false).withProperty(POWERING, s.getValue(ACTIVATE)), 2);
        w.notifyNeighborsOfStateChange(pos, this, false);
    }

    @Override public boolean canProvidePower(IBlockState s) { return true; }
    @Override
    public int getWeakPower(IBlockState s, IBlockAccess w, BlockPos pos, EnumFacing side) {
        if (side == null) return 0;
        Block to = w.getBlockState(pos.offset(side.getOpposite())).getBlock();
        if (to == this) return 0;
        if (to != Blocks.UNPOWERED_COMPARATOR && to != Blocks.POWERED_COMPARATOR) return s.getValue(POWERING) ? 15 : 0;
        for (int power = 15; power > 0; power--) {
            IBlockState o = w.getBlockState(pos.offset(side, 15 - power));
            if (o.getBlock() != this) return 0;
            if (o.getValue(POWERING)) return power;
        }
        return 0;
    }

    @Override
    public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) {
        w.setBlockState(pos, s.cycleProperty(POWERING), 3);
        for (BlockPos o : cluster(w, pos)) w.notifyNeighborsOfStateChange(o, this, false);
        return true;
    }
}
