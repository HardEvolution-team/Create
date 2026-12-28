package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.BlockKinetic;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Presses the items lying on the block below, on a depot or in a basin two below. */
public class BlockMechanicalPress extends BlockKinetic {
    public BlockMechanicalPress(ModernSpec s) { super(s, TileMechanicalPress::new, ModernProps.FACING4); }

    @Override public boolean canPlaceBlockAt(World w, BlockPos pos) { return super.canPlaceBlockAt(w, pos) && BlockBasin.at(w, pos.down()) == null; }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        EnumFacing f = p != null && p.isSneaking() ? null : shaftSide(w, pos);
        if (f == null || f.getAxis() == EnumFacing.Axis.Y) f = p == null ? EnumFacing.NORTH : p.getHorizontalFacing().getOpposite();
        return getDefaultState().withProperty(ModernProps.FACING4, f);
    }
}
