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

/** Each pulse turns it over. */
public class BlockLatch extends BlockDiode {
    static final PropertyBool POWERING = BlockTimedDiode.POWERING;
    public BlockLatch(ModernSpec s) { super(s, POWERING); }

    @Override protected int output(IBlockAccess w, BlockPos pos, IBlockState s) { return s.getValue(POWERING) ? 15 : 0; }
    @Override protected int delay() { return 1; }

    final void turn(World w, BlockPos pos, IBlockState s, boolean on) {
        if (s.getValue(POWERING) == on) return;
        s = s.withProperty(POWERING, on);
        w.setBlockState(pos, s, 2);
        tellFront(w, pos, s);
    }

    @Override
    public void updateTick(World w, BlockPos pos, IBlockState s, Random r) {
        boolean was = powered(w, pos, s);
        super.updateTick(w, pos, s, r);
        IBlockState n = w.getBlockState(pos);
        if (!was && n.getBlock() == this && powered(w, pos, n)) turn(w, pos, n, !n.getValue(POWERING));
    }

    protected boolean handTurns(World w, BlockPos pos, IBlockState s) { return true; }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing side, float x, float y, float z) {
        if (!p.capabilities.allowEdit || p.isSneaking() || p.getHeldItem(hand).getItem() instanceof WrenchItem || !handTurns(w, pos, s)) return false;
        if (w.isRemote) return true;
        w.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, .3f, s.getValue(POWERING) ? .5f : .6f);
        turn(w, pos, s, !s.getValue(POWERING));
        return true;
    }

    /** On by the back, off by the sides. Which sides have a signal is in the tile, there is no room in the meta. */
    public static class Powered extends BlockLatch {
        public Powered(ModernSpec s) { super(s); }

        public static class Tile extends TileEntity {
            boolean side;
            @Override public boolean shouldRefresh(World w, BlockPos p, IBlockState a, IBlockState b) { return a.getBlock() != b.getBlock(); }
            @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setBoolean("Side", side); return super.writeToNBT(t); }
            @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); side = t.getBoolean("Side"); }
        }
        @Override public boolean hasTileEntity(IBlockState s) { return true; }
        @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }
        private static boolean side(World w, BlockPos pos) { TileEntity t = w.getTileEntity(pos); return t instanceof Tile && ((Tile) t).side; }

        private static boolean sideInput(World w, BlockPos pos, IBlockState s) {
            EnumFacing f = s.getValue(ModernProps.FACING4).rotateY();
            return from(w, pos.offset(f), f) > 0 || from(w, pos.offset(f.getOpposite()), f.getOpposite()) > 0;
        }

        @Override
        protected void check(World w, BlockPos pos, IBlockState s) {
            boolean back = powered(w, pos, s), side = side(w, pos);
            if (back != input(w, pos, s) > 0 || side != sideInput(w, pos, s)) schedule(w, pos, s, back || side);
        }

        @Override
        public void updateTick(World w, BlockPos pos, IBlockState s, Random r) {
            TileEntity t = w.getTileEntity(pos);
            if (!(t instanceof Tile)) return;
            boolean back = powered(w, pos, s), nowBack = input(w, pos, s) > 0, side = ((Tile) t).side, nowSide = sideInput(w, pos, s), on = s.getValue(POWERING);
            if (back != nowBack) {
                if (nowBack) on = true;
                else if (side) on = false;
            }
            if (side != nowSide) {
                if (nowSide) on = false;
                else if (back) on = true;
                ((Tile) t).side = nowSide;
                t.markDirty();
            }
            IBlockState n = s.withProperty(ModernProps.POWERED, nowBack);
            if (n != s) w.setBlockState(pos, n, 2);
            turn(w, pos, n, on);
        }

        @Override protected boolean handTurns(World w, BlockPos pos, IBlockState s) { return w.isRemote || powered(w, pos, s) == side(w, pos); }
        @Override public boolean canConnectRedstone(IBlockState s, IBlockAccess w, BlockPos pos, EnumFacing side) { return side != null && side.getAxis().isHorizontal(); }
    }
}
