/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

/** Rope pulley; its rope: {@link BlockRope}. */
public class BlockPulley extends BlockKineticHorizontal {
    public BlockPulley(ModernSpec s) { super(s, TilePulley::new); }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        TileEntity t = w.getTileEntity(pos);
        if (!p.capabilities.allowEdit || p.isSneaking() || !p.getHeldItem(hand).isEmpty() || !(t instanceof TilePulley)) return false;
        if (!w.isRemote) ((TilePulley) t).toggle();
        return true;
    }
    @Override public void breakBlock(World w, BlockPos p, IBlockState s) { super.breakBlock(w, p, s); if (!w.isRemote && w.getBlockState(p.down()).getBlock() instanceof BlockRope) w.destroyBlock(p.down(), false); }
}

class BlockRope extends ModernBlock {
    private static final AxisAlignedBB ROPE = box(6, 0, 6, 10, 16, 10), MAGNET = box(3, 0, 3, 13, 16, 13);
    BlockRope(ModernSpec s, boolean magnet) { super(s); shape(magnet ? MAGNET : ROPE); }
    @Override public Item getItemDropped(IBlockState s, java.util.Random r, int fortune) { return net.minecraft.init.Items.AIR; }
    @Override public ItemStack getPickBlock(IBlockState s, RayTraceResult h, World w, BlockPos p, EntityPlayer e) { return new ItemStack(AllContent.ROPE_PULLEY); }
    @Override public net.minecraft.block.material.EnumPushReaction getPushReaction(IBlockState s) { return net.minecraft.block.material.EnumPushReaction.BLOCK; }

    /** all of it falls; the pulley starts anew */
    @Override
    public void breakBlock(World w, BlockPos p, IBlockState s) {
        super.breakBlock(w, p, s);
        if (w.isRemote) return;
        TileEntity t = w.getTileEntity(p.up());
        if (t instanceof TilePulley) ((TilePulley) t).cutOff();
        for (BlockPos n : new BlockPos[]{p.up(), p.down()}) if (w.getBlockState(n).getBlock() instanceof BlockRope) w.destroyBlock(n, false);
    }
}
