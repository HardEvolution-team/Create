/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.logistics.IItemCarrier;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Press and mixer: used on top of a basin or depot they leave the gap they need. */
public class ItemOperator extends ItemBlock {
    public ItemOperator(Block b) { super(b); }

    private static BlockPos lift(World w, BlockPos pos, EnumFacing side) {
        TileEntity t = w.getTileEntity(pos);
        return side == EnumFacing.UP && (t instanceof TileBasin || t instanceof IItemCarrier) && w.isAirBlock(pos.up()) && w.isAirBlock(pos.up(2)) ? pos.up(2) : pos;
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand hand, EnumFacing side, float x, float y, float z) {
        return super.onItemUse(p, w, lift(w, pos, side), hand, side, x, y, z);
    }

    // asked by the client before it sends the click
    @Override public boolean canPlaceBlockOnSide(World w, BlockPos pos, EnumFacing side, EntityPlayer p, ItemStack s) { return super.canPlaceBlockOnSide(w, lift(w, pos, side), side, p, s); }
}
