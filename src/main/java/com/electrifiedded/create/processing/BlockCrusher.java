/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.block.*;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.List;

/** The unseen block between two crushing wheels. "facing" = where the results come out. */
public class BlockCrusher extends ModernBlock {
    public static final PropertyBool VALID = PropertyBool.create("valid");
    private static final AxisAlignedBB REST = box(0, 3, 0, 16, 16, 16);

    public BlockCrusher(ModernSpec s) {
        super(s, ModernProps.FACING6, VALID);
        setDefaultState(getDefaultState().withProperty(ModernProps.FACING6, EnumFacing.DOWN));
    }

    @Nullable static TileCrusher at(World w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TileCrusher ? (TileCrusher) t : null; }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new TileCrusher(); }
    @Override public EnumBlockRenderType getRenderType(IBlockState s) { return EnumBlockRenderType.INVISIBLE; }
    @Nullable @Override public RayTraceResult collisionRayTrace(IBlockState s, World w, BlockPos pos, Vec3d a, Vec3d b) { return null; }
    @Override public int quantityDropped(java.util.Random r) { return 0; }
    @Override public ItemStack getPickBlock(IBlockState s, RayTraceResult r, World w, BlockPos pos, net.minecraft.entity.player.EntityPlayer p) { return ItemStack.EMPTY; }
    @Override public boolean isReplaceable(IBlockAccess w, BlockPos pos) { return false; }

    @Override public AxisAlignedBB getCollisionBoundingBox(IBlockState s, IBlockAccess w, BlockPos pos) { return ModernShapes.towards(REST, s.getValue(ModernProps.FACING6)); }
    @Override
    public void addCollisionBoxToList(IBlockState s, World w, BlockPos pos, AxisAlignedBB m, List<AxisAlignedBB> l, @Nullable Entity e, boolean actual) {
        if (e != null && s.getValue(VALID)) {
            TileCrusher t = at(w, pos);
            if (t != null && t.holds(e) || s.getValue(ModernProps.FACING6) != EnumFacing.UP && TileCrusher.came(e, pos)) return;
        }
        addCollisionBoxToList(pos, m, l, getCollisionBoundingBox(s, w, pos));
    }

    @Override
    public void onEntityCollision(World w, BlockPos pos, IBlockState s, Entity e) {
        if (!s.getValue(VALID)) return;
        TileCrusher t = at(w, pos);
        if (t == null || TileCrusher.came(e, pos)) return;
        e.motionX *= .25;
        e.motionZ *= .25;
        t.seize(e);
    }

    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        TileCrusher t = at(w, pos);
        if (t != null) t.piece.drop(w, pos);
        super.breakBlock(w, pos, s);
    }
}
