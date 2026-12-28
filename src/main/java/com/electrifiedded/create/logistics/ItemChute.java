/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.logistics;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Used on the side of a chute it goes one higher and slants down onto it; a straight one there is bent. */
public class ItemChute extends ItemBlock {
    public ItemChute(Block b) { super(b); }

    @Override
    public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
        if (p.isSneaking() || side.getAxis().isVertical() || !(w.getBlockState(pos).getBlock() instanceof BlockChute)) return super.onItemUse(p, w, pos, hand, side, hx, hy, hz);
        BlockPos at = pos.offset(side).up();
        IBlockState s = w.getBlockState(at);
        if (s.getBlock().isReplaceable(w, at)) return super.onItemUse(p, w, at, hand, side, hx, hy, hz);
        if (BlockChute.facing(s) != EnumFacing.DOWN || !p.canPlayerEdit(at, side, p.getHeldItem(hand)) || !w.isBlockModifiable(p, at)) return EnumActionResult.FAIL;
        BlockChute b = (BlockChute) s.getBlock();
        if (!w.isRemote) b.change(w, at, s, b.connected(w, at, s.withProperty(BlockChute.FACING, side)));
        return EnumActionResult.SUCCESS;
    }
}
