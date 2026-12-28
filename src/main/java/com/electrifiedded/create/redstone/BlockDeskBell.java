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

/** Rings and gives a signal for a second. */
public class BlockDeskBell extends ModernBlock implements IWrenchable {
    private static final AxisAlignedBB BOX = box(3, 0, 3, 13, 9, 13);
    public BlockDeskBell(ModernSpec s) {
        super(s, ModernProps.FACING6, ModernProps.POWERED);
        setDefaultState(getDefaultState().withProperty(ModernProps.FACING6, EnumFacing.UP));
        placement(Placement.CLICKED_FACE);
        shape(b -> ModernShapes.towards(BOX, b.getValue(ModernProps.FACING6)));
    }

    public static class Tile extends TileModern {
        private int left;
        private float swing, before;
        /** of the swing, another one each time */
        public float phase;

        void ding() { left = 20; markDirty(); TileBlockEvents.send(this, 0, 0); }
        @Override
        protected void serverTick() {
            if (left <= 0 || --left > 0) return;
            IBlockState s = world.getBlockState(pos);
            world.setBlockState(pos, s.withProperty(ModernProps.POWERED, false), 3);
            tell(world, pos, s);
        }
        @Override protected void clientTick() { before = swing; swing = Math.max(0, swing - .05f); }
        /** 1 = just rung, 0 = at rest */
        public float swing(float partial) { return before + (swing - before) * partial; }
        @Override public boolean receiveClientEvent(int id, int param) { if (world.isRemote) { swing = before = 1; phase = world.rand.nextFloat() * 6.28f; } return true; }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setInteger("Timer", left); return super.writeToNBT(t); }
        @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); left = t.getInteger("Timer"); }
    }

    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }
    @Override public boolean eventReceived(IBlockState s, World w, BlockPos pos, int id, int param) { return TileBlockEvents.receive(s, w, pos, id, param); }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing side, float x, float y, float z) {
        TileEntity t = w.getTileEntity(pos);
        w.playSound(p, pos, com.electrifiedded.create.AllContent.DESK_BELL_USE, SoundCategory.BLOCKS, 1, 1);
        if (w.isRemote || !(t instanceof Tile)) return true;
        w.setBlockState(pos, s.withProperty(ModernProps.POWERED, true), 3);
        tell(w, pos, s);
        ((Tile) t).ding();
        return true;
    }

    private static void tell(World w, BlockPos pos, IBlockState s) {
        w.notifyNeighborsOfStateChange(pos, s.getBlock(), false);
        w.notifyNeighborsOfStateChange(pos.offset(s.getValue(ModernProps.FACING6).getOpposite()), s.getBlock(), false);
    }
    @Override public void breakBlock(World w, BlockPos pos, IBlockState s) { super.breakBlock(w, pos, s); if (s.getValue(ModernProps.POWERED)) tell(w, pos, s); }
    @Override public boolean canProvidePower(IBlockState s) { return true; }
    @Override public int getWeakPower(IBlockState s, IBlockAccess w, BlockPos pos, EnumFacing side) { return s.getValue(ModernProps.POWERED) ? 15 : 0; }
    @Override public int getStrongPower(IBlockState s, IBlockAccess w, BlockPos pos, EnumFacing side) { return side == s.getValue(ModernProps.FACING6) ? getWeakPower(s, w, pos, side) : 0; }

    @Override
    public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) {
        EnumFacing f = s.getValue(ModernProps.FACING6);
        return f.getAxis() != side.getAxis() && w.setBlockState(pos, s.withProperty(ModernProps.FACING6, f.rotateAround(side.getAxis())), 3);
    }
}
