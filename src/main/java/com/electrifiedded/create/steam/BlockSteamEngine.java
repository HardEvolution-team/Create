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


/** Sits on a tank and turns the shaft two blocks away from it. */
public class BlockSteamEngine extends ModernBlock implements IWrenchable {
    private static final AxisAlignedBB BODY = box(1, 0, 1, 15, 15, 15);
    public BlockSteamEngine(ModernSpec s) { super(s, ModernProps.FACE, ModernProps.FACING4); shape(b -> ModernShapes.towards(BODY, out(b))); }

    /** away from the tank */
    public static EnumFacing out(IBlockState s) {
        switch (s.getValue(ModernProps.FACE)) { case FLOOR: return EnumFacing.UP; case CEILING: return EnumFacing.DOWN; default: return s.getValue(ModernProps.FACING4); }
    }
    static BlockPos shaftOf(IBlockState s, BlockPos pos) { return pos.offset(out(s), 2); }
    /** does an engine push the shaft that stands here? */
    static boolean pushes(IBlockAccess w, BlockPos shaft, Axis a) {
        for (EnumFacing f : EnumFacing.VALUES) {
            if (f.getAxis() == a) continue;
            BlockPos p = shaft.offset(f, 2);
            IBlockState s = w.getBlockState(p);
            if (s.getBlock() instanceof BlockSteamEngine && shaftOf(s, p).equals(shaft)) return true;
        }
        return false;
    }

    private static boolean holds(IBlockAccess w, BlockPos pos, EnumFacing out) { return w.getBlockState(pos.offset(out.getOpposite())).getBlock() instanceof BlockTank; }
    @Override public boolean canPlaceBlockOnSide(World w, BlockPos pos, EnumFacing side) { return super.canPlaceBlockOnSide(w, pos, side) && holds(w, pos, side); }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new TileSteamEngine(); }

    @Override
    public void onBlockAdded(World w, BlockPos pos, IBlockState s) {
        super.onBlockAdded(w, pos, s);
        BlockTank.recount(w, pos.offset(out(s).getOpposite()));
        BlockPos p = shaftOf(s, pos);
        if (w.getBlockState(p).getBlock() == AllContent.SHAFT) w.scheduleUpdate(p, AllContent.SHAFT, 1);
    }
    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        TileEntity t = w.getTileEntity(pos);
        if (t instanceof TileSteamEngine) ((TileSteamEngine) t).stop();
        super.breakBlock(w, pos, s);
        BlockTank.recount(w, pos.offset(out(s).getOpposite()));
        BlockPos p = shaftOf(s, pos);
        if (w.getBlockState(p).getBlock() == AllContent.POWERED_SHAFT) w.scheduleUpdate(p, AllContent.POWERED_SHAFT, 1);
    }
    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        if (w.isRemote || holds(w, pos, out(s))) return;
        dropBlockAsItem(w, pos, s, 0);
        w.setBlockToAir(pos);
    }
    @Override public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) { return false; }
}
