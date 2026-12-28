/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.fluids;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import javax.annotation.Nullable;
import java.util.*;
import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.fluid.*;
import com.electrifiedded.archaiclib.modern.fluid.pipe.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.wrench.*;
import com.electrifiedded.archaiclib.modern.block.ModernProps.AttachFace;

/** A straight pipe with a filter. */
public class BlockSmartPipe extends BlockPipeBase {
    public BlockSmartPipe(ModernSpec s) {
        super(s, ModernProps.FACE, ModernProps.FACING4);
        AxisAlignedBB floor = box(3, 3, 0, 13, 17, 16), wall = box(3, 0, 3, 13, 16, 17), ceiling = box(3, -1, 0, 13, 13, 16);
        shape(st -> ModernShapes.fromSouth(st.getValue(ModernProps.FACE) == AttachFace.FLOOR ? floor : st.getValue(ModernProps.FACE) == AttachFace.WALL ? wall : ceiling, st.getValue(ModernProps.FACING4)));
        collision(st -> ModernShapes.along(box(3, 0, 3, 13, 16, 13), pipeAxis(st)));
    }

    static Axis pipeAxis(IBlockState s) { return s.getValue(ModernProps.FACE) == AttachFace.WALL ? Axis.Y : s.getValue(ModernProps.FACING4).getAxis(); }
    @Override boolean open(IBlockState s, int mask, EnumFacing d) { return d.getAxis() == pipeAxis(s); }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new TileSmartPipe(); }

    @Nullable
    static Vec3d fieldSpot(IBlockState s, EnumFacing side) {
        if (!(s.getBlock() instanceof BlockSmartPipe)) return null;
        AttachFace a = s.getValue(ModernProps.FACE);
        EnumFacing f = s.getValue(ModernProps.FACING4);
        boolean wall = a == AttachFace.WALL;
        if (side != (wall ? f : a == AttachFace.FLOOR ? EnumFacing.UP : EnumFacing.DOWN)) return null;
        double y = wall ? 11.4 : a == AttachFace.FLOOR ? 15.45 : .55, z = wall ? .55 : a == AttachFace.FLOOR ? 4.625 : 4.6;
        // made for south, on a wall for north
        double out = wall ? 8 - z : z - 8;
        return new Vec3d(.5 + f.getXOffset() * out / 16, y / 16, .5 + f.getZOffset() * out / 16);
    }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        EnumFacing[] look = lookOrder(p);
        Axis a = null;
        for (EnumFacing d : EnumFacing.VALUES) if (PipeGraph.connects(w, pos.offset(d), d)) {
            // two axes: the player decides
            if (a != null && a != d.getAxis()) { a = null; break; }
            a = d.getAxis();
        }
        if (a == null) a = look[0].getAxis();
        if (a == Axis.Y) return getDefaultState().withProperty(ModernProps.FACE, AttachFace.WALL).withProperty(ModernProps.FACING4, p.getHorizontalFacing().getOpposite());
        EnumFacing f = null, v = null;
        for (EnumFacing d : look) { if (f == null && d.getAxis() == a) f = d.getOpposite(); if (v == null && d.getAxis() == Axis.Y) v = d; }
        return getDefaultState().withProperty(ModernProps.FACE, v == EnumFacing.UP ? AttachFace.CEILING : AttachFace.FLOOR).withProperty(ModernProps.FACING4, f);
    }

    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        TilePipe t = at(w, pos);
        if (t instanceof TileSmartPipe) ((TileSmartPipe) t).filter.drop();
        super.breakBlock(w, pos, s);
    }

    @Override
    public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) {
        if (side.getAxis() != Axis.Y) return false;
        w.setBlockState(pos, s.withProperty(ModernProps.FACING4, s.getValue(ModernProps.FACING4).rotateY()), 3);
        PipeGraph.schedule(w, pos);
        return true;
    }
}
