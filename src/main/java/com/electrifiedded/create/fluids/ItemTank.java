/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.fluids;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import java.util.*;
import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.fluid.*;
import com.electrifiedded.archaiclib.modern.fluid.pipe.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.wrench.*;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.EnumActionResult;

/** On top of or below a wide tank it adds a whole layer. */
public class ItemTank extends ItemBlock {
    public ItemTank(Block b) { super(b); }

    @Override
    public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand hand, EnumFacing side, float x, float y, float z) {
        TileTank t = w.getBlockState(pos).getBlock() == getBlock() && side.getAxis() == Axis.Y && !p.isSneaking() ? BlockTank.at(w, pos) : null, o = t == null ? null : t.body();
        BlockPos at = pos.offset(side);
        int width = o == null || at.getY() >= o.getPos().getY() && at.getY() < o.getPos().getY() + o.length ? 1 : o.width;
        BlockPos corner = width == 1 ? at : new BlockPos(o.getPos().getX(), at.getY(), o.getPos().getZ());
        EnumActionResult r = super.onItemUse(p, w, pos, hand, side, x, y, z);
        if (r != EnumActionResult.SUCCESS || width == 1 || w.isRemote) return r;
        List<BlockPos> free = new ArrayList<>();
        for (BlockPos q : BlockPos.getAllInBox(corner, corner.add(width - 1, 0, width - 1))) {
            IBlockState s = w.getBlockState(q);
            if (s.getBlock() == getBlock()) continue;
            if (!s.getBlock().isReplaceable(w, q)) return r;
            free.add(q);
        }
        ItemStack held = p.getHeldItem(hand);
        if (!p.isCreative() && held.getCount() < free.size()) return r;
        for (BlockPos q : free) if (p.canPlayerEdit(q, side, held)) super.onItemUse(p, w, q, hand, side, x, y, z);
        return r;
    }
}
