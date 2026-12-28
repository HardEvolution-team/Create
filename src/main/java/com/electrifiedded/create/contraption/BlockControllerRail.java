/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import net.minecraft.block.*;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.*;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/** Drives carts one way, the faster the stronger its signal is. */
public class BlockControllerRail extends BlockRailBase implements IWrenchable {
    public static final PropertyEnum<EnumRailDirection> SHAPE = PropertyEnum.create("shape", EnumRailDirection.class, d -> d.getMetadata() < 6);
    public static final PropertyBool BACKWARDS = PropertyBool.create("backwards");

    public BlockControllerRail() { super(true); setHardness(.7f); setSoundType(SoundType.METAL); setDefaultState(blockState.getBaseState().withProperty(SHAPE, EnumRailDirection.NORTH_SOUTH).withProperty(BACKWARDS, false)); }

    @Override public IProperty<EnumRailDirection> getShapeProperty() { return SHAPE; }
    @Override protected BlockStateContainer createBlockState() { return new BlockStateContainer(this, SHAPE, BACKWARDS); }
    @Override public int getMetaFromState(IBlockState s) { return s.getValue(SHAPE).getMetadata() + (s.getValue(BACKWARDS) ? 8 : 0); }
    @SuppressWarnings("deprecation") @Override public IBlockState getStateFromMeta(int m) { return getDefaultState().withProperty(SHAPE, EnumRailDirection.byMetadata(Math.min(m & 7, 5))).withProperty(BACKWARDS, m > 7); }

    private static EnumFacing points(EnumRailDirection d) {
        switch (d) {
            case ASCENDING_WEST: case EAST_WEST: return EnumFacing.WEST;
            case ASCENDING_EAST: return EnumFacing.EAST;
            case ASCENDING_SOUTH: return EnumFacing.SOUTH;
            default: return EnumFacing.NORTH;
        }
    }
    static EnumFacing way(EnumRailDirection d, boolean backwards) { EnumFacing f = points(d); return backwards ^ (d == EnumRailDirection.ASCENDING_SOUTH || d == EnumRailDirection.ASCENDING_EAST) ? f.getOpposite() : f; }
    static EnumFacing way(IBlockState s) { return way(s.getValue(SHAPE), s.getValue(BACKWARDS)); }

    @Override public IBlockState getStateForPlacement(World w, BlockPos p, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase e, EnumHand hand) { return getDefaultState().withProperty(BACKWARDS, e.getHorizontalFacing().getAxisDirection() == EnumFacing.AxisDirection.POSITIVE); }

    @Nullable
    private static BlockPos next(World w, BlockPos p, boolean back) {
        IBlockState s = w.getBlockState(p);
        EnumFacing f = way(s);
        BlockPos n = p.offset(back ? f.getOpposite() : f);
        for (BlockPos q : new BlockPos[]{n, n.down(), n.up()}) {
            if (q.getY() > p.getY() && !s.getValue(SHAPE).isAscending()) continue;
            IBlockState o = w.isBlockLoaded(q) ? w.getBlockState(q) : null;
            if (o != null && o.getBlock() instanceof BlockControllerRail && way(o) == f) return q;
        }
        return null;
    }
    /** between two signals it is mixed */
    public static int power(World w, BlockPos p) {
        int own = w.getRedstonePowerFromNeighbors(p);
        if (own != 0) return own;
        int[] far = new int[2], power = new int[2];
        for (int d = 0; d < 2; d++) for (BlockPos q = next(w, p, d == 1); q != null && far[d] < 15; q = next(w, q, d == 1)) { far[d]++; if ((power[d] = w.getRedstonePowerFromNeighbors(q)) != 0) break; }
        if (far[0] > 8 && far[1] > 8) return 0;
        if (power[1] == 0 && far[0] <= 8) return power[0];
        if (power[0] == 0 && far[1] <= 8) return power[1];
        return power[0] != 0 && power[1] != 0 ? MathHelper.ceil((power[1] * far[0] + power[0] * far[1]) / (double) (far[0] + far[1])) : 0;
    }

    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos p, Block b, BlockPos from) {
        super.neighborChanged(s, w, p, b, from);
        if (w.isRemote || w.getBlockState(p).getBlock() != this || b == this) return;
        // its colour shows the signal
        for (int d = 0; d < 2; d++) { int n = 0; for (BlockPos q = p; q != null && n++ < 16; q = next(w, q, d == 1)) { IBlockState o = w.getBlockState(q); w.notifyBlockUpdate(q, o, o, 2); w.updateComparatorOutputLevel(q, this); } }
    }

    static void brake(BlockPos p, EntityMinecart c) {
        c.motionX = (p.getX() + .5 - c.posX) / 16; c.motionY = 0; c.motionZ = (p.getZ() + .5 - c.posZ) / 16;
        if (c instanceof EntityMinecartFurnace) ((EntityMinecartFurnace) c).pushX = ((EntityMinecartFurnace) c).pushZ = 0;
    }
    @Override
    public void onMinecartPass(World w, EntityMinecart c, BlockPos p) {
        if (w.isRemote) return;
        IBlockState s = w.getBlockState(p);
        if (s.getBlock() != this) return;
        EnumFacing f = way(s);
        double v = c.getMaxCartSpeedOnRail() * power(w, p) / 15d;
        if (c instanceof EntityMinecartFurnace) { ((EntityMinecartFurnace) c).pushX = f.getXOffset(); ((EntityMinecartFurnace) c).pushZ = f.getZOffset(); }
        double along = c.motionX * f.getXOffset() + c.motionZ * f.getZOffset(), all = c.motionX * c.motionX + c.motionZ * c.motionZ;
        if (v > 0 && (along >= 0 || all < 1e-4)) { c.motionX = f.getXOffset() * v; c.motionY = 0; c.motionZ = f.getZOffset() * v; }
        else brake(p, c);
    }

    @Override public boolean hasComparatorInputOverride(IBlockState s) { return true; }
    @Override public int getComparatorInputOverride(IBlockState s, World w, BlockPos p) { return power(w, p); }
    @Override
    public boolean wrenched(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumFacing side) { return w.setBlockState(p, s.cycleProperty(BACKWARDS), 3); }
    @Override
    public IBlockState withRotation(IBlockState s, Rotation r) {
        if (r == Rotation.NONE) return s;
        EnumFacing to = r.rotate(way(s));
        EnumRailDirection d = s.getValue(SHAPE), n = d;
        if (d.isAscending()) { EnumFacing up = r.rotate(points(d)); n = up == EnumFacing.EAST ? EnumRailDirection.ASCENDING_EAST : up == EnumFacing.WEST ? EnumRailDirection.ASCENDING_WEST : up == EnumFacing.NORTH ? EnumRailDirection.ASCENDING_NORTH : EnumRailDirection.ASCENDING_SOUTH; }
        else if (r != Rotation.CLOCKWISE_180) n = d == EnumRailDirection.EAST_WEST ? EnumRailDirection.NORTH_SOUTH : EnumRailDirection.EAST_WEST;
        return s.withProperty(SHAPE, n).withProperty(BACKWARDS, way(n, false) != to);
    }
}
