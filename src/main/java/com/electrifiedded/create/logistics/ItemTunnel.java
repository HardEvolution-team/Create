/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.logistics;

import com.electrifiedded.create.belt.BlockBelt;
import com.electrifiedded.create.belt.TileBelt;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Brings the casing for the belt along. */
public class ItemTunnel extends ItemBlock {
    private final BlockBelt.Casing casing;
    public ItemTunnel(Block b, BlockBelt.Casing c) { super(b); casing = c; }

    @Override
    public boolean placeBlockAt(ItemStack st, EntityPlayer p, World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, IBlockState s) {
        TileBelt b = w.isRemote ? null : BlockBelt.at(w, pos.down());
        if (b != null && !b.encased()) b.encase(casing);
        return super.placeBlockAt(st, p, w, pos, side, hx, hy, hz, s);
    }
}
