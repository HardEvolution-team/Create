/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.logistics;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.*;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.*;

/** Weighted ejector: throws items, beings and players at the place that was clicked before it was put down. */
public class BlockEjector extends BlockKinetic {
    public BlockEjector(ModernSpec s) { super(s, TileEjector::new, ModernProps.FACING4); shape(box(0, 0, 0, 16, 13, 16)); }
    @Override public EnumFacing.Axis rotorAxis(IBlockState s) { return s.getValue(ModernProps.FACING4).rotateY().getAxis(); }
    @Nullable private static TileEjector at(World w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TileEjector ? (TileEjector) t : null; }

    @Override public IBlockState getStateForPlacement(World w, BlockPos p, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase e) { return getDefaultState().withProperty(ModernProps.FACING4, e.getHorizontalFacing()); }
    @Override
    public void onBlockPlacedBy(World w, BlockPos p, IBlockState s, EntityLivingBase e, ItemStack i) {
        super.onBlockPlacedBy(w, p, s, e, i);
        TileEjector t = at(w, p);
        if (w.isRemote || t == null || !(e instanceof EntityPlayer)) return;
        BlockPos to = i.hasTagCompound() && i.getTagCompound().hasKey("Target") ? BlockPos.fromLong(i.getTagCompound().getLong("Target")) : null;
        BlockPos d = to == null ? BlockPos.ORIGIN : to.subtract(p);
        boolean ok = (d.getX() == 0) != (d.getZ() == 0) && Math.abs(d.getX() + d.getZ()) <= TileEjector.RANGE && Math.abs(d.getY()) <= TileEjector.RANGE;
        if (ok) {
            w.setBlockState(p, s.withProperty(ModernProps.FACING4, EnumFacing.getFacingFromVector(d.getX(), 0, d.getZ())), 3);
            t.aim(Math.abs(d.getX() + d.getZ()), d.getY());
        }
        ITextComponent m = ok ? new TextComponentTranslation("create.weighted_ejector.targeting", to.getX(), to.getY(), to.getZ()) : new TextComponentTranslation("create.weighted_ejector." + (to == null ? "no_target" : "target_not_valid"));
        if (ok) m.getStyle().setColor(TextFormatting.GREEN);
        ((EntityPlayer) e).sendStatusMessage(m, true);
        if (to != null) { i.getTagCompound().removeTag("Target"); if (i.getTagCompound().isEmpty()) i.setTagCompound(null); }
    }
    @Override public void neighborChanged(IBlockState s, World w, BlockPos p, Block b, BlockPos from) { super.neighborChanged(s, w, p, b, from); TileEjector t = at(w, p); if (!w.isRemote && t != null) t.look(w.isBlockPowered(p)); }
    @Override
    public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        TileEjector t = at(w, p);
        if (f != EnumFacing.UP || t == null) return false;
        if (hand == EnumHand.OFF_HAND && e.getHeldItem(hand).isEmpty()) return true;
        if (!w.isRemote) t.swap(e, hand);
        return true;
    }
    @Override
    public void onLanded(World w, Entity e) {
        super.onLanded(w, e);
        TileEjector t = w.isRemote || e.isDead || !(e instanceof net.minecraft.entity.item.EntityItem) ? null : at(w, new BlockPos(e));
        if (t == null) return;
        ItemStack in = ((net.minecraft.entity.item.EntityItem) e).getItem(), rest = t.put(in, false);
        if (rest.isEmpty()) e.setDead(); else if (rest.getCount() < in.getCount()) ((net.minecraft.entity.item.EntityItem) e).setItem(rest);
    }
    @Override public boolean hasComparatorInputOverride(IBlockState s) { return true; }
    @Override public int getComparatorInputOverride(IBlockState s, World w, BlockPos p) { TileEjector t = at(w, p); return t == null || t.held.isEmpty() ? 0 : 1 + t.held.getCount() * 14 / t.held.getMaxStackSize(); }
    @Override public void breakBlock(World w, BlockPos p, IBlockState s) { TileEjector t = at(w, p); if (!w.isRemote && t != null) t.dropAll(); super.breakBlock(w, p, s); }

    /** sneak and click: chooses the target */
    public static class Placer extends ItemBlock {
        public Placer(Block b) { super(b); }
        @Override
        public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
            if (!p.isSneaking()) return super.onItemUse(p, w, pos, hand, f, hx, hy, hz);
            if (w.isRemote) return EnumActionResult.SUCCESS;
            ItemStack h = p.getHeldItem(hand);
            if (!h.hasTagCompound()) h.setTagCompound(new NBTTagCompound());
            h.getTagCompound().setLong("Target", pos.toLong());
            ITextComponent m = new TextComponentTranslation("create.weighted_ejector.target_set");
            m.getStyle().setColor(TextFormatting.GOLD);
            p.sendStatusMessage(m, true);
            return EnumActionResult.SUCCESS;
        }
    }
}
