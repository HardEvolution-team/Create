/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.redstone;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.redstone.*;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.archaiclib.modern.wrench.*;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.*;

public class TileThreshold extends TileModern implements IValueHost, com.electrifiedded.archaiclib.modern.net.TileMessages.Receiver {
    public enum Kind { NONE, ITEMS, FLUID }
    public int on = 128, off = 64, now = -1, most = -1;
    public boolean stacks, inverted, gives;
    public Kind kind = Kind.NONE;
    private boolean full;

    public final com.electrifiedded.archaiclib.modern.filter.FilterSlot filter = new com.electrifiedded.archaiclib.modern.filter.FilterSlot(this, f -> BlockTargeted.fieldSpot(world.getBlockState(pos), f, true), this::sync);
    @Nullable @Override public IValueBox valueOn(EnumFacing side) { return filter; }

    int level() { return now <= 0 || most <= 0 ? 0 : Math.min(5, 1 + (int) (now * 4L / most)); }
    @Override protected Object look() { return level(); }
    public BlockPos target() { return pos.offset(BlockTargeted.target(world.getBlockState(pos))); }

    @Override
    protected void serverTick() {
        if ((world.getTotalWorldTime() + pos.hashCode()) % 10 != 0 || !(world.getBlockState(pos).getBlock() instanceof BlockThreshold) || !world.isBlockLoaded(target())) return;
        int was = now, max = most;
        boolean wasFull = full;
        Kind k = kind;
        measure();
        if (full && now <= off) full = false;
        else if (!full && now >= on) full = true;
        if (kind == Kind.NONE) full = false;
        if (was != now || max != most || k != kind || full != wasFull) sync();
        if (full != wasFull) world.scheduleUpdate(pos, getBlockType(), 2);
    }

    private void measure() {
        EnumFacing side = BlockTargeted.target(world.getBlockState(pos)).getOpposite();
        TileEntity t = world.getTileEntity(target());
        net.minecraftforge.items.IItemHandler items = Contents.items(t, side);
        net.minecraftforge.fluids.capability.IFluidHandler tank = Contents.fluids(t, side);
        kind = items != null ? Kind.ITEMS : tank != null ? Kind.FLUID : Kind.NONE;
        if (kind == Kind.NONE) { now = most = -1; return; }
        long n = 0, all = 0;
        if (items != null) for (int i = 0; i < items.getSlots(); i++) {
            ItemStack in = items.getStackInSlot(i);
            all += Math.min(in.isEmpty() ? 64 : in.getMaxStackSize(), items.getSlotLimit(i));
            if (!in.isEmpty() && filter.test(in)) n += in.getCount();
        }
        if (tank != null) for (net.minecraftforge.fluids.capability.IFluidTankProperties k : tank.getTankProperties()) {
            all += k.getCapacity();
            if (k.getContents() != null && filter.test(k.getContents())) n += k.getContents().amount;
        }
        most = (int) Math.min(Integer.MAX_VALUE, all);
        now = (int) Math.min(most, n);
    }

    /** a little later than the change */
    void givePower() {
        gives = inverted != full;
        sync();
        world.notifyNeighborsOfStateChange(pos, getBlockType(), false);
    }

    @Override
    public void tileMessage(EntityPlayer p, NBTTagCompound t) {
        off = Math.max(0, t.getInteger("OffBelowAmount"));
        on = Math.max(off + 1, t.getInteger("OnAboveAmount"));
        stacks = t.getBoolean("InStacks");
        boolean i = t.getBoolean("Inverted");
        if (i != inverted) { inverted = i; givePower(); }
        sync();
    }
    /** also what the screen sends back */
    public void settings(NBTTagCompound t) { t.setInteger("OnAboveAmount", on); t.setInteger("OffBelowAmount", off); t.setBoolean("InStacks", stacks); t.setBoolean("Inverted", inverted); }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        settings(t);
        t.setInteger("CurrentAmount", now);
        t.setInteger("CurrentMaxAmount", most);
        t.setBoolean("Powered", full);
        t.setBoolean("PoweredAfterDelay", gives);
        t.setByte("Kind", (byte) kind.ordinal());
        t.merge(filter.write());
        return super.writeToNBT(t);
    }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        if (t.hasKey("OnAboveAmount")) { on = t.getInteger("OnAboveAmount"); off = t.getInteger("OffBelowAmount"); }
        stacks = t.getBoolean("InStacks");
        inverted = t.getBoolean("Inverted");
        now = t.hasKey("CurrentAmount") ? t.getInteger("CurrentAmount") : -1;
        most = t.hasKey("CurrentMaxAmount") ? t.getInteger("CurrentMaxAmount") : -1;
        full = t.getBoolean("Powered");
        gives = t.getBoolean("PoweredAfterDelay");
        kind = Kind.values()[MathHelper.clamp(t.getByte("Kind"), 0, 2)];
        filter.read(t);
    }
}
