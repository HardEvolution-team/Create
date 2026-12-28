/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.fluids;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import java.util.*;
import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.fluid.*;
import com.electrifiedded.archaiclib.modern.fluid.pipe.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.wrench.*;

/** Lets a hose down that fills and empties lakes. */
public class BlockHosePulley extends BlockKinetic {
    public BlockHosePulley(ModernSpec s) { super(s, TileHosePulley::new, ModernProps.FACING4); }

    static EnumFacing pipeSide(IBlockState s) { return s.getValue(ModernProps.FACING4).rotateYCCW(); }
    static EnumFacing shaftSide(IBlockState s) { return s.getValue(ModernProps.FACING4).rotateY(); }
    @Override public Axis rotorAxis(IBlockState s) { return shaftSide(s).getAxis(); }
    @Override public boolean shaftTowards(IBlockAccess w, BlockPos pos, IBlockState s, EnumFacing side) { return side == shaftSide(s); }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        EnumFacing f = p.getHorizontalFacing().getOpposite();
        for (EnumFacing d : EnumFacing.HORIZONTALS) if (!p.isSneaking() && shaft(w, pos, d)) { f = d.rotateYCCW(); break; }
        return getDefaultState().withProperty(ModernProps.FACING4, f);
    }
    private static boolean shaft(World w, BlockPos pos, EnumFacing d) {
        BlockPos n = pos.offset(d);
        IBlockState s = w.getBlockState(n);
        return s.getBlock() instanceof IRotor && ((IRotor) s.getBlock()).shaftTowards(w, n, s, d.getOpposite());
    }

    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        TileEntity t = w.getTileEntity(pos);
        if (t instanceof TileHosePulley && !w.isRemote) ((TileHosePulley) t).letGo();
        super.breakBlock(w, pos, s);
    }
}
