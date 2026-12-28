/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.logistics.ISideInput;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.items.ItemHandlerHelper;

import javax.annotation.Nullable;
import java.util.List;

/** Holds the ingredients for the mixer or press two blocks above; "facing" = the side it pours its results to. */
public class BlockBasin extends ModernBlock implements IWrenchable {
    public static final PropertyDirection FACING = PropertyDirection.create("facing", f -> f != EnumFacing.UP);

    private static final AxisAlignedBB BASE = box(2, 0, 2, 14, 2, 14), FLOOR = box(0, 2, 0, 16, 5, 16);

    public BlockBasin(ModernSpec s) {
        super(s, FACING);
        setDefaultState(getDefaultState().withProperty(FACING, EnumFacing.DOWN));
    }

    static TileBasin at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TileBasin ? (TileBasin) t : null; }

    /** may a basin here pour to this side: free beside it, and one lower something that takes items from the side */
    static boolean pours(World w, BlockPos basin, EnumFacing side) {
        BlockPos n = basin.offset(side);
        if (!w.isBlockLoaded(n)) return false;
        EnumFacing funnel = com.electrifiedded.create.logistics.BlockFunnelBase.facingOf(w.getBlockState(n));
        if (funnel != null ? funnel == side : w.getBlockState(n).getCollisionBoundingBox(w, n) != NULL_AABB) return false;
        TileEntity t = w.getTileEntity(n.down());
        return t instanceof ISideInput && ((ISideInput) t).takesMoving(side);
    }

    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new TileBasin(); }
    @Override public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) { return getDefaultState(); }
    @Override public boolean canPlaceBlockAt(World w, BlockPos pos) { return super.canPlaceBlockAt(w, pos) && !(w.getTileEntity(pos.up()) instanceof TileBasinOperator); }

    @Override
    public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) {
        TileBasin t = at(w, pos);
        if (t == null || side.getAxis() == EnumFacing.Axis.Y) return false;
        t.wrenched(side);
        return true;
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float x, float y, float z) {
        TileBasin t = at(w, pos);
        if (t == null) return false;
        ItemStack held = p.getHeldItem(hand);
        if (held.isEmpty()) {
            if (!w.isRemote && t.empty(p)) w.playSound(null, pos, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, .2f, 1 + w.rand.nextFloat());
            return true;
        }
        if (FluidUtil.getFluidHandler(ItemHandlerHelper.copyStackWithSize(held, 1)) != null) {
            if (!w.isRemote) FluidUtil.interactWithFluidHandler(p, hand, t.fluids);
            return true;
        }
        if (held.getItem() == Item.getItemFromBlock(Blocks.SPONGE)) {
            if (!w.isRemote) t.drainAll();
            return true;
        }
        return false;
    }

    @Override
    public void onLanded(World w, Entity e) {
        super.onLanded(w, e);
        if (w.isRemote || e.isDead || !(e instanceof EntityItem)) return;
        TileBasin t = at(w, new BlockPos(e));
        if (t == null) return;
        ItemStack in = ((EntityItem) e).getItem(), rest = ItemHandlerHelper.insertItem(t.input, in.copy(), false);
        if (rest.isEmpty()) e.setDead();
        else if (rest.getCount() < in.getCount()) ((EntityItem) e).setItem(rest);
    }

    @Override
    public void addCollisionBoxToList(IBlockState s, World w, BlockPos pos, AxisAlignedBB m, List<AxisAlignedBB> l, @Nullable Entity e, boolean actual) {
        // items slip over the rim and lie a little higher
        boolean item = e instanceof EntityItem;
        int h = item ? 13 : 16;
        addCollisionBoxToList(pos, m, l, BASE);
        if (item) addCollisionBoxToList(pos, m, l, FLOOR);
        addCollisionBoxToList(pos, m, l, box(0, 2, 0, 2, h, 16));
        addCollisionBoxToList(pos, m, l, box(14, 2, 0, 16, h, 16));
        addCollisionBoxToList(pos, m, l, box(2, 2, 0, 14, h, 2));
        addCollisionBoxToList(pos, m, l, box(2, 2, 14, 14, h, 16));
    }

    @Override public boolean hasComparatorInputOverride(IBlockState s) { return true; }
    @Override public int getComparatorInputOverride(IBlockState s, World w, BlockPos pos) { TileBasin t = at(w, pos); return t == null ? 0 : ItemHandlerHelper.calcRedstoneFromInventory(t.input); }

    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        TileBasin t = at(w, pos);
        if (t != null) t.dropAll();
        super.breakBlock(w, pos, s);
    }
}
