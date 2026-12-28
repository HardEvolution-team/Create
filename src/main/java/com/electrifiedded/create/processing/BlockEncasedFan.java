/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.BlockKinetic;
import com.electrifiedded.create.logistics.BlockChute;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;

/** Blows or draws air on the side "facing"; the shaft is on the other. */
public class BlockEncasedFan extends BlockKinetic {
    public BlockEncasedFan(ModernSpec s) { super(s, TileEncasedFan::new, ModernProps.FACING6); }

    @Override public boolean shaftTowards(IBlockAccess w, BlockPos pos, IBlockState s, EnumFacing side) { return side == s.getValue(ModernProps.FACING6).getOpposite(); }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        IBlockState s = super.getStateForPlacement(w, pos, side, hx, hy, hz, meta, p);
        for (EnumFacing f : EnumFacing.Plane.VERTICAL) if (w.getBlockState(pos.offset(f)).getBlock() instanceof BlockChute) return s.withProperty(ModernProps.FACING6, f);
        return front(w, pos, s, p);
    }

    /** faces the player, or away from a shaft */
    public static IBlockState front(World w, BlockPos pos, IBlockState s, EntityLivingBase p) {
        EnumFacing shaft = p != null && p.isSneaking() ? null : shaftSide(w, pos);
        return shaft == null ? s : s.withProperty(ModernProps.FACING6, shaft.getOpposite());
    }

    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        super.neighborChanged(s, w, pos, b, from);
        TileEntity t = w.getTileEntity(pos);
        if (t instanceof TileEncasedFan) ((TileEncasedFan) t).air.rebuild();
    }
}
