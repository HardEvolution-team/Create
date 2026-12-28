/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.contraption.MoveRules;
import com.electrifiedded.archaiclib.modern.block.TileModern;
import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.SoundEvents;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Each signal sticks it to the block before it or lets that go. */
public class BlockSticker extends ModernBlock {
    public static final PropertyBool EXTENDED = PropertyBool.create("extended");

    public BlockSticker(ModernSpec s) { super(s, ModernProps.FACING6, ModernProps.POWERED, EXTENDED); derived(ModernProps.POWERED); }

    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }
    @Override public IBlockState getActualState(IBlockState s, net.minecraft.world.IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof Tile ? s.withProperty(ModernProps.POWERED, ((Tile) t).powered) : s; }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        EnumFacing f = p == null ? side : EnumFacing.getDirectionFromEntityLiving(pos, p);
        return getDefaultState().withProperty(ModernProps.FACING6, p != null && p.isSneaking() ? f.getOpposite() : f);
    }
    @Override public void onBlockAdded(World w, BlockPos p, IBlockState s) { TileEntity t = w.getTileEntity(p); if (!w.isRemote && t instanceof Tile) { ((Tile) t).powered = w.isBlockPowered(p); ((Tile) t).sync(); } }

    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        super.neighborChanged(s, w, pos, b, from);
        TileEntity t = w.getTileEntity(pos);
        if (w.isRemote || !(t instanceof Tile) || ((Tile) t).powered == w.isBlockPowered(pos)) return;
        Tile k = (Tile) t;
        k.powered = !k.powered;
        if (k.powered) {
            w.setBlockState(pos, s.cycleProperty(EXTENDED), 2);
            BlockPos n = pos.offset(s.getValue(ModernProps.FACING6));
            if (MoveRules.isNeeded(w.getBlockState(n), w, n)) w.playSound(null, pos, SoundEvents.BLOCK_SLIME_PLACE, SoundCategory.BLOCKS, .35f, s.getValue(EXTENDED) ? .2f : .75f);
        }
        k.sync();
    }

    public static class Tile extends TileModern {
        boolean powered;
        private float out = -1, before;
        @Override public boolean shouldRefresh(World w, BlockPos p, IBlockState a, IBlockState b) { return a.getBlock() != b.getBlock(); }
        private float want() { IBlockState s = world.getBlockState(pos); return s.getBlock() instanceof BlockSticker && s.getValue(EXTENDED) ? 1 : 0; }
        @Override protected void clientTick() { if (out < 0) out = want(); before = out; out += net.minecraft.util.math.MathHelper.clamp(want() - out, -.4f, .4f); }
        public float head(float partial) { return out < 0 ? want() : before + (out - before) * partial; }
        @Override protected Object look() { return powered; }
        @Override public net.minecraft.nbt.NBTTagCompound writeToNBT(net.minecraft.nbt.NBTTagCompound t) { t.setBoolean("Powered", powered); return super.writeToNBT(t); }
        @Override public void readFromNBT(net.minecraft.nbt.NBTTagCompound t) { super.readFromNBT(t); powered = t.getBoolean("Powered"); }
    }
}
