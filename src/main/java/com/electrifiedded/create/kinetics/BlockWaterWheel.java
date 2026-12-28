package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.BlockKinetic;
import net.minecraft.block.Block;
import net.minecraft.block.state.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;

import java.util.Random;

public class BlockWaterWheel extends BlockKinetic {
    public BlockWaterWheel(ModernSpec s) { super(s, TileWaterWheel::new, ModernProps.FACING6); }

    /** wheels stand side by side only on one shaft */
    @Override
    protected boolean fitsHere(World w, BlockPos pos, IBlockState s) {
        EnumFacing.Axis a = rotorAxis(s);
        for (EnumFacing f : EnumFacing.VALUES) {
            IBlockState n = w.getBlockState(pos.offset(f));
            if (n.getBlock() == this && (rotorAxis(n) != a || f.getAxis() != a)) return false;
        }
        return true;
    }

    /** falling water beside it is pulled down only by a solid side */
    @Override public BlockFaceShape getBlockFaceShape(IBlockAccess w, IBlockState s, BlockPos p, EnumFacing f) { return BlockFaceShape.SOLID; }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float x, float y, float z) {
        return TileWaterWheel.useMaterial(w, pos, p, hand);
    }

    @Override public void onBlockAdded(World w, BlockPos pos, IBlockState s) { super.onBlockAdded(w, pos, s); w.scheduleUpdate(pos, this, 1); }

    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        super.neighborChanged(s, w, pos, b, from);
        if (!w.isRemote) w.scheduleUpdate(pos, this, 1);
    }

    @Override public void updateTick(World w, BlockPos pos, IBlockState s, Random r) { TileWaterWheel.lookAtFlow(w, pos); }
}
