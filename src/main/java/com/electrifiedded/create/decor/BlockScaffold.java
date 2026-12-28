/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.decor;

import com.electrifiedded.archaiclib.modern.block.*;
import net.minecraft.block.SoundType;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.*;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.*;

/** Metal scaffolding: never falls; jump up in it, sneak down through it. A click with another one builds on. */
public class BlockScaffold extends ModernBlock {
    private static final PropertyBool BOTTOM = PropertyBool.create("bottom");
    private static final AxisAlignedBB TOP = box(0, 14, 0, 16, 16, 16);

    public BlockScaffold(ModernSpec s) { super(s, BOTTOM); derived(BOTTOM); }

    @Override public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos p) { IBlockState o = w.getBlockState(p.down()); return s.withProperty(BOTTOM, o.getBlock() != this && !o.isSideSolid(w, p.down(), EnumFacing.UP)); }
    @Override
    public void addCollisionBoxToList(IBlockState s, World w, BlockPos p, AxisAlignedBB m, List<AxisAlignedBB> l, @Nullable Entity e, boolean actual) {
        // its top holds only who stands above it and does not sneak
        if (e == null || e.posY >= p.getY() + 1 - 1e-5 && !e.isSneaking()) addCollisionBoxToList(p, m, l, TOP);
    }
    @Override public boolean isLadder(IBlockState s, IBlockAccess w, BlockPos p, EntityLivingBase e) { return true; }
    @Override public BlockFaceShape getBlockFaceShape(IBlockAccess w, IBlockState s, BlockPos p, EnumFacing f) { return f == EnumFacing.UP ? BlockFaceShape.SOLID : BlockFaceShape.UNDEFINED; }
    @Override public boolean isSideSolid(IBlockState s, IBlockAccess w, BlockPos p, EnumFacing f) { return f == EnumFacing.UP; }
    @Override public void onEntityCollision(World w, BlockPos p, IBlockState s, Entity e) { super.onEntityCollision(w, p, s, e); if (e instanceof EntityPlayer && w.isRemote && e.isSneaking() && !e.onGround) e.motionY = Math.max(e.motionY, -.15); }

    /** on top of the pile, or on sideways when its top or bottom was clicked */
    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer e, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        ItemStack h = e.getHeldItem(hand);
        if (e.isSneaking() || h.getItem() != Item.getItemFromBlock(this)) return false;
        EnumFacing to = f == EnumFacing.UP ? e.getHorizontalFacing() : EnumFacing.UP;
        BlockPos p = pos;
        for (int i = 0; i < 7 || to == EnumFacing.UP && i < 64; i++) {
            p = p.offset(to);
            IBlockState o = w.getBlockState(p);
            if (o.getBlock() == this) continue;
            if (w.isOutsideBuildHeight(p) || !o.getBlock().isReplaceable(w, p) || !e.canPlayerEdit(p, f, h)) return false;
            if (!w.isRemote) {
                w.setBlockState(p, getDefaultState(), 3);
                SoundType t = getSoundType(s, w, p, e);
                w.playSound(null, p, t.getPlaceSound(), SoundCategory.BLOCKS, (t.getVolume() + 1) / 2, t.getPitch() * .8f);
                if (!e.capabilities.isCreativeMode) h.shrink(1);
            }
            return true;
        }
        return false;
    }
}
