/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.block.ModernSpec;
import com.electrifiedded.archaiclib.modern.kinetics.BlockKinetic;
import com.electrifiedded.archaiclib.modern.kinetics.IRotor;
import com.electrifiedded.archaiclib.modern.wrench.WrenchItem;
import com.electrifiedded.create.CreateMod;
import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.Random;

/** Sequenced gearshift: a signal starts up to five instructions. */
public class BlockSequencer extends BlockKinetic {
    public static final PropertyBool VERTICAL = PropertyBool.create("vertical");
    /** 0 = idle, else the running instruction; known to the tile */
    public static final PropertyInteger STATE = PropertyInteger.create("state", 0, 5);
    public BlockSequencer(ModernSpec s) {
        super(s, TileSequencer::new, ModernProps.HORIZONTAL_AXIS, VERTICAL, STATE);
        derived(STATE);
    }
    @Nullable static TileSequencer at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TileSequencer ? (TileSequencer) t : null; }
    @Override public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos pos) { TileSequencer t = at(w, pos); return t == null ? s : s.withProperty(STATE, t.running() + 1); }
    @Override public Axis rotorAxis(IBlockState s) { return s.getValue(VERTICAL) ? Axis.Y : s.getValue(ModernProps.HORIZONTAL_AXIS); }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        EnumFacing f = p != null && p.isSneaking() ? null : shaftSide(w, pos);
        Axis level = p == null ? Axis.X : p.getHorizontalFacing().getAxis(), a = f != null ? f.getAxis() : p == null ? side.getAxis() : EnumFacing.getDirectionFromEntityLiving(pos, p).getAxis();
        return getDefaultState().withProperty(VERTICAL, a == Axis.Y).withProperty(ModernProps.HORIZONTAL_AXIS, a == Axis.Y ? level : a);
    }
    @Override
    protected IBlockState wrenchTurn(IBlockState s, EnumFacing side) {
        if (side.getAxis() == Axis.Y) return s.withProperty(ModernProps.HORIZONTAL_AXIS, s.getValue(ModernProps.HORIZONTAL_AXIS) == Axis.X ? Axis.Z : Axis.X);
        return s.getValue(ModernProps.HORIZONTAL_AXIS) == side.getAxis() ? s : s.cycleProperty(VERTICAL);
    }

    @Override public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) { super.neighborChanged(s, w, pos, b, from); if (!w.isRemote) w.scheduleUpdate(pos, this, 1); }
    @Override public void onBlockAdded(World w, BlockPos pos, IBlockState s) { super.onBlockAdded(w, pos, s); if (!w.isRemote) w.scheduleUpdate(pos, this, 1); }
    @Override public void updateTick(World w, BlockPos pos, IBlockState s, Random r) { super.updateTick(w, pos, s, r); TileSequencer t = w.isRemote ? null : at(w, pos); if (t != null) t.signal(w.isBlockPowered(pos)); }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing side, float x, float y, float z) {
        TileSequencer t = at(w, pos);
        ItemStack held = p.getHeldItem(hand);
        if (t == null || p.isSneaking() || held.getItem() instanceof WrenchItem) return false;
        if (held.getItem() instanceof ItemBlock && ((ItemBlock) held.getItem()).getBlock() instanceof IRotor && shaftTowards(w, pos, s, side)) return false;
        if (w.isRemote && hand == EnumHand.MAIN_HAND) CreateMod.proxy.openSequencer(t);
        return true;
    }
    @Override public boolean hasComparatorInputOverride(IBlockState s) { return true; }
    @Override public int getComparatorInputOverride(IBlockState s, World w, BlockPos pos) { TileSequencer t = at(w, pos); return t == null ? 0 : t.running() + 1; }
}
