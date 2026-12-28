/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.logistics;

import com.electrifiedded.archaiclib.modern.block.*;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

import java.util.*;

/** On any side of an inventory: "extracting" drops its items out of the mouth, otherwise what gets into the mouth goes in. */
public class BlockFunnel extends BlockFunnelBase {
    public static final PropertyBool EXTRACTING = PropertyBool.create("extracting");
    private static final Map<EnumFacing, List<AxisAlignedBB>> BOXES = around(box(2, 2, 14, 14, 14, 18), box(1, 8, 12, 15, 15, 14), box(.1, 13, 7, 15.9, 15, 11), box(.1, 9, 8, 15.9, 13, 12),
            box(.1, 5, 9, 15.9, 9, 13), box(.1, 1, 10, 15.9, 5, 14), box(.1, -1, 11, 15.9, 1, 15));
    static {
        BOXES.put(EnumFacing.UP, Arrays.asList(box(2, -2, 2, 14, 8, 14), box(1, 1, 1, 15, 8, 15), box(0, 4, 0, 16, 10, 16)));
        BOXES.put(EnumFacing.DOWN, Arrays.asList(box(2, 8, 2, 14, 18, 14), box(1, 8, 1, 15, 15, 15), box(0, 6, 0, 16, 12, 16)));
    }

    BlockBeltFunnel onBelt;
    private final boolean brass;

    /** @param brass with a filter */
    public BlockFunnel(ModernSpec s, boolean brass) { super(s, ModernProps.FACING6, EXTRACTING, ModernProps.POWERED); this.brass = brass; }
    @Override public boolean brass() { return brass; }

    @Override public EnumFacing mouth(IBlockState s) { return s.getValue(ModernProps.FACING6); }
    @Override List<AxisAlignedBB> boxes(IBlockState s) { return BOXES.get(mouth(s)); }
    @Override boolean itemsEnter(IBlockState s) { return mouth(s).getAxis().isHorizontal(); }

    @Override
    IBlockState fitting(World w, BlockPos pos, IBlockState s) {
        EnumFacing f = mouth(s);
        if (f.getAxis().isVertical() || !onCarrier(w, pos)) return s;
        return onBelt.getDefaultState().withProperty(ModernProps.FACING4, f).withProperty(BlockBeltFunnel.SHAPE, BlockBeltFunnel.shapeAt(w, pos, f, s.getValue(EXTRACTING)));
    }

    /** the funnel behind it would be no inventory */
    private static boolean stands(World w, BlockPos pos, EnumFacing f) { return facingOf(w.getBlockState(pos.offset(f.getOpposite()))) == null; }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        EnumFacing f = side;
        if (!stands(w, pos, f)) {
            f = EnumFacing.getDirectionFromEntityLiving(pos, p);
            if (!stands(w, pos, f)) for (EnumFacing d : EnumFacing.VALUES) if (stands(w, pos, d)) { f = d; break; }
        }
        return fitting(w, pos, getDefaultState().withProperty(ModernProps.FACING6, f).withProperty(EXTRACTING, !p.isSneaking()));
    }

    private static boolean collects(World w, BlockPos pos, IBlockState s) { TileFunnel t = at(w, pos); return t != null && !t.powered && !s.getValue(EXTRACTING); }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing side, float x, float y, float z) {
        ItemStack held = p.getHeldItem(hand);
        if (side != mouth(s) || held.isEmpty() || !collects(w, pos, s)) return false;
        if (w.isRemote) return true;
        ItemStack rest = at(w, pos).insert(held.copy(), false);
        if (rest.getCount() != held.getCount()) p.setHeldItem(hand, rest);
        return true;
    }

    @Override
    public void onEntityCollision(World w, BlockPos pos, IBlockState s, Entity e) {
        if (w.isRemote || e.isDead || !(e instanceof EntityItem) || !collects(w, pos, s)) return;
        EnumFacing f = mouth(s);
        double in = (e.posX - pos.getX() - .5) * f.getXOffset() + (e.posY - pos.getY() - .5) * f.getYOffset() + (e.posZ - pos.getZ() - .5) * f.getZOffset();
        // it is behind the mouth already
        if (in < -.25) return;
        ItemStack stack = ((EntityItem) e).getItem(), rest = at(w, pos).insert(stack.copy(), false);
        if (rest.isEmpty()) e.setDead();
        else if (rest.getCount() < stack.getCount()) ((EntityItem) e).setItem(rest);
    }

    @Override
    public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) { return w.setBlockState(pos, s.cycleProperty(EXTRACTING), 3); }
}
