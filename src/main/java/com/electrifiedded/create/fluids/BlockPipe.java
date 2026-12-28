/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.fluids;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.*;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import javax.annotation.Nullable;
import java.util.*;
import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.fluid.*;
import com.electrifiedded.archaiclib.modern.fluid.pipe.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.wrench.*;
import com.electrifiedded.create.AllContent;
import net.minecraft.entity.Entity;

/** Turns to everything around it that takes fluid. */
public class BlockPipe extends BlockPipeBase {
    public BlockPipe(ModernSpec s) {
        super(s, SIDES);
        derived(SIDES);
        shape(st -> {
            double[] l = {4, 4, 4, 12, 12, 12};
            for (EnumFacing d : EnumFacing.VALUES) if (st.getValue(SIDES[d.getIndex()])) reach(l, d);
            return box(l[0], l[1], l[2], l[3], l[4], l[5]);
        });
    }

    private static void reach(double[] l, EnumFacing d) {
        boolean plus = d.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE;
        l[d.getAxis().ordinal() + (plus ? 3 : 0)] = plus ? 16 : 0;
    }

    @Override boolean open(IBlockState s, int mask, EnumFacing d) { return (mask & bit(d)) != 0; }
    @Override public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos pos) { return withSides(s, w, pos); }

    @Override
    public void addCollisionBoxToList(IBlockState s, World w, BlockPos pos, AxisAlignedBB area, List<AxisAlignedBB> out, @Nullable Entity e, boolean actual) {
        s = getActualState(s, w, pos);
        addCollisionBoxToList(pos, area, out, box(4, 4, 4, 12, 12, 12));
        for (EnumFacing d : EnumFacing.VALUES) if (s.getValue(SIDES[d.getIndex()])) {
            double[] l = {4, 4, 4, 12, 12, 12};
            reach(l, d);
            addCollisionBoxToList(pos, area, out, box(l[0], l[1], l[2], l[3], l[4], l[5]));
        }
    }

    /**
     * @param was    the sides so far, 0 if new
     * @param prefer runs that way if there is nothing to turn to
     * @param keep   this side stays as it was
     */
    static int connections(IBlockAccess w, BlockPos pos, int was, EnumFacing prefer, @Nullable EnumFacing keep) {
        int m = 0;
        for (EnumFacing d : EnumFacing.VALUES) if (d == keep ? (was & bit(d)) != 0 : PipeGraph.connects(w, pos.offset(d), d)) m |= bit(d);
        if (Integer.bitCount(m) > 1) return m;
        if (m != 0) return along(EnumFacing.VALUES[Integer.numberOfTrailingZeros(m)].getAxis());
        return Integer.bitCount(was) == 2 ? was : along(prefer.getAxis());
    }

    /** null if it bends or branches */
    @Nullable
    public static Axis straightAlong(IBlockAccess w, BlockPos pos) {
        TilePipe t = at(w, pos);
        if (t != null) for (Axis a : Axis.values()) if (t.sides() == along(a)) return a;
        return null;
    }

    /** more than two ways in one plane */
    public static boolean hasCasing(IBlockAccess w, BlockPos pos) {
        TilePipe t = at(w, pos);
        if (t != null) for (Axis a : Axis.values()) if (Integer.bitCount(t.sides() & ~along(a)) > 2) return true;
        return false;
    }

    @Override public void breakBlock(World w, BlockPos pos, IBlockState s) { com.electrifiedded.create.decor.Bracket.drop(w, pos); super.breakBlock(w, pos, s); }

    private static void update(World w, BlockPos pos, int m) {
        TilePipe t = at(w, pos);
        if (t == null || t.mask == m) return;
        t.mask = m;
        if (straightAlong(w, pos) == null) com.electrifiedded.create.decor.Bracket.drop(w, pos);
        t.sync();
        PipeGraph.schedule(w, pos);
    }

    @Override
    public void onBlockAdded(World w, BlockPos pos, IBlockState s) {
        update(w, pos, connections(w, pos, 0, EnumFacing.UP, null));
        super.onBlockAdded(w, pos, s);
    }

    @Override
    public void onBlockPlacedBy(World w, BlockPos pos, IBlockState s, EntityLivingBase p, ItemStack i) {
        super.onBlockPlacedBy(w, pos, s, p, i);
        if (!w.isRemote) update(w, pos, connections(w, pos, 0, lookOrder(p)[0], null));
    }

    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        TilePipe t = w.isRemote ? null : at(w, pos);
        if (t != null) for (EnumFacing d : EnumFacing.VALUES) if (pos.offset(d).equals(from)) update(w, pos, connections(w, pos, t.mask, d, d.getOpposite()));
        super.neighborChanged(s, w, pos, b, from);
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float x, float y, float z) { return encase(w, pos, p, hand); }

    /** gets a window */
    @Override
    public boolean wrenchedAt(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side, Vec3d hit) {
        if (com.electrifiedded.create.decor.Bracket.takeOff(w, pos, p)) return true;
        Axis a = straightAlong(w, pos);
        if (a == null) {
            double most = -1;
            for (Axis x : Axis.values()) {
                double d = Math.abs(x == Axis.X ? hit.x : x == Axis.Y ? hit.y : hit.z);
                if (x != side.getAxis() && d > most) { most = d; a = x; }
            }
        }
        if (a == null || a == side.getAxis()) return false;
        swap(w, pos, AllContent.GLASS_FLUID_PIPE.getDefaultState().withProperty(ModernProps.AXIS, a), 0);
        com.electrifiedded.create.AllAwards.give(p, "glass_pipe");
        return true;
    }
    @Override public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) { return false; }
}
