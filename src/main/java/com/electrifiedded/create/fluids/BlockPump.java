/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.fluids;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.*;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import java.util.*;
import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.fluid.*;
import com.electrifiedded.archaiclib.modern.fluid.pipe.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.wrench.*;

/** Moves fluid from its back to its front, whichever way it turns. */
public class BlockPump extends BlockKinetic {
    public BlockPump(ModernSpec s) {
        super(s, TilePump::new, ModernProps.FACING6);
        looksAround();
        AxisAlignedBB pole = box(2, 0, 2, 14, 16, 14);
        shape(st -> ModernShapes.along(pole, st.getValue(ModernProps.FACING6).getAxis()));
    }

    @Override public Cog cog(IBlockState s) { return Cog.SMALL; }
    @Override public boolean shaftTowards(IBlockAccess w, BlockPos pos, IBlockState s, EnumFacing side) { return false; }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        EnumFacing look = lookOrder(p)[0], to = p.isSneaking() ? look : look.getOpposite(), best = null;
        double least = Double.MAX_VALUE;
        if (!p.isSneaking()) for (EnumFacing d : EnumFacing.VALUES) {
            double n = new Vec3d(d.getDirectionVec()).distanceTo(new Vec3d(to.getDirectionVec()));
            if (n <= least && PipeGraph.connects(w, pos.offset(d), d)) { least = n; best = d; }
        }
        return getDefaultState().withProperty(ModernProps.FACING6, best == null || best.getAxis() == to.getAxis() ? to : best);
    }

    @Override
    public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) {
        TileKinetic.switchState(w, pos, s.withProperty(ModernProps.FACING6, s.getValue(ModernProps.FACING6).getOpposite()));
        PipeGraph.schedule(w, pos);
        return true;
    }

    @Override public void onBlockAdded(World w, BlockPos pos, IBlockState s) { super.onBlockAdded(w, pos, s); Pipes.added(w, pos); }
    @Override public void updateTick(World w, BlockPos pos, IBlockState s, Random r) { super.updateTick(w, pos, s, r); Pipes.ticked(w, pos, s); }
    @Override public void breakBlock(World w, BlockPos pos, IBlockState s) { Pipes.broken(w, pos, s); super.breakBlock(w, pos, s); }
    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        super.neighborChanged(s, w, pos, b, from);
        PipeGraph.neighbour(w, pos, s, from);
    }
}
