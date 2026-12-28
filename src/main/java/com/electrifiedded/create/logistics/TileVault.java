/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.logistics;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.block.TileModern;
import com.electrifiedded.archaiclib.modern.multi.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.*;
import net.minecraftforge.items.wrapper.CombinedInvWrapper;
import net.minecraftforge.items.wrapper.EmptyHandler;

import javax.annotation.Nullable;
import java.util.Arrays;

/** Each block keeps its own stacks; from outside the whole body is one inventory. */
public class TileVault extends TileModern implements IMultiTile {
    @Nullable private BlockPos origin;
    private int width = 1, length = 1;
    boolean alone;
    private boolean dirty;
    @Nullable private IItemHandlerModifiable all;
    public final ItemStackHandler items = new ItemStackHandler(20) {
        @Override protected void onContentsChanged(int slot) { markDirty(); TileVault b = body(); if (b != null) b.dirty = true; }
    };

    @Nullable public TileVault body() { return origin == null || origin.equals(pos) || world == null ? this : BlockVault.at(world, origin); }

    IItemHandler all() {
        TileVault b = body();
        if (b == null) return EmptyHandler.INSTANCE;
        if (b != this) return b.all();
        if (all != null) return all;
        IItemHandlerModifiable[] l = new IItemHandlerModifiable[width * width * length];
        boolean z = multiAxis() == EnumFacing.Axis.Z;
        for (int n = 0, i = 0; n < length; n++) for (int x = 0; x < width; x++) for (int y = 0; y < width; y++) {
            TileVault t = BlockVault.at(world, z ? pos.add(x, y, n) : pos.add(n, x, y));
            // a chunk is missing: do not remember this
            if (t == null) return items;
            l[i++] = t.items;
        }
        return all = new CombinedInvWrapper(l);
    }

    @Override public BlockPos multiOrigin() { return origin == null ? pos : origin; }
    @Override public int multiWidth() { return width; }
    @Override public int multiLength() { return length; }
    @Override public int multiMaxWidth() { return 3; }
    @Override public int multiMaxLength() { return 9; }
    @Override public int multiMaxLength(int w) { return w * 3; }
    @Override public EnumFacing.Axis multiAxis() {
        IBlockState s = world.getBlockState(pos);
        return s.getBlock() instanceof BlockVault ? s.getValue(ModernProps.HORIZONTAL_AXIS) : EnumFacing.Axis.X;
    }
    @Override public void multiJoin(BlockPos o, int w, int l) { origin = o.equals(pos) ? null : o; width = w; length = l; all = null; sync(); }
    @Override public void multiLeave() { origin = null; width = length = 1; alone = true; all = null; large(false); sync(); }
    @Override public void multiDone() { large(width > 2); dirty = true; }
    private void large(boolean on) {
        IBlockState s = world.getBlockState(pos);
        if (s.getBlock() instanceof BlockVault && s.getValue(BlockVault.LARGE) != on) world.setBlockState(pos, s.withProperty(BlockVault.LARGE, on), 2);
    }

    @Override
    protected void serverTick() {
        if (alone) { alone = false; if (origin == null && width == 1 && length == 1) MultiBlocks.form(this); }
        if (!dirty) return;
        dirty = false;
        if (origin != null) return;
        boolean z = multiAxis() == EnumFacing.Axis.Z;
        for (BlockPos p : BlockPos.getAllInBox(pos, z ? pos.add(width - 1, width - 1, length - 1) : pos.add(length - 1, width - 1, width - 1))) world.updateComparatorOutputLevel(p, getBlockType());
    }

    @Override public boolean hasCapability(Capability<?> c, @Nullable EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(c, f); }
    @Override public <T> T getCapability(Capability<T> c, @Nullable EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(all()) : super.getCapability(c, f); }

    @Override protected Object look() { return Arrays.asList(origin, width, length); }
    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        if (origin != null) t.setLong("Controller", origin.toLong());
        t.setInteger("Size", width);
        t.setInteger("Length", length);
        if (alone) t.setBoolean("Uninitialized", true);
        t.setTag("Inventory", items.serializeNBT());
        return super.writeToNBT(t);
    }
    // what it holds is nobody's business but the server's
    @Override public NBTTagCompound getUpdateTag() { NBTTagCompound t = super.getUpdateTag(); t.removeTag("Inventory"); return t; }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        origin = t.hasKey("Controller") ? BlockPos.fromLong(t.getLong("Controller")) : null;
        width = Math.max(1, t.getInteger("Size"));
        length = Math.max(1, t.getInteger("Length"));
        alone = t.getBoolean("Uninitialized");
        if (t.hasKey("Inventory")) items.deserializeNBT(t.getCompoundTag("Inventory"));
        all = null;
    }
}
