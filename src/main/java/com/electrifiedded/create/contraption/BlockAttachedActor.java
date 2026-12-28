/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.block.TileModern;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

/** Harvester and plough: hang on the side of a block and work only on the way. */
public class BlockAttachedActor extends ModernBlock {
    private static final AxisAlignedBB BASE = box(0, 2, 0, 16, 14, 3);
    private final boolean tile;

    /** @param tile has a turning part that is drawn on its own */
    public BlockAttachedActor(ModernSpec s, boolean tile) {
        super(s, ModernProps.FACING4);
        this.tile = tile;
        shape(b -> ModernShapes.fromSouth(BASE, b.getValue(ModernProps.FACING4)));
    }

    @Override public boolean hasTileEntity(IBlockState s) { return tile; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return tile ? new Tile() : null; }
    private static boolean holds(World w, BlockPos p, EnumFacing f) { BlockPos n = p.offset(f.getOpposite()); return w.getBlockState(n).isSideSolid(w, n, f) || w.getBlockState(n).isFullCube(); }
    @Override public boolean canPlaceBlockOnSide(World w, BlockPos p, EnumFacing f) { return f.getAxis().isHorizontal() && holds(w, p, f) && super.canPlaceBlockOnSide(w, p, f); }
    @Override public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) { return getDefaultState().withProperty(ModernProps.FACING4, side.getAxis().isHorizontal() ? side : EnumFacing.NORTH); }

    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        super.neighborChanged(s, w, pos, b, from);
        if (!w.isRemote && !holds(w, pos, s.getValue(ModernProps.FACING4))) w.destroyBlock(pos, true);
    }

    public static class Tile extends TileModern {
        /** client, on a contraption: degrees per tick */
        public float speed;
    }
}
