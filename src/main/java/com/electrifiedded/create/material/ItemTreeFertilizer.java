/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.material;

import net.minecraft.block.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;

/** Makes a sapling grow at once, even where bone meal would not find room for it. */
public class ItemTreeFertilizer extends Item {
    @Override
    public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        IBlockState s = w.getBlockState(pos);
        if (!(s.getBlock() instanceof BlockSapling) || !p.canPlayerEdit(pos, f, p.getHeldItem(hand))) return EnumActionResult.PASS;
        if (w.isRemote) { ItemDye.spawnBonemealParticles(w, pos, 100); return EnumActionResult.SUCCESS; }
        // the block below counts as good soil, what stands in the way goes
        for (int n = 0; n < 24 && w.getBlockState(pos).getBlock() == s.getBlock(); n++) {
            if (n == 12) clear(w, pos, s);
            ((BlockSapling) s.getBlock()).generateTree(w, pos, s, w.rand);
        }
        if (w.getBlockState(pos).getBlock() == s.getBlock()) return EnumActionResult.FAIL;
        if (!p.capabilities.isCreativeMode) p.getHeldItem(hand).shrink(1);
        return EnumActionResult.SUCCESS;
    }
    /** only leaves and plants; walls stay */
    private static void clear(World w, BlockPos pos, IBlockState sapling) {
        for (BlockPos p : BlockPos.getAllInBox(pos.add(-3, 1, -3), pos.add(3, 9, 3))) {
            IBlockState s = w.getBlockState(p);
            if (s.getBlock().isLeaves(s, w, p) || s.getBlock() instanceof BlockBush) w.destroyBlock(p, true);
        }
    }
}
