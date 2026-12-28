/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.logistics;

import com.electrifiedded.archaiclib.modern.block.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Holds one stack for the machine above it and shows it. */
public class BlockDepot extends ModernBlock {
    public BlockDepot(ModernSpec s) {
        super(s);
        shape(box(0, 0, 0, 16, 13, 16));
    }

    private static TileDepot at(World w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TileDepot ? (TileDepot) t : null; }

    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new TileDepot(); }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float x, float y, float z) {
        TileDepot t = at(w, pos);
        if (f != EnumFacing.UP || t == null) return false;
        // both hands click: the empty left one would take back what the right one has put down
        if (hand == EnumHand.OFF_HAND && p.getHeldItem(hand).isEmpty()) return true;
        if (!w.isRemote) t.swap(p, hand);
        return true;
    }

    @Override
    public void onLanded(World w, Entity e) {
        super.onLanded(w, e);
        TileDepot t = w.isRemote || e.isDead || !(e instanceof EntityItem) ? null : at(w, new BlockPos(e));
        if (t == null) return;
        ItemStack in = ((EntityItem) e).getItem(), rest = t.put(in.copy(), EnumFacing.DOWN, false);
        if (rest.isEmpty()) e.setDead();
        else if (rest.getCount() < in.getCount()) ((EntityItem) e).setItem(rest);
    }

    @Override public boolean hasComparatorInputOverride(IBlockState s) { return true; }
    @Override public int getComparatorInputOverride(IBlockState s, World w, BlockPos pos) { TileDepot t = at(w, pos); return t == null ? 0 : t.signal(); }

    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        TileDepot t = at(w, pos);
        if (t != null) t.dropAll();
        super.breakBlock(w, pos, s);
    }
}
