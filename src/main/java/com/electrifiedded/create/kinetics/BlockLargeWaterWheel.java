package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.BlockKinetic;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.state.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;

import java.util.Random;

/** The middle of a wheel of 3x3 blocks; the other eight are {@link BlockWaterWheelPart}. */
public class BlockLargeWaterWheel extends BlockKinetic {
    public BlockLargeWaterWheel(ModernSpec s) { super(s, TileWaterWheel.Large::new, ModernProps.AXIS); turning(); }

    @Override
    protected boolean fitsHere(World w, BlockPos pos, IBlockState s) {
        EnumFacing.Axis a = rotorAxis(s);
        for (EnumFacing f : EnumFacing.VALUES) {
            if (f.getAxis() == a) continue;
            BlockPos p = pos.offset(f), q = p.offset(f.rotateAround(a));
            if (!w.getBlockState(p).getBlock().isReplaceable(w, p) || !w.getBlockState(q).getBlock().isReplaceable(w, q)) return false;
        }
        return true;
    }

    @Override public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) { return false; }
    @Override public BlockFaceShape getBlockFaceShape(IBlockAccess w, IBlockState s, BlockPos p, EnumFacing f) { return BlockFaceShape.SOLID; }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float x, float y, float z) {
        return TileWaterWheel.useMaterial(w, pos, p, hand);
    }

    @Override public void onBlockAdded(World w, BlockPos pos, IBlockState s) { super.onBlockAdded(w, pos, s); w.scheduleUpdate(pos, this, 1); }

    @Override
    public void updateTick(World w, BlockPos pos, IBlockState s, Random r) {
        EnumFacing.Axis a = rotorAxis(s);
        for (EnumFacing side : EnumFacing.VALUES) {
            if (side.getAxis() == a) continue;
            EnumFacing next = side.rotateAround(a);
            if (!part(w, pos, pos.offset(side), side) || !part(w, pos, pos.offset(side).offset(next), next)) return;
        }
        TileWaterWheel.lookAtFlow(w, pos);
    }

    /** @param out away from the middle, along the way back to it */
    private static boolean part(World w, BlockPos middle, BlockPos p, EnumFacing out) {
        IBlockState want = AllContent.WATER_WHEEL_STRUCTURE.getDefaultState().withProperty(ModernProps.FACING6, out.getOpposite()), is = w.getBlockState(p);
        if (is == want) return true;
        if (!is.getBlock().isReplaceable(w, p)) { w.destroyBlock(middle, true); return false; }
        w.setBlockState(p, want);
        return true;
    }
}
