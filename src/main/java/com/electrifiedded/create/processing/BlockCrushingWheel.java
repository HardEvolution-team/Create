/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.BlockKinetic;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;

/** Two of them with one block between, turning against each other, crush what is between them ({@link BlockCrusher}). */
public class BlockCrushingWheel extends BlockKinetic {
    public BlockCrushingWheel(ModernSpec s) { super(s, TileCrushingWheel::new, ModernProps.AXIS); }

    @Override
    protected boolean fitsHere(World w, BlockPos pos, IBlockState s) {
        Axis a = s.getValue(ModernProps.AXIS);
        for (EnumFacing f : EnumFacing.VALUES) {
            IBlockState n = w.getBlockState(pos.offset(f));
            if (n.getBlock() == this && (f.getAxis() != a || n.getValue(ModernProps.AXIS) != a)) return false;
            if (n.getBlock() instanceof BlockCrusher && f.getAxis() != a) return false;
        }
        return true;
    }

    private static Iterable<EnumFacing> across(IBlockState s) {
        java.util.List<EnumFacing> l = new java.util.ArrayList<>();
        for (EnumFacing f : EnumFacing.VALUES) if (f.getAxis() != s.getValue(ModernProps.AXIS)) l.add(f);
        return l;
    }

    /** makes, turns or removes what is between this wheel and the ones two blocks away */
    void look(World w, BlockPos pos, IBlockState s) {
        TileCrushingWheel me = TileCrushingWheel.at(w, pos);
        if (me == null) return;
        for (EnumFacing f : across(s)) {
            BlockPos mid = pos.offset(f), far = pos.offset(f, 2);
            if (!w.isBlockLoaded(far)) continue;
            IBlockState o = w.getBlockState(far), was = w.getBlockState(mid);
            boolean exists = was.getBlock() instanceof BlockCrusher;
            TileCrushingWheel other = o.getBlock() == this && o.getValue(ModernProps.AXIS) == s.getValue(ModernProps.AXIS) ? TileCrushingWheel.at(w, far) : null;
            if (other == null) { if (exists) w.setBlockToAir(mid); continue; }
            if (!exists && !was.getMaterial().isReplaceable()) continue;
            float a = me.speed(), b = other.speed();
            boolean works = a * b < 0;
            if (works) { com.electrifiedded.create.AllAwards.give(me, "crushing_wheel"); if (Math.abs(a) > com.electrifiedded.archaiclib.modern.kinetics.KineticConfig.maxRpm - 1) com.electrifiedded.create.AllAwards.give(me, "crusher_maxed_0000"); }
            EnumFacing to = !works ? exists ? was.getValue(ModernProps.FACING6) : EnumFacing.DOWN : flow(s.getValue(ModernProps.AXIS), f, a);
            IBlockState n = AllContent.CRUSHER.getDefaultState().withProperty(ModernProps.FACING6, to).withProperty(BlockCrusher.VALID, works);
            if (n != was) w.setBlockState(mid, n, 3);
            TileCrusher c = BlockCrusher.at(w, mid);
            if (c != null) c.speed(works ? Math.abs(a) / 50 : 0);
        }
    }

    private static EnumFacing flow(Axis wheel, EnumFacing side, float speed) {
        EnumFacing a = EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, wheel), b = EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, side.getAxis());
        net.minecraft.util.math.BlockPos c = new BlockPos(a.getDirectionVec()).crossProduct(b.getDirectionVec());
        int n = (speed > 0 ? 1 : -1) * side.getAxisDirection().getOffset();
        return EnumFacing.getFacingFromVector(c.getX() * n, c.getY() * n, c.getZ() * n);
    }

    @Override public boolean isOpaqueCube(IBlockState s) { return false; }

    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        super.breakBlock(w, pos, s);
        for (EnumFacing f : across(s)) if (w.isBlockLoaded(pos.offset(f)) && w.getBlockState(pos.offset(f)).getBlock() instanceof BlockCrusher) w.setBlockToAir(pos.offset(f));
    }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        // along with a wheel nearby
        for (EnumFacing f : EnumFacing.VALUES) for (int i = 1; i <= 2; i++) {
            IBlockState n = w.getBlockState(pos.offset(f, i));
            if (n.getBlock() != this || i == 2 && f.getAxis() == n.getValue(ModernProps.AXIS)) continue;
            if (shaftSide(w, pos) == null) return getDefaultState().withProperty(ModernProps.AXIS, n.getValue(ModernProps.AXIS));
        }
        return super.getStateForPlacement(w, pos, side, hx, hy, hz, meta, p);
    }
}
