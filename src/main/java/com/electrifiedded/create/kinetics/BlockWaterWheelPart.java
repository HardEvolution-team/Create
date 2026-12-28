package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.goggles.IGoggleProxy;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.Block;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.state.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.Random;

/** Invisible outer block of a large water wheel; its facing leads to the middle, from a corner over the side. */
public class BlockWaterWheelPart extends ModernBlock implements IGoggleProxy, IWrenchable {
    public BlockWaterWheelPart(ModernSpec s) { super(s, ModernProps.FACING6); }

    /** null = the wheel is gone */
    @Nullable
    static BlockPos middle(IBlockAccess w, BlockPos pos, IBlockState s) {
        for (int i = 0; i < 2 && s.getBlock() instanceof BlockWaterWheelPart; i++) {
            EnumFacing f = s.getValue(ModernProps.FACING6);
            pos = pos.offset(f);
            s = w.getBlockState(pos);
            if (s.getBlock() == AllContent.LARGE_WATER_WHEEL) return s.getValue(ModernProps.AXIS) == f.getAxis() ? null : pos;
        }
        return null;
    }

    @Override public EnumBlockRenderType getRenderType(IBlockState s) { return EnumBlockRenderType.INVISIBLE; }
    @SuppressWarnings("deprecation") @Override public EnumPushReaction getPushReaction(IBlockState s) { return EnumPushReaction.BLOCK; }
    @Override public Item getItemDropped(IBlockState s, Random r, int fortune) { return Items.AIR; }
    @Override public ItemStack getPickBlock(IBlockState s, RayTraceResult t, World w, BlockPos p, EntityPlayer e) { return new ItemStack(AllContent.LARGE_WATER_WHEEL); }
    @Override public BlockFaceShape getBlockFaceShape(IBlockAccess w, IBlockState s, BlockPos p, EnumFacing f) { return BlockFaceShape.SOLID; }
    @Override public BlockPos infoSource(World w, BlockPos pos, IBlockState s) { BlockPos m = middle(w, pos, s); return m == null ? pos : m; }

    @Override public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) { return false; }
    @Override
    public void sneakWrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) {
        BlockPos m = middle(w, pos, s);
        if (m != null) ((IWrenchable) AllContent.LARGE_WATER_WHEEL).sneakWrenched(w, m, w.getBlockState(m), p, side);
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float x, float y, float z) {
        BlockPos m = middle(w, pos, s);
        return m != null && TileWaterWheel.useMaterial(w, m, p, hand);
    }

    @Override
    public void onBlockHarvested(World w, BlockPos pos, IBlockState s, EntityPlayer p) {
        BlockPos m = middle(w, pos, s);
        if (m != null && !w.isRemote && p.isCreative()) w.destroyBlock(m, false);
        super.onBlockHarvested(w, pos, s, p);
    }

    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        BlockPos m = middle(w, pos, s);
        if (m != null) w.destroyBlock(m, true);
        super.breakBlock(w, pos, s);
    }

    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        super.neighborChanged(s, w, pos, b, from);
        if (w.isRemote) return;
        BlockPos m = middle(w, pos, s);
        if (m != null) w.scheduleUpdate(m, AllContent.LARGE_WATER_WHEEL, 1);
        else w.scheduleUpdate(pos, this, 1);
    }

    @Override public void updateTick(World w, BlockPos pos, IBlockState s, Random r) { if (middle(w, pos, s) == null) w.setBlockToAir(pos); }
}
