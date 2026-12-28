/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

/** Breaks the block before it. */
public class BlockMechanicalDrill extends BlockKinetic {
    public static final DamageSource DRILL = new DamageSource("create.mechanical_drill").setDamageBypassesArmor(), SAW = new DamageSource("create.mechanical_saw").setDamageBypassesArmor();
    static final AxisAlignedBB CASING = box(0, 0, 0, 16, 12, 16);

    public BlockMechanicalDrill(ModernSpec s) {
        super(s, TileDrill::new, ModernProps.FACING6);
        shape(b -> ModernShapes.towards(CASING, b.getValue(ModernProps.FACING6)));
    }

    @Override public boolean shaftTowards(IBlockAccess w, BlockPos pos, IBlockState s, EnumFacing side) { return side == s.getValue(ModernProps.FACING6).getOpposite(); }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, net.minecraft.entity.EntityLivingBase p) {
        return BlockEncasedFan.front(w, pos, super.getStateForPlacement(w, pos, side, hx, hy, hz, meta, p), p);
    }

    @Override public void onEntityCollision(World w, BlockPos pos, IBlockState s, Entity e) { hurt(w, pos, e, DRILL); }

    static void hurt(World w, BlockPos pos, Entity e, DamageSource d) {
        if (w.isRemote || e instanceof EntityItem || !new AxisAlignedBB(pos).shrink(.1).intersects(e.getEntityBoundingBox())) return;
        TileEntity t = w.getTileEntity(pos);
        if (t instanceof TileKinetic && ((TileKinetic) t).speed() != 0) e.attackEntityFrom(d, TileBlockBreaker.damage(((TileKinetic) t).speed()));
    }

    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        super.neighborChanged(s, w, pos, b, from);
        TileEntity t = w.getTileEntity(pos);
        if (!w.isRemote && t instanceof TileBlockBreaker) ((TileBlockBreaker) t).lookAgain();
    }

    public static class TileDrill extends TileBlockBreaker {
        @Override protected BlockPos breakPlace() { return pos.offset(rotorState().getValue(ModernProps.FACING6)); }
        @Override protected boolean breaks() { return rotorState().getBlock() instanceof BlockMechanicalDrill; }
    }
}
