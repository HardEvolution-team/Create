/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;
import net.minecraftforge.items.ItemHandlerHelper;

import javax.annotation.Nullable;

/** To the side: fells what is before it, driven from behind. Up: cuts the items put on it, driven by a shaft across. */
public class BlockMechanicalSaw extends BlockKineticDual {
    /** which way up it was put down; looks only */
    public static final PropertyBool FLIPPED = PropertyBool.create("flipped");

    public BlockMechanicalSaw(ModernSpec s) {
        super(s, TileSaw::new, FLIPPED);
        shape(b -> ModernShapes.towards(BlockMechanicalDrill.CASING, b.getValue(ModernProps.FACING6)));
    }

    // ---- 4 sideways, 2 * 4 up and down ----
    @Override
    public int getMetaFromState(IBlockState s) {
        EnumFacing f = s.getValue(ModernProps.FACING6);
        if (f.getAxis() != Axis.Y) return f.getHorizontalIndex();
        return 4 + f.getIndex() * 4 + (s.getValue(ModernProps.ALONG_FIRST) ? 2 : 0) + (s.getValue(FLIPPED) ? 1 : 0);
    }
    @Override
    public IBlockState getStateFromMeta(int m) {
        if (m < 4 || m >= 12) return getDefaultState().withProperty(ModernProps.FACING6, EnumFacing.byHorizontalIndex(m & 3));
        return getDefaultState().withProperty(ModernProps.FACING6, EnumFacing.byIndex((m - 4) / 4)).withProperty(ModernProps.ALONG_FIRST, (m & 2) != 0).withProperty(FLIPPED, (m & 1) != 0);
    }

    static boolean level(IBlockState s) { return s.getValue(ModernProps.FACING6).getAxis().isHorizontal(); }
    @Override public Axis rotorAxis(IBlockState s) { return level(s) ? s.getValue(ModernProps.FACING6).getAxis() : super.rotorAxis(s); }
    @Override public boolean shaftTowards(IBlockAccess w, BlockPos pos, IBlockState s, EnumFacing side) { return level(s) ? side == s.getValue(ModernProps.FACING6).getOpposite() : super.shaftTowards(w, pos, s, side); }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        IBlockState s = super.getStateForPlacement(w, pos, side, hx, hy, hz, meta, p);
        return level(s) ? s.withProperty(ModernProps.ALONG_FIRST, false) : s.withProperty(FLIPPED, p != null && p.getHorizontalFacing().getAxisDirection() == EnumFacing.AxisDirection.POSITIVE);
    }

    @Override
    protected IBlockState wrenchTurn(IBlockState s, EnumFacing side) {
        IBlockState n = super.wrenchTurn(s, side);
        if (level(n)) return n.withProperty(ModernProps.ALONG_FIRST, false).withProperty(FLIPPED, false);
        return side.getAxis() == Axis.Y && !s.getValue(ModernProps.ALONG_FIRST) ? n.cycleProperty(FLIPPED) : n;
    }

    @Nullable private static TileSaw at(World w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TileSaw ? (TileSaw) t : null; }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float x, float y, float z) {
        TileSaw t = at(w, pos);
        if (hand != EnumHand.MAIN_HAND || !p.getHeldItem(hand).isEmpty() || t == null || s.getValue(ModernProps.FACING6) != EnumFacing.UP) return false;
        if (w.isRemote) return true;
        for (ItemStack i : t.piece.all()) ItemHandlerHelper.giveItemToPlayer(p, i);
        t.piece.clear();
        t.sync();
        return true;
    }

    @Override public void onEntityCollision(World w, BlockPos pos, IBlockState s, Entity e) { BlockMechanicalDrill.hurt(w, pos, e, BlockMechanicalDrill.SAW); }

    @Override
    public void onLanded(World w, Entity e) {
        super.onLanded(w, e);
        if (w.isRemote || e.isDead || !(e instanceof EntityItem)) return;
        TileSaw t = at(w, new BlockPos(e.posX, e.posY + .1, e.posZ));
        if (t == null) t = at(w, new BlockPos(e.posX, e.posY - .1, e.posZ));
        if (t == null || t.speed() == 0 || !t.cuts()) return;
        ItemStack rest = t.piece.insertItem(0, ((EntityItem) e).getItem(), false);
        if (rest.isEmpty()) e.setDead(); else ((EntityItem) e).setItem(rest);
    }

    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        super.neighborChanged(s, w, pos, b, from);
        TileSaw t = w.isRemote ? null : at(w, pos);
        if (t != null) t.lookAgain();
    }

    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        TileSaw t = at(w, pos);
        if (t != null) { t.piece.drop(w, pos); t.filter.drop(); }
        super.breakBlock(w, pos, s);
    }
}
