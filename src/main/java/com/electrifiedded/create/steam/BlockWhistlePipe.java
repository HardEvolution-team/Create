/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.steam;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.goggles.IGoggleInfo;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.fluids.BlockTank;
import com.electrifiedded.create.fluids.TileTank;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.*;


/** The longer pipe of a whistle, one or two steps in each block. */
public class BlockWhistlePipe extends ModernBlock implements IWrenchable {
    public enum Shape implements IStringSerializable {
        SINGLE, DOUBLE, DOUBLE_CONNECTED;
        @Override public String getName() { return name().toLowerCase(Locale.ROOT); }
    }
    public static final PropertyEnum<Shape> SHAPE = PropertyEnum.create("shape", Shape.class);

    public BlockWhistlePipe(ModernSpec s) {
        super(s, SHAPE, BlockWhistle.SIZE);
        derived(BlockWhistle.SIZE);
        shape(b -> { int d = 4 - b.getValue(BlockWhistle.SIZE).ordinal(); return box(d, 0, d, 16 - d, b.getValue(SHAPE) == Shape.SINGLE ? 10 : 16, 16 - d); });
    }
    private static BlockPos root(IBlockAccess w, BlockPos p) { do p = p.down(); while (w.getBlockState(p).getBlock() instanceof BlockWhistlePipe); return p; }

    @Override
    public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos pos) {
        TileWhistle t = BlockWhistle.at(w, root(w, pos));
        if (t != null) s = s.withProperty(BlockWhistle.SIZE, t.size);
        boolean more = w.getBlockState(pos.up()).getBlock() == this;
        return s.getValue(SHAPE) == Shape.SINGLE ? s : s.withProperty(SHAPE, more ? Shape.DOUBLE_CONNECTED : Shape.DOUBLE);
    }
    private static void tell(World w, BlockPos pos) { BlockPos r = root(w, pos); Block b = w.getBlockState(r).getBlock(); if (b instanceof BlockWhistle) w.scheduleUpdate(r, b, 1); }
    @Override public void onBlockAdded(World w, BlockPos pos, IBlockState s) { super.onBlockAdded(w, pos, s); tell(w, pos); }
    @Override public void breakBlock(World w, BlockPos pos, IBlockState s) { super.breakBlock(w, pos, s); tell(w, pos); }
    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        IBlockState d = w.getBlockState(pos.down());
        if (!w.isRemote && !(d.getBlock() instanceof BlockWhistle) && !(d.getBlock() == this && d.getValue(SHAPE) != Shape.SINGLE)) w.setBlockToAir(pos);
    }
    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        BlockPos r = root(w, pos);
        return w.getBlockState(r).getBlock() instanceof BlockWhistle && BlockWhistle.grow(w, r, w.getBlockState(r), p, hand);
    }
    @Override
    public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) {
        BlockPos r = root(w, pos);
        IBlockState t = w.getBlockState(r);
        return t.getBlock() instanceof BlockWhistle && ((BlockWhistle) t.getBlock()).wrenched(w, r, t, p, side);
    }
    /** a step shorter */
    @Override
    public void sneakWrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) {
        if (s.getValue(SHAPE) == Shape.SINGLE) w.destroyBlock(pos, false);
        else { w.setBlockState(pos, s.withProperty(SHAPE, Shape.SINGLE), 3); tell(w, pos); }
    }
    @Override public int quantityDropped(Random r) { return 0; }
    @Override public ItemStack getPickBlock(IBlockState s, RayTraceResult t, World w, BlockPos pos, EntityPlayer p) { return new ItemStack(AllContent.STEAM_WHISTLE); }
}
