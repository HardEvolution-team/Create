/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.decor;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.kinetics.TileEncasedShaft;
import com.electrifiedded.create.redstone.BlockNixieTube;
import net.minecraft.block.*;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.*;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

import java.util.Random;

/** Metal beam: a pole or a beam along x, z or both. The arms are seen from the neighbours, saved is only its own axis. */
public class BlockGirder extends ModernBlock implements IWrenchable {
    public static final PropertyBool X = PropertyBool.create("x"), Z = PropertyBool.create("z"), TOP = PropertyBool.create("top"), BOTTOM = PropertyBool.create("bottom");
    private static final AxisAlignedBB POLE = box(4, 0, 4, 12, 16, 12), ALONG_X = box(0, 2, 4, 16, 14, 12), ALONG_Z = box(4, 2, 0, 12, 14, 16), CROSS = box(0, 0, 0, 16, 16, 16);

    public BlockGirder(ModernSpec s) {
        super(s, ModernProps.AXIS, X, Z, TOP, BOTTOM);
        derived(X, Z, TOP, BOTTOM);
        shape(b -> b.getValue(X) ? b.getValue(Z) ? CROSS : ALONG_X : b.getValue(Z) ? ALONG_Z : POLE);
    }

    private static boolean along(IBlockAccess w, BlockPos p, IBlockState s, Axis a) {
        if (s.getValue(ModernProps.AXIS) == a) return true;
        for (int i = -1; i < 2; i += 2) {
            IBlockState o = w.getBlockState(a == Axis.X ? p.add(0, 1, i) : p.add(i, 1, 0));
            if (com.electrifiedded.create.trains.BlockTrack.is(o) && o.getValue(com.electrifiedded.create.trains.BlockTrack.SHAPE) == (a == Axis.X ? com.electrifiedded.archaiclib.modern.rail.RailShape.XO : com.electrifiedded.archaiclib.modern.rail.RailShape.ZO)) return true;
        }
        for (EnumFacing f : EnumFacing.VALUES) {
            if (f.getAxis() != a) continue;
            IBlockState o = w.getBlockState(p.offset(f));
            if (o.getBlock() instanceof BlockGirder && o.getValue(ModernProps.AXIS) == a) return true;
            if (o.getBlock() instanceof Encased && o.getValue(ModernProps.HORIZONTAL_AXIS) != a) return true;
            if (o.getBlock() instanceof BlockPlacard && BlockPlacard.on(o) == f) return true;
        }
        return false;
    }
    static boolean upright(IBlockAccess w, BlockPos p, EnumFacing f) {
        IBlockState o = w.getBlockState(p.offset(f));
        Block b = o.getBlock();
        return b instanceof BlockGirder || b instanceof Encased || b instanceof BlockWall || b instanceof BlockFence || b instanceof BlockPlacard && BlockPlacard.on(o) == f || b instanceof BlockTorch && f == EnumFacing.UP;
    }
    @Override
    public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos p) {
        boolean pole = s.getValue(ModernProps.AXIS) == Axis.Y;
        return s.withProperty(X, along(w, p, s, Axis.X)).withProperty(Z, along(w, p, s, Axis.Z)).withProperty(TOP, pole || upright(w, p, EnumFacing.UP)).withProperty(BOTTOM, pole || upright(w, p, EnumFacing.DOWN));
    }
    @Override public IBlockState getStateForPlacement(World w, BlockPos p, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase e) { return getDefaultState().withProperty(ModernProps.AXIS, side.getAxis()); }
    @Override public BlockFaceShape getBlockFaceShape(IBlockAccess w, IBlockState s, BlockPos p, EnumFacing f) { return f.getAxis() == Axis.Y ? BlockFaceShape.CENTER_BIG : BlockFaceShape.UNDEFINED; }

    @Override
    public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        ItemStack h = e.getHeldItem(hand);
        if (h.getItem() != Item.getItemFromBlock(AllContent.SHAFT)) return false;
        if (w.isRemote) return true;
        boolean x = s.getActualState(w, p).getValue(X);
        w.setBlockState(p, AllContent.GIRDER_SHAFT.getDefaultState().withProperty(ModernProps.HORIZONTAL_AXIS, x || f.getAxis() == Axis.Z ? Axis.Z : Axis.X), 3);
        w.playSound(null, p, SoundEvents.BLOCK_METAL_HIT, SoundCategory.BLOCKS, .5f, 1.25f);
        if (!e.capabilities.isCreativeMode) h.shrink(1);
        return true;
    }
    @Override public boolean wrenched(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumFacing side) { return w.setBlockState(p, s.cycleProperty(ModernProps.AXIS), 3); }

    public static class Encased extends BlockKineticHorizontal {
        private static final AxisAlignedBB SHAPE = box(0, 2, 0, 16, 14, 16);
        public Encased(ModernSpec s) { super(s, TileEncasedShaft::new, TOP, BOTTOM); derived(TOP, BOTTOM); shape(SHAPE); }
        @Override public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos p) { return s.withProperty(TOP, upright(w, p, EnumFacing.UP)).withProperty(BOTTOM, upright(w, p, EnumFacing.DOWN)); }
        @Override public Item getItemDropped(IBlockState s, Random r, int fortune) { return Item.getItemFromBlock(AllContent.GIRDER); }
        @Override public void getDrops(NonNullList<ItemStack> l, IBlockAccess w, BlockPos p, IBlockState s, int fortune) { l.add(new ItemStack(AllContent.GIRDER)); l.add(new ItemStack(AllContent.SHAFT)); }
        @Override public ItemStack getPickBlock(IBlockState s, RayTraceResult h, World w, BlockPos p, EntityPlayer e) { return new ItemStack(AllContent.GIRDER); }
        @Override
        public boolean wrenched(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumFacing side) {
            w.setBlockState(p, AllContent.GIRDER.getDefaultState().withProperty(ModernProps.AXIS, s.getValue(ModernProps.HORIZONTAL_AXIS) == Axis.X ? Axis.Z : Axis.X), 3);
            if (!e.capabilities.isCreativeMode) net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(e, new ItemStack(AllContent.SHAFT));
            return true;
        }
    }
}
