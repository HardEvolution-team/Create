package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;

public class BlockHandCrank extends BlockKinetic {
    public static final int RPM = 32;

    public BlockHandCrank(ModernSpec s) { this(s, TileHandCrank::new); }
    protected BlockHandCrank(ModernSpec s, java.util.function.Supplier<? extends TileKinetic> tile) { super(s, tile, ModernProps.FACING6); }

    @Override public boolean shaftTowards(IBlockAccess w, BlockPos pos, IBlockState s, EnumFacing side) { return side == s.getValue(ModernProps.FACING6).getOpposite(); }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase placer) {
        EnumFacing shaft = placer != null && placer.isSneaking() ? null : shaftSide(w, pos);
        return getDefaultState().withProperty(ModernProps.FACING6, shaft == null ? side : shaft.getOpposite());
    }

    private static boolean held(World w, BlockPos pos, EnumFacing facing) {
        BlockPos n = pos.offset(facing.getOpposite());
        return w.getBlockState(n).getCollisionBoundingBox(w, n) != null;
    }

    @Override protected boolean fitsHere(World w, BlockPos pos, IBlockState s) { return held(w, pos, s.getValue(ModernProps.FACING6)); }
    @Override public boolean canPlaceBlockOnSide(World w, BlockPos pos, EnumFacing side) { return super.canPlaceBlockOnSide(w, pos, side) && held(w, pos, side); }

    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        super.neighborChanged(s, w, pos, b, from);
        if (!w.isRemote && !held(w, pos, s.getValue(ModernProps.FACING6))) w.destroyBlock(pos, true);
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float x, float y, float z) {
        TileKinetic t = tileAt(w, pos);
        if (p.isSpectator() || !(t instanceof TileHandCrank)) return false;
        ((TileHandCrank) t).crank(p.isSneaking());
        p.addExhaustion(RPM * .01f);
        com.electrifiedded.create.AllAwards.give(p, "hand_crank_000");
        return true;
    }
}
