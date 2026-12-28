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


/** A shaft that a steam engine pushes; without the engine it is a shaft again. */
public class BlockPoweredShaft extends com.electrifiedded.create.kinetics.BlockShaft {
    private static final AxisAlignedBB POLE = box(4, 0, 4, 12, 16, 12);
    public BlockPoweredShaft(ModernSpec s) { super(s, TilePoweredShaft::new); turning(); shape(b -> ModernShapes.along(POLE, b.getValue(ModernProps.AXIS))); }

    /** a shaft was placed before an engine or the other way round */
    public static boolean convert(World w, BlockPos pos, IBlockState s) {
        if (w.isRemote || !BlockSteamEngine.pushes(w, pos, s.getValue(ModernProps.AXIS))) return false;
        w.setBlockState(pos, AllContent.POWERED_SHAFT.getDefaultState().withProperty(ModernProps.AXIS, s.getValue(ModernProps.AXIS)), 3);
        return true;
    }
    @Override public void onBlockAdded(World w, BlockPos pos, IBlockState s) { }
    @Override
    public void updateTick(World w, BlockPos pos, IBlockState s, Random r) {
        if (!w.isRemote && !BlockSteamEngine.pushes(w, pos, s.getValue(ModernProps.AXIS))) w.setBlockState(pos, AllContent.SHAFT.getDefaultState().withProperty(ModernProps.AXIS, s.getValue(ModernProps.AXIS)), 3);
    }
    @Override
    public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) {
        boolean b = super.wrenched(w, pos, s, p, side);
        if (b) w.scheduleUpdate(pos, this, 1);
        return b;
    }
    /** no casing around it */
    @Override public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float hx, float hy, float hz) { return false; }
    @Override public Item getItemDropped(IBlockState s, Random r, int fortune) { return Item.getItemFromBlock(AllContent.SHAFT); }
    @Override public ItemStack getPickBlock(IBlockState s, RayTraceResult t, World w, BlockPos pos, EntityPlayer p) { return new ItemStack(AllContent.SHAFT); }
}
