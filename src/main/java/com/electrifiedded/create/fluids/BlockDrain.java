/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.fluids;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import javax.annotation.Nullable;
import java.util.*;
import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.fluid.*;
import com.electrifiedded.archaiclib.modern.fluid.pipe.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.wrench.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraftforge.items.ItemHandlerHelper;

public class BlockDrain extends ModernBlock implements IWrenchable {
    public BlockDrain(ModernSpec s) { super(s); shape(box(0, 0, 0, 16, 13, 16)); }

    @Nullable private static TileDrain at(World w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TileDrain ? (TileDrain) t : null; }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new TileDrain(); }
    @Override public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) { return false; }

    /** empties the held item into it, or gives back what lies on it */
    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float x, float y, float z) {
        ItemStack held = p.getHeldItem(hand);
        TileDrain t = at(w, pos);
        if (t == null || held.getItem() instanceof net.minecraft.item.ItemBlock && FluidItems.empty(held) == null) return false;
        if (hand == EnumHand.OFF_HAND && held.isEmpty()) return true;
        if (w.isRemote) return true;
        if (!held.isEmpty() && (FluidItems.pourFrom(p, hand, t.tank) != null || FluidItems.drawInto(p, hand, t.tank) != null)) return true;
        if (t.held != null) {
            ItemStack i = t.held.stack;
            t.held = null;
            t.sync();
            ItemHandlerHelper.giveItemToPlayer(p, i);
        }
        return true;
    }

    @Override
    public void onLanded(World w, Entity e) {
        super.onLanded(w, e);
        TileDrain t = w.isRemote || e.isDead || !(e instanceof EntityItem) ? null : at(w, new BlockPos(e));
        if (t == null) return;
        ItemStack in = ((EntityItem) e).getItem(), rest = t.put(in, EnumFacing.getFacingFromVector((float) e.motionX, 0, (float) e.motionZ), false);
        if (rest.isEmpty()) e.setDead(); else if (rest.getCount() < in.getCount()) ((EntityItem) e).setItem(rest);
    }

    @Override public boolean hasComparatorInputOverride(IBlockState s) { return true; }
    @Override public int getComparatorInputOverride(IBlockState s, World w, BlockPos pos) { TileDrain t = at(w, pos); return t == null ? 0 : t.signal(); }

    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        TileDrain t = at(w, pos);
        if (t != null && t.held != null) net.minecraft.inventory.InventoryHelper.spawnItemStack(w, pos.getX(), pos.getY(), pos.getZ(), t.held.stack);
        super.breakBlock(w, pos, s);
    }
}
