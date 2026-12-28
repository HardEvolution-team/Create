/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.logistics;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.logistics.ISideInput;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import com.electrifiedded.create.belt.BlockBelt;
import com.electrifiedded.create.belt.TileBelt;
import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.EnumFacing.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.Locale;

/** Over an encased level belt; opens to belts and depots beside it and gives each of them one item of a stack that passes. */
public class BlockTunnel extends ModernBlock implements IWrenchable {
    public enum Shape implements IStringSerializable {
        STRAIGHT, WINDOW, CLOSED, T_LEFT, T_RIGHT, CROSS;
        @Override public String getName() { return name().toLowerCase(Locale.ROOT); }
        boolean junction() { return this == T_LEFT || this == T_RIGHT || this == CROSS; }
        /** to the side clockwise from the positive end of the axis */
        boolean left() { return this == T_LEFT || this == CROSS; }
        boolean right() { return this == T_RIGHT || this == CROSS; }
        boolean window() { return this == WINDOW || this == CLOSED; }
    }
    public static final PropertyEnum<Axis> AXIS = ModernProps.HORIZONTAL_AXIS;
    public static final PropertyEnum<Shape> SHAPE = PropertyEnum.create("shape", Shape.class);
    private static final AxisAlignedBB OUTLINE = box(0, -5, 0, 16, 16, 16);

    private final boolean brass;
    /** @param brass with filters, connects to those beside it */
    public BlockTunnel(ModernSpec s, boolean brass) {
        super(s, AXIS, SHAPE);
        this.brass = brass;
        shape(OUTLINE);
        collision(b -> FULL_BLOCK_AABB);
    }

    static EnumFacing left(Axis a) { return EnumFacing.getFacingFromAxis(AxisDirection.POSITIVE, a).rotateY(); }

    @Nullable static TileTunnel at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TileTunnel ? (TileTunnel) t : null; }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return brass ? new TileBrassTunnel() : new TileTunnel(); }
    @Override public boolean eventReceived(IBlockState s, World w, BlockPos pos, int id, int param) { return TileBlockEvents.receive(s, w, pos, id, param); }

    private static boolean levelBelt(World w, BlockPos pos) { TileBelt b = BlockBelt.at(w, pos.down()); return b != null && b.lineFlat(); }
    @Override public boolean canPlaceBlockAt(World w, BlockPos pos) { return super.canPlaceBlockAt(w, pos) && levelBelt(w, pos); }

    private static boolean opensTo(World w, BlockPos p, EnumFacing side) {
        if (!w.isBlockLoaded(p)) return false;
        IBlockState s = w.getBlockState(p);
        if (s.getBlock() instanceof BlockBelt) return s.getValue(BlockBelt.FACING).getAxis() == side.getAxis();
        TileEntity t = w.getTileEntity(p);
        return t instanceof ISideInput && ((ISideInput) t).takesMoving(side);
    }

    private static boolean extendedFunnel(IBlockState s, EnumFacing mouth) {
        return s.getBlock() instanceof BlockBeltFunnel && s.getValue(BlockBeltFunnel.SHAPE) == BlockBeltFunnel.Shape.EXTENDED && s.getValue(ModernProps.FACING4) == mouth;
    }
    /** its side is hidden, no flap there */
    static boolean closedBy(IBlockState neighbour, EnumFacing side) { return neighbour.getBlock() instanceof BlockTunnel || extendedFunnel(neighbour, side.getOpposite()); }

    IBlockState fitting(World w, BlockPos pos) {
        IBlockState b = w.getBlockState(pos.down()), s = getDefaultState();
        Axis a = b.getBlock() instanceof BlockBelt ? b.getValue(BlockBelt.FACING).getAxis() : Axis.X;
        EnumFacing left = left(a), on = EnumFacing.getFacingFromAxis(AxisDirection.POSITIVE, a), back = on.getOpposite();
        boolean l = opensTo(w, pos.down().offset(left), left), r = opensTo(w, pos.down().offset(left.getOpposite()), left.getOpposite());
        Shape h = l && r ? Shape.CROSS : l ? Shape.T_LEFT : r ? Shape.T_RIGHT : Shape.STRAIGHT;
        if (h == Shape.STRAIGHT) {
            IBlockState n = w.getBlockState(pos.offset(on)), m = w.getBlockState(pos.offset(back));
            if (closedBy(n, on) && closedBy(m, back) && !(extendedFunnel(n, back) && extendedFunnel(m, on))) h = Shape.WINDOW;
        }
        return s.withProperty(AXIS, a).withProperty(SHAPE, h);
    }

    /** the belt or something beside it has changed */
    public void look(World w, BlockPos pos) {
        if (w.isRemote) return;
        IBlockState s = w.getBlockState(pos);
        if (s.getBlock() != this) return;
        TileBelt b = BlockBelt.at(w, pos.down());
        if (!levelBelt(w, pos) || !b.encased()) { w.destroyBlock(pos, true); return; }
        IBlockState n = fitting(w, pos);
        // closed by hand
        if (n.getValue(SHAPE) == Shape.WINDOW && s.getValue(SHAPE) == Shape.CLOSED) n = n.withProperty(SHAPE, Shape.CLOSED);
        if (n != s) w.setBlockState(pos, n, 3);
        TileTunnel t = at(w, pos);
        if (t != null) t.look(n);
    }

    @Override public void onBlockAdded(World w, BlockPos pos, IBlockState s) { super.onBlockAdded(w, pos, s); w.scheduleUpdate(pos, this, 1); }
    @Override public void updateTick(World w, BlockPos pos, IBlockState s, java.util.Random r) { look(w, pos); }
    @Override public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) { if (from.getY() <= pos.getY()) look(w, pos); }

    @Override public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) { return fitting(w, pos); }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing side, float x, float y, float z) {
        TileTunnel t = at(w, pos);
        return hand == EnumHand.MAIN_HAND && p.getHeldItem(hand).isEmpty() && t instanceof TileBrassTunnel && ((TileBrassTunnel) t).giveTo(p);
    }

    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        TileTunnel t = at(w, pos);
        if (t instanceof TileBrassTunnel) ((TileBrassTunnel) t).dropAll();
        super.breakBlock(w, pos, s);
    }

    @Override
    public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) {
        Shape h = s.getValue(SHAPE);
        return h.window() && w.setBlockState(pos, s.withProperty(SHAPE, h == Shape.CLOSED ? Shape.WINDOW : Shape.CLOSED), 2);
    }
}
