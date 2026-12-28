/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;

/** Sits on a gantry shaft and takes the blocks on it along. */
public class BlockGantryCarriage extends BlockKineticDual {
    public BlockGantryCarriage(ModernSpec s) { super(s, Tile::new); }

    private static boolean holds(World w, BlockPos p, EnumFacing f) { IBlockState s = w.getBlockState(p.offset(f.getOpposite())); return s.getBlock() instanceof BlockGantryShaft && s.getValue(ModernProps.FACING6).getAxis() != f.getAxis(); }
    /** its own shaft lies across the gantry shaft */
    private IBlockState fit(World w, BlockPos p, IBlockState s) {
        IBlockState on = w.getBlockState(p.offset(s.getValue(ModernProps.FACING6).getOpposite()));
        return on.getBlock() instanceof BlockGantryShaft && rotorAxis(s) == on.getValue(ModernProps.FACING6).getAxis() ? s.cycleProperty(ModernProps.ALONG_FIRST) : s;
    }

    @Override public boolean canPlaceBlockOnSide(World w, BlockPos p, EnumFacing f) { return holds(w, p, f) && super.canPlaceBlockOnSide(w, p, f); }
    @Override public IBlockState getStateForPlacement(World w, BlockPos p, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase e) { return fit(w, p, getDefaultState().withProperty(ModernProps.FACING6, side)); }

    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos p, Block b, BlockPos from) {
        super.neighborChanged(s, w, p, b, from);
        if (w.isRemote || w.getBlockState(p).getBlock() != this) return;
        if (!holds(w, p, s.getValue(ModernProps.FACING6))) { w.destroyBlock(p, true); return; }
        TileEntity t = w.getTileEntity(p);
        if (t instanceof Tile) ((Tile) t).pending = true;
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        TileEntity t = w.getTileEntity(p);
        if (!e.capabilities.allowEdit || e.isSneaking() || !e.getHeldItem(hand).isEmpty() || !(t instanceof Tile)) return false;
        ((Tile) t).pending = true;
        return true;
    }

    public static class Tile extends TileKinetic {
        boolean pending;
        @Nullable private String error;

        EnumFacing facing() { IBlockState s = rotorState(); return s.getBlock() instanceof BlockGantryCarriage ? s.getValue(ModernProps.FACING6) : EnumFacing.UP; }

        @Override protected void kineticTick() { super.kineticTick(); if (pending) { pending = false; assemble(); } }
        private void assemble() {
            EnumFacing f = facing();
            TileEntity t = world.getTileEntity(pos.offset(f.getOpposite()));
            if (!(t instanceof BlockGantryShaft.Tile) || !((BlockGantryShaft.Tile) t).canStart()) return;
            BlockGantryShaft.Tile shaft = (BlockGantryShaft.Tile) t;
            EnumFacing along = shaft.rotorState().getValue(ModernProps.FACING6), go = shaft.carries() < 0 ? along.getOpposite() : along;
            EntityGantry.Moved c = new EntityGantry.Moved(f);
            String was = error;
            error = null;
            try { if (!c.assemble(world, pos)) return; }
            catch (AssemblyException e) { error = e.pack(); }
            if (error != null || was != null) sync();
            if (error != null || c.blocked(world, pos.offset(go), go)) return;
            BlockPos at = pos;
            World w = world;
            com.electrifiedded.create.AllAwards.moved(this, c);
            c.removeFrom(w, BlockPos.ORIGIN);
            EntityGantry e = new EntityGantry(w, c);
            e.put(new Vec3d(at));
            w.spawnEntity(e);
            e.seatFirstRiders();
            w.playSound(null, at, AllContent.CONTRAPTION_ASSEMBLE, SoundCategory.BLOCKS, .5f, 1);
        }

        @Override
        protected float customRatio(TileKinetic to, BlockPos d, boolean shafts) {
            if (shafts || !(to instanceof BlockGantryShaft.Tile) || !pos.offset(facing().getOpposite()).equals(to.getPos())) return 0;
            IBlockState s = to.rotorState();
            return s.getBlock() instanceof BlockGantryShaft && s.getValue(ModernProps.POWERED) ? BlockGantryShaft.pinion(s.getValue(ModernProps.FACING6), facing()) : 0;
        }

        @Override public boolean addHoverLines(List<String> l, boolean sneaking) { return super.addHoverLines(l, sneaking) | TileBearing.errorLines(l, error); }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { if (error != null) t.setString("LastException", error); return super.writeToNBT(t); }
        @Override public void readFromNBT(NBTTagCompound t) { error = t.hasKey("LastException") ? t.getString("LastException") : null; super.readFromNBT(t); }
    }
}
