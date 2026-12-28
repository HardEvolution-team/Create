/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.logistics;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.multi.MultiBlocks;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;
import net.minecraftforge.items.ItemHandlerHelper;

import javax.annotation.Nullable;

/** Store of 20 stacks per block, up to 3x3 thick and 9 long, lying on its side. */
public class BlockVault extends ModernBlock implements IWrenchable {
    public static final PropertyBool LARGE = PropertyBool.create("large");
    public BlockVault(ModernSpec s) { super(s, ModernProps.HORIZONTAL_AXIS, LARGE); looksAround(); }

    @Nullable public static TileVault at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TileVault ? (TileVault) t : null; }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new TileVault(); }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        IBlockState on = w.getBlockState(pos.offset(side.getOpposite()));
        EnumFacing.Axis a = on.getBlock() == this && (p == null || !p.isSneaking()) ? on.getValue(ModernProps.HORIZONTAL_AXIS) : p == null ? EnumFacing.Axis.X : p.getHorizontalFacing().getAxis();
        return getDefaultState().withProperty(ModernProps.HORIZONTAL_AXIS, a);
    }

    @Override public void onBlockAdded(World w, BlockPos pos, IBlockState s) { super.onBlockAdded(w, pos, s); TileVault t = at(w, pos); if (t != null) t.alone = true; }

    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        TileVault t = at(w, pos);
        if (t != null && !w.isRemote) {
            MultiBlocks.split(t);
            for (int i = 0; i < t.items.getSlots(); i++) drop(w, pos, t.items.getStackInSlot(i));
        }
        super.breakBlock(w, pos, s);
    }
    private static void drop(World w, BlockPos p, net.minecraft.item.ItemStack s) { if (!s.isEmpty()) net.minecraft.inventory.InventoryHelper.spawnItemStack(w, p.getX(), p.getY(), p.getZ(), s); }

    @Override
    public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) {
        TileVault t = at(w, pos);
        if (side.getAxis().isHorizontal() || t == null) return false;
        if (w.isRemote) return true;
        MultiBlocks.split(t);
        w.setBlockState(pos, getDefaultState().withProperty(ModernProps.HORIZONTAL_AXIS, s.getValue(ModernProps.HORIZONTAL_AXIS) == EnumFacing.Axis.X ? EnumFacing.Axis.Z : EnumFacing.Axis.X), 3);
        t.alone = true;
        return true;
    }

    @Override public boolean hasComparatorInputOverride(IBlockState s) { return true; }
    @Override public int getComparatorInputOverride(IBlockState s, World w, BlockPos pos) { TileVault t = at(w, pos); return t == null ? 0 : ItemHandlerHelper.calcRedstoneFromInventory(t.all()); }
}
