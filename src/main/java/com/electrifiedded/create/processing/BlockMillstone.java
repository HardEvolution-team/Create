package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.BlockKinetic;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** Grinds what falls or is piped into it. Turned as a small cogwheel or by a shaft from below. */
public class BlockMillstone extends BlockKinetic {
    public BlockMillstone(ModernSpec s) { super(s, TileMillstone::new); }

    @Override public EnumFacing.Axis rotorAxis(IBlockState s) { return EnumFacing.Axis.Y; }
    @Override public boolean shaftTowards(IBlockAccess w, BlockPos pos, IBlockState s, EnumFacing side) { return side == EnumFacing.DOWN; }
    @Override public Cog cog(IBlockState s) { return Cog.SMALL; }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float x, float y, float z) {
        if (!p.getHeldItem(hand).isEmpty()) return false;
        TileEntity t = w.getTileEntity(pos);
        if (!w.isRemote && t instanceof TileMillstone) ((TileMillstone) t).empty(p);
        return true;
    }

    @Override
    public void onLanded(World w, Entity e) {
        super.onLanded(w, e);
        if (w.isRemote || e.isDead || !(e instanceof EntityItem)) return;
        TileEntity t = null;
        BlockPos at = new BlockPos(e);
        for (BlockPos p : new BlockPos[]{at, at.down()}) if (!(t instanceof TileMillstone)) t = w.getTileEntity(p);
        if (!(t instanceof TileMillstone)) return;
        ItemStack in = ((EntityItem) e).getItem(), rest = ((TileMillstone) t).items.insertItem(0, in, false);
        if (rest.isEmpty()) e.setDead();
        else if (rest.getCount() < in.getCount()) ((EntityItem) e).setItem(rest);
    }

    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        TileEntity t = w.getTileEntity(pos);
        if (t instanceof TileMillstone) ((TileMillstone) t).dropAll();
        super.breakBlock(w, pos, s);
    }
}
