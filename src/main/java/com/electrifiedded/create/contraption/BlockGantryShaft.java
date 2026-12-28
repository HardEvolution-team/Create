/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

import java.util.*;

/** Carriages run along it; with a signal it turns their shafts instead. */
public class BlockGantryShaft extends BlockKinetic {
    public enum Part implements IStringSerializable { START, MIDDLE, END, SINGLE; @Override public String getName() { return name().toLowerCase(Locale.ROOT); } }
    public static final PropertyEnum<Part> PART = PropertyEnum.create("part", Part.class);
    private static final AxisAlignedBB SHAPE = box(4, 0, 4, 12, 16, 12);

    public BlockGantryShaft(ModernSpec s) {
        super(s, Tile::new, ModernProps.FACING6, ModernProps.POWERED, PART);
        derived(PART);
        shape(b -> ModernShapes.along(SHAPE, b.getValue(ModernProps.FACING6).getAxis()));
    }

    static boolean same(IBlockState s, EnumFacing f) { return s.getBlock() instanceof BlockGantryShaft && s.getValue(ModernProps.FACING6) == f; }
    static Part part(IBlockAccess w, BlockPos p, IBlockState s) {
        EnumFacing f = s.getValue(ModernProps.FACING6);
        boolean on = same(w.getBlockState(p.offset(f)), f), back = same(w.getBlockState(p.offset(f.getOpposite())), f);
        return on ? back ? Part.MIDDLE : Part.START : back ? Part.END : Part.SINGLE;
    }
    @Override public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos p) { return s.withProperty(PART, part(w, p, s)); }
    @Override public boolean shaftTowards(IBlockAccess w, BlockPos p, IBlockState s, EnumFacing side) { return side.getAxis() == s.getValue(ModernProps.FACING6).getAxis(); }
    @Override public boolean sameRotation(IBlockState a, IBlockState b) { return super.sameRotation(a, b) && a.getValue(ModernProps.POWERED) == b.getValue(ModernProps.POWERED); }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        IBlockState s = super.getStateForPlacement(w, pos, side, hx, hy, hz, meta, p), on = w.getBlockState(pos.offset(side.getOpposite()));
        if (on.getBlock() == this && on.getValue(ModernProps.FACING6).getAxis() == side.getAxis()) s = s.withProperty(ModernProps.FACING6, p != null && p.isSneaking() ? on.getValue(ModernProps.FACING6).getOpposite() : on.getValue(ModernProps.FACING6));
        return s.withProperty(ModernProps.POWERED, line(w, pos, s.getValue(ModernProps.FACING6)).stream().anyMatch(w::isBlockPowered));
    }

    private static List<BlockPos> line(World w, BlockPos pos, EnumFacing f) {
        List<BlockPos> l = new ArrayList<>();
        l.add(pos);
        for (EnumFacing d : new EnumFacing[]{f, f.getOpposite()}) for (BlockPos p = pos.offset(d); w.isBlockLoaded(p) && same(w.getBlockState(p), f); p = p.offset(d)) l.add(p);
        return l;
    }

    /** the whole line has one signal */
    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        super.neighborChanged(s, w, pos, b, from);
        if (w.isRemote || w.getBlockState(pos).getBlock() != this) return;
        List<BlockPos> l = line(w, pos, s.getValue(ModernProps.FACING6));
        boolean on = l.stream().anyMatch(w::isBlockPowered);
        for (BlockPos p : l) { IBlockState o = w.getBlockState(p); if (o.getBlock() == this && o.getValue(ModernProps.POWERED) != on) TileKinetic.switchState(w, p, o.withProperty(ModernProps.POWERED, on)); }
        TileEntity t = w.getTileEntity(pos);
        if (t instanceof Tile) ((Tile) t).startCarriages();
    }

    /** which way round a carriage's own shaft turns */
    static float pinion(EnumFacing shaft, EnumFacing carriage) {
        int s = shaft.getAxisDirection().getOffset();
        switch (shaft.getAxis()) {
            case Y: return carriage == EnumFacing.NORTH || carriage == EnumFacing.EAST ? -s : s;
            case X: return carriage == EnumFacing.DOWN || carriage == EnumFacing.SOUTH ? -s : s;
            default: return carriage == EnumFacing.UP || carriage == EnumFacing.WEST ? -s : s;
        }
    }

    public static class Tile extends TileKinetic {
        /** blocks per tick along its facing */
        float carries() { return rotorState().getBlock() instanceof BlockGantryShaft ? MathHelper.clamp(-speed() / 512, -.49f, .49f) : 0; }
        boolean canStart() {
            IBlockState s = rotorState();
            if (!(s.getBlock() instanceof BlockGantryShaft) || s.getValue(ModernProps.POWERED)) return false;
            float v = carries();
            switch (part(world, pos, s)) { case END: return v < 0; case MIDDLE: return v != 0; case START: return v > 0; default: return false; }
        }
        void startCarriages() {
            if (!canStart()) return;
            for (EnumFacing f : EnumFacing.VALUES) {
                TileEntity t = world.isBlockLoaded(pos.offset(f)) ? world.getTileEntity(pos.offset(f)) : null;
                if (t instanceof BlockGantryCarriage.Tile && ((BlockGantryCarriage.Tile) t).facing() == f) ((BlockGantryCarriage.Tile) t).pending = true;
            }
        }
        @Override public void onSpeedChanged(float was) { super.onSpeedChanged(was); startCarriages(); }

        @Override
        protected float customRatio(TileKinetic to, BlockPos d, boolean shafts) {
            IBlockState s = rotorState();
            if (shafts || !(to instanceof BlockGantryCarriage.Tile) || !(s.getBlock() instanceof BlockGantryShaft) || !s.getValue(ModernProps.POWERED)) return 0;
            EnumFacing f = ((BlockGantryCarriage.Tile) to).facing();
            return pos.offset(f).equals(to.getPos()) ? pinion(s.getValue(ModernProps.FACING6), f) : 0;
        }
    }
}
