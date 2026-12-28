/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.logistics;

import com.electrifiedded.archaiclib.modern.block.ModernBlock;
import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.block.ModernSpec;
import com.electrifiedded.archaiclib.modern.block.TileModern;
import com.electrifiedded.archaiclib.modern.filter.FilterSlot;
import com.electrifiedded.archaiclib.modern.value.IValueBox;
import com.electrifiedded.archaiclib.modern.value.IValueHost;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/** Gives the item in its slot without end and swallows everything. */
public class BlockCreativeCrate extends ModernBlock {
    public BlockCreativeCrate(ModernSpec s) { super(s, ModernProps.FACING6); shape(box(1, 0, 1, 15, 14, 15)); }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }
    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        TileEntity t = w.getTileEntity(pos);
        if (t instanceof Tile) ((Tile) t).filter.drop();
        super.breakBlock(w, pos, s);
    }
    public static class Tile extends TileModern implements IValueHost {
        public final FilterSlot filter = new FilterSlot(this, f -> f == EnumFacing.UP ? new Vec3d(.5, 13.5 / 16, .5) : null, this::sync).titled("creative_crate.supply");
        @Override public IValueBox valueOn(EnumFacing side) { return filter; }
        /** the second slot is for what comes in */
        private final IItemHandler items = new IItemHandler() {
            @Override public int getSlots() { return 2; }
            @Override public int getSlotLimit(int slot) { return 64; }
            @Nonnull @Override public ItemStack getStackInSlot(int slot) { return extractItem(slot, 64, true); }
            @Nonnull @Override public ItemStack insertItem(int slot, @Nonnull ItemStack s, boolean simulate) { return ItemStack.EMPTY; }
            @Nonnull @Override public ItemStack extractItem(int slot, int n, boolean simulate) { ItemStack s = filter.stack(); return slot != 0 || s.isEmpty() || n <= 0 ? ItemStack.EMPTY : ItemHandlerHelper.copyStackWithSize(s, Math.min(n, s.getMaxStackSize())); }
        };
        @Override public boolean hasCapability(@Nonnull Capability<?> c, @Nullable EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(c, f); }
        @Override public <T> T getCapability(@Nonnull Capability<T> c, @Nullable EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(items) : super.getCapability(c, f); }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.merge(filter.write()); return super.writeToNBT(t); }
        @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); filter.read(t); }
    }
}
